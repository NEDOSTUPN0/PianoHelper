package me.nedo.pianohelper.client

import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import java.io.File
import kotlin.math.floor
import me.nedo.pianohelper.NbsParser
import me.nedo.pianohelper.NbsSong
import me.nedo.pianohelper.NbsNote

object MusicPlayer {
    @Volatile private var isPlaying = false
    @Volatile private var isPaused = false

    @Volatile var activePositions: Set<BlockPos> = emptySet()
    @Volatile var nextPositions: Set<BlockPos> = emptySet()
    @Volatile var speed: Float = 1f

    private val noteToRel = mapOf(
        0  to Triple(0, 2, -4),  1  to Triple(1, 1, -4),   2  to Triple(2, 2, -4),
        3  to Triple(3, 1, -3),  4  to Triple(4, 2, -2),   5  to Triple(4, 1, -1),
        6  to Triple(4, 1, 0),   7  to Triple(4, 2, 1),    8  to Triple(4, 1, 2),
        9  to Triple(3, 2, 3),   10 to Triple(2, 1, 4),    11 to Triple(1, 1, 4),
        12 to Triple(0, 2, 4),   13 to Triple(-1, 1, 4),   14 to Triple(-2, 2, 4),
        15 to Triple(-3, 1, 3),  16 to Triple(-4, 2, 2),   17 to Triple(-4, 1, 1),
        18 to Triple(-4, 1, 0),  19 to Triple(-4, 2, -1),  20 to Triple(-4, 1, -2),
        21 to Triple(-3, 2, -3), 22 to Triple(-2, 1, -4),  23 to Triple(-1, 1, -4)
    )

    private fun notesToPositions(notes: List<NbsNote>, baseX: Int, baseY: Int, baseZ: Int): Set<BlockPos> =
        notes.mapNotNull { note ->
            var mcNote = (note.key - 33) % 25
            if (mcNote > 23) mcNote = 23
            val rel = noteToRel[mcNote] ?: return@mapNotNull null
            BlockPos(baseX + rel.first, baseY + rel.second, baseZ + rel.third)
        }.toSet()

    fun stop() {
        isPlaying = false
        isPaused = false
        activePositions = emptySet()
        nextPositions = emptySet()
    }

    fun resetSpeed() {
        speed = 1f
    }

    fun togglePause(): String {
        if (!isPlaying) return "§cNo song is playing right now!"
        isPaused = !isPaused

        val client = Minecraft.getInstance()
        client.execute {
            client.player?.displayClientMessage(
                Component.literal(if (isPaused) "§6[PAUSED]" else "§a[RESUMED]"), true
            )
        }

        return if (isPaused) "§6Song paused." else "§aSong resumed."
    }

    fun playNbsFile(file: File) {
        stop()

        val client = Minecraft.getInstance()
        val player = client.player ?: return

        val baseX = floor(player.x).toInt()
        val baseY = floor(player.y).toInt()
        val baseZ = floor(player.z).toInt()

        val song = NbsParser.parse(file)

        if (song.notes.isEmpty()) {
            player.displayClientMessage(
                Component.literal("§c[PianoHelper] Error: No notes found in this file!"), false
            )
            return
        }

        val chordMap = song.notes.groupBy { it.tick }
        val tickSeconds = 1.0 / song.tempo
        val songName = file.nameWithoutExtension

        isPlaying = true
        isPaused = false

        Thread {
            var startTime = System.nanoTime()
            var tick = 0

            while (tick <= song.length && isPlaying) {
                // Обработка паузы
                var pauseStartNano = 0L
                while (isPaused && isPlaying) {
                    if (pauseStartNano == 0L) pauseStartNano = System.nanoTime()
                    try { Thread.sleep(10) } catch (e: InterruptedException) { break }
                }
                if (pauseStartNano != 0L) startTime += (System.nanoTime() - pauseStartNano)
                if (!isPlaying) break

                // Точное ожидание тика
                val targetNano = startTime + (tick * tickSeconds * 1_000_000_000 / speed).toLong()
                while (isPlaying && !isPaused) {
                    val remaining = targetNano - System.nanoTime()
                    if (remaining <= 0) break
                    val ms = remaining / 1_000_000
                    if (ms > 1) try { Thread.sleep(ms - 1) } catch (e: InterruptedException) { break }
                    else Thread.yield()
                }

                if (isPaused) continue
                if (!isPlaying) break

                val currentTick = tick
                val chord = chordMap[tick]

                client.execute {
                    val p = client.player ?: return@execute

                    if (chord != null) {
                        activePositions = notesToPositions(chord, baseX, baseY, baseZ)
                    }

                    // Find next non-empty tick for preview
                    var nextTick = currentTick + 1
                    while (nextTick <= song.length && !chordMap.containsKey(nextTick)) {
                        nextTick++
                    }
                    nextPositions = if (nextTick <= song.length) {
                        notesToPositions(chordMap[nextTick]!!, baseX, baseY, baseZ)
                    } else {
                        emptySet()
                    }

                    // Прогресс-бар
                    val totalSec = (song.length / song.tempo).toInt()
                    val currentSec = (currentTick / song.tempo).toInt()
                    val progress = if (song.length > 0) currentTick.toDouble() / song.length else 0.0
                    val filled = (progress * 20).toInt().coerceIn(0, 20)

                    val bar = buildString {
                        append("§8[")
                        repeat(20) { i -> if (i < filled) append("§a|") else append("§7|") }
                        append("§8]")
                    }
                    val time = "§e%02d:%02d §7/ §e%02d:%02d".format(
                        currentSec / 60, currentSec % 60,
                        totalSec / 60, totalSec % 60
                    )

                    p.displayClientMessage(Component.literal("§b$songName  $bar  $time"), true)
                }

                tick++
            }

            isPlaying = false
            isPaused = false
            activePositions = emptySet()
            nextPositions = emptySet()
        }.start()
    }
}