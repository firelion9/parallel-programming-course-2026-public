package lab3.searcher

import lab3.Search

data class LightSearch(
    val id: Long,
    val from: String,
    val to: String,
    val day: Int,
    val routeCount: Long,
    val topRoutes: List<FlightChain>,
    val nanoDuration: Long,
    val threadStats: List<Long>,
) {
    fun toSearch(index: IndexedSchedule): Search = Search(
        id,
        from,
        to,
        day,
        topRoutes.map { r -> Search.Route(r.flights.map { index.schedule.flight(it.id) }) },
        nanoDuration
    )
}