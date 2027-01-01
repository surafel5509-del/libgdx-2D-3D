# FIRST2D verification record

Date: **2027-01-01 (UTC)**  
Workspace: `surafel5509-del/libgdx-2D-3D`  
Branch: `arena/d34ebfe5-libgdx-2d-3d`

## What was actually executed

The sandbox does not contain a full JDK, an installed Gradle distribution, or an Android
SDK. Cache-only tools under `.cache/` were used for the checks below. `.cache/` is ignored
and is not a substitute for the Gradle dependencies declared by the project.

| Check | Result | Evidence |
| --- | --- | --- |
| Core and test compilation with ECJ | **Passed** | `.cache/ecj-core.log`, `.cache/ecj-tests.log` |
| JVM test suite | **OK (26 tests)** in 0.240 s | `.cache/junit-final.log` |
| Generated Demo2D and Demo3D core sources, compiled with **libGDX only** | **Passed** | `.cache/ecj-generated-standalone.log` |
| Android app sources, compiled with ECJ against real API 36 `android.jar` | **Passed** | `.cache/ecj-app.log` |
| Java syntax parsing | **57 files, 0 failures** | production core/app plus generated demo core sources |
| App and generated-project XML | **30 files, 0 failures** | app resources/manifest and both generated projects |
| App resource-reference and activity-source checks | **0 errors** | all local resource references and three activity declarations checked |

The app typecheck used the real Android framework jar downloaded through the GitHub contents
API (`.cache/android-36.jar`). AndroidX and Material classes were supplied by cache-only
stubs in `.cache/stubs/app/`, and `R.java` was generated from the app's actual resources.
This verifies Java signatures and resource IDs; it does **not** replace a real Android Gradle
resource/dependency build.

The generated projects were regenerated after changing their starters to libGDX `Game` and
`ScreenAdapter`. Their four core Java files were then compiled with `.cache/classes/gdx` as
the only compile classpath. Thus the check no longer hides a missing FIRST2D dependency.

## Test coverage

The seven JUnit classes cover:

* metadata parsing, strict required-field validation, round-trips, and validation;
* project creation and template substitution;
* project manager/recent-project lifecycle and workspace-boundary protection;
* file operations, duplicate names, protected paths, and traversal rejection;
* OBJ/g3dj/g3db dependency import and duplicate/partial results;
* ZIP round-trips, duplicate rename policy, ZIP-slip rejection, and overflow-safe size limits;
* scene/component lifecycle, attachment ownership, active-state updates, and transform math;
* rejection of asset dependencies that escape the import source tree or follow symlinks.

The final test run was:

```text
JUnit version 4.13.2-SNAPSHOT
..........................
Time: 0.240

OK (26 tests)
```

The `SNAPSHOT` suffix is the version string in the cache-only JUnit source build; the tests
use the JUnit 4.13.2 sources and Hamcrest 1.3 runtime.

## Real Gradle/APK attempt

Command attempted with the cached JRE and an isolated `GRADLE_USER_HOME`:

```sh
./gradlew :first2d:app:assembleDebug --no-daemon --stacktrace
```

Result: **failed before project evaluation**. The wrapper could not download
`https://services.gradle.org/distributions/gradle-9.9.4-bin.zip`; the remote host terminated
the TLS handshake. The complete output is in `.cache/gradle-app-attempt.log`.

**No non-empty APK exists.** No cloud build, fake preview, or successful-build claim is used.
A real build must be run in an environment with the Gradle distribution, Android SDK,
AndroidX/Material dependencies, and a JDK, followed by an on-disk APK check such as:

```sh
test -s first2d/app/build/outputs/apk/debug/first2d-app-debug.apk
```

## Current delivery boundary

Phase 1 remains **in progress**. The project kernel, templates, file/asset/archive support,
Android shell, and executable JVM/static checks are implemented. The separate-process game
runner, full editor intelligence, real APK build backends, advanced 3D importers, and
instrumented Android verification remain roadmap items as documented in
`docs/FIRST2D_ROADMAP.md`.
