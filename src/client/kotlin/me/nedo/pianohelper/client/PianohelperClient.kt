package me.nedo.pianohelper.client

import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents
import net.fabricmc.loader.api.FabricLoader
import java.io.File

class PianohelperClient : ClientModInitializer {
    override fun onInitializeClient() {
        CONFIG_DIR.mkdirs()
        ClientPlayConnectionEvents.DISCONNECT.register { _, _ -> MusicPlayer.stop() }
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            Commands.register(dispatcher)
        }
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register { context: WorldRenderContext ->
            val positions = MusicPlayer.activePositions
            if (positions.isNotEmpty()) {
                BlockHighlightRenderer.render(context, positions)
            }
        }
    }

    companion object {
        val CONFIG_DIR: File by lazy {
            FabricLoader.getInstance().configDir.resolve("pianohelper").toFile()
        }
    }
}