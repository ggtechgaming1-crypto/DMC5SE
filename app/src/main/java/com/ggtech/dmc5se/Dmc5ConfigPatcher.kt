package com.ggtech.dmc5se

import java.io.File

enum class GraphicsPreset(
    val label: String,
    val resolution: String,
    val shadowQuality: String,
    val meshQuality: String,
    val textureQuality: String,
    val antiAliasing: String
) {
    PERFORMANCE("720p Performance (Max FPS)", "1280x720", "Low", "Low", "Low", "OFF"),
    BALANCED("900p Balanced (8 Elite Sweet Spot)", "1600x900", "Medium", "Medium", "Medium", "FXAA"),
    QUALITY("1080p Quality", "1920x1080", "High", "High", "High", "FXAA+TAA")
}

data class GameVerifyResult(
    val isValid: Boolean,
    val exeExists: Boolean,
    val configExists: Boolean,
    val message: String
)

object Dmc5ConfigPatcher {

    fun verifyGameFolder(folderPath: String): GameVerifyResult {
        val dir = File(folderPath.trim())
        if (!dir.exists() || !dir.isDirectory) {
            return GameVerifyResult(false, false, false, "Folder nahi mila: $folderPath")
        }

        val exeFile = File(dir, "DevilMayCry5.exe")
        val iniFile = File(dir, "dmc5config.ini")

        val exeOk = exeFile.exists() && exeFile.isFile
        val iniOk = iniFile.exists() && iniFile.isFile

        return when {
            exeOk && iniOk -> GameVerifyResult(
                true, true, true,
                "Verified! DevilMayCry5.exe (${exeFile.length() / (1024 * 1024)} MB) aur dmc5config.ini mil gaye."
            )
            exeOk && !iniOk -> GameVerifyResult(
                true, true, false,
                "DevilMayCry5.exe mil gaya. dmc5config.ini missing hai — Patch dabane par naya DX11 config create ho jayega."
            )
            else -> GameVerifyResult(
                false, false, iniOk,
                "DevilMayCry5.exe is folder mein nahi mila. Sahi DMC 5 root folder path dalein."
            )
        }
    }

    fun patchConfig(folderPath: String, preset: GraphicsPreset): String {
        val dir = File(folderPath.trim())
        if (!dir.exists() || !dir.isDirectory) {
            return "ERROR: Game folder exist nahi karta."
        }

        val iniFile = File(dir, "dmc5config.ini")
        val backupFile = File(dir, "dmc5config.ini.bak")

        if (iniFile.exists() && !backupFile.exists()) {
            iniFile.copyTo(backupFile, overwrite = false)
        }

        val overrides = linkedMapOf(
            "Capability" to "DirectX11",
            "TargetPlatform" to "DirectX11",
            "UseVendorExtention" to "Disable",
            "UseOptimizeShader" to "Enable",
            "WindowMode" to "FullScreen",
            "Resolution" to preset.resolution,
            "FrameRate" to "60",
            "VSync" to "OFF",
            "ShadowQuality" to preset.shadowQuality,
            "MeshQuality" to preset.meshQuality,
            "TextureQuality" to preset.textureQuality,
            "AntiAliasing" to preset.antiAliasing
        )

        if (!iniFile.exists()) {
            val freshIni = buildString {
                appendLine("[Render]")
                appendLine("Capability=DirectX11")
                appendLine("TargetPlatform=DirectX11")
                appendLine("UseVendorExtention=Disable")
                appendLine("UseOptimizeShader=Enable")
                appendLine()
                appendLine("[RenderConfig]")
                appendLine("WindowMode=FullScreen")
                appendLine("Resolution=${preset.resolution}")
                appendLine("FrameRate=60")
                appendLine("VSync=OFF")
                appendLine("ShadowQuality=${preset.shadowQuality}")
                appendLine("MeshQuality=${preset.meshQuality}")
                appendLine("TextureQuality=${preset.textureQuality}")
                appendLine("AntiAliasing=${preset.antiAliasing}")
            }
            iniFile.writeText(freshIni)
            return "Naya dmc5config.ini create ho gaya (${preset.label}, DirectX 11 forced)."
        }

        val lines = iniFile.readLines().toMutableList()
        val foundKeys = mutableSetOf<String>()

        for (i in lines.indices) {
            val trimmed = lines[i].trim()
            if (trimmed.isEmpty() || trimmed.startsWith("[") || trimmed.startsWith(";") || !trimmed.contains("=")) {
                continue
            }
            val key = trimmed.substringBefore("=").trim()
            if (overrides.containsKey(key)) {
                lines[i] = "$key=${overrides[key]}"
                foundKeys.add(key)
            }
        }

        val missingRenderKeys = listOf("Capability", "TargetPlatform").filter { it !in foundKeys }
        if (missingRenderKeys.isNotEmpty()) {
            val renderIdx = lines.indexOfFirst { it.trim().equals("[Render]", ignoreCase = true) }
            if (renderIdx != -1) {
                missingRenderKeys.forEachIndexed { offset, key ->
                    lines.add(renderIdx + 1 + offset, "$key=${overrides[key]}")
                }
            } else {
                lines.add(0, "[Render]")
                missingRenderKeys.forEachIndexed { offset, key ->
                    lines.add(1 + offset, "$key=${overrides[key]}")
                }
            }
        }

        iniFile.writeText(lines.joinToString("\n") + "\n")
        return "Patched Successfully! Preset: ${preset.label} | Forced DirectX 11 | Backup: ${backupFile.name}"
    }
}
