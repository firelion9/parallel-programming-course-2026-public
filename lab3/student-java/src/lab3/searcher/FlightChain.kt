package lab3.searcher

import lab3.Schedule
import lab3.Search

class FlightChain(val flights: List<LightFlight>) {
    val price = flights.sumOf { it.basePrice }
    val time = (flights.lastOrNull()?.arr ?: 0) - (flights.firstOrNull()?.dep ?: 0)

    fun toRoute(index: IndexedSchedule): Search.Route = Search.Route(flights.map { index.schedule.flight(it.id) })
}
