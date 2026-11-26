package lab3.searcher

import java.util.PriorityQueue
import java.util.concurrent.ForkJoinPool
import java.util.concurrent.ForkJoinTask
import java.util.concurrent.ForkJoinWorkerThread
import kotlin.collections.sortWith
import kotlin.time.Duration.Companion.days

class SplittingSearcher private constructor(
    private val index: IndexedSchedule,
    private val splitThreshold: Int,
    private val pool: ForkJoinPool,
    private val threadResults: MutableList<Pair<MutableList<FlightChain>, LongArray>>,
    private val lock: Any,
) : RouteSearcher {
    private inline val schedule get() = index.schedule
    override fun search(
        id: Long,
        from: String,
        to: String,
        day: Int
    ): LightSearch {
        val start = System.nanoTime()
        val fromId = schedule.airportId(from)
        val toId = schedule.airportId(to)

        val firstWave = index.resolveCandidates(
            fromId = fromId,
            startOffset = day.days.inWholeMinutes.toInt(),
            endOffset = (day + 1).days.inWholeMinutes.toInt() - 1,
        )
        pool.invoke(
            Task(
                firstWave,
                toId,
                SearchUtils.MAX_CHANGES,
                stack = null,
                idStack = LinkedIntStack(fromId, null)
            )
        )
        val out = mutableListOf<FlightChain>()
        val found = LongArray(2)
        val threadStats = mutableListOf<Long>()
        synchronized(lock) {
            threadResults.forEach { (subOut, subFound) ->
                out.addAll(subOut)
                found[0] += subFound[0]
                threadStats.add(subFound[1])

                subFound.fill(0L)
                subOut.clear()
            }
        }
        out.sortWith(SearchUtils.routeComparator)
        if (out.size > SearchUtils.MAX_FLIGHTS) {
            out.subList(SearchUtils.MAX_FLIGHTS, out.size).clear()
        }

        return LightSearch(id, from, to, day, found[0], out.toList(), System.nanoTime() - start, threadStats)
    }

    private fun dfsCandidates(
        candidates: List<LightFlight>,
        to: Int,
        maxDepth: Int,
        out: MutableList<FlightChain>,
        found: LongArray,
        stack: LinkedStack<LightFlight>?,
        idStack: LinkedIntStack?,
    ) {
        fun addToResult(lightFlight: LightFlight) {
            val stack = LinkedStack(lightFlight, stack)
            val price = stack.price()
            if (found[0] < SearchUtils.MAX_FLIGHTS * SearchUtils.MAX_FLIGHTS || price <= out[SearchUtils.MAX_FLIGHTS - 1].price) {
                out.add(FlightChain(stack.toList()))
                if (out.size >= SearchUtils.MAX_FLIGHTS * SearchUtils.MAX_FLIGHTS) {
                    out.sortWith(SearchUtils.routeComparator)
                    out.subList(SearchUtils.MAX_FLIGHTS, out.size).clear()
                }
            }
            found[0] += 1
        }

        if (candidates.size > splitThreshold) {
            val mid = candidates.size / 2
            val left = Task(
                candidates.subList(0, mid),
                to,
                maxDepth,
                stack,
                idStack
            ).fork()
            val right = Task(
                candidates.subList(mid, candidates.size),
                to,
                maxDepth,
                stack,
                idStack
            ).fork()

            left.join()
            right.join()
            return
        }

        if (maxDepth == 1) {
            candidates.forEach {
                addToResult(it)
            }
            return
        }

        candidates.mapNotNull { lightFlight ->
            found[1] += 1
            if (lightFlight.to == to) {
                addToResult(lightFlight)
                return@mapNotNull null
            }
            if (lightFlight.to in idStack) {
                return@mapNotNull null
            }

            val nextCandidates = if (maxDepth == 2) {
                index.resolveEndCandidates(
                    lightFlight.to,
                    to,
                    startOffset = lightFlight.arr + SearchUtils.minOffset,
                    endOffset = lightFlight.arr + SearchUtils.maxOffset,
                )
            } else {
                index.resolveCandidates(
                    lightFlight.to,
                    startOffset = lightFlight.arr + SearchUtils.minOffset,
                    endOffset = lightFlight.arr + SearchUtils.maxOffset,
                )
            }
            Task(
                nextCandidates,
                to,
                maxDepth - 1,
                stack = LinkedStack(lightFlight, stack),
                idStack = LinkedIntStack(lightFlight.to, idStack)
            ).fork()
        }.forEach {
            it.join()
        }
    }

    inner class Task(
        private val candidates: List<LightFlight>,
        private val to: Int,
        private val maxDepth: Int,
        private val stack: LinkedStack<LightFlight>?,
        private val idStack: LinkedIntStack?,
    ) : ForkJoinTask<Unit>() {
        override fun getRawResult(): Unit = Unit

        override fun setRawResult(value: Unit) {
            throw UnsupportedOperationException()
        }

        override fun exec(): Boolean {
            dfsCandidates(
                candidates,
                to,
                maxDepth,
                localOut.get(),
                localFound.get(),
                stack,
                idStack
            )
            return true
        }
    }

    companion object {
        private val localOut = ThreadLocal.withInitial {
            mutableListOf<FlightChain>()
        }
        private val localFound = ThreadLocal.withInitial {
            LongArray(2)
        }

        operator fun invoke(index: IndexedSchedule, threadCount: Int, splitThreshold: Int): SplittingSearcher {
            val lock = Any()
            val threadResults: MutableList<Pair<MutableList<FlightChain>, LongArray>> = mutableListOf()
            val pool = ForkJoinPool(
                threadCount,
                { pool ->
                    object : ForkJoinWorkerThread(pool) {
                        override fun run() {
                            val res = localOut.get() to localFound.get()
                            synchronized(lock) {
                                threadResults.add(res)
                            }
                            super.run()
                        }
                    }
                }, null, false
            )

            return SplittingSearcher(index, splitThreshold, pool, threadResults, lock)
        }
    }
}