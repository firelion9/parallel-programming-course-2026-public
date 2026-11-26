package lab3.searcher

import lab3.Schedule
import lab3.Search

class FlightChain(val flights: List<LightFlight>) {
    val price: Int
    val time: Int
    init {
        if (flights.isEmpty()) {
            price = 0
            time = 0
        } else {
            var price = 0
            for (i in 0 until flights.size) {
                price += flights[i].basePrice
            }
            this.price = price
            this.time = flights[flights.size - 1].arr - flights[0].dep
        }
    }
    fun toRoute(index: IndexedSchedule): Search.Route = Search.Route(flights.map { index.schedule.flight(it.id) })
}
