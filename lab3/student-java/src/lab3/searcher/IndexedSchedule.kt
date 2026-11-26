package lab3.searcher

import lab3.Schedule

class IndexedSchedule(
    val schedule: Schedule,
) {
    private val lightFlights: Array<LightFlight>
    private val fromDeps: Array<IntArray>
    private val fromFlightsDepOrdered: Array<Array<LightFlight>>

    private val fromToDeps: Array<Array<IntArray>>
    private val fromToFlightsDepOrdered: Array<Array<Array<LightFlight>>>
    private val deps: IntArray

    init {
        lightFlights = Array(schedule.nFlights) { id ->
            LightFlight(
                id,
                schedule.from(id),
                schedule.to(id),
                schedule.dep(id),
                schedule.arr(id),
                schedule.price(id),
            )
        }

        val timeOrdered = Array(schedule.nAirports) { mutableListOf<LightFlight>() }

        val flightsFromTo = Array(schedule.nAirports) {
            Array(schedule.nAirports) {
                mutableListOf<LightFlight>()
            }
        }
        for (flightId in 0 until schedule.nFlights) {
            val flight = lightFlights[flightId]
            val from = flight.from
            val to = flight.to
            timeOrdered[from].add(flight)
            flightsFromTo[from][to].add(flight)
        }
        for (fromA in timeOrdered) {
            fromA.sortBy { it.dep }
        }
        for (fromA in flightsFromTo) {
            for (toA in fromA) {
                toA.sortBy { it.dep }
            }
        }
        this.fromDeps = timeOrdered.map { arr -> arr.map { it.dep }.toIntArray() }.toTypedArray()
        this.fromFlightsDepOrdered = timeOrdered.map { fromA -> fromA.toTypedArray() }.toTypedArray()
        this.fromToDeps =
            flightsFromTo.map { fromA -> fromA.map { toA -> toA.map { it.dep }.toIntArray() }.toTypedArray() }
                .toTypedArray()
        this.fromToFlightsDepOrdered =
            flightsFromTo.map { fromA -> fromA.map { it.toTypedArray() }.toTypedArray() }.toTypedArray()
        this.deps = IntArray(schedule.nFlights) { lightFlights[it].dep }
    }

    fun resolveCandidates(
        fromId: Int,
        startOffset: Int,
        endOffset: Int,
    ): List<LightFlight> {
        val target = fromDeps[fromId]
        val lo = binarySearch(0, target.size) {
            target[it] >= startOffset
        }
        val hi = binarySearch(0, target.size) {
            target[it] > endOffset
        }
        return fromFlightsDepOrdered[fromId].asList().subList(lo, hi)
    }

    fun resolveEndCandidates(
        fromId: Int,
        toId: Int,
        startOffset: Int,
        endOffset: Int,
    ): List<LightFlight> {
        val target = fromToDeps[fromId][toId]
        val lo = binarySearch(0, target.size) {
            target[it] >= startOffset
        }
        val hi = binarySearch(0, target.size) {
            target[it] > endOffset
        }
        return fromToFlightsDepOrdered[fromId][toId].asList().subList(lo, hi)
    }

    companion object {
        // returns first index where check == true
        private inline fun binarySearch(l: Int, r: Int, check: (Int) -> Boolean): Int {
            var l = l
            var r = r
            while (l < r) {
                val m = (l + r) ushr 1
                if (check(m)) r = m
                else l = m + 1
            }

            return l
        }
    }
}
