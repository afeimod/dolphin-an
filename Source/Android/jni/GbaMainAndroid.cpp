#include <jni.h>

#ifdef HAS_LIBMGBA
#include <algorithm>
#include "AudioCommon/AudioCommon.h"
#include "AudioCommon/Mixer.h"
#include "Core/HW/SI/SI.h"
#include "Core/System.h"
#endif

#include "VideoCommon/Present.h"

extern "C" {
JNIEXPORT void JNICALL
Java_org_dolphinemu_dolphinemu_features_gba_GbaLibrary_resetGbaCore(JNIEnv*, jclass, jint slot)
{
#ifdef HAS_LIBMGBA
  Core::System::GetInstance().GetSerialInterface().ResetGBACore(slot);
#endif
}

JNIEXPORT void JNICALL Java_org_dolphinemu_dolphinemu_features_gba_GbaLibrary_setGbaVolume(
    JNIEnv*, jclass, jint slot, jint volume)
{
#ifdef HAS_LIBMGBA
  if (slot < 0 || slot >= 4)
    return;

  if (auto* stream = Core::System::GetInstance().GetSoundStream())
  {
    const u32 vol = std::clamp(volume, 0, 0xff);
    stream->GetMixer()->SetGBAVolume(slot, vol, vol);
  }
#endif
}

JNIEXPORT void JNICALL
Java_org_dolphinemu_dolphinemu_features_gba_GbaLibrary_setGCLeftOffset(JNIEnv*, jclass, jint offset)
{
  if (g_presenter)
    g_presenter->SetGCLeftOffset(offset);
}

JNIEXPORT jint JNICALL
Java_org_dolphinemu_dolphinemu_features_gba_GbaLibrary_getGCDrawWidth(JNIEnv*, jclass)
{
  return g_presenter ? g_presenter->GetGCDrawWidth() : 0;
}
}
