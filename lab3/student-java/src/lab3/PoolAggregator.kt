package lab3

import java.time.Duration
import java.util.*
import java.util.concurrent.*
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.min

/** Your stage 2 solution. Run: ./run.sh --impl lab3.StudentAggregator --rate 100  */
abstract class PoolAggregator(private val kit: Kit) : Aggregator {
    private val semaphores = kit.limits.mapValues { Semaphore(it.value) }
    private val cancelDead = (kit.options["cancel-dead"] == "true")
    protected abstract val executor: ExecutorService

    override fun search(s: Search): CompletableFuture<Answer> {
        val future = CompletableFuture<Answer>()

        executor.execute {
            val timeout = INIT_TIMEOUT

            val keyToRoute = s.routes.flatMap { route -> route.flights().map { route!! to it.priceKey()!! } }
                .groupBy { it.second }
                .mapValues { (_, value) -> value.map { it.first } }
            val keys = keyToRoute.keys
            val keyResults = keys.associateWithTo(mutableMapOf<PriceKey, PriceResult?>()) { null }
            val waiting = keyToRoute.mapValues { AtomicInteger(it.value.size) }

            val requests: MutableMap<PriceKey, Future<PriceResult>> = Collections.synchronizedMap(mutableMapOf())
            requests.putAll(
                keys.associateWith { key ->
                    executor.submit<PriceResult> {
                        val semaphore = semaphores[key.airline]!!
                        val deadline = s.deadlineNanos - DEADLINE_GAP
                        while (System.nanoTime() < deadline) {
                            if (!semaphore.tryAcquire(deadline - System.nanoTime(), TimeUnit.NANOSECONDS)) {
                                continue
                            }
                            val res = kit.client.get(
                                key,
                                s.id,
                                Duration.ofNanos(min(timeout, deadline - System.nanoTime()))
                            )
                            semaphore.release()
                            if (res.ok()) {
                                keyResults[key] = res
                                if (cancelDead) {
                                    outer@ for (route in keyToRoute[key]!!) {
                                        for (flight in route.flights) {
                                            if (flight.priceKey() == key) {
                                                val price = res.priceOf(flight.id)
                                                if (price == -1) {
                                                    break
                                                } else {
                                                    continue@outer
                                                }
                                            }
                                        }
                                        for (flight in route.flights) {
                                            val flightKey = flight.priceKey()
                                            if (flightKey != key) {
                                                if (waiting[flightKey]!!.decrementAndGet() == 0) {
                                                    requests[flightKey]?.cancel(true)
                                                }
                                            }
                                        }
                                    }
                                }
                                return@submit res
                            }
                        }
                        keyResults[key] = PriceResult.TIMEOUT
                        PriceResult.TIMEOUT
                    }
                }
            )

            val syncKeyResults = requests.mapValues { (_, value) ->
                runCatching { value.get() }.getOrNull() ?: PriceResult.TIMEOUT
            }

            val res = s.routes.map { route ->
                var price = 0
                var ready = true
                route.flights.forEach { flight ->
                    val keyRes = syncKeyResults[flight.priceKey()]
                    if (keyRes == null || !keyRes.ok()) {
                        ready = false
                        return@forEach
                    }
                    val p = keyRes.priceOf(flight.id)
                    if (p == -1) return@map Answer.RouteResult.NO_SEATS
                    price += p
                }
                if (!ready) Answer.RouteResult.UNPRICED
                else Answer.RouteResult.priced(price)
            }
            future.complete(Answer.of(s, res))
        }
        return future
    }

    override fun close() {
        executor.shutdown()
        executor.awaitTermination(1, TimeUnit.SECONDS)
    }

    companion object {
        private const val DEADLINE_GAP: Long = 3_000_000
        private const val INIT_TIMEOUT: Long = 300_000_000
    }
}
