package lab3

import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class GreenAggregator(kit: Kit) : PoolAggregator(kit) {
    override val executor: ExecutorService = Executors.newVirtualThreadPerTaskExecutor()
}
