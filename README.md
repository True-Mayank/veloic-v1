# VELOIC — Feel Every Frequency

VELOIC is a native Android, offline-first music player project built with Kotlin, Jetpack Compose, and Media3 ExoPlayer.

## Build APK
- Open the project in Android Studio with JDK 17 and Android SDK 35, or push to GitHub and run **Build VELOIC APK** in Actions.
- Workflow artifact: `VELOIC-debug-apk`.

## Included in this revision
- VELOIC identity and launcher vector icon
- SAF audio-folder picker with persisted permission and automatic folder restore
- Direct-child scan for local audio; no online player or online catalog
- Local audio playback through ExoPlayer, track list, search, artist/title parsing
- Mini-player and expandable playback dialog with seek/timestamp, previous/next, shuffle/repeat and speed
- Favorites persisted locally
- Playlist names persisted locally
- List/grid toggle, sort selector, themes/accent/font preference controls
- Crossfade/reverb preference controls and settings persistence
- GitHub Actions debug APK workflow
- Full user specification/reference included as `VELOIC-specification.txt`

## Honest implementation status
This is a substantial feature-oriented build, but it is **not yet a verified release-complete app**. The crossfade and Slow + Reverb switches currently persist preferences and do not yet run DSP processing. Playlist persistence currently stores playlist names; song membership, reorder, and independent per-playlist settings need completion. The theme/font selectors are preference controls; full visual theme and bundled-font rendering need wiring. Background MediaSession service, lock-screen/notification synchronization, artwork/metadata extraction and editing, MediaStore deletion/rename flows, widget, and processed-audio export still require implementation and device testing. A local Gradle build could not be run in this environment.

No online player/catalog is included. Spotube is referenced only for the Android folder-picker approach. Levyra is visual inspiration; its branding/source assets are not copied into VELOIC. Review each upstream repository's license before porting source or assets.
