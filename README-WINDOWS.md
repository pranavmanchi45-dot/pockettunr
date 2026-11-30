# Pocket Tunr for Windows

A Windows desktop companion with the Pocket Tunr black-and-red visual identity. It includes Home, Search, Library, Settings, track search, a preview player, liked songs, and an optional Jamendo provider.

## Build locally on Windows
Install Node.js 20 or newer, open a terminal in `desktop`, then run:

```bash
npm install
npm run dist:win
```

The portable Windows executable is created in `desktop/dist/`.

## Build both APK and EXE without a PC
The GitHub Actions workflow builds both targets when you push the project to the `main` branch. Open your GitHub repository → Actions → latest successful run. Download:

- `PocketTunr-APK` — contains `app-debug.apk` for Android.
- `PocketTunr-Windows-EXE` — contains the portable Windows `.exe`.

## Music source limitations
- Apple iTunes provides searchable metadata, artwork, and 30-second previews; it is not full-song streaming.
- Jamendo provides full-length Creative Commons tracks when you configure your own free client ID in Settings.
- This app does not bypass commercial streaming restrictions or provide every copyrighted song automatically.
