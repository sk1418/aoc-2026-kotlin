import utils.*

// https://adventofcode.com/2026/day/1
fun main() {
    val today = "Day01"

    val input = readInput(today)
    val testInput = readTestInput(today)

    fun solveDay01(input: List<Int>, mostCommon: Boolean = true) = input.groupingBy { it }.eachCount().entries.sortedBy { it.value }
        .let { if (mostCommon) it.takeLast(3) else it.take(3) }
        .fold(1) { acc, (n, _) -> acc * n }

    fun part1(input: List<String>): Int = solveDay01(input.map { it.toInt() })

    fun part2(input: List<String>): Int = solveDay01(input.map { it.toInt() }, false)

    chkTestInput(Part1, testInput, 186276) { part1(it) }
    solve(Part1, input) { part1(it) }

    chkTestInput(Part2, testInput, 193050) { part2(it) }
    solve(Part2, input) { part2(it) }
}