# Testing checklist (0.21.0)

## Build
- [ ] The workflow passes and uploads `ZipSync-apk`.
- [ ] The APK installs; Settings shows 0.21.0.
- [ ] Updating over the previous version keeps projects and the token.

## Setup and token
- [ ] File access shows as allowed after returning from system settings.
- [ ] A wrong token is rejected and not saved.
- [ ] A valid token is saved and still works after restarting the app.
- [ ] Remove asks first, then clears the token.

## Projects
- [ ] "Choose from GitHub" lists and searches repositories.
- [ ] Cloning into a new empty folder works for a private repository.
- [ ] An existing clone of the same repository is accepted without re-cloning.
- [ ] A non-empty non-Git folder, a wrong repository and a wrong branch are rejected.
- [ ] Cancelling a clone leaves the folder empty.
- [ ] Airplane mode shows a readable error.

## Tabs
- [ ] Switching, closing and reopening tabs works.
- [ ] Open tabs and the selected tab return after restarting.
- [ ] Edit saves changes; Remove keeps files on the phone.

## Import
- [ ] Share a zip from Claude, use "Open with", and use "Choose zip".
- [ ] A project appears as a direct share target (device dependent).
- [ ] Manual mode lists changes and opens diffs; the folder is unchanged until Commit & Push.
- [ ] Auto mode counts down; Cancel, editing the message or leaving the app stops it.
- [ ] A blank message uses the default; `COMMIT_MESSAGE.txt` prefills it.
- [ ] Removed files are deleted; `.github/` and ignored files remain.
- [ ] A workflow change, a `.pem` file or many deletions require the checkbox.
- [ ] Pushing without network offers Retry push, and retrying works.
- [ ] A manually edited file in the folder blocks the import until confirmed discard.
- [ ] The zip is deleted after pushing, or a message says it couldn't be.

## Builds
- [ ] After a push the build appears and finishes, also with ZipSync in the background.
- [ ] Notifications arrive and open the right project.
- [ ] A broken build shows the job, step and error lines; View, Copy, Share and "Copy error for Claude" work.
- [ ] "Re-run failed jobs" starts a new attempt.
- [ ] A passed build downloads the APK and shows the pop-up; X closes it and Install stays in the project.
- [ ] Install works, including the first "allow from this source" step.
- [ ] On mobile data the download waits; "Download now" and the setting both work.
- [ ] A repository without a matching workflow shows "no run" after about 3 minutes.
- [ ] Tab dots match building, passed, failed and uncommitted states.

## History and extras
- [ ] History lists commits with "Not pushed", passed, failed or "not checked"; "Check build" works.
- [ ] Undo adds a revert commit, updates the files, pushes and starts a build. It is refused with uncommitted changes.
- [ ] Sharing a zip highlights the right project; a zip from an unrelated project shows "No clear match".
- [ ] Pin moves a tab to the front; Move left and right reorder; the order survives a restart.
- [ ] After two builds, "Earlier builds" offers the previous APK; only 3 builds are kept.
- [ ] App lock: turning it on asks for the fingerprint or screen lock; the app locks after 30 seconds away; cancelling keeps it locked.
- [ ] Export, then import on a clean install: projects return, the token does not.
- [ ] Dry run shows the changes and the folder stays untouched, with no Commit button.

## 0.11.0
- [ ] The history appears instantly when you switch projects, open Settings and come back, or close a pop-up; it does not show placeholders again.
- [ ] Pull down on the history refreshes it; after a push or undo the new commit appears.
- [ ] Details starts with the latest build, then the local clone and the project settings.
- [ ] The Build pop-up shows the banner, the steps with icons (tap one to open it on GitHub), the APK card and the fixed bottom actions.
- [ ] Install and Delete APK on the APK card work; Delete asks first; "Earlier builds" expands and installs an older APK.
- [ ] Download again, Check latest commit and Clear downloads work from the bottom bar, also with no build yet.
- [ ] After tapping Install and returning from Android's installer, ZipSync asks to delete the APK; Keep leaves it and asks again next time you install.
- [ ] Dark mode has a near-black background with clearly lighter cards and chips; light mode has tinted cards and a deeper accent.
- [ ] Buttons are about 40 dp high and the spacing is tighter on every screen; nothing is cut off on a small phone.
- [ ] The installer no longer shows a Play Protect "harmful app" block (not guaranteed).

## 0.10.0
- [ ] The project screen shows history on top (scrolls by itself), then Details and Build, the Import row, the repository row and the directory row.
- [ ] History rows show commit id, author, "N minutes ago" and +/- line counts; tapping the newest row offers Push, Check build and Undo as they apply.
- [ ] Details and Build open as pop-ups; Details > Open Build tab switches to Build; Edit project closes the pop-up and opens the form.
- [ ] Import row: three bars when idle; tapping opens the file picker; a spinner while checking, syncing and scanning; a green check when ready.
- [ ] Tapping the green check opens the review pop-up. Commit & Push and Cancel import stay fixed at the bottom while the message and changes scroll.
- [ ] The three dots: Manual and Auto switch (Auto while a zip is ready starts the 5-second countdown), Preview only toggles, Choose another zip works.
- [ ] A diff opened from the review returns to the review pop-up.
- [ ] Preview only shows the changes and a Close preview button, and changes nothing.
- [ ] After a push the pop-up closes, a snackbar reports the commit and the history shows the new commit.
- [ ] The repository row: Copy copies the address; the AUTH chip is green with a working token and red with a rejected one; tapping re-checks.
- [ ] The directory row's Open button opens the folder in the Files app.

## 0.9.0
- [ ] With no token, the setup screen and Settings show the token guide; "Create one" and "Open the token page" open in the browser.
- [ ] "Copy permission list" copies Contents, Workflows, Actions and Metadata.
- [ ] After saving a token, the guide collapses to "How to get a token" and the card shows "Expires in N days".
- [ ] A token expiring within 7 days (or expired) shows a warning card on Projects with a working "Open Settings" button.
- [ ] Settings has one Permissions section with All files access, Install apps and Notifications; Allow and Manage open the right system pages and the state updates when you return.
- [ ] Details > Latest build shows the version and code, the commit and time, and "Up to date" or "Update available" against the installed app.
- [ ] The version is still shown after the APK is deleted.
- [ ] Active has no + in the top bar; the project header shows one repo and branch chip.
- [ ] Sections look flat (title and divider) on every screen; icons appear on Refresh, Edit, Delete and Download buttons.
- [ ] This release's zip contains COMMIT_MESSAGE.txt: importing it shows "Commit message detected", asks to commit, and the file is not in the pushed commit.

## 0.8.0
- [ ] After installing a build, returning to ZipSync asks "Delete the downloaded APK?"; Delete removes it, Keep leaves it.
- [ ] If the app is already installed at that version, the "Ready to install" pop-up is replaced by the delete question.
- [ ] In the "Ready to install" pop-up, Delete APK asks first and then removes the APK.
- [ ] Build tab: "Already installed" and Delete APK appear for an installed build; Download again brings the APK back.
- [ ] Clear downloads asks first, removes this project's APKs (including older builds) and keeps build results and History.
- [ ] Clear downloads with nothing downloaded shows "No downloads to clear."
- [ ] The name, chips and Import zip button show only on the Import tab; Details, Build and History start under the tab row.
- [ ] A zip with COMMIT_MESSAGE.txt in Manual mode shows "Commit message detected" and asks to commit and push; Review first keeps the message prefilled.
- [ ] No question is asked when there are warnings, in Auto mode, or in a dry run.

## 0.7.0
- [ ] The bottom bar shows Projects, Active and Settings; Back returns to Active.
- [ ] Projects lists every saved repo; tapping one opens it as a tab and switches to Active.
- [ ] The row menu: Open, Edit and Remove work; Remove asks first and keeps the files.
- [ ] On Active, tapping another tab switches to it; tapping the active tab again opens the dropdown.
- [ ] The dropdown: Pin/Unpin, Move left, Move right, Close tab and Edit project all work; Edit is disabled during an import.
- [ ] Closing the last tab shows "No open projects" with a working "Go to Projects" button.
- [ ] Details shows clone state (Refresh works), the settings summary (Edit project works) and the latest build ("Open Build tab" works).
- [ ] History is a tab inside the project and shows that project's commits; Undo, Push and Check build still work.
- [ ] The header with chips and Import zip stays visible on all four tabs.

## 0.6.0
- [ ] The bottom bar switches between Projects, History and Settings; Back returns to Projects.
- [ ] The project header shows repo, branch and status chips; Import zip opens the file picker and is disabled without file access.
- [ ] Import and Build tabs switch; the Build tab shows "No build yet" with a working "Check latest commit" button when empty.
- [ ] The project menu: Clone details (with Refresh), History, Pin, Move left/right, Edit, Close tab and Remove all work.
- [ ] The step tracker moves Check zip, Sync, Scan, Review, Push; a blocked sync marks Sync with a warning.
- [ ] Build chips show Building, Build failed or Build passed with icons.
- [ ] Errors, rebuild notes and "Pushed commit..." appear as snackbars; the import clears after a push.
- [ ] History shows the open project's commits; with no project open it shows an empty state.
- [ ] Colors follow the wallpaper (Android 12+) in light and dark mode.

## 0.5.0
- [ ] After "Check and save" or "Test", Settings shows "Commits are made as <username> <id+username@users.noreply.github.com>".
- [ ] A new commit on GitHub shows your username as author and committer, and no real email.
- [ ] Undo also uses your username.
- [ ] "Check latest commit" on an already downloaded build shows a note and downloads nothing; "Download again" downloads and shows the install pop-up again.
- [ ] The COMMIT_MESSAGE.txt note appears under Auto (project and share screens), in the review screen and in project settings.
- [ ] Placeholders appear while History, the repository list, folders, logs and clone status load; progress bars name the current step.

## Display
- [ ] Light and dark mode are readable.
- [ ] Rotation and the keyboard don't hide controls.

## 0.12.0
- [ ] Settings > Appearance: System, Light and Dark each switch the whole app at once; the choice is kept after restarting; System follows the phone.
- [ ] With Dark chosen while the phone is in light mode (and the reverse), the status bar and navigation bar icons are still readable.
- [ ] Dark mode matches the near-black look with the soft blue accent; light mode is a clean light version of it.
- [ ] Project tabs show the build status icon and the name; the line under the active tab spans exactly its icon and name; a divider runs below the row; many tabs scroll sideways.
- [ ] Tapping the active tab opens its menu (pin, move, close, edit); tapping another tab switches.
- [ ] Details and Build buttons are rounded rectangles.
- [ ] In the Build pop-up the 3-dot menu offers Download again (only after a passed build), Check latest commit and Clear downloads; each works, also with no build yet; the bottom bar is gone.

## 0.13.0
- [ ] Open a project, close the app completely and open it again: the history list shows at once (no placeholders), then updates quietly.
- [ ] With several tabs open in Active, switching to each one shows its history immediately after the app starts.
- [ ] Removing a project and adding it again starts with an empty history, not the old one.
- [ ] The Active screen has no title bar and the tabs start right below the status bar.
- [ ] Details shows three rounded cards. Build has an Open build icon button that opens the Build pop-up; Local clone has Refresh; Project settings has Edit (disabled while an import runs).
- [ ] Projects has a sort button beside +; Name A to Z and Recently used reorder the list, pinned projects stay on top, and the choice survives a restart. Opening a project moves it to the top under Recently used.
- [ ] The Build 3-dot menu opens right below the dots, not at the top of the screen.

## 0.14.0
- [ ] After a refresh, push, undo or import, the history list is back at the top with the latest commit first, even if you had scrolled down.
- [ ] Import review: Commit & Push is at the right of the zip name; a very long zip name wraps onto several lines; it stays disabled until warnings are checked.
- [ ] Sliding the review pop-up down cancels the import (the Import row returns to idle). Sliding down during Working or Blocked does not cancel it.
- [ ] Preview only still shows Close preview at the bottom; the auto-push countdown and Cancel auto push still appear.
- [ ] Long-press a tab until you feel a tick, then drag it left or right: it swaps places with its neighbours, and stays after you let go and after a restart. Pinned and unpinned tabs do not cross.
- [ ] A plain tap still switches tabs, and tapping the active tab opens a menu with pin, close and edit only.
- [ ] The arrow at the right of each Build step is thick and opens the run on GitHub; the Open build icon in Details opens the Build pop-up.
- [ ] Labels in Details are bigger and bold.

## 0.15.0
- [ ] Permissions, GitHub token, Downloads, App lock and Backup all use the same row look: icon, title, muted description, action at the right; fonts match across them.
- [ ] The token row shows "Token saved" with expiry (red when soon) or "No token yet"; Remove asks first; Check and save and Test still work.
- [ ] The Downloads and App lock switches toggle by tapping anywhere on the row.
- [ ] Backup: Export saves a file; Import restores one; messages show under the rows.
- [ ] The Settings header has a sun/moon button; tapping it switches light and dark at once, and the choice stays after restarting. There is no Appearance card.
- [ ] On a fresh install (or cleared data) the app starts in the phone's mode until the first tap.

## 0.16.0
- [ ] In the import review each changed file is one thin row: a green Added, amber Changed or red Deleted label, the path (wraps up to two lines), then +N in green and −N in red; tapping opens its diff and the pop-up returns to the review afterwards.
- [ ] The summary line is colored: added and +lines green, changed amber, deleted and −lines red.
- [ ] The gaps are small: steps, summary, note, commit message box and the file list sit close together; a long list still scrolls while the zip name row stays on top.
- [ ] Warnings, "Not overwritten" lines and the commit message note use small type; Preview only mode looks the same.
- [ ] History rows still show their green ++ and red -- counts.

## 0.17.0
- [ ] ZipSync installs next to ZipShip (different package ID) and opens; the launcher name is ZipSync and the icon shows two circular arrows with a zip pull on near-black. With themed icons on, the icon follows the wallpaper color.
- [ ] Settings > Backup > Export in ZipShip, then Import in ZipSync restores the projects; add the token again in ZipSync.
- [ ] Share a zip to ZipSync: the share target and the direct project targets work.
- [ ] Notifications show the new small icon and the name ZipSync; the lock prompt says "Unlock ZipSync".
- [ ] A new build shows its size in the Build banner and in Details > Latest build: "about X MB" before the APK is downloaded, the real size after. The Wi-Fi waiting note shows the size too.
- [ ] Installing the APK from ZipSync still works (the file provider uses the new ID).

## 0.18.0
- [ ] In light mode the background is a pale lavender-white; the selected bottom navigation item, chips and the active tab underline are clearly visible in the stronger blue.
- [ ] Light mode text, descriptions and dividers are readable; build status colors (green, red, amber) still stand out on the light cards.
- [ ] Dark mode looks the same as before.

## 0.19.0
- [ ] Import a zip whose version.properties has the same or a lower VERSION_CODE: the review shows a warning and Commit & Push stays disabled until you tick "I checked these warnings".
- [ ] Import a zip with a higher VERSION_CODE and a new CHANGELOG heading: no version warnings. A zip that changes code but not version.properties or CHANGELOG.md shows both warnings. A project without those files shows none.
- [ ] Details > Local clone: the Pull latest icon (arrow down onto a line) shows "Already up to date." when nothing is new; after a commit made on another device it shows "Pulled the latest commits from GitHub." and the history updates.
- [ ] Pull latest with uncommitted files, with unpushed commits, or with both sides changed shows a clear "Not pulled" message and changes nothing.
- [ ] History: tapping any commit offers Details; the commit screen lists its files with Added, Changed, Deleted labels and counts; tapping a file opens and closes its diff; Back returns to Active.
- [ ] Settings > Builds and downloads has "Re-run failed builds once". With it on, a build that fails from a network problem is re-run once and the Build pop-up says so; a build with a code error fails normally and is not re-run. With it off, nothing is re-run by itself.
- [ ] A second failure after the automatic re-run is not re-run again.

## 0.20.0
- [ ] APK card: the 3-dot menu has Share APK (a chooser opens with the APK) and Save to Downloads (a toast confirms; the file is in Downloads and installs from there).
- [ ] Settings > Builds and downloads > Keep recent builds: choose Latest only; after the next download only one build folder remains for that project (the card list shows one APK). Choose Latest 5 and several builds stay.
- [ ] Build banner shows "took ..." next to the date; Details > Latest build shows Build time; a build that is still running shows neither.
- [ ] Build 3-dot menu > Open run on GitHub opens the run in the browser.
- [ ] A failed build notification reads "Build failed: <first error line>", expands to show more, and Copy error puts the error text for Claude on the clipboard ("Error copied.").
- [ ] COMMIT_MESSAGE.txt in this release zip is detected: the review says "Commit message detected" and fills the commit message; the file itself is never committed.

## 0.21.0
- [ ] Push a commit, then turn on airplane mode while its build is being watched. After a few minutes the watch stops with a connection note; turn the network back on: the build resumes by itself and the result and APK arrive.
- [ ] Turn airplane mode on before a push: the push fails with "ZipSync will push again when the network returns." Turn the network on: the commit is pushed and its build is watched. Do the same from an import review and from a history Push.
- [ ] A build that stopped because of a wrong or expired token does not resume when the network returns.
- [ ] After the network returns, the history of the open tabs and the Details clone status update without pulling down.
- [ ] Settings > Builds and downloads > Recheck when the network returns: with it off, none of the above happens by itself.
- [ ] Download a build and do not install it (close the Ready to install pop-up), then push another commit: when the new build starts the old APK is gone and the Build pop-up says "Replaced the skipped build ...". If you tapped Install, or chose Keep APK, the old APK stays.

## 0.22.0
- [ ] (Removed in 0.23.0, skip) History: type in the search field to filter by message, author or short id; "No commits match." shows for no result; clearing the field brings all back; typing does not jump the list. Undo/Push still apply only to the real latest commit.
- [ ] The share button in the branch bar (0.23.0) opens a chooser with a text file listing the commits.
- [ ] Settings > Builds and downloads > Vibration and sound: turning it on buzzes once. A push gives a short buzz; a finished build gives a buzz and a tone (a longer double buzz and a different tone on failure). Off: nothing.
- [ ] Import a zip with a file over 25 MB, or a new .jar/.apk/.zip/.keystore: the review shows a warning and Commit & Push needs the tick. A jar that the repository already tracks (such as the Gradle wrapper) does not warn.
- [ ] A new install shows "Get started" on Projects; steps tick off as you save a token, allow all files, allow installing apps, add a project and push a first zip. Hide removes it; it disappears by itself when done. An existing install with projects has no first-import step open.
- [ ] Open a diff in the import review: Wrap off gives horizontal scrolling with even colored lines; Changes only hides context lines; Next change jumps through the changes and wraps to the first.
- [ ] Long-press the launcher icon: "Last project" opens the project used last. Sharing a zip to a project from the share sheet still works.

## 0.22.1
- [ ] Settings > Builds and downloads shows the Vibration and sound row with an info icon, and the app builds.

## 0.23.0
- [ ] The history has no search field; under the commit list a bar shows CURRENT BRANCH with the branch name, a share icon and a drop-down arrow.
- [ ] Tap the arrow: "Loading branches…" then GitHub's branches with a check on the current one. Pick another: a progress bar shows "Switching to …", the history shows that branch's commits and the snackbar says "Switched to …". The branch name in the bar and in Details updates, and an import afterwards commits to that branch.
- [ ] With uncommitted files in the clone, or commits not pushed, picking a branch shows a clear refusal and nothing changes. During an open import it says to finish the import first.
- [ ] With no network, opening the menu shows an error and only the current branch.
- [ ] The share icon still opens a chooser with the commit list text file.

## 0.24.0
- [ ] Project settings > Message template: tap a preset chip (it fills the field) or type `[{project}] {message}`. Import a zip, type a message and commit: the pushed commit message follows the template. With an empty message the default message is wrapped. A message detected from COMMIT_MESSAGE.txt is committed exactly as written. Details shows the template line.
- [ ] Build 3-dot menu > Build history: shows "No finished builds yet" on a fresh project. After a build passes or fails it appears with result, short id, time ago, "took ...", size and version; a failed build shows its first error line. Close and reopen the app: the list is there at once. Back returns to the project.
- [ ] Import 3-dot menu > Import from link: a link without https:// shows "Enter a full https:// link." A public direct https link to a zip downloads and opens the normal review; a missing or private link shows a clear error. After a push the downloaded copy is removed, and the message does not complain about deleting an original.
- [ ] Tab menu > Mute notifications (changes to Unmute): push and let a build finish with the app in the background: no notification, buzz or tone for the muted project; other projects still notify. Unmute brings them back. The mute survives a backup restore.

## 0.25.0
- [ ] Project settings has a Project type row (Auto, Android, Windows) and the Details tab lists it. An existing Android project keeps working as before: APK card with Install, the install pop-up and the version line.
- [ ] Choose Windows: "Copy Tauri workflow" appears. Tap it and paste somewhere to check the YAML. Put it in `.github/workflows/windows.yml` of a Tauri repo (via a zip; ZipSync warns about the workflow change) and push.
- [ ] After the Windows build passes, the Build pop-up shows the `.exe` / `.msi` with Share (not Install), a menu with Share file / Save to Downloads, and Delete. No "Ready to install" pop-up appears. Save to Downloads puts the file in the Downloads folder.
- [ ] A Windows project left on Auto is detected from its workflow file; switching to Android makes a build with no APK say "The artifacts contain no .apk file."
- [ ] The branch bar under the commit list shows only the branch name and the switch arrow.

## 0.26.0
- [ ] Windows project (needs the token's Contents: read and write): push a zip. A "Create a release?" dialog appears after the push with the next tag (v0.1.0 for a repo with no version tags, otherwise the highest plus one patch). Android projects never show it.
- [ ] Not now closes it. Never ask for this project closes it and switches off "Ask about a release after each push" in project settings; switching it on again brings the dialog back.
- [ ] Create: the tag appears on GitHub on the pushed commit, the Windows workflow starts, and the release with the .exe appears when it passes. Creating the same tag again says it already exists and changes nothing. A tag like 1.0 or v1.2 is refused.
- [ ] Pre-release switch: the tag becomes v1.2.3-beta and the published release is marked pre-release (copy the 0.26.0 Tauri workflow again first).
- [ ] Delete older versions: with more than N version tags the dialog lists how many releases and tags will go; the button reads "Create and delete N". After confirming, only those tags and their releases are gone, the newest N and the new tag remain, and non-version tags (such as "notes") stay. With fewer than N it says "Nothing older to delete."
- [ ] With a token that lacks write access, the dialog shows GitHub's error and nothing is changed.

## 0.27.0
- [ ] Settings shows rounded cards: Permissions and GitHub token, then "Preferences" with Builds and downloads and Theme, then App lock and Backup. Rows have an icon, a label, a value where useful and an arrow.
- [ ] Permissions, GitHub token and Builds and downloads each open a page with a back arrow (and the system back button returns to Settings). Remove token is only on the token page and still asks for confirmation.
- [ ] Theme row: tap it, pick System, Light or Dark; the value and the whole app change. The sun/moon icon in the header still switches Light/Dark.
- [ ] Add project: only Repository, Folder and Import settings rows. Repository opens your GitHub list; picking one shows owner/repo and fills the name and default branch. "Enter a link instead" accepts https://github.com/owner/repo. Folder opens the picker. Import settings opens its page and back returns to the form. Save with no repository says "Choose a repository."
- [ ] Edit project keeps the existing name and branch.
- [ ] Any message (such as "Switched to dev." or "Pushed ...") disappears after about 2 seconds and does not reappear after leaving and returning.

## 0.28.0
- [ ] Add project shows Name and Repository rows, a DIRECTORY card with a Choose button, and an Import settings row. Name opens a dialog; picking a repository fills an empty name; typing your own name and picking another repository keeps your name.
- [ ] Edit an existing project: the Name row can rename it, and the new name shows in the tab and Details.
- [ ] Import settings page: groups Project type, Import, Commit message, Ask before deleting (and Windows releases for a Windows project). Toggle rows switch on tap; "Never delete", "Default message", "Template" and the number rows open a dialog and Save updates the row value. The template dialog's chips fill the field. Back returns to the form and Save project keeps the values.
- [ ] Token, Permissions, Builds and downloads, App lock, Backup and the first-run Setup screen all use rounded cards with a small title above, and everything still works (Check and save, Allow, switches, Export/Import).

## 0.28.1
- [ ] Repository picker: rounded search field filters the list; rows show owner/repo with the default branch (and "private" with a lock); "Enter a link instead" is a row at the top; Close dismisses.
- [ ] Folder picker: DIRECTORY card shows the current path; "Up one folder" goes up; tapping a folder row opens it; "New folder here" asks for a name and opens the new folder; a bad name shows an error line; "Use this folder" returns the path.
- [ ] Release dialog: Pre-release and Delete older releases are toggle rows in a rounded group; tag field is rounded. Link and repository-link dialogs have rounded fields.

## 0.28.2
- [ ] Permissions, GitHub token and Builds and downloads pages show the card without a repeated title; the first-run Setup screen still shows "Permissions" and "GitHub token" titles.
- [ ] Settings texts read shorter; App lock row is "App lock", Backup rows are "Export projects" and "Import projects" and still work.

## 0.28.3
- [ ] Skim Projects, Active, Details, History, Build, Release dialog and the import flow: texts are shorter and still make sense; nothing is cut off or missing.
- [ ] Messages after Pull, Push, Backup, Create tag and the delete confirmations read correctly.

## 0.28.4
- [ ] Clone a repository, rename its branch on GitHub (main to master), then add the project with that folder: it saves and the History tab shows "master".
- [ ] An empty clone on "main" for a repository whose branch is "master" saves and pushes to master.
- [ ] A clone with uncommitted files, or commits not on GitHub, still refuses with a message saying why.

## 0.28.5
- [ ] In the folder picker, New folder with a name that already exists shows "Folder already exists." and creates nothing; an empty name shows "Enter a name."; a name with / or ? shows "That name can't be used."; a new name creates and opens the folder. Opening another folder clears the message.

## 0.29.0
- [ ] Create a new empty repository on GitHub (it says "main"), add it as a project: it saves, History shows "master", and the first push creates master on GitHub.
- [ ] A repository that already has commits on "main" still uses "main".
- [ ] An empty local clone that is on "main" is moved to "master" when added.

## 0.30.0
- [ ] Push a build with an artifact of a few MB or more: the Build pop-up shows a progress bar with "x MB of y MB · n%" that moves, then the APK card appears.
- [ ] While downloading, the ongoing notification shows the same bar, and its Cancel button stops the download.
- [ ] Cancel in the pop-up: the build stays "passed", the note says "Download cancelled.", no APK is listed, and "Download now" downloads it again.
- [ ] Settings > Builds and downloads > Artifacts to download: Signed only, Debug only, Both. With a workflow that uploads two artifacts (one named with "debug"), each choice downloads the right ones; Both lists the signed APK first and labels the other "Debug".
- [ ] Signed only with a build that only has a debug artifact downloads it and says "No signed artifact in this build, so the debug one was downloaded."

## 0.31.0
- [ ] Light theme: cream background, white cards, lavender buttons and switches. Dark theme: deep purple-black background, lighter purple cards, soft lavender accent. Check Projects, Active, History, Build, Settings and the pop-ups for unreadable text.
- [ ] Settings has no sun/moon icon in the top bar; the Theme row still switches System, Light and Dark.
- [ ] A zip containing commit_message.txt (lowercase) uses its text as the commit message and does not commit the file.

## 0.32.0
- [ ] Project > Import settings shows "Updates" with the switch off. Windows projects don't show it.
- [ ] Install an app from ZipSync once (tap Install). Switch Auto update on, push a change with a higher version code: after the build, the notification goes Ready to install, Installing…, Updated to <version>, with no prompt on Android 12+.
- [ ] On an app that was not installed by ZipSync (or Android 11): the confirmation screen opens, or tap the "Tap to confirm the update" notification.
- [ ] Build an APK signed with a different key: the notification says it conflicts with the signing key, and the Ready to install pop-up appears.
- [ ] Without "Install apps" permission: notification says to allow it in Settings.
- [ ] Muted project: updates, but no Ready/Installing/Updated notifications; a failure still notifies.
- [ ] Auto update on the ZipSync project itself: the app closes while it updates and reopens updated.

## 0.32.1
- [ ] Switch on "Update automatically after a build", save, reopen Import settings: it is still on. Restart the app: still on. Export and import a backup: still on.

## 0.32.2
- [ ] With Auto update on and ZipSync open, a passing build shows no "Ready to install" pop-up; the notification goes Installing…, Updated to <version>, and the project's APK card disappears (APK deleted).
- [ ] No "App installed" or "Back from the installer" pop-up appears after an automatic update, including when Android asked you to confirm.
- [ ] A failed automatic update (different signing key) brings back the "Ready to install" pop-up with the APK still there.
- [ ] With Auto update off, the old pop-ups behave as before.

## 0.33.0
- [ ] Import menu > Auto commit, leave the project and come back, restart the app: Auto commit is still ticked and Import settings shows Auto. Share a new zip: it commits and pushes without asking. Choose Manual commit: it stays Manual.
- [ ] Settings > Builds and downloads > "Alert to confirm updates" is off by default. Off: no "Tap to confirm" notification when Android asks for a tap. On: the notification appears.

## 0.34.0
- [ ] With two projects (say A and B), share a zip named after B into A: a pop-up "This zip may be for another project" appears with the reasons. Nothing is committed while it is open, also with Auto commit on.
- [ ] "Open B instead" moves the zip to B and opens B's tab; "Import here anyway" continues (Auto commits and pushes at once); "Cancel" discards the zip.
- [ ] A zip made from a different app (different project name in settings.gradle or package.json, few shared files) raises the pop-up even without a telling file name.
- [ ] A normal zip for the project (file name like download (3).zip) shows no pop-up.
- [ ] Import settings > "Warn if the zip is for another project" off: no pop-up. Preview only never shows it.

## 0.35.0
- [ ] Build menu > "Runs and space": the list loads with status, commit, age, size and a total. Without Actions write access, deleting shows the permission message.
- [ ] Select two old runs > Runs > confirm: they disappear from the list and on GitHub. Select a run > Artifacts: the run stays, its size goes to zero.
- [ ] The current build's run has a disabled checkbox and "Current build". "Keep latest 5" keeps the five newest and the current build.
- [ ] Settings > Builds and downloads > "Clean up GitHub after a build": choose Old artifacts, keep 3, push four builds: after the fourth passes, the oldest artifacts are gone and the Runs screen shows the freed space in the build note. Old runs too also removes the runs. Failed runs stay.

## 0.35.1
- [ ] The app builds; Build menu > Runs and space opens the Runs screen.

## 0.36.0
- [ ] Bottom bar shows Projects, Active, GitHub, Settings. GitHub lists your repos; search filters them.
- [ ] "Open any repository" with `octo/cat`, a full link and `github.com/octo/cat` opens a public repo. A wrong text shows "Not a GitHub repository."; an unknown repo shows the GitHub error.
- [ ] In a repo: tap folders, Back goes up one folder at a time, then to the list. Tap a text file: it shows; a binary or large file says so. Branch menu switches branch.
- [ ] Download zip: counter moves, Cancel stops it. After it finishes, Save to Downloads and Share work and the zip opens with the repo files.
- [ ] Clone: choose a folder, progress shows, Cancel stops it. Own repo: "Add as project" adds it and opens Active. Someone else's repo: only "Done".
- [ ] Private repo of yours: opens, downloads and clones with the token.

## 0.36.1
- [ ] Open a repo you saved as a project whose GitHub default branch differs from the project branch: the branch menu starts on the project branch and the button reads "Download zip of <branch>".
- [ ] The downloaded zip holds your newest files. Switching branch in the menu changes the button text.

## 0.37.0
- [ ] On a failed build, the Build sheet shows error cards (first 3). Long lines such as a download address wrap inside the card, none run off the screen.
- [ ] The same failing task appears once. "Show all N errors" opens the rest and "Show fewer" closes them.
- [ ] Long-press text in a card to select and copy. "Copy error for Claude", "View full log" and "Share log" still work.

## 0.38.0
- [ ] History: a commit with a message body (subject plus "- " lines) shows an arrow. Tap it: the lines show as bullets. Tap again: they hide. Tapping the card still opens its menu. A one-line commit has no arrow.
- [ ] Commit details shows the same lines under the subject.
- [ ] Build > View full log: steps are cards. Failed steps are red and open. Tap a card to open or close it.
- [ ] Search "429" keeps only matching lines. Clear it: all cards return. "Next error" jumps to each failed step and wraps around. Copy and Share still work.
- [ ] Pull down on Projects, Runs and the GitHub tab (repository list and a folder): a spinner shows, then the list reloads.

## 0.38.1
- [ ] Turn on Auto update, keep ZipSync open on Details, and push a new build. When "Updated" shows, the Installed row changes to the new version without leaving the screen.
- [ ] The Build tab shows the note "Updated to x." after the update. If the update fails, it shows "Update failed" and the reason.
- [ ] Details > Local clone: after a push and build, the changes and ahead/behind lines match the repo without tapping Refresh.

## 0.39.0
- [ ] Build menu > Releases and tags: releases show newest first with their tags, tags without a release below. Pre-release and Draft chips show when they apply. Pull down refreshes.
- [ ] Select two rows > Delete selected > confirm: both disappear from GitHub (check on github.com). Cancel in the dialog deletes nothing.
- [ ] GitHub tab: open your repo, pick `master` in the branch menu when GitHub's default is `main`: "Make master the default branch" shows. Confirm: the message says it is the default, and the button goes away. With a token that lacks Administration, a clear error shows.
- [ ] The button does not show for other people's repos or when the shown branch is already the default.
- [ ] Settings > Retry failed builds: the text says "Up to 2 times". Make a build fail with a 429 download error: it is re-run, and the Build tab note says "re-run (1 of 2)". A build with a Kotlin compile error is not re-run.

## 0.39.1
- [ ] Install the new build over the old one, then open a project whose app is installed: Details > Latest build shows "Latest version" and "Installed" with the comparison (up to date, older or newer).
- [ ] With Auto update on, let a build finish and update the app: Details still shows "Latest version" and "Installed" afterwards, although the APK was deleted.
- [ ] Builds made before this release may still say "Shown after the APK is downloaded" until their next build.
- [ ] An app with no launcher icon cannot be seen by ZipSync: "Installed" stays hidden for it.
- [ ] Play Protect still accepts the install of this build. If it blocks it, tell me and the `<queries>` block in the manifest can be removed.

## 0.40.0
- [ ] Build > Build history: a card on top shows pass rate, passed/total, average and longest time, and bars. Failed builds are red. With one build there is a single bar. Rows below are unchanged.
- [ ] GitHub tab > open a repo > Select files: checkboxes appear. Tick a file, go into a folder, tick another: the counter keeps both. "Cancel selecting" clears them.
- [ ] "Copy 2 to a project": pick a project. A download counter shows, then the import review opens with only those files as added or changed, and nothing of the project removed. Commit is Manual.
- [ ] The review's commit changes only the copied files. Ignored folders (for example build) and the .git folder are not touched.
- [ ] A chosen file with the same path as one in the project shows as changed. A private repo of yours works with the token.
- [ ] Choosing a project of another name may show the wrong-project warning; accepting it continues.

## 0.40.1
- [ ] Open Details of a big project: Branch, Current branch and Last commit show quickly. "Uncommitted files" says "Counting…" and then the number. Pull and Refresh are greyed until then.
- [ ] A project with an older build and no saved version (for example Triplay): Details shows "Installed" with the installed version and the note "Latest version shows after the next build is downloaded."
- [ ] After the next build of that project is downloaded, "Latest version" and "Installed" both show, also with Auto update on.
- [ ] A project whose Gradle file has no plain `applicationId` text (computed) still says "Shown after the APK is downloaded."

## 0.41.0
- [ ] Share a zip to ZipSync: Choose project shows the zip card with name, size and file count. Default / Manual / Auto switch works and Auto shows the commit message note. Dry run row toggles. Each project is a card with a match bar; the best match is first and marked.
- [ ] A failed build shows the warning card with a title and hint. Storage quota error: "Free space" opens Runs and space. Rate limit: the button re-runs. Compile error: no fix button, "Copy error for Claude" is the main button.
- [ ] Steps are cards; the failed one is first and red. Tapping opens it on GitHub.
- [ ] Pop-ups: open each one and check the icon, rounded look and buttons: remove project, remove token, revert a commit, delete runs, delete releases, make default branch, delete APK, ready to install, installed, create a release, commit message detected, wrong project, import from link, repository link, choose repository, choose folder, edit fields in project settings, cloned, copy into which project.
- [ ] Delete and remove pop-ups have a red icon.

## 0.42.0
- [ ] Settings > Storage: the row shows the artifact total after a scan. Opening the page scans; a progress bar shows "Looking at x of y repositories".
- [ ] Repos are sorted biggest first. Tap one to see its newest artifacts and biggest caches. A repo without Actions access shows "No access" and cannot be opened.
- [ ] Totals card: artifacts and caches. Change "Warn when artifacts reach" below the total: the card turns red and says over the limit, or green.
- [ ] Keep 3, caches off: the button says how much Clean up all frees. Tap it: the pop-up counts artifacts and repositories. Cancel deletes nothing. Delete: a message shows how much was freed and the page scans again.
- [ ] Switch "Also delete caches" on: the button's size grows by the cache size, and caches are gone after cleaning.
- [ ] Settings > Builds and downloads > Clean up GitHub after a build: the same keep count applies. With caches on and a passing build, the build note says how many caches were freed.
- [ ] A failed build with the quota error: the Free space button opens Storage.
- [ ] Back from Storage returns to Settings.

## 0.42.1
- [ ] Settings > Storage: "Keep 1 / 3 / 5 / 10" and the warning sizes (500 MB to 5 GB) all show; swipe the row sideways to reach the last one. No chip is squeezed into a column.
- [ ] Settings > Builds and downloads: the clean-up chips and "Latest 1 / 3 / 5 / 10" slide sideways on a narrow screen.
- [ ] Project settings commit mode chips and the artifact choice chips look the same on a normal screen.
