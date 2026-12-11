import utils.*
import utils.Direction.*

// https://adventofcode.com/2026/day/9
fun main() {
    val today = "Day09"

    val input = readInput(today)
    val testInput = readTestInput(today)

    fun part1(input: List<String>): Long = Day09(input).printTime()

    fun part2(input: List<String>): Long = Day09(input).loopPrintTime()

    chkTestInput(Part1, testInput, 290521L) { part1(it) }
    solve(Part1, input) { part1(it) }

    chkTestInput(Part2, testInput, 662985L) { part2(it) }
    solve(Part2, input) { part2(it) }
}

private class Day09(private val input: List<String>) {
    private val shapes = mapOf(
        '|' to (Up to Down),
        '-' to (Left to Right),
        'F' to (Down to Right),
        '7' to (Down to Left),
        'L' to (Up to Right),
        'J' to (Up to Left),
    )
    private val times = mapOf('|' to 2, '-' to 3, 'F' to 5, '7' to 7, 'L' to 11, 'J' to 13)
    private val candidates = buildMap<Point, Set<Char>> {
        input.forEachIndexed { y, row ->
            row.forEachIndexed { x, tile ->
                when (tile) {
                    '#' -> Unit
                    '.' -> put(x to y, shapes.keys)
                    else -> {
                        require(tile in shapes) { "Unknown tile: $tile" }
                        put(x to y, setOf(tile))
                    }
                }
            }
        }
    }.toMutableMap()

    private fun connects(shape: Char, direction: Direction): Boolean =
        shapes.getValue(shape).let { (a, b) -> direction == a || direction == b }

    fun printTime(): Long {
        val queue = ArrayDeque(candidates.keys)
        while (queue.isNotEmpty()) {
            val point = queue.removeFirst()
            val current = candidates.getValue(point)
            val possible = current.filterTo(mutableSetOf()) { shape ->
                Direction.entries.all { direction ->
                    val connects = connects(shape, direction)
                    val neighbor = candidates[point.move(direction)]
                    neighbor?.any { other -> connects(other, direction.opposite()) == connects } ?: !connects
                }
            }
            check(possible.isNotEmpty()) { "No valid trace at $point" }
            if (possible != current) {
                candidates[point] = possible
                for (direction in Direction.entries) {
                    val neighbor = point.move(direction)
                    if (neighbor in candidates) queue.addLast(neighbor)
                }
            }
        }

        return candidates.entries.sumOf { (point, possible) ->
            val time = possible.singleOrNull()?.let { times.getValue(it) } ?: 0
            time * (1L + point.second + 1000L * point.first)
        }
    }

    // Part 2: edge-based search. Each cell needs exactly 2 "on" edges, and no "on" edge may close a loop early.
    private val w = input[0].length
    private val cellCount = input.sumOf { row -> row.count { it != '#' } }

    private fun neighbor(i: Int, d: Direction): Int? {
        val (x, y) = (i % w to i / w).move(d)
        return if (y in input.indices && x in 0..<w && input[y][x] != '#') y * w + x else null
    }

    private fun edgeId(i: Int, d: Direction) = when (d) {
        Right -> 2 * i
        Down -> 2 * i + 1
        Left -> 2 * (i - 1)
        Up -> 2 * (i - w) + 1
    }

    private fun cellsOf(e: Int) = (e / 2).let { it to if (e % 2 == 0) it + 1 else it + w }

    private inner class State(val edge: IntArray, val end: IntArray, val deg: IntArray, var on: Int) {
        val queue = ArrayDeque<Int>()
        fun copy() = State(edge.copyOf(), end.copyOf(), deg.copyOf(), on)

        fun setOff(e: Int): Boolean {
            if (edge[e] != UNKNOWN) return edge[e] == OFF
            edge[e] = OFF
            cellsOf(e).let { (a, b) -> queue += a; queue += b }
            return true
        }

        fun setOn(e: Int): Boolean {
            if (edge[e] != UNKNOWN) return edge[e] == ON
            val (a, b) = cellsOf(e)
            if (deg[a] == 2 || deg[b] == 2) return false
            val ea = end[a]
            val eb = end[b]
            val closing = ea == b
            if (closing && on + 1 != cellCount) return false
            edge[e] = ON
            on++; deg[a]++; deg[b]++
            queue += a; queue += b
            if (!closing) {
                end[ea] = eb; end[eb] = ea
                // joining ea-eb directly would close a loop: only allowed as the very last edge
                val d = Direction.entries.firstOrNull { neighbor(ea, it) == eb && edge[edgeId(ea, it)] == UNKNOWN }
                if (d != null && on + 1 != cellCount && !setOff(edgeId(ea, d))) return false
            }
            return true
        }

        fun propagate(): Boolean {
            while (queue.isNotEmpty()) {
                val c = queue.removeFirst()
                val unknown = Direction.entries.filter { neighbor(c, it) != null }
                    .map { edgeId(c, it) }.filter { edge[it] == UNKNOWN }
                when {
                    deg[c] + unknown.size < 2 -> return false
                    unknown.isEmpty() -> Unit
                    deg[c] == 2 -> if (!unknown.all { setOff(it) }) return false
                    deg[c] + unknown.size == 2 -> if (!unknown.all { setOn(it) }) return false
                }
            }
            return true
        }
    }

    private fun search(s: State): State? {
        if (!s.propagate()) return null
        if (s.on == cellCount) return s
        val e = s.edge.indexOfFirst { it == UNKNOWN }
        s.copy().takeIf { it.setOn(e) }?.let { search(it) }?.let { return it }
        return s.copy().takeIf { it.setOff(e) }?.let { search(it) }
    }

    fun loopPrintTime(): Long {
        val size = w * input.size
        val edge = IntArray(2 * size) { OFF }
        val state = State(edge, IntArray(size) { it }, IntArray(size), 0)
        val cells = (0..<size).filter { input[it / w][it % w] != '#' }
        for (i in cells) for (d in listOf(Right, Down)) if (neighbor(i, d) != null) edge[edgeId(i, d)] = UNKNOWN
        for (i in cells) {
            val tile = input[i / w][i % w]
            if (tile == '.') continue
            for (d in Direction.entries) {
                val connects = connects(tile, d)
                val n = neighbor(i, d)
                check(n != null || !connects) { "Trace at $i points outside board" }
                if (n != null) check(if (connects) state.setOn(edgeId(i, d)) else state.setOff(edgeId(i, d)))
            }
        }
        state.queue += cells
        val solved = checkNotNull(search(state)) { "No single loop found" }

        return cells.sumOf { i ->
            val dirs = Direction.entries.filter { neighbor(i, it) != null && solved.edge[edgeId(i, it)] == ON }
            val shape = shapes.entries.first { (_, pair) -> pair.first in dirs && pair.second in dirs }.key
            times.getValue(shape) * (1L + i / w + 1000L * (i % w))
        }
    }
}

private const val UNKNOWN = 0
private const val ON = 1
private const val OFF = -1