# Pocket Tunr (com.pockettunr.app)

Black-and-red Android music streaming app. Kotlin, Jetpack Compose, Media3/ExoPlayer.

## Music sources (all legitimate)
- **Apple iTunes Search API** – no key. Real metadata + artwork, 30-second preview streams. Not downloadable.
- **Jamendo** – free licensed full-length tracks, downloads where the artist allows. Needs a free client ID:
  https://devportal.jamendo.com -> create app -> paste the client ID in Pocket Tunr > Settings.
- Tracks with no playable source are shown as "Unavailable". Add providers by implementing `MusicProvider`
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
