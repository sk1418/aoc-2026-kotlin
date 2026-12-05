import utils.*

// https://adventofcode.com/2026/day/5
fun main() {
    val today = "Day05"

    val input = readInput(today)
    val testInput = readTestInput(today)

    fun part1(input: List<String>) = Day05(input.first()).sumNumbersByMax3Buttons()
    fun part2(input: List<String>) = Day05(input.first()).sumNumbersLessThan10k()

    chkTestInput(Part1, testInput, 4268) { part1(it) }
    solve(Part1, input) { part1(it) }

    chkTestInput(Part2, testInput, 35332647) { part2(it) }
    solve(Part2, input) { part2(it) }
}

private data class Day05(val buttons: String) {

    private val ops = buttons.replace("[", "").replace("]", "").split(" ").map {
        when {
            it.length == 1 -> { n: Int -> if (n == 0) it.toInt() else n * 10 + it.toInt() }
            it == "bksp" -> { n: Int -> n / 10 }
            it.startsWith("*") -> { n: Int -> n * it.drop(1).toInt() }
            it.startsWith("/") -> { n: Int -> n / it.drop(1).toInt() }
            it == "oct" -> { n: Int -> n.toString(8).toInt() }
            "->" in it -> { n: Int -> it.split("->").let { (a, b) -> "$n".replace(a, b).toInt() } }
            else -> error("Unknown operation: $it")
        }
    }

    // brute force 😳
    fun sumNumbersByMax3Buttons(): Int {
        val numbers = mutableSetOf<Int>()
        val l = ops + ops + ops
        (0..3).flatMap { x -> l.permutations(x) }.forEach { ops ->
            var n = 0
            ops.forEach { op -> n = op(n) }
            numbers.add(n)
        }
        return numbers.sum()
    }

    //BFS
    fun sumNumbersLessThan10k(): Int {
        val results = mutableListOf(0)
        val numbers = mutableSetOf(0)
        while (results.isNotEmpty()) {
            val cur = results.removeFirst()
            ops.map { op -> op(cur) }.filter { it < 10000}.forEach { n ->
                if (n !in numbers) {
                    numbers += n
                    results += n
                }
            }
        }
        return numbers.sum()
    }
}