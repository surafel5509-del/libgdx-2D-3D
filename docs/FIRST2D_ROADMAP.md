# FIRST2D — Delivery Roadmap

Phases are ordered so that every phase leaves the app in a **runnable** state. Status legend:
✅ implemented and verified · 🚧 work in progress · ⬜ not started. A checked phase requires
real sources and tests; an architecture document or an empty Gradle module is not delivery.

| Phase | Scope | Status |
| --- | --- | --- |
| 1 | Repository analysis, architecture, Android foundation, project creation, metadata, file management | 🚧 |
| 2 | Code editor: highlighting, tabs, save system, find/replace, navigation | 🚧 |
| 3 | 2D engine integration, templates, input, audio, physics | ⬜ |
| 4 | 3D rendering, camera, materials, glTF/GLB importer, procedural meshes | ⬜ |
| 5 | Asset management, dependency resolution, programmatic drawing APIs | 🚧 |
| 6 | Game runner, runtime logs, debugging, performance monitoring | ⬜ |
| 7 | ZIP export UI, Android build system, APK export | 🚧 |
| 8 | Testing, optimisation, documentation, UI polish, `first2d-tools` CLI | ⬜ |

## Phase 1 — current work

Completed so far:

* Repository analysis and the architecture document (`docs/FIRST2D_ARCHITECTURE.md`).
* Gradle module includes and FIRST2D dependency version entries.
* Pure-Java project model: `ProjectMetadata`, `ProjectSettings`, `ProjectType`,
  `ProjectLanguage`, `Orientation`, `GraphicsConfig`, `TargetPlatform`, `GlVersion`,
  `ProjectIssue`, `ProjectException`, and template-source abstractions.
* Strict metadata validation and `ProjectValidator`.
* `ProjectCreator` plus 2D and 3D template trees under `first2d/core/resources/templates`.
  Generated starters use libGDX `Game`/`ScreenAdapter` directly, so their standalone core
  sources do not need an unpublished FIRST2D artifact.
* `ProjectManager`, recent-project persistence, rename/duplicate/delete/archive operations.
* `FileOperations`, `ProtectedPaths`, `FileIconProvider`, and operation journaling.
* Asset import/dependency resolution and ZIP archive support with tests.
* `core.engine` base classes.
* Android application/runtime manifests, resources, and a mobile IDE shell with project
  creation/opening, recent projects, rename/duplicate/archive/delete, file browsing/editing,
  asset import, documentation, and explicit protected-file confirmations.
* **26 JVM tests pass**, including engine lifecycle, strict metadata, workspace-boundary,
  and asset-boundary regression coverage.
  Core, generated core, and app sources have ECJ typechecks; app typechecking uses the real
  API 36 Android jar plus cache-only AndroidX/Material stubs. The bottom navigation is limited
  to Material's five-item maximum, with Code/Run/Settings available from More.
  See `docs/FIRST2D_VERIFICATION.md`.

Still required before Phase 1 can be marked complete:

* A real Gradle/Android build and a verified non-empty APK. The wrapper attempt in this
  sandbox stopped at the Gradle distribution download (TLS handshake failure).
* Instrumented Android UI tests and a build using the real AndroidX/Material artifacts.

## Phase 2 — next after Phase 1

A basic disk-backed Android editor is present. The remaining editor work is:

* Native Android code editor with seven real tokenizers, line numbers, bracket matching,
  auto-close/indent, find/replace, tabs, undo/redo, save/save-all/autosave, dark theme,
  project-wide search, and an explicit diagnostics/LSP strategy.
* Project-wide search results panel, code folding, tab spill, and optional Java/Kotlin
  language-server transport. Kotlin project creation remains disabled until its toolchain
  is implemented and tested.

## Phase 3

* `:first2d:graphics-2d` drawing API, procedural textures, sprite animation, scene/game-object
  runtime, input, audio, Box2D integration, and working 2D examples.

## Phase 4

* `:first2d:graphics-3d` cameras, lighting, materials, model handles, procedural meshes,
  and a real glTF 2.0/GLB reader. libGDX provides its upstream OBJ loader, and FIRST2D's
  asset layer discovers OBJ/MTL dependencies; a FIRST2D runtime OBJ/MTL loader is still a
  separate item. FBX and glTF/GLB runtime loading are never advertised as supported until
  their importers exist and pass tests.

## Phase 5

* Asset preview and validation, re-import on change, texture atlas packing integration, and
  distance-field font pipeline.

## Phase 6

* Separate-process `GameRuntimeActivity`, real log/FPS/heap bridge, crash report viewer,
  run/stop/restart controls, and lifecycle handling.

## Phase 7

ZIP project import is already available in the Phase 1 shell; portable ZIP export UI is still
required. Real build backends and build UI remain to be implemented. A successful build is
emitted only after an APK exists, is non-empty, and has been verified. Cloud execution is
optional, never mandatory for editing or preview.

## Phase 8

* Instrumented tests on Android devices, `first2d-tools` CLI, performance pass,
  accessibility, tablet layouts, documentation content, and runnable example projects.
