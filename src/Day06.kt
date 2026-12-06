import utils.*
import kotlin.math.roundToInt
import kotlin.math.sqrt

// https://adventofcode.com/2026/day/6
fun main() {
    val today = "Day06"

    val input = readInput(today)
    val testInput = readTestInput(today)

    fun part1(input: List<String>) = Day06(input).findTheMiddleOne()

    fun part2(input: List<String>): Pair<Int, Int> {
        //additional test/real input for part2
        val (targetNode, firstThreeNodeCoords) = if (input.size < 10) 7 to listOf(11 to 20, 10 to 22, 12 to 20) else 2026 to listOf(47 to 30, 29 to 59, 56 to 35)
        return Day06(input).findCoordForNode(targetNode, firstThreeNodeCoords)
    }

    chkTestInput(Part1, testInput, 6) { part1(it) }
    solve(Part1, input) { part1(it) }

    chkTestInput(Part2, testInput, 12 to 22) { part2(it) }
    solve(Part2, input) { part2(it) }
}

private class Day06(input: List<String>) {
    private val connPairs: MutableSet<Pair<Int, Int>> = input.flatMap { line ->
        val (s1: String, s2: String) = line.split("-", limit = 2)
        s2.split(",").map { s1.toInt() to it.toInt() }
    }.toMutableSet()

    private val pointConns: MutableMap<Int, MutableSet<Pair<Int, Int>>> =
        mutableMapOf<Int, MutableSet<Pair<Int, Int>>>().apply {
            connPairs.forEach { edge ->
                getOrPut(edge.first) { mutableSetOf() } += edge
                getOrPut(edge.second) { mutableSetOf() } += edge
            }
        }

    fun findTheMiddleOne(): Int {
        while (pointConns.size > 1) {
            val removed = pointConns.filterValues { it.size != 4 }
            val deadEdges = removed.values.flatten().toSet()
            pointConns -= removed.keys
            pointConns.values.forEach { it -= deadEdges }
        }
        return pointConns.keys.single()
    }

    fun findCoordForNode(id: Int, anchors: List<Pair<Int, Int>>): Pair<Int, Int> = buildGrid().flipAndRotateToMatch(anchors)[id]

    private fun buildGrid(): NotNullMap<Int, Pair<Int, Int>> {
        val adj = connPairs
            .flatMap { (u, v) -> listOf(u to v, v to u) }
            .groupBy({ it.first }, { it.second })
            .mapValues { it.value.toSet() }
        val n = sqrt(adj.size.toDouble()).roundToInt()
        require(n * n == adj.size) { "node count ${adj.size} is not N x N" }

        val grid = Array(n) { IntArray(n) }
        val placed = mutableSetOf<Int>()
        fun place(r: Int, c: Int, id: Int) {
            grid[r][c] = id; placed += id
        }

        fun next(from: Int, accept: (Int) -> Boolean) =
            requireNotNull(adj.getValue(from).firstOrNull { it !in placed && accept(it) }) { "no next node after $from" }

        val isBorder = { id: Int -> adj.getValue(id).size <= 3 }

        place(0, 0, adj.entries.first { it.value.size == 2 }.key)
        for (c in 1..<n) place(0, c, next(grid[0][c - 1], isBorder))
        for (r in 1..<n) place(r, 0, next(grid[r - 1][0], isBorder))
        for (r in 1..<n) for (c in 1..<n)
            place(r, c, next(grid[r - 1][c]) { it in adj.getValue(grid[r][c - 1]) })

        return buildMap {
            grid.forEachIndexed { r, row -> row.forEachIndexed { c, id -> put(id, c to r) } }
        }.toNotNullMap()
    }

    // rotate/flip + translate so nodes 1..3 land on anchors
    private fun NotNullMap<Int, Pair<Int, Int>>.flipAndRotateToMatch(anchors: List<Pair<Int, Int>>): NotNullMap<Int, Pair<Int, Int>> {
        val m = values.maxOf { it.first }
        val transforms = listOf<(Pair<Int, Int>) -> Pair<Int, Int>>(
            { (x, y) -> x to y }, { (x, y) -> (m - y) to x },
            { (x, y) -> (m - x) to (m - y) }, { (x, y) -> y to (m - x) },
            { (x, y) -> (m - x) to y }, { (x, y) -> x to (m - y) },
            { (x, y) -> y to x }, { (x, y) -> (m - y) to (m - x) },
        )
        return transforms.firstNotNullOfOrNull { tr ->
            val (tx, ty) = tr(this[1])
            val (ax, ay) = anchors[0]
            val move = { p: Pair<Int, Int> -> tr(p).let { (x, y) -> (x + ax - tx) to (y + ay - ty) } }
            if (anchors.withIndex().all { (i, a) -> move(this[i + 1]) == a }) mapValues { move(it.value) } else null
        }?.toNotNullMap() ?: error("no rotation/flip matches $anchors")
    }
}