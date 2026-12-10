// The parts of the bridge a generator cannot write: the save blob (raw
// bytes) and the sound callback going the other way.
#include <jni.h>

#include <cstdint>

extern "C" {
int tp_export_state();
uint8_t *tp_export_ptr();
void tp_import_state(const uint8_t *data, int len);
}
extern void (*tp_sfx_hook)(int);

namespace {
JavaVM *gVm = nullptr;
jobject gListener = nullptr;
jmethodID gOnSfx = nullptr;

// Sounds are only raised from inside calls Java made, so the calling thread
// is already attached.
void forwardSfx(int id) {
  JNIEnv *env = nullptr;
  if (!gVm || !gListener ||
      gVm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) != JNI_OK) {
    return;
  }
  env->CallVoidMethod(gListener, gOnSfx, static_cast<jint>(id));
}
}  // namespace

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_itamapoke_wear_core_CoreExtras_exportState(JNIEnv *env, jobject) {
  const int len = tp_export_state();
  jbyteArray out = env->NewByteArray(len);
  if (out) {
    env->SetByteArrayRegion(out, 0, len, reinterpret_cast<const jbyte *>(tp_export_ptr()));
  }
  return out;
}

extern "C" JNIEXPORT void JNICALL
Java_com_itamapoke_wear_core_CoreExtras_importState(JNIEnv *env, jobject, jbyteArray data) {
  const jsize len = env->GetArrayLength(data);
  jbyte *bytes = env->GetByteArrayElements(data, nullptr);
  if (!bytes) return;
  tp_import_state(reinterpret_cast<const uint8_t *>(bytes), len);
  env->ReleaseByteArrayElements(data, bytes, JNI_ABORT);
}

extern "C" JNIEXPORT void JNICALL
Java_com_itamapoke_wear_core_CoreExtras_setSfxListener(JNIEnv *env, jobject, jobject listener) {
  tp_sfx_hook = nullptr;
  if (gListener) {
    env->DeleteGlobalRef(gListener);
    gListener = nullptr;
  }
  if (!listener) return;
  env->GetJavaVM(&gVm);
  jclass cls = env->GetObjectClass(listener);
  gOnSfx = env->GetMethodID(cls, "onSfx", "(I)V");
  env->DeleteLocalRef(cls);
  gListener = env->NewGlobalRef(listener);
  tp_sfx_hook = forwardSfx;
}
