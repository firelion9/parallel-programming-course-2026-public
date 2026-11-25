package lab3.searcher

import java.util.Arrays
import java.util.PriorityQueue
import kotlin.time.Duration.Companion.hours

object SearchUtils {
    val routeComparator: Comparator<FlightChain> = Comparator
        .comparing<FlightChain, _> { it.price }
        .thenComparing { it.time }
        .thenComparing {
            it.flights.getOrNull(0)?.id ?: 0
        }
        .thenComparing {
            it.flights.getOrNull(1)?.id ?: 0
        }
        .thenComparing {
            it.flights.getOrNull(2)?.id ?: 0
        }


    fun resultsPriorityQueue(): PriorityQueue<FlightChain> {
        return PriorityQueue(routeComparator.reversed())
    }

    val minOffset = 1.hours.inWholeMinutes.toInt()
    val maxOffset = 6.hours.inWholeMinutes.toInt()

    const val MAX_CHANGES = 3
    const val MAX_FLIGHTS = 10
}

