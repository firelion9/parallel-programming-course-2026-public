package lab3.searcher

import java.util.PriorityQueue
import kotlin.time.Duration.Companion.days

class LinearSearcher(
    val index: IndexedSchedule,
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

        val out = SearchUtils.resultsPriorityQueue()
        val found = LongArray(1)
        dfs(
            fromId,
            day.days.inWholeMinutes.toInt(),
            toId,
            SearchUtils.MAX_CHANGES,
            out,
            found,
            0,
            1.days.inWholeMinutes.toInt() - 1
        )
        return LightSearch(id, from, to, day, found[0], out.toList(), System.nanoTime() - start)
    }

    private fun dfs(
        id: Int,
        time: Int,
        to: Int,
        maxDepth: Int,
        out: PriorityQueue<FlightChain>,
        found: LongArray,
        minWait: Int = SearchUtils.minOffset,
        maxWait: Int = SearchUtils.maxOffset,
        stack: MutableList<LightFlight> = mutableListOf(),
        idStack: MutableList<Int> = mutableListOf(),
    ) {
        if (id == to) {
            out.add(FlightChain(stack.toList()))
            if (out.size > SearchUtils.MAX_FLIGHTS) out.poll()
            found[0] += 1
            return
        }
        if (maxDepth <= 0) return
        if (idStack.any { it == id }) return

        idStack.add(id)
        val candidates = index.resolveCandidates(
            id,
            startOffset = time + minWait,
            endOffset = time + maxWait,
        )
        for (lightFlight in candidates) {
            stack.add(lightFlight)
            dfs(lightFlight.to, lightFlight.arr, to, maxDepth - 1, out, found, stack = stack, idStack = idStack)
            stack.removeLast()
        }

        idStack.removeLast()
    }
}