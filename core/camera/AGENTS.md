# Core Camera Module - AGENTS.md

`core/camera` is a Compose-first module for an in-app CameraX viewfinder screen.

`KoinCamera` owns the CameraX preview and capture. The calling screen requests
camera permission via `onPermissionRequired` and handles the result via
`onCapture`.

## Read First

- Root `AGENTS.md`
- `core/AGENTS.md`
- `core/navigation/AGENTS.md`
- `core/designsystem/AGENTS.md`
- `core/onboarding/AGENTS.md`
