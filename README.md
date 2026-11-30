# Pocket Tunr (com.pockettunr.app)

MONOLITH × CHROMA: a dark editorial music experience with stretched display typography, acid-lime identity accents, and adaptive magenta/violet/cyan artwork atmosphere. Android uses Kotlin, Jetpack Compose and Media3/ExoPlayer; Windows uses Electron.

## Music sources (all legitimate)
- **Apple iTunes Search API** – metadata and artwork only. Its 30-second previews are deliberately not playable in Pocket Tunr.
- **Audius** – full-length streams for tracks the provider marks streamable; catalogue and availability vary by track and territory.
- **Internet Archive** – searches audio items and only offers files when the item metadata explicitly declares a supported Creative Commons or public-domain licence. This is an archival/independent catalogue, not a complete commercial music catalogue.
- **Jamendo** – free licensed full-length tracks, downloads where the artist allows. Needs a free client ID:
  https://devportal.jamendo.com -> create app -> paste the client ID in Pocket Tunr > Settings.
- Only playable full-length streams are offered for playback; preview-only sources are not treated as songs. Full-length commercial catalogues require provider licensing. Tracks with no playable source are shown as "Unavailable". Add providers by implementing `MusicProvider`
  (data/Providers.kt) and registering it in `Providers`.

## Build the APK from your phone (GitHub Actions, free)
1. Make a free GitHub account, create an empty repository named `pockettunr` (public or private).
2. Get the project files into it. Easiest on a phone is Termux (install from F-Droid):
   ```
   pkg install git unzip
   termux-setup-storage
   cd ~ && unzip ~/storage/downloads/PocketTunr.zip && cd PocketTunr
   git init && git add . && git commit -m "Pocket Tunr"
   git branch -M main
   git remote add origin https://github.com/YOUR_USERNAME/pockettunr.git
   git push -u origin main
   ```
   (When asked for a password, paste a Personal Access Token: GitHub > Settings > Developer settings >
   Tokens (classic) > tick "repo" and "workflow".)
3. Open the repo > **Actions** tab > "Build Pocket Tunr APK" (it starts by itself after the push, or press Run workflow).
4. When it turns green (about 5-8 minutes), open the run and download the **PocketTunr-APK** artifact (a zip containing app-debug.apk).
5. Unzip, tap app-debug.apk, allow "install unknown apps" for your file manager/browser, install.

If the build fails, open the failed step and send the red error text to get it fixed.

## Alternative: build on the phone with AndroidIDE
Install AndroidIDE (androidide.com), unzip the project, "Open saved project", Build > assembleDebug.
It needs a Gradle wrapper; if it complains, use the GitHub route above.

## Windows desktop build
A matching black-and-red Windows desktop companion is included in `desktop/`. See `README-WINDOWS.md`. The GitHub Actions workflow builds both the Android APK and Windows portable EXE and uploads them as separate artifacts.

## Product limitations
- Full-length playback is available only when a provider supplies an authorized full stream. This does not guarantee every commercial Bollywood, Telugu, Tamil or international release.
- Jamendo format selection requests MP3 96k, MP3 VBR, OGG or FLAC where the track provides that format. Audius and Internet Archive use source-provided formats. Synchronized lyrics and an in-app device picker still require additional provider integration.
- The app is free to listeners; no Premium paywall is included.
