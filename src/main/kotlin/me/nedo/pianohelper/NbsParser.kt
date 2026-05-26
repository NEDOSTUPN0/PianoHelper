package me.nedo.pianohelper

import io.netty.buffer.ByteBuf
import io.netty.buffer.ByteBufAllocator
import net.minecraft.network.FriendlyByteBuf
import java.io.File

object NbsParser {
    fun parse(file: File): NbsSong {
        val bytes = file.readBytes()
        val buf = FriendlyByteBuf(ByteBufAllocator.DEFAULT.buffer())
        buf.writeBytes(bytes)

        if (buf.readableBytes() < 2) return NbsSong(10.0, 0, emptyList())
        var songLength = buf.readShortLE().toInt()
        var format = 0

        if (songLength == 0 && buf.readableBytes() >= 1) format = buf.readByte().toInt()
        if (format >= 1 && buf.readableBytes() >= 1) buf.skipBytes(1)
        if (format >= 3 && buf.readableBytes() >= 2) songLength = buf.readShortLE().toInt()

        if (buf.readableBytes() < 2) return NbsSong(10.0, songLength, emptyList())

        buf.skipBytes(2) // layerCount
        // songName, songAuthor, songOriginalAuthor, songDescription
        repeat(4) { buf.skipString() }

        if (buf.readableBytes() < 2) return NbsSong(10.0, songLength, emptyList())
        val tempo = buf.readShortLE().toDouble() / 100.0

        // autoSaving, autoSavingDuration, timeSignature
        repeat(3) { if (buf.readableBytes() >= 1) buf.skipBytes(1) }
        // minutesSpent, leftClicks, rightClicks, blocksAdded, blocksRemoved
        repeat(5) { if (buf.readableBytes() >= 4) buf.skipBytes(4) }

        buf.skipString() // origFileName

        if (format >= 4) {
            if (buf.readableBytes() >= 1) buf.skipBytes(1) // loop
            if (buf.readableBytes() >= 1) buf.skipBytes(1) // maxLoopCount
            if (buf.readableBytes() >= 2) buf.skipBytes(2) // loopStartTick
        }

        val notes = mutableListOf<NbsNote>()
        var tick = -1

        while (buf.readableBytes() >= 2) {
            val tickJumps = buf.readShortLE().toInt()
            if (tickJumps == 0) break
            tick += tickJumps

            var layer = -1
            while (buf.readableBytes() >= 2) {
                val layerJumps = buf.readShortLE().toInt()
                if (layerJumps == 0) break
                layer += layerJumps

                if (buf.readableBytes() < 2) break
                val instrument = buf.readByte()
                val key = buf.readByte()

                var velocity: Byte = 100
                var panning: Byte = 100
                var pitch: Short = 0

                if (format >= 4) {
                    if (buf.readableBytes() >= 1) velocity = buf.readByte()
                    if (buf.readableBytes() >= 1) panning = buf.readByte()
                    if (buf.readableBytes() >= 2) pitch = buf.readShortLE()
                }

                notes.add(NbsNote(tick, layer, instrument, key, velocity, panning, pitch))
            }
        }

        return NbsSong(tempo, songLength, notes)
    }

    fun ByteBuf.skipString() {
        if (this.readableBytes() < 4) return
        val len = this.readIntLE()
        if (len <= 0 || len > this.readableBytes()) return
        this.skipBytes(len)
    }
}
