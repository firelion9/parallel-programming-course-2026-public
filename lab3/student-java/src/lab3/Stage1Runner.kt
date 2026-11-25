package lab3

import lab3.searcher.*
import java.io.File
import java.nio.file.Path

fun main(args: Array<String>) {
    val index = IndexedSchedule(Schedule.open(Path.of("schedule.bin")))
    val searcher = LinearSearcher(index)
    File(args[0]).inputStream().bufferedReader().useLines { lines ->
        var id = 0L
        lines.forEach { line ->
            val (from, to, dayStr) = line.split(' ')
            val all = searcher.search(id++, from, to, dayStr.toInt())
            val best = SearchUtils.resultsPriorityQueue()
            all.topRoutes.forEach {
                best.add(it)
                if (best.size > SearchUtils.MAX_FLIGHTS) best.poll()
            }
            val bestList = best.toList().sortedWith(SearchUtils.routeComparator)

            println("Q$id $line count=${all.routeCount} ms=${all.nanoDuration / 1_000_000}")
            bestList.forEach { route ->
                println("  ${route.price} ${route.time} ${route.flights.joinToString("-") { it.id.toString() }}")
            }
        }
    }
}