package com.ggtech.dmc5se

object EngineNative {
    init {
        System.loadLibrary("dmc5se_engine")
    }

    external fun getNativeDiagnostics(runtimeDir: String): String
    external fun prepareEnvironment(
        runtimeDir: String,
        cacheDir: String,
        enableDiskCache: Boolean,
        fastTso: Boolean
    ): String
}
