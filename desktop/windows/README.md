# Echo Music Floating Lyrics — Windows 11 Desktop Companion

Echo Music's official desktop client lives in a separate repository ([`EchoMusicApp/Desktop`](https://github.com/EchoMusicApp/Desktop), written in Go). Until native floating lyrics land directly in `EchoMusicApp/Desktop`, you can run this **zero-install Windows 11 companion** (`EchoFloatingLyrics.ps1`) right out of the box using Windows 11's built-in PowerShell + WPF + Win32 overlay APIs.

## Features
- Always-on-top **Liquid Glass** translucent overlay tinted with the current song's theme from your phone
- Displays synced lyrics (`1–5` lines), translation/romanization, and active **Shadowing** phase badge + progress bar
- Drag anywhere on your Windows 11 desktop; click to toggle centered controls (`Prev Lyric`, `Play/Pause`, `Next Lyric`, `Lock`, `Close`)
- True **click-through lock** (`WS_EX_TRANSPARENT | WS_EX_LAYERED`) so clicks pass straight through to browsers, PDFs, or games underneath
- Uses Echo Connect's local HTTP API (`GET /v1/floating-lyrics` and `POST /v1/floating-lyrics/control`) — zero cloud servers

## Quick Start

### Option A — Same Wi-Fi network
1. Open **Echo Music** on your Android phone (from `feat/floating-lyrics`) and play a song.
2. Find your phone's local Wi-Fi IP address (e.g. `192.168.1.24`).
3. Run on Windows 11:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\desktop\windows\EchoFloatingLyrics.ps1 -PhoneUrl "http://192.168.1.24:45870"
   ```

### Option B — Over USB (works even on isolated Wi-Fi)
```powershell
adb forward tcp:45870 tcp:45870
powershell -ExecutionPolicy Bypass -File .\desktop\windows\EchoFloatingLyrics.ps1
```

## Native `EchoMusicApp/Desktop` (Go) Integration
See [`FLOATING_LYRICS_ARCHITECTURE.md`](../../FLOATING_LYRICS_ARCHITECTURE.md) for the exact `/v1/floating-lyrics` JSON schema and control endpoints so `EchoMusicApp/Desktop` (Go) can render it natively on Windows 11, macOS, and Linux.
