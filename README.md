# ALVIS — Personal AI assistant

ALVIS is the final Android assistant project. Its original dark navy/cyan answer-display design remains the visual direction for the ALVIS experience.

## Repository contents

- `index.html` — lightweight browser preview of the ALVIS answer-display UI.
- `app/` and `core/` — imported Android assistant foundation, currently still carrying ALVIS's original package and product identity.
- `references/coucou-android/` — Coucou Android source retained as a reference for adapting its floating-island interface.
- `docs/ANDROID_INTEGRATION.md` — integration decisions, current status, and remaining work.

## Build

The Android project uses Gradle and JDK 17. A successful CI run will publish a debug APK as the `alvis-debug-apk` workflow artifact.

## Current status

The source foundation has been imported, but ALVIS is **not yet a finished assistant**. The Android app has not yet been rebranded and integrated with the ALVIS UI, the Coucou island is not yet adapted into the app, and the "Wake up ALVIS" wake phrase is not yet implemented. The browser preview is display-only and has no AI backend.

See [Android integration status](docs/ANDROID_INTEGRATION.md) before treating this repository as release-ready.


The ALVIS source-identity migration is maintained in `scripts/rebrand-to-alvis.py` and is applied by the repository workflow.
