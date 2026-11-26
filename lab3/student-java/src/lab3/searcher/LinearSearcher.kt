package lab3.searcher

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

        val out = mutableListOf<FlightChain>()
        val found = LongArray(2)
        dfs(
            fromId,
            day.days.inWholeMinutes.toInt(),
            (day + 1).days.inWholeMinutes.toInt() - 1,
            toId,
            SearchUtils.MAX_CHANGES,
            out,
            found,
        )
        out.sortWith(SearchUtils.routeComparator)
        if (out.size > SearchUtils.MAX_FLIGHTS) {
            out.subList(SearchUtils.MAX_FLIGHTS, out.size).clear()
        }
        return LightSearch(
            id,
            from,
            to,
            day,
            found[0],
            out,
            System.nanoTime() - start,
            listOf(found[0] + found[1])
        )
    }

    private fun dfs(
        id: Int,
        minTime: Int,
        maxTime: Int,
        to: Int,
        maxDepth: Int,
        out: MutableList<FlightChain>,
        found: LongArray,
        stack: MutableList<LightFlight> = mutableListOf(),
        idStack: MutableList<Int> = mutableListOf(),
    ) {
        found[1] += 1

        idStack.add(id)
        val candidates = if (maxDepth == 1) {
            index.resolveEndCandidates(
                id,
                to,
                startOffset = minTime,
                endOffset = maxTime,
            )
        } else {
            index.resolveCandidates(
                id,
                startOffset = minTime,
                endOffset = maxTime,
            )
        }
        for (lightFlight in candidates) {
            if (lightFlight.to == to) {
                stack.add(lightFlight)
                val price = stack.sumOf { it.basePrice }
                if (found[0] < SearchUtils.MAX_FLIGHTS * SearchUtils.MAX_FLIGHTS || price <= out[SearchUtils.MAX_FLIGHTS - 1].price) {
                    out.add(FlightChain(stack.toList()))
                    if (out.size >= SearchUtils.MAX_FLIGHTS * SearchUtils.MAX_FLIGHTS) {
                        out.sortWith(SearchUtils.routeComparator)
                        out.subList(SearchUtils.MAX_FLIGHTS, out.size).clear()
                    }
                }
                stack.removeLast()

                found[0] += 1
                continue
            }
            if (maxDepth == 1 || lightFlight.to in idStack) {
                found[1] += 1
                continue
            }
            stack.add(lightFlight)
            dfs(
                lightFlight.to,
                lightFlight.arr + SearchUtils.minOffset,
                lightFlight.arr + SearchUtils.maxOffset,
                to,
                maxDepth - 1,
                out,
                found,
                stack,
                idStack,
            )
            stack.removeLast()
        }

        idStack.removeLast()
    }
}