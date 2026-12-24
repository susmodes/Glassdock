# GlassDock

Glassmorphism floating dock for Android using AccessibilityService and TYPE_ACCESSIBILITY_OVERLAY.

## Build APK
Open Actions and run Build Android APK. Download the GlassDock-debug-apk artifact from a completed workflow run.

## Enable
Install app-debug.apk, open GlassDock, tap Open Accessibility Settings, then manually enable GlassDock.

## Floating app windows (Freeform)
The app picker launches apps with Android's public `ActivityOptions.setLaunchBounds()` API to request a smaller window. Android only honors launch bounds when the device firmware/launcher supports freeform or another resizable multi-window mode. On devices without that support, Android may open the app full-screen instead. GlassDock cannot force-enable OEM-disabled freeform mode without privileged system access.

No `SYSTEM_ALERT_WINDOW` permission is requested.

## Privacy
The service does not read other apps' window contents, notifications, or passwords, and does not perform gestures or clicks in other apps.

Minimum Android version: Android 8.0 (API 26).
