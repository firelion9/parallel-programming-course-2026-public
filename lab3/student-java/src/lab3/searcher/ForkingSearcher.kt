package lab3.searcher

import java.util.PriorityQueue
import java.util.concurrent.ForkJoinPool
import java.util.concurrent.ForkJoinTask
import java.util.concurrent.ForkJoinWorkerThread
import kotlin.collections.removeLast
import kotlin.collections.sortWith
import kotlin.collections.sumOf
import kotlin.collections.toList
import kotlin.time.Duration.Companion.days

class ForkingSearcher private constructor(
    private val index: IndexedSchedule,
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

        pool.invoke(
            Task(
                fromId,
                day.days.inWholeMinutes.toInt(),
                (day + 1).days.inWholeMinutes.toInt() - 1,
                toId,
                SearchUtils.MAX_CHANGES,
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

        return LightSearch(id, from, to, day, found[0], out, System.nanoTime() - start, threadStats)
    }

    private fun dfs(
        id: Int,
        minTime: Int,
        maxTime: Int,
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

        found[1] += 1

        val idStack = LinkedIntStack(id, idStack)

        if (maxDepth == 1) {
            val candidates = index.resolveEndCandidates(
                id,
                to,
                startOffset = minTime,
                endOffset = maxTime,
            )

            for (lightFlight in candidates) {
                if (lightFlight.to == to) {
                    addToResult(lightFlight)
                    continue
                }

                found[1] += 1
            }
        } else {
            val candidates = index.resolveCandidates(
                id,
                startOffset = minTime,
                endOffset = maxTime,
            )
            candidates.mapNotNull { lightFlight ->
                when (lightFlight.to) {
                    in idStack -> null
                    to -> {
                        addToResult(lightFlight)
                        null
                    }
                    else -> Task(
                        lightFlight.to,
                        lightFlight.arr + SearchUtils.minOffset,
                        lightFlight.arr + SearchUtils.maxOffset,
                        to,
                        maxDepth - 1,
                        stack = LinkedStack(lightFlight, stack),
                        idStack = idStack
                    ).fork()
                }
            }.forEach {
                it.join()
            }
        }
    }

    inner class Task(
        private val id: Int,
        private val minTime: Int,
        private val maxTime: Int,
        private val to: Int,
        private val maxDepth: Int,
        private val stack: LinkedStack<LightFlight>? = null,
        private val idStack: LinkedIntStack? = LinkedIntStack(id, null),
    ) : ForkJoinTask<Unit>() {
        override fun getRawResult(): Unit = Unit

        override fun setRawResult(value: Unit) {
            throw UnsupportedOperationException()
        }

        override fun exec(): Boolean {
            dfs(
                id,
                minTime,
                maxTime,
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

        operator fun invoke(index: IndexedSchedule, threadCount: Int): ForkingSearcher {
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

            return ForkingSearcher(index, pool, threadResults, lock)
        }
    }
}