package me.nedo.pianohelper

data class NbsNote(
    val tick: Int,
    val layer: Int,
    val instrument: Byte,
    val key: Byte,
    val velocity: Byte,
    val panning: Byte,
    val pitch: Short
)

data class NbsSong(
    val tempo: Double, // ticks per second
    val length: Int,
    val notes: List<NbsNote>
)
