# ALVIS Android integration

ALVIS is the final application and repository. Keep the original ALVIS dark navy/cyan answer-display design as the visual source of truth; do not replace it with ALVIS or Coucou product screens.

## Source foundations

- ALVIS UI: https://github.com/kinjal-devs/Alvis-
- Android assistant foundation: https://github.com/kinjal-devs/mika
- Coucou Android reference: https://github.com/Louis-CFM/coucou/tree/main/android

## Required integration

1. Rebrand the Android application to ALVIS (application ID, app label, visible strings, launcher identity, About/support links, and build metadata) while preserving the upstream package namespace until Kotlin packages and generated references can be migrated safely.
2. Keep ALVIS as one Android app. Adapt only the Coucou Android floating-island/pill presentation and its required resources/dependencies; do not ship a separate Coucou app or its computer-link product.
3. Connect the ALVIS UI to the assistant conversation/provider layer. The existing root `index.html` is currently a browser-only display preview and is not connected to AI.
4. Add the requested cloud AI provider(s) with user-configurable credentials and clear error/usage states. Never commit API keys or private credentials.
5. Preserve offline capabilities that are actually supported by the imported Android foundation; clearly distinguish offline from cloud-only features.
6. Implement the wake phrase **Wake up ALVIS** in an isolated wake-word component. It must use explicit microphone permission/foreground-service behavior and must not replace or destabilize the existing speech-recognition stack.
7. Connect the floating island to ALVIS assistant/voice state and provide a reliable way to open the full ALVIS screen.
8. Verify Android build, unit tests, install/launch, network AI flow, offline behavior, overlay permission flow, wake-word behavior, and lifecycle/battery behavior before release.

## Material Capsule-inspired ALVIS capsule

The planned ALVIS-owned capsule feature set and Android integration boundaries are documented in [Material Capsule module specification](MATERIAL_CAPSULE_MODULE.md). This is an implementation plan, not a claim that the runtime is already built. Preserve the existing ALVIS UI and integrate the capsule as an optional, separately permissioned module. Do not request overlay or notification access until the user enables the corresponding feature.

## Repository safety and licensing

- Keep ALVIS's original third-party notices and license.
- Keep Coucou's MIT license at `references/COUCOU-ANDROID-LICENSE` and retain notices for any adapted source.
- Do not copy private signing keys, API keys, tokens, or local secrets into Git.
- Request only the Android permissions needed for enabled ALVIS features; sensitive phone permissions require a clear user-facing reason and explicit opt-in.

## Current verified state

- ALVIS's Android `app/` and `core/` source trees and the Coucou Android reference tree are present in this repository.
- The original ALVIS `index.html` is preserved.
- The imported Android app still uses the `com.alvis.assistant` namespace and application ID, and its app label/product UI have not yet been fully rebranded.
- Coucou is currently a reference tree, not an integrated ALVIS overlay.
- The browser preview has no AI backend.
- The Android build and tests have not yet been confirmed green in this repository.
- The latest Pages deployment failed at the deploy action after artifact upload; the workflow is being narrowed to upload only the preview page instead of the full Android repository.

## Completion checklist

- [ ] ALVIS Android identity and branding
- [ ] Android CI build and test suite green
- [ ] ALVIS UI connected to assistant conversation/provider layer
- [ ] Cloud provider configuration without committed secrets
- [ ] Offline capability verification and user-facing mode status
- [ ] Material Capsule-inspired ALVIS capsule: compact/expanded UI and overlay lifecycle
- [ ] Optional notification listener and supported inline replies
- [ ] Media session controls and playback progress
- [ ] Charging and supported download progress cards
- [ ] Optional quick actions (volume, brightness, flashlight, app shortcuts)
- [ ] Capsule gestures, ALVIS theme settings, privacy controls, and lifecycle tests
- [ ] Coucou floating island adapted and connected to ALVIS
- [ ] Isolated "Wake up ALVIS" wake-word component
- [ ] Android permissions, foreground service, and lifecycle verified
- [ ] Debug APK install/launch verified on a physical Android device
- [ ] Release signing configured outside Git and release APK verified
