import utils.*

// https://adventofcode.com/2026/day/3
fun main() {
    val today = "Day03"

    val input = readInput(today)
    val testInput = readTestInput(today)
    fun List<String>.extractPoints(): List<Point> = buildList {
        this@extractPoints.forEachIndexed { y, line -> line.forEachIndexed { x, c -> if (c == '#') add(x to y) } }
    }

    fun part1(input: List<String>) = Day03(input.extractPoints()).countSquares()

    fun part2(input: List<String>) = Day03(input.extractPoints()).countSquares(alignedOnly = false)

    chkTestInput(Part1, testInput, 5) { part1(it) }
    solve(Part1, input) { part1(it) }

    chkTestInput(Part2, testInput, 6) { part2(it) }
    solve(Part2, input) { part2(it) }
}

private class Day03(val points: List<Point>) {
    fun countSquares(alignedOnly: Boolean = true): Int {
        var total = 0

        for (i in points.indices) {
            val (x1, y1) = points[i]
            for (j in i + 1..points.lastIndex) {
                val (x2, y2) = points[j]
                val dx = x2 - x1
                val dy = y2 - y1

                if (alignedOnly && dx != 0 && dy != 0) {
                    continue
                }

                // rotate (dx, dy) by +90 degrees -> (-dy, dx)
                val c1 = (x1 - dy) to (y1 + dx)
                val d1 = (x2 - dy) to (y2 + dx)
                if (c1 in points && d1 in points)
                    total++

                // rotate (dx, dy) by -90 degrees -> (dy, -dx)
                val c2 = (x1 + dy) to (y1 - dx)
                val d2 = (x2 + dy) to (y2 - dx)
                if (c2 in points && d2 in points)
                    total++
            }
        }

        // Each of the 4 edges of a square is visited once across all pairs, so divided by 4!!
        return total / 4
    }
}