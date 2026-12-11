import utils.*
import java.util.*
import kotlin.math.absoluteValue

// https://adventofcode.com/2026/day/11
fun main() {
    val today = "Day11"

    val input = readInput(today)
    val testInput = readTestInput(today)

    fun part1(input: List<String>): Long {
        return Day11(input).part1()
    }

    fun part2(input: List<String>): Long {
        return Day11(input).part2(2026L)
    }

    chkTestInput(Part1, testInput, 3545L) { part1(it) }
    solve(Part1, input) { part1(it) }

    chkTestInput(Part2, testInput, 40L) { part2(it) }
    solve(Part2, input) { part2(it) }
}

private class Day11(input: List<String>) {
    private data class Instr(val isPlus: Boolean, val v: Long, val range: LongRange) {
        fun apply(acc: Long) = if (isPlus) acc + v else v - acc
    }

    private val inf = Long.MAX_VALUE

    private val instructions = input.map { line ->
        val opStr = line.substringBefore(" if ")
        val condStr = line.substringAfter(" if ", "")
        val y = condStr.substringAfterLast(" ").toLongOrNull()
        val isPlus = "acc + " in opStr
        val v = if (isPlus) opStr.substringAfter("acc + ").toLong() else opStr.split(" ")[2].toLong()
        val range = when {
            y == null -> -inf..inf
            "<" in condStr -> -inf..<y
            else -> y + 1..inf
        }
        Instr(isPlus, v, range)
    }

    fun part1(start: Long = 2026L): Long =
        instructions.fold(start) { acc, ins -> if (acc in ins.range) ins.apply(acc) else acc }

    fun part2(target: Long): Long {
        // each instruction changes |acc| by at most |v|, so any input reaching target lies within ±bound
        val bound = target.absoluteValue + instructions.sumOf { it.v.absoluteValue } + 1
        val diff = TreeMap(mapOf(-bound to 1L, bound + 1 to -1L))

        fun add(k: Long, d: Long) = diff.merge(k, d, Long::plus).also { if (it == 0L) diff.remove(k) }

        // how many inputs currently sit at acc value x
        fun mult(x: Long) = diff.headMap(x, true).values.sum()

        instructions.forEach { ins ->
            val lo = ins.range.first
            val hi = ins.range.last
            // diff of mult restricted to [lo, hi]
            val part = buildMap {
                mult(lo).takeIf { it != 0L }?.let { put(lo, it) }
                putAll(diff.subMap(lo, false, hi, true))
                mult(hi).takeIf { it != 0L }?.let { put(hi + 1, -it) }
            }
            part.forEach { (k, d) ->
                add(k, -d)
                // step moves to k + v; mirror x -> v - x: step at k becomes step of -d at v - k + 1
                if (ins.isPlus) add(ins.apply(k), d) else add(ins.apply(k) + 1, -d)
            }
        }
        return mult(target)
    }
}