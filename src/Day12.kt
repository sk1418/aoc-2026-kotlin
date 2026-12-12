import utils.*
import java.util.PriorityQueue
import kotlin.collections.ArrayDeque
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.associateWith
import kotlin.collections.chunked
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.component3
import kotlin.collections.contains
import kotlin.collections.emptyList
import kotlin.collections.filter
import kotlin.collections.fold
import kotlin.collections.forEach
import kotlin.collections.getOrNull
import kotlin.collections.getValue
import kotlin.collections.isNotEmpty
import kotlin.collections.joinToString
import kotlin.collections.listOf
import kotlin.collections.map
import kotlin.collections.mapNotNull
import kotlin.collections.mapTo
import kotlin.collections.mapValues
import kotlin.collections.min
import kotlin.collections.minus
import kotlin.collections.mutableMapOf
import kotlin.collections.plus
import kotlin.collections.plusAssign
import kotlin.collections.set
import kotlin.collections.toMap
import kotlin.collections.toMutableMap

// https://adventofcode.com/2026/day/12
fun main() {
    val today = "Day12"

    val input = readInput(today)
    val testInput = readTestInput(today)

    fun part1(input: List<String>): Long {
        check(Day12(testInput).fewestSteps(expansions = 0) == 40L)
        return Day12(input).fewestSteps(expansions = 8)
    }

    chkTestInput(Part1, testInput, 19472200L) { part1(it) }
    solve(Part1, input) { part1(it) }
}

private typealias Node = Pair<Point, Direction>                     // a child room in a template + one of its doors
private typealias DoorTable = Map<Direction, Map<Direction, Long>> // from door -> reachable other door -> steps

/**
 * I don't build the map. Every room (mundane or recursively expanded) is a square with exactly one useful door in
 * the middle of each side, so a room at level k is summarized by a 4x4 door-to-door distance table:
 * - level 0: BFS inside the mundane diagram.
 * - level k+1: Dijkstra over the room's template, whose cells are level-k rooms (nodes = child + door).
 * The final map is T's template filled with level-expansions rooms.
 */
private class Day12(input: List<String>) {
    private class Room(val template: List<String>, val mundane: List<String>)

    private val rooms = input.joinToString("\n").trim().split(Regex("\n\\s*\n"))
        .map { it.lines() }
        .chunked(3) { (header, template, mundane) -> header[0][6] to Room(template, mundane) }
        .toMap()

    // middle of the given side of a size x size square
    private fun door(size: Int, side: Direction): Point = (size / 2).let { c -> (c to c).move(side, c) }

    private fun doorTable(distFrom: (Direction) -> (Direction) -> Long?): DoorTable =
        Direction.entries.associateWith { from ->
            val dist = distFrom(from)
            (Direction.entries - from).mapNotNull { to -> dist(to)?.let { to to it } }.toMap()
        }

    private fun bfs(grid: List<String>, start: Point): Map<Point, Long> {
        val dist = mutableMapOf(start to 0L)
        val queue = ArrayDeque(listOf(start))
        while (queue.isNotEmpty()) {
            val p = queue.removeFirst()
            p.allAdjacents(includeDiagonals = false)
                .filter { (x, y) -> grid.getOrNull(y)?.getOrNull(x) == '.' && (x to y) !in dist }
                .forEach { dist[it] = dist.getValue(p) + 1; queue += it }
        }
        return dist
    }

    // Dijkstra over a template whose cells are child rooms summarized by their door tables
    private fun dijkstra(template: List<String>, tables: Map<Char, DoorTable>, sources: List<Node>): Map<Node, Long> {
        val n = template.size
        val dist = sources.associateWith { 0L }.toMutableMap()
        val queue = PriorityQueue<Pair<Long, Node>>(compareBy { it.first })
        sources.mapTo(queue) { 0L to it }
        while (queue.isNotEmpty()) {
            val (d, node) = queue.poll()
            if (d > dist.getValue(node)) continue
            val (cell, from) = node
            // walk through the child room to another of its doors ...
            val inside = tables.getValue(template[cell.second][cell.first]).getValue(from)
                .map { (to, cost) -> (cell to to) to cost }
            // ... or step through this door into the neighbouring child
            val next = cell.move(from)
            val through = if (next.first in 0..<n && next.second in 0..<n) listOf((next to from.opposite()) to 1L) else emptyList()
            (inside + through).forEach { (neighbor, cost) ->
                if (d + cost < (dist[neighbor] ?: Long.MAX_VALUE)) {
                    dist[neighbor] = d + cost
                    queue += d + cost to neighbor
                }
            }
        }
        return dist
    }

    fun fewestSteps(expansions: Int): Long {
        val mundaneTables = rooms.mapValues { (_, room) ->
            val size = room.mundane.size
            doorTable { from -> bfs(room.mundane, door(size, from)).let { dist -> { to -> dist[door(size, to)] } } }
        }
        val tables = (1..expansions).fold(mundaneTables) { tables, _ ->
            rooms.mapValues { (_, room) ->
                val n = room.template.size
                doorTable { from ->
                    dijkstra(room.template, tables, listOf(door(n, from) to from)).let { dist -> { to -> dist[door(n, to) to to] } }
                }
            }
        }
        val top = rooms.getValue('T').template
        val n = top.size
        val dist = dijkstra(top, tables, (0..<n).map { y -> (0 to y) to Direction.Left })
        return (0..<n).mapNotNull { y -> dist[(n - 1 to y) to Direction.Right] }.min()
    }
}