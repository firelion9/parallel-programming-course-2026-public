package lab3.searcher

import lab3.Search

interface RouteSearcher {
    fun search(id: Long, from: String, to: String, day: Int): LightSearch
}
