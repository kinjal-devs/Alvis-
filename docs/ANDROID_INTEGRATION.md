# ALVIS Android integration

ALVIS is the final application and repository. The existing `index.html` remains the visual source of truth for the ALVIS chat/answer screen.

## Source projects

- ALVIS UI: https://github.com/kinjal-devs/Alvis-
- Mika Android assistant foundation: https://github.com/kinjal-devs/mika
- Coucou Android floating-island implementation: https://github.com/Louis-CFM/coucou/tree/main/android

## Integration decisions

1. Keep the ALVIS visual identity and answer-display UI. Do not replace it with Mika or Coucou screens.
2. Bring Mika's Android app/core modules into this repository as the assistant foundation. Preserve useful AI provider, conversation, memory, speech, and offline capabilities; rebrand packages/application metadata to ALVIS during integration.
3. Bring selected Coucou Android island components into ALVIS: island overlay/presentation, geometry, motion, Mochi rendering/animation where useful, and related permission/overlay handling. Do not bring desktop/macOS code or Coucou's unrelated remote-agent product features.
4. Keep the wake-word implementation isolated as an ALVIS voice module, using the phrase **Wake up ALVIS**. Integrate it through a narrow interface so it does not destabilize Mika's existing voice stack.
5. ALVIS remains one Android app. Do not create separate Mika or Coucou apps.
6. Keep the current simple ALVIS web preview deploy workflow; Android build workflow should be separate and minimal.

## Migration order

- [ ] Import Mika Gradle project structure and Android source into this repository without overwriting the ALVIS web preview.
- [ ] Import the selected Coucou Android island code and required resources/dependencies.
- [ ] Reconcile manifests, Gradle plugins/dependencies, application ID, namespace, permissions, and foreground/overlay service declarations.
- [ ] Connect the ALVIS UI to Mika's assistant session/provider layer.
- [ ] Connect the floating island to ALVIS assistant/voice state.
- [ ] Add the isolated "Wake up ALVIS" wake-word module.
- [ ] Build and run unit tests; then build a debug APK.

## Licensing and attribution

Mika's source is distributed with its own repository license and third-party notices. Coucou's Android code has its own MIT license at `android/LICENSE`; retain the required copyright/license notices for any copied or adapted code. Preserve all third-party notices and do not copy signing keys, local secrets, or generated build outputs.

## Current migration status

This branch establishes ALVIS as the integration target and records the verified source locations and migration boundaries. Source code has not yet been bulk-copied or built; the Android source trees need a coordinated import and Gradle/manifest reconciliation rather than a blind file overwrite.
