# FIRST2D — Architecture & Engineering Plan

> Status: **Phase 1 in progress** (repository analysis and architecture are complete;
> project metadata, templates, file management and the Android foundation are being
> implemented). Later phases are specifications, not claims of delivery. Current
> implementation status is tracked in `docs/FIRST2D_ROADMAP.md`.

---

## 1. Repository analysis (Phase 1, step 1)

### 1.1 What the fork contains

| Item | Value |
| --- | --- |
| Upstream | `libgdx/libgdx` (forked by `surafel5509-del`) |
| Engine version | **libGDX 1.14.3** (`gdx/src/com/badlogic/gdx/Version.java`, `gradle.properties`) |
| Group / version | `com.badlogicgames.gdx` / `1.14.3-SNAPSHOT` (non-release builds) |
| Build system | Gradle (wrapper present), `settings.gradle` multi-project build |
| Java target | 8 (`versions.java = 8`) |
| Android Gradle Plugin | 9.3.3, `compileSdk 36`, `targetSdk 36`, `minSdk 21` |
| Natives | jnigen 3.1.3, fetched from `libgdx-nightlies` S3 / GitHub raw |
| Tests | JUnit 4.13.2, LWJGL/LWJGL3/GWT/Android test modules |

### 1.2 Module map of the existing engine

```
:gdx                              Core engine (pure Java): math, graphics, assets, audio,
                                  input, scenes/scene2d, utils (Json, Xml, Pool, Timer)
:backends:gdx-backend-android     Android backend (AndroidApplication, AndroidGraphics, ...)
:backends:gdx-backend-headless    Headless backend — used by FIRST2D for off-device preview
:backends:gdx-backend-lwjgl3      Desktop backend
:extensions:gdx-box2d:gdx-box2d   Box2D wrapper + natives
:extensions:gdx-bullet            Bullet physics wrapper + natives
:extensions:gdx-freetype          FreeType bitmap-font generation
:extensions:gdx-tools             bmfont, hiero, texturepacker, ktx, etc1, ...
:tests:*                          Engine test suite
```

Key engine facilities FIRST2D builds on (all present and preserved):

* `com.badlogic.gdx.utils.Json` / `JsonReader` / `JsonWriter` — metadata serialisation.
* `com.badlogic.gdx.utils.XmlReader` / `XmlWriter` — Android manifest / resource editing.
* `com.badlogic.gdx.assets.AssetManager` + `AssetLoader` SPI — asset pipeline.
* `com.badlogic.gdx.graphics.g2d.*` — SpriteBatch, TextureAtlas, Animation, ParticleEffect,
  PixmapPacker, NinePatch, BitmapFont.
* `com.badlogic.gdx.graphics.g3d.*` — ModelBatch, ModelInstance, Environment, materials,
  `utils/MeshBuilder`, `utils/shapebuilders`, `loader/ObjLoader`, `loader/G3dModelLoader`.
* `com.badlogic.gdx.math.*` — Vector2/3/4, Matrix4, Quaternion, geometry, collision, Octree.
* `com.badlogic.gdx.scenes.scene2d.*` — Scene2D UI (used by FIRST2D's *runtime* debug overlay,
  never by the IDE UI, which is native Android).
* `com.badlogic.gdx.physics.box2d.*` — Box2D.
* `com.badlogic.gdx.InputMultiplexer`, `InputAdapter` — input routing.

### 1.3 Constraints discovered in the build sandbox

The FIRST2D engineering sandbox has **no full JDK (`javac`), no installed Gradle distribution
and no Android SDK**. A runtime-only JRE 25 was obtained from the `jdk4py` PyPI wheel. Cache-only
ECJ and JUnit tools were obtained through npm/GitHub, and a real API 36 `android.jar` was obtained
through the GitHub contents API. Outbound network access is limited to GitHub, npm and PyPI.

Consequences:

1. The core and Android application sources can be **typechecked with ECJ**, and the pure-Java
   tests can be executed with JUnit. This is not a Gradle, Android resource-processing, D8/R8,
   native, or APK build. The real wrapper attempt was made and failed while downloading
   Gradle 9.9.4 from `services.gradle.org` with an SSL handshake error. No APK is claimed.
2. Verification performed in-sandbox includes executable JVM tests, ECJ typechecking against
   libGDX and the real Android API jar, Java syntax validation, XML well-formedness checks,
   resource-reference checks, and generated-project checks. See `docs/FIRST2D_VERIFICATION.md`.
   AndroidX/Material classes used only for the sandbox typecheck are cache-only stubs, not
   replacements for the real dependencies declared by Gradle.
3. The on-device build pipeline therefore ships in two flavours (see §7): an **on-device
   toolchain** (embedded Java compiler + D8/R8 + APK signer) and an **external Gradle
   backend**. Neither is faked: every status string is derived from real process exit codes
   and real output-file checks. A build is successful only when a non-empty APK exists.

---

## 2. Product definition

**FIRST2D** is a *code-first* 2D & 3D game development environment for Android. It is a mobile
IDE, not a scene editor: every game artefact (scenes, objects, levels, animations) is authored
in Java (Kotlin support is architecturally reserved, see §10) and rendered by the real
libGDX runtime shipped with the app.

Non-negotiable design rules:

* No drag-and-drop scene editor, no visual level editor, no timeline editor.
* No placeholder functionality. Unimplemented subsystems are explicitly identified as roadmap
  items and never report fake success or silently pretend to complete an operation.
* No silent loss: asset dependencies, project metadata and engine files are protected.
* libGDX upstream behaviour is preserved; FIRST2D is an *additive* layer.

---

## 3. Module architecture

FIRST2D lives in the same Gradle build as libGDX (single `./gradlew` invocation, dependency
substitution on `:gdx`, `:extensions:gdx-box2d:gdx-box2d`, `:backends:gdx-backend-android`).
Root `settings.gradle` gains a `:first2d*` include block; root `build.gradle` excludes the
FIRST2D Android modules from the blanket `java-library` configuration that would otherwise be
applied to every root subproject.

```
:first2d:core            Pure-Java kernel: project model, metadata, template engine,
                         file operations, asset import, ZIP archive, engine base classes.
                         Depends on :gdx (Json, Xml, math, utils).
:first2d:graphics-2d     2D drawing API, procedural textures, scene/game-object runtime.
:first2d:graphics-3d     3D camera, lighting, material & model management, procedural meshes,
                         glTF/GLB import SPI.
:first2d:physics         Box2D world wrapper, body/fixture builders, debug renderer binding.
:first2d:assets          Dependency-aware AssetManager front-end + loaders.
:first2d:input           InputRouter, gesture/keyboard mapping, virtual gamepad overlay.
:first2d:runtime         Game runner: separate-process runtime host, log bus, FPS/memory
                         sampling, crash isolation. Depends on :gdx-backend-android.
:first2d:app             Android application (IDE UI): dashboard, wizard, workspace, editor,
                         assets, run, build, settings, docs.
```

Dependency direction is strictly downward: `app → runtime → engine-* → core → gdx`.
`:first2d:core` is the only module allowed to know the on-disk project format.

### 3.1 Package layout (all modules, Java)

```
com.first2d.core.project     ProjectMetadata, ProjectSettings, ProjectType, ProjectManager,
                             ProjectCreator, ProjectValidator, TemplateType
com.first2d.core.files       FileEntry, FileOperations, FileIconProvider, ProtectedPaths
com.first2d.core.assets      AssetImporter, ImportResult, AssetDependencyResolver
com.first2d.core.archive     ProjectArchive, ArchiveReport, ZipSlipGuard
com.first2d.core.engine      First2DGame, GameContext, Scene, GameObject, Component,
                             Transform, SceneManager, Lifecycle
com.first2d.engine.draw2d    Draw2D, ShapePainter, GradientBrush, ProceduralTextures
com.first2d.engine.draw3d    ProceduralMeshes, MeshBuilder2, CameraRig, LightingRig,
                             ModelHandle, GltfImport (SPI)
com.first2d.physics          PhysicsWorld, BodyBuilder, FixtureBuilder, RayCast
com.first2d.assets           AssetBook, LoadTask, AssetDescriptor
com.first2d.input            InputRouter, InputMapping, VirtualGamepad
com.first2d.runtime          RuntimeHost, RuntimeSession, LogBus, RuntimeStats, CrashReport
com.first2d.app.*            Android UI (activities, views, adapters, editor)
```

---

## 4. On-disk project format

Every project directory contains `first2d/project.json` (a project may also carry a legacy
`project.json`; the loader accepts both and migrates on open).

```json
{
  "schema": 1,
  "name": "Space Shooter",
  "package": "com.example.spaceshooter",
  "type": "2D",
  "language": "JAVA",
  "orientation": "LANDSCAPE",
  "width": 1280,
  "height": 720,
  "graphics": { "gl": "GL20", "samples": 4, "vsync": true },
  "target": "ANDROID",
  "createdAt": 1735689600000,
  "modifiedAt": 1735689600000,
  "engineVersion": "1.14.3",
  "first2dVersion": "0.1.0"
}
```

Validation rules (`ProjectValidator`) are strict and reported, never guessed:

* `schema` must equal 1.
* `name` non-empty, ≤ 64 chars, no path separators.
* `package` must match `^[A-Za-z_][A-Za-z0-9_]*(\.[A-Za-z_][A-Za-z0-9_]*){1,}$`.
* `type` ∈ {`2D`, `3D`}, `language` ∈ {`JAVA`} today (Kotlin reserved), `orientation` ∈
  {`LANDSCAPE`, `PORTRAIT`, `SENSOR`}, `target` ∈ {`ANDROID`, `ANDROID_DESKTOP`}.
* `width`/`height` in [160, 4096] and a multiple of 16.
* `graphics.gl` ∈ {`GL20`, `GL30`, `GL31`, `GL32`}.

Project directory layout produced by `ProjectCreator`:

```
<name>/
  first2d/project.json
  core/src/main/java/<pkg path>/MainGame.java
  core/src/main/java/<pkg path>/screens/RootScreen.java
  core/src/main/java/<pkg path>/objects/   (empty, .gitkeep)
  core/src/main/java/<pkg path>/systems/   (empty, .gitkeep)
  android/src/main/AndroidManifest.xml
  android/src/main/java/<pkg path>/AndroidLauncher.java
  android/src/main/res/values/strings.xml
  android/src/main/res/values/styles.xml
  assets/textures/, sprites/, models/, materials/, shaders/, fonts/, audio/, maps/, data/
  config/gradle.properties, config/first2d.properties
  build.gradle, settings.gradle, gradle.properties
  README.md
```

Templates are real, compilable libGDX 1.14.3 projects (Gradle files reference the same
versions as this repository). They are stored as classpath resources of `:first2d:core`
under `templates/2d/**` and `templates/3d/**` and are copied verbatim, with `<TOKEN>` values
substituted (`<PACKAGE>`, `<NAME>`, `<WIDTH>`, `<HEIGHT>`, `<ORIENTATION>`, …).

---

## 5. File management

`FileOperations` performs create / rename / delete / copy / move / duplicate / search on a
project root and returns a `FileResult` (success, or a typed error). Safety rules:

* `ProtectedPaths.isProtected(root, path)` — refuse to delete/rename/move
  `first2d/project.json`, `build.gradle`, `settings.gradle`, `gradle.properties`,
  `android/src/main/AndroidManifest.xml`, `core/`, `android/` unless the caller passes an
  explicit `force` flag **and** the UI shows a confirmation naming the exact path.
* Every mutating call is journaled in `first2d/history.log` (append-only, capped at 1 MB) so
  destructive operations are auditable.
* Copy/move/duplicate are stream-based with a 1 MiB buffer and never follow symlinks.
* Search is extension- and name-based, case-insensitive, bounded (max 500 hits) and runs off
  the UI thread.

## 6. Asset management

`AssetImporter.importFiles(projectRoot, uris, targetDir)` copies content-URI streams into
`assets/` preserving relative paths, then runs `AssetDependencyResolver`:

* `.gltf` → parse with `XmlReader`-independent JSON parsing (`Json`), collect
  `buffers[].uri`, `images[].uri`, `materials` texture references; missing dependencies are
  reported in `ImportResult.missing`, optional ones are copied automatically.
* `.glb` → parse the 12-byte header + JSON chunk, collect the binary chunk (embedded) and any
  external `buffers[].uri` (GLB with external buffer is legal) — reported, never ignored.
* `.obj` → parse `mtllib` and map/texture lines; referenced `.mtl` and image files are
  resolved relative to the OBJ and copied.
* `.mtl` → parse `map_Kd`/`map_Ka`/`map_Ks`/`map_Bump`/`bump`/`d`/`Pr`/`Pm` texture lines.
* Duplicates are detected by SHA-256 of file content and reported, not silently overwritten.

`ImportResult` carries per-file status (`OK`, `DUPLICATE`, `MISSING_DEPENDENCY`, `FAILED`)
with a human-readable message. Nothing is imported partially without the caller being told.

## 7. Build & run pipeline

### 7.1 Run / preview

`RuntimeHost` starts the user's game in a **separate Android process**
(`com.first2d.runtime.GameRuntimeActivity` declared with `android:process=":game"`) so a
native crash or `OutOfMemoryError` in game code cannot kill the IDE. Communication is over a
local `LocalSocket`/`BroadcastReceiver` bridge carrying: stdout/stderr lines, FPS, used heap,
and lifecycle events. `RuntimeSession` exposes `start`, `stop`, `restart`, and a `state`
enum (`IDLE`, `BUILDING`, `STARTING`, `RUNNING`, `STOPPING`, `CRASHED`, `EXITED`).

The game itself is a normal libGDX `AndroidApplication`; FIRST2D injects
`first2d/runtime/GameRuntimeBootstrap.java` into the project's `android` module. That bootstrap
will register the bridge and install a global `Thread.UncaughtExceptionHandler`; it is a Phase 6
delivery item and is not present in the current Phase 1 templates.

### 7.2 Build

`BuildEngine` has two backends behind one interface:

* `OnDeviceBuildBackend` — runs an embedded Java compiler (ECJ bundled in the APK, chosen
  because it is pure Java and runs on Android's ART) over the generated `core` sources,
  compiles resources with `aapt2`, dexes with `d8`, packages with `zipflinger`-style
  `ApkPackager` and signs with `apksigner`. Requires the embedded toolchain download to be
  completed once (documented, user-visible progress). If the toolchain is absent the UI
  says so and offers the external backend — it never reports success without an APK file.
* `ExternalGradleBackend` — writes a `first2d/build-request.json` and shells out to a
  Gradle distribution on the device (or to a user-configured remote worker). Optional, never
  required for editing/preview.

Both backends report real exit codes, real log tails and verify
`apk.exists() && apk.length() > 0` before emitting `BUILD_SUCCEEDED`.

---

## 8. Code editor

Native Android `EditText`-based editor (`CodeEditorView`) with:

* A real tokenizer per language (`JavaTokenizer`, `KotlinTokenizer`, `GlslTokenizer`,
  `XmlTokenizer`, `JsonTokenizer`, `GradleTokenizer`, `PropertiesTokenizer`) producing
  `Token(type, start, end)` spans applied as `ForegroundColorSpan`s on a background thread and
  applied on the UI thread only for the visible window (keeps typing at 60 fps).
* Line numbers in a synchronized gutter view.
* Bracket matching (configurable pairs), auto-closing brackets, auto-indent from the previous
  line's leading whitespace plus block openers, tab/shift-tab indent, undo/redo.
* Find/replace (regex optional), replace-all, match count, case toggle.
* Tabs (`OpenFile` per tab, dirty marker, save / save all, auto-save with debounce).
* Diagnostics: lexer-level structural checks (unbalanced brackets/quotes/block comments)
  plus an optional `LanguageService` SPI. The SPI is a real LSP client over a child process;
  a Java LSP can be attached when a JDK is available on the device. Without a service the
  editor reports exactly what it verified and labels the rest "not checked".

## 9. Threads, memory, lifecycle

* All file I/O, hashing, ZIP work and tokenization run on `Executors` worker threads; results
  are posted to the main thread. No blocking work on the main thread.
* `ProjectManager` keeps an in-memory cache of metadata only (never file contents); project
  contents are read on demand.
* `CodeEditorView` recycles spans and never holds more than the open tabs' text (tabs beyond
  8 are spilled to disk as `.first2d/tmp/tab-<id>.txt`).
* OpenGL resources belong to the game process only. The IDE process never touches EGL.
* Every Activity handles `onTrimMemory` by clearing thumbnail and tokenizer caches.
* The engine API is allocation-light in hot paths: `Draw2D` and `ProceduralMeshes` expose
  reusable scratch buffers and object pools.

## 10. Language & extension strategy

* Java is the first-class language (templates, editor intelligence, build backend).
* Kotlin: `ProjectLanguage.KOTLIN` exists in the model and the tokenizer is implemented; the
  Kotlin Gradle plugin + stdlib wiring is a roadmap item because it adds a large dependency
  and must be validated on-device. The UI hides the option until `first2d.kt.ready=true`.
* Engine modules are separate Gradle projects with `api`/`implementation` boundaries, so a
  new module (e.g. `first2d-net`) can be added without touching existing ones.
* `first2d-tools` (CLI: `first2d create|build|run|export`) is reserved for Phase 8 and shares
  `:first2d:core` so the CLI and the app can never drift apart.

## 11. Security & correctness

* ZIP import validates every entry name against `ZipSlipGuard` (normalise + reject `..`,
  absolute paths, drive letters, NUL) **before** extraction; total uncompressed size is
  capped (default 512 MiB) and reported.
* No network calls in the core kernel; the app has no `INTERNET` permission by default.
* All user-visible paths are relative to the project root; absolute paths are never persisted
  in metadata (only project-relative), so projects stay portable and ZIP-round-trippable.
* Secrets (keystore passwords) are read from `first2d.properties` in the project, which the
  exporter excludes by default and the importer warns about.

## 12. Testing strategy

`:first2d:core` ships JUnit 4 tests (pure JVM) for metadata round-trip, validation failures,
protected paths, file operations, dependency resolution, ZIP export/import round-trip and
ZIP-slip rejection. Android instrumented tests for the wizard → project creation → workspace
flow are planned but are not yet present. The sandbox verification results and their limits
are recorded in `docs/FIRST2D_VERIFICATION.md`.
