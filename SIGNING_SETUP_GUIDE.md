# Hisab Khata-AI — Permanent Android Signing Setup Guide

**Application ID / Package Name:** `com.hisabkhataai.hamiflab` (Never change this)

This project uses a **permanent two-key signing system**:
- **Permanent Debug Keystore** → For testing Debug APKs (`HisabKhataAI-Debug-APK`).
- **Permanent Release Keystore** → For production Release APKs (`HisabKhataAI-Release-APK`) and Google Play Store AABs (`HisabKhataAI-Release-AAB`).

Normal builds **never** generate random keys. Once you complete the one-time setup below, every future build automatically reuses your exact same keys and increments `versionCode`, so updates always install smoothly without uninstalling the app.

---

## Required GitHub Repository Secrets (7 Total)

### Release Signing Secrets (4)
1. `KEYSTORE_BASE64` — Contents of `KEYSTORE_BASE64.txt`
2. `STORE_PASSWORD` — Release keystore password
3. `KEY_PASSWORD` — Release key password
4. `KEY_ALIAS` — Release key alias (default: `upload`)

### Debug Signing Secrets (3)
5. `DEBUG_KEYSTORE_BASE64` — Contents of `DEBUG_KEYSTORE_BASE64.txt`
6. `DEBUG_STORE_PASSWORD` — Debug keystore password
7. `DEBUG_KEY_ALIAS` — Debug key alias (default: `androiddebugkey`)

---

## One-Time Setup from Your Android Phone (No PC Required)

### Step 1: Generate Your Permanent Keys (Run Once Only)
1. Open Chrome on your Android phone and go to your GitHub repository.
2. Tap **Actions** (top bar).
3. Tap **One-Time Setup — Generate Permanent Signing Keys**.
4. Tap **Run workflow** → Keep **Both (Debug + Release)** selected → Tap green **Run workflow**.
5. Wait ~30 seconds for the green checkmark (✅), then open the completed run.

### Step 2: Download & Back Up Safely
1. Scroll to the **Artifacts** section and download **`HisabKhataAI-PRIVATE-Signing-Backup`**.
2. Extract the ZIP file in your phone's Files app.
3. **Important Backup:** Upload the extracted folder (including `.jks`, `.keystore`, and `GITHUB_SECRETS_COPY_PASTE.txt`) to your **private Google Drive** or secure password manager. Never upload these files to GitHub source code.

### Step 3: Add the 7 GitHub Secrets
1. In your GitHub repository, open **Settings → Secrets and variables → Actions**.
2. Tap **New repository secret** and add each of the 7 secrets using the exact names and values from `GITHUB_SECRETS_COPY_PASTE.txt`:
   - `KEY_ALIAS`
   - `STORE_PASSWORD`
   - `KEY_PASSWORD`
   - `KEYSTORE_BASE64` (copy all text from `KEYSTORE_BASE64.txt`)
   - `DEBUG_KEY_ALIAS`
   - `DEBUG_STORE_PASSWORD`
   - `DEBUG_KEYSTORE_BASE64` (copy all text from `DEBUG_KEYSTORE_BASE64.txt`)
3. Go back to **Actions → One-Time Setup — Generate Permanent Signing Keys**, open the run, tap the **three dots (`...`) → Delete workflow run** so the temporary backup artifact is removed from GitHub immediately.

---

## Generating Future APK & AAB Builds

1. Open your GitHub repository → **Actions** → **Build Hisab Khata-AI (APK & AAB)**.
2. Tap **Run workflow** and choose:
   - **Debug APK** → downloads `HisabKhataAI-Debug-APK`
   - **Release APK** → downloads `HisabKhataAI-Release-APK`
   - **Release AAB** → downloads `HisabKhataAI-Release-AAB` (for Play Store)
   - **All Builds** → builds and uploads all 3 separately
3. Wait for the build to finish and download your APK/AAB from the **Artifacts** section.

> **Important:** For the very first time switching from an older test APK to your new permanently signed APK, uninstall the old test APK once. After that, every future APK with the same type (Release over Release, or Debug over Debug) will update directly without uninstalling and without losing any user data.
