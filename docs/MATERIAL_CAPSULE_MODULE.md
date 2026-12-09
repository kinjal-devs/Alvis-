# ALVIS Capsule module — Material Capsule feature reference

This document defines the ALVIS-owned implementation of the Material Capsule-inspired feature set. It is a functional reference, not a claim that Material Capsule's private source code or internals have been obtained.

## Product boundary

- ALVIS remains the single Android application and the owner of the capsule.
- Keep ALVIS's dark navy/cyan visual identity. Use Material You colour adaptation as an optional accent mode, not as a replacement for the ALVIS theme.
- Coucou remains a separate source reference for floating-island presentation. Do not ship a second Coucou app or copy unrelated Coucou product features.
- Build each event source as an independent module feeding one capsule state/reducer and one presentation layer.
- Every sensitive integration is opt-in, permission-gated, and has a visible off switch.

## Target feature set

1. Compact floating capsule with collapsed, expanded, and transient event states.
2. Notification previews, with replies only when the source notification exposes a supported reply action.
3. Media-session controls and playback progress.
4. Charging and battery state.
5. Download progress when exposed by Android notifications or a supported download provider.
6. Optional quick actions: volume, brightness, flashlight, and app shortcuts.
7. Tap, swipe, and dismiss gestures; respect touch targets and accessibility.
8. Theme settings: ALVIS navy/cyan default, optional wallpaper-derived accent, capsule size, corner radius, and animation intensity.
9. A reliable route from the capsule to the full ALVIS activity.

## Proposed module boundaries

- `capsule/model/`: immutable event and UI-state models; no Android service dependencies.
- `capsule/state/`: reducer that merges event sources, applies priority, deduplicates events, and expires transient cards.
- `capsule/ui/`: Compose capsule surface, compact/expanded layouts, accessibility labels, and animation.
- `capsule/overlay/`: overlay permission check, window lifecycle, and foreground-service ownership. Never start an overlay silently.
- `capsule/notifications/`: NotificationListenerService adapter; expose only notification fields needed for the enabled UI.
- `capsule/media/`: MediaSessionManager listener and TransportControls adapter.
- `capsule/system/`: battery/charging, download, audio, brightness, and flashlight adapters.
- `capsule/settings/`: opt-in feature switches, theme choices, and permission status.

All Android callbacks should be translated into typed events before reaching the reducer. UI code must not directly own notification listeners, media sessions, or system services.

## Android API and permission policy

| Capability | Android integration | Gate / limitation |
|---|---|---|
| Floating capsule | WindowManager overlay | User must explicitly grant draw-over-other-apps access; show a clear enable/disable control |
| Notification preview | NotificationListenerService | User must explicitly enable notification access in system settings |
| Notification reply | Notification RemoteInput action | Available only when the notification provides a compatible reply action |
| Media controls | MediaSessionManager / active sessions | Use supported session controls; do not scrape other apps |
| Battery / charging | Battery broadcasts / BatteryManager | No special user permission for basic battery state |
| Download progress | Notifications / DownloadManager where applicable | Only show progress actually exposed by the source |
| Volume | AudioManager | Respect stream and device restrictions |
| Brightness | Settings.System | Check write-settings access before offering direct adjustment |
| Flashlight | CameraManager | Handle missing flash hardware and camera-in-use errors |
| Wallpaper-derived colour | WallpaperColors / system dynamic colour | Optional; retain ALVIS palette fallback |
| App shortcuts | PackageManager / launch intents | Query only what the feature needs; respect package-visibility rules |

Do not request AccessibilityService access for ordinary capsule rendering, notifications, or media controls. Do not add broad package visibility or unrelated sensitive permissions. If a future feature genuinely requires a sensitive permission, document its purpose and request it only when the user enables that feature.

## Event and state contract

Use a small sealed event set, for example:

- `NotificationPosted`, `NotificationRemoved`
- `MediaSessionChanged`, `MediaPlaybackChanged`
- `BatteryChanged`
- `DownloadProgressChanged`
- `QuickActionRequested`
- `CapsuleExpanded`, `CapsuleCollapsed`, `CapsuleDismissed`

The reducer should define deterministic priority (for example: call/media session, user-requested action, notification, download, charging), stable event IDs, bounded queue size, and explicit expiry. Sensitive notification text should not be persisted by default.

## Delivery phases

### Phase A — safe foundation
- Add typed event/state models and reducer tests.
- Add Compose compact/expanded capsule surface in ALVIS styling.
- Add explicit overlay permission onboarding and lifecycle-safe show/hide.
- Connect a capsule entry point to the existing ALVIS activity.
- Keep the feature disabled until the user enables it.

### Phase B — event sources
- Add notification listener with user-controlled app/category filters.
- Add media session controls and progress.
- Add battery/charging and supported download events.
- Add privacy controls, dismiss actions, and lifecycle tests.

### Phase C — quick actions and polish
- Add opt-in volume, brightness, flashlight, and app shortcuts.
- Add gestures, reduced-motion support, wallpaper-derived accent option, and sizing controls.
- Test on Android 10+ and manufacturer background restrictions, including Realme/ColorOS behaviour.

## Acceptance criteria

- ALVIS still launches and its existing assistant, voice, and conversation features remain unchanged when the capsule is disabled.
- No overlay appears before the user grants permission and enables the feature.
- Notification access is separately explained and optional.
- Unsupported notification replies, media controls, or download progress degrade gracefully.
- The capsule can be dismissed and reliably reopened from ALVIS.
- Service start/stop, screen-off, process recreation, rotation, and permission revocation are handled.
- Unit tests cover reducer priority, deduplication, expiry, and disabled state.
- Android build, lint, and tests pass before claiming the feature is implemented.

## Current implementation status

This file is the integration specification. It does not mean the capsule runtime, notification listener, overlay service, media adapter, or quick actions have been implemented or tested yet.
