import java.util.*;
import java.util.function.LongBinaryOperator;

final class StudentWorker {
    private static final Set<String> STATUSES = Set.of("PAID", "CANCELLED", "PENDING");

    private static int partition(String category, int partitions) {
        var h = category.hashCode();
        return Math.abs(h ^ (h >> 8)) % partitions;
    }

    private static final int LIMIT = 100;

    static void map(Broker.Chunk chunk, int partitions, int level, Broker broker) throws Exception {
        var cache = level < 2 ? null : new HashMap<String, Long>();
        for (var row : chunk.rows()) {
            var data = row.split(",");
            if (data.length != 4 || data[0].isBlank() || data[1].isBlank() || !STATUSES.contains(data[3])) {
                broker.dlq(row);
                continue;
            }
            try {
                var amount = Long.parseLong(data[2]);
                if (amount < 0) {
                    broker.dlq(row);
                    continue;
                }
                if (Objects.equals(data[3], "PAID")) {
                    var part = partition(data[1], partitions);
                    if (level < 2) {
                        broker.append(part, data[0], data[1], amount);
                    } else {
                        cache.merge(data[1], amount, Long::sum);
                    }
                }

            } catch (NumberFormatException e) {
                broker.dlq(row);
            }
        }
        if (level >= 2) {
            for (var ent : cache.entrySet()) {
                var part = partition(ent.getKey(), partitions);
                broker.append(part, chunk.id() + ":" + ent.getKey(), ent.getKey(), ent.getValue());
            }
        }
        broker.ack(chunk.tag());
    }

    static void reduce(int partition, int level, Broker broker) throws Exception {
        var seenKeys = new HashSet<String>();

        var off = broker.offset(partition);
        var localRes = new HashMap<String, Long>();
        while (true) {
            var batch = broker.read(partition, off, LIMIT);
            if (batch.state() == Broker.State.WAIT) {
                Thread.sleep(10);
                continue;
            } else if (batch.state() == Broker.State.EOF) {
                break;
            }

            for (var record : batch.records()) {
                if (seenKeys.contains(record.key())) continue;
                seenKeys.add(record.key());
                localRes.merge(record.category(), record.value(), Long::sum);
            }
            off = batch.records().get(batch.records().size() - 1).offset() + 1;
            broker.commit(partition, off);
        }
        for (var ent : localRes.entrySet()) {
            var cat = ent.getKey();
            var val = ent.getValue();
            if (val > 0) broker.result(partition, cat, val);
        }
    }
}
