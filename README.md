# ZipSync

A personal Android app that takes a full-project zip, commits it to GitHub and fetches the GitHub Actions build. Built with Kotlin, Jetpack Compose (Material 3) and JGit.

**Version:** 0.27.0 · **Requires:** Android 11+

## Features

- Guided first-run setup, a token guide with expiry reminders, and an encrypted GitHub token
- Bottom navigation: Projects (all repositories, sortable), Active (open project tabs) and Settings
- Editor-style project tabs with build status icons; drag to reorder; pin, close and edit from the tab menu
- Project screen with a commit history saved on the phone (instant, then updated quietly), Details and Build pop-ups, an Import row, the repository and the folder
- Zip input from share (including direct project targets), "Open with" or a file picker, with project auto-detection
- Validated clean extraction with an editable keep list; ignored files are never touched
- Manual review with diffs, Auto with a 5-second cancel, and a preview-only mode
- Safety stops for mass deletion, possible secrets and workflow changes
- Background build watching with notifications, error review, "Copy error for Claude" and re-run
- APK download (Wi-Fi by default), install, delete-after-install prompts and the last 3 builds kept
- Version check before commit, Pull latest, a commit details screen and one automatic re-run of builds that fail from network problems
- Share or save APKs, choose how many builds to keep, build time and run link, and failure notifications with Copy error
- Automatic recheck when the network returns: resumed build watches, repeated pushes and refreshed history
- A branch picker, history export, import file checks, a getting-started checklist, a better diff viewer, vibration and sound feedback and a last-project launcher shortcut
- Commit message templates, a saved build history, import from an https link and per-project notification mute
- Windows desktop (Tauri) builds: watch, download and share the installer, tag releases and prune old ones (always asked first)
- Undo through a revert commit; nothing is ever force pushed
- A light/dark theme button in Settings, optional fingerprint or screen-lock app lock
- Settings backup and restore (the token is never included)

## Using it
1. Share a full-project zip to ZipSync, or choose it from a project tab.
2. ZipSync checks the zip, pulls from GitHub and compares files. The folder is not changed yet.
3. Review, then **Commit & Push**. The zip is deleted after a successful push when Android allows it.

- A single wrapper folder is removed. `COMMIT_MESSAGE.txt` at the root becomes the suggested message and is not committed.
- Clean extraction deletes tracked files missing from the zip, except the keep list. Ignored files already on the phone are never deleted or overwritten.
- Pushes are never forced. Commits are made as your GitHub username with GitHub's private no-reply email, taken from the token check. Until then they use `ZipSync <zipship@localhost>`.
- After a push, ZipSync watches every workflow run for that commit. A downloaded APK shows an install pop-up; Android asks you to confirm.
- The history lists recent commits; tap one for Push, Check build or **Undo**, which adds a commit that reverses the latest one and pushes it; nothing is rewritten or forced.
- **Auto-detect:** when a zip arrives from the share menu, ZipSync compares its files with each project and highlights a clear match. You still confirm.
- **Preview only** shows what an import would change without applying the zip. It may still bring the clone up to date with GitHub first, like any import.
- Rechecking a commit whose APK is already on the phone shows it without downloading again; **Download again** forces a fresh download.
- The last 3 downloaded builds are kept. Android refuses to install an older version over a newer one.
- Secret detection is a heuristic and cannot catch everything.

## Setup (phone only)

### 1. Signing secrets
In the GitHub repository: **Settings → Secrets and variables → Actions → New repository secret**.

| Secret | Value |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | The keystore file, Base64 encoded |
| `SIGNING_STORE_PASSWORD` | Keystore password |
| `SIGNING_KEY_ALIAS` | Key alias |
| `SIGNING_KEY_PASSWORD` | Key password |

Keep a private backup of the keystore. Without it, new builds can't update an installed app.

To create your own key in [Termux](https://termux.dev):

```sh
pkg install openjdk-17
keytool -genkeypair -keystore release.jks -storetype PKCS12 -alias zipship \
  -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=ZipSync"
base64 -w0 release.jks
```

With PKCS12, the key password is the same as the keystore password.

### 2. First upload
Create an empty repository on GitHub, unzip this project, then in Termux:

```sh
pkg install git
termux-setup-storage
cd ~/storage/downloads/zipship      # folder containing this README
git config --global --add safe.directory "$PWD"
git init -b master
git add .
git commit -m "Initial release 0.1.0"
git remote add origin https://github.com/YOUR_NAME/YOUR_REPO.git
git push -u origin master
```

Set `user.name` and `user.email` with `git config` if asked. At the password prompt, paste a token.

### 3. Install
Open **Actions → Build APK**, download the `ZipSync-apk` artifact, unzip it and install the APK.

### 4. Token
Create a fine-grained token limited to your repositories with **Contents**, **Workflows** and **Actions** set to read and write. Paste it into the app.

## Permissions and privacy
- **Internet:** talk to GitHub.
- **All files access:** work with project folders you choose.
- **Network state:** hold downloads on mobile data.
- **Notifications, foreground service:** watch builds and report results.
- **Vibrate:** optional feedback when a push or build finishes.
- **Biometric:** optional app lock.
- **Install unknown apps:** open the installer for your own build.

ZipSync sets `core.filemode` and `core.symlinks` to `false` in project clones because phone storage supports neither.

Projects and the encrypted token stay on the device and are excluded from backups. The app contacts only GitHub.

## Development

```sh
gradle testReleaseUnitTest assembleRelease   # JDK 17, Gradle 8.14.3, Android SDK 35
```

See [docs/TESTING.md](docs/TESTING.md) and [CHANGELOG.md](CHANGELOG.md).

## License
[MIT](LICENSE)
