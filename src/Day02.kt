import utils.*

// https://adventofcode.com/2026/day/2
fun main() {
    val today = "Day02"

    val input = readInput(today)
    val testInput = readTestInput(today)
    val testInput2 = readInput("$today-test-part2")

    fun part1(input: List<String>) = Day02(input.first()).travel1()

    fun part2(input: List<String>) = Day02(input.first()).travel2()

    chkTestInput(Part1, testInput, 30) { part1(it) }
    solve(Part1, input) { part1(it) }

    chkTestInput(Part2, testInput2, 33) { part2(it) }
    solve(Part2, input) { part2(it) }
}

private data class Day02(val program: String) {
    fun travel1(): Int {
        val waypoints = "roygbv"
        return program.map { waypoints.indexOf(it) }.sumDistance(waypoints)
    }

    private fun List<Int>.sumDistance(waypoints: String): Int {
        val waypointsSize = waypoints.length
        var current = waypoints.indexOf('r')
        return sumOf { idx -> ((idx - current - 1).mod(waypointsSize) + 1).also { current = idx } }
    }

    //part2
    fun travel2(): Int {
        val waypoints = "oygbvr"
        return program.map { waypoints.indexOf(it) }.sortedDescending().sumDistance(waypoints)
    }
}