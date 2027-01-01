# <NAME>

A code-first FIRST2D 2D project generated for Android. The starter scene draws a
procedural texture and shapes with libGDX; it does not use a visual scene editor.

## Run

Open this directory in Android Studio, or use the included wrapper:

```sh
./gradlew :android:assembleDebug
```

The debug APK is written to `android/build/outputs/apk/debug/`. Install it with
`adb install -r` or open it from FIRST2D's build screen. The project uses
libGDX 1.14.3 and Java 8 source compatibility.

## Edit

- `core/src/main/java/<PACKAGE>/MainGame.java` creates the root scene.
- `core/src/main/java/<PACKAGE>/screens/RootScreen.java` contains rendering and input.
- `assets/` is packaged into the Android app. Add images, audio, fonts, shaders,
  maps, or data there and reference them from code.
- `first2d/project.json` is FIRST2D metadata. Keep it with the project when exporting.

Use arrow keys to move the sprite and Space to pause its procedural animation.
No external art or network service is required.
