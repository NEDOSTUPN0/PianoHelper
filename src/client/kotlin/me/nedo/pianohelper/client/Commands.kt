package me.nedo.pianohelper.client

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.FloatArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource
import net.minecraft.network.chat.Component
import java.io.File

@Suppress("HasPlatformType")
object Commands {
    fun register(dispatcher: CommandDispatcher<FabricClientCommandSource>) {
        dispatcher.register(
            ClientCommandManager.literal("ph")
                .then(PLAY_COMMAND)
                .then(STOP_COMMAND)
                .then(PAUSE_COMMAND)
                .then(PREVIEW_COMMAND)
                .then(SPEED_COMMAND)
        )
    }

    val PLAY_COMMAND = ClientCommandManager.literal("play").then(
        ClientCommandManager.argument("filename", StringArgumentType.string())
            .suggests { _, builder ->
                PianohelperClient.CONFIG_DIR
                    .listFiles { it.isFile && it.name.endsWith(".nbs", ignoreCase = true) }
                    ?.forEach { builder.suggest(it.nameWithoutExtension) }
                builder.buildFuture()
            }
            .executes { ctx ->
                val filename = StringArgumentType.getString(ctx, "filename")
                if (!PianohelperClient.CONFIG_DIR.exists()) {
                    PianohelperClient.CONFIG_DIR.mkdirs()
                }

                val nbsFile = File(
                    PianohelperClient.CONFIG_DIR,
                    if (filename.endsWith(".nbs")) filename else "$filename.nbs"
                )

                if (!nbsFile.exists()) {
                    ctx.source.sendFeedback(Component.literal("§cFile not found in config/pianohelper/!"))
                    return@executes 1
                }

                ctx.source.sendFeedback(Component.literal("§aPlaying: ${nbsFile.name}"))
                MusicPlayer.playNbsFile(nbsFile)
                1
            }
    )

    val STOP_COMMAND = ClientCommandManager.literal("stop")
        .executes { ctx ->
            MusicPlayer.stop()
            ctx.source.sendFeedback(Component.literal("§cPlayback stopped."))
            1
        }

    val PAUSE_COMMAND = ClientCommandManager.literal("pause")
        .executes { ctx ->
            ctx.source.sendFeedback(Component.literal(MusicPlayer.togglePause()))
            1
        }

    val PREVIEW_COMMAND = ClientCommandManager.literal("preview")
        .executes { ctx ->
            PianohelperClient.config = PianohelperClient.config.copy(showNextNotes = !PianohelperClient.config.showNextNotes)
            ModConfig.save(PianohelperClient.config)
            val status = if (PianohelperClient.config.showNextNotes) "§aon" else "§coff"
            ctx.source.sendFeedback(Component.literal("§7Next-note preview: $status"))
            1
        }
        .then(
            ClientCommandManager.literal("on").executes { ctx ->
                PianohelperClient.config = PianohelperClient.config.copy(showNextNotes = true)
                ModConfig.save(PianohelperClient.config)
                ctx.source.sendFeedback(Component.literal("§7Next-note preview: §aon"))
                1
            }
        )
        .then(
            ClientCommandManager.literal("off").executes { ctx ->
                PianohelperClient.config = PianohelperClient.config.copy(showNextNotes = false)
                ModConfig.save(PianohelperClient.config)
                ctx.source.sendFeedback(Component.literal("§7Next-note preview: §coff"))
                1
            }
        )

    val SPEED_COMMAND = ClientCommandManager.literal("speed")
        .executes { ctx ->
            val pct = (MusicPlayer.speed * 100).toInt()
            ctx.source.sendFeedback(Component.literal("§7Speed: §e${pct}%"))
            1
        }
        .then(
            ClientCommandManager.argument("percent", FloatArgumentType.floatArg(1f, 1000f))
                .executes { ctx ->
                    val pct = FloatArgumentType.getFloat(ctx, "percent")
                    MusicPlayer.speed = pct / 100f
                    ctx.source.sendFeedback(Component.literal("§7Speed set to §e${pct.toInt()}%"))
                    1
                }
        )
}