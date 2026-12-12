# MegaLearn

MegaLearn is an offline-first Android language-learning app. The interface and
lesson explanations are in Hindi; the included starter courses cover English,
French, Spanish, German, Japanese, Korean, Chinese, Arabic, Russian,
Portuguese, Italian, and Hindi. Lesson content is bundled in
`app/src/main/assets/lessons.json`; learner progress is stored locally with
Room. The app does not request the Android Internet permission.

## Open and build

1. Install Android Studio (or the Android SDK and JDK 17).
2. Open this folder in Android Studio and allow Gradle sync to finish.
3. Use **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. The debug APK is written to
   `app/build/outputs/apk/debug/app-debug.apk`.

The project uses Android Gradle Plugin 8.7.3, Kotlin 2.0.21, compile SDK 35,
and minimum Android API 29 (Android 10). Android Studio may prompt to install the Android
SDK platform and build tools.

## Downloading the Android 10 APK

Every push to `main` builds a signed debug APK in GitHub Actions and publishes
it as the `v1.0.0` release asset. Open the repository's **Releases** page and
download `app-debug.apk`; enable installation from your browser or file manager
if Android asks.

## Offline behavior

- Language lessons and quiz content are read from the bundled JSON asset.
- Course selection, XP, hearts, streaks, lesson completions, and correct-answer
  totals are saved to the local Room database.
- Word pronunciation uses Android Text-to-Speech. Offline playback depends on
  an offline voice for the selected language being installed on the device;
  no audio or speech-recognition service is downloaded by the app.
- The leaderboard is a local personal score view and does not sync or compare
  scores with other devices.

## Included learning loop

Choose a course, study vocabulary and a Hindi grammar note, review a translated
sentence, and complete the multiple-choice/translation quiz. Correct answers
earn XP, wrong answers reduce hearts, and lesson results unlock progress badges
and advance the daily streak.
