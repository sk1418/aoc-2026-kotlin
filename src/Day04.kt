import utils.*

// https://adventofcode.com/2026/day/4
fun main() {
    val today = "Day04"

    val input = readInput(today)
    val testInput = readTestInput(today)
    val testInput2 = readInput("$today-test-part2")

    fun part1(input: List<String>) = input.sumOf { it.shortestMatchingPatternLength() }
    fun part2(input: List<String>) = input.joinToString(separator = "").shortestMatchingPatternLength()

    chkTestInput(Part1, testInput, 16) { part1(it) }
    solve(Part1, input) { part1(it) }

    chkTestInput(Part2, testInput2, 16) { part2(it) }
    solve(Part2, input) { part2(it) }
}

private fun String.shortestMatchingPatternLength(): Int = (1..length).firstOrNull { len ->
    (0..<len).all { r ->
        (r..<length step len)
            .map { this[it] }
            .filter { it != '?' }
            .distinct()
            .size <= 1
    }
} ?: length