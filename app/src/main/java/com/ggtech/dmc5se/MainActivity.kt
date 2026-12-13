package com.ggtech.dmc5se

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import com.ggtech.dmc5se.databinding.ActivityMainBinding
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var runtimeDir: File
    private lateinit var cacheRootDir: File

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        runtimeDir = File(filesDir, "runtime").apply { mkdirs() }
        cacheRootDir = File(filesDir, "cache").apply { mkdirs() }

        val prefs = getSharedPreferences("dmc5se_prefs", MODE_PRIVATE)
        binding.etGamePath.setText(
            prefs.getString("game_path", "/storage/emulated/0/Games/DMC5")
        )

        log("DMC5SE Phase 1 Initialized.")
        updateStorageStatus()

        binding.btnGrantPermission.setOnClickListener {
            requestAllFilesAccess()
        }

        binding.btnVerifyGame.setOnClickListener {
            val path = binding.etGamePath.text.toString().trim()
            prefs.edit().putString("game_path", path).apply()
            val res = Dmc5ConfigPatcher.verifyGameFolder(path)
            log(res.message)
        }

        binding.btnPatchConfig.setOnClickListener {
            val path = binding.etGamePath.text.toString().trim()
            prefs.edit().putString("game_path", path).apply()
            val preset = selectedPreset()
            try {
                val result = Dmc5ConfigPatcher.patchConfig(path, preset)
                log(result)
            } catch (e: Exception) {
                log("PATCH ERROR: ${e.message}")
            }
        }

        binding.btnCheckEngine.setOnClickListener {
            try {
                val diag = EngineNative.getNativeDiagnostics(runtimeDir.absolutePath)
                log(diag)
                val envStatus = EngineNative.prepareEnvironment(
                    runtimeDir.absolutePath,
                    cacheRootDir.absolutePath,
                    enableDiskCache = true,
                    fastTso = true
                )
                log(envStatus)
                checkRuntimeFiles()
            } catch (e: UnsatisfiedLinkError) {
                log("JNI LOAD ERROR: ${e.message}")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateStorageStatus()
    }

    private fun selectedPreset(): GraphicsPreset {
        return when (binding.rgPresets.checkedRadioButtonId) {
            R.id.rbBalanced -> GraphicsPreset.BALANCED
            R.id.rbQuality -> GraphicsPreset.QUALITY
            else -> GraphicsPreset.PERFORMANCE
        }
    }

    private fun updateStorageStatus() {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
        binding.btnGrantPermission.text = if (granted) {
            "Storage Access: GRANTED"
        } else {
            "Grant All Files Access (Required)"
        }
    }

    private fun requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } else {
                log("All Files Access pehle se granted hai.")
            }
        }
    }

    private fun checkRuntimeFiles() {
        val protonDir = File(runtimeDir, "proton-arm64ec")
        val turnipFile = File(runtimeDir, "drivers/libvulkan_freedreno.so")
        val fexDll = File(runtimeDir, "fex/libarm64ecfex.dll")

        log(
            "Runtime Pack Status (Phase 2):\n" +
            "  Proton ARM64EC: ${if (protonDir.exists()) "INSTALLED" else "MISSING"}\n" +
            "  FEXCore DLL:    ${if (fexDll.exists()) "INSTALLED" else "MISSING"}\n" +
            "  Turnip Gen8:    ${if (turnipFile.exists()) "INSTALLED" else "MISSING"}"
        )
    }

    private fun log(msg: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        binding.tvLogConsole.append("[$time] $msg\n\n")
        binding.scrollConsole.post {
            binding.scrollConsole.fullScroll(android.view.View.FOCUS_DOWN)
        }
    }
}
