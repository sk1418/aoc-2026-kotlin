import com.microsoft.z3.*
import utils.*
import kotlin.math.roundToInt

// https://adventofcode.com/2026/day/7
fun main() {
    val today = "Day07"

    val input = readInput(today)
    val testInput = readTestInput(today)

    fun part1(input: List<String>) = Day07(input).coordFor("SHOVEL")
    fun part2(input: List<String>) = Day07Part2(input).solveAll()["X"]!!

    chkTestInput(Part1, testInput, 10185 to 13797) { part1(it) }
    solve(Part1, input) { part1(it) }

    // No test input for part2
    // chkTestInput(Part2, testInput, 0) { part2(it) }
    solve(Part2, input) { part2(it) }
}

private fun String.csvToPoint() = split(",").let { (x, y) -> x.toInt() to y.toInt() }

private class Day07(input: List<String>) {
    private val coord = mutableMapOf<String, Point>()
    private val instructionMap = input.associate { line ->
        val (name, instruction) = line.split(" is ")
        name to instruction
    }.toNotNullMap()

    fun coordFor(name: String): Point = coord.getOrPut(name) {
        val raw = instructionMap[name]
        when {
            raw.startsWith("at ") -> raw.removePrefix("at ").csvToPoint()
            " from " in raw -> {
                val (csv, node) = raw.split(" from ")
                val (dx, dy) = csv.csvToPoint()
                val (x, y) = coordFor(node)
                (x + dx) to (y + dy)
            }
            raw.startsWith("between ") -> {
                val (p1, p2) = raw.removePrefix("between ").split(" and ")
                val (x1, y1) = coordFor(p1)
                val (x2, y2) = coordFor(p2)
                ((x1 + x2) / 2) to ((y1 + y2) / 2)
            }
            else -> error("Unknown instruction: $raw")
        }
    }
}

//Z3 lib
private class Day07Part2(private val input: List<String>) {
    fun solveAll(): Map<String, Point> = Context().use { ctx ->
        val solver = ctx.mkSolver()
        val vars = mutableMapOf<String, Pair<RealExpr, RealExpr>>()
        val tracked = mutableMapOf<BoolExpr, String>()

        fun pointVar(name: String): Pair<RealExpr, RealExpr> {
            val key = name.trim()
            return vars.getOrPut(key) {
                ctx.mkRealConst("${key}_x") to ctx.mkRealConst("${key}_y")
            }
        }

        fun addConstraint(label: String, expr: BoolExpr) {
            val flag = ctx.mkBoolConst(label)
            tracked[flag] = "$label -> $expr"
            solver.assertAndTrack(expr, flag)
        }

        input.forEachIndexed { idx, rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEachIndexed

            val parts = line.split(" is ", limit = 2)
            require(parts.size == 2) { "Line $idx missing ' is ': $line" }
            val (target, rhs) = parts
            val (tx, ty) = pointVar(target)

            when {
                rhs.startsWith("at ") -> {
                    val (cx, cy) = rhs.removePrefix("at ").csvToPoint()
                    addConstraint("L${idx}_x", ctx.mkEq(tx, ctx.mkReal(cx)))
                    addConstraint("L${idx}_y", ctx.mkEq(ty, ctx.mkReal(cy)))
                }

                " from " in rhs -> {
                    val (offsetCsv, srcName) = rhs.split(" from ", limit = 2)
                    val (dx, dy) = offsetCsv.csvToPoint()
                    val (sx, sy) = pointVar(srcName)
                    addConstraint("L${idx}_x", ctx.mkEq(tx, ctx.mkAdd(sx, ctx.mkReal(dx))))
                    addConstraint("L${idx}_y", ctx.mkEq(ty, ctx.mkAdd(sy, ctx.mkReal(dy))))
                }

                rhs.startsWith("between ") -> {
                    val (p1Name, p2Name) = rhs.removePrefix("between ").split(" and ", limit = 2)
                    val (ax, ay) = pointVar(p1Name)
                    val (bx, by) = pointVar(p2Name)
                    val half = ctx.mkReal(1, 2)
                    addConstraint("L${idx}_x", ctx.mkEq(tx, ctx.mkMul(half, ctx.mkAdd(ax, bx))))
                    addConstraint("L${idx}_y", ctx.mkEq(ty, ctx.mkMul(half, ctx.mkAdd(ay, by))))
                }

                else -> error("Unknown instruction on line $idx: $rhs")
            }
        }

        val status = solver.check()
        if (status != Status.SATISFIABLE) {
            if (status == Status.UNSATISFIABLE) {
                solver.unsatCore.forEach { core ->
                    println("Conflict: ${tracked[core]}")
                }
            }
            error("Solver finished with status: $status")
        }

        val model = solver.model
        fun RealExpr.toRoundedInt(): Int = when (val evaluated = model.eval(this, true)) {
            is RatNum -> (evaluated.numerator.toString().toDouble() /
                evaluated.denominator.toString().toDouble()).roundToInt()
            else -> evaluated.toString().toDouble().roundToInt()
        }

        vars.mapValues { (_, point) ->
            val (x, y) = point
            x.toRoundedInt() to y.toRoundedInt()
        }
    }
}