import utils.*
import kotlin.math.sqrt

// https://adventofcode.com/2026/day/8
fun main() {
    val today = "Day08"

    val input = readInput(today)
    val testInput = readTestInput(today)

    fun part1(input: List<String>): String {
        return Day08(input).genPw()
    }

    fun part2(input: List<String>): String {
        return Day08(input).genPw2(100000000000000)
    }

    chkTestInput(Part1, testInput, "dceacbed") { part1(it) }
    solve(Part1, input) { part1(it) }

    chkTestInput(Part2, testInput, "edebcaac") { part2(it) }
    solve(Part2, input) { part2(it) }
}

private class Day08(val input: List<String>) {
    val parsed = input.map { line -> line.split(": ").last() }
    val seed = parsed[0]
    val pwStart = parsed[1].toInt()
    val pwLen = parsed[2].toInt()

    fun genPw(): String {
        val sb = StringBuilder(seed)
        var step = 1
        while (sb.length < pwStart + pwLen) {
            sb.append(sb.substring(step - 1, 2 * step - 1).reversed())
            step++
        }
        val from = pwStart - 1
        return sb.substring(from, from + pwLen)
    }


    fun genPw2(pwStartExtra: Long): String {
        val from = pwStartExtra + pwStart - 1
        return String(CharArray(pwLen) { charAtSequence(from + it) })
    }

    private fun charAtSequence(pos: Long): Char {
        if (pos < seed.length) return seed[pos.toInt()]
        val i = generateSequence(0L) { it + 1 }
            // (k + 1) * (k + 2) / 2 - 1 = k * (k + 3) / 2, the last appended character’s zero-based offset from the seed after step k + 1.
            .first { it * (it + 3) / 2 + seed.length >= pos }
        val k = i + 1
        val offset = pos - seed.length - k * (k - 1) / 2
        return charAtSequence(2 * k - 2 - offset)
    }

    // an alternative
    fun genPw02(pwStartExtra: Long): String {
        val from = pwStartExtra + pwStart - 1
        return String(CharArray(pwLen) { charAt(seed, from + it) })
    }

    /**
     * Each step k appends a block of length k, which is chars k-1 .. 2k-2 reversed. So every char after the seed is a copy of an earlier char.
     * Trace back to where it was copied from, and repeat until you land in the seed instead of building the string.
     *
     * - r = pos - seed.length. If r < 0 -> seed[pos].
     * - Find the block: block k starts at k(k-1)/2 (in r). Solve for k: k = floor((1 + sqrt(1+8r)) / 2).
     * - Offset in the block: o = r - k(k-1)/2.
     * - Source position: pos = (2k-2) - o. Go back to step 1.
     *
     * Example: seed = "abcde", find position 16 (0-based)
     * index: 0 1 2 3 4 | 5 | 6 7 | 8 9 10 | 11 12 13 14 | 15 16 17 18 19
     * char:  a b c d e | a | c b | e d c  | c  e  a  d  | e  b(*)  c  a  e
     *
     * - pos 16: r = 16 - 5 = 11, k = floor((1+√89)/2) = floor(5.21) = 5, o = 11 - 10 = 1 → source = 8 - 1 = 7
     * - pos 7: r = 7 - 5 = 2, k = floor((1+√17)/2) = floor(2.56) = 2, o = 2 - 1 = 1 → source = 2 - 1 = 1
     * - pos 1: r < 0 → seed[1] = b
     * Each jump shrinks the position to about its square root, so 10^18 needs only about 6 jumps.
     *
     */
    private tailrec fun charAt(seed: String, pos: Long): Char {
        val r = pos - seed.length
        if (r < 0) return seed[pos.toInt()]
        var k = ((1 + sqrt(1 + 8.0 * r)) / 2).toLong()
        while (k * (k - 1) / 2 > r) k--
        while ((k + 1) * k / 2 <= r) k++
        return charAt(seed, 2 * k - 2 - (r - k * (k - 1) / 2))
    }
}