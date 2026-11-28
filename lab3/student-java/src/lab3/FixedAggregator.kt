package lab3

import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class FixedAggregator(kit: Kit) : PoolAggregator(kit) {
    override val executor: ExecutorService =
        Executors.newFixedThreadPool(kit.options["threads"]?.toInt() ?: 512)
}
