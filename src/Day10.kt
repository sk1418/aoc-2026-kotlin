import utils.*
import java.util.PriorityQueue
import kotlin.collections.ArrayDeque

// https://adventofcode.com/2026/day/10
fun main() {
    val today = "Day10"

    val input = readInput(today)
    val testInput = readTestInput(today)

    fun List<String>.toMatrix(): MatrixDay10 {
        val points = buildMap {
            forEachIndexed { y, line -> line.forEachIndexed { x, c -> put(x to y, c) } }
        }
        return MatrixDay10(this[0].lastIndex, this.lastIndex, points)
    }

    fun List<String>.toMatrixList(): List<MatrixDay10> = buildList {
        add(-1)
        addAll(this@toMatrixList.mapIndexedNotNull { index, line -> if (line.isNotEmpty()) null else index })
        add(this@toMatrixList.size)
    }.zipWithNext { start, end -> this.subList(start + 1, end) }.map { it.toMatrix() }


    fun part1(input: List<String>): Long {
        return input.toMatrixList().fold(1L) { acc, matrix -> acc * matrix.sumInstructions() }
    }

    fun part2(input: List<String>): Long {
        return input.toMatrixList().fold(1L) { acc, matrix -> acc * matrix.broadcastInstructions() }
    }

    chkTestInput(Part1, testInput, 48384L) { part1(it) }
    solve(Part1, input) { part1(it) }

    chkTestInput(Part2, testInput, 21L * 16 * 34) { part2(it) }
    solve(Part2, input) { part2(it) }
}

private class MatrixDay10(maxX: Int, maxY: Int, override val points: Map<Point, Char>) : Matrix<Char>(maxX, maxY, points) {
    val starts = points.filterValues { it == '@' }.keys.sortedBy { it.first }
    val ends = points.filterValues { it == 'S' }.keys.sortedBy { it.first }

    fun sumInstructions(): Long {
        check(starts.size == ends.size) { "There must be the same number of '@' and 'S' points" }
        return starts.zip(ends).sumOf { (start, end) -> findPath(start, end).size.toLong() - 1 }
    }

    fun findPath(start: Point, end: Point): List<Point> {
        val queue = ArrayDeque<Pair<Point, List<Point>>>()
        val visited = mutableSetOf<Point>()
        queue.add(start to listOf(start))
        while (queue.isNotEmpty()) {
            val (current, path) = queue.removeFirst()
            if (current == end) return path
            if (current in visited) continue
            visited.add(current)
            current.allAroundIn().filter { it.validAndExist() && points.getValue(it) != '#' }
                .forEach { neighbor -> queue.add(neighbor to path + neighbor) }
        }
        return emptyList()
    }

    // Part 2: each robot lives in its own sealed room, so no collisions. A* over the joint state (all robot
    // positions packed into one Long); heuristic = max over robot pairs of the exact pair-distance to both-sheltered.
    private class Room(val size: Int, val next: IntArray, val shelter: Int) {
        val pred = List(4) { d -> List(size) { to -> (0..<size).filter { next[it * 4 + d] == to }.toIntArray() } }
    }

    private fun room(start: Point): Room {
        val cells = mutableListOf(start)
        val index = mutableMapOf(start to 0)
        var k = 0
        while (k < cells.size) {
            cells[k++].allAdjacents(false).filter { it !in index && points[it] != '#' && it.validAndExist() }
                .forEach { index[it] = cells.size; cells += it }
        }
        val next = IntArray(cells.size * 4) { index[cells[it / 4].move(Direction.entries[it % 4])] ?: (it / 4) }
        return Room(cells.size, next, cells.indexOfFirst { points[it] == 'S' })
    }

    private fun pairDist(a: Room, b: Room): IntArray {
        val n = b.size
        val dist = IntArray(a.size * n) { Int.MAX_VALUE }
        val goal = a.shelter * n + b.shelter
        dist[goal] = 0
        val queue = ArrayDeque(listOf(goal))
        while (queue.isNotEmpty()) {
            val s = queue.removeFirst()
            for (d in 0..3) for (px in a.pred[d][s / n]) for (py in b.pred[d][s % n]) {
                val p = px * n + py
                if (dist[p] == Int.MAX_VALUE) {
                    dist[p] = dist[s] + 1; queue += p
                }
            }
        }
        return dist
    }

    fun broadcastInstructions(): Long {
        val rooms = starts.map { room(it) }
        val bits = rooms.map { maxOf(1, 32 - Integer.numberOfLeadingZeros(it.size - 1)) }
        val offsets = bits.runningFold(0) { acc, b -> acc + b }
        check(offsets.last() <= 63) { "State does not fit in a Long" }
        fun pos(s: Long, r: Int) = ((s shr offsets[r]) and ((1L shl bits[r]) - 1)).toInt()

        val pairs = rooms.indices.flatMap { i -> (i..rooms.lastIndex).map { j -> Triple(i, j, pairDist(rooms[i], rooms[j])) } }
        fun h(s: Long) = pairs.maxOf { (i, j, dist) -> dist[pos(s, i) * rooms[j].size + pos(s, j)] }
        fun step(s: Long, d: Int) = rooms.indices.fold(0L) { acc, r -> acc or (rooms[r].next[pos(s, r) * 4 + d].toLong() shl offsets[r]) }

        val best = hashMapOf(0L to 0) // every @ starts at cell 0 of its own room
        val queue = PriorityQueue<Pair<Int, Long>>(compareBy { it.first }) // (g + h, state)
        h(0L).takeIf { it != Int.MAX_VALUE }?.let { queue += it to 0L } ?: error("Unsolvable region")

        while (queue.isNotEmpty()) {
            val (f, s) = queue.poll()
            val g = best.getValue(s)
            val hs = h(s)
            if (g + hs != f) continue // stale entry
            if (hs == 0) return g.toLong()
            for (d in 0..3) {
                val n = step(s, d)
                val hn = h(n)
                if (hn == Int.MAX_VALUE || (best[n] ?: Int.MAX_VALUE) <= g + 1) continue
                best[n] = g + 1
                queue += (g + 1 + hn) to n
            }
        }
        error("Unsolvable region")
    }
}