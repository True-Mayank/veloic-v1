# VELOIC — Feel Every Frequency

Native Android offline music-player repository. Brand: VELOIC. UI direction: Levyra-inspired dark/cinematic violet. Local-folder picking follows Android's Storage Access Framework approach (Spotube is a reference, not a runtime dependency). Online catalog/player content is excluded.

## Build APK on GitHub
1. Extract this ZIP.
2. Upload the **contents** of `veloic-repo` to a GitHub repository (keep `.github/workflows/android.yml`).
3. Open **Actions → Build VELOIC APK**. The workflow uses JDK 17 and Gradle 8.9.
4. Download the `VELOIC-debug-apk` artifact from the successful run.

## Present in source
- VELOIC name/tagline and custom vector launcher icon.
- SAF document-tree picker, persistable URI permission request, saved folder URI and restore attempt.
- Direct-child local audio scan; supported audio MIME/extensions; title/artist filename parsing.
- Local ExoPlayer playback; song listing/search; favourites; mini-player; expandable playback controls; seek position/timestamps; previous/play/next; shuffle/repeat; playback speed.
- Playlist-name persistence and create UI.
- Preferences for list/grid, sorting, five theme choices, accent choices, font choice, crossfade duration, reverb intensity and folder reselection.
- GitHub Actions debug APK build workflow.
- Full user-supplied VELOIC specification/reference in `VELOIC-specification.txt`.

## Important: feature completion is not verified
This repository is a functional starter/partial implementation, not yet the complete all-features product described in the specification. Specifically, do not treat controls as complete where only a preference/UI exists:
- Crossfade and Slow + Reverb: actual DSP, pitch preservation, presets, wet/dry, processed-audio export are not implemented.
- Playlists: membership, add/remove/reorder songs, independent playlist sort/view/order and rename/delete are incomplete.
- Levyra-inspired five themes, actual font application, expanded-player styling, accent application throughout are incomplete.
- Full MediaSessionService/MediaController integration, background/notification/lock-screen synchronization and home-screen widget are not implemented/verified.
- Metadata/artwork extraction and editing, rename/delete via Android-supported flows, detailed song info, duplicate finder and robust queue UI are incomplete.
- SAF streamed playback seeking/range behavior and persisted grant validity need device testing.
- No Android build or device test was executed in the generation environment. GitHub Actions may surface compile issues; a successful APK build is not guaranteed.

Use the specification as the implementation target. This status is intentionally explicit so a UI preference is not mistaken for a working audio feature.
