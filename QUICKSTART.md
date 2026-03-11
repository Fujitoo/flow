# Quick Start Guide - Flow

## Building the APK via GitHub Actions

Since you're building from Termux without Android Studio, use GitHub Actions CI/CD:

### Step 1: Push Changes to GitHub

```bash
cd /storage/emulated/0/projects/flow

# Add all changes
git add -A

# Commit with message
git commit -m "feat: your feature description"

# Push to GitHub
git push origin main
```

### Step 2: Trigger Build

The build will start automatically on push. To manually trigger:

1. Go to https://github.com/Fujitoo/flow/actions
2. Click "Android APK Build" workflow
3. Click "Run workflow"
4. Select branch (main)
5. Click "Run workflow"

### Step 3: Download APK

After build completes (~3-5 minutes):

1. Click on the build run
2. Scroll to "Artifacts" section
3. Click "app-debug" to download APK
4. Transfer APK to your phone and install

---

## Local Development (Optional)

If you want to build locally, you need JDK 17:

### Install JDK 17 (Termux)

```bash
pkg update
pkg install openjdk-17
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
```

### Build Locally

```bash
cd /storage/emulated/0/projects/flow
chmod +x gradlew
./gradlew assembleDebug
```

APK will be at: `app/build/outputs/apk/debug/app-debug.apk`

---

## First Time Setup

### 1. Get Cerebras API Key

1. Go to https://cloud.cerebras.ai/
2. Sign up / Log in
3. Go to API Keys section
4. Create new API key
5. Copy the key (starts with `cs-`)

### 2. Install the App

1. Download APK from GitHub Actions
2. Transfer to your Android device
3. Install (allow "Install from unknown sources" if prompted)

### 3. Configure the App

1. Open Flow app
2. Tap "Settings"
3. Enter your Cerebras API key
4. Tap "Save API Key"

### 4. Grant Permissions

1. Tap "Start Floating Button"
2. Grant "Draw over other apps" permission
3. Enable Accessibility Service when prompted
4. Find "Flow" in accessibility settings and enable it

### 5. Start Using

1. Floating mic button appears
2. Tap mic to start listening
3. Speak your text
4. Confirm formatted text
5. Text inserts at cursor!

---

## Troubleshooting

### Build Fails on GitHub Actions

**Error: No toolchains found**
- Solution: Wait, sometimes GitHub runners need time to provision

**Error: SDK not found**
- Solution: This shouldn't happen, but try re-running the workflow

**Error: Out of memory**
- Solution: The build uses GitHub's standard runners, should be rare

### App Crashes

**Floating button not appearing**
- Check: Settings → Apps → Flow → Permissions → "Display over other apps" = Allowed

**Text not inserting**
- Check: Settings → Accessibility → Flow = Enabled
- Some apps (banking, password managers) block accessibility services

**Speech recognition not working**
- Check: Microphone permission granted
- Ensure Google app / Speech services are installed

**"Quota exceeded" message**
- 1000 API calls per day limit
- Resets at midnight local time
- Enable offline mode in settings to use raw text

### API Issues

**"Invalid API key"**
- Double-check the key in settings
- Ensure no extra spaces
- Key format: `cs-xxxxx...`

**"Rate limit exceeded"**
- Cerebras has per-minute limits too
- Wait a few seconds between requests

---

## Git Commands Cheat Sheet

```bash
# Check status
git status

# View recent commits
git log --oneline -5

# Pull latest changes
git pull origin main

# Push new commit
git add -A
git commit -m "fix: description of fix"
git push origin main

# Create new branch for feature
git checkout -b feature/my-feature
# ... work on feature ...
git add -A
git commit -m "feat: my new feature"
git push origin feature/my-feature
# Then create PR on GitHub
```

---

## Commit Message Convention

This project uses [Conventional Commits](https://www.conventionalcommits.org/):

- `feat:` New feature
- `fix:` Bug fix
- `docs:` Documentation only
- `style:` Formatting, no code change
- `refactor:` Code restructuring
- `test:` Adding tests
- `chore:` Maintenance tasks

Examples:
```
feat: add shake-to-cancel gesture
fix: resolve mic button color not updating
docs: update README with setup instructions
refactor: simplify quota manager logic
chore: update Gradle to 8.2
```

---

## Project Statistics

- **Total Files**: 43
- **Lines of Code**: ~2,500
- **Languages**: Kotlin (95%), XML (5%)
- **Min SDK**: Android 8.0 (API 26)
- **Target SDK**: Android 14 (API 34)

---

**Need Help?** Create an issue on GitHub: https://github.com/Fujitoo/flow/issues
