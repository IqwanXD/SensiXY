#include <jni.h>

extern "C" {

JNIEXPORT jint JNICALL
Java_ru_floating_SensixyJni_applySensitivity(JNIEnv *env, jclass clazz, jint xScale, jint yScale) {
    return xScale * 100 + yScale;
}

JNIEXPORT jstring JNICALL
Java_ru_floating_SensixyJni_getVersion(JNIEnv *env, jclass clazz) {
    return env->NewStringUTF("sensixy-1.0");
}

}