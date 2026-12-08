#include <jni.h>
#include <dlfcn.h>
#include <android/log.h>
#include <cstdint>
#include <string>
#include <vector>
#include <mutex>

#define LOG_TAG "MusicStyleFluidSynth"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

struct fluid_settings_t;
struct fluid_synth_t;
using new_fluid_settings_t = fluid_settings_t* (*)();
using delete_fluid_settings_t = void (*)(fluid_settings_t*);
using fluid_settings_setnum_t = int (*)(fluid_settings_t*, const char*, double);
using fluid_settings_setint_t = int (*)(fluid_settings_t*, const char*, int);
using new_fluid_synth_t = fluid_synth_t* (*)(fluid_settings_t*);
using delete_fluid_synth_t = void (*)(fluid_synth_t*);
using fluid_synth_sfload_t = int (*)(fluid_synth_t*, const char*, int);
using fluid_synth_program_select_t = int (*)(fluid_synth_t*, int, int, int, int);
using fluid_synth_noteon_t = int (*)(fluid_synth_t*, int, int, int);
using fluid_synth_noteoff_t = int (*)(fluid_synth_t*, int, int);
using fluid_synth_cc_t = int (*)(fluid_synth_t*, int, int, int);
using fluid_synth_write_float_t = int (*)(fluid_synth_t*, int, void*, int, int, void*, int, int);
using fluid_synth_system_reset_t = int (*)(fluid_synth_t*);

struct Engine {
    void* library = nullptr;
    fluid_settings_t* settings = nullptr;
    fluid_synth_t* synth = nullptr;
    int soundfontId = -1;
    std::string error;
    new_fluid_settings_t newSettings = nullptr;
    delete_fluid_settings_t deleteSettings = nullptr;
    fluid_settings_setnum_t setNum = nullptr;
    fluid_settings_setint_t setInt = nullptr;
    new_fluid_synth_t newSynth = nullptr;
    delete_fluid_synth_t deleteSynth = nullptr;
    fluid_synth_sfload_t sfload = nullptr;
    fluid_synth_program_select_t programSelect = nullptr;
    fluid_synth_noteon_t noteon = nullptr;
    fluid_synth_noteoff_t noteoff = nullptr;
    fluid_synth_cc_t cc = nullptr;
    fluid_synth_write_float_t writeFloat = nullptr;
    fluid_synth_system_reset_t systemReset = nullptr;
    std::mutex mutex;
};

template <typename T>
static T symbol(void* lib, const char* name) {
    return reinterpret_cast<T>(dlsym(lib, name));
}

static Engine* fromHandle(jlong handle) {
    return reinterpret_cast<Engine*>(static_cast<intptr_t>(handle));
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_musicstyleai_app_audio_FluidSynthNative_nativeCreate(JNIEnv*, jobject, jint sampleRate, jfloat gain) {
    auto* e = new Engine();
    e->library = dlopen("libfluidsynth.so", RTLD_NOW | RTLD_LOCAL);
    if (!e->library) {
        const char* reason = dlerror();
        e->error = reason ? reason : "No se encontró libfluidsynth.so";
        return reinterpret_cast<jlong>(e);
    }
#define LOAD(field, type, name) e->field = symbol<type>(e->library, name); if (!e->field) { e->error = std::string("Falta símbolo FluidSynth: ") + name; return reinterpret_cast<jlong>(e); }
    LOAD(newSettings, new_fluid_settings_t, "new_fluid_settings")
    LOAD(deleteSettings, delete_fluid_settings_t, "delete_fluid_settings")
    LOAD(setNum, fluid_settings_setnum_t, "fluid_settings_setnum")
    LOAD(setInt, fluid_settings_setint_t, "fluid_settings_setint")
    LOAD(newSynth, new_fluid_synth_t, "new_fluid_synth")
    LOAD(deleteSynth, delete_fluid_synth_t, "delete_fluid_synth")
    LOAD(sfload, fluid_synth_sfload_t, "fluid_synth_sfload")
    LOAD(programSelect, fluid_synth_program_select_t, "fluid_synth_program_select")
    LOAD(noteon, fluid_synth_noteon_t, "fluid_synth_noteon")
    LOAD(noteoff, fluid_synth_noteoff_t, "fluid_synth_noteoff")
    LOAD(cc, fluid_synth_cc_t, "fluid_synth_cc")
    LOAD(writeFloat, fluid_synth_write_float_t, "fluid_synth_write_float")
    LOAD(systemReset, fluid_synth_system_reset_t, "fluid_synth_system_reset")
#undef LOAD
    e->settings = e->newSettings();
    if (!e->settings) { e->error = "No se pudieron crear los ajustes FluidSynth."; return reinterpret_cast<jlong>(e); }
    e->setNum(e->settings, "synth.sample-rate", sampleRate);
    e->setNum(e->settings, "synth.gain", gain);
    e->setInt(e->settings, "synth.reverb.active", 1);
    e->setInt(e->settings, "synth.chorus.active", 1);
    e->setInt(e->settings, "synth.polyphony", 128);
    e->synth = e->newSynth(e->settings);
    if (!e->synth) e->error = "No se pudo crear el sintetizador FluidSynth.";
    return reinterpret_cast<jlong>(e);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_musicstyleai_app_audio_FluidSynthNative_nativeLastError(JNIEnv* env, jobject, jlong handle) {
    Engine* e = fromHandle(handle);
    return env->NewStringUTF(e ? e->error.c_str() : "Motor nativo no inicializado.");
}

extern "C" JNIEXPORT jint JNICALL
Java_com_musicstyleai_app_audio_FluidSynthNative_nativeLoadSoundFont(JNIEnv* env, jobject, jlong handle, jstring path) {
    Engine* e = fromHandle(handle);
    if (!e || !e->synth || !e->sfload) return -1;
    const char* chars = env->GetStringUTFChars(path, nullptr);
    if (!chars) return -1;
    std::lock_guard<std::mutex> lock(e->mutex);
    int id = e->sfload(e->synth, chars, 1);
    env->ReleaseStringUTFChars(path, chars);
    if (id < 0) e->error = "FluidSynth no pudo cargar el SoundFont.";
    else e->soundfontId = id;
    return id;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_musicstyleai_app_audio_FluidSynthNative_nativeProgramSelect(JNIEnv*, jobject, jlong handle, jint channel, jint bank, jint program) {
    Engine* e = fromHandle(handle);
    if (!e || !e->synth || e->soundfontId < 0) return -1;
    std::lock_guard<std::mutex> lock(e->mutex);
    return e->programSelect(e->synth, channel, e->soundfontId, bank, program);
}
extern "C" JNIEXPORT jint JNICALL
Java_com_musicstyleai_app_audio_FluidSynthNative_nativeNoteOn(JNIEnv*, jobject, jlong handle, jint channel, jint key, jint velocity) {
    Engine* e = fromHandle(handle); if (!e || !e->synth) return -1;
    std::lock_guard<std::mutex> lock(e->mutex); return e->noteon(e->synth, channel, key, velocity);
}
extern "C" JNIEXPORT jint JNICALL
Java_com_musicstyleai_app_audio_FluidSynthNative_nativeNoteOff(JNIEnv*, jobject, jlong handle, jint channel, jint key) {
    Engine* e = fromHandle(handle); if (!e || !e->synth) return -1;
    std::lock_guard<std::mutex> lock(e->mutex); return e->noteoff(e->synth, channel, key);
}
extern "C" JNIEXPORT jint JNICALL
Java_com_musicstyleai_app_audio_FluidSynthNative_nativeControlChange(JNIEnv*, jobject, jlong handle, jint channel, jint controller, jint value) {
    Engine* e = fromHandle(handle); if (!e || !e->synth) return -1;
    std::lock_guard<std::mutex> lock(e->mutex); return e->cc(e->synth, channel, controller, value);
}
extern "C" JNIEXPORT jfloatArray JNICALL
Java_com_musicstyleai_app_audio_FluidSynthNative_nativeRender(JNIEnv* env, jobject, jlong handle, jint frames) {
    Engine* e = fromHandle(handle);
    if (!e || !e->synth || frames <= 0 || frames > 8192) return nullptr;
    std::vector<float> left(static_cast<size_t>(frames));
    std::vector<float> right(static_cast<size_t>(frames));
    {
        std::lock_guard<std::mutex> lock(e->mutex);
        if (e->writeFloat(e->synth, frames, left.data(), 0, 1, right.data(), 0, 1) != 0) return nullptr;
    }
    std::vector<float> interleaved(static_cast<size_t>(frames) * 2);
    for (int i = 0; i < frames; ++i) {
        interleaved[static_cast<size_t>(i) * 2] = left[static_cast<size_t>(i)];
        interleaved[static_cast<size_t>(i) * 2 + 1] = right[static_cast<size_t>(i)];
    }
    jfloatArray result = env->NewFloatArray(frames * 2);
    if (result) env->SetFloatArrayRegion(result, 0, frames * 2, interleaved.data());
    return result;
}
extern "C" JNIEXPORT void JNICALL
Java_com_musicstyleai_app_audio_FluidSynthNative_nativeReset(JNIEnv*, jobject, jlong handle) {
    Engine* e = fromHandle(handle); if (!e || !e->synth) return;
    std::lock_guard<std::mutex> lock(e->mutex); e->systemReset(e->synth);
}
extern "C" JNIEXPORT void JNICALL
Java_com_musicstyleai_app_audio_FluidSynthNative_nativeDestroy(JNIEnv*, jobject, jlong handle) {
    Engine* e = fromHandle(handle); if (!e) return;
    if (e->synth && e->deleteSynth) e->deleteSynth(e->synth);
    if (e->settings && e->deleteSettings) e->deleteSettings(e->settings);
    if (e->library) dlclose(e->library);
    delete e;
}
