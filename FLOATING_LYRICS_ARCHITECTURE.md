# Floating Lyrics Architecture

Reference guide for developers and AI agents modifying Echo Music's always-on-top **Floating Lyrics** overlay (Android + Windows 11 desktop companion via Echo Connect).

Conceptually inspired by [LyriMuse](https://github.com/yudaotor/lyrimuse) (macOS always-on-top lyrics overlay, Dynamic-Island capsule, click-through lock, word karaoke, secondary lines, and auto-hide rules).

---

## 1. Goals & Scope

- Float synced (or plain) lyrics on top of other apps when Echo Music is minimized — and seamlessly switch to the active **Shadowing Practice** sentence, phase badge, plain-English meaning / listening tip, and clip/speak progress bar when Shadowing is running.
- Stay **lightweight, smooth, and crash-safe** in a background `Service` using pure Android Views (zero Compose `Recomposer` / `LifecycleOwner` overhead inside `WindowManager`).
- Reuse Echo Music's existing **Liquid Glass AGSL highlight shaders** (`DefaultHighlightShaderString`, `AmbientHighlightShaderString`) on Android 13+ plus internally blurred song artwork (`RenderEffect`, scoped strictly inside the card so other apps behind it are never blurred).
- Provide a **Windows 11 desktop companion** (`desktop/windows/EchoFloatingLyrics.ps1`) and a stable Echo Connect HTTP JSON contract (`/v1/floating-lyrics` + `/v1/floating-lyrics/control`) for native integration in [`EchoMusicApp/Desktop`](https://github.com/EchoMusicApp/Desktop) (Go).

---

## 2. Module & File Map

### Portable Core (`:lyrics`, package `echo.music.iad1tya.lyrics.floating`)
Pure Kotlin — zero Android View dependencies, unit-tested directly on JVM.

| File | Responsibility |
| --- | --- |
| `FloatingLyricsModels.kt` | Enums (`FloatingLyricsStyle`, `FloatingLyricsVisibilityMode`, `FloatingLyricsSecondaryMode`, `FloatingLyricsColorMode`, `FloatingLyricsAlign`, `FloatingLyricsAnchorPreset`, `FloatingLyricsDragPhysics`), `FloatingLyricsConfig`, `FloatingLyricsContent` (incl. `extraLinesBefore` / `extraLinesAfter` for 1–5 lines), `FloatingLyricsRenderState`, `WordKaraokeSpan`. |
| `FloatingLyricsResolver.kt` | Deterministic resolver: `resolveNormalLyrics(...)` (respects `lyricsOffset`, 1–5 context lines, translation/romanization/next fallback), `resolveShadowing(...)` (consistent phase badge, meaning/tip, progress), `findSeekTargetTimeMs(...)` (prev/next lyric sentence seeking), `shouldBeVisible(...)` (visibility modes, pause delay, buffering persistence, force-show), `computeWordKaraoke(...)`, `snapXToEdge(...)`. |
| `FloatingLyricsResolverTest.kt` | JUnit tests covering offset math, secondary fallback, missing/instrumental lines, Shadowing state, visibility rules, buffering/force-show, 1–5 lines, lyric-sentence seeking, karaoke spans, and edge snapping. |

### Preferences (`:core`, `PreferenceKeys.kt`)
All `FloatingLyrics*Key` DataStore preference keys (lines ~615–660).

### Android Overlay Engine (`:app`, package `echo.music.iad1tya.floatinglyrics`)

| File | Responsibility |
| --- | --- |
| `FloatingLyricsManager.kt` | Single process-level owner attached to `MusicService.onCreate()` and detached in `onDestroy()` and `onTaskRemoved()` (when playback stops). Tracks `ProcessLifecycleOwner` foreground/background, live ExoPlayer state (`onIsPlayingChanged`, `onPlayWhenReadyChanged`, `onMediaItemTransition`, `isBufferingToPlay`), Room lyrics/offset/translations, lazy romanizations, auto-fetch (respecting Data Saver), Coil 3 + Palette colors, `ShadowingSessionManager.isSessionActive`, elastic edge-snap animation, synchronous notification fast-path (`handleNotificationAction`), and `LiveSnapshot` / `buildFreshSnapshot()` / `handleRemoteControl()` for Echo Connect. |
| `FloatingLyricsGlassDrawable.kt` | Custom `Drawable` reusing Echo Music's vendored AGSL shaders (`echo.music.iad1tya.ui.component.backdrop.internal.DefaultHighlightShaderString` & `AmbientHighlightShaderString`) on Android 13+, with song-themed translucent water gradient, flowing caustic sheen, convex top meniscus highlight, depth inner shadow, and chromatic prism rim (with API 26–32 Canvas fallback). |
| `FloatingLyricsOverlayView.kt` | Pure Android `FrameLayout` rendering `FLOATING_CARD`, `CAPSULE`, and `MINIMAL_TEXT`; internally blurred album-art backing (`RenderEffect` on API 31+); unified Shadowing badge (`● PHASE`) and flush bottom `3dp` progress bar; 1–5 context lines; word-level karaoke; `VelocityTracker` tilt/squash-stretch + damped spring settle (`FLUID_WATER` / `BOUNCY_RUBBER` / `CRISP`); centered equal-weight controls pill with Prev/Next **lyric sentence** seeking. |
| `FloatingLyricsNotification.kt` | Silent ongoing control notification (`floating_lyrics_channel`, ID `9412`) with **Lock/Unlock**, **Show/Hide**, and **Off** actions + `FloatingLyricsActionReceiver` calling `FloatingLyricsManager.handleNotificationAction(...)` synchronously for instant first-tap response. |
| `FloatingLyricsPermission.kt` | `canDrawOverlays(...)`, `openOverlayPermissionSettings(...)`, and `openAppInfoSettings(...)` (for Android 13+ sideload **Restricted Settings** unlock). |
| `FloatingLyricsPreferences.kt` | Centralized DataStore mapper, `resetAppearanceAndOverlay(...)`, and `syncWithEchoLiquidGlass(...)` (copies blur, opacity, chromatic rim, and depth from Echo Music's global `LiquidGlass*Key` settings). |

### UI, Quick Settings & Host App Hooks

| File | Responsibility |
| --- | --- |
| `app/.../ui/screens/settings/FloatingLyricsSettingsScreen.kt` | Live preview card, permission banner + Android 13+ Restricted Settings (`Open App Info`) guide, master switch, **Reset appearance & overlay settings** dialog, **Liquid Glass** group + global sync, **Display & Style** (`1–5` lines, styles, secondary line, presets), **When to Show**, **Shadowing Integration**, **Appearance & Layout**, and **Interaction** (drag physics, pass-through lock, tap controls, edge snap). |
| `app/.../quicksettings/FloatingLyricsTileService.kt` | Quick Settings tile toggling Floating Lyrics or unlocking touch pass-through from any app (uses `startActivityAndCollapse(PendingIntent)` on API 34+). |
| `app/.../ui/player/Queue.kt` & `Player.kt` | Dedicated Floating Lyrics button on the player bottom action bar (both new & classic layouts): **tap** toggles on/off, **long-press** opens `settings/floating_lyrics`. Scrollable row prevents overflow on narrow screens. |
| `app/.../ui/menu/LyricsMenu.kt` | Split-tap row: tapping the **row body** opens `settings/floating_lyrics`; tapping the **right-side switch** toggles on/off. |
| `app/.../shadowing/ShadowingSessionManager.kt` | Exposes read-only `isSessionActive: StateFlow<Boolean>` without altering any Shadowing invariant. |
| `app/.../lansync/LanSyncManager.kt` | Serves `GET /v1/floating-lyrics` and `POST /v1/floating-lyrics/control` for Windows 11 desktop / `EchoMusicApp/Desktop`. |
| `app/.../playback/MusicService.kt` | Calls `FloatingLyricsManager.attach(...)` in `onCreate()` and `detach()` in `onDestroy()` and `onTaskRemoved()` (when stopping). |
| `app/.../ui/screens/NavigationBuilder.kt`, `SettingsScreen.kt`, `SearchableSettings.kt` | Route `settings/floating_lyrics`, Settings → Personalize entry, and search index entries. |
| `app/src/main/res/values/floating_lyrics_strings.xml` | String resources. |
| `desktop/windows/EchoFloatingLyrics.ps1` & `README.md` | Zero-install native Windows 11 WPF + Win32 (`WS_EX_TRANSPARENT`) desktop companion overlay polling Echo Connect. |

---

## 3. Critical Invariants & Gotchas (Do NOT Break!)

1. **Prevent zombie overlays in `FloatingLyricsManager.detach()`:**
   Always capture `appContext`, `windowManager`, `overlayView`, and `isViewAttached` into **local vals** *before* nulling the object fields, and call `wm.removeViewImmediate(view)` synchronously if on the main thread (or post the captured locals). Nulling `windowManager` before posting `removeOverlayView()` leaves a permanent frozen overlay on screen when swiping the app away from Recent Apps.
2. **Always detach on `MusicService.onTaskRemoved()` when stopping:**
   If `shouldStopPlaybackOnTaskRemoval(...)` returns `true`, call `FloatingLyricsManager.detach()` before `stopSelf()`.
3. **Never blur the entire screen behind `TYPE_APPLICATION_OVERLAY`:**
   `WindowManager.LayoutParams.FLAG_BLUR_BEHIND` blurs the *entire* display behind a floating window (ruining readability of Google/chats underneath). Keep Liquid Glass blur strictly **inside** the overlay bounds using `RenderEffect.createBlurEffect(...)` on the card's internal album-art backdrop + `FloatingLyricsGlassDrawable` AGSL rim shaders.
4. **Synchronous notification fast-path (`handleNotificationAction`):**
   Never make notification actions wait on `dataStore.data.first()` + `edit(...)` before updating the view. Update in-memory `config` + `forceShowWhilePaused` immediately on the main thread, clear `lastRenderedNotificationKey`, call `evaluateAndRender()`, then persist to DataStore asynchronously.
5. **Keep overlay alive across song changes / buffering:**
   Read `player.isPlaying` and `isBufferingToPlay = (player.playWhenReady && player.playbackState == Player.STATE_BUFFERING)` live inside `evaluateAndRender()`, and reset `lastPausedElapsedMs = null` in `onPlayWhenReadyChanged(true)` and `onMediaItemTransition`.
6. **Touch pass-through (`FLAG_NOT_TOUCHABLE`) safety:**
   Always keep the ongoing notification's **Unlock** action and Quick Settings tile functional so users can never get locked out of interacting with the overlay.
7. **`lyricsOffset` sign convention:**
   Echo Music aligns audio position `pos` with lyric timestamp `pos + lyricsOffsetMs` (equivalently seek target = `entry.time - lyricsOffsetMs`). Keep `FloatingLyricsResolver.resolveNormalLyrics` and `findSeekTargetTimeMs` consistent with `Lyrics.kt` and `SHADOWING_ARCHITECTURE.md`.
8. **Shadowing UI consistency:**
   Pin the slim `3dp` progress bar flush to the bottom edge of `cardFrame` (not inside `cardContainer`) and keep identical padding, typography, alignment, and card styling across Normal Lyrics and Shadowing so phase transitions never jump card height. Hide the floating badge row in `CAPSULE` mode to preserve pill symmetry.
9. **Android 13+ Restricted Settings (sideloaded APKs):**
   Android blocks `SYSTEM_ALERT_WINDOW` on sideloaded APKs with *"App was denied access"*. Do **not** attempt to bypass OS security; keep the **Open App Info** helper and 3-step guidance (`App Info → ⋮ → Allow restricted settings → Grant permission`).
10. **APK distribution on mobile:**
    The platform's `attach_project_resource` tool has an **8 MB** limit (the `arm64GmsDebug` APK is ~152 MiB), and `uploads.github.com` requires the GitHub Actions token. `.github/workflows/build-floating-lyrics-apk.yml` uploads the **raw unzipped `.apk`** directly to a rolling GitHub pre-release (`floating-lyrics-preview`) so Nothing Phone / mobile users never hit `.zip` extraction errors.
11. **Never let `ImageView` backdrop layers participate in `WRAP_CONTENT` measurement:**
    `cardFrame` in `FloatingLyricsOverlayView.kt` is a custom `OverlayCardFrameLayout` that measures **only `cardContainer`** (capped to `45%` of screen height) and then sizes `glassArtBackdrop` and `glassLayerView` strictly to `MeasureSpec.EXACTLY(cardW, cardH)` (plus `Precision.EXACT` `256x256` artwork in `FloatingLyricsManager.loadArtworkAndPalette`). Putting an `ImageView` with `MATCH_PARENT` directly inside a standard `WRAP_CONTENT` `FrameLayout` inflates the overlay window across the whole screen when density-scaled album art loads.
12. **Real AGSL Liquid Glass pipeline & live global sync:**
    `FloatingLyricsOverlayView.applyOpticalRenderEffect(w, h)` chains `Vibrancy` (`glassSaturation`) → exact `Blur` (`0` = crystal clear water, never inflated/floored) → Echo Music's vendored `RoundedRectRefractionShaderString` / `RoundedRectRefractionWithDispersionShaderString` (`RenderEffect.createRuntimeShaderEffect` on API 33+, `refractionAmount` negative for convex inward magnification, guarded for `w > 1 && h > 1`). When `FloatingLyricsSyncGlobalGlassKey` is ON, `FloatingLyricsPreferences.readConfig` live-reads all global `LiquidGlass*Key` settings from `settings/appearance/liquidglass` (`GlassEffectSettings`), and tapping the row body navigates directly there.

---

## 4. Echo Connect Desktop API Contract (Windows 11 / `EchoMusicApp/Desktop`)

Both endpoints run on Echo Connect's existing local HTTP/1.1 server (`_echomusic._tcp.`, default port `45870`, or `127.0.0.1:45870` via `adb forward tcp:45870 tcp:45870`):

- **`GET /v1/floating-lyrics`** — Returns on-demand live JSON snapshot:
  - `hasData`, `trackId`, `trackTitle`, `trackArtist`
  - `primaryText`, `secondaryText` (nullable), `extraLinesBefore[]`, `extraLinesAfter[]`
  - `badgeText` (nullable), `progressFraction` (nullable `0.0–1.0`)
  - `isPlaying`, `isShadowing`, `hasLyrics`, `isInstrumental`, `locked`, `visible`, `lineCount`
  - `bgColor`, `textColor`, `accentColor` (unsigned 32-bit ARGB integers)
  - `bgOpacity`, `cornerRadiusDp`, `liquidGlassEnabled`, `glassBlurRadiusDp`, `glassTintStrength`, `glassHighlightIntensity`, `glassChromaticAberration`, `glassDepthEffect`, `glassShimmer`, `dragPhysics`, `positionMs`, `updatedAtMs`
- **`POST /v1/floating-lyrics/control`** — Body: `{"action": "<action>"}`
  - Supported actions: `"prev_line"`, `"next_line"`, `"play_pause"`, `"toggle_lock"`, `"toggle_visible"`.
  - Returns updated snapshot JSON with `"ok": true`.
