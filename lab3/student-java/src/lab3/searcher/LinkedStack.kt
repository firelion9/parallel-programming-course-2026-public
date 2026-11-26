package lab3.searcher

class LinkedStack<T>(val value: T, val prev: LinkedStack<T>?)

// Mom, can we have Valhalla?
// No. There is Valhalla at home
// Valhalla at home:
class LinkedIntStack(val value: Int, val prev: LinkedIntStack?)

fun <T> LinkedStack<T>?.toList(): List<T> = buildList {
    var ptr = this@toList
    while (ptr != null) {
        add(ptr.value)
        ptr = ptr.prev
    }
    reverse()
}

operator fun LinkedIntStack?.contains(x: Int): Boolean {
    var ptr = this
    while (ptr != null) {
        if (ptr.value == x) return true
        ptr = ptr.prev
    }
    return false
}

operator fun LinkedStack<LightFlight>?.contains(x: Int): Boolean {
    var ptr = this
    while (ptr != null) {
        if (ptr.value.arr == x) return true
        ptr = ptr.prev
    }
    return false
}

fun LinkedStack<LightFlight>?.price(): Int {
    var ptr = this
    var res = 0
    while (ptr != null) {
        res += ptr.value.basePrice
        ptr = ptr.prev
    }
    return res
}
