# QuestSoundboard changes

This source fork adds a first-pass multi-file soundboard to the existing VirtuMic app.

## Implemented in this source patch

- Select multiple audio documents using Android's document picker.
- Keep persisted read access to selected audio documents.
- Save the soundboard URI list locally and restore it when the app starts.
- Show each audio file as an individual Play/Stop row.
- Reuse the existing MediaController for every sound instead of reconnecting for each button press.
- Use the configured preferred microphone format for all soundboard items so item changes keep the same AudioMission format.
- Let a sound finish without tearing down the microphone session.
- Make Stop pause and rewind the current sound while leaving the microphone session alive.
- Give the fork a separate Android application ID (`com.indidevs.questsoundboard`) so it can be installed alongside the official VirtuMic app.
- Add a GitHub Actions workflow to attempt an ARM64 Bazel APK build.

## Important limitations

- The code has not been compiled in this environment because Bazelisk, the Android SDK, and the Android NDK are not installed here.
- The GitHub Actions workflow is provided for a remote build, but it still needs to be run in the repository.
- Audio routing must be tested on the actual Quest 3. Android's virtual-microphone and audio-policy permissions may behave differently on Horizon OS.
- GILLA must be tested separately to confirm that it accepts the virtual microphone as its voice-chat input.
- The uploaded Lollipop MP3 is not included in this source archive. Import it from the Quest's file picker after installing the app.
