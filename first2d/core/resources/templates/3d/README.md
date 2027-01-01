# <NAME>

A code-first FIRST2D 3D project generated for Android. The starter scene builds a
box mesh with libGDX `ModelBuilder`, then renders it with a perspective camera,
a material and a directional light. It does not use a visual scene editor.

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
- `core/src/main/java/<PACKAGE>/screens/RootScreen.java` contains the camera,
  procedural mesh, material, lighting and render loop.
- `assets/models/` is available for your own models. This template does not
  claim GLB, glTF, OBJ or FBX support until the corresponding importer is
  implemented and tested; the starter uses a procedural mesh instead.
- `first2d/project.json` is FIRST2D metadata. Keep it when exporting the project.

No external art, model file, cloud service or network connection is required.
