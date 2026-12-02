# Control Center HONOR — prototype 0.8

Standalone Android app prototype for HONOR/MagicOS. It does not replace the system notification shade and does not use root, Xposed, or Samsung SystemUI hooks.

## Included
- Glass-inspired cards, gradients, rounded corners, and entry/tile animations
- Large live clock and date header
- Customizable quick-tile visibility and saved tile ordering (move tiles up/down)
- Wi-Fi and Internet system panels; Bluetooth, Location, Do Not Disturb/sound, Battery, and Settings shortcuts
- Flashlight toggle (camera permission required)
- Screen brightness slider (requires the user to grant Modify system settings)
- Media volume slider and previous / play-pause / next media-key controls (works only when the active media app accepts media key events)
- Optional draggable floating bubble that opens this app (requires Display over other apps permission)
- Now Playing card that reads the active media session title and artist after the user explicitly enables Notification Access

## Android limitations
- Ordinary apps cannot silently toggle several protected controls such as Wi-Fi, mobile data, and Bluetooth on modern Android; tiles open system panels/settings instead.
- The floating bubble is an app overlay, not a replacement for HONOR Quick Settings. Android or MagicOS may stop its background service.
- Media buttons send standard media-key events; behavior depends on the active player.
- Track details require Notification Access. The app does not read message contents; it uses Android media-session metadata exposed by active media apps. If no compatible media session is active, the card shows a fallback message.
- Brightness requires the special Modify system settings permission. Flashlight requires camera permission.

## Build
Open this folder in Android Studio or AndroidIDE with Android Gradle Plugin 8.6.1 and compile SDK 35. Build the `debug` variant to produce an installable test APK.

## Version 0.6 changes
- Added a Reorder dialog for moving quick tiles up or down. The order is saved locally and restored on next launch.
- Updated app version to 0.6.

## Version 0.7 changes
- Added an optional NotificationListenerService to access active media-session metadata.
- Added a Now Playing card for track title and artist, plus a shortcut to Android Notification Access settings.
- Updated app version to 0.7.


## Version 0.8 – Liquid Glass media & themes
- Album artwork from the active Android media session (when the player provides it).
- Track progress and elapsed/total time; seeking is sent to the active media session.
- Three saved appearances: Lavender Glass, Ocean Blue, and Midnight Dark.
- Full-height scrollable control panel with entrance animation and floating-bubble entry point.
- Media information requires the user to enable Notification Access in Android settings.
- No root or Xposed is used. Protected system toggles may still open Android settings.

This is source code, not a prebuilt APK. Build and test on the target HONOR device before relying on it.

### Build notes
Open the `ControlCenterHONOR` folder in Android Studio (AGP 8.6.1, compile SDK 35, min SDK 26). Let Gradle sync, then build the `app` debug variant. On first run, grant Modify system settings if you want brightness control, Camera permission for flashlight, and Notification access for media metadata/artwork/seek. Floating bubble separately requires Display over other apps.


## Build APK with GitHub Actions (no AndroidIDE required)
1. Create a new GitHub repository.
2. Upload the contents of this project folder to the repository root (so `settings.gradle`, `app/`, and `.github/` are at the top level).
3. Open the repository's **Actions** tab and enable Actions if GitHub asks.
4. Push/commit to `main` or `master`, or choose **Build Control Center HONOR APK** → **Run workflow**.
5. When the run finishes successfully, open the run and download the `ControlCenterHONOR-debug-apk` artifact. Extract it to get `app-debug.apk`.
6. Transfer the APK to the HONOR phone and install it. Android may ask you to allow installation from that file manager/browser.

The workflow builds an unsigned debug APK for testing. It does not publish the APK publicly. Review the source and GitHub workflow before running it.
