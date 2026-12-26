# Changelog

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versioning: [Semantic Versioning](https://semver.org/).

## [0.42.1] - 2026-12-26

### Fixed
- Rows of chips ("Keep 1, 3, 5, 10", warning size, clean-up mode, artifacts to download, commit mode) no longer squeeze the last chip into a column or cut it off. They slide sideways when they do not fit.

## [0.42.0] - 2026-12-26

### Added
- Settings > Storage: scans every repository the token can see and lists them biggest first, with the artifacts and Actions caches each holds (tap a repo for the details). Totals at the top, with a warning when artifacts pass a size you pick (500 MB, 1, 2 or 5 GB).
- One limit for all repositories: keep the newest 1, 3, 5 or 10 builds (the setting is shared with "Builds to keep on GitHub"). Artifacts of one build stay together.
- "Clean up all" with a preview of what goes and how much it frees, then a confirmation. It deletes the older artifacts and, with "Also delete caches" on, all caches.
- "Also delete caches" also applies after each passing build, for that build's repository.

### Changed
- On a "storage quota" failure, the Free space button opens Storage.

## [0.41.0] - 2026-12-25

### Changed
- Choose project: a zip card on top (name, size, file count), the commit mode as one Default / Manual / Auto switch with icons, Dry run as a Settings-style row, and every project as a card with an icon, a match bar and its percentage. The best match is marked and the list is sorted by match.
- Failed build: a warning card names the problem and what to do ("Artifact storage is full", "Network problem or rate limit", "GitHub refused the token", "The code did not compile"). Known problems get a button: Free space opens Runs and space, Re-run failed jobs, Open Settings. The raw error cards stay below. All action buttons have icons.
- Steps are compact cards with the failed step first.
- Every pop-up shares one look: rounded, on the card color, with an icon above the title (delete and remove pop-ups in red).
- Runs show a running, passed or failed icon in its own color; Releases show a release or tag-only icon.

## [0.40.1] - 2026-12-25

### Fixed
- Details: Local clone showed grey bars for a long time on big projects, because counting changed files has to read the whole folder. Branch and last commit now show first, and "Uncommitted files" says "Counting…" until it is done. Pull and Refresh wait for the count.
- Details: for a build whose APK is already gone and whose version was never saved, "Installed" now shows, using the app's package name from the project's Gradle file (`applicationId`). "Latest version" shows after the next build is downloaded.

## [0.40.0] - 2026-12-25

### Added
- Build history chart: at the top of Build > Build history, the pass rate, passed/total, average and longest time, and one bar per build (green passed, red failed, height is the build time, oldest on the left).
- Copy files from a repository into a project: in the GitHub tab tap "Select files", tick files or folders (the choice stays while you move between folders), then "Copy N to a project". ZipSync downloads the branch, adds the chosen files to the project's current files and opens the normal import review. Same paths are replaced, nothing else changes, and the commit is always Manual so you confirm it.

## [0.39.1] - 2026-12-25

### Fixed
- Details never showed the "Installed" version of other apps. Android 11 and newer hide other apps from ZipSync unless they are declared, and ZipSync declared none. The manifest now declares apps with a launcher icon, which covers the apps it builds. This also fixes the "already installed" check used by Auto update and the install pop-up.
- With Auto update the APK is deleted before Details was ever opened, so the version was never read and Details said "Shown after the APK is downloaded." The version is now saved as soon as the build is downloaded.
- Details can also read the version from a saved earlier download of the same commit.
- The Details row is named "Latest version" next to "Installed".

## [0.39.0] - 2026-12-25

### Added
- Releases screen: Build menu > "Releases and tags" lists the releases and tags of the repository (pre-release and draft marked, tags without a release too). Select some and delete them with their tags; it always asks first. Pull to refresh works there.
- GitHub tab: "Make <branch> the default branch" for your own repositories, with a confirmation. It needs Administration read and write on the token.

### Changed
- "Retry failed builds" now re-runs up to 2 times and also recognises rate limits (HTTP 429, "Too many requests") and failed Maven downloads as network problems. A real code error is still never re-run.

## [0.38.1] - 2026-12-25

### Fixed
- After an automatic update, Details kept showing the old "Installed" version until you left and came back. The installed version is now checked again as soon as an install finishes.
- After an automatic update, the Build tab shows "Updated to x" (or "Update failed ...") as its note, because the APK is deleted and the tab had nothing left to show.
- Details' clone status (changes, ahead and behind) is read again when a new commit is built and when a build finishes, not only with the Refresh button.

## [0.38.0] - 2026-12-25

### Added
- History: a drop-down arrow on commits that have more than one message line. It shows the lines below the subject, with "-" lines as bullets. The same lines show on the commit details screen. Older entries get theirs after the next history refresh.
- Build log as cards: one card per step, steps with errors in red and open, a search field that keeps the matching lines, and a "Next error" button.
- Pull to refresh on Projects (reloads history of opened projects), Runs and the GitHub tab (repository list and folders).

### Notes
- Diff in commit details already existed: open a commit and tap a file.

## [0.37.0] - 2026-12-24

### Changed
- A failed build shows its errors as cards, one per failed task or error, instead of one block of raw text. Repeats are merged, long addresses wrap inside the screen, and "Show all" opens the rest.

## [0.36.1] - 2026-12-24

### Fixed
- The GitHub tab opened a repository on GitHub's default branch, which can be an old `main` when your project pushes to `master`, so the zip held old files. It now starts on the branch your saved project uses.
- The button says which branch it downloads ("Download zip of master").

## [0.36.0] - 2026-12-24

### Added
- GitHub tab in the bottom bar (Settings stays). It lists your repositories with search, and "Open any repository" opens any repo by link or `owner/repo`, including public repositories of others.
- Inside a repository: a branch picker, folders and files (text files up to 1 MB open in a viewer), Back goes up a folder before it leaves.
- Download zip of the shown branch with a size counter and Cancel, then Save to Downloads or Share. It is GitHub's archive, without `.git` history.
- Clone into a folder you choose, with progress and Cancel. For your own repositories, "Add as project" follows. Other people's repositories can only be cloned.

## [0.35.1] - 2026-12-22

### Fixed
- Build error in 0.35.0: the Runs screen was not imported in `AppRoot.kt`.

## [0.35.0] - 2026-12-22

### Added
- "Runs and space" in the Build menu: lists the repository's workflow runs with status, commit, age and artifact size, and the total space the artifacts take. Select runs to delete them (with their logs and artifacts) or only their artifacts, or use "Keep latest 5". The run of the build ZipSync is following, and runs still going, are never deleted.
- Setting "Clean up GitHub after a build" (Builds and downloads): Off (default), Old artifacts, or Old runs too, keeping the newest 1, 3, 5 or 10 passing builds. It runs after a build passes and is downloaded, leaves failed builds alone, and reports problems in a notification.

### Changed
- The token permission hint now asks for Actions read and write, which deleting needs.

## [0.34.0] - 2026-12-21

### Added
- Wrong-project check: before committing, ZipSync looks for signs that a zip belongs to another project: its file name, how few of its files exist here, the project name inside `settings.gradle`, `package.json`, `Cargo.toml` or `tauri.conf.json`, and commit-message words compared with this and other projects' recent commits. Two points raise the alarm. A pop-up then says the commit would go to this project, lists the reasons and offers Cancel, "Import here anyway" and "Open <Other> instead" (moves the zip there). It stops Auto commit too.
- Import settings: "Warn if the zip is for another project", on by default.

## [0.33.0] - 2026-12-21

### Changed
- Choosing Auto commit (or Manual commit) in the Import menu is now saved for the project and stays until you pick the other one. Before, it only applied to the zip that was open. New zips follow the saved mode, and it matches the Commit mode chips in Import settings.
- The "Tap to confirm the update" notification is now optional, with a switch "Alert to confirm updates" in Builds and downloads, off by default. When it is off, ZipSync only tries to open Android's confirm screen.

## [0.32.2] - 2026-12-21

### Changed
- Auto update now cleans up after itself: once Android reports the app updated, the downloaded APK is deleted without asking.
- An automatic update no longer opens ZipSync's own pop-ups ("Ready to install", "App installed", "Back from the installer"). The notification (Installing…, Updated to <version>) tells you how it went. If it fails, the "Ready to install" pop-up comes back.

## [0.32.1] - 2026-12-21

### Fixed
- The "Update automatically after a build" switch was not saved: it showed off again when you reopened Import settings. It is now stored with the project and included in backups.

## [0.32.0] - 2026-12-21

### Added
- Auto update: a per-project switch "Update automatically after a build" (Import settings, off by default). When a build passes and the APK is downloaded, ZipSync installs it through Android's session installer. For an app ZipSync installed itself, on Android 12 or newer, Android can update it without a prompt; otherwise it asks you to confirm (a notification also offers "Tap to confirm the update").
- The project's notification now follows the update: Ready to install, Installing…, Updated to <version>. A failure shows the reason (different signing key, not enough storage and so on) and brings back the "Ready to install" pop-up.
- Muted projects still update, but only problems and confirmation questions notify.

## [0.31.0] - 2026-12-20

### Changed
- New colors from the MochiManager palette: cream background with white cards and lavender accents in light mode, deep purple-black with soft lavender in dark mode.
- Removed the light/dark icon from Settings. Use the Theme row (System, Light, Dark).

### Fixed
- The commit message file is found in any letter case (commit_message.txt works like COMMIT_MESSAGE.txt).

## [0.30.0] - 2026-12-20

### Added
- Download progress: the Build pop-up shows a bar with percent and size (for example "12.4 MB of 40.1 MB · 31%") and a Cancel button. The build notification shows the same bar and a Cancel action.
- Setting "Artifacts to download" (Builds and downloads): Signed only (default), Debug only or Both. An artifact counts as debug when its name contains "debug". If the choice matches nothing, ZipSync downloads what exists and says so. With Both, signed files are listed first, and debug files are labelled "Debug".
- Cancelling a download keeps the build result and shows "Download now" to try again.

## [0.29.0] - 2026-12-19

### Added
- A repository with no commits yet now starts on "master" instead of GitHub's "main", so the first commit and push go to master. An empty clone that was on "main" is moved to "master". Repositories that already have commits keep their own branch.

## [0.28.5] - 2026-12-19

### Fixed
- The New folder pop-up now says "Folder already exists." (or "Enter a name." / "That name can't be used.") instead of a generic failure. The message clears when you open another folder.

## [0.28.4] - 2026-12-14

### Fixed
- Adding a project with an existing clone that is on an old branch name (for example "main" after the branch was renamed to "master" on GitHub) no longer fails with "This clone is on branch ...". ZipSync moves the clone to the project's branch when no commits or files would be lost, and an empty clone is simply pointed at the branch. Otherwise it still refuses and says why.

## [0.28.3] - 2026-12-14

### Changed
- Shorter wording across the whole app: hints, empty states, confirmations and status messages (for example "Allow file access in Settings.", "Add a token in Settings.", "Pulled the latest commits.", "Preview only"). No behavior changes.

## [0.28.2] - 2026-12-14

### Changed
- Settings wording is shorter. Pages no longer repeat their title on the card, and the descriptions for permissions, token, builds and downloads, app lock and backup are trimmed. "Ask for fingerprint or screen lock" is now "App lock", "Back up projects" is "Export projects" and "Restore from a backup" is "Import projects".

## [0.28.1] - 2026-12-14

### Changed
- Pop-ups now match the rest of the app: the repository picker has a rounded search field and rows with the default branch (and a lock for private repositories); the folder picker has the DIRECTORY card, an "Up one folder" row, folder rows with arrows and a "New folder here" row; the release, link and repository-link dialogs use the same rounded fields and toggle rows.

## [0.28.0] - 2026-12-14

### Changed
- Add/Edit project: rows for Name and Repository, the same DIRECTORY card as the Active tab (with a Choose button), and an Import settings row. The Name row is back, so a project can be renamed; picking a repository only replaces the name when it is empty or still the old repository's name.
- Import settings are tidy: groups of rows in the Settings card style (Project type, Import, Commit message, Ask before deleting, and Windows releases for Windows projects). Switches are toggle rows; text and number values open small dialogs.
- Every titled section (token, permissions, builds and downloads, app lock, backup, first-run setup) now sits on the same rounded card as Settings and the Active tab.

## [0.27.0] - 2026-12-13

### Changed
- Settings now use rounded cards with rows that have an icon, a label and an arrow. Permissions, GitHub token and Builds and downloads each open on their own page, so Remove token can't be tapped by accident from the main list.
- The Theme row shows System, Light or Dark and opens a small menu; System is back. The sun/moon button in the header still switches between Light and Dark.
- Add/Edit project uses the same rows: Repository, Folder and Import settings. The Name, Repository URL and Branch fields are gone; the name and default branch come from the repository you pick. "Enter a link instead" in the repository list covers repositories that are not listed.
- Messages (snackbars) disappear after 2 seconds, or sooner when you leave the screen.
 - 2026-12-13

### Added
- Releases and tags for Windows projects: after each push ZipSync asks "Create a release?" with a suggested next tag (v1.2.3). Yes creates the tag on the pushed commit through the GitHub API, which starts the workflow; the workflow builds and publishes the release. Existing tags are never moved or overwritten, and a pre-release switch adds `-beta`.
- Optional pruning in the same dialog: "Delete older versions (keep newest N)" lists what would go, says it cannot be undone and only happens when switched on. Only `vX.Y.Z` tags and their releases are touched, and the new tag is always kept.
- Project settings for Windows projects: "Ask about a release after each push", "Never ask" in the dialog, and "Keep the newest releases and tags" (default 10).

### Changed
- The Tauri workflow template marks tags with a suffix (such as `-beta`) as pre-releases. Copy it again from project settings to get this.

## [0.25.0] - 2026-12-13

### Added
- Project type (project settings): Auto, Android or Windows. Auto reads `.github/workflows`; a Tauri or `windows-latest` workflow without Gradle counts as Windows.
- Windows desktop builds: the build keeps `.exe` and `.msi` files from the artifact. The Build pop-up shows them with Share, Save to Downloads and Delete, and there is no install prompt or APK version lookup for them.
- "Copy Tauri workflow" button (project settings, Windows type): a ready `windows.yml` that builds on pushes to master and on `v*` tags, and publishes tag builds as a GitHub Release.

### Removed
- The commit list share button in the branch bar (and the text export behind it).

## [0.24.0] - 2026-12-09

### Added
- Commit message templates: a per-project "Message template" (project settings) with {message}, {project} and {date}, plus preset chips. It is applied to typed and default messages, never to a message from COMMIT_MESSAGE.txt.
- Build history screen (Build 3-dot menu > Build history): every finished build with result, time, duration, size, version and the first error line. It is saved on the phone, so it opens instantly, and updates when a build finishes. Builds from before this version are not listed.
- Import from link (Import 3-dot menu): download a zip from an https link into the normal review. Links must open the zip directly without sign-in.
- Mute notifications per project (tab menu, next to Pin): no notification, sound or vibration when that project's builds finish.

## [0.23.0] - 2026-12-09

### Added
- Branch picker: a "Current branch" bar under the commit list. Its arrow lists GitHub's branches; picking one switches the clone and shows that branch's history. Switching is refused while files are uncommitted, commits are unpushed or an import is open. Branches are never created, merged or deleted.

### Changed
- The share button for the commit list moved from the search row into the branch bar.

### Removed
- History search.

## [0.22.1] - 2026-12-09

### Fixed
- Build error in Settings: the Vibration and sound row used an icon that is not in the bundled icon set; it now uses the Info icon.

## [0.22.0] - 2026-12-09

### Added
- History search: a field above the commit list filters by message, author or short id.
- Share the commit list as a text file (button beside the search field). Build logs can still be shared from the log screen and the failure view.
- Vibration and sound feedback (Settings > Builds and downloads): a short buzz after a push, a buzz and tone when a build finishes, longer on failure.
- Import file checks: a warning for files over 25 MB and for new binary files such as apk, jar, zip, keystore or database files.
- Get started checklist on the Projects screen (token, permissions, first project, first import); Hide it any time, and it goes away once everything is done.
- Diff viewer: Wrap switch, Changes only view and a Next change button.
- A launcher shortcut (long-press the app icon) that opens the project used last.

### Changed
- Shortcut handling prefers the project passed by ZipSync itself over the shortcut id.
- Share-target shortcuts are now limited to 3 projects, to make room for the last-project shortcut.

## [0.21.0] - 2026-12-09

### Added
- Recheck when the network returns (Settings > Builds and downloads, on by default):
  - builds whose watch stopped because of a connection problem resume, which also covers a download that was cut off;
  - a commit or import whose push failed only because the connection dropped is pushed again, and its build is watched;
  - the history of every open tab and the clone status in Details are refreshed.
  Builds that stopped for another reason, such as a rejected token, stay stopped.

### Changed
- When you push a new commit while the last build's APK was never installed, that APK is deleted when the new build starts, and the new build's pop-up says "Replaced the skipped build x.y.z". An APK you installed or chose to keep is never deleted this way.

## [0.20.0] - 2026-12-09

### Added
- APK cards have a 3-dot menu with Share APK and Save to Downloads.
- Settings > Builds and downloads: Keep recent builds (latest only, 3 or 5 per project). Older builds are deleted after the next download.
- The Build banner and Details show how long the build took, and the Build 3-dot menu has Open run on GitHub.
- The failed-build notification shows the first error line and has a Copy error button that copies the same text as the Build pop-up.

## [0.19.1] - 2026-12-09

### Fixed
- The 0.19.0 build failed to compile because `AppRoot.kt` was missing the import for the commit details screen.

## [0.19.0] - 2026-12-09

### Added
- Version check in the import review: warns when `version.properties` is not changed or its VERSION_CODE is not higher, or when `CHANGELOG.md` has no new entry. It only applies to projects that already have those files, and it counts as a warning, so it needs the "I checked these warnings" tick and stops Auto mode.
- Pull latest: an icon button in Details > Local clone fetches and fast-forwards from GitHub, and says plainly when it cannot (uncommitted files, unpushed commits, or both sides changed).
- Commit details: tap a commit in the history and choose Details to see its files, with colored labels and line counts. Tap a file to open or close its diff.
- Auto re-run: when a build fails because of a network or service problem (not a code error), the failed jobs are re-run once by themselves. Settings > Builds and downloads has a switch for it, on by default.

## [0.18.0] - 2026-12-08

### Changed
- The light theme uses the colors of the reference screenshot: background `#F9F9FF`, a stronger blue highlight `#DBE2F9` for selected items, main blue `#445E91` and dark gray-blue `#575E71`. Selected states, tabs, buttons and labels are easier to see. The dark theme is unchanged.

## [0.17.0] - 2026-12-08

### Changed
- The app is renamed from ZipShip to ZipSync: the app name, titles, texts, README and docs.
- The package ID changes from `com.zipship.app` to `com.zipsync.app`. Android treats it as a new app, so it installs next to ZipShip rather than updating it. Settings, projects and the token are not carried over: use Backup > Export in ZipShip and Import in ZipSync (the token is never in a backup, so add it again), then uninstall ZipShip.
- New app icon: two circular arrows around a zip pull, in the periwinkle accent on near-black, with a themed-icon version and a matching notification icon.
- The Build pop-up, the Details latest-build card and the Wi-Fi waiting note now show the build size. Before the APK is downloaded it is GitHub's size for the zipped artifact ("about 12.4 MB"); after the download it is the real APK size.

## [0.16.0] - 2026-12-08

### Changed
- The import review is compact and colored like the history. Each changed file is a thin row with a colored Added, Changed or Deleted label, the path in small type, and +lines in green and −lines in red.
- The summary line colors its parts: added and +lines in green, changed in amber, deleted and −lines in red.
- Tighter gaps and smaller type for the summary, the COMMIT_MESSAGE.txt note, the commit message box and the warnings; the step circles are slightly smaller.

## [0.15.0] - 2026-12-08

### Changed
- Every card in Settings follows the Permissions style: an icon, a title, a muted description and one action at the right. This covers GitHub token, Downloads, App lock and Backup, and the token guide and notes use the same small type.
- The theme is switched with a sun or moon button at the right of the Settings header. One tap switches between light and dark. The Appearance card and the System option are gone; until your first tap the app still follows the phone's current mode.

## [0.14.0] - 2026-12-08

### Changed
- After the history updates, the list scrolls so the latest commit is at the top.
- Import review: Commit & Push is at the right of the zip name, and a long name wraps onto several lines. Cancel import is gone: sliding the pop-up down while a zip is in review cancels the import.
- Project tabs are reordered by long-pressing and dragging. Move tab left and right are removed from the tab menu.
- The open-on-GitHub arrow in the Build steps is thicker, and the Open build button in the Details latest-build card uses the same arrow.
- Details labels (Commit, Version, Branch and the others) are larger and bold.

## [0.13.0] - 2026-12-08

### Added
- A sort button beside + in Projects: Name A to Z or Recently used. Pinned projects stay on top, and the choice is remembered.

### Changed
- The commit history is saved on the phone. It shows instantly, even after restarting the app, and then updates quietly. When the app opens it also loads the history of every tab in Active.
- The Active screen no longer has a title bar, so the tabs sit at the top.
- Details is redesigned as rounded cards with icons. Open build, Refresh and Edit are icon buttons at the right of their card's label, and values are shown under small labels.
- The Build 3-dot menu now opens right below the dots.

## [0.12.0] - 2026-12-08

### Added
- Settings > Appearance: choose System, Light or Dark. System follows the phone.
- The Build pop-up has a vertical 3-dot menu with Download again, Check latest commit and Clear downloads.

### Changed
- Project tabs look like a code editor's: a build status icon and the project name, with a line under the active tab exactly as wide as its icon and name, and a divider below the row.
- The Details and Build buttons are rounded rectangles.
- The app now uses its own colors (near-black surfaces with a soft periwinkle accent, and a matching light version) instead of wallpaper colors.
- The status and navigation bar icons follow the chosen theme.

### Removed
- The fixed button bar at the bottom of the Build pop-up (its actions moved into the 3-dot menu).

## [0.11.0] - 2026-12-08

### Changed
- The commit history is remembered per project: it shows instantly when you return and refreshes in the background after a push, undo or import, or when you pull down on the list.
- Details shows the latest build first.
- The Build pop-up is redesigned: a status banner with commit, version and time; the workflow runs as steps with icons; an APK card with size, version, Install and Delete APK; earlier builds in a collapsed row; and Download again, Check latest commit and Clear downloads fixed at the bottom.
- Darker, higher-contrast colors in dark mode and crisper contrast in light mode, still based on your wallpaper.
- Compact layout everywhere: smaller buttons, tighter gaps and padding.
- After you tap Install and come back from Android's installer, ZipShip asks whether to delete the APK.

### Removed
- The QUERY_ALL_PACKAGES permission, which Google Play Protect may have disliked. "Already installed" and the installed version are now shown only for ZipShip itself.

## [0.10.0] - 2026-12-08

### Changed
- New project screen, styled after GitSync: a scrollable commit history on top, then Details and Build buttons, the Import row, the repository and the folder. The Details, Import, Build and History tabs are gone.
- History rows show the short commit id, author, relative time ("11 minutes ago") and lines added and removed. Tap a row for Push, Check build or Undo.
- **Details** and **Build** open as pop-ups from the bottom. The Build button shows the build status icon.
- **Import** replaces the zip card. Its left icon shows three bars when idle, a spinner while a zip is checked, synced or scanned, and a green check when it is ready to commit. Tapping it opens the review pop-up. The three dots switch Manual and Auto commit, turn Preview only on or off (the old dry run), or choose another zip. Choosing Auto while a zip is ready starts the countdown.
- The review pop-up keeps Commit & Push and Cancel import fixed at the bottom; only the commit message and the changed files scroll.
- The repository row has a Copy button and an AUTH chip showing whether the token can reach the repository; tap it to check again.
- The directory row shows the project folder with an Open button for the Files app.

## [0.9.0] - 2026-12-07

### Added
- "How to get a token" guide in setup and Settings: links to create a GitHub account and the token page, expiration advice (30, 60 or 90 days), step by step instructions and a copyable permission list (Contents and Workflows: read and write, Actions: read).
- ZipShip shows the days left before the token expires, and warns on the Projects screen a week before.
- Details shows the latest build's version name and code, commit, time, and whether the installed app is up to date. The version is remembered after the APK is deleted.
- Install apps appears as a permission.

### Changed
- All permissions (All files access, Install apps, Notifications) are grouped in one Permissions section, with a hint on what to switch on.
- The + in Active is gone; adding a project stays in Projects.
- Cleaner project header (repo and branch on one chip), flat titled sections instead of boxes, and icons on action buttons.
- The "GitHub denied the request" message now names the permissions to check.

## [0.8.0] - 2026-12-07

### Added
- After an app from a downloaded APK is installed, ZipShip asks whether to delete the APK. The "Ready to install" pop-up also has a Delete APK button. If the app is already installed, the Build tab shows "Already installed" and a Delete APK button.
- "Clear downloads" in the Build tab deletes the project's downloaded APKs, including saved earlier builds. Build results and commit history are kept.
- When the zip contains COMMIT_MESSAGE.txt, the review shows "Commit message detected" and asks whether to commit and push now with it.

### Changed
- The project header card (name, repo and branch chips, Import zip button) now lives inside the Import tab.
- "Download again" is available for every passed build, also after the APK was deleted.
- New permission: QUERY_ALL_PACKAGES, used only to check whether the app in a downloaded APK is installed.

## [0.7.0] - 2026-12-07

### Changed
- Bottom navigation is now Projects, Active and Settings. **Projects** lists every saved repo (tap to open it as a tab; a row menu has Open, Edit and Remove). **Active** shows the open project tabs.
- Tapping the already-active project tab opens a dropdown: Pin/Unpin, Move left, Move right, Close tab, Edit project.
- Each project now has Details, Import, Build and History tabs. History moved from the bottom bar into the project.
- The "Saved projects" section and the old project menu are gone.

### Added
- Details tab: local clone state with Refresh, a summary of the project settings with an Edit button, and the latest build status.

## [0.6.1] - 2026-12-07

### Fixed
- Build error in the Import tab (wrong argument passed to the commit mode chips).

## [0.6.0] - 2026-12-07

### Changed
- New project screen: a header with repo, branch and status chips and one main **Import zip** button.
- Each project has **Import** and **Build** tabs. Clone details, History, Pin, Move, Edit, Close tab and Remove moved into the project menu.
- Build results show status chips with icons.
- Imports show a step tracker: Check zip, Sync, Scan, Review, Push.
- Bottom navigation: Projects, History and Settings. History shows the open project's commits.
- Messages appear as snackbars instead of inline text.

### Added
- Friendly empty states for no projects, no zip, no build, no commits and no open project.

## [0.5.0] - 2026-12-06

### Changed
- Commits are now made as your GitHub username with its private no-reply email.
- Rechecking a build whose APK is already on the phone no longer downloads it again; a "Download again" button is available.
- Loading states use placeholder cards and labeled progress bars throughout.

### Added
- A note about `COMMIT_MESSAGE.txt` under the Auto option, in the review screen and in project settings.

## [0.4.1] - 2026-12-06

### Fixed
- `.gitignore` excluded every folder named `build`, so the `build` source packages were missing from GitHub and the app didn't compile.

## [0.4.0] - 2026-12-06

### Added
- Commit history with build results, and undo through a revert commit.
- Project auto-detection for shared zips.
- Pin and reorder project tabs.
- The last 3 downloaded builds are kept and can be installed again.
- Optional app lock with fingerprint or screen lock.
- Export and import of project settings, without the token.
- Dry run that previews an import without applying it.

## [0.3.0] - 2026-12-06

### Added
- Background watching of all workflow runs for a pushed commit, with notifications.
- Failed job and step, error lines, full log view, copy, share, "Copy error for Claude" and re-run.
- Artifact download and unpacking, APK install pop-up, Wi-Fi-only default with a mobile data setting.
- Tab status dots for building, passed, failed and uncommitted changes.

## [0.2.0] - 2026-12-06

### Added
- Zip input from the share menu, direct project share targets, "Open with" and a file picker.
- Zip validation, wrapper folder removal and `COMMIT_MESSAGE.txt` support.
- Clean extraction with keep list and protection of ignored files.
- Manual review with change summary and diffs; Auto mode with a 5-second cancel.
- Pull before import, commit and push without force, retry and confirmed discard.
- Warnings for mass deletion, possible secrets and workflow changes.
- Per-project import settings and zip deletion after a successful push.

## [0.1.0] - 2026-12-06

### Added
- First-run setup for file access, GitHub token and first repository.
- GitHub token check, encrypted storage and removal.
- Multiple projects with persistent tabs.
- Repository picker, folder picker, cloning with progress and cancel, reuse of existing clones.
- Local clone status.
- GitHub Actions workflow producing a signed APK.
