# Building the MusicPlayer APK (No Desktop Required)

Since Gradle doesn't support ARM64 native libraries on-device, use **GitHub Actions** to build in the cloud.

## Option 1: GitHub Actions (Recommended)

### Prerequisites
- GitHub account (free)
- Git installed on device (available in AndroidHarness)

### Steps

1. **Create a GitHub repository:**
   - Go to https://github.com/new
   - Name it `MusicPlayer`
   - Don't initialize with README (we have files)

2. **Push from AndroidHarness:**
   ```bash
   cd /storage/emulated/0/Android/data/com.androidharness.app/files/workspace
   git init
   git add .
   git commit -m "Initial commit: MusicPlayer app"
   git branch -M main
   git remote add origin https://github.com/YOUR_USERNAME/MusicPlayer.git
   git push -u origin main
   ```

3. **Trigger build:**
   - Go to your repo on GitHub
   - Click **Actions** tab
   - Click **Build Debug APK** workflow
   - Click **Run workflow** → **Run workflow**

4. **Download APK:**
   - Wait 3-5 minutes for build
   - Click the completed workflow run
   - Scroll to **Artifacts** → Download `app-debug-apk`
   - Transfer to phone and install

---

## Option 2: GitLab CI (Alternative)

Same concept, uses `.gitlab-ci.yml` instead.

---

## Option 3: Manual Build on Another Device

If you get access to any computer (even a friend's):
```bash
git clone https://github.com/YOUR_USERNAME/MusicPlayer.git
cd MusicPlayer
./gradlew :app:assembleDebug
# APK at app/build/outputs/apk/debug/app-debug.apk
```

---

## What's in the App

✅ **Complete Features:**
- Room database (Tracks, Playlists, Favorites, EQ, Sleep Timer)
- Hilt dependency injection
- Media3/ExoPlayer playback service with notification
- 10-band Equalizer (system + software fallback)
- Sleep Timer with countdown
- Lyrics viewer (LRC parser)
- MediaScanner (local files)
- DownloadManager (OkHttp)
- Compose UI: Library, Playlists, Player, Settings, EQ, Sleep, Lyrics
- Material3 theming (Light/Dark/System)
- Navigation + Permissions

⏳ **Pending:**
- Streaming URL playback
- Final device testing

---

## Troubleshooting

**Git push fails:** Use a Personal Access Token instead of password:
- GitHub Settings → Developer settings → Personal access tokens → Generate new token (classic)
- Use token as password

**Actions fail:** Check the workflow logs for specific errors (usually missing licenses or dependencies)

**APK won't install:** Enable "Install unknown apps" for your file manager/browser
