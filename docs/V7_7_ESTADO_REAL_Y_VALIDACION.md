# MUSIC STYLE AI — Consolidated candidate V7.7
## Source and verification status

This package is based on the uploaded `korg-ai-main (2).zip` and the prepared V7.7 project.
It is a development candidate, NOT a claim that every requested feature is complete.

## Confirmed in source inspection
- Android application source and Gradle project files are present.
- `MultiTrackEngine.kt` exists with PCM microphone recording, playback, WAV import and WAV mix export methods.
- `MultiTrackScreen.kt` exists and is referenced by `MusicStyleAIApp.kt`.
- Android version metadata is `versionCode 77`, `versionName 0.77.0-alpha01`.
- The archive passes ZIP integrity validation.

## Not verified / not complete
- No Android Gradle build was run in this environment; GitHub Actions must verify compilation and tests.
- The inspected source contains no DSP implementation for EQ, reverb, delay, chorus or compressor.
- A full clip/region editor, automation and a tested 10-track real-time low-latency mixer are not verified.
- Native Korg PA300 `.STY` export is not verified; Standard MIDI output is not equivalent to a native Korg style.
- HTDemucs/ONNX separation requires a compatible model and device-level inference validation.
- MP3-to-polyphonic-MIDI transcription quality requires end-to-end validation.
- No claim is made that every screen/control is fully functional.

## GitHub upload
Extract the contents of this archive into the repository root so `app/`, `.github/`, `settings.gradle.kts` and `build.gradle.kts` are at the root.
Do not upload the outer ZIP as a nested folder. Preserve the repository `.git` history (web upload does this automatically).
After committing, run GitHub Actions and inspect the full test/build result before installing the APK.
