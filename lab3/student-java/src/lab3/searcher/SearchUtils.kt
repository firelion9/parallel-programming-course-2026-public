package lab3.searcher

import java.util.Arrays
import java.util.PriorityQueue
import kotlin.time.Duration.Companion.hours

object SearchUtils {
    val routeComparator: Comparator<FlightChain> = Comparator<FlightChain> { a, b ->
        var c = a.price.compareTo(b.price)
        if (c != 0) return@Comparator c
        c = a.time.compareTo(b.time)
        if (c != 0) return@Comparator c
        c = (a.flights.getOrNull(0)?.id ?: 0)
            .compareTo((b.flights.getOrNull(0)?.id ?: 0))
        if (c != 0) return@Comparator c
        c = (a.flights.getOrNull(1)?.id ?: 0)
            .compareTo((b.flights.getOrNull(1)?.id ?: 0))
        if (c != 0) return@Comparator c
        c = (a.flights.getOrNull(2)?.id ?: 0)
            .compareTo((b.flights.getOrNull(2)?.id ?: 0))
        return@Comparator c
    }

    fun resultsPriorityQueue(): PriorityQueue<FlightChain> {
        return PriorityQueue(routeComparator.reversed())
    }

    val minOffset = 1.hours.inWholeMinutes.toInt()
    val maxOffset = 6.hours.inWholeMinutes.toInt()

    const val MAX_CHANGES = 3
    const val MAX_FLIGHTS = 10
}

