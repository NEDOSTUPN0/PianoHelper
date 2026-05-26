package me.nedo.pianohelper.client

import com.google.gson.GsonBuilder
import com.google.gson.annotations.SerializedName
import java.io.File

data class ModConfig(
    @SerializedName("show_next_notes")
    val showNextNotes: Boolean = false
) {
    companion object {
        private val gson = GsonBuilder().setPrettyPrinting().create()
        private val configFile: File get() = File(PianohelperClient.CONFIG_DIR, "config.json")

        fun load(): ModConfig {
            if (!configFile.exists()) return ModConfig()
            return try {
                gson.fromJson(configFile.readText(), ModConfig::class.java) ?: ModConfig()
            } catch (e: Exception) {
                ModConfig()
            }
        }

        fun save(config: ModConfig) {
            PianohelperClient.CONFIG_DIR.mkdirs()
            configFile.writeText(gson.toJson(config))
        }
    }
}
