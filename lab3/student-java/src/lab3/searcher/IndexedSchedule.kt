package lab3.searcher

import lab3.Schedule

class IndexedSchedule(
    val schedule: Schedule,
) {
    private val timeOrdered: Array<IntArray>
    private val lightFlights: Array<Array<LightFlight>>
    private val deps: IntArray

    init {
        val timeOrdered = Array<MutableList<Pair<Int, Int>>>(schedule.nAirports) { mutableListOf() }
        for (flightId in 0 until schedule.nFlights) {
            val from = schedule.from(flightId)
            val dep = schedule.dep(flightId)
            timeOrdered[from].add(flightId to dep)
        }
        for (fromA in timeOrdered) {
            fromA.sortBy { (_, dep) -> dep }
        }
        val lightFlights = Array(timeOrdered.size) { from ->
            val ids = timeOrdered[from]
            Array(ids.size) {
                val id = ids[it].first
                LightFlight(
                    id,
                    schedule.to(id),
                    schedule.dep(id),
                    schedule.arr(id),
                    schedule.price(id),
                )
            }
        }
        this.timeOrdered = timeOrdered.map { arr -> arr.map { it.first }.toIntArray() }.toTypedArray()
        this.lightFlights = lightFlights
        this.deps = IntArray(schedule.nFlights) { schedule.dep(it) }
    }

    fun resolveCandidates(
        fromId: Int,
        startOffset: Int,
        endOffset: Int,
    ): List<LightFlight> {
        val target = timeOrdered[fromId]
        val lo = binarySearch(0, target.size) {
            deps[target[it]] >= startOffset
        }
        val hi = binarySearch(0, target.size) {
            deps[target[it]] > endOffset
        }
        return lightFlights[fromId].asList().subList(lo, hi)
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
