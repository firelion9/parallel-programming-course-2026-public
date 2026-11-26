package lab3

import lab3.searcher.ForkingSearcher
import lab3.searcher.IndexedSchedule
import lab3.searcher.LinearSearcher
import lab3.searcher.RouteSearcher
import lab3.searcher.SearchUtils
import lab3.searcher.SplittingSearcher
import java.io.File
import java.nio.file.Path
import kotlin.system.exitProcess

enum class ReportKind {
    RESULTS, STATS, REPORT
}

fun main(args: Array<String>) {
    val input = args[0]
    val reportKind = ReportKind.valueOf(args[1].uppercase())
    val searcherConstructor: (IndexedSchedule) -> RouteSearcher = when (args[2]) {
        "linear" -> { index ->
            LinearSearcher(index)
        }

        "forking" -> {
            val nThreads = args[3].toInt();

            { index ->
                ForkingSearcher(index, nThreads)
            }
        }

        "splitting" -> {
            val nThreads = args[3].toInt()
            val splitThreshold = args[4].toInt();

            { index ->
                SplittingSearcher(index, nThreads, splitThreshold)
            }
        }

        else -> {
            println("Unknown searcher")
            exitProcess(1)
        }
    }
    val index = IndexedSchedule(Schedule.open(Path.of("schedule.bin")))
    val searcher = searcherConstructor(index)

    var id = 0L

    data class Task(val line: String, val id: Long, val from: String, val to: String, val day: Int)

    val quires = File(input).readLines().map { line ->
        val (from, to, dayStr) = line.split(' ')
        Task(line, ++id, from, to, dayStr.toInt())
    }

    quires.forEach { (line, id, from, to, day) ->
        when (reportKind) {
            ReportKind.RESULTS -> {
                val all = searcher.search(id, from, to, day)
                println("Q$id $line count=${all.routeCount} ms=${all.nanoDuration / 1_000_000}")
                all.topRoutes.forEach { route ->
                    println("  ${route.price} ${route.time} ${route.flights.joinToString("-") { it.id.toString() }}")
                }
            }

            ReportKind.STATS -> {
                val all = searcher.search(id, from, to, day)
                println(all.threadStats.joinToString(","))
            }

            ReportKind.REPORT -> {
                repeat(2) {
                    searcher.search(id, from, to, day)
                }
                val results = (0 until 5).map {
                    searcher.search(id, from, to, day)
                }
                val medianResult = results.sortedBy { it.nanoDuration }[2]
                val medianTime = medianResult.nanoDuration
                val threadWork = medianResult.threadStats.joinToString(",")
                println("$from,$to,$day,${args[2]},${args.getOrNull(3) ?: ""},${args.getOrNull(4) ?: ""},$medianTime,$threadWork")
            }
        }
    }
}