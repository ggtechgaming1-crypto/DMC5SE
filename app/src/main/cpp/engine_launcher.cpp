#include <jni.h>
#include <string>
#include <sstream>
#include <unistd.h>
#include <sys/utsname.h>
#include <cstdlib>
#include <android/log.h>

#define LOG_TAG "DMC5SE_NATIVE"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

extern "C" JNIEXPORT jstring JNICALL
Java_com_ggtech_dmc5se_EngineNative_getNativeDiagnostics(
        JNIEnv* env,
        jobject /* this */,
        jstring runtimeDir) {

    const char* dirChars = env->GetStringUTFChars(runtimeDir, nullptr);
    std::string dir(dirChars ? dirChars : "");
    env->ReleaseStringUTFChars(runtimeDir, dirChars);

    struct utsname sysInfo {};
    uname(&sysInfo);

    long cpuCores = sysconf(_SC_NPROCESSORS_ONLN);

    std::ostringstream oss;
    oss << "Native Engine Bridge: ONLINE (arm64-v8a)\n"
        << "Kernel: " << sysInfo.sysname << " " << sysInfo.release << "\n"
        << "Arch: " << sysInfo.machine << " | Online CPU Cores: " << cpuCores << "\n"
        << "Runtime Dir: " << dir << "\n"
        << "Target Stack: Bionic Proton ARM64EC + FEXCore + DXVK (DX11)";

    LOGI("%s", oss.str().c_str());
    return env->NewStringUTF(oss.str().c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_ggtech_dmc5se_EngineNative_prepareEnvironment(
        JNIEnv* env,
        jobject /* this */,
        jstring runtimeDir,
        jstring cacheDir,
        jboolean enableDiskCache,
        jboolean fastTso) {

    const char* rt = env->GetStringUTFChars(runtimeDir, nullptr);
    const char* cd = env->GetStringUTFChars(cacheDir, nullptr);

    std::string runtimePath(rt ? rt : "");
    std::string cachePath(cd ? cd : "");

    env->ReleaseStringUTFChars(runtimeDir, rt);
    env->ReleaseStringUTFChars(cacheDir, cd);

    // Core headless Bionic + FEXCore + DXVK environment variables
    setenv("WINEDEBUG", "-all", 1);
    setenv("WINEESYNC", "1", 1);
    setenv("DXVK_STATE_CACHE_PATH", (cachePath + "/dxvk_cache").c_str(), 1);
    setenv("DXVK_HUD", "fps,frametimes,api", 1);
    setenv("FEX_DISKCACHE", enableDiskCache ? "1" : "0", 1);
    setenv("FEX_HALFBARRIERTSOENABLED", fastTso ? "1" : "0", 1);
    setenv("DMC5SE_RUNTIME_ROOT", runtimePath.c_str(), 1);

    std::ostringstream out;
    out << "Env Configured:\n"
        << "  FEX_DISKCACHE=" << (enableDiskCache ? "1" : "0") << "\n"
        << "  FEX_HALFBARRIERTSOENABLED=" << (fastTso ? "1" : "0") << "\n"
        << "  DXVK_STATE_CACHE_PATH=" << cachePath << "/dxvk_cache\n"
        << "  WINEDEBUG=-all | WINEESYNC=1";

    LOGI("%s", out.str().c_str());
    return env->NewStringUTF(out.str().c_str());
}
