# Changelog

<a name="0.21.0"></a>
## [0.21.0](https://github.com/gamerlogue/app/compare/0.20.0...0.21.0)

> Released on January 01, 2027

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/ca8bd1a4d4740d20cdb8bdf905c9aee7871d88c6"><code>ca8bd1a</code></a> <b>library:</b> ✨ select a game from its cover on mouse hover</summary>

  > Hovering a cover in a game grid shows an empty check in its corner: a
  > click there starts the selection, without going through the context menu.
  > The status badge shares that corner, so it hides while a check shows.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/261a9c5a2e26a834c8ba9e43b06102a409d1a962"><code>261a9c5</code></a> <b>library:</b> ✨ set and show the play time in hours and minutes</summary>

  > The server stores minutes, but the form and the cover badge rounded them
  > to whole hours. The form now has a field for each, and the badge and the
  > import changes leave out the parts that are zero.
  > Both fields take digits only: a decimal such as 1.5 was accepted and then
  > failed to parse on save.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1a0b196cecfdcff7df28c6b0c591e37a69d66852"><code>1a0b196</code></a> <b>ui:</b> ✨ make titles, descriptions and reviews selectable</summary>

  > Game, profile, list and event headers, reviews, comments, release notes, AI answers and sync errors can now be selected and copied. Long descriptions in list headers open with a button, since a click on the text selects it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0191d6cd886be4a4a1d58fccd45963252d873277"><code>0191d6c</code></a> <b>game:</b> ✨ copy the values of the game details</summary>

  > A long press or a right click on a row offers to copy its whole value, also where the row only sums it up.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d2d8904f292a4c059fd5a3a96767808f1839b10b"><code>d2d8904</code></a> <b>filters:</b> ✨ combine filters in groups and sort from a chip</summary>

  > The filters have a basic view with the most used ones and an advanced one, where conditions with their own operators combine in alternative groups. A basic filter opens in the advanced view as it is; the other way round it warns before dropping what doesn't fit.
  >
  > The sort leaves the filters for a chip above the grid, and the library can also be sorted by the fields of the game. The rating filters send whole numbers, since IGDB rejected the decimals of Android and the desktop.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/88252902691bd7b6a339441a2c71180c547d9ab5"><code>8825290</code></a> <b>filters:</b> ✨ resize the filter panel</summary>

  > Dragging its edge sets the width and a click switches between narrow and wide, both in the side sheet and docked beside the list. The width is remembered on the device.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/54f66ba8ce773ac476ba11c3f608b8283b8d79ba"><code>54f66ba</code></a> <b>sync:</b> ✨ continue a manual sync in the background</summary>

  > The sync screen and its interrupt dialog can leave the sync to a background
  > run of that service and kind alone. It starts over and skips the review, so
  > conflicts and uncertain matches aren't applied. Not offered before the
  > reviewed first library sync, nor over choices already reviewed.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/463c6ec2535484551426842f2ca9db41f1287ecb"><code>463c6ec</code></a> <b>sync:</b> ✨ sync wishlist games only with the stores of their platforms</summary>

  > The platforms of a backlog game that isn't owned are now the ones it is
  > wanted on: a store outside them doesn't get it, and none chosen means every
  > store. A game added on a store gains that store's platform, while one whose
  > platform was taken off after a sync is offered for removal there.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/d58068bbfc9e8e87786a3285b539d4e0f4a0e392"><code>d58068b</code></a> <b>ui:</b> 🐛 let sheets scroll to their bottom edge</summary>

  > The bottom padding sat outside the scroll, so the content was cut above
  > an empty strip. It now follows the last element, in side sheets and in
  > bottom sheets, which also scroll behind the navigation bar.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d7a5076bf644920d2ba3ee2c8d148e17ecfeecd7"><code>d7a5076</code></a> <b>library:</b> 🐛 stop selecting when the last game is deselected</summary>

  > The selection bar stayed open with nothing selected, and a tap on a game
  > kept selecting it instead of opening it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c1f326bfc9b357fc59604491c7c5ccb107871a25"><code>c1f326b</code></a> <b>auth:</b> 🐛 keep the session when the server is down</summary>

  > A 5xx answer while refreshing the tokens says nothing about the refresh token, but it signed the user out.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ba5d90d1ce1ae1e0cdb7bc9d5b988b4cc7f82ea6"><code>ba5d90d</code></a> <b>library:</b> 💄 stop showing the profile&#x27;s platforms as selected</summary>

  > The platforms of the user's profile had a tinted background in the add to
  > library sheet, which read as a selection. They keep their place at the top
  > and their label.

  </details>

### 🔀 Pull Requests

- [`2bce135`](https://github.com/gamerlogue/app/commit/2bce13514405ebce1076a03feaea75759787b30a) Merge pull request #54 from gamerlogue/release/next

<a name="0.20.0"></a>
## [0.20.0](https://github.com/gamerlogue/app/compare/0.19.0...0.20.0)

> Released on January 01, 2027

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/a0f8ca6c775697348ae038bd683df48674cbcb57"><code>a0f8ca6</code></a> <b>desktop:</b> ✨ add an install script for macOS</summary>

  > The app is not notarized: installed with curl it gets no quarantine flag, so Gatekeeper does not block it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a6b8c6fe672b2d37a16fda4ad067cabdda4c51e0"><code>a6b8c6f</code></a> <b>web:</b> ✨ download the app straight from the site</summary>

  > The install dialog links the site's download route for the visitor's system instead of the GitHub releases page.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2f08442593b621beadc735b68dce939d48679b97"><code>2f08442</code></a> <b>web:</b> ✨ link the other download formats</summary>

  > The direct download gives one file per system: the releases page has the others.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/dedb8d22c8688d7e72732ae53bae7fde5819064b"><code>dedb8d2</code></a> <b>library:</b> ✨ show each game&#x27;s status on its cover</summary>

  > LibraryStatuses holds the user's statuses and re-reads them whenever the library changes, so every screen's covers stay current.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ae883eb84f1f1da2d02ef3906c99923b6680c400"><code>ae883eb</code></a> <b>ai:</b> ✨ stream the answers from every engine</summary>

  > The cloud services answer over server-sent events, LiteRT-LM and Gemini Nano through their callbacks. Only the whole
  > answer is returned and cached: one that breaks off is still an error. Leaving the screen now stops LiteRT-LM too.
  >
  > The native image needs the callback and the String constructor registered for JNI: without them it never answers.

  </details>
- [`d4d60a8`](https://github.com/gamerlogue/app/commit/d4d60a8819d5d8d4eafb95dd2cd906b0725b628e) **ai:** ✨ show summaries and translations as they are written

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/827b1734ce022bf21ba8aecbd4c6428f017a6db9"><code>827b173</code></a> <b>desktop:</b> 🐛 crash at startup on macOS</summary>

  > platformtools' dark mode detector loads a JNA library whose proxy is missing from the native image. Compose's isSystemInDarkTheme, which Nucleus feeds, replaces it.

  </details>
- [`55b25ec`](https://github.com/gamerlogue/app/commit/55b25ec7d49b535c5043af53f3c90bf70490bcb6) **desktop:** 🐛 register the macOS Keychain library in the native image
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9585ade8fa362f26af2741351937cec9f8ffebed"><code>9585ade</code></a> <b>library:</b> 🐛 refresh the lists when a game&#x27;s status changes</summary>

  > The library previews and the game lists only followed the selection bar's edits: a game changed from its menu or its page stayed in its old section.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f2380fc609762dd93195be135f20cad31b7535bb"><code>f2380fc</code></a> <b>ai:</b> ⚡ free the video memory 30 seconds after the last answer</summary>

  > It took two minutes. Loading Gemma 4 12B again takes about 3 seconds on an RTX 4080.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e2bbff986a3e38b90c0cf7885c0fd896c7a2f19d"><code>e2bbff9</code></a> <b>sync:</b> 🐛 stop waiting on a page that answers no script</summary>

  > When the unattended sign-in wait ran out, the check for an anti-bot page had
  > no bound of its own: on Android a WebView that stopped running scripts kept
  > the sync on "Signing in" until the 10-minute run timeout. It now fails within
  > seconds, as a page that stopped responding rather than a missing sign-in.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1d28f3e585f30095f6ef3fbc76e0216de90098ce"><code>1d28f3e</code></a> <b>sync:</b> 🐛 keep Android from freezing a background sync halfway</summary>

  > WorkManager starts a due sync in a process still alive without waiting for
  > its system job. With the app off screen that process is cached: the store
  > sign-in failed and the system froze the app mid-sync, its timeouts running
  > out meanwhile. The worker now waits until the process is no longer cached.

  </details>

### ⚡ Performance Improvements

- <details><summary><a href="https://github.com/gamerlogue/app/commit/489be5997fc17eb0b21ebdbc6ad626bac4bf775e"><code>489be59</code></a> <b>library:</b> ⚡ update only the changed games&#x27; statuses on covers</summary>

  > Each LibraryChange now carries the new status of the games it touched, so the whole library is read again only when that isn't known (the undo of a sync).

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/63dce17e235c2101a4aabd0ff08692d102d39ddd"><code>63dce17</code></a> <b>ai:</b> ⚡ ask Gemini and OpenAI to think less</summary>

  > The wait for the first word is mostly their thinking, which translations and summaries hardly need. Only the models
  > documented to take the setting get it.

  </details>

### 💄 UI & Style

- <details><summary><a href="https://github.com/gamerlogue/app/commit/4a1c77ed1518d2d03acdef3c2a1c93530513fb97"><code>4a1c77e</code></a> <b>ai:</b> 💄 make the translate and summarize buttons stand out</summary>

  > They are outlined, and a review's translate button sits above its text instead of after the like button.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/62634206024eeb654eff8022d4dffb4b23818319"><code>6263420</code></a> 💄 use the grouped menu everywhere</summary>

  > AppBarRow and ButtonGroup can only open a plain menu, so OverflowMenuState finds the items they left out.

  </details>
- [`8016aad`](https://github.com/gamerlogue/app/commit/8016aad312572285c21955c8e29ed42ff3e48c01) 💄 use the expressive loading indicator in ButtonProgress

### 📝 Docs changes

- [`2ddc77d`](https://github.com/gamerlogue/app/commit/2ddc77ddcd0647a905d220fadeb605255a2e8877) 📝 fix the Releases link
- [`8bcb769`](https://github.com/gamerlogue/app/commit/8bcb7699f664ea0f2d15872b3259f86711085be9) 📝 announce the search for an iOS maintainer

### Other changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/bb181ca9867534f54bfe3b0301d2659d247bf5ff"><code>bb181ca</code></a> <b>deps:</b> Bump org.jetbrains.kotlinx:kotlinx-datetime</summary>

  > Bumps the gradle group with 1 update: [org.jetbrains.kotlinx:kotlinx-datetime](https://github.com/Kotlin/kotlinx-datetime).
  >
  >
  > Updates `org.jetbrains.kotlinx:kotlinx-datetime` from 0.9.0 to 0.9.1
  > - [Release notes](https://github.com/Kotlin/kotlinx-datetime/releases)
  > - [Changelog](https://github.com/Kotlin/kotlinx-datetime/blob/master/CHANGELOG.md)
  > - [Commits](https://github.com/Kotlin/kotlinx-datetime/compare/v0.9.0...v0.9.1)
  >
  > ---
  > updated-dependencies:
  > - dependency-name: org.jetbrains.kotlinx:kotlinx-datetime
  >   dependency-version: 0.9.1
  >   dependency-type: direct:production
  >   update-type: version-update:semver-patch
  >   dependency-group: gradle
  > ...

  </details>

### 🔀 Pull Requests

- [`2352d9c`](https://github.com/gamerlogue/app/commit/2352d9c970a4a95183dfb8b217e998131465b42b) Merge pull request #53 from gamerlogue/release/next
- [`f9f72c5`](https://github.com/gamerlogue/app/commit/f9f72c53415bc6dc065e50318414ef7308e55802) Merge pull request #50 from gamerlogue/dependabot/gradle/gradle-2c96cd9ccd

<a name="0.19.0"></a>
## [0.19.0](https://github.com/gamerlogue/app/compare/0.18.0...0.19.0)

> Released on December 31, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/f004afa1e34e335d4aa3a8c6bc4504c2af3c4de1"><code>f004afa</code></a> <b>library:</b> ✨ select several games in a list and edit them together</summary>

  > Every game list can select games, from its bar, the quick look or the
  > context menu, to set their status or add them to a list; the user's own
  > library also marks them as owned, adds platforms and removes them.
  >
  > The entries are read again before writing, unreleased games are skipped,
  > and the edit can be undone. It asks first when reviews would be lost or
  > many games would reach the synced wishlists.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e7b40d7fd9c834ba3617630d252077cb3197c992"><code>e7b40d7</code></a> <b>lists:</b> ✨ select several games in a custom list</summary>

  > The owner moves the selected games to a tier or another list, or removes
  > them from the list; anyone sets their status or copies them to a list.
  > A long press on a row starts the selection, which replaces the drag.

  </details>

### Other changes

- [`e748d2b`](https://github.com/gamerlogue/app/commit/e748d2bad3baa292a7e5188f9963f763bccf95d2) Added OpenIDEA icon and gitignore

### 🔀 Pull Requests

- [`e640509`](https://github.com/gamerlogue/app/commit/e64050970e557ab4f0b6c3dea9c6267365fb3e4f) Merge pull request #52 from gamerlogue/release/next

<a name="0.18.0"></a>
## [0.18.0](https://github.com/gamerlogue/app/compare/0.17.1...0.18.0)

> Released on December 31, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/3f66579f6461367d0ba4dee860a55b6e06ceaec1"><code>3f66579</code></a> <b>sync:</b> ✨ count the games a background sync reads</summary>

  > The scripts' own progress reports reached only the wrapped session, so a long read showed no count.
  > UnattendedSession now hears them, offset within the batch being written.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8733323416961917bfb9c237c7f20f3cbff8216c"><code>8733323</code></a> <b>sync:</b> ✨ show live details and cancel actions in the sync notification</summary>

  > The notification follows the sync queue, at most once a second: service with its icon, kind, stage, games
  > done and total, and the position in the queue. Its buttons stop the current sync or all of them.
  > It also goes away when the system stops the worker.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/99e7bdcd9476cee1b11dd50e961861d96244280b"><code>99e7bdc</code></a> <b>sync:</b> ✨ explain the first sync before opening it</summary>

  > Turning a sync on says why its changes are reviewed first; cancelling
  > leaves it off.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/a05b2be335063269909281a63b7bf43c2f91289b"><code>a05b2be</code></a> <b>sync:</b> 🐛 don&#x27;t fail the Steam wishlist sync on owned or delisted games</summary>

  > Steam refuses to wishlist a game the account owns or the store no longer
  > sells without saying why, so both ended up as unconfirmed and left every
  > sync partial. Report each with its own reason, and count neither as a
  > wishlist sync failure.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/71acf79809da5f0120b752b7d13db73e737c732c"><code>71acf79</code></a> <b>sync:</b> 🐛 tell owned and delisted games apart in the GOG wishlist sync</summary>

  > GOG refuses to wishlist them without saying why, so they ended up as
  > unconfirmed and left every sync partial. Check the refused games against
  > the account's games and the catalog, and report each with its own reason.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/eebbcd030a038581f3daaad991f618162c50f474"><code>eebbcd0</code></a> <b>sync:</b> 🐛 stop wishlisting the wrong game on the Ubisoft store</summary>

  > Without an exact title match the push clicked the first search result,
  > whatever game it was. Take only a result with the same title, ignoring
  > symbols and punctuation, and report the game as not found otherwise.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/920c00e1e63366d33f6bd17d961dc72309dba47c"><code>920c00e</code></a> <b>sync:</b> 🐛 don&#x27;t start an unreviewed sync when turning one on</summary>

  > A library synced before is left to the background sync, and the wishlist
  > opens its preview like "Sync now" does.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/50afc9600e4a81830558961149a7426f838161e6"><code>50afc96</code></a> <b>sync:</b> 🐛 make the Epic wishlist push work again and spot owned games</summary>

  > The store dropped the icon test ids the push relied on, so every game
  > ended up as unconfirmed. Use the wishlist toggle's pressed state instead,
  > and report owned games and removed pages with their own reason.
  >
  > Per-game wishlist writes now get the game's name, to report it as skipped.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/92cc2e4e0edcdfad53d574de9a4440c549c15252"><code>92cc2e4</code></a> <b>sync:</b> 🐛 find the PlayStation wishlist toggle on concept pages</summary>

  > A concept page's toggle names the product, not the concept, so adding or
  > removing a game by its concept never found it. Take the one in the main
  > purchase box, and report owned and missing games with their own reason.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/abcbe880ea1ddec904ab4ecb24bca8512684380f"><code>abcbe88</code></a> <b>sync:</b> 🐛 open the Xbox overflow menu to reach the wishlist button</summary>

  > A narrow page keeps the button in that menu, so most games ended up as
  > unconfirmed on phones. Also report owned games, which the store would let
  > the account wishlist, and removed pages with their own reason.

  </details>

### 🔀 Pull Requests

- [`c5cc4b4`](https://github.com/gamerlogue/app/commit/c5cc4b44b9c92fb59ffee5d22d42ca318b373276) Merge pull request #51 from gamerlogue/release/next

<a name="0.17.1"></a>
## [0.17.1](https://github.com/gamerlogue/app/compare/0.17.0...0.17.1)

> Released on December 27, 2026

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/783c298127e13b32c11b767ac3298f9227c011b8"><code>783c298</code></a> <b>auth:</b> 🐛 keep a failed token refresh from crashing the desktop app</summary>

  > The settings sync and the reminders tolerate an IOException, but a failed refresh threw other types, which ended the
  > desktop process at startup. The authentication failures are now IOExceptions, and a web page answered in place of the
  > tokens is one too, without clearing the session.

  </details>

### 🔀 Pull Requests

- [`c50ac9c`](https://github.com/gamerlogue/app/commit/c50ac9c725b736c63fc5404b983318f4173e8ff4) Merge pull request #49 from gamerlogue/release/next

<a name="0.17.0"></a>
## [0.17.0](https://github.com/gamerlogue/app/compare/0.16.0...0.17.0)

> Released on December 27, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/9348ebaec90f8e79af1352daf0685b8393862464"><code>9348eba</code></a> <b>settings:</b> ✨ choose how recently played a game must be to import as playing</summary>

  > 7, 14, 30 (default) or 90 days, next to the status of new owned games
  > and shared between devices like it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9812add97e3840db15310c3a820db207b7301e75"><code>9812add</code></a> <b>game:</b> ✨ add collection and completed to the game toolbar</summary>

  > The quick look and the context menu offer them too. A backlog, collection or paused game can now be set as playing in one tap, and a completed game opens its editor instead of being removed.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a0511e030bf6ef477455f5f86ea7e7d383661e78"><code>a0511e0</code></a> <b>game:</b> ✨ write or edit a review from the game toolbar</summary>

  > The quick look and the context menu offer it too. It appears once a game is completed or abandoned, in place of the playing toggle, which finished games could not use.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/afc9458c60311f8ed26cab04ea53e1794c7c7a9c"><code>afc9458</code></a> <b>ai:</b> ✨ translate texts with a model on the computer</summary>

  > Reviews, comments, storylines and release notes get a translate action on desktop, through Gemma 4 run by LiteRT-LM. AI is off until turned on in the new settings page, which also downloads and deletes the models.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/26ae16dfa43f629c46cf71620312ebfb0e0fd58a"><code>26ae16d</code></a> <b>ai:</b> ✨ use Gemini Nano on Android</summary>

  > Phones that have it translate with the model Android keeps itself, only while the app is in the foreground. It is listed in the AI settings once AICore reports it as available.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/aa563ac60a4c813e17dc765d0bdfb5c682f20e4a"><code>aa563ac</code></a> <b>ai:</b> ✨ use an online service with one&#x27;s own key</summary>

  > Gemini, OpenAI or a compatible server, and Claude, each set up with the user's key, which is kept in the system's credential store. Nothing is sent there unless one is chosen: a local failure never falls back to it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/08b9eaebcf7face2014ff0c2c564cb39b55387dd"><code>08b9eae</code></a> <b>ai:</b> ✨ translate with the browser on web</summary>

  > Desktop Chromium browsers bring their own translator. It downloads languages only right after a tap, so the first request can ask to tap again.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b0492383d8048337110ecf1ec99f86e4b332e6ca"><code>b049238</code></a> <b>ai:</b> ✨ sum up reviews and release notes</summary>

  > A game's reviews, but for those marked as spoilers, and a release's notes can be summed up on request.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/74446077b966850b37a15ad68bdfda2d094937f9"><code>7444607</code></a> <b>library:</b> ✨ write, correct and check reviews with AI</summary>

  > The review editor turns notes into a review, corrects its mistakes and looks for spoilers. The text changes only once the proposal is accepted.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a985d496eb7172cfc3107e7f7f67ba40b8029c6d"><code>a985d49</code></a> <b>list:</b> ✨ set the filters from a description</summary>

  > A sentence such as "a short, relaxing game for two" sets the filters of a game list.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1fc724688714c9479f77397d015ce4bd3cd44bb8"><code>1fc7246</code></a> <b>sync:</b> ✨ send reviews to a service in its own language</summary>

  > Each linked service can have a language for the reviews it gets. The translation is proposed after saving a review, and the sync sends only what was approved: the rest waits, and the original is never overwritten by its translation.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5bb347482f5019f46e11e524ab34e0de1ae4e8f4"><code>5bb3474</code></a> <b>settings:</b> ✨ collapse the actions of every linked service</summary>

  > The stores and consoles always showed all their actions, which made the list long. They now open on a tap like the
  > trackers; the public profile stays in the overflow menu.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c3b93b1872fa013cfba6d46219b7cae229f3e59d"><code>c3b93b1</code></a> <b>settings:</b> ✨ regroup the settings and give sync its own page</summary>

  > The app group mixed unrelated entries, and the linked services opened with the sync options before any service. The
  > entries are now in account, library and services, app, data and advanced, and about. The sync and import options move
  > to their own page, and sharing the settings to the account group, along with the blocked users.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/83053616e339574c9c973d1b9bc38337def35d01"><code>8305361</code></a> <b>sync:</b> 🐛 read the Steam wishlist past the browser cache</summary>

  > Steam lets the browser cache dynamicstore/userdata for an hour, so a sync could miss the games just added and
  > offer them again.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b670c6d518cf77ced03d6e362ccb6952c6498990"><code>b670c6d</code></a> <b>sync:</b> 🐛 recheck the games Steam refuses to add to the wishlist</summary>

  > Steam refuses with success false and no reason. Read the wishlist again after a refusal: count the games it
  > already holds as added, and log for the others whether they are owned or ignored and whether the session id matches.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/61d1d2e3755f7f253d6c4c0dc6af2c85e6f77e63"><code>61d1d2e</code></a> <b>library:</b> 🐛 start only recently played Steam games as playing</summary>

  > A new game with any play time was imported as playing, even when last
  > opened years ago. Steam's last played date now decides: playing within
  > 30 days, else paused.

  </details>
- [`62d8928`](https://github.com/gamerlogue/app/commit/62d8928835557c1a46549ef0a6da821f6a875941) **game:** 🐛 keep the shown entry when a quick status change fails
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a05c3b06c584fe9fa902bc227091a9b5bc33838f"><code>a05c3b0</code></a> <b>library:</b> 🐛 keep the entry sheet&#x27;s actions in view</summary>

  > On phones the sheet opened at half height with its buttons at the end of the form. It now opens in full, with the buttons and the error fixed below the form.

  </details>
- [`d7cba4d`](https://github.com/gamerlogue/app/commit/d7cba4d58dfd913d439732dbb3af97a0deb647c2) **auth:** 🐛 center the login required message when it wraps
- <details><summary><a href="https://github.com/gamerlogue/app/commit/914e23d4785622ff3bebf221dd0400996253b88e"><code>914e23d</code></a> <b>ai:</b> 🐛 handle local model download errors and status edge cases</summary>

  > Catch Ktor ResponseException in LiteRtAi downloads so HTTP failures transition to Failed instead of staying stuck in Downloading, serialize Windows dxc.zip extraction with a Mutex, and map Gemini Nano DOWNLOADING/disk-space/finish-reason states.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/103d94b3dcdbf6fbc8c3e94d2fbd47a457572b34"><code>103d94b</code></a> <b>ai:</b> 🐛 clean up browser translator sessions and handle cancellation</summary>

  > Destroy LanguageDetector and Translator handles after use, guard empty/undetermined language detection, fix double-escaped newline join, check detector availability, and abort in-flight requests on coroutine cancellation.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6aacae3301a6ac01f643869518b5b277dc955cc5"><code>6aacae3</code></a> <b>ai:</b> 🐛 verify cloud credentials before saving and validate key characters</summary>

  > Verify API keys and custom OpenAI servers against the models endpoint before persisting them so failed attempts never wipe a working setup, and reject non-ASCII or control characters before building HTTP headers.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/09959108e477f68aec52f2cca5a2cc97684f340f"><code>0995910</code></a> <b>list:</b> 🐛 scope AI filters and discard inverted or non-finite ranges</summary>

  > Restrict prompt keys and parsed filters to the active FilterSheetScope, and ignore NaN/Infinity floats or inverted min/max bounds.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/428b9340755c67fac6803ae94a620c945f002459"><code>428b934</code></a> <b>sync:</b> 🐛 fix review translation approval race, manual sync deadlock and backups</summary>

  > Guard settleTranslation against double taps, propose pending translations for connected services with a review language even when auto-sync is off, and inject ReviewTranslations into BackupManager so its document is always included in backups.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/acac5d21c285b52fd4d569d0f45f713e13cf420f"><code>acac5d2</code></a> <b>ui:</b> 🐛 guard concurrent quick status toggles and fix settings web&#x2F;a11y regressions</summary>

  > Ignore concurrent toggleStatus requests while a save is pending, guard SyncSettingsView on web and hide the navigation bar on compact screens, and restore SettingsSwitch merged toggle semantics in SettingsScreen.

  </details>

### 🔀 Pull Requests

- [`a87cd91`](https://github.com/gamerlogue/app/commit/a87cd91089408f52eca595d2fc13ab5bf92c9099) Merge pull request #47 from gamerlogue/release/next

<a name="0.16.0"></a>
## [0.16.0](https://github.com/gamerlogue/app/compare/0.15.0...0.16.0)

> Released on December 25, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/297e910bb0a420858555fcc7f2ddc84e2f5d700c"><code>297e910</code></a> <b>sync:</b> ✨ split store bundles into their games</summary>

  > A bundle sold as one app (Evoland Legendary Edition, Kingdom Hearts HD 1.5+2.5 ReMIX) had no match. It now becomes
  > one row per game, as IGDB lists them, with its play time shared out by how long each game takes.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ef34ed365cc0e6b98c0c873150882a62db1acfb8"><code>ef34ed3</code></a> <b>sync:</b> ✨ choose the platform of the games imported from Steam</summary>

  > A default platform for Steam in the linked services, used where the game releases on it, and a menu in the import
  > preview to change it for a single game.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f994db8e8614321a945f809c027bad1dfcde47cd"><code>f994db8</code></a> <b>updates:</b> ✨ show the notes of the skipped versions before updating</summary>

  > The update dialog lists every version between the installed one and the new one.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/bdf1d48fb53f8bf6a80f663f7366a8c71b857037"><code>bdf1d48</code></a> <b>updates:</b> ✨ open the changelog screen after an update</summary>

  > It replaces the dialog, with every version installed since the last launch already open.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/872692b9de1108a47856ec3bc51369de27ab93fa"><code>872692b</code></a> <b>sync:</b> ✨ undo a sync, whole or one game at a time</summary>

  > A recorded run keeps what it changed in the library and on the service, so
  > the history can take it back on both sides wherever the value is still the
  > one the sync left.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/95306eeddf4cdf811d2435ea6bc38bd42b4fd0d2"><code>95306ee</code></a> <b>sync:</b> ✨ edit and delete the saved matches of a service</summary>

  > Each linked service lists its picked, synced and ignored games: a match can
  > be changed or forgotten, and an ignored game asked about again.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d6a1f6827d15d29548591190a480480e82f1641e"><code>d6a1f68</code></a> <b>sync:</b> ✨ share the settings and the sync state between devices</summary>

  > The preferences, the options of the linked services, their baselines and
  > the matches picked by hand follow the account. Changes merge three-way per
  > game, around each sync and shortly after an edit. A service takes part only
  > while it is connected on the device and with the same store account, so a
  > disconnect stays local. Store sign-ins stay on each device.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/340afffc06c8e98148d850f30e688930db2c884c"><code>340afff</code></a> <b>sync:</b> 🐛 confirm each game sent to the Steam wishlist</summary>

  > A long backlog tripped the 25 s idle timeout, since the script reported no progress, and Steam answers a refusal
  > with HTTP 200, so refused games were counted as added. Report progress, stop on cancel and count only the games
  > Steam confirms.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7f2c9309214871be3551a2eb4f3bdb7e397eb8e4"><code>7f2c930</code></a> <b>sync:</b> 🐛 stop desktop background syncs from asking to sign in again</summary>

  > The hidden WebView loses a navigation asked for before its first page is in: the run stayed on a blank page until
  > its sign-in timed out. Wait for that page first.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/47cec76fd1f30e8375e478b6528b345363fc7cd4"><code>47cec76</code></a> <b>updates:</b> 🐛 make the headings of the release notes stand out</summary>

  > They had the size of the text around them. Text right after a heading is no longer taken for part of it.

  </details>
- [`4cb1449`](https://github.com/gamerlogue/app/commit/4cb144982a9b181753d66c0825bb6c75be58200f) **sync:** 🐛 clear the push checklist when its sync is cancelled
- <details><summary><a href="https://github.com/gamerlogue/app/commit/464605a798ba89c67a8b5b8e2d2b801c3813d56f"><code>464605a</code></a> <b>game:</b> 🌐 translate the multiplayer details</summary>

  > They were always in Italian, whatever the language of the app.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/328b53b0ed1d7ba55cd2290675f87aafe240d475"><code>328b53b</code></a> <b>sync:</b> 🐛 report a stuck browser check as such in the background</summary>

  > The unattended sign-in wait ran out before the session's own wait for the
  > anti-bot check, so a Cloudflare challenge (Stash) was always reported as a
  > missing sign-in.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e3785f8d358820886a4f29310a481df9e9ccce98"><code>e3785f8</code></a> <b>ci:</b> 🐛 build the Dependabot PRs without the APP_ENV secret</summary>

  > They get no secrets, and the empty APP_ENV generated a BuildConfig that does not
  > compile. They build as local; a release without the secret still fails.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fce072ce42d41f8bea2a2685aca26fd64c7de4da"><code>fce072c</code></a> <b>ci:</b> 🐛 keep the other desktop builds going when one fails</summary>

  > The failed system cancelled the ones still running, which the release would have
  > published.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6754a1e79eb18a4de7f742a14112e44a7bdc5977"><code>6754a1e</code></a> <b>ci:</b> 🐛 fail the desktop build that leaves no installer</summary>

  > The release went out without it and nothing reported it.

  </details>

### ♻️ Code Refactoring

- <details><summary><a href="https://github.com/gamerlogue/app/commit/2949bad04298c0a48e48661b0e8696bd50398401"><code>2949bad</code></a> <b>backup:</b> ♻️ move the untyped settings access out of the backup</summary>

  > Reading a setting without knowing its type, and writing it back with the
  > right one, is also what sharing the settings between devices needs.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/67a7415bea9f407f1ae9dc37630d23b0433bbf35"><code>67a7415</code></a> 🔥 remove unused code, strings, icons and a dependency</summary>

  > Nothing referenced them any more, countries-core included.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4a5f6746cd2f47c5bb2e932153c13c3e3d3325f2"><code>4a5f674</code></a> <b>ui:</b> ♻️ share the full-height sheet state and the settings page column</summary>

  > Seven sheets and three settings pages each spelled out the same one.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9241e09dbca48abc6b203d3d57aaabc8462d5083"><code>9241e09</code></a> <b>library:</b> 🚚 move GameLibraryStatus to the data package</summary>

  > The data layer, the services and the extensions all use it: it is not a
  > part of the library screen.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2df6b67aed8652ace5b7b065b982cd011e305507"><code>2df6b67</code></a> <b>ui:</b> 🚚 move the sync labels and the 16:9 ratio to the shared components</summary>

  > Shared components must not import from the screens.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/61307bfd02d634ad4e0a20a991bccda9159ac88c"><code>61307bf</code></a> <b>sync:</b> 🚚 move the web session contract to the services</summary>

  > The syncs drive a session without knowing the WebView behind it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fe44b9cbcd81dbccb32f2ccd0fbbc80602889f75"><code>fe44b9c</code></a> <b>sync:</b> ♻️ split the bridge parsing and the scripts from ServiceConnector</summary>

  > The injected scripts are unchanged.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5a6627cc8ff2f4ee7d3c083e171a9030b3dc0ee6"><code>5a6627c</code></a> <b>list:</b> ♻️ split the filter state and controls from the game list</summary>

  > The view model keeps the loading, the filter sheet its sections.

  </details>

### ✅ Tests

- <details><summary><a href="https://github.com/gamerlogue/app/commit/2cd51a6036d873e35413f8ca5cd5e97b89a43e50"><code>2cd51a6</code></a> ✅ cover the game list query and the push confirmation</summary>

  > They pin the behavior of the code the next refactors move around.

  </details>

### 👷 CI changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/7d7834d2e4b12060cc7955f3c08975582f1c0351"><code>7d7834d</code></a> 👷 build macOS in a workflow of its own</summary>

  > The macOS build takes about an hour and held back the release PR; when no runner was available it also failed the whole run, continue-on-error or not. Releases still build it in ci.yml.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/500109ac212e132c3fd3c1bb9e4e147f170b4e14"><code>500109a</code></a> ⚡️ stop the Gradle and Kotlin daemons before the macOS native image</summary>

  > The runner has 7 GB of memory and native-image spent half of its 50 minutes in garbage collection.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/63bd82061bc36529cc639c8434237a4f351ff662"><code>63bd820</code></a> 🔒 run the checks on a fork PR from a release&#x2F;next branch</summary>

  > Anyone could name a branch release/next to skip them, and a skipped
  > required check counts as passed. Same condition as maicol07/actions v2.2.0.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f8e113c3c646206d6daf16487262c419391e24f3"><code>f8e113c</code></a> 🔒 run the macOS build on a fork PR from a release&#x2F;next branch</summary>

  > Same condition as ci.yml: anyone could name a branch release/next to skip it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ec3f0b64420fe1aadc15febf46b7d3d93056061d"><code>ec3f0b6</code></a> 🔥 drop the redundant build steps</summary>

  > gradlew is already executable in git, >> creates local.properties, and the
  > WiX comment introduced no step.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ca35ea2be697dde0899f86c55a5af457e7c67ab1"><code>ca35ea2</code></a> ♻️ share the build setup between the jobs</summary>

  > JDK, Gradle and local.properties in a composite action, used by the builds and
  > detekt. Dependabot only looks at the workflows for "/", so it gets the action's
  > folder too.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ed383a927fd731270fa328f4a807cee41559fcab"><code>ed383a9</code></a> ✅ run the tests</summary>

  > jvmTest only ever ran locally.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/edaad8558cbf56dea5fe3a5ed31c3098592a79e3"><code>edaad85</code></a> 👷 release only after detekt and the tests</summary>

  > Not after commit_lint: a pushed commit message can no longer be fixed.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/34af1c5cffcb312fae6c1c8380a21be33c0580a5"><code>34af1c5</code></a> ♻️ package the desktop app in a single step</summary>

  > Each runner skipped the steps of the other systems.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3ab492c60d2c656f4384a081e410fefc4eee9672"><code>3ab492c</code></a> ♻️ split the build workflow by platform</summary>

  > A call for one platform listed the jobs of the others as skipped. The check
  > names stay the same.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0445e5498a923c4ad8f1904085fe9f78cf5085c3"><code>0445e54</code></a> ⚡️ skip wasm-opt outside the releases</summary>

  > It took about 11 of the 14 minutes of the web build. Both production targets
  > are still compiled; the web-app artifact, only used by the release jobs, is no
  > longer uploaded.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/651b89fb4b54151d0c896f225838395ec70e3c2e"><code>651b89f</code></a> ⚡️ build a quick native image outside the releases</summary>

  > -PquickNativeImage compiles it with -Ob: compiling the methods takes 4 of the
  > 9 minutes of native-image. The releases keep the default optimization.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6d6f7a96762eff84eaeeb50400a256caa846bbf1"><code>6d6f7a9</code></a> 👷 publish the release once every build is attached</summary>

  > It went out with no assets, which followed more than an hour later, and an
  > immutable release would refuse them. Needs the `draft` input of
  > maicol07/actions' release.yml.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0d79a9fde9ce4e57df667a9ac6bd388054542f8c"><code>0d79a9f</code></a> 💚 run the tests under a virtual display</summary>

  > Sketch asks AWT for the screen size, which throws a HeadlessException on the runner.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ed7dec41c5a9b317299c09507f7d890778c203dd"><code>ed7dec4</code></a> 🔧 keep Dependabot off Skiko</summary>

  > It has to match the version compose-multiplatform uses: a newer one breaks the UI at runtime.

  </details>

### 🔀 Pull Requests

- [`780415c`](https://github.com/gamerlogue/app/commit/780415c3ae97be3815e2c2489c00f075a4622a84) Merge pull request #46 from gamerlogue/release/next

<a name="0.15.0"></a>
## [0.15.0](https://github.com/gamerlogue/app/compare/0.14.0...0.15.0)

> Released on December 23, 2026

### ✨ Features

- [`f444cf4`](https://github.com/gamerlogue/app/commit/f444cf41b5c8d67879a59d12aa4c6af2d1d06f13) **import:** ✨ list what the Steam read leaves out, with the reason

### 🐛 Bug Fixes

- [`b22ad3b`](https://github.com/gamerlogue/app/commit/b22ad3b159bafdb87688936603bfc16fd625269e) **import:** 🐛 leave demos, betas and playtests out of the Steam reads
- [`c0e4bd4`](https://github.com/gamerlogue/app/commit/c0e4bd4b4e00c4641e45aba1c1db311249fc0833) **sync:** 🐛 wait for Steam to renew an expired session before reading
- [`80de112`](https://github.com/gamerlogue/app/commit/80de1121b45d4370efb3b202e264ced7c94a42ee) **sync:** 🔒️ keep the sign-in tokens of page URLs out of the logs
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e632771cb76d799469601ccf1b6a627cedc0cee8"><code>e632771</code></a> <b>import:</b> 🐛 leave demos out of the Xbox read</summary>

  > The store's public catalog tells them apart. They and the apps are listed as excluded, with the reason.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d1997af2bbb9ba8ebb5540fe62262e188fe51ea2"><code>d1997af</code></a> <b>import:</b> 🐛 leave Unreal projects out of the Epic read and keep every DLC</summary>

  > What it leaves out is listed as excluded, with the reason.

  </details>

### 🔀 Pull Requests

- [`2c8801a`](https://github.com/gamerlogue/app/commit/2c8801af6a3b438b6482db0ad580892e244c7891) Merge pull request #45 from gamerlogue/release/next

<a name="0.14.0"></a>
## [0.14.0](https://github.com/gamerlogue/app/compare/0.13.0...0.14.0)

> Released on December 23, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/c2d2dce36b48168633a3afe4c51dd91104304671"><code>c2d2dce</code></a> <b>import:</b> ✨ tell the library&#x27;s games to update from the new ones</summary>

  > A game already in the library but not owned there was listed as one to
  > import. Those now have their own "To update" section, with a sheet showing
  > what the import changes on the entry. Updates left unselected write
  > nothing, and a tracker's edition no longer overwrites the entry's status.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1658769417f7c833aea16840d61148c98351bd81"><code>1658769</code></a> <b>import:</b> ✨ search the games of the import preview</summary>

  > Filters every section by the match's or the service's name; select all
  > acts on the games shown.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/39134502691eccad774a9c4e8f19338962b53540"><code>3913450</code></a> <b>import:</b> 🐛 leave software out of the Steam and Xbox reads</summary>

  > Steam's owned games and wishlist drop what the store types as software,
  > videos or music; an app whose type is unknown (delisted) is kept.
  > Xbox drops the packaged titles typed as apps.

  </details>

### 🔀 Pull Requests

- [`a2dc479`](https://github.com/gamerlogue/app/commit/a2dc479998680f6137e0416b4c7ea71903751d17) Merge pull request #44 from gamerlogue/release/next

<a name="0.13.0"></a>
## [0.13.0](https://github.com/gamerlogue/app/compare/0.12.0...0.13.0)

> Released on December 22, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/45cb9784ca92877e65e993f7542b33950422e3d5"><code>45cb978</code></a> <b>errors:</b> ✨ show technical details in release builds</summary>

  > The error sheet hid the exception and its stack trace outside LOCAL, leaving nothing to report. The details stay collapsed by default.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/298f4c0509ca9cfd35f9f6ca5d3beef94bfdfc58"><code>298f4c0</code></a> <b>desktop:</b> ✨ keep warnings and errors in a log file</summary>

  > The installed app has no console, so its log was lost. Two rotating 1 MB files in the data directory's logs folder, without URL parameters and quoted JSON payloads.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b9351d6a20fcb9b1f3733828b90b0c414a0da179"><code>b9351d6</code></a> <b>sync:</b> ✨ keep the added and updated dates of linked services</summary>

  > Imported entries only had the date they were created here. The sync now fills added_at (the earliest across services) and service_updated_at (the latest), also on entries already in the library.
  >
  > Needs the backend to accept both attributes.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4e814b0ac689cd249ac4449d077ec9b1e99ba238"><code>4e814b0</code></a> <b>services:</b> ✨ read added and updated dates from linked services</summary>

  > Added date: Epic, Ubisoft, GOG, Backloggd, Grouvee, HowLongToBeat and Infinite Backlog. Updated date: the last four and Backloggery. GOG takes it from the order history, matched by product id or title, so games bought in a bundle may stay undated.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9ea57a5f912362e40ab443fcce42ad2ea9b7a8e4"><code>9ea57a5</code></a> <b>library:</b> ✨ filter and sort by the services&#x27; dates</summary>

  > The added date sort and filter now use added_at, which falls back to the creation date on the backend. The date changed on the service gets its own sort and filter.
  >
  > Needs the backend to support the new filters and sorts.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9a067ee91165949c82a7e95cb673a2df740d9fc6"><code>9a067ee</code></a> <b>settings:</b> ✨ offer the device colors switch on the desktop</summary>

  > The accent color already seeded the theme there, with no way to turn it off. The row now shows wherever the system gives a color.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/47d2755ada489dac0376fd88a82bbbafa657d1ed"><code>47d2755</code></a> <b>desktop:</b> ✨ choose the window&#x27;s system material</summary>

  > Mica, Mica Alt or Acrylic on Windows and glass on macOS, behind the title bar and the navigation; a second setting extends it to the pages. Bars and headers that content scrolls under stay opaque.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/ef20811c3833c235adde4533f328a7c8113cf34f"><code>ef20811</code></a> <b>settings:</b> 🐛 switch server when the old one does not answer</summary>

  > A failed sign-out on the old instance aborted the save. It is now best effort with a 5 s limit, and the local session is always cleared before switching.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c9280f260f8edb7b6c5bb54aa4d85e78efd45db0"><code>c9280f2</code></a> <b>desktop:</b> 🐛 use the Material text field in the title bar search</summary>

  > Nucleus disables focus for the title bar content on Windows and Linux, so the field sits in its own focus group.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6aff4fbe362368d6fb8e425636195587e47a7617"><code>6aff4fb</code></a> <b>desktop:</b> 🐛 keep side sheets below the title bar</summary>

  > They covered the window buttons.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/cb7b480e55492776c00a922c99026ffddeba00c2"><code>cb7b480</code></a> <b>desktop:</b> 🐛 keep the window controls usable while a modal is open</summary>

  > A dialog's layer takes every click of the window, title bar included. Each modal now reports itself, and the window draws its buttons and drag area above the scrim. Dialogs go through AppAlertDialog for that.

  </details>

### ♻️ Code Refactoring

- <details><summary><a href="https://github.com/gamerlogue/app/commit/2dca456db53a336527e2a4a8078ce7005ba38510"><code>2dca456</code></a> <b>game:</b> ♻️ fade the banner out instead of into the background color</summary>

  > The fade then works over a page with no background of its own.

  </details>

<a name="0.12.0"></a>
## [0.12.0](https://github.com/gamerlogue/app/compare/0.11.0...0.12.0)

> Released on December 21, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/8cdfd39402cea98403bc52f73142cbe9c48791fd"><code>8cdfd39</code></a> <b>desktop:</b> ✨ keep the dev build&#x27;s data apart from the installed app</summary>

  > Gradle runs pass nucleus.app.id=it.maicol07.gamerlogue.dev, which gives them their own WebView2 profile and
  > single-instance lock. The keyring domain and auth Preferences node follow the app id; settings and the data folder
  > switch on isDevBuild. The installed app keeps every existing location.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4b6e02901fbd1fd9836b87f7bf7673370b3f34cf"><code>4b6e029</code></a> <b>web:</b> ✨ invite web visitors to install the app</summary>

  > The web app detects the device from the user agent and offers, once at
  > startup and then from Settings → Updates, the app it can install:
  > Google Play or the APK on Android and ChromeOS, the release installers
  > on Windows, macOS and Linux, and elsewhere the steps to install the web
  > app itself (Safari's Home Screen flow on iOS, the browser menu's on the
  > rest). A web app already running installed is not invited.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5832c15190c00d3fa54b042266c9f5a1b73d96b0"><code>5832c15</code></a> <b>onboarding:</b> ✨ welcome new users with an animated tour</summary>

  > On the first launch, the Android and desktop apps open a tour above the
  > rest of the app. Its steps: a welcome, theme and language, rating scale
  > and review mode, sign-in, linking a store or tracker, and on Android
  > 13+ the notification permission. The illustration is a Material shape
  > that turns slowly and morphs into the next step's while the pages
  > scroll. The tour can be skipped at any step.
  >
  > Linking a service sets the tour aside: going back from Linked Services
  > returns to the same step. Installs that already stored a setting skip
  > the tour, and the permission request at startup waits until it ends.

  </details>
- [`f3ccf55`](https://github.com/gamerlogue/app/commit/f3ccf559a528e0e020c0c23ecca41a0f6f634ffd) **settings:** ✨ reopen the welcome tour from settings
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3b2803ada1f4b0346de0c16eb01d30ff96b77c8b"><code>3b2803a</code></a> <b>library:</b> ✨ add a Collection status for owned games outside the backlog</summary>

  > OWNED marks a game the user owns with no intent to play it yet, so it
  > stays out of the backlog and of the wishlist. The library shows it as
  > its own section. Trackers syncing every status leave it out, as they
  > have no counterpart for it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/79e5da53759701efbb8fda9d1ea59cc3636229d3"><code>79e5da5</code></a> <b>import:</b> ✨ record where games are owned and keep new ones out of the backlog</summary>

  > An owned import adds its service to the entry's owned_on. A new game
  > with no play time gets the status chosen under Linked services → New
  > owned games: Collection by default, or Backlog as before.

  </details>
- [`60552fa`](https://github.com/gamerlogue/app/commit/60552fac5b4b3b1daf90c532207959c20ad94bc6) **list:** ✨ filter the library by the service a game is owned on
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9f7e3139cbfb9eeabdd600967a3455074aeba481"><code>9f7e313</code></a> <b>library:</b> ✨ mark the platforms a game is owned on</summary>

  > Each platform in the add/edit sheet gets an "owned on this platform"
  > toggle, saved as owned_platforms_ids: flagging one owns the game and
  > selects the platform, and owning the game with a single platform
  > selected (as the one preselected from the profile) flags it. An owned
  > import flags the store's platforms. The profile's platforms read "In
  > your profile" now, apart from where the game is owned.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1624c88a3f0d05f24a5ab6adf0970c201f1c101e"><code>1624c88</code></a> <b>library:</b> ✨ show the platforms a game is owned on as logos</summary>

  > Library cards (in the library and in every list with library entries)
  > and the quick look show the logos of the platforms owned on, resolved
  > from the platform list IGDB is asked once.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8342133ee4f4efab732536e3fa32c95526c70a8e"><code>8342133</code></a> <b>navigation:</b> ✨ keep settings and the app invite at the bottom of the rail</summary>

  > Wide windows get a rail with Settings at its bottom and, on the web, the install invite above it; the
  > profile drops its settings icon beside the rail.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/299520efcaf287abff73761d2e5cf5fbcbbc50a0"><code>299520e</code></a> <b>ui:</b> ✨ open bottom sheets as side sheets on wide windows</summary>

  > AdaptiveModalSheet keeps the bottom sheet on compact windows and slides a modal side sheet in from the
  > end edge from the medium width up.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6f680c32cb27ddee9b241c303efb5a1ff5488c65"><code>6f680c3</code></a> <b>ui:</b> ✨ cap single-column screens to a readable width</summary>

  > Settings, feeds, lists of users and reviews and the profile center their content in 840 dp, still
  > scrolling across the whole width; the review lists get a scrollbar.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ca9dba684ec178708fc5016581270596d102785e"><code>ca9dba6</code></a> <b>list:</b> ✨ fit the game grid columns to the width by default</summary>

  > The column slider gains an automatic stop below one column, now the default: 100 dp columns at least in a
  > phone-sized container, 140 dp in a wider one.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6d8484fe1500f344a1a988d7c6264f134a79e2cf"><code>6d8484f</code></a> <b>navigation:</b> ✨ let lists fill wide windows until a detail opens</summary>

  > A list pane on top of the stack takes the whole window and shrinks to a pane once a detail opens beside it.
  > Settings becomes a list pane, so its categories open beside it. Discover leaves the list-detail scene:
  > narrowing its carousels mid shared-element transition crashes, so what it opens replaces it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e5f842a1a01ada2016429c40cccf0f06f9342d49"><code>e5f842a</code></a> <b>navigation:</b> ✨ keep the rail on wide windows everywhere</summary>

  > Immersive destinations hide the bar to give the flow the whole screen. A rail costs a strip of
  > width a wide window can spare, and those destinations open beside a list there, where hiding it
  > left the window without navigation at all.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8c3d3ec0c166c560d7a27a4c15cb89d21d5cc5c6"><code>8c3d3ec</code></a> <b>ui:</b> ✨ center pages of artwork past a browse width</summary>

  > Discover, the game grid, the library, the calendar and the game detail kept stretching with the
  > window: at 4K the hero turned into a strip of cropped artwork and the grid into a wall of
  > thumbnails. They now stop at 1600 dp and center, with each search bar lined up with the content
  > under it, while the detail's description keeps the narrower readable measure for prose.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1e615096470d5eac047ed4be9061a26b94ddbdf0"><code>1e61509</code></a> <b>game:</b> ✨ split the detail into a main column and a sidebar</summary>

  > From 1200 dp of pane the page puts what the game is and what it looks like in the main column and
  > the reference data in a 480 dp sidebar, instead of one stack a screen and a half tall. Each
  > section is written once and the two orders arrange them, so the stacked order stays the one a
  > visitor reads top to bottom.
  >
  > The columns live inside a single lazy item: the page keeps one scroll state, which the toolbar,
  > the scrollbar and the title visibility all hook onto, and a section that bails out for lack of
  > data leaves no hole in its column. The trade-off is that the two columns compose at once rather
  > than lazily; the carousels inside them stay lazy.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e443176f09887e68247a70f96c63322c0677d4b7"><code>e443176</code></a> <b>game:</b> ✨ let the description fill its column</summary>

  > The description and storyline cards stopped at the readable measure even where their column was
  > wider, which read as a fixed block with empty space beside it. The page already caps itself.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/30c3cd701440d82965dc09fb15aef15b60c6148d"><code>30c3cd7</code></a> <b>settings:</b> ✨ choose between a fixed and a fluid content width</summary>

  > Appearance gains a content width row: fixed keeps every page capped and centered, fluid lets them
  > fill the window whatever its size. The caps move behind `readableWidth()` and `browseWidth()`,
  > which read the stored choice through `LocalContentWidth`, so the pages that used to pin the cap
  > themselves now follow the setting too.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/efb37ece86f7bd578b1bb13dcbb782196f638847"><code>efb37ec</code></a> <b>profile:</b> ✨ add two-column layout for profile and stats on wide screens</summary>

  > Keep the profile header in a persistent sidebar beside the tabs on wide panes, and arrange the Stats tab tiles and charts into two columns.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e9092433f83ad47776ca9bc7670aceef2cc9271f"><code>e909243</code></a> <b>ui:</b> ✨ add two-column layouts for lists and reviews on wide screens</summary>

  > Split UserListDetail and ReviewDetail into main content and a docked comments column, ReviewEditor into ratings/sections beside the text editor, and GameReviews into a summary sidebar beside the list. Also cap single-column widths on UserListDetail and ReviewEditor.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4359ecab72db895f10987d86284abb4f4ef373c7"><code>4359eca</code></a> <b>ui:</b> ✨ dock filters and calendar picker in sidebars on wide screens</summary>

  > Extract GameListFilterPanel from GameListFilterSheet so GameList and Calendar can dock filters beside the results on wide panes. Calendar also shows an always-visible date picker in its sidebar when filters are closed.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/816389965376a3208c58414e47214b78474bf197"><code>8163899</code></a> <b>ui:</b> ✨ add multi-column grid layouts for events and wrapped on wide screens</summary>

  > Render Events in an adaptive grid under the featured hero and Wrapped as a two-column bento grid on wide panes, while adding prev/next controls and clickable dots to the Wrapped pager.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f5213664a2d3f8f0acfa66af5e99286d29a9975d"><code>f521366</code></a> <b>share:</b> ✨ unify sharing across platforms with Nucleus ShareSheet</summary>

  > Replaces platform-specific share implementations on Android, desktop, and web with dev.nucleusframework:nucleus.share, enabling native share sheets on desktop as well.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/24afa48bd81c2fd262628e7b281adcbbe4c0bf05"><code>24afa48</code></a> <b>desktop:</b> ✨ integrate Nucleus TrayApp, M3 title bar, OS integrations, and widgets</summary>

  > - Unmount main window when closed to tray (hoisting Koin + background hosts into AppRoot) and clear Sketch memory cache
  > - Replace AWT-checked Tray with Nucleus TrayApp quick popup (sync status, quick actions, playing games)
  > - Adopt MaterialDecoratedWindow with fused MaterialTitleBar (global search, back, sync/error/notification actions)
  > - Add system accent color, start-at-login setting, deep links (gamerlogue:// & App Links), platform launchers (Jump List, Dock menu, Unity badge), taskbar progress, macOS menu bar, and Linux HiDPI scaling
  > - Add Windows 11 (AppX target) and macOS desktop widgets for Playing and Upcoming games

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4074cf5314c789630560bf810e17f04cfd1dff34"><code>4074cf5</code></a> <b>desktop:</b> ✨ make title bar search editable and hide in-app search bar on desktop</summary>

  > Replaces the title bar search button with an editable TextFieldState-backed search field (with Modifier.noWindowDrag() so presses focus instead of dragging the window). GlobalSearch and GameListView bind their query, placeholder, and filter actions directly to the title bar on desktop and hide their in-app GameListSearchBar.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/cf272411c967ff168fac035bf2b7849ce6de15f7"><code>cf27241</code></a> <b>reviews:</b> ✨ weigh the sections of a detailed review</summary>

  > Each section carries a weight (0–100) in rating_details and the overall
  > rating is their weighted mean. Settings → Reviews sets the default weight
  > of each predefined section and whether new reviews weigh every section
  > the same; each review can switch that too. Sections saved without a
  > weight keep counting the same, so existing ratings do not change.
  >
  > Needs the backend to accept rating_details.*.weight.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/9c220191faa5a5f03d37bba10f8eb8d01473949d"><code>9c22019</code></a> <b>desktop:</b> 🐛 name the app Gamerlogue in the Start menu and shortcuts</summary>

  > Without appName, Nucleus falls back to packageName (it.maicol07.gamerlogue) for the product name.

  </details>
- [`55872e0`](https://github.com/gamerlogue/app/commit/55872e00bc401e31f83c0ef4f6caad3031bff234) **search:** 🐛 clip the search button's hover indication to the bar shape
- [`5a9b535`](https://github.com/gamerlogue/app/commit/5a9b53533ea281a2bcb9f479ff004fc31504e23f) **settings:** 🐛 hide account group and logout when signed out
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0742fc24053dd3648fffff236d3573666c309dec"><code>0742fc2</code></a> <b>import:</b> 🐛 show the matching progress while the first lookups run</summary>

  > The bar sat at 0% during the store-id lookups and stayed flat under 10%,
  > so the matching looked stuck: it is indeterminate until the first rows
  > resolve, then keeps its wave at any progress.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/206733b70730fcd071352e84e2470a6975215917"><code>206733b</code></a> <b>game:</b> 🐛 crop the banner instead of stretching it</summary>

  > The detail banner fills the width at a fixed height, so FillBounds distorted
  > the artwork on wide windows.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/67064936b8441f7d3e1f1ab0613633104f53fe5e"><code>6706493</code></a> <b>ui:</b> 🐛 decode remote images whole and sample them smoothly</summary>

  > Sketch's default resize decodes fewer pixels than the view, so cropped
  > banners and zoomed images were drawn upscaled and jagged; Skia's bilinear
  > sampling also aliased large downscales on desktop. Decode at the source size
  > and draw with FilterQuality.High.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b723b4441ee4049657472c4ba9a865ac2fff92e8"><code>b723b44</code></a> <b>game:</b> 🐛 load 1080p artwork in the fullscreen viewer</summary>

  > Zooming enlarges the decoded bitmap, so the viewer starts from IGDB's largest
  > size instead of the 1280px screenshot one.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4cc0f9a223563b34704bad3b2806733aa10f915d"><code>4cc0f9a</code></a> <b>desktop:</b> 🐛 tell ZoomImage which thread runs the UI</summary>

  > Like Sketch, ZoomImage takes the AWT event thread for the UI one; under
  > Nucleus it is not, and measuring a zoomable image threw "This method must be
  > executed in the UI thread".

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9b5454247d9bf9feca9f8cde5d1221f0ddbe6b1d"><code>9b54542</code></a> <b>ui:</b> 🐛 keep the link group&#x27;s overflow in step with lookahead</summary>

  > ButtonGroup measures its overflow indicator only in the pass that overflows.
  > While a pane animates its bounds the approach pass alone overflowed and placed
  > an indicator never measured in lookahead, crashing. Cap the approach width at
  > the lookahead one so both passes show the same items.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/bf5c6fbd4ee1631b651f9ba0dc9cf8f00ddc4901"><code>bf5c6fb</code></a> <b>sync:</b> 🐛 wait for Cloudflare challenges before running WebView scripts</summary>

  > Cloudflare serves its challenge at the target URL itself, so Stash's URL-based login check completed early and injected the profile/games script into the challenge page. Once Cloudflare cleared and reloaded the page, the script context was destroyed and the step hung waiting for a bridge reply.
  >
  > Wait for the page load and any anti-bot challenge to clear in both awaitLogin and runStep (keeping the WebView expanded and interactive during challenges), reuse the loaded profile page in StashConnector, and bound UnattendedSession's initial page load under LOGIN_WAIT.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/62639d4da20c133fd581bf877fb8b3e66ae822ce"><code>62639d4</code></a> <b>desktop:</b> 🐛 use menu-only Tray to avoid Nucleus standalone popup freeze</summary>

  > TrayApp mounts a TaoStandalonePopupHost whose StandaloneFramePump.schedule() runs renderNow() synchronously inline when GlobalSnapshotManager dispatches during the main window's drawFrame/measureAndLayout, freezing the UI loop (https://github.com/NucleusFramework/Nucleus/issues/1097). Switch SyncTray to menu-only Tray until fixed upstream.

  </details>
- [`fd45b03`](https://github.com/gamerlogue/app/commit/fd45b0351556af14c4d7758a20198d3fe68fa8a3) 🐛 return early in rememberPlatforms when ids is empty
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e4654de331bf56dde3d90595dbb17cb3f4358878"><code>e4654de</code></a> <b>android:</b> 🐛 ignore ZoneRulesProvider missing from the Android SDK</summary>

  > kotlinx-datetime 0.9.0 references it in TimeZone.toString(), which made R8
  > fail on the release builds.

  </details>

### ⚡ Performance Improvements

- <details><summary><a href="https://github.com/gamerlogue/app/commit/0102b7ccadbbca6eb91827a1c1ccf59bd8cf080e"><code>0102b7c</code></a> <b>ui:</b> ⚡ use FilterQuality.Medium for remote images</summary>

  > FilterQuality.High uses Skia's 16-tap bicubic resampler without mipmaps, causing heavy per-frame cost when zooming or scrolling 1080p images on desktop. FilterQuality.Medium provides mipmapped bilinear downscaling at a fraction of the cost.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d9c87336e8dc8f09a5c0d0e0bcd17bb023a1f470"><code>d9c8733</code></a> <b>viewer:</b> ⚡ optimize fullscreen gallery zoom and switching on large windows</summary>

  > - Render FullscreenImageViewer via an in-window FullscreenOverlayHost to avoid a second fullscreen transparent DComp popup surface on Nucleus Windows (falling back to Dialog when no host is provided)
  > - Preload adjacent pages (beyondViewportPageCount = 1) and remove the bidirectional pager/carousel sync fight, syncing the carousel on settledPage
  > - Defer thumbnail scale/alpha reads to graphicsLayer, isolate ThumbnailItem recomposition, hoist the bottom scrim Brush, and cap the thumbnail strip to readableWidth()
  > - Load viewer thumbnails at COVER_BIG / SCREENSHOT_MEDIUM instead of 1080p / SCREENSHOT_HUGE

  </details>

### 💄 UI & Style

- <details><summary><a href="https://github.com/gamerlogue/app/commit/773201eda9c87bc60de45e986c3304ba853a9e23"><code>773201e</code></a> 🎨 fix detekt violations in ConnectedButtonGroup and ServiceWebView</summary>

  > Move the ConnectedActionButtonGroup KDoc back onto its function and
  > extract the shared page-settled check in awaitLoginLoop.

  </details>

### ♻️ Code Refactoring

- <details><summary><a href="https://github.com/gamerlogue/app/commit/fd3d9ffede12da0f8247ea6951394923d53a73ff"><code>fd3d9ff</code></a> <b>settings:</b> ♻️ extract the appearance and review settings rows</summary>

  > AppearanceSettings and ReviewSettings bind their rows to AppPreferences
  > themselves, so another screen can show the same controls.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1902a4b660cc6c4213e0c7e1cf787ab219691688"><code>1902a4b</code></a> <b>navigation:</b> ♻️ place the leaving entry instead of skipping it</summary>

  > The decorator used to leave a faded-out entry unplaced to take it out of hit testing. Inside the
  > shared-transition lookahead scope a conditionally placed child makes the lookahead and approach
  > passes disagree, and the old crash stack ("Place was called on a node which was placed already")
  > ran straight through that place call. Consuming pointer events for the whole exit, which it
  > already did, blocks the taps on its own.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/908d7a22dbd79a7cdf8166e36ea56861b79450a0"><code>908d7a2</code></a> <b>settings:</b> ♻️ move review settings to their own screen</summary>

  > Rating scale and review type have little to do with appearance: they now
  > live under Settings → Reviews, which the onboarding keeps reusing.

  </details>

### 📝 Docs changes

- [`f2224c6`](https://github.com/gamerlogue/app/commit/f2224c6003b0d163e9696cfccd6f67ab056986aa) 📝 note the large-window layout conventions
- [`824864c`](https://github.com/gamerlogue/app/commit/824864c865697f0937d80a2c3261ad850c5dbaaa) 📝 refresh README with banner, features, and screenshots
- [`dc7fa70`](https://github.com/gamerlogue/app/commit/dc7fa7073dc353ab61a8874a7a2bc70ce703abef) 📝 note the two width caps for large windows
- [`e1e1fb9`](https://github.com/gamerlogue/app/commit/e1e1fb9732f6bda34cc465be3c0ffd500f5e6daf) 📝 note the game detail's two columns
- [`689e30f`](https://github.com/gamerlogue/app/commit/689e30f9c0e1998cbaec63a9500ebc038d6db56b) 📝 note the content width setting

### ✅ Tests

- <details><summary><a href="https://github.com/gamerlogue/app/commit/ba0694cc4bdf8e45f47f5ea9336454bf0db01719"><code>ba0694c</code></a> <b>desktop:</b> ✅ add desktop deep link and Nucleus updater tests</summary>

  > Covers custom-scheme and App Link parsing plus NucleusUpdater verification against a local UpdateFeedServer (byte-identical download, up-to-date check, SHA-512 corruption rejection).

  </details>
- [`703d13a`](https://github.com/gamerlogue/app/commit/703d13ae421c12fd9afd22933fbe18e17d3b9dba) ✅ wrap SyncSettings in WithTestKoin

### 👷 Building scripts changes

- [`666569c`](https://github.com/gamerlogue/app/commit/666569cb5674a959c4987084cdcaab51ce429bb7) 📦 update wasm yarn lock for kotlinx-datetime 0.9.0
- [`15f7b83`](https://github.com/gamerlogue/app/commit/15f7b831bccc49442338b76367a4d53461feef17) 📦 update js yarn lock for kotlinx-datetime 0.9.0
- <details><summary><a href="https://github.com/gamerlogue/app/commit/92d2b6a0db934f715674071a5cf8a6b7aa93ce17"><code>92d2b6a</code></a> <b>deps:</b> Bump gradle-wrapper</summary>

  > Bumps the gradle group with 1 update in the / directory: [gradle-wrapper](https://github.com/gradle/gradle).
  >
  >
  > Updates `gradle-wrapper` from 9.9.3 to 9.9.4
  > - [Release notes](https://github.com/gradle/gradle/releases)
  > - [Commits](https://github.com/gradle/gradle/compare/v9.9.3...v9.9.4)
  >
  > ---
  > updated-dependencies:
  > - dependency-name: gradle-wrapper
  >   dependency-version: 9.9.4
  >   dependency-type: direct:production
  >   update-type: version-update:semver-patch
  >   dependency-group: gradle
  > ...

  </details>

### Other changes

- [`d030561`](https://github.com/gamerlogue/app/commit/d030561194c70b45ec83096f5d0263832e73ce8c) **deps:** ⬆️ update dependencies and migrate kotlinx-datetime 0.9.0 APIs

### 🔀 Pull Requests

- [`498cf3b`](https://github.com/gamerlogue/app/commit/498cf3b46d18fd44819c7fc2ffaa1551da9d3487) Merge pull request #40 from gamerlogue/release/next
- [`e148307`](https://github.com/gamerlogue/app/commit/e148307b66453e72e9a986c3bc01c40e45da873e) Merge pull request #42 from gamerlogue/dependabot/gradle/gradle-53e625b5e3
- [`5550f06`](https://github.com/gamerlogue/app/commit/5550f069657c8bd4d77180766701ab69008fe06a) Merge pull request #43 from gamerlogue/release/next

<a name="0.11.0"></a>
## [0.11.0](https://github.com/gamerlogue/app/compare/0.10.0...0.11.0)

> Released on December 16, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/6c4663444f0ae647eb5a431df2c24b45dfeec4c6"><code>6c46634</code></a> ✨ show what&#x27;s new on the first launch after an update</summary>

  > The release notes were only reachable from Settings, so an update landed
  > without saying what had changed. The first launch on a newer version now
  > shows the notes of every release published since the last one seen, each
  > under its version, and stores the running version once they are shown.
  > A first install only stores its version, and a failed fetch is retried on
  > the next launch.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/80345fd59d90e5d2eeb15cffcb003fa96bfcb75d"><code>80345fd</code></a> <b>profile:</b> ✨ add Gamerlogue Wrapped, a year in review</summary>

  > A pager of story cards over the new wrapped endpoint: hours and games of
  > the year, the most played, the busiest month, the completions, the best
  > rated, the platforms and a closing tile board, each page skipped when the
  > year has nothing to tell.
  >
  > It opens from the statistics tab of a year, and a snackbar offers it once
  > per year in December and January.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f3c5cb52cf29d82c0c7e98b16d908a27ea3f9e09"><code>f3c5cb5</code></a> <b>lists:</b> ✨ let a personal list become a tier list</summary>

  > A switch in the list dialog turns any list into a tier list, starting from
  > S to D, with renameable tiers whose colors follow their rank. The detail
  > screen draws a header per tier and places the games under it: dragging a
  > game past a header moves it to that tier, and the move buttons that stand
  > in for the drag do the same.
  >
  > The order and the tiers are saved in one reorder call.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/de1e9c095a891779f58678846c93c54ad67420f1"><code>de1e9c0</code></a> <b>backup:</b> ✨ export and restore settings and sync state</summary>

  > Settings → Backup writes the chosen sections (settings, sync state) as one
  > JSON file, optionally encrypted with AES-256-GCM under a PBKDF2-SHA256 key
  > (cryptography-kotlin); the header stays in clear so the import can offer the
  > sections before asking for the password. A restore decodes everything first,
  > so a damaged backup changes nothing.
  >
  > Settings carry no type on the wire: the export tries the typed getters and
  > the restore infers the type from the value, since the desktop and the web
  > store every value as a string. Only the app's own key families are exported
  > and sessions are left out (a service marked connected without its cookies is
  > signed out anyway).

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5d05e36b60d101f84d41715650f2de1d17964205"><code>5d05e36</code></a> <b>backup:</b> ✨ back up the account&#x27;s library and lists</summary>

  > The two account sections are read through the API and restored by replaying
  > ordinary calls, since the backend has no import endpoint: library entries are
  > upserted by game id under one batch id, so the restore lands as a single
  > library_imported activity; lists are recreated beside the ones already there,
  > a taken name getting a numbered suffix.
  >
  > They are offered only to a signed-in user and start unticked: each export
  > reads the whole library. Restoring the library overwrites the games it holds,
  > which the dialog says before it runs.
  >
  > The entry mapping is pure so it can be tested without a backend; reading an
  > attribute goes through orDefault, since a non-null one without a getter
  > default throws when the server leaves it out.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2b6add1ed5d8eb7941ce4ae01c8a22a014b32d9e"><code>2b6add1</code></a> <b>backup:</b> ✨ take the backup on its own into a folder</summary>

  > The folder the user picks is kept as a FileKit bookmark rather than a path,
  > so the permission survives a restart; pick one a cloud client syncs and the
  > backup reaches the cloud without this app knowing any provider. The browser
  > has no lasting handle on a folder, so the whole section is hidden there.
  >
  > Every folder operation FileKit offers lives in its nonWebMain, so only a
  > small expect/actual crosses over and the policy stays pure and tested: just
  > the app's own file names are ever deleted, and their timestamp sorts by age,
  > which is what keeps the newest ten.
  >
  > The interval and the sections are stored once and shared with the manual
  > export. Android plans the runs with WorkManager so they also happen with the
  > app closed; elsewhere the app's own loop is the only timer, and it catches up
  > a run that was missed. Unattended runs are not encrypted: a password would
  > have to be stored to be used without asking, so a failure is recorded for the
  > settings to show instead of raised over whatever the user is doing.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f620e2cfb1f87728d44c71b452afb6ea7155be7b"><code>f620e2c</code></a> <b>backup:</b> ✨ encrypt every backup and regroup its settings</summary>

  > The password now lives in the OS credential store — the Android Keystore
  > wraps it and only the ciphertext sits in a private preferences file, the
  > desktop hands it to the keyring like the session token — so an unattended run
  > can use it without asking. It is never a settings value: in the clear beside
  > the backups it protects it would protect nothing, so where there is no store
  > it lasts for the session only and the screen says as much.
  >
  > One password and one set of sections now serve both the manual export and the
  > automatic run, which is what the screen is arranged around: what a backup
  > holds, encryption, the automatic backup, export and import. The two changes
  > share the same files and the same reason, so they ride in one commit.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/54e358124e7b9c63d057c64748c480281ad586c1"><code>54e3581</code></a> <b>desktop:</b> ✨ ship Windows as NSIS with differential in-app updates</summary>

  > Windows now gets an NSIS installer (assisted, per user, folder of the user's choice) instead of the MSI
  > and jpackage's exe. Its update goes through Nucleus's updater: it reads the release's latest.yml,
  > downloads only the blocks that changed (the NSIS build is the only one with a block map) and installs
  > silently, then reopens the app. The release notes still come from the GitHub check. CI attaches the
  > installer, its block map and latest.yml.
  >
  > This is a clean break: NSIS doesn't replace the MSI install, so an MSI install stops seeing updates
  > and has to be reinstalled.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b773d52f439c40c399c6f3bbb17da7b7c1815ca0"><code>b773d52</code></a> <b>game:</b> ✨ quick look sheet on long press and context menu on right click of a cover</summary>

  > Every GameCoverCard (Discover, game lists, calendar, related games) opens a
  > bottom sheet with the game's summary, metadata and library actions on long
  > press, and a context menu with the same actions on a secondary click.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3ea1f65e72c9f0b35b0e66602bb1e0bc1a9b771b"><code>3ea1f65</code></a> <b>list:</b> ✨ badge game list covers with your library data and the sort value</summary>

  > Outside the library, the covers of a game list show the signed-in user's
  > rating and play time, fetched per page through filter[game_id] as an
  > indexed array, plus the value the list is ordered by.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/432303d46033622f48fc454dcc4c42db4ff2e4fc"><code>432303d</code></a> <b>library:</b> ✨ mark your own rating on covers with a heart</summary>

  > Cover badges take an optional icon, so your rating no longer shares the
  > star with IGDB's next to it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a21780ef2212b377ee2890e0f33ed1d25dac10c0"><code>a21780e</code></a> <b>game:</b> ✨ show the awards a game won and was nominated for</summary>

  > igdbclient 0.10.0 adds IGDB's award endpoints, so the detail query can ask
  > for `award_entries` along with everything else it already reads in one go.
  >
  > The section groups them by the ceremony's event, newest first, and keeps the
  > wins apart from the nominations: a nomination and a win read very differently
  > and a single list would flatten them.
  >
  > The bump is binary-incompatible for callers of `Event`/`Game` constructors and
  > `copy`, which only means recompiling; the project is already on the Kotlin and
  > Ktor versions it asks for.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0b6391447d2a604af63a5362391184710a2ba2d8"><code>0b63914</code></a> <b>game:</b> ✨ show which subscriptions include a game</summary>

  > Game Pass and PlayStation Plus tiers, plus Ubisoft+ and EA Play on PC, read
  > from the backend's `games/{id}/subscriptions` for the region `LocalLocale`
  > reports. None of those catalogues sends CORS headers — the Game Pass lists
  > send none at all and the PlayStation Store answers 403 to any foreign origin —
  > so the server reads them and the app only asks the server.
  >
  > Services and tiers are kept as the ids the server sends and looked up in a map
  > the app owns: one it doesn't know is skipped rather than drawn raw, so the
  > backend can add services without an app release.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b0842365d40b96ccc968e4f2caae0b29fa8d3381"><code>b084236</code></a> <b>sync:</b> ✨ sync store libraries automatically, read-only</summary>

  > Store libraries could only be imported by hand. Now every service but the
  > review-only ones gets the library toggle: the first run is the reviewed
  > import, which records what the user saw; later runs import as owned only
  > the confident matches that weren't there before. A game removed here isn't
  > added back, one gone from the store is kept, and name guesses wait in the
  > queue to confirm.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/dd45822c217a32eb801829526f8a218e6b0ecc18"><code>dd45822</code></a> <b>library:</b> ✨ start imported games with play time as playing</summary>

  > A new game the store reports play time for (Steam, today) is added as
  > playing instead of backlog, by the import and by the store sync. Games
  > already in the library keep their status.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/020c7e2cff1eed074406cefd5ebef8744d21653f"><code>020c7e2</code></a> <b>steam:</b> ✨ sync reviews again, without a WebAPI token</summary>

  > The review read and write relied on the WebAPI token Steam no longer
  > gives web pages. Reviews are now read from the community's list (id,
  > thumb and text), updated there with only the text and the thumb so their
  > visibility and language stay, and created on the store, the only side
  > that can: the two origins can't call each other. A connector can now give
  > new reviews their own step (reviewCreate).

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/69b20d8397aeb0356f6a9998b1ef264058e0adb9"><code>69b20d8</code></a> <b>ci:</b> 🐛 attach the web app and the debug symbols to the release</summary>

  > download-artifact extracts a pattern matching a single artifact into `path` itself, so the
  > bundles/<name> folders never existed and both zips were skipped silently.

  </details>
- [`ece57a9`](https://github.com/gamerlogue/app/commit/ece57a98175f0800b0dc90ae0dc3eee8ff3cfe68) **game:** 🐛 show a loading indicator while HowLongToBeat's times load
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0d419fcb284eab5b68918a185f6939cc2e961739"><code>0d419fc</code></a> <b>ci:</b> 🐛 deploy .well-known&#x2F;assetlinks.json to GitHub Pages</summary>

  > upload-pages-artifact excludes dot-directories by default, so the App Links
  > verification file never reached the site and returned 404.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/bcccf4ed0578d054fbcedf7a08bc1316c72f5781"><code>bcccf4e</code></a> <b>web:</b> 🐛 add the Play App Signing key to assetlinks.json</summary>

  > Store installs are signed by Google with the app signing key, so App Links
  > could not verify against the upload key alone.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/301c84e538e4fb3e4c93f0e09b6628e088fd4ef5"><code>301c84e</code></a> <b>backup:</b> 🐛 keep retention off the exports saved by hand</summary>

  > A manual export written into the destination folder was named like an
  > automatic backup, so it counted towards the ten kept and the oldest of them
  > could be deleted — a file the user chose to save there. Automatic backups now
  > carry their own marker in the name and retention goes by that alone.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/30d5a9bf6e1836f03bf55105eef0813ee70df1ea"><code>30d5a9b</code></a> <b>backup:</b> 🐛 fit the automatic backup settings on a phone</summary>

  > The intervals read as words, which a button group has no room for on a
  > phone, so the row now shows the current one and opens the settings' own
  > single-choice dialog. The screen also ends flush against the navigation
  > bar: the scrolling column had side padding but no bottom.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4e2da649d73d2b29ae1a861454cdfef1968a408f"><code>4e2da64</code></a> <b>settings:</b> 🐛 keep the scrolling settings off the navigation bar</summary>

  > Both columns had side padding but no bottom, so the last group ended flush
  > against the bar. Same defect the backup screen had.

  </details>
- [`cc5f688`](https://github.com/gamerlogue/app/commit/cc5f6889cf834f655ae13b811aeee2d698a37d56) **updates:** 🐛 skip the What's New dialog on local and dev builds
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9e6ac04f93a3e797288fbd7e4fcc9ef941fc3d78"><code>9e6ac04</code></a> <b>sync:</b> 🐛 run a step&#x27;s script on the page it navigated to</summary>

  > loadUrl only starts the navigation, so isLoading could still describe the
  > page being left and turn false when that one finished: the step's script
  > then ran on the old page. PSN read the store page instead of its JSON
  > endpoint and found no session. Wait for the URL to change first, then for
  > the load to end.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/32f7d9d24e0c012cd4e95a420ffaff835952a211"><code>32f7d9d</code></a> <b>ubisoft:</b> 🐛 read the session from the Connect SDK page</summary>

  > connect.ubisoft.com/ now redirects to the marketing page on
  > www.ubisoft.com, whose origin holds no session, so the read found none
  > and imported 0 games. The SDK frame the account site embeds (sdk.html)
  > still serves the Connect origin and keeps the ticket in localStorage.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b748886ab7fdec96bbd669119b8724943d407fb4"><code>b748886</code></a> <b>sync:</b> 🐛 retry the 403 Cloudflare answers right after a navigation</summary>

  > Behind Cloudflare (Stash) the first fetches after a page load get a 403
  > until the clearance the load is obtaining lands, which failed the whole
  > read. Retry a fetched document up to three times, two seconds apart.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/01a069d8e18359209cbb011f83ed0ec1539fa07f"><code>01a069d</code></a> <b>steam:</b> 🐛 read owned games and the wishlist without a WebAPI token</summary>

  > Since 2026-12 no Steam web page hands out a WebAPI token, so both reads
  > came back empty. Owned games (with play time) now come from the react-query
  > state the community games page server-renders, read from a fresh copy of
  > the page since hydration drops it from the DOM. The wishlist comes from the
  > store's dynamicstore/userdata, with names from the token-less GetItems.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7769c1c919d1aa25c1492e85be98309503cde2f1"><code>7769c1c</code></a> <b>game:</b> 🐛 name the game in the add button&#x27;s label, and say edit once it is in the library</summary>

  > The toolbar's add button read library__add_to_library without its argument, so screen readers
  > announced "Add %1$s to Library". It now names the game, and reads "Edit in library" for a game
  > the library already holds, as the context menu does.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6dac532ec5c70aae8a9cc1695a508694b9ff1a4f"><code>6dac532</code></a> <b>a11y:</b> ♿ let the label toggle its switch or checkbox</summary>

  > SwitchRow (list form, profile privacy) and the restore dialog's sections set the label beside an
  > unlabeled control: tapping the text did nothing and a screen reader read a bare "switch". The whole
  > row is now the toggleable, with the switch's or checkbox's role, so the label names it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5e4e824d0e40a063fdffab78e8ecfb9f04dc57a3"><code>5e4e824</code></a> <b>backup:</b> 🐛 confirm the backup password with OK, not Restore</summary>

  > The dialog that sets or changes the encryption password borrowed the restore dialog's button label.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fc6ecf1618ed12e18c7d1075910be4aa0090af35"><code>fc6ecf1</code></a> <b>ui:</b> 🐛 ask for more only once the list has items</summary>

  > Before the first layout an empty list counted as near its end, so every screen asked for a page on its first frame, racing the screen's own first load (the user search's refresh, for one). The first page is the screen's to load.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/894f88acc052a5a9ade6e95f1ca8de02d82d6bc3"><code>894f88a</code></a> <b>settings:</b> 🐛 close the choice dialog without choosing, and offer Clear only where it means something</summary>

  > Dismissing the dialog picked the current value again, and Clear on the backup interval just closed it. A pick, a clear and a dismissal are now separate callbacks: the interval offers Cancel, the language keeps Clear to follow the system.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d505dd1a36eef84fac39a7f52711e87c463c2727"><code>d505dd1</code></a> <b>desktop:</b> 🐛 find the installed app without jpackage&#x27;s launcher property</summary>

  > The updater took the launcher from `jpackage.app-path`, which only jpackage's launcher sets: a native image has none,
  > so updates were silently off there. Nucleus's executable type, read from the marker the installer writes next to the
  > executable, tells an installed build from a Gradle run on both, and the process's own command is the executable.

  </details>

### 💄 UI & Style

- [`38aa190`](https://github.com/gamerlogue/app/commit/38aa190f8ecd9e6ca7c5d52779cdac255bce6f32) **backup:** 💄 use filled fields for the passwords
- <details><summary><a href="https://github.com/gamerlogue/app/commit/84ea81d613fe7ad474b8e43772933829acf104c2"><code>84ea81d</code></a> <b>sync:</b> 🎨 keep comments off the annotations</summary>

  > detekt's AnnotationSpacing: the comments move above the annotations or into the KDoc.

  </details>

### ♻️ Code Refactoring

- <details><summary><a href="https://github.com/gamerlogue/app/commit/2a78e0d2a1095c964188895a3ec7929dfe0f3441"><code>2a78e0d</code></a> <b>sync:</b> ♻️ let SyncStorage list its open documents</summary>

  > The backup reads and replaces the sync state documents, which only their
  > owners know about. SyncStorage becomes an abstract class keeping a registry
  > of what each owner opened, exposed as SyncDocument (read and replacement as
  > JSON); a replacement decodes up front so a restore can check every document
  > before writing any.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1a9458a53c4b4c241506189b57463618e1fa8f25"><code>1a9458a</code></a> <b>desktop:</b> ♻️ run the desktop app on Nucleus windows and the system WebView</summary>

  > The app starts with nucleusApplication: Tao native windows instead of AWT, Nucleus's tray and native
  > notifications, and a second launch brings back the window hidden in the tray. AWT windows and
  > SwingPanel don't work there, so the service WebView sits behind ServiceBrowser with a host per
  > platform: Android keeps compose-webview, the desktop uses nucleus.webview on the system engine
  > (WebView2, WKWebView, WebKitGTK) through a GlBridge shim, and the web, where service sync is off,
  > has none. compose-webview becomes an Android-only dependency, so JCEF leaves the desktop and the CEF
  > bridge polyfill goes away.
  >
  > Store cookies go through serviceCookies/clearServiceCookies, which now read the real cookies on the
  > desktop too. Background syncs run in a hidden Nucleus window, and Sketch is told the UI thread is the
  > one running nucleusApplication, or it would load no image.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/60abffa56f7ef18743f7a8f74f201d6aa207e68d"><code>60abffa</code></a> <b>game:</b> ♻️ extract the library actions and toolbar buttons from the detail screen</summary>

  > The status toggles, the entry editor, the lists sheet and the removal
  > confirmation move into GameLibraryActions/GameLibrarySheets, and the
  > toolbar's buttons and their enabled/label rules become reusable, so other
  > surfaces can offer the same library actions.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/aa2707e6bb7d91fb47254692b429e6b4f640dff8"><code>aa2707e</code></a> <b>ui:</b> ♻️ open the composables the UI tests drive, and lift the context menu&#x27;s items out</summary>

  > private to internal for the library sheet's status selector, completion chips and actions, the backup
  > encryption rows and dialogs, the service sync progress, report and summary, the notification row, the
  > linked service row and the quick look content. The context menu's items move to GameContextMenuItems,
  > which takes the state and callbacks the way QuickLookContent does, so they render without the view model.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/72d8a8ad679d103cbde1b1d1b088b7304daa0c37"><code>72d8a8a</code></a> <b>comments:</b> ♻️ confirm edits and deletions with the shared ConfirmDialog</summary>

  > The comments package had its own copy of the dialog, without an icon. The shared one adds it, and colors the delete button as an error like every other deletion.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8b955e07d04643a3d17fcb795fb1baa3a912e6a8"><code>8b955e0</code></a> <b>settings:</b> ♻️ hand the linked services list its ViewModel</summary>

  > The view resolves it from Koin and shows the unsupported message itself, so the list can be driven by a ViewModel built in a test.

  </details>

### 📝 Docs changes

- [`c1e1b0b`](https://github.com/gamerlogue/app/commit/c1e1b0b439c78a5a5c747d5b4adb6c75dadbfe5d) 📝 describe the Nucleus desktop stack in AGENTS.md

### ✅ Tests

- <details><summary><a href="https://github.com/gamerlogue/app/commit/104e47c9b89a05a54a80f10cef42c155ea89ec2e"><code>104e47c</code></a> <b>ui:</b> ✅ run Compose UI tests on the JVM for the shared components and screens</summary>

  > runComposeUiTest (v2) on the desktop Skiko renderer, inside :sharedUI:jvmTest: no emulator or browser.
  > UiTestStrings resolves the rendered texts, since the test JVM uses the machine's locale; WithTestKoin
  > gives the components that koinInject an isolated graph with AppPreferences on a Preferences node
  > (MapSettings' listener list races when AppPreferences registers its flows).

  </details>
- [`1b979a7`](https://github.com/gamerlogue/app/commit/1b979a779114b25e4427bf05ae4973cef360ef88) **navigation:** ✅ pin that back keeps the root and only top-level keys become roots
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ba47dd2dca7ec68d2bac238edc64c72474843044"><code>ba47dd2</code></a> <b>ui:</b> ✅ cover the quick look, the context menu, the backup dialogs, the sync report and the service rows</summary>

  > Also the library sheet's status rules (an unreleased game only goes to the backlog, an existing status
  > stays selectable) and how each notification type is worded.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5157ba646ddbf9c2c187c60b4d198bed5ce868cc"><code>5157ba6</code></a> <b>settings:</b> ✅ cover the linked services list&#x27;s connect, handle and disconnect wiring</summary>

  > On the real ViewModel and every real connector, with HTTP, IGDB and background syncs that fail if reached. The trackers' logos are drawn as in a preview: Sketch would start their requests only on Swing's event thread.

  </details>

### 👷 Building scripts changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/9834451911c72b45706e4387e10b9d21fa48fdfc"><code>9834451</code></a> <b>desktop:</b> 🔧 package the desktop app with the Nucleus Gradle plugin</summary>

  > The nucleus.application block takes the place of compose.desktop, with the same settings, so the
  > existing run and package tasks keep working before the app itself moves to Nucleus.

  </details>
- [`9f68bdf`](https://github.com/gamerlogue/app/commit/9f68bdf0c25ffb23f6efcdcfef996948c1dcd6ed) **desktop:** 📦 give the .deb the homepage and maintainer electron-builder asks for
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a2a4f3bb0d213c9946aed1b50e06c20d080f300d"><code>a2a4f3b</code></a> <b>shared:</b> 🔧 expose Navigation 3&#x27;s runtime to the apps</summary>

  > App() takes a NavKey, so desktopApp compiled it without the type (MISSING_DEPENDENCY_CLASS_IN_PARAMETER_WITH_DEFAULT_VALUE).

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2c11cb81f069ba8c80af06d01579c34074cf2279"><code>2c11cb8</code></a> <b>desktop:</b> 📦 ship the desktop app as a GraalVM native image</summary>

  > The installers now carry a native image instead of a JVM: on Windows the window shows in 0.8 s instead of ~3.4 s, the
  > app idles at ~200 MB of working set instead of ~385 MB, and the NSIS installer drops from 105 to 59 MB, still with the
  > update feed and block map.
  >
  > The metadata the plugin can't infer was recorded with the tracing agent over a full session (login, backup, service
  > WebView and sync, tray, update check); the JNA proxies of java-keyring's Windows backend were added by hand, as the
  > agent misses them. Signed dependency jars are copied without their signatures: Nucleus merges the jars for
  > native-image but keeps the signature files, which then no longer match and make native-image refuse the jar. CI builds
  > the packageGraalvm* tasks, with the C toolchain native-image links with on Linux.
  >
  > macOS and Linux are built but not yet tried at runtime.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/96f25ff81c2dc5085a4edd62ec06af6f5d24f7db"><code>96f25ff</code></a> <b>gradle:</b> 👷 resolve Maven Central artifacts through Google&#x27;s mirror</summary>

  > Maven Central rate-limits shared CI egress IPs, so the Android and web builds
  > failed with HTTP 429 on the plugin classpath (org.ow2.asm:asm). Google's mirror
  > comes first; Maven Central stays as the fallback.

  </details>

### Other changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/607138f3064a106f933a73604b87d93581b91ad5"><code>607138f</code></a> <b>deps:</b> 🔧 update detekt and detektComposeRules versions</summary>

  > - Upgraded detekt to version 2.0.0-alpha.8
  > - Upgraded detektComposeRules to version 0.7.0

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4f003a8a9febd6e32c8ccb76b2c2e34f050882b4"><code>4f003a8</code></a> <b>detekt:</b> 🚨 ignore Kotlin 2.5&#x27;s CAN_BE_VAL false positives</summary>

  > The compiler reports it for vars reassigned in place or written from lambdas; the IDE inspection still flags the real ones.

  </details>

### 🔀 Pull Requests

- [`8c80b38`](https://github.com/gamerlogue/app/commit/8c80b38b0a37b53776cb1eeb3af883bd5a004424) Merge pull request #39 from gamerlogue/release/next

<a name="0.10.0"></a>
## [0.10.0](https://github.com/gamerlogue/app/compare/0.9.0...0.10.0)

> Released on December 08, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/659f24f209f8cefb5e47edf8f05459dea69ab1df"><code>659f24f</code></a> <b>game:</b> 💄 put the time-to-beat source toggle in the header, with logos</summary>

  > The IGDB/HowLongToBeat toggle sat on its own row and read as a page filter:
  > it now trails the section title, wrapping below it when both don't fit,
  > and each button shows its source's logo. HowLongToBeat is shortened to
  > HLTB so the toggle fits next to the title on a phone.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ddfcbf0ac1c387c13adbd4308650cdef3258f7c7"><code>ddfcbf0</code></a> <b>game:</b> ✨ remember the chosen time-to-beat source</summary>

  > The toggle reset to IGDB on every game page; the last pick is now stored
  > and shown first, falling back to the other source when a game lacks its
  > times without changing the stored choice.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/53759653463aaf55eee578b6299f6d989e4e54da"><code>5375965</code></a> <b>import:</b> ✨ show save progress and keep the screen on while importing</summary>

  > Confirming an import saved hundreds of games behind a spinner in the button,
  > with the screen free to turn off and back navigation silently cancelling it.
  > The save loops now report progress, shown as "Saved N of M" over a full-screen
  > indicator that keeps the screen on, and leaving mid-save asks first, from the
  > top bar too.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8e8113991e3fbd9c7bc0a4c6e76433e9a8bcfc19"><code>8e81139</code></a> <b>sync:</b> ✨ import the Stash library in the background</summary>

  > Stash has no write surface, so its library could only be imported by hand.
  > A tracker without a status write now syncs its library one way: the row
  > becomes an "Import library" toggle, the first run is the reviewed preview,
  > and later runs pull only what changed on the tracker. Changes made in
  > Gamerlogue stay put; keeping Gamerlogue's side of a conflict records it so
  > it isn't asked again. Paused games are left alone, as Stash has no such
  > status.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/66dc3e2c18d92277aecb237c08e24d54503166dd"><code>66dc3e2</code></a> <b>library:</b> ✨ store the played time in minutes</summary>

  > Services report play time in minutes, and whole hours lost what they
  > imported. played_time is now stored in minutes; the app still shows and
  > filters whole hours, and an entry edited without touching its time keeps
  > its exact minutes.
  >
  > The server still holds the hours saved before: they need a one-off ×60
  > migration there (see docs/CONTRACTS.md) before this ships.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/983d6ed2b6efc4d9c428d2b2805db1f2d41aae45"><code>983d6ed</code></a> <b>sync:</b> ✨ import play time, platforms and dates from linked services</summary>

  > Service refs can now carry play time, completion level, platforms and
  > start/finish days. Imports and syncs copy them in one save per entry:
  > the play time when the service's is higher, the rest only where
  > Gamerlogue has none, so nothing set here is replaced. Platform names are
  > matched against the game's own IGDB platforms; an ambiguous name is
  > dropped.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/53b585227d468ef308ce5a383ec8c96837fef4aa"><code>53b5852</code></a> <b>sync:</b> ✨ sync the completion level with trackers</summary>

  > Trackers that store completion levels merge them three-way against a
  > baseline kept with the library sync: the side that changed wins, and
  > when both did (or on a first sync) the higher level does, so there is
  > nothing to settle by hand. A level the tracker lacks compares as the
  > next lower one. Pushes go out through the status write.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a5eddafd206cd2ef4c46ff584ece50bc401ec07d"><code>a5eddaf</code></a> <b>sync:</b> ✨ send play time and dates the trackers lack</summary>

  > Trackers declare which metadata their status write takes. The sync sends
  > Gamerlogue's play time when higher and the days the tracker has none of,
  > by the same rules as the import, so a value sent reads back equal and is
  > never sent twice. A game's changes go out as one write.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/61d40556088cab678e7f9dcd671b59b2e54f1ed4"><code>61d4055</code></a> <b>sync:</b> ✨ read the Steam play time</summary>

  > GetOwnedGames already returns playtime_forever, in minutes.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/dbc665759c17a2c5cbdae2cb5862f15005ecb421"><code>dbc6657</code></a> <b>sync:</b> ✨ sync Infinite Backlog completion, platform and play time</summary>

  > The completion level (campaignCompleted / completed) syncs both ways,
  > the platform is read as the IGDB id the site stores, and the play time
  > (in minutes) is read and written when the user sets it by hand; a synced
  > or play-log time stays the site's.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/835dabde813fa8bf6e30d8e1a3104aab781a5a21"><code>835dabd</code></a> <b>sync:</b> ✨ sync the Backloggery completion level and read platforms</summary>

  > Beaten and Completed map to the story and 100%, both ways. Platform
  > names are read for matching.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3142ae98c8bd292913ad8261e6f70028e52c8bea"><code>3142ae9</code></a> <b>sync:</b> ✨ sync HowLongToBeat completion, play time, dates and platform</summary>

  > Read from the list entry: the level is the highest single-player slot
  > with a time, the play time is the total or else the longest slot.
  > Written through the edit form: the level's slot takes the time and the
  > slots above it clear. A level with no time to log it under is skipped
  > with a reason.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8350b27f2a9111e178e46ae80b7f87a9b542641b"><code>8350b27</code></a> <b>sync:</b> ✨ sync Backloggd play time and completion through its logs</summary>

  > Each logged game's log gives its platform, play time, days and the
  > mastered flag (100%), read two at a time with a retry when the site
  > throttles. Play time and completion are written as the log editor saves
  > them; a game with no playthrough gets one, which changes no shelf,
  > status or activity.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/181ed68267e5c9a35e4f52d17ee1c5d6467cef17"><code>181ed68</code></a> <b>sync:</b> ✨ read Grouvee playthroughs</summary>

  > The furthest level reached, the time summed over the playthroughs, the
  > first start and last finish, and their platforms. Not written: starting
  > a playthrough puts the game on the Playing shelf and posts an activity.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b67ca1c0d0af88ec631583edab29277a6a1d484c"><code>b67ca1c</code></a> <b>updates:</b> ✨ find and install app updates</summary>

  > A Play install checks Google Play's in-app updates (immediate flow).
  > Everything else compares the git version, now in BuildConfig.APP_VERSION,
  > with the newest GitHub release, pre-releases included: a sideloaded APK
  > downloads its flavor's APK and opens the installer; the packaged desktop app
  > downloads its OS installer, installs it unattended and reopens itself. The
  > web app has nothing to update.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5ee54cb1310f0ffbe99463a06af5898bc6eec2fd"><code>5ee54cb</code></a> <b>settings:</b> ✨ ask to update at startup and add an updates section</summary>

  > At startup a newer GitHub release opens a dialog with its release notes,
  > rendered from Markdown, and installs only if the user confirms; a Play update
  > goes straight to Play's own update screen, which already asks. Settings gain
  > an Updates section with the running version, an on-demand check and a toggle
  > for the one at startup.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/35cf9d0088ee3cd4839bb2edb740c9124be9ffcd"><code>35cf9d0</code></a> <b>sync:</b> ✨ tell a browser check apart from a lost sign-in</summary>

  > A Cloudflare check the background WebView can't pass used to fail the sync
  > as login-required, asking to sign in again to services like Stash that
  > have no sign-in. It now fails as CHECK_REQUIRED: its own result in the
  > history and badge, a notification once, and a hint with a button to open
  > the service in the app, whose visible WebView passes the check.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d7cd61a7089f3be50c3ae5afdced891b391b937e"><code>d7cd61a</code></a> <b>updates:</b> ✨ choose between pre-release and stable updates</summary>

  > A switch in Settings → Updates decides whether a pre-release counts as an
  > update. On by default: every release published so far is a pre-release, so
  > the stable-only channel would never find one.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b6f3eba127149de391869e014e31c3969cfa47b2"><code>b6f3eba</code></a> <b>settings:</b> ✨ list the release notes of this version and the earlier ones</summary>

  > Settings → Updates gains a What's new screen: the published releases of the
  > followed channel, newest first, each with its date, its Markdown notes and a
  > label for the running version and for pre-releases. It is the whole group
  > where the app cannot update itself (the web, a desktop build run from
  > Gradle), which until now had no updates section at all.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1158375e7971556963ddebac521c13a0e3e17973"><code>1158375</code></a> <b>settings:</b> ✨ move the update options to their own page</summary>

  > They had grown to four rows at the bottom of the settings list; they now
  > sit behind an Updates entry in the App group, with the changelog still a
  > page below it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d8cc9c678d26d118a097e521dc580cbbc3df74f3"><code>d8cc9c6</code></a> <b>settings:</b> ✨ open a release&#x27;s notes from its row in the changelog</summary>

  > Each release is now a segment that expands onto its notes, as a linked
  > service does with its actions, and the running one carries an Installed
  > badge; the newest release starts open.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/18b8b357ea38470217064b58fc2534118948b52d"><code>18b8b35</code></a> <b>android:</b> ✨ ask for a Play rating once a game is completed</summary>

  > Play installs show Google Play's in-app review when the user saves a game
  > as completed, the moment a rating is most likely to be positive. Play's
  > quota decides whether the prompt appears, so the app adds no throttling
  > of its own; a Play Store unable to show it is only logged. Other installs
  > have no in-app review.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/079aa98302acdbc0ac6ffaa0e1efdad1041dcd22"><code>079aa98</code></a> <b>game:</b> ✨ share a game as a link that opens in the app</summary>

  > The game screen gets a Share button handing out
  > https://app.gamerlogue.maicol07.it/game/{id}. The whole domain is now a
  > verified App Link: where the Android app is installed, any of the web
  > app's addresses opens it on the same screen, a path as a shared link
  > spells it or the fragment of an address copied from the web app. The web
  > app ships the assetlinks.json that verifies it, so the CI artifact upload
  > now keeps hidden files.
  >
  > Addresses come from one router, shared by the app and the web: each
  > destination has a fixed, lowercase path however it was reached
  > (/game/1942, /game/1942/reviews, /settings/appearance), its identifying
  > arguments as segments and the rest as query parameters. Screens that act
  > as they open, a service sync or an import being applied, have none, so a
  > link cannot repeat them.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/730a7ee1b5f5832db225c57f5fcd10efe60e5955"><code>730a7ee</code></a> <b>game:</b> ✨ open the game a link shared from another app names</summary>

  > Gamerlogue is now a share target for text. A link to one of its own
  > pages opens it; a store page (Steam, Epic, PlayStation, Xbox) is
  > mapped to its IGDB game by the connector of its host and GameMatcher's
  > store-id lookup, the same one the syncs use. Only an exact match opens a
  > game: a shared link carries no name to guess from, so anything else says
  > that no game was found.
  >
  > GOG links never match: IGDB maps GOG by numeric product id, while the
  > store's URLs carry the slug.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a053f7bccc7b9de96e952dc1a568f7df517fba0a"><code>a053f7b</code></a> <b>android:</b> ✨ add launcher shortcuts to the tabs, sync and recent games</summary>

  > A long press on the launcher icon offers the library, the calendar, a
  > manual sync (which then shows the sync history) and the games opened
  > lately, pushed as the game screen loads. The fixed ones are published
  > from the composition, so a language change relabels them. A destination
  > that is a tab now selects it instead of stacking it on the current one.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0afb234aa78b9e6411a75fe2302ed50542eb1842"><code>0afb234</code></a> <b>android:</b> ✨ add home screen widgets for playing and upcoming games</summary>

  > Two Glance widgets list the signed-in user's library: the games being
  > played, and the backlog games with a release date ahead, with the day.
  > A game opens its page, the title the library or the calendar. They load
  > in the widget's own process through Koin, so signed out, or with the
  > backend or IGDB unreachable, they say so instead of showing stale games.
  >
  > The system refreshes them every 3 hours; the app also redraws them when
  > the user leaves it, so a change made there shows on the home screen
  > right away.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2582def9e262d80d397fc3397d0550b068a88c48"><code>2582def</code></a> <b>web:</b> ✨ keep the browser history and address in step with the app</summary>

  > The web app's Back and Forward buttons now move through the screens shown,
  > and the address names the current one, as a fragment holding the
  > destination's path (/#/game/1942, /#/settings/appearance), so it can be
  > reloaded, bookmarked or typed. Binding is terrakok's navigation3-browser,
  > in chronological mode.
  >
  > The library follows a single back stack while the app has one per tab,
  > each starting with its tab's key, so it is handed a copy of the selected
  > tab's stack, kept in step both ways in one flow: going back through the
  > history can change tab too, and an address typed in the bar opens on top
  > of the current tab, or selects the tab it names.
  >
  > GitHub Pages has no fallback to index.html, so its 404.html turns a path,
  > a shared link opened where the Android app is not installed, into that
  > fragment.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/919474c81ccd88908e5fdb6007504d4e8b75f5db"><code>919474c</code></a> <b>profile:</b> ✨ share a profile as a link that opens in the app</summary>

  > The profile's menu, the own one and another user's, gets a Share entry
  > handing out https://app.gamerlogue.maicol07.it/user/{id}, which opens
  > the profile in the Android app where installed and in the web app
  > elsewhere. Like a game's, it shows only where the platform can share.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/535510975f8d86abeb210572c840d621eea8c78e"><code>5355109</code></a> <b>i18n:</b> ✏️ title the Italian time-to-beat section &quot;Longevità&quot;</summary>

  > "Tempo di gioco" already names the user's own played hours in the library
  > and the stats, so the estimates to finish a game got the same label.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/881c1b758175921e70474e10fc6ca987aadaac57"><code>881c1b7</code></a> <b>ci:</b> 💚 name the Pages artifact per run attempt</summary>

  > A re-run keeps the earlier attempts' artifacts, so deploy-pages found
  > several "github-pages" artifacts and refused to deploy.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/71fb889990ab4e33c2bf20c54d2135e018fda062"><code>71fb889</code></a> <b>web:</b> 🐛 define the DateFnsLocale global the Wasm casts check against</summary>

  > kotlinx_datetime_ext declares `external class DateFnsLocale` without @JsModule, so Kotlin/Wasm turns
  > casts to it into `instanceof DateFnsLocale` against a global that doesn't exist, crashing composition
  > with a ReferenceError. date-fns locales are plain objects, so the global is aliased to Object.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/94a5d3ac4269e46384e5acc30f06e9ae2e8119d8"><code>94a5d3a</code></a> <b>web:</b> 🐛 fetch the CSRF cookie before the first write to the backend</summary>

  > On a cold start the IGDB proxy requests went out before any XSRF-TOKEN cookie existed and answered
  > 419; each one then refreshed the cookie on its own before the retry succeeded. A write now fetches
  > the cookie first when it is missing, behind a shared mutex so concurrent requests wait for one fetch.

  </details>
- [`64098da`](https://github.com/gamerlogue/app/commit/64098da9d7afd746b3d62738d34b41e78abed4c6) **ui:** 🐛 show cover ratings on the rating scale picked in the settings
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c589aac1f66147618097aa85e372346c3cb95d5a"><code>c589aac</code></a> <b>settings:</b> 🐛 label the review sync of read-only services as an import</summary>

  > Stash and PSN reviews are only pulled, but the row read "Sync reviews and
  > ratings". It now reads "Import reviews and ratings" with a read-only note,
  > as does the library import row, and the run screen is titled accordingly.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6d681fb59570cf2992faa8fff6c3acbd404d5285"><code>6d681fb</code></a> <b>sync:</b> 🐛 let background syncs pass Cloudflare&#x27;s challenge</summary>

  > Once cf_clearance expires, Cloudflare challenges every page, and fetches
  > from it get a 403. The headless WebView never passed the challenge: it had
  > no size and blocked images. It now lays out at phone size with images on,
  > and after each load waits for the challenge page (window._cf_chl_opt; its
  > title is localized) to clear. One still there after the login check fails
  > the sync as login-required instead of as a 403.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/de58bd2745efb2da02b53f76df9e784141a34779"><code>de58bd2</code></a> <b>stash:</b> 🐛 open the games page before paging it</summary>

  > Cloudflare answers a fetch of the games pages with a challenge a fetch
  > can't run, so the read now navigates to /games/ first and the paging
  > fetches go out with the clearance that page earned.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/50db68e48b517ba08d1ce9b583684290b34027d7"><code>50db68e</code></a> <b>updates:</b> 🐛 render the release notes as GitHub renders them</summary>

  > The generated notes are mostly raw HTML (<details> blocks per commit),
  > which the Markdown parser printed verbatim. The release list now asks for
  > body_html with the vnd.github.full+json media type and the notes go
  > through a new HtmlText, which keeps every block visible, flattened.

  </details>
- [`68c969a`](https://github.com/gamerlogue/app/commit/68c969a5ae33d46eb5d8a0766a828e99f947ef42) **ui:** 🚨 stop discarding return values in Unit lambdas
- <details><summary><a href="https://github.com/gamerlogue/app/commit/14c6cceb774337bdad90194c5dd23a96d78bfe70"><code>14c6cce</code></a> <b>updates:</b> 🐛 lay out the release notes instead of flattening them</summary>

  > The rich text editor runs a whole document into one stretch of text and
  > has no style for inline code, so quotes, lists and the collapsible
  > commit bodies of a release were lost and `<code>` read as prose. The
  > notes are now read with ksoup into blocks and inline runs, drawn as an
  > AnnotatedString with links, bold, italics and code in a monospace chip.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/32c8b7158fbd0df4a456d742230ec6300b7cc32c"><code>32c8b71</code></a> <b>android:</b> 🔒️ keep sync baselines and third-party sessions out of backups</summary>

  > Auto Backup saved the whole app data, so a restore on a new device brought
  > back the baselines the syncs diff against, without the linked services'
  > sessions that produced them: the next sync would read the difference as
  > removals. It also uploaded the WebView's cookies, the sessions of the
  > linked stores. Only the preferences are worth restoring now; the in-flight
  > PKCE state and WorkManager's database stay out too.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3877016189a71dc3a7f8b4e28eb286cff7a6d84c"><code>3877016</code></a> <b>android:</b> 🌐 list the app&#x27;s languages in the system language settings</summary>

  > On Android 13+ the language row in Appearance opens the system's per-app
  > language page, which lists an app's languages only from its locale config,
  > and there was none: the page showed no language to pick. The strings are
  > Compose Resources, which AGP's generateLocaleConfig does not see, so the
  > config is generated from the same values-* folders as
  > BuildConfig.AVAILABLE_LANGUAGES.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2ce7193bbc1faca61631a7bc45fe5c63bbfc0dc9"><code>2ce7193</code></a> <b>android:</b> 🐛 let R8 ignore the annotation missing from Play review-ktx</summary>

  > The release bundle failed to minify: review-ktx references
  > com.google.android.gms.common.annotation.NoNullnessRewrite, which is not on the classpath.

  </details>

### 💄 UI & Style

- [`ec57030`](https://github.com/gamerlogue/app/commit/ec57030ff334bc6dfae2616afaefb9971a866371) **igdb:** 🎨 sort the imports of the Game extensions

### 📝 Docs changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/b041010036716f687f0392766f33f993e724339b"><code>b041010</code></a> <b>agents:</b> 📝 document the library metadata sync</summary>

  > What each tracker reads and writes, the rules that keep pushes from
  > repeating, and what was left out on purpose.

  </details>
- [`e7ab557`](https://github.com/gamerlogue/app/commit/e7ab5573d3da1793ffba86b1de5ba511e563f2c9) **agents:** 📝 document the app updater
- [`d188cc0`](https://github.com/gamerlogue/app/commit/d188cc0b0f5f438e65b6ee46d13889a473311982) **agents:** 📝 document the update channel and the changelog
- [`3c94a9f`](https://github.com/gamerlogue/app/commit/3c94a9fe02319c92d33621540c38330feab4d9c0) **agents:** 📝 document the HTML notes and the updates page
- [`336925f`](https://github.com/gamerlogue/app/commit/336925f55a423836108a42be8fc8fe91c07f135b) **agents:** 📝 document how the release notes are rendered
- [`d34ff64`](https://github.com/gamerlogue/app/commit/d34ff6437eda54db6d031f794f2eac7ea58809e9) **agents:** 📝 document the ways into the app and the baseline profile

### 👷 Building scripts changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/9ab3a70e33215289a613384ff864cc76f7808336"><code>9ab3a70</code></a> <b>android:</b> 🔒 keep the self-update permission out of the Play bundle</summary>

  > REQUEST_INSTALL_PACKAGES lets a sideloaded APK install its own updates, but
  > Play forbids it for self-updates. It now comes from a sideload manifest that
  > is merged unless -PplayStore is set, and CI builds the Play bundle with it in
  > a separate run.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/74fd5bdc65bf9fc99ee0d45cb619186496da2b69"><code>74fd5bd</code></a> <b>desktop:</b> 📦 package a per-user MSI with a fixed upgrade code</summary>

  > The MSI installs without its wizard (msiexec /passive), unlike jpackage's exe,
  > so the in-app updater can use it; the exe stays for manual downloads. A fixed
  > upgradeUuid lets a newer installer replace the installed version, and the
  > per-user install asks for no elevation, in a folder the user picks once.

  </details>
- [`8902225`](https://github.com/gamerlogue/app/commit/89022257872d329e0d39d8cac8ea8eec479f82a7) **kotlinc:** 🔧 update Kotlin and Koin plugin versions to 2.5.0 and 1.3.0-Beta1
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b2af0dd0abf6767af6c5391100b8e5189c650e54"><code>b2af0dd</code></a> <b>sharedUI:</b> 🚨 declare the jsTest NPM dependency with npmDev</summary>

  > The Koin compiler plugin is now declared in the root build too: applied
  > only in sharedUI, its kotlin-gradle-plugin-api 2.3.20 shadowed KGP 2.5.0
  > in the script classpath, where npmDev doesn't exist.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/988f6ca2b17511d09ebcefb7eccada3b10d6fb23"><code>988f6ca</code></a> <b>sharedUI:</b> 🔧 report always-false equality checks between structural classes</summary>

  > Kotlin 2.5 can flag == and != between data classes, data objects, value classes and
  > enums of unrelated types, which are always false or true. It only adds diagnostics:
  > the generated code doesn't change.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e6e8bfecd91d264dfc9d68710215aff1611c28ee"><code>e6e8bfe</code></a> <b>webApp:</b> ⚡️ minify the JS bundle with esbuild</summary>

  > terser took about 5.5 of the 12-17 minutes of the CI web build on the 15 MB
  > Kotlin/JS bundle. esbuild cut jsBrowserProductionWebpack from 139-213 s to
  > 97-131 s locally, for a bundle 13% larger once gzipped, which only the
  > browsers without WasmGC download.
  >
  > The Wasm bundle keeps terser: its JS glue is small, and esbuild returns
  > nothing for it through minimizer-webpack-plugin.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/08ff026f6ba69a2087f4cdd985dc3085b0ece5d2"><code>08ff026</code></a> <b>android:</b> ⚡️ ship a baseline profile for the cold start</summary>

  > The new :baselineprofile module records the code a cold start runs, so
  > install compiles it ahead of time instead of leaving it to the JIT. It
  > covers the signed-out start only, the state the generating device is in.
  > One profile serves both flavors, merged into src/main/generated and
  > regenerated by hand with generateBaselineProfile on an API 33+ emulator.
  >
  > The build types the plugin adds to profile the release build are signed
  > with the debug key, since the release keystore exists only in CI.

  </details>

### 👷 CI changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/d104f838215ab728337c47ede5a9c2b6e6e3efd8"><code>d104f83</code></a> <b>android:</b> 👷 install the NDK so release bundles carry native debug symbols</summary>

  > Without the NDK AGP defaults to, ndk.debugSymbolLevel silently skips the
  > native symbols and Play warns that the bundle has none.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/bcc7ec9ad2ddcbdfe12e51b9300ce653224d67b1"><code>bcc7ec9</code></a> <b>android:</b> 🚀 publish release bundles to the Play Store</summary>

  > The track comes from the repo variable PLAY_STORE_TRACK (default beta on a
  > pre-release, else production) and the release status from PLAY_STORE_STATUS
  > (default completed, draft while the Play app is a draft). Fixes the package
  > name and the per-flavor bundle path; the alpha track gets the alpha bundle,
  > every other track the beta one.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d9df23b992b8582bdebea2ae26452d0f3c1d9c05"><code>d9df23b</code></a> 👷 publish each platform as soon as its release build is done</summary>

  > The release build was one call of the reusable build workflow, so the Play Store
  > upload and the Pages deploy waited for every platform, the web build above all
  > (12-17 minutes against 5). build.yml takes a platform input and ci.yml calls it once
  > per platform: each publishing job needs only its own build, while the release
  > assets still wait for all of them.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/372e07e4a93c885351d85045e4db01183763d697"><code>372e07e</code></a> 👷 upload the Gemini release notes to the Play Store</summary>

  > The release job asks maicol07/actions for the en-US and it-IT Play notes; the Play
  > upload passes them as whatsNewDirectory, or none when Gemini failed.

  </details>
- [`e6cfc7e`](https://github.com/gamerlogue/app/commit/e6cfc7e83823f424944ec73b05cafa94450b0830) 👷 pass the Gemini key to the release job
- <details><summary><a href="https://github.com/gamerlogue/app/commit/903d68c88073c35a2f861d3bef238ec4a4889bca"><code>903d68c</code></a> 👷 skip the debug builds on the release PR and its merge</summary>

  > The release PR only adds the changelog to code already built on main, and the release builds
  > compile it again. The skip condition is now shared with detekt through a YAML anchor.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/74df5e4e490aeaae91e91865acce06aeb0ab7f97"><code>74df5e4</code></a> 👷 cache the Gradle builds with setup-gradle</summary>

  > setup-java's Gradle cache is saved only when its key changes, so the build cache was almost never
  > reused (82 of 83 web tasks executed). setup-gradle saves it on every main run.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5e1cc88f8c315f65298aad90b947381d8102dff2"><code>5e1cc88</code></a> 👷 keep the debug macOS build from failing the run</summary>

  > The macOS arm64 runners are often not acquired at all, which failed the whole run. The release
  > builds still require it.

  </details>

### Other changes

- [`d672113`](https://github.com/gamerlogue/app/commit/d67211374e2b41db20e10b254efd85041b3797dd) Chore(deps): 🔧 update ksp and spraypaintkt versions

### 🔀 Pull Requests

- [`d809767`](https://github.com/gamerlogue/app/commit/d809767671511f9a27504e076a4f476e6f6535b4) Merge pull request #35 from gamerlogue/release/next
- [`df8a4dd`](https://github.com/gamerlogue/app/commit/df8a4dd574a08207b73d2ffe261ca507c323d998) Merge pull request #36 from gamerlogue/release/next

<a name="0.9.0"></a>
## [0.9.0](https://github.com/gamerlogue/app/compare/0.8.0...0.9.0)

> Released on December 05, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/81e1872ae8b7670537779ec1b18ee09f6c5dfd1f"><code>81e1872</code></a> <b>game:</b> ✨ show episodes, seasons, updates and mods on the game page</summary>

  > IGDB lists these only through their own parent_game, with no field on the base game, so the detail multiquery fetches
  > them by type and the page shows a carousel for each.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/64b08f31cc1713f4dddf0b6db8b19cf21e6321d5"><code>64b08f3</code></a> <b>sync:</b> ✨ accept updates as library matches</summary>

  > Updates, like episodes, seasons and mods, can be played on their own and trackers such as Backloggd list them, so the
  > sync now matches them too. Bundles and packs stay excluded.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/76ca38e2a5b339f9a31e2e967c16a7f49994712a"><code>76ca38e</code></a> <b>sync:</b> ✨ sync reviews with HowLongToBeat</summary>

  > HowLongToBeat was the only tracker with a sign-in whose reviews could only be
  > imported. The review write saves the edit form's review (score 0–100, notes)
  > through /api/submit on the entry the read takes the review from, else the
  > game's first one; notes go as BBCode and are read back as Markdown, and texts
  > over the form's 5000 characters are skipped. The payload comes from the site's
  > bundle and is not yet tried live.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/057724549ada873389f8d8865c48b755313ec357"><code>0577245</code></a> <b>sync:</b> ✨ pull reviews from Stash and PlayStation</summary>

  > Their reads carry the user's reviews but nothing can write them, so they had
  > only the library import, which fills entries with no review and never updates
  > them. ServiceConnector.readsReviews gives them the review sync row and the
  > background sync, planned with canWrite = false: a review changed there is
  > pulled, one changed here is left alone, and a conflict settled for Gamerlogue
  > is recorded in the baseline instead of pushed, so it isn't asked again.
  > PlayStation's five stars compare at a step of 20.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/25eb5f93760da5db9a27d4b07d25e2146934cb7f"><code>25eb5f9</code></a> <b>ui:</b> ✨ use the M3 Expressive grouped menu</summary>

  > Replace every DropdownMenu with a single-group DropdownMenuPopup
  > (GroupedMenu) whose items take their position-based shape.

  </details>
- [`cf11cd6`](https://github.com/gamerlogue/app/commit/cf11cd63c75e7b76508aa3d17b931eea90f5705b) **sync:** ✨ highlight the chosen platform in the wishlist push menu
- <details><summary><a href="https://github.com/gamerlogue/app/commit/63e68fbc99fc24bea3dc245d8393779d358c8821"><code>63e68fb</code></a> <b>list:</b> ✨ show company and engine headers on preset lists</summary>

  > A list opened on a developer, publisher or engine shows its logo, name,
  > description and (for companies) founding year, parent and websites, like
  > the event header. The header goes away once the preset's chip is removed.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d69a19b8876e36444c1f7deb21d2cf73ef80ad9e"><code>d69a19b</code></a> <b>game:</b> ✨ list a collection&#x27;s games from its card</summary>

  > Each series in the game's collections card gets a "See all" button that
  > opens the game list on a new collection preset, filtered on
  > games.collections, with the series' name and type as header and a
  > removable chip. The collection row of the details list goes: it repeated
  > the card.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b03bd7c550fb173f0c6c29115c4c3dbf324680bf"><code>b03bd7c</code></a> <b>list:</b> ✨ filter the game list by collection</summary>

  > The filter sheet gets a searchable Collections section, and the
  > collection chip takes its name from the known options like the other
  > searchable filters.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/235cdd48d6d93c5a9ba4147411f563aa73a88983"><code>235cdd4</code></a> <b>list:</b> ✨ open collection lists in release order</summary>

  > A series reads best from its first game, so a list opened on a
  > collection starts sorted by release date, ascending. Only the initial
  > state: changing the sort keeps the preset, and its header, applied.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d7dd0dfced85e7b2f08ee9644597983df62d24fe"><code>d7dd0df</code></a> <b>list:</b> ✨ show the company&#x27;s country in its header</summary>

  > IGDB stores it as the ISO 3166-1 numeric code: a table maps it to the
  > alpha-2 code, and the platform (java.util.Locale, Intl.DisplayNames)
  > names the country in the app's language.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/04637fee1ff84d06bd41e9d309223873113dbf06"><code>04637fe</code></a> <b>list:</b> ✨ show a platform header on platform lists</summary>

  > A list opened on a platform shows its logo, abbreviation, family,
  > generation, summary and websites, like the company header, whose website
  > links it now shares.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/de976d16869861c95934b08bc765c83f0a22f4a1"><code>de976d1</code></a> <b>library:</b> ✨ confirm library changes with a snackbar</summary>

  > The app shell listens to LibraryChanges and confirms the user's own
  > edits: a saved entry with its status, a removed entry, a saved review.
  > Removals get their own LibraryChange.Removed, which the background sync
  > ignores like Other; a sync's own writes stay silent. A newer message
  > replaces the one on screen instead of queueing behind it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c07600a2f56a22bce10237ae47aa95f7568ff932"><code>c07600a</code></a> <b>events:</b> ✨ confirm event reminders with a snackbar</summary>

  > Turning an event's reminder on says how long before the start it comes;
  > turning it off says it was removed.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/919bf8f2333eb3b0e857a26f501e7dce53e2faa3"><code>919bf8f</code></a> <b>ui:</b> ✨ keep the snackbar above floating toolbars and buttons</summary>

  > The shell's snackbar sat at the very bottom, over the game toolbar whose
  > buttons it answers and over the screens' floating buttons. Those now
  > carry snackbarObstacle(), and the host lifts the snackbar above the
  > highest one on screen; with none, it stays above the system navigation
  > bar instead of behind it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/96476bb613a1090f7382173b323c72444c6f1bbb"><code>96476bb</code></a> <b>lists:</b> ✨ confirm a deleted list with a snackbar</summary>

  > Deleting a list goes back to the previous screen, where nothing showed
  > that it happened.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a94ba9c6ea3202d106d4f413860a32f65c098f32"><code>a94ba9c</code></a> <b>profile:</b> ✨ confirm a saved profile with a snackbar</summary>

  > The edit sheet closes on save, so a snackbar says the profile was
  > updated.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/bde34cbe1925e7f178f9d4a19cd9b643750d0371"><code>bde34cb</code></a> <b>library:</b> ✨ undo a library removal from its snackbar</summary>

  > LibraryChange.Removed carries the removed entry, and the confirmation
  > offers Undo, which creates it again from its attributes (recreated()
  > leaves out the ones the server fills in). Only for entries without a
  > review: one with a review would come back without its comments and
  > likes, so it gets no Undo. Removals from the sync history were already
  > confirmed there and carry no entry.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/01bfba37dd9d984da1630e2e14fde7846e7ecc08"><code>01bfba3</code></a> <b>lists:</b> ✨ undo removing a game from a list</summary>

  > Removing a game from a list says so in a snackbar with Undo, which adds
  > the item back with its position and note.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2f960b62a18cd0e5dcde97049c53c4874d6478ff"><code>2f960b6</code></a> <b>library:</b> ✨ confirm removing an entry with a review</summary>

  > Toggling the current status off on the game page, or deleting from the
  > library sheet, asks first when the entry has a review: its rating,
  > review, likes and comments go with it, and Undo can't bring them back.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/62d5e63dfccadf1420a31b0a3b18572f1b329999"><code>62d5e63</code></a> <b>settings:</b> ✨ confirm disconnecting a linked service</summary>

  > Disconnecting signs out of the service and forgets its sync baselines,
  > so the next sync starts over from the preview: it now asks first.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/33ef286582f3f3cb8f43268d9112ca4ab836fede"><code>33ef286</code></a> <b>game:</b> ✨ show HowLongToBeat times on the game page</summary>

  > The time to beat section toggles between IGDB's and HowLongToBeat's
  > times, the latter from the server's games/{id}/time_to_beat. A source
  > with no times is left out, and the toggle shows only when both have some.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1fabf80af6bea97582c6ff48a2793bfef623262d"><code>1fabf80</code></a> <b>notifications:</b> 🏷️ group the Android notification channels</summary>

  > Channels without a group are listed under "Other" in the system settings:
  > put them under Social, Games and events, and Linked services.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e3df925f3d1d68671d6837d09022ba93e4d32b91"><code>e3df925</code></a> <b>notifications:</b> ✨ optionally remind of every upcoming event</summary>

  > An opt-in switch in the notification settings reminds of every upcoming
  > IGDB event, not only the followed ones. Each reminder check refreshes
  > the events; on Android the worker plans them even with the app closed.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0a253a079c2362984e89b6a260725b0e131410c7"><code>0a253a0</code></a> <b>events:</b> ✨ stream event game list changes</summary>

  > Closes gamerlogue/web#57 on the client.
  >
  > EventGamesStream reads the Reverb key from the server, subscribes to
  > events.{id} over the Pusher protocol and emits each pushed game list,
  > reconnecting with a backoff that restarts after a successful subscription.
  > The game list merges a pushed list into the games already paged in, so the
  > grid keeps its scroll; after a reconnection the event is re-read.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/f0ac44818e70e1e7ff3bd31714c12363c409018c"><code>f0ac448</code></a> 🐛 let coroutine cancellation through</summary>

  > runCatching around a suspend call turned a cancelled sync into a failed request
  > (PSN, Xbox, Ubisoft and Sanctum reads, API sources of the web sessions, cookie
  > clearing). runCatchingCancellable rethrows the CancellationException instead.
  >
  > Test cleanups in finally run under NonCancellable, and the suspend helpers no longer
  > take a CoroutineScope (HttpClient, TestScope) as receiver.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e0721d5aa787f29f98c9bf6bc1f2879c048d2696"><code>e0721d5</code></a> 🐛 follow in-app language changes in localized dates</summary>

  > Locale.current is deprecated and not snapshot-backed: dates, event ranges and
  > language names formatted with it did not update when the app language changed.
  > The formatting helpers are now @Composable and read LocalLocale; their callers
  > moved into composable scope (the game header meta, the sync history grouping,
  > the language picker titles). Release reminders, formatted outside any composition,
  > pass the locale explicitly.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6d3a9a9a99fde2221f38fdc9db62646cb9f84463"><code>6d3a9a9</code></a> <b>game:</b> 🐛 stop stretching the age rating logos</summary>

  > Fit the logos in a square box instead of filling bounds with only a
  > fixed height.

  </details>

### 💄 UI & Style

- <details><summary><a href="https://github.com/gamerlogue/app/commit/a8548eac4f83feb7390f17dee3260ab241e124dc"><code>a8548ea</code></a> 🎨 apply the ktlint formatting detekt asks for</summary>

  > Argument and parameter list wrapping, blank lines, import order and similar
  > whitespace-only changes, so the following commits carry only behaviour.

  </details>

### ♻️ Code Refactoring

- <details><summary><a href="https://github.com/gamerlogue/app/commit/52e399592126b4298e674cc5aa18995ef2d7f244"><code>52e3995</code></a> ♻️ address detekt findings</summary>

  > - Named constants for magic numbers; IGDB id tables and other lookups suppressed with the reason.
  > - orEmpty(), getValue(), checkNotNull() and error() instead of elvis defaults, !! and throws.
  > - Unused imports, variables and constructor-only properties removed; shadowed lambda
  >   parameters named.
  > - Dangling KDoc, multi-line if/else, mixed && / ||, enum entries and escaped strings fixed.
  > - @Suppress with the reason where a rule does not fit (FunctionNaming for the
  >   Apicalypse `in`, base view models, false RedundantSuspendModifier on DataStore reads).

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/652f6123b78171313cb437895f762dc58f63f995"><code>652f612</code></a> ♻️ replace deprecated APIs and clear compiler warnings</summary>

  > - composed {} dropped: focusableOnlyByKeyboard is a @Composable factory, isVisible
  >   chains onGloballyPositioned directly.
  > - SwingWindow for the background sync window, mutableIntStateOf for Int state.
  > - Redundant cast removed, ExperimentalCoroutinesApi opt-in in PageLoaderTest.
  > - The value Slider overload is kept for now behind a suppression.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e812ddc8bbf6cb1ef193011b48dc5fa21b5ce10a"><code>e812ddc</code></a> ♻️ follow the Compose API guidelines</summary>

  > - Lambda parameters in the present tense (onItemSelect, onLoadMore, onPick…).
  > - Required parameters first, then the modifier, then the optional ones; a required
  >   event lambda is no longer the trailing parameter, so `Foo(x) { }` never hides an onClick.
  > - Lambdas read in restartable effects go through rememberUpdatedState.
  > - @ReadOnlyComposable and @NonRestartableComposable where they apply.
  > - Suppressed with the reason: ButtonIcon's spacer-only modifier, the carousel sizing
  >   its inner list, and the screens that hand their ViewModel to their own sections.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a73fadfb648e311f0be37d3900934f0ac1c681de"><code>a73fadf</code></a> ♻️ move the review rating slider to SliderState</summary>

  > The value overload of Slider is deprecated. The review editor's slider now
  > follows the pattern of the grid columns filter: a remembered SliderState,
  > synced from the value when it changes from outside.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4239d6bfd586f785b1280dc04b4a0a491f62832d"><code>4239d6b</code></a> ♻️ hoist the screens&#x27; state instead of forwarding their ViewModels</summary>

  > The sections of the review editor, the add-to-library sheet and the profile
  > editor take the values and callbacks they use rather than the screen's
  > ViewModel; the game list filters take a GameListFilterActions holder created
  > once per ViewModel; the linked services content gets its ViewModel itself, as
  > the @Branch screen should only carry navigation arguments. The
  > ViewModelForwarding suppressions are gone.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/13a1ae10beecd04c508feff3574f96815c41e3f5"><code>13a1ae1</code></a> <b>sync:</b> ♻️ share HowLongToBeat&#x27;s entry save and review check</summary>

  > The /api/submit payload built from the entry's editData moves from the status
  > write to __hlSave, and the "entry has a review" test of the library read to
  > __hlReviewed, so the review write can reuse both.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3d61dda79858df1fc82c4cc48712304d21242613"><code>3d61dda</code></a> <b>events:</b> ♻️ extract the list header layout from EventHeader</summary>

  > ListHeader holds the logo, title, subtitle, collapsible description and
  > links, so other list scopes can show the same header.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/97ae05000cfe183a254fec290fda09b38226c23e"><code>97ae050</code></a> <b>list:</b> ♻️ move the list headers next to the game list</summary>

  > EventHeader and the shared layout, renamed GameListHeader (a private
  > ListHeader already exists in the user list screen), are only used by the
  > game list, so they move to its package and become internal.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b2aa56a37511b855d8761785c4c31c693b5a5114"><code>b2aa56a</code></a> <b>ui:</b> ♻️ share one app snackbar that replaces its message</summary>

  > AppSnackbar (LocalAppSnackbar, replacing LocalSnackbarHostState) shows a
  > message in the shell's scope, so a screen that closes right after an
  > action still gets its confirmation shown, and a newer message cancels
  > the one on screen instead of queueing behind it. The library listener,
  > the event reminder toggle and the account export use it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6b8afcb2a080ff530db99b8f9a72a998e47ebb8f"><code>6b8afcb</code></a> <b>ui:</b> ♻️ share the library sheet&#x27;s confirm dialog</summary>

  > ConfirmDialog moves to ui/components, unchanged but for the generic
  > Cancel label, so the game page and the linked services can ask before a
  > destructive action too.

  </details>
- [`0ee099f`](https://github.com/gamerlogue/app/commit/0ee099f8df48ab1745462168848ab92b7fd2780d) **list:** ♻️ extract the games query from fetchPage

### 📝 Docs changes

- [`2a0756c`](https://github.com/gamerlogue/app/commit/2a0756c4158df81076c6a4126358fc0db7fe8279) 📝 note the snackbar, undo and confirmation conventions
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c192aaba0452305dee566f085b4e1a675bb73c71"><code>c192aab</code></a> <b>contracts:</b> 📝 add the games&#x2F;{id}&#x2F;time_to_beat contract</summary>

  > HowLongToBeat's Main Story, Main + Extras and Completionist averages, in
  > seconds, looked up by the server like review_scores. The HLTB search
  > endpoint is not yet verified live.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5d29d9b3678189965bd5b03775d9347f494e9e48"><code>5d29d9b</code></a> <b>contracts:</b> 📝 serve the Reverb key from GET &#x2F;broadcasting</summary>

  > The key differs per server and the server is a runtime setting, so the
  > client reads it before each WebSocket connection instead of building it in.

  </details>

### 👷 Building scripts changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/26f5c394506d86b4fb2209cb8e81c55598bec93e"><code>26f5c39</code></a> 👷 run detekt 2 through Gradle</summary>

  > detekt 2.0.0-alpha.7 with the ktlint wrapper, compose-rules and compiler-rules,
  > the setup parked in the stash migrated to the 2.x plugin and config keys.
  > `detektAll` runs the type-resolved task of each JVM/Android compilation and light
  > analysis for the web source sets, and merges their SARIF for code scanning.
  >
  > detekt.yml keeps the default rule set (allRules is opt-in for real in 2.x),
  > adds the coroutine cancellation rules, sets 150 columns for the ktlint wrapping
  > rules and turns off, with the reason, the Compose and ktlint rules that do not
  > fit app-internal composables or the IntelliJ code style.
  >
  > CI runs it in its own job: the type-resolved tasks need the GitHub Packages
  > credentials, and the SARIF upload needs security-events.

  </details>

### 👷 CI changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/c67334317e3aa8e879c6383ea4183f9ec17b9547"><code>c673343</code></a> 🐛 run the release when the v2 checks skip the release merge</summary>

  > maicol07/actions v2 skips security on the release PR merge, so the
  > implicit success() of release and release_build skipped them and 0.8.0
  > was never tagged.

  </details>

### Other changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/7e7200b735213fa9b063b1220e0bd84a514dd8e3"><code>7e7200b</code></a> <b>deps:</b> ⬆️ update Gradle and library dependencies</summary>

  > - Upgraded Gradle from 9.9.2 to 9.9.3 for improved performance and features.
  > - Updated androidx-uiTest to version 1.13.1 for bug fixes.
  > - Updated git-semantic-versioning to 5.1.2 and base to 7.3.7 for better versioning support.
  > - Upgraded ktor from 3.6.1 to 3.6.2 for enhancements and fixes.

  </details>
- [`30b7d1e`](https://github.com/gamerlogue/app/commit/30b7d1eafeb0355618ce9175f3b8bb1a436cc1ff) **ide:** 🔧 add the shared Detekt IDE settings

### 🔀 Pull Requests

- [`f6c0867`](https://github.com/gamerlogue/app/commit/f6c0867b7d96c861a5d1564b52981c07798a01a0) Merge pull request #26 from gamerlogue/release/next
- [`bd31176`](https://github.com/gamerlogue/app/commit/bd31176792b1518f801157b717b5d53cf7503ded) Merge pull request #27 from gamerlogue/release/next

<a name="0.8.0"></a>
## [0.8.0](https://github.com/gamerlogue/app/compare/0.7.0...0.8.0)

> Released on November 30, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/ff120b636d66efb62d8a4f66356638d5ca9f4924"><code>ff120b6</code></a> <b>android:</b> ✨ ask for local network access when the server is on the LAN</summary>

  > The ACCESS_LOCAL_NETWORK prompt moves from AppActivity, where it fired
  > on every debug launch, to LocalNetworkAccess, a composable in App that
  > follows the server URL. It asks only when the URL points at a LAN host
  > (a private, link-local or unique local IP, or an mDNS .local name), so
  > a self-hosted backend reached from a physical device gets the
  > permission as well as the emulator's 10.0.2.2, and asks again when the
  > URL changes in the settings. Hostnames are not resolved.
  >
  > The permission stays declared in debug builds only, and the request is
  > gated on a debuggable app.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/72c99b35ed26bc08c14d9a298386ddb6e58a5ae9"><code>72c99b3</code></a> <b>ui:</b> ✨ support remote logos in section icons</summary>

  > Allow section icons to display a remote logo with the existing vector icon as the fallback when image loading fails.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a28caf11e19d26be09b1048ed900923cefbb9290"><code>a28caf1</code></a> <b>android:</b> ✨ add screen wake support for service sync</summary>

  > Provide a composable KeepScreenOn hook that keeps the Android view awake while composed and clears the flag on disposal. Desktop and web implementations are no-ops.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5fd0fc17d427eee9f10ce15ba006f29e7ff5c445"><code>5fd0fc1</code></a> <b>trackers:</b> ✨ add tracker connections and reviewed sync</summary>

  > Add Backloggery, Backloggd, HowLongToBeat, Grouvee, Infinite Backlog and Stash connections, grouped settings, profiles and tracker status imports. Keep Stash import-only and HowLongToBeat limited to existing library entries.
  >
  > Support reviewed two-way library merges, outgoing wishlist selection, platform choices, bounded WebView write batches and progress reporting. Backloggery stores IGDB markers in preserved notes and provides an ID resync flow with matcher confirmation.
  >
  > Include connector, matching, merge and view-model regression tests and project guidance. Verified with targeted JVM tests and the Android alpha debug build.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/18d665401e56e0707ef88a8a0f03cec3f2ef1714"><code>18d6654</code></a> <b>profile:</b> ✨ use segmented lists for activities and reviews</summary>

  > Group activity and review rows with segmented shapes and spacing, including the shared Discover feed preview. Exclude unsupported activity verbs before calculating segment positions.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/74ac88f489b6d947f2091b3c330acc93bb38ec09"><code>74ac88f</code></a> ✨ animate sync previews and show overall and batch progress</summary>

  > Give the outgoing wishlist selection its own screen without the WebView sheet, keep segmented rows and move selected games to the top with stable item animations.
  >
  > Animate progress changes and show cumulative games sent plus the active batch count and progress. Bound Backloggd wishlist writes and retain completed counts when a batch is interrupted.
  >
  > Validated with sync service tests and focused batch progress regressions.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0ded09a809123ef35cc1d17024925264e58d2ad6"><code>0ded09a</code></a> <b>ui:</b> ✨ swipe between the profile tabs</summary>

  > The tabs' content is now a HorizontalPager that follows the finger. The header scrolls away first through a nested scroll connection, then each tab scrolls its own list, loading when it first shows.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3394d7c4882bd221391e9dfdeab94324c8fa954d"><code>3394d7c</code></a> <b>sync:</b> ✨ rank name-match candidates by title similarity</summary>

  > IGDB's search relevance put "The Clown's Forest 3: Haunting Apparitions" before "Forest 3". Candidates are now
  > ordered by edit distance to the store title, and more of them are fetched so the closest one is likely among them.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/08b62d177754457c3dc166df9d283c5b9f7485e1"><code>08b62d1</code></a> <b>sync:</b> ✨ show which import rows are still being matched</summary>

  > Rows waiting for their automatic match show a spinner and a searching label instead of reading as unmatched.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9c7ad0acc3ba6958ebda0371fa4bc849d6432468"><code>9c7ad0a</code></a> <b>sync:</b> ✨ open the match picker already searching the store title</summary>

  > The picker searches the store's name for the game and skips the keyboard.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fae7665e1454a62b0a5364fb88d75937d0aaf45a"><code>fae7665</code></a> <b>sync:</b> ✨ make the import preview sections collapsible segmented lists</summary>

  > The to-import / to-review / already-present groups get the same expandable segmented header as the tracker
  > status sections.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/dbaa72e2fc6489dbfae8f3ece38910e48f9b02f9"><code>dbaa72e</code></a> <b>sync:</b> ✨ accept DLCs as library matches</summary>

  > The library already stores DLCs added from their page; the sync now matches them too, by id and by name. Bundles,
  > packs and updates stay excluded.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/35cd5d801b939e391a0b94eb13fffeca3d19b082"><code>35cd5d8</code></a> <b>sync:</b> ✨ choose an edition, DLC or expansion when confirming a match</summary>

  > Picking a game opens a sheet that loads its editions, DLCs and expansions and shows them as covers, like the
  > editions of the add-to-library sheet; a game with none is picked right away.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/396f03f4e77f532eb8373d249642093190501594"><code>396f03f</code></a> <b>sync:</b> ✨ review the wishlist push in collapsible sections</summary>

  > The push review splits games into To add, Choose a platform, No match, Already on wishlist and Not
  > available on this platform; the last two start collapsed. Sections are fixed on open so picking a
  > platform doesn't move the row. The review now uses the whole screen: the scaffold's peek-height
  > padding is dropped while the sheet is hidden.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/37d81a45d1cda05f9bfe191c3822b497c6caf393"><code>37d81a4</code></a> <b>sync:</b> ✨ set one platform on many wishlist games at once</summary>

  > "Platform for all" lists the platforms of the games still missing one, most common first, and sets
  > the picked one on every game that releases on it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/cc3c10f2edbd161e4a27e605ca4a529ef6305da4"><code>cc3c10f</code></a> <b>sync:</b> ✨ name the service in the push review titles</summary>

  > "Add to store wishlist" and "Add to tracker library" now name the service being written to.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5c1a305cac7f6672b16a5ccee037eb912810306f"><code>5c1a305</code></a> <b>sync:</b> ✨ remember the preferred wishlist platforms</summary>

  > Confirming a push that needs a platform saves the platforms used, most used first, ahead of the
  > earlier preference. The next review preselects the first preferred platform a game releases on, for
  > games with no platform in the library.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1c66c006065a7aef5c94deda3391d71fdf91df06"><code>1c66c00</code></a> <b>sync:</b> ✨ list the games a sync couldn&#x27;t write, with why, and its script logs</summary>

  > A sync whose writes were all left out used to close straight back to Linked
  > Services, as if it had crashed. The summary now stays up, lists each selected
  > game that wasn't written with its reason and offers the flow's script logs as
  > copyable technical details, also on a failed sync.
  >
  > Scripts report a left-out game through the new `glSkip` bridge method
  > (Backloggery gives the reason); any game a write doesn't confirm, by IGDB id,
  > store uid or name, is listed as unconfirmed for every service.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d3e51d221b768156181dcca26c5265501f26aea8"><code>d3e51d2</code></a> <b>sync:</b> ✨ say when a pushed game wasn&#x27;t found on the service</summary>

  > Search and resolve writes (Grouvee, Ubisoft, Nintendo) now report a game they
  > couldn't find, instead of leaving it as merely unconfirmed.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/045c1d12a11ea9058b616dcd2742cf36ff704a54"><code>045c1d1</code></a> <b>sync:</b> ✨ flag games already in the Backloggery library in the push review</summary>

  > Backloggery refuses to add a game its library already has, so those games were
  > only left out at write time. The review now reads the library first and shows
  > them as already present (matched on the IGDB marker, else the title); the label
  > becomes "Already on the service" for every store.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d623c2c177d132494027a5939b15138094df0e05"><code>d623c2c</code></a> <b>sync:</b> ✨ remember the matches picked by hand for each service</summary>

  > A game matched by hand in an import or sync preview no longer comes back as a
  > name guess to confirm again: the pick is stored on the device per service and
  > read as an exact match by every later sync, automatic ones included. An IGDB id
  > carried by the service itself (Backloggery's notes marker) still wins. This is
  > the only memory for services with no per-game field to hold the id, such as
  > PlayStation, Xbox, Epic and Nintendo.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/25ddffdad009b03fdf00a58e02729a988fa671ca"><code>25ddffd</code></a> <b>navigation:</b> ✨ keep the navigation bar on the game detail</summary>

  > Each section keeps its own back stack, so the bar lets users jump between
  > sections from a deep game detail stack instead of backing out first.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e76d1ccd369739b8bbf07b39ab742769defc4d7d"><code>e76d1cc</code></a> <b>navigation:</b> ✨ use Material shared axis and fade through transitions</summary>

  > Push and pop slide along the X axis, tab switches fade through. The
  > leaving screen ignores taps while it fades out, then stays unplaced so
  > taps reach the incoming screen until the transition settles.

  </details>
- [`834a37b`](https://github.com/gamerlogue/app/commit/834a37b48c95bbc18d95cf6d6cc1dd5bf90104d6) **sync:** ✨ add a button to accept the suggested match
- <details><summary><a href="https://github.com/gamerlogue/app/commit/969ad298f729cfbb5279f51dd3600c5e209dde82"><code>969ad29</code></a> <b>sync:</b> ✨ make linked trackers collapsible like the sync preview</summary>

  > Each tracker is its own segmented group: a connected one collapses its
  > actions, drawn without indentation as the segments right below it. The
  > header keeps the same shapes instance and morphs its bottom corners,
  > since M3 rebuilds a list item's ripple when its shapes change.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/12f52bfba0cb5c9cfb138050f98a3a4474a9b2ac"><code>12f52bf</code></a> <b>sync:</b> ✨ turn linked service actions into icon buttons</summary>

  > Connect/disconnect become icon buttons with tooltips, slightly spaced.
  > A connected service's actions sit in an AppBarRow that leaves room for
  > the service name and moves what doesn't fit, re-syncing Backloggery IDs
  > included, to the overflow menu.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/582d0ce25f3fd20530b49125cbe29a3675f4f6a8"><code>582d0ce</code></a> <b>sync:</b> ✨ expand a tracker by tapping it and open the profile from a button</summary>

  > Tapping a collapsible service now toggles its actions, so its public
  > profile opens from a button in the account row, next to refresh, shown
  > only when the service exposes a profile URL.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/25805707ad8e2fc56d01217937f6b9fe8cba6e25"><code>2580570</code></a> <b>sync:</b> ✨ collapse the library sync plan&#x27;s groups like the other previews</summary>

  > The "from" and "to" groups now collapse on their header's tap, starting
  > expanded; conflicts keep a plain header and never collapse, since each
  > one must be settled before applying.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1d5516d18d02fb97358aefc800b10aaff4bf40a5"><code>1d5516d</code></a> <b>sync:</b> ✨ explain what to do in the import preview, sync plan and match pick</summary>

  > Tips on top of the import preview and the sync plan, in the variant sheet and in the game list
  > when it is opened to pick a match or several games. The "to review" status line now says the
  > match is uncertain instead of asking for a tap that opens the editor.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d803288c8a32386c20b0c9de6e35b55be00b9b80"><code>d803288</code></a> <b>sync:</b> ✨ guide linked services, wishlist push, Stash username and service sign-in</summary>

  > The privacy note keeps its prominent card, with a lock icon, and a tip below it explains what
  > linking does and what the sync switch and play button are for. The wishlist push says where
  > its games come from and why some are left out, the Stash dialog where the username is found,
  > and the sign-in sheet that the flow carries on by itself once logged in.

  </details>
- [`b4fe6c7`](https://github.com/gamerlogue/app/commit/b4fe6c7df63d59e35322c9b470eb862274fb2a7d) **sync:** ✨ move the open profile button up with the service actions
- [`ae863ed`](https://github.com/gamerlogue/app/commit/ae863ed95205fae52f403c6be1ce5f9edecb6766) **social:** ✨ keep the notifications bell on the own profile and badge its nav entry
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b30780fdd096273b3845784f4e46830ecc2f5f4e"><code>b30780f</code></a> <b>sync:</b> ✨ keep a wishlist baseline so removed games don&#x27;t come back</summary>

  > The wishlist sync was additive with no memory, so a game removed from
  > the Gamerlogue backlog was re-imported from the store wishlist and one
  > removed from the store was offered for push again. Each service now keeps
  > the games that were on both sides at a sync, until they're gone from
  > both: a game missing from one side since is no longer re-imported (the
  > reviewed import leaves it unselected) nor pushed back.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c85083297e1220178a49ac6185a34758ca5481e4"><code>c850832</code></a> <b>sync:</b> ✨ show games removed on one side instead of hiding them</summary>

  > A game removed on one side since the last sync is left on the other
  > without a word, so it looked like the sync just didn't work. The
  > previews now label it (unselected but selectable, removed-from-store
  > games in their own collapsed push section), the tracker plan counts
  > them, and an unattended sync reports the count with its other results.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d9cf19ca07a97a23082908220257b3b2e11e1199"><code>d9cf19c</code></a> <b>social:</b> ✨ receive push notifications on Android through FCM</summary>

  > Register the device token with the backend while signed in, ask for the
  > notification permission after sign-in and open the notifications list when
  > one is tapped. Without google-services.json the app builds without push.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c4ad42f11005be7e462b38828b57a5e5971680e9"><code>c4ad42f</code></a> <b>sync:</b> ✨ run enabled syncs in the background and keep a sync history</summary>

  > While the app is open and signed in, `SyncCoordinator` pushes a library change
  > 90 s after the user's last one (library sync on the trackers that have it on,
  > plus the wishlist sync for a backlog game) and runs both every few hours,
  > configurable in Linked Services (default 6 h, or never). Trackers that never had
  > the reviewed first sync are left out. Background runs go one at a time through
  > a `BackgroundWebHost`: a WebView attached to no window on Android
  > (`HeadlessWebSession`), an off-screen window on desktop, since JCEF runs no
  > scripts in a hidden one. `UnattendedSession` fails fast on a missing sign-in and
  > confirms nothing.
  >
  > The unattended flows move from `LinkedServicesViewModel` into `SyncRunner`, so
  > the sync screen and the coordinator share them; a tracker that held games at the
  > last sync and now reads none fails the run instead of looking emptied.
  >
  > Every run, manual ones included, is kept in `SyncHistory` (last 50), with the
  > games it received, sent, couldn't send and found removed. The top bar shows a
  > loading indicator while one runs and a badge for unseen results; the history
  > screen lists the runs by day as segmented groups with covers, opens each game,
  > and explains each run in a help dialog. Games a service no longer has are a
  > choice in its latest run only: keep them, or delete them from Gamerlogue after
  > confirmation.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4a3925f1bc6ce9fef97d3fdf0d4dff42ba56235d"><code>4a3925f</code></a> <b>sync:</b> ✨ run background syncs with the app closed on Android</summary>

  > Hand the background syncs to WorkManager through a SyncScheduler: a library
  > change waits in a delayed trigger job (so the cached-app freezer can't stall
  > it) that queues an expedited SyncWorker after any run still going, and the
  > period is unique periodic work (network, battery not low). The worker becomes
  > a dataSync foreground service when the app is visible, shows its progress as
  > a promoted ProgressStyle notification, and notifies at the end only the runs
  > that need a look, opening the sync history. Koin now starts in the
  > Application so a worker-only process has its graph; desktop and web keep an
  > in-process scheduler.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d43d7acc8303e2ad99ca217d52e8f6fc9f27f702"><code>d43d7ac</code></a> <b>desktop:</b> ✨ keep the app in the tray so background syncs go on with the window closed</summary>

  > Closing the window now hides it in a tray icon (open on click, Open/Quit in
  > its menu, a tooltip while a sync runs); without a system tray it still quits.
  > The background sync watch follows the app's composition instead of the window
  > lifecycle, so it keeps running while hidden; on Android WorkManager already
  > takes over once the activity is gone.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/64817a2a68f93015bc303ee7cc345a528946b708"><code>64817a2</code></a> <b>sync:</b> ✨ let the user settle guessed matches and remove games from Backloggd</summary>

  > Unattended runs now keep the service games matched only by a guess as games
  > to confirm: the history offers to confirm the guess (remembered in
  > MatchMemory and synced soon), pick another in the reviewed sync, or ignore
  > it for good. Games removed from Gamerlogue that are still on a tracker that
  > can remove them (Backloggd, through statusRemove) can be removed there after
  > confirmation. Kept removals and ignored games persist as history decisions,
  > so later runs stop asking, and Android notifies only what the previous run
  > didn't list.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8f7f70f12ace11ed1df6dec23070bc06b78d742b"><code>8f7f70f</code></a> <b>sync:</b> ✨ remove games from Backloggery, Grouvee, HowLongToBeat and Infinite Backlog too</summary>

  > Every tracker with a library sync can now remove the games removed from
  > Gamerlogue, through the calls its own site makes: Backloggery deletes the
  > synced row, Grouvee toggles the status shelf off (undoing a toggle that added
  > the game instead), HowLongToBeat deletes each playthrough of the game and
  > Infinite Backlog each collection entry. A game already gone counts as removed.

  </details>
- [`d0fcdf5`](https://github.com/gamerlogue/app/commit/d0fcdf5ebe718ba4209e96024f1d3f635c47de67) **settings:** 💄 move profile refresh and open actions into the linked service's overflow menu
- <details><summary><a href="https://github.com/gamerlogue/app/commit/896047daa2db968409548c995733cdcc8a0102dd"><code>896047d</code></a> <b>sync:</b> ✨ remove games from store wishlists too</summary>

  > A wishlist sync now records the games removed from Gamerlogue that are still
  > on the store wishlist, and the history offers to remove them there as well,
  > through each service's own call: Steam and GOG's remove endpoints, Epic's
  > remove mutation, Ubisoft's wishlist toggle (sent only while the game is
  > listed), the game's own wishlist toggle on PlayStation, the wishlist's edit
  > mode on Xbox, the eShop page Nintendo's wishlist links to (a new
  > wishlistRemovePage step finds it), and the four trackers' wishlist shelves or
  > entries.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/61ca32b379d23d201fdab36352c382cba2333204"><code>61ca32b</code></a> <b>sync:</b> ✨ show background sync progress and queue in the app</summary>

  > The sync history now lists the current background sync as X of N and the
  > ones waiting after it; the top bar indicator stays on for the whole queue,
  > session start-up and hand-offs between services included.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8b2f7a70e9bfe66b1a255ee1bd00773c72bb716b"><code>8b2f7a7</code></a> <b>sync:</b> ✨ make the top bar sync indicator recognisable</summary>

  > The loading indicator read as the screen loading: a sync icon in a ring
  > filling with the background queue takes its place, and a tooltip names
  > the sync going on (X of N, service, kind) or the new results.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7130715b3f13b4a59da1ccc5970a6f296b6e7827"><code>7130715</code></a> <b>sync:</b> ✨ follow and control the syncs from the app</summary>

  > The sync history now shows where the current background sync is (signing
  > in, reading, writing X of N) and for how long, the library changes waiting
  > to be pushed and the next automatic sync. Any sync can be stopped there:
  > the current or a queued background one, the whole queue, a sync-screen run
  > or a removal. A run the user stops is recorded as cancelled, one the system
  > stops as interrupted, and neither takes the pending choices away from the
  > last run that reported games. The history can also sync everything now and
  > open the sign-in of a service that signed the user out; the desktop tray
  > tooltip tells the progress too.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3977938dffd456d1fd9fbc48aed24a32b50c6c82"><code>3977938</code></a> <b>sync:</b> ✨ push to the Nintendo wishlist of US accounts too</summary>

  > US accounts were skipped as unsupported: their eShop ids aren't in Europe's
  > search. For them a push now searches nintendo.com in the WebView (the results
  > are only rendered by the page), picks the game by title like the European
  > search, and clicks the product page's wish list button, whose aria-pressed
  > gives its state. WishlistWrite.ResolvedByName's resolve can now run WebView
  > steps for this. The US click is read off the public page, not yet tried with a
  > US account; other non-European regions are still skipped.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f3b44e691f6bdb9de8ececbfcb599ee4c06c13c5"><code>f3b44e6</code></a> <b>web:</b> ✨ build the web app for Wasm with a JS fallback</summary>

  > igdbclient now ships a wasm-js artifact, so sharedUI and webApp target
  > wasmJs next to js. The published bundle comes from
  > composeCompatibilityBrowserDistribution: its loader runs the Wasm build
  > where the browser supports it and the JS one elsewhere.
  >
  > The shared web sources now type their JS interop for both targets
  > (JsAny locales, JsString fetch credentials). The production Wasm link
  > ran out of heap at 4G, so the Kotlin daemon gets 6G.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f6ec8fece3c0fbb41260f74fa67e3482714bd709"><code>f6ec8fe</code></a> <b>notifications:</b> ✨ add reminders and per-type system channels</summary>

  > The app now shows its own notifications through LocalNotifier: Android
  > posts them on one system channel per kind, the desktop as messages of
  > the tray icon, the browser shows none. Users pick which kinds to get in
  > the system settings, so there is no notification screen in the app.
  >
  > - Backlog releases: a daily check notifies the backlog games that came
  >   out, catching up to a week of missed checks.
  > - Events: "Remind me" on an upcoming event's header notifies 15 minutes
  >   before it starts; the follow is stored on the device.
  > - Syncs: SyncAlerts tells what needs a look on the desktop too, and a
  >   service that signed out gets its own notification, once, opening the
  >   linked services.
  > - Pushes: shown in the foreground on the channel of their type
  >   (KMPNotifier no longer shows them itself); the in-app list renders
  >   the new mention and followed_user_activity types.
  >
  > A tapped notification opens the NavKey serialized in its intent, which
  > replaces App()'s openNotifications/openSyncHistory flags.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5c60f7cc3c585e6f078dee6b3618e54fbc74aeb8"><code>5c60f7c</code></a> <b>settings:</b> ✨ gather notification subscriptions in one screen</summary>

  > Settings → Notifications links to the system page of the app's
  > notification channels (Android only, through
  > LocalNotifier.openSystemSettings) and to the people the user follows,
  > and lists the events followed on this device, each of which can be
  > opened or unfollowed there. It still has no per-type toggles of its
  > own: the system channels stay the only place for those.
  >
  > The entry shows only where the app notifies, so not in the browser.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/28a5f43a2215854ac7c2fc4fa2d5104cdc93c3e1"><code>28a5f43</code></a> <b>notifications:</b> ✨ tell upcoming, moved and DLC releases, and badges</summary>

  > The daily release check moves to ReleaseReminders. On top of the
  > backlog games that came out, it now tells:
  > - the ones coming out in a week;
  > - the ones whose release day moved by a week or more, to a day still
  >   to come, compared with the days saved on the previous check;
  > - the DLCs and expansions that came out for games in the library
  >   (abandoned ones excepted), on a new "dlc" channel.
  > What to tell is decided by the pure releaseNews(), which is covered by
  > a test.
  >
  > The in-app list renders badge_earned, which goes on a new "badges"
  > channel; the server doesn't send it yet.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4468721febf503aab2ed2dde21d2f1c66af7faf2"><code>4468721</code></a> <b>events:</b> 💄 make the event reminder an icon toggle beside the title</summary>

  > The reminder toggle moves from a labelled button under the date to a
  > tonal icon toggle to the right of the title and date. It shows
  > notification_add while the event isn't followed and a filled
  > notifications_active once it is; the label moves to the content
  > description.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c7e7012707b0a26310ac786391959f170cc31924"><code>c7e7012</code></a> <b>sync:</b> ✨ import ratings and reviews from linked services</summary>

  > A library read can carry the user's rating (scaled to 0-100) and review
  > text per game. They fill a Gamerlogue entry with no review of its own
  > and never replace one: reviews are only imported. The pure
  > reviewImports() picks the entries and is covered by a test.
  >
  > They are imported from every confirmed row of an import preview,
  > selected or not, from a reviewed tracker sync and by the unattended
  > tracker sync. HowLongToBeat (score and notes, from any of a game's
  > entries), Backloggd (the log's half-star rating, and the texts from the
  > profile's reviews pages) and Grouvee (the shelf entry's review) emit
  > them. All three were checked live with a test review.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d16454cee12cd77221ce70cf53f5c5e2d46a4fc9"><code>d16454c</code></a> <b>sync:</b> ✨ import reviews from Backloggery, Infinite Backlog and Steam</summary>

  > Backloggery reads the half-star rating of each library row and, for the
  > rows flagged as reviewed, the Markdown text from fetch_gameinfo, one
  > paced request each. Infinite Backlog reads the collection entry's
  > half-star rating and the user's reviews from the reviews API, turning
  > their HTML into Markdown with a new __glHtmlText helper. Steam asks
  > IUserReviewsService/GetIndividualRecommendations for the owned games in
  > batches of 50, text only: a thumbs up/down isn't a score.
  >
  > The extra review reads are best effort, so a failure leaves the library
  > read whole. The shapes come from the sites' own scripts, checked live
  > on accounts with no reviews there.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ab81ed7b549368dce36d8e421795e44195a111d1"><code>ab81ed7</code></a> <b>sync:</b> ✨ import ratings and reviews from GOG and Stash</summary>

  > GOG's product rating is the community's, so the user's own review is
  > read per owned product from the reviews service, as the product page
  > does, with the page's access token: stars (1-5) and title plus text.
  >
  > Stash reads the rating on each game card (0-10) and the reviews from
  > the profile's reviews pages, matched to the games by slug.
  >
  > Both review reads are best effort: a failure leaves the library read
  > whole. Checked live: Stash with real reviews, GOG's requests on an
  > account with none.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/90a804787c4edfc94d5aae2860dd5e2a7ef6d3ce"><code>90a8047</code></a> <b>sync:</b> ✨ sync reviews and ratings with linked services</summary>

  > A new "Sync reviews and ratings" row, on the services whose reviews can
  > be written, syncs them both ways like the library sync: a toggle for
  > the background sync and a button for a reviewed one.
  >
  > The pure planReviewSync() merges each game's review three-way against
  > the last sync, comparing ratings at the service's step and keeping each
  > side's own form of the review, so a service's markup or scale doesn't
  > read as a change. With no earlier sync two different reviews conflict,
  > so nothing is overwritten unattended; cleared reviews aren't propagated
  > and a pull over a review with sections always asks. The sync screen
  > shows the plan to settle; a background run applies only what's settled.
  > Saving a review now schedules a push.
  >
  > Backloggery, Infinite Backlog (texts under 800 characters send only the
  > rating) and GOG write reviews; the others follow. Covered by unit tests;
  > not yet tried end-to-end on a device.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1963c28a3e6ee17827d83b07aa334672e8d52794"><code>1963c28</code></a> <b>sync:</b> ✨ sync reviews with Backloggd, Grouvee and Steam</summary>

  > Backloggd writes through the site's own log editor, which any page can
  > open, so the log keeps its status and play data. Grouvee posts its
  > review form, which edits the user's review when there is one; texts of
  > ten words or fewer go private, since the site refuses them public.
  >
  > Steam has only a thumbs up or down: the review row of such a service
  > gets a threshold (60 by default) that turns the Gamerlogue rating into
  > the thumb. Existing reviews are updated in place, keeping their
  > visibility; Markdown bold and italics become BBCode and back, and a
  > rate-limited write is retried after a minute.
  >
  > All three writes were checked on the live sites with test reviews,
  > removed afterwards.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1dfe7afad35ee4e2a39183438c311d1e3ae5ea0c"><code>1dfe7af</code></a> <b>sync:</b> ✨ sync reviews with Xbox and import PlayStation&#x27;s</summary>

  > Xbox reads each played title's store review (stars, title and text)
  > and writes it back as xbox.com does, with a store token from the same
  > sign-in. Since that token never reaches a page, the write runs from
  > Kotlin: a service can now give a reviewWrite through its API as well as
  > through a WebView script.
  >
  > PlayStation reads the user's PlayStation Store reviews with the app's
  > token, by game concept; the web store offers no way to write them, so
  > they are only imported.
  >
  > Checked live: an Xbox review read back and rewritten unchanged; the
  > PlayStation reads answered for every game, none of them reviewed.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d53caf309077f91d5f5579efa4afe62cefe5689e"><code>d53caf3</code></a> <b>sync:</b> ✨ push reviews of games a review service doesn&#x27;t list</summary>

  > A connector with canAddReviews gets the local reviews of games its read
  > doesn't list (and that weren't synced before), with a blank uid its
  > write resolves by name; the recorded uid is the one the write returns.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6205a629cd41e814b81ba7dcf8bfd64973021b4e"><code>6205a62</code></a> <b>sync:</b> ✨ add Metacritic and OpenCritic as review services</summary>

  > A new REVIEWS category holds services whose library is only the games
  > reviewed there: no import row, just the review sync, which can add
  > reviews found by title. OpenCritic reads and writes through its API;
  > Metacritic reads its ratings list and writes, best effort, through the
  > site's Firebase function.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/008c6edd5acba0b4003c64894b5de81bc7315fbb"><code>008c6ed</code></a> <b>sync:</b> 💄 toggle review plan rows and split each side&#x27;s review</summary>

  > Settled rows of the review sync plan are now toggleable segmented list
  > items instead of carrying a checkbox; the full text opens from a trailing
  > arrow or a long press. Gamerlogue's and the service's reviews sit on
  > separate tonal blocks so the two sides read apart.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/27ba6e1c0b0a079325f9ca622fd59db3f7d44063"><code>27ba6e1</code></a> <b>game:</b> ✨ show Metacritic and OpenCritic scores, critics and players apart</summary>

  > The ratings section splits into a critics' and a players' group and adds the
  > review sites' averages from the backend's games/{id}/review_scores; their
  > gauges open the site's reviews. A placeholder gauge turns while they load, and
  > a server without the endpoint (404) just leaves them out.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/459f22731268628a1bcb1b6d940c6aadcf125c9a"><code>459f227</code></a> <b>game:</b> ✨ open the IGDB and Gamerlogue reviews from their gauges</summary>

  > The IGDB gauges open the game's IGDB page and the Gamerlogue one the game's
  > reviews screen. An arrow marks the app's own screen, "open in new" a site.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/4fc081fd1a1d46ae793705072bdeb32ffd5f5fdf"><code>4fc081f</code></a> <b>android:</b> 🐛 allow plaintext to any backend in debug builds</summary>

  > The debug network security config allowed cleartext to 10.0.2.2 only,
  > so a backend on a LAN address (http://192.168.1.2 from a physical
  > device) failed with "CLEARTEXT communication not permitted".
  > domain-config cannot express address ranges, so the debug base-config
  > now permits cleartext everywhere; release builds still ship no config
  > and stay HTTPS-only.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/820a228bc4ca1edf34aefd852b8aaf898659c9a8"><code>820a228</code></a> <b>filters:</b> 🐛 handle range slider value changes</summary>

  > Update the slider state from onValueChange so range filters work with the current Material 3 API.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fdb47cfa9630d36a57930c137f343b5d576e52fa"><code>fdb47cf</code></a> 🐛 match sync games to base entries and reuse the library snapshot</summary>

  > Exclude editions and minor add-ons from name candidates, preserve exact edition matches in editionsIds, and use GameList for manual picks.
  >
  > Reuse one library snapshot through reviewed and automatic syncs, updating it only after successful saves and carrying the prepared wishlist into the outgoing step.
  >
  > Tests cover category filtering, merged editions, explicit IDs, asynchronous manual picks and library snapshot reuse.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7fd26695bedc9984d53fc46e972c06d00b033aac"><code>7fd2669</code></a> <b>social:</b> 🐛 show the empty state when no activity verb is known</summary>

  > Base the empty checks on the activities with a known verb, so a page of only unsupported verbs shows the empty state instead of a blank list. Resolve the verb once in the callers and pass it to ActivityItem instead of dropping the row inside it.
  >
  > Rows without a target are no longer clickable, and paginated lists keep the last loaded row as a middle segment until the end is reached.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1d23acffefb489e2ad747252a68a5cf3284ddb29"><code>1d23acf</code></a> <b>ui:</b> 🐛 show the section glyph while a remote logo loads</summary>

  > Use the vector glyph as the loading placeholder too, instead of a square container with a spinner inside the shaped icon, and mark the logo as decorative.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/02dba70efc159d93bdc43552b569937ce3abc763"><code>02dba70</code></a> <b>sync:</b> 🐛 keep wishlist push rows in place while toggling</summary>

  > Sort the initially selected games first only when the screen opens, so toggling a row no longer moves it under the pointer.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/36e8895e8ed0ca45904a742b4d4b07a4635276e9"><code>36e8895</code></a> <b>sync:</b> 🐛 keep the requested fields in matcher queries</summary>

  > igdbclient's fields() replaces the field list, so the separate identity-fields call dropped name, slug, cover and platforms from every matcher query. Store-id and slug matches, previews and outgoing names came back empty. Pass the identity fields in the same fields() call.
  >
  > The new test records the matcher's queries, since the fake IGDB clients ignore them.

  </details>
- [`f96a62f`](https://github.com/gamerlogue/app/commit/f96a62f5316bba150a0806387b540e44ddd6beab) **sync:** 🐛 stop tracker syncs on failed reads and unapproved writes
- <details><summary><a href="https://github.com/gamerlogue/app/commit/bf4c59763518501762b9dfe295c51d8c3b17dcff"><code>bf4c597</code></a> <b>ui:</b> 🐛 space the profile tabs&#x27; segmented lists from the edges</summary>

  > Activity, reviews and lists get a top and bottom gap, so the lists no longer touch the tabs or the screen's bottom edge.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a317a3acfd4aa9370061b5c09f49bfe704a5e70f"><code>a317a3a</code></a> <b>sync:</b> 🐛 hide the WebView sheet during the wishlist review</summary>

  > Dropping the peek height to 0 removed the partially-expanded anchor while the sheet was animating to it, crashing
  > BottomSheetScaffold with AnchoredDraggableUninitializedException.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b07222b28b4fecec4636023bc30bbc16e3a38039"><code>b07222b</code></a> <b>sync:</b> 🐛 add Backloggery games on Quest and Series X|S and keep pushing after a new platform</summary>

  > IGDB names platforms Backloggery splits or merges differently (Meta Quest 3,
  > Xbox Series X|S): map them, preferring the one the user already registered.
  > add_user_platform and add_game answer `{ msg, payload }` without `status`, so a
  > successful platform registration was taken for a rejection and the next game on
  > it failed the whole push with HTTP 400. Dropped additions are now logged.

  </details>
- [`911b164`](https://github.com/gamerlogue/app/commit/911b164931239bcbfe2e292b49cdab91917f70f5) **library:** 🐛 title the add-to-library sheet with the base game for editions
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3b8104d210c8cc7862ec2d30eb3003e91d120537"><code>3b8104d</code></a> <b>list:</b> 🐛 group a game&#x27;s variants by type in the variant picker</summary>

  > Everything that wasn't an edition was listed under "DLCs & Expansions", so an
  > expanded game, a standalone expansion or a remaster with a parent game read as
  > a DLC. Each variant now sits under its IGDB game type.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/79125bb18e6135fc588eeb5df5d75768087af02a"><code>79125bb</code></a> <b>discover:</b> 🐛 keep expansions and expanded games in recently released</summary>

  > Recently released dropped every game with a parent game, while upcoming and
  > the game lists only drop editions, bundles and minor add-ons: an expanded game
  > showed up as upcoming and vanished once out. Both sections now use the same
  > rule.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/651511732abd67eb8ac49f0a9c05006afdf1bd75"><code>6515117</code></a> <b>sync:</b> 🐛 keep the copy button on the right of the technical details</summary>

  > TooltipBox applies its modifier to an inner Box, so the caller's align
  > was dropped and the button ended up on the left.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/71bbf856d01ed1e056a18e7559891f5a44e8ae99"><code>71bbf85</code></a> <b>ui:</b> 🐛 keep the ripple when toggling a collapsible section</summary>

  > The section header got new shapes whenever it expanded or collapsed,
  > and M3 rebuilds a list item's ripple when its shapes change, so the
  > toggling tap's ripple was cancelled in the import, wishlist push and
  > sync report previews. The header now keeps one shapes instance and
  > morphs its bottom corners.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/52b036bdcb0400289cff88c74a070b8d3fa207a4"><code>52b036b</code></a> <b>ui:</b> 🐛 keep the variant sheet under the finger while dragging it down</summary>

  > A sheet almost as tall as the screen padded the status bar minus its own offset, so dragging it from the content
  > changed its height, moved its anchors and snapped it back to Expanded every ~100px. A fixed status bar margin
  > outside the sheet keeps its height stable.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/581cf16db8b28d35f980d70f069100e580c33dac"><code>581cf16</code></a> <b>sync:</b> 🐛 forget tracker games removed from both sides</summary>

  > The last-synced state only ever grew, so a game removed from both
  > Gamerlogue and the tracker stayed in it: re-added later on one side, it
  > read as removed from the other and never synced again. Games gone from
  > both sides (unconfirmed tracker rows count as present) now leave it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4c988c38aecc8359ac19477e81505436e347d432"><code>4c988c3</code></a> <b>sync:</b> 🐛 read every Backloggd shelf and set shelves instead of toggling them blindly</summary>

  > The owned read only paged /u/<user>/games/, which lists the played shelf alone,
  > and looked for the shelf flags on the #preloaded-log wrapper, where they no
  > longer are. Playing and backlog games looked missing, and pushing them sent a
  > POST /log/ that toggles the shelf, switching it off when it was already on.
  >
  > Owned reads now also page /playing/ and /backlog/ and read the flags from the
  > [data-log-id] child. Writes go through __blSet, which checks the `action` the
  > endpoint answers and flips a wrong-way toggle back, and switches the new shelf
  > on before the old one off so a game is never left on none. __glFetchDoc fails
  > on an Anubis challenge page, which answers 200, instead of reading it as empty.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9c57536ac4139e93480312a71b39bc939870ae3b"><code>9c57536</code></a> <b>ui:</b> 🐛 keep the end of every screen clear of the system navigation bar</summary>

  > With the app's bottom bar hidden (Linked Services, Appearance, the sync
  > flows) or replaced by a rail, nothing kept clear of the system navigation
  > bar, so the last items and the bottom buttons ended up under it. Scrolling
  > content now still runs behind the bar but ends above it, and fixed bottom
  > buttons sit above it. Appearance also scrolls now, since it overflows in
  > landscape.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/98e65d79ea6c416a27e9c877776a930090b63af1"><code>98e65d7</code></a> <b>sync:</b> 🐛 write the GOG wishlist again and read the Epic one</summary>

  > GOG moved its wishlist calls under /user/wishlist/ (the old /wishlist/add
  > answers 404), so pushes went nowhere; a game now counts as added only when
  > the wishlist GOG answers has it. Epic no longer answers its wishlist query as
  > plain text, so the read always found no games: it now sends the store's own
  > persisted getWishlist query and names each offer from the catalog, and throws
  > when the query fails instead of reading an empty wishlist.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/85083af46ea1366fde021f34a661d7c641bd2e2c"><code>85083af</code></a> <b>sync:</b> 🐛 confirm a PlayStation wishlist push on the game&#x27;s own toggle</summary>

  > A store page carries other editions' wishlist toggles and hidden duplicates,
  > so any "remove from wishlist" button could pass a push that did nothing. The
  > push now clicks and checks only the toggle whose telemetry names the product
  > or concept of the page.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9b3c508c89c9e5fa99a9100f723fe487b3621d28"><code>9b3c508</code></a> <b>sync:</b> 🐛 push to the Xbox wishlist whatever the store language</summary>

  > The add control has no stable selector, only a localized label, and outside
  > English it doesn't say "wishlist" ("Aggiungi … all'elenco preferenze"), so
  > pushes found nothing to click. Pushes now open the en-US store page (the
  > wishlist is the account's) and count as done once the add control leaves the
  > page, which is what it does after adding.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/cfe029a187ace834ab3d9852827a1396f41c8a5c"><code>cfe029a</code></a> <b>sync:</b> 🐛 push to the Nintendo wishlist through the European eShop</summary>

  > IGDB links US store pages and eShop ids are per region, while the push built a
  > region-less eShop link that no longer opens, so nothing was ever added. A push
  > now finds the game by exact name in Europe's eShop search (off-WebView, it
  > sends no CORS headers) and opens its page for the app's country and language,
  > where the wishlist toggle is clicked and its label checked. European accounts
  > only for now; the resolve-by-name write replaces the page-to-page one.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f7f2a520994994b3292b7ed980c355c0b5d3234f"><code>f7f2a52</code></a> <b>sync:</b> 🐛 push to the Xbox wishlist from microsoft.com store links too</summary>

  > IGDB links some games to microsoft.com, where the en-US rewrite didn't apply,
  > so the push opened a localized page whose add control it can't recognise. The
  > push URL is now rebuilt from the product id on xbox.com's en-US store, which
  > ignores the slug.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9d216d011748b8d7d77716a281702fec85fac2ca"><code>9d216d0</code></a> <b>sync:</b> 🐛 pick the remembered Epic account without asking</summary>

  > With a session, Epic's login is now an account picker (id/login/switch-account)
  > whose accounts are #account-<id> tiles with no "Continue" button, so the
  > auto-click found nothing and every flow waited for the user. The tile is now
  > clicked when it's the only account; with several, picking stays the user's.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/641fc69eec53c7b33bc198d59aaaf20adac2bde5"><code>641fc69</code></a> <b>sync:</b> 🐛 push to the Nintendo wishlist in the account&#x27;s region and by near names</summary>

  > The eShop page was built from the app locale, which needn't be the account's
  > country, and only a title equal to the game's name was accepted. The account's
  > country and language now come from the eShop session (/api/auth/session); a
  > non-European account skips its games as UNSUPPORTED_ACCOUNT instead of opening
  > pages of another region. The search runs in English (ids are shared across
  > Europe, and IGDB names are English) and, with no exact title, takes the only
  > one a typo or accent away, never one with a word or number more.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0b7903e092c4323307a5e64600791724197a1bc2"><code>0b7903e</code></a> <b>sync:</b> 🐛 inject the JS bridge with every step</summary>

  > compose-webview defines window.GlBridge from a LaunchedEffect keyed on the
  > loading state. A page that loads before composition sees it start (Epic's
  > id/api/redirect JSON) leaves the state at Finished, so the bootstrap isn't run
  > again and the step waited 20 s for a bridge that never came, failing the
  > library import now and then. The session now runs the bridge's own bootstrap
  > (idempotent) before each step's script.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5597601b1a5972057fd5b543bb23335a9a154586"><code>5597601</code></a> <b>sync:</b> 🐛 read the Epic wishlist query hash off the wishlist page</summary>

  > The persisted getWishlist query's hash was a constant, so the wishlist read and
  > removal broke whenever Epic changed the query. Both now open the wishlist page,
  > whose server-rendered React Query state keys the store's own query by its hash,
  > and use that one; the constant is only a fallback.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c2a4d7810ec536e25e237889609aae1f1ab89f46"><code>c2a4d78</code></a> <b>sync:</b> 🐛 stop the page script of a cancelled step too</summary>

  > A step ended by cancellation left its script running in the page, still
  > acting on it when the next step or service loaded. Both sessions now set
  > window.__glCancel whenever the step ends without a reply, not only on the
  > idle timeout.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3d8c62913de621266387e40289f7b2eb098100ec"><code>3d8c629</code></a> <b>sync:</b> 🐛 don&#x27;t count an Xbox or Ubisoft wishlist removal the page can&#x27;t see</summary>

  > Both took a game missing from the wishlist page for one already removed, so
  > selectors the page no longer matched reported every removal as done while the
  > games stayed listed. A missing game now counts as removed only if the page lists
  > other games; with none recognised, the removal fails.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6dedf3f1b39f004ef6b12b1e21f354797eeca488"><code>6dedf3f</code></a> <b>sync:</b> 🐛 tell an IGDB that didn&#x27;t answer from games with no match</summary>

  > When the IGDB server couldn't be reached, the name search returned nothing, so
  > an import listed every game as "No match found" and a sync went on with no
  > matches at all. The matcher now throws IgdbUnavailableException when a name
  > search gets no answer: the import marks the games still searching as "IGDB
  > search failed" (cleared by a manual pick), and syncs fail and are recorded as
  > such.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/097c4d69166fc4700d6e2148dc449c2126bacbbb"><code>097c4d6</code></a> <b>stash:</b> 🐛 end the games read at the paginator&#x27;s 404</summary>

  > Past the last page Stash answers 404, which failed the whole library
  > read (seen live at page 20 of a 560-game profile). A 404 after the
  > first page now ends the read, as Backloggd's does.

  </details>

### ⚡ Performance Improvements

- <details><summary><a href="https://github.com/gamerlogue/app/commit/30943e73f89db67e33897d0b1bf64216fc32b950"><code>30943e7</code></a> <b>sync:</b> ⚡️ overlap the name-search batches</summary>

  > Batch starts stay spaced to respect IGDB's rate limit, but a batch no longer waits for the previous one's response.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/bd64ed15514668bb58e92c270183590dfed49f2c"><code>bd64ed1</code></a> <b>sync:</b> ⚡️ speed up the wishlist push preparation</summary>

  > - Fetch the library pages four at a time once the first page reports the total.
  > - Skip the store page lookup for wishlist writes by name, IGDB id or game, which never open one.
  > - Fetch games by id up to IGDB's page size per request.

  </details>

### ♻️ Code Refactoring

- <details><summary><a href="https://github.com/gamerlogue/app/commit/773497fa6441241e2d54d3bad144f53704ac1dad"><code>773497f</code></a> <b>sync:</b> ♻️ keep the screen on with Compose&#x27;s keepScreenOn modifier</summary>

  > Replace the KeepScreenOn expect/actual with Modifier.keepScreenOn() on the sync sheet. The built-in modifier reference-counts its users, while the old hook cleared the view flag unconditionally on dispose, and it is already a no-op off Android.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/eb76853d77b746f83d6384735857e260bb0e41c1"><code>eb76853</code></a> <b>ui:</b> ♻️ make the collapsible sections generic over their rows</summary>

  > The import preview's collapsible segmented sections take a row composable and a row key, so other
  > review lists can reuse them.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/cbed826f619f01bb532c12fc71c4a9bd29aa95fb"><code>cbed826</code></a> <b>ui:</b> ♻️ move collapsible sections to a shared layout component</summary>

  > collapsibleSection, its header (now CollapsibleSectionHeader) and
  > ExpandArrow leave the library import preview for
  > ui/components/layout, next to the collapsible header shapes the linked
  > services list uses, since the wishlist push and the sync report use
  > them too.

  </details>
- [`05eff41`](https://github.com/gamerlogue/app/commit/05eff419c1e9dd11d34a494fc101405e27f5cf33) **ui:** ♻️ extract the error sheet's tip box into a shared HintCard
- <details><summary><a href="https://github.com/gamerlogue/app/commit/cec9b7bbbb1b51291fbf0c368f220790ae89cb35"><code>cec9b7b</code></a> <b>core:</b> ♻️ say what changed when notifying a library change</summary>

  > `LibraryChanges.notifyChanged` now takes a `LibraryChange`: `Saved` with the
  > entry's new status for a save the user made, `Other` for a removal, a review
  > or a sync's own writes. Existing collectors still only refresh; the status lets
  > a background sync tell which services a change should be pushed to.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fe4f419917d0416dc3e7b268124f0e6b0b8ec91a"><code>fe4f419</code></a> <b>sync:</b> ♻️ keep the sync state in DataStore instead of the settings</summary>

  > The library and wishlist baselines, the match picks and the sync history
  > grew with the libraries past what a settings value holds (8 KB per value
  > in the desktop Preferences). Each is now a JSON document in a DataStore,
  > opened through SyncStorage: app files on Android, the per-user data
  > directory on desktop, localStorage on the web.
  >
  > An unreadable document now fails with a CorruptionException instead of
  > reading as an empty baseline, which a sync would take for a first one.
  > The old settings keys are not migrated.

  </details>

### 📝 Docs changes

- [`8d71014`](https://github.com/gamerlogue/app/commit/8d710146a460f2a3c2c25d53a46d3ab707885f36) 📝 document the local setup in the README and the current release flow
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1e24633e04e916db394ed1fccd513b0348dc92f2"><code>1e24633</code></a> 📝 rename the README to README.md and document the project</summary>

  > - Rename README.MD to README.md.
  > - Document the requirements, local setup, backend configuration, run and packaging commands, and checks.
  > - Describe the release flow and add the icon credits.

  </details>
- [`a7eee63`](https://github.com/gamerlogue/app/commit/a7eee6395434883dd26a58ab7e199a2591cf825e) 📝 explain the Firebase setup for push notifications in the README
- [`16a18de`](https://github.com/gamerlogue/app/commit/16a18de0eb04d06f0378bd02eb01df7c1d6896bd) 📝 describe the background sync queue and its controls
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3d479521ce4b5276f8fd756a58f95fc443eb1118"><code>3d47952</code></a> 📝 describe the notification channels and the new notification types</summary>

  > AGENTS.md covers LocalNotifier, the system channels in place of
  > in-app settings, and the reminders. CONTRACTS.md specifies what the
  > backend still has to implement: the mention and followed_user_activity
  > types, and the channel_id, type and notification_id each push carries.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/590c63af1baff4db209acc16137c187984fbe067"><code>590c63a</code></a> 📝 describe the release reminders and the badge_earned notification</summary>

  > AGENTS.md covers what ReleaseReminders tells. CONTRACTS.md adds the
  > badge_earned type, for the server to implement, and maps it to the
  > "badges" push channel.

  </details>
- [`628bcaa`](https://github.com/gamerlogue/app/commit/628bcaa60ce4313352cff6973c490ec5fc53826d) 📝 describe the review import from linked services
- [`e3ac6e6`](https://github.com/gamerlogue/app/commit/e3ac6e63821eff7e5aba5860e78318f5c1048c28) 📝 list the services that import reviews
- [`7985efc`](https://github.com/gamerlogue/app/commit/7985efcb778b629b21118b06fdd1556914e56d91) 📝 describe the review sync
- [`2a56064`](https://github.com/gamerlogue/app/commit/2a56064af5be4d9059fdc1cd030fb39d7297ee7e) 📝 describe the Xbox, PlayStation and Epic reviews
- [`609ee3d`](https://github.com/gamerlogue/app/commit/609ee3d7e99a0b5dc8deb55dcc9dc1e5751f46a0) 📝 describe the Metacritic and OpenCritic review services
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8f88acd10c047086cbb2dc68861d49dd0a897b4c"><code>8f88acd</code></a> 📝 describe the review site scores</summary>

  > Adds the games/{id}/review_scores contract, as the backend implements it,
  > and the ratings section's groups and links to AGENTS.md.

  </details>

### ✅ Tests

- <details><summary><a href="https://github.com/gamerlogue/app/commit/30c53904345e45254f4111c0836185aa26b499a0"><code>30c5390</code></a> <b>game:</b> ✅ expect the collection fields the detail query asks for</summary>

  > The collection carousels added collections.type.name and the games'
  > game_type and version_parent to the detail query; the pinned field list
  > missed them.

  </details>

### 👷 Building scripts changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/ce08b3a9ec84004175968191471ded11903adf43"><code>ce08b3a</code></a> <b>dependencies:</b> 🔧 update Gradle and library versions</summary>

  > - Upgraded Gradle from 9.8.1 to 9.8.2 for improved performance and stability.
  > - Updated various library versions to their latest releases for better compatibility and features.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/bc07f6e3b0e643144bd96350f3e3868206585e70"><code>bc07f6e</code></a> 🔧 load the git semver plugins once in the root project</summary>

  > androidApp and desktopApp loaded the plugins in separate classloaders, so
  > the shared GitRepositoryStateService crossed them and failed with a
  > ClassCastException once both depended on the same base plugin.

  </details>
- [`902c2f5`](https://github.com/gamerlogue/app/commit/902c2f531cda391f8f2857b7325ca6a426ac2efa) **deps:** ⬆️ update dependencies and Gradle to 9.9.1
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f3f7d2e1f8fc4c33d4663368f4440ff065abbd10"><code>f3f7d2e</code></a> 🔧 point the Compose dev repository to packages.jetbrains.team</summary>

  > maven.pkg.jetbrains.space is gone with JetBrains Space: Gradle failed on the unreachable host before trying the next repositories.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f215737e3437fe4670a05caa12ab45a8b10edb3b"><code>f215737</code></a> 🔧 give the web webpack tasks an 8 GB Node heap</summary>

  > The production minifier of the Kotlin/JS bundle ran out of memory with the default heap and with 4 GB.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fcc06a5b44e48817602124ecd3936f018b0d6374"><code>fcc06a5</code></a> 📌 commit the Kotlin&#x2F;JS yarn lockfiles</summary>

  > The transitive npm dependencies of the web build (webpack's minimizer, terser) floated on each CI run.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b85e562aecd64a17da16aa4d4fd1214605e72e5e"><code>b85e562</code></a> <b>deps:</b> Bump the github-actions group with 4 updates</summary>

  > Bumps the github-actions group with 4 updates: [maicol07/actions/.github/workflows/security.yml](https://github.com/maicol07/actions), [maicol07/actions/.github/workflows/commit-lint.yml](https://github.com/maicol07/actions), [maicol07/actions/.github/workflows/gradle.yml](https://github.com/maicol07/actions) and [maicol07/actions/.github/workflows/release.yml](https://github.com/maicol07/actions).
  >
  >
  > Updates `maicol07/actions/.github/workflows/security.yml` from 1 to 2
  > - [Release notes](https://github.com/maicol07/actions/releases)
  > - [Commits](https://github.com/maicol07/actions/compare/v1...v2)
  >
  > Updates `maicol07/actions/.github/workflows/commit-lint.yml` from 1 to 2
  > - [Release notes](https://github.com/maicol07/actions/releases)
  > - [Commits](https://github.com/maicol07/actions/compare/v1...v2)
  >
  > Updates `maicol07/actions/.github/workflows/gradle.yml` from 1 to 2
  > - [Release notes](https://github.com/maicol07/actions/releases)
  > - [Commits](https://github.com/maicol07/actions/compare/v1...v2)
  >
  > Updates `maicol07/actions/.github/workflows/release.yml` from 1 to 2
  > - [Release notes](https://github.com/maicol07/actions/releases)
  > - [Commits](https://github.com/maicol07/actions/compare/v1...v2)
  >
  > ---
  > updated-dependencies:
  > - dependency-name: maicol07/actions/.github/workflows/security.yml
  >   dependency-version: '2'
  >   dependency-type: direct:production
  >   update-type: version-update:semver-major
  >   dependency-group: github-actions
  > - dependency-name: maicol07/actions/.github/workflows/commit-lint.yml
  >   dependency-version: '2'
  >   dependency-type: direct:production
  >   update-type: version-update:semver-major
  >   dependency-group: github-actions
  > - dependency-name: maicol07/actions/.github/workflows/gradle.yml
  >   dependency-version: '2'
  >   dependency-type: direct:production
  >   update-type: version-update:semver-major
  >   dependency-group: github-actions
  > - dependency-name: maicol07/actions/.github/workflows/release.yml
  >   dependency-version: '2'
  >   dependency-type: direct:production
  >   update-type: version-update:semver-major
  >   dependency-group: github-actions
  > ...

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/032e79f00169c5b410ef34722ba4e0565f96fbd4"><code>032e79f</code></a> <b>deps:</b> Bump the gradle group across 1 directory with 7 updates</summary>

  > Bumps the gradle group with 7 updates in the / directory:
  >
  > | Package | From | To |
  > | --- | --- | --- |
  > | [gradle-wrapper](https://github.com/gradle/gradle) | `9.9.1` | `9.9.2` |
  > | [com.github.alorma.compose-settings:ui-tiles](https://github.com/alorma/Compose-Settings) | `3.4.0` | `3.5.0` |
  > | [com.github.alorma.compose-settings:ui-tiles-extended](https://github.com/alorma/Compose-Settings) | `3.4.0` | `3.5.0` |
  > | [com.github.alorma.compose-settings:ui-tiles-expressive](https://github.com/alorma/Compose-Settings) | `3.4.0` | `3.5.0` |
  > | [com.github.alorma.compose-settings:ui-tiles-extended](https://github.com/alorma/Compose-Settings) | `3.4.0` | `3.5.0` |
  > | [com.github.alorma.compose-settings:ui-tiles-expressive](https://github.com/alorma/Compose-Settings) | `3.4.0` | `3.5.0` |
  > | com.android.application | `9.5.2` | `9.5.3` |
  > | com.android.kotlin.multiplatform.library | `9.5.2` | `9.5.3` |
  > | com.android.kotlin.multiplatform.library | `9.5.2` | `9.5.3` |
  > | [com.google.devtools.ksp](https://github.com/google/ksp) | `2.3.12` | `2.3.14` |
  >
  >
  >
  > Updates `gradle-wrapper` from 9.9.1 to 9.9.2
  > - [Release notes](https://github.com/gradle/gradle/releases)
  > - [Commits](https://github.com/gradle/gradle/compare/v9.9.1...v9.9.2)
  >
  > Updates `com.github.alorma.compose-settings:ui-tiles` from 3.4.0 to 3.5.0
  > - [Release notes](https://github.com/alorma/Compose-Settings/releases)
  > - [Commits](https://github.com/alorma/Compose-Settings/compare/3.4.0...3.5.0)
  >
  > Updates `com.github.alorma.compose-settings:ui-tiles-extended` from 3.4.0 to 3.5.0
  > - [Release notes](https://github.com/alorma/Compose-Settings/releases)
  > - [Commits](https://github.com/alorma/Compose-Settings/compare/3.4.0...3.5.0)
  >
  > Updates `com.github.alorma.compose-settings:ui-tiles-expressive` from 3.4.0 to 3.5.0
  > - [Release notes](https://github.com/alorma/Compose-Settings/releases)
  > - [Commits](https://github.com/alorma/Compose-Settings/compare/3.4.0...3.5.0)
  >
  > Updates `com.github.alorma.compose-settings:ui-tiles-extended` from 3.4.0 to 3.5.0
  > - [Release notes](https://github.com/alorma/Compose-Settings/releases)
  > - [Commits](https://github.com/alorma/Compose-Settings/compare/3.4.0...3.5.0)
  >
  > Updates `com.github.alorma.compose-settings:ui-tiles-expressive` from 3.4.0 to 3.5.0
  > - [Release notes](https://github.com/alorma/Compose-Settings/releases)
  > - [Commits](https://github.com/alorma/Compose-Settings/compare/3.4.0...3.5.0)
  >
  > Updates `com.android.application` from 9.5.2 to 9.5.3
  >
  > Updates `com.android.kotlin.multiplatform.library` from 9.5.2 to 9.5.3
  >
  > Updates `com.android.kotlin.multiplatform.library` from 9.5.2 to 9.5.3
  >
  > Updates `com.google.devtools.ksp` from 2.3.12 to 2.3.14
  > - [Release notes](https://github.com/google/ksp/releases)
  > - [Commits](https://github.com/google/ksp/compare/2.3.12...2.3.14)
  >
  > ---
  > updated-dependencies:
  > - dependency-name: gradle-wrapper
  >   dependency-version: 9.9.2
  >   dependency-type: direct:production
  >   update-type: version-update:semver-patch
  >   dependency-group: gradle
  > - dependency-name: com.github.alorma.compose-settings:ui-tiles
  >   dependency-version: 3.5.0
  >   dependency-type: direct:production
  >   update-type: version-update:semver-minor
  >   dependency-group: gradle
  > - dependency-name: com.github.alorma.compose-settings:ui-tiles-extended
  >   dependency-version: 3.5.0
  >   dependency-type: direct:production
  >   update-type: version-update:semver-minor
  >   dependency-group: gradle
  > - dependency-name: com.github.alorma.compose-settings:ui-tiles-expressive
  >   dependency-version: 3.5.0
  >   dependency-type: direct:production
  >   update-type: version-update:semver-minor
  >   dependency-group: gradle
  > - dependency-name: com.github.alorma.compose-settings:ui-tiles-extended
  >   dependency-version: 3.5.0
  >   dependency-type: direct:production
  >   update-type: version-update:semver-minor
  >   dependency-group: gradle
  > - dependency-name: com.github.alorma.compose-settings:ui-tiles-expressive
  >   dependency-version: 3.5.0
  >   dependency-type: direct:production
  >   update-type: version-update:semver-minor
  >   dependency-group: gradle
  > - dependency-name: com.android.application
  >   dependency-version: 9.5.3
  >   dependency-type: direct:production
  >   update-type: version-update:semver-patch
  >   dependency-group: gradle
  > - dependency-name: com.android.kotlin.multiplatform.library
  >   dependency-version: 9.5.3
  >   dependency-type: direct:production
  >   update-type: version-update:semver-patch
  >   dependency-group: gradle
  > - dependency-name: com.android.kotlin.multiplatform.library
  >   dependency-version: 9.5.3
  >   dependency-type: direct:production
  >   update-type: version-update:semver-patch
  >   dependency-group: gradle
  > - dependency-name: com.google.devtools.ksp
  >   dependency-version: 2.3.14
  >   dependency-type: direct:production
  >   update-type: version-update:semver-patch
  >   dependency-group: gradle
  > ...

  </details>

### 👷 CI changes

- [`fd79d24`](https://github.com/gamerlogue/app/commit/fd79d24defaaba4911698ce11537fcf2fdeba56c) 👷 move the CI to the maicol07/actions reusable workflows
- [`e08bff6`](https://github.com/gamerlogue/app/commit/e08bff6bca542dc426ed29a52f35b6a548bee480) 👷 add the quality jobs
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e5fef2f8d4f9afacf7cb7155d023d977dff05c69"><code>e5fef2f</code></a> 👷 create google-services.json from a secret and drop the unused URL properties</summary>

  > The backend and IGDB URLs are runtime settings now, so local.properties only needs APP_ENV.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4fee3fa721321f65ff3750ce61b1fef89d7460bc"><code>4fee3fa</code></a> 👷 use the default semver release tag pattern</summary>

  > The 0.1-0.5 tags are now 0.1.0-0.5.0.

  </details>

### Other changes

- [`dc27c2b`](https://github.com/gamerlogue/app/commit/dc27c2b70d62e9e366126ffb47ecd94613411e1e) 🔧 skip the release commits in the changelog
- [`b9cbded`](https://github.com/gamerlogue/app/commit/b9cbdedab98942b25f7cd783df4a7a2ccd52f149) 🔧 add google-services.json to .gitignore to prevent accidental commits

### 🔀 Pull Requests

- [`ca4307c`](https://github.com/gamerlogue/app/commit/ca4307c7cb46bafb153896b79a69b4fdcff432ea) Merge pull request #24 from gamerlogue/dependabot/github_actions/github-actions-303d391983
- [`6b9a400`](https://github.com/gamerlogue/app/commit/6b9a4005d3eff0439da1a45816507c76da84a248) Merge pull request #25 from gamerlogue/dependabot/gradle/gradle-a2b168faad

<a name="0.7.0"></a>
## [0.7.0](https://github.com/gamerlogue/app/compare/0.6.1...0.7.0)

> Released on October 24, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/1ff785039e94735f7354d8f3297c8836b784a957"><code>1ff7850</code></a> <b>igdb:</b> ✨ accept JSON alongside protobuf from the IGDB proxy</summary>

  > igdbclient only accepts application/protobuf, so backend errors came back
  > as HTML. Appending application/json lets them come back as JSON.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/91c60f9f4fd9828177dbcc460c182b3e592addd9"><code>91c60f9</code></a> <b>calendar:</b> ✨ add the upcoming releases timeline</summary>

  > The Calendar tab now shows a vertical timeline of upcoming releases from
  > today on: one node per release day, with its games as covers, under
  > pinned month headers. Today's node is highlighted.
  >
  > - The top bar opens the game list filters (sort, release status and time
  >   to beat excluded, since the timeline is always in release order) and a
  >   date picker that scrolls the timeline to the chosen day, loading the
  >   days in between first; past days cannot be picked.
  > - "Only my backlog" restricts the timeline to the backlog's upcoming
  >   games, fetched in one go through chunked multiqueries so a large
  >   backlog still fits IGDB's query limits.
  > - The searchable filter options moved out of GameListViewModel into a
  >   shared FilterOptions, and the filter sheet takes a scope instead of a
  >   library flag, so both screens host the same sheet.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/31116459b599fc12e0e80c803a9d4fc289f92761"><code>3111645</code></a> <b>calendar:</b> ✨ keep the backlog filter in sync and remember it</summary>

  > - The "only my backlog" choice is saved and restored the next time the
  >   calendar opens.
  > - Adding, editing or removing a library entry (from a game page, the add
  >   to library sheet or a linked service import) now refreshes the
  >   backlog timeline in place, keeping its scroll position, instead of
  >   showing stale releases until the app restarts.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/664aa596471080b1b623c10f3b2178eee6565fed"><code>664aa59</code></a> <b>social:</b> ✨ add the data layer of profiles and social features</summary>

  > - Schemas for users, lists and their games, comments, reactions,
  >   follows, blocks, reports, activities and notifications, with the
  >   review's likes, comments and spoiler flag on library entries.
  > - ProfileApi for what is not a plain resource call (statistics, list
  >   reorder, follows and blocks lookups, reactions, notifications, account
  >   export and deletion), and IgdbLookup to cache the games and platforms
  >   shown next to backend ids.
  > - PageLoader for page-based infinite lists; its refresh keeps what is on
  >   screen until the first page replaces it.
  > - UnreadNotifications, the unread count shared by every top bar.
  > - safeRequest overloads that skip the global error report for the
  >   refusals a screen shows itself (a private profile, a block).
  > - Store syncs save their entries as one import batch, so the server
  >   folds them into one activity.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/61d7a199f2e2cdeda1865ed3eb52b5a7b6ceabbe"><code>61d7a19</code></a> <b>i18n:</b> 🌐 add the English and Italian texts of the social screens</summary>

  > Profiles and their tabs, follows and blocks, lists, comments with their
  > formatting and confirmations, reactions and the emoji picker, the global
  > search, notifications, activities and account export or deletion.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/615ad694bee314749d02132a59ee86adff81c208"><code>615ad69</code></a> <b>ui:</b> ✨ add the shared social components and a global notifications bell</summary>

  > - Every top bar of a signed-in user, the search bar and the game page
  >   included, shows the notifications bell with the unread count.
  > - AppTopBar takes an optional subtitle.
  > - User avatars and rows: a picture that is not a web address, or that
  >   fails to load, falls back to the initial on a color picked by the
  >   name; failed remote images are logged with their URL.
  > - Like button, spoiler reveal (now also for rich content), review card
  >   and report dialog, with loading states on the like.
  > - LoadMoreEffect for the infinite lists.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a6f5522d3bed548c5b4d52608e4615a2144db4c6"><code>a6f5522</code></a> <b>library:</b> ✨ put the owned platforms first and mark review spoilers</summary>

  > The add to library sheet lists the game's platforms with the ones set as
  > owned in the profile first and highlighted, and the review can be marked
  > as a spoiler.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/93af66a9766eb246b7ad3621f641cd4508b74252"><code>93af66a</code></a> <b>settings:</b> ✨ export or delete the account</summary>

  > The settings let the user download their data as a file and delete the
  > account for good, after a confirmation; deleting forgets the local
  > session since the server has already revoked it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/394b608ed39b569919dccfa2e0730fa26d1e879f"><code>394b608</code></a> <b>social:</b> ✨ add comments, lists, users, notifications and the activity feed</summary>

  > - Reviews and lists have threaded comments: written with a rich text
  >   editor (bold, italic, strikethrough, code, links, lists) and saved as
  >   Markdown, marked as spoilers from the composer's menu, edited or
  >   deleted after a confirmation. Reply, edit, delete and report are icon
  >   buttons, and every request shows its progress.
  > - Reactions are Noto emoji, animated once, picked from a sheet that puts
  >   the animated ones first (with play/pause), then every group, with a
  >   search.
  > - Comments, replies, the composer's states and the reaction counts move
  >   in and out with the motion scheme's springs.
  > - A list's page has its games count as subtitle, the like at the top,
  >   and a floating button to comment or, for the owner, to add games
  >   picked in the game list; the composer rises only while writing. The
  >   owner reorders games by dragging (with move up/down for accessibility)
  >   and edits the note or removes a game from the row's buttons; editing,
  >   with deletion in the same dialog, is the bar's only action.
  > - Lists can be private or ranked, each option explained in the form.
  > - Followers, following and blocked users, notifications (marking them
  >   read updates the bell) and the activity feed.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b463839776b1d5cff6963c239363faf8cf1faf8a"><code>b463839</code></a> <b>list:</b> ✨ pick games from the game list and search users from Discover</summary>

  > - The game list can be opened to pick games for another screen: a tap
  >   hands one back, or covers are selected (shrinking with a check) and
  >   confirmed together from a floating button. The games return through
  >   GamePicks, since Navigation 3 has no result passing.
  > - The search opened from Discover looks for games, with their filters,
  >   or users, chosen with connected toggle buttons; the text carries over.
  > - The game list shows another user's library by status.
  > - Discover previews the feed of the followed users.
  > - Adding a game to a list moved to the game page's floating toolbar.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5e4af22119a8c1f480abd458884d5c62ca95daaa"><code>5e4af22</code></a> <b>profile:</b> ✨ redesign the profile in Material 3 Expressive</summary>

  > - Header: rounded banner with the avatar over it, generative placeholders
  >   (shapes and tonal gradients picked per user) when there is no banner,
  >   names with the follow action, bio, followers and following as
  >   connected tonal buttons, and the owned platforms.
  > - Tabs: activity first, the library by status for visitors, reviews,
  >   lists and statistics; the overview, showcase, badges and yearly goals
  >   are gone with their code.
  > - Statistics: the average rating as a hero number over the rating
  >   distribution as animated columns.
  > - The profile reloads whenever it shows again and on pull to refresh.
  > - Editing happens in a bottom sheet with filled fields, a save button
  >   at the end and an explanation of the platforms; the banner is an image
  >   of a game picked in the game list.
  > - The top bar has edit, settings and blocked users; the user search
  >   moved to Discover and the notifications to every top bar.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5341d2cbacaeeeafd6d1e1a4f8334bbd62705fb2"><code>5341d2c</code></a> <b>ratings:</b> ✨ show ratings on a 1–10 or 1–100 scale</summary>

  > Ratings are now written on the server's 0–100 scale (MAX_RATING): the
  > add sheet used to send 0–10, while the statistics, the histogram and the
  > "my rating" filter already assume 0–100. Entries saved on 0–10 need a
  > server-side migration.
  >
  > A setting under Appearance → Reviews picks how ratings are shown, and
  > RatingScale.format converts them wherever they appear: the add sheet,
  > review cards and detail, the activity feed, the profile statistics and
  > the library rating filter. This also fixes the average rating, which
  > "%.0f" rendered with a trailing dot ("79.").

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9d81cafb0d074331a9d31e431c1773eb4dcccec9"><code>9d81caf</code></a> <b>reviews:</b> ✨ add detailed reviews</summary>

  > A setting under Appearance → Reviews switches the add sheet to detailed
  > reviews: sections with their own rating and text, picked among the
  > predefined aspects (gameplay, story, cast, technical, audio, longevity)
  > or given a custom title. With sections, the overall rating is their mean.
  >
  > Sections are stored in rating_details as {key: {rating, review}}, the
  > contract now recorded in CONTRACTS.md, and the review detail shows them
  > under the review's spoiler flag. A basic review leaves the sections of an
  > earlier detailed one untouched. reviewSections reads the attribute
  > defensively, since the server used to send an empty one as [].

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/421da5cf87a63a2759d0debbf3315caa84516527"><code>421da5c</code></a> <b>library:</b> ✨ fold the edition picker away until needed</summary>

  > The row of edition covers took a large part of the add sheet for a
  > choice rarely changed. It is now an expandable segmented item: the
  > header sums up the picked editions, and tapping it unfolds the covers
  > under it with the motion scheme's expand and fade.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9a4ea5b02cc951d075f5d4b00ae5aeddcd088de8"><code>9a4ea5b</code></a> <b>reviews:</b> ✨ write reviews in a dedicated editor</summary>

  > A review was written in the add sheet, next to everything else the
  > sheet edits: long texts with the keyboard open and, with detailed
  > reviews, one more field per section. The new ReviewEditor screen holds
  > the rating, the sections, the text and the spoiler flag, with saving as
  > the floating toolbar's main action and a shortcut to the saved review.
  > The sheet keeps the library state, a quick rating for basic reviews and
  > a row that opens the editor: when the entry has unsaved changes, or is
  > new, it asks to save first. Saving with a status that clears the rating
  > and the review (with their likes and comments) asks for confirmation.
  >
  > Review texts, sections included, are now Markdown written with the
  > comments' rich text editor; its formatting toolbar and the Markdown
  > rendering moved to ui/components for both. The editor and the review
  > detail follow Material 3 Expressive: an overall rating badge in an
  > expressive shape that pops in and turns with the value, section cards
  > that animate in and out, and in the detail a segmented list of sections
  > with their own badges and a still wavy bar. Editing one's own review
  > moved to the detail's top bar, and the game page reloads its entry
  > whenever the library changes, so the sheet never reopens stale.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/16102ca2ea42d73a02831e8c3ca22a6a067bd3ef"><code>16102ca</code></a> <b>game:</b> ✨ show the players&#x27; reviews on the game page</summary>

  > The server now lists a game's reviews by every user
  > (filter[game_id] with filter[has_review]), the most liked first, with
  > their mean rating in meta.average_rating; CONTRACTS.md records it.
  >
  > The ratings section gains a "Gamerlogue" gauge with that mean and the
  > number of reviews, and a new reviews section below it previews the
  > signed-in user's own review followed by the three most liked, each
  > opening its detail. "See all" opens the GameReviews screen, an infinite
  > list headed by the same figures. The gauges, IGDB's included, now follow
  > the rating scale picked in the settings.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/3a3e3da4fb6fc98056b85173c2ed4f063f6b11df"><code>3a3e3da</code></a> <b>web:</b> 🐛 send the Sanctum session and XSRF token to the IGDB proxy</summary>

  > The IGDB client did not carry the browser session, so every POST to
  > /api/igdb/* failed with 419. The platform session is now a plugin bound to
  > the server URL: backend requests include credentials and X-XSRF-TOKEN, other
  > hosts get neither. A 419 refreshes /sanctum/csrf-cookie and retries once.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/76c0f86eb03deac2025dcc9865eaa471d7181de8"><code>76c0f86</code></a> <b>library:</b> 🐛 stop sending the user relationship on library entry writes</summary>

  > The server assigns the owner from the authenticated token and treats
  > `user` as read-only. quickDraft and the add/edit sheet assigned it
  > anyway (sometimes as null), so spraypaintkt serialized
  > `relationships.user.data: null`, which the server used to reject with a 500.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fa840a8ea65b0cae6d1b33fc0215686f12e8b9e2"><code>fa840a8</code></a> <b>reviews:</b> 🐛 count a review made only of sections</summary>

  > hasReview only looked at the text, so a detailed review whose sections
  > carried all the content looked like no review at all: its detail said
  > it was not available and the profile cards showed an empty preview.
  > It now counts the sections too, and the cards fall back to the
  > sections' titles when there is no text.
  >
  > The profile list still relies on the server's filter[has_review], which
  > has to count rating_details as well for these reviews to show there.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6e0051fe2f01d344fadad3c90b00b127d2090e4f"><code>6e0051f</code></a> <b>reviews:</b> 🐛 count a bare rating as a review, as the server does</summary>

  > The server now counts a review whenever an entry has a text, sections
  > or just a rating: filter[has_review], review_required, reviews_count
  > and the cascade that drops likes and comments all agree, as recorded in
  > CONTRACTS.md. hasReview follows the same rule, so a rated game opens as
  > a review, the sheet offers to edit it, and saving with a status that
  > clears it still asks first. The sheet's preview falls back to its hint
  > for a review that is only a rating.

  </details>

### 💄 UI & Style

- <details><summary><a href="https://github.com/gamerlogue/app/commit/6bc09d259ae0fb52ad1ec3ebd47c8edbf7fe78bd"><code>6bc09d2</code></a> <b>ui:</b> 💄 give the remaining buttons the expressive shapes</summary>

  > The last buttons without shapes now morph on press like the others.

  </details>

### ♻️ Code Refactoring

- <details><summary><a href="https://github.com/gamerlogue/app/commit/08cf02b5c5220d5942a55644fecc829d27540216"><code>08cf02b</code></a> <b>user:</b> 🔥 drop the legacy user cache migration</summary>

  > Every cached profile has been restored, and so rewritten with the User
  > type, since the migration shipped; the store now only round-trips it.

  </details>

### 📝 Docs changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/ac924bc36ca500e65572f6988dd190efeec74ea3"><code>ac924bc</code></a> 📝 document the social API contract and its client conventions</summary>

  > docs/CONTRACTS.md describes the backend endpoints behind the profile and
  > social features: users and follows, blocks, reports, lists, comments,
  > reactions, notifications, activities, statistics and the account.
  >
  > AGENTS.md gains the client side of it: the social schemas and their
  > quirks, ProfileApi, error codes, picking games from the game list,
  > Markdown comments, the Skottie version pin Emoji.kt needs, and the
  > provider placeholder that can arrive as a picture.

  </details>

### 👷 Building scripts changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/609d1cd5b2aa449f367d392406dc7782b0116ff6"><code>609d1cd</code></a> <b>android:</b> 👷 publish release debug symbols as a CI artifact</summary>

  > Bundles native debug symbols into the release build and uploads the R8
  > mapping and native symbols as a separate artifact, kept off the release
  > because per-flavor files share names.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6caf77ff42f29e843c892e4ca106890b9791c095"><code>6caf77f</code></a> ➕ add the libraries and icons of the social screens</summary>

  > - Reorderable, to reorder a list's games by dragging.
  > - compose-rich-editor, to write comments as Markdown.
  > - Emoji.kt, for the Noto emoji of reactions and the emoji picker, with
  >   skiko-skottie: Skottie left skiko-awt in Skiko 0.152, and Emoji.kt
  >   needs it to animate on desktop and web.
  > - The Material Symbols the social screens use.

  </details>

### 👷 CI changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/b10754887989aa7afa3b8dca0204aedb2c785a4d"><code>b107548</code></a> <b>release:</b> 🐛 attach only Android and desktop builds to the release</summary>

  > Downloading every artifact also pulled in the web bundle, whose files
  > share names across directories and made the flat release upload fail.

  </details>
- [`7511e47`](https://github.com/gamerlogue/app/commit/7511e4771cdd13fc5a76306b85067625555abbb9) **release:** 👷 deploy the web app with actions/deploy-pages
- [`a124a81`](https://github.com/gamerlogue/app/commit/a124a81edd6a9cee3f696205c8921fe82674fdc2) **release:** 📦 attach the web app to the release as a single zip
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7cb7d4d80db545dd916d7e95daf398695dda149e"><code>7cb7d4d</code></a> <b>release:</b> 📦 attach per-flavor debug symbols to the release</summary>

  > Keeps the R8 mapping and native symbols of sideloaded APKs past the
  > artifact retention, one zip per flavor to avoid name clashes.

  </details>

<a name="0.6.1"></a>
## [0.6.1](https://github.com/gamerlogue/app/compare/0.6.0...0.6.1)

> Released on October 10, 2026

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/8974e158504eace16efca755b521ebb783f5ee03"><code>8974e15</code></a> <b>android:</b> 🐛 resolve the release keystore path from the root project</summary>

  > A relative ANDROID_KEYSTORE_PATH was resolved against the Gradle daemon
  > working directory instead of the repository root, so CI couldn't find
  > the keystore decoded by the workflow.

  </details>

### 👷 CI changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/adf158be062589a82ffe936d383a06920f844592"><code>adf158b</code></a> <b>android:</b> 👷 match flavored output paths when uploading artifacts</summary>

  > With the alpha/beta product flavors, APKs and bundles are written to
  > per-flavor directories, so the previous globs uploaded nothing.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/55d8eb0e9a452567a86f7492c7dfccee67e72cb4"><code>55d8eb0</code></a> <b>web:</b> 🐛 build and upload the JS distribution</summary>

  > The wasmJs target is disabled, so composeCompatibilityBrowserDistribution
  > was skipped and the upload found no files, breaking the Pages deploy.

  </details>
- [`5280819`](https://github.com/gamerlogue/app/commit/52808192f3f623a5d6a228e66089f9bc60b04cd3) 👷 fail uploads when no artifact files are found

<a name="0.6.0"></a>
## [0.6.0](https://github.com/gamerlogue/app/compare/0.5.0...0.6.0)

> Released on October 10, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/d6d8c050601fa36e2ab3e3f8ac27491773ad0b4c"><code>d6d8c05</code></a> <b>services:</b> ✨ report what a wishlist sync actually did</summary>

  > The sync result was packed into a "wishlist:added:pushed" string that
  > nothing ever parsed — the screen only compared the field to "error" — so
  > LibrarySync.pullWishlist computed `added` for nobody and the user was never
  > told anything had happened. consumeMessage() had no callers either.
  >
  > UiState.message becomes a typed SyncOutcome (WishlistSynced(added, pushed)
  > or Failed) and the sync screen now ends on a summary when either side
  > changed, still popping straight back when the two libraries already agreed.
  >
  > pushWishlist returns how many games it sent, which is the count the user
  > cares about: the old string reported the push *candidates*, including the
  > ones already wishlisted or off-platform that it then skipped.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5f428357ad7434208c1954ae029b7ea460738ec0"><code>5f42835</code></a> <b>services:</b> 💄 redesign the store sync screen in M3 Expressive</summary>

  > Phase timeline while working, select-all and a connected medium
  > button pair on the push checklist, stat tiles on the wishlist summary,
  > a flexible top bar with the service as subtitle, and a top-aligned
  > busy notice that stays inside the collapsed WebView peek.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c468f117e1ab5e1074fd44f864678103a27b45dd"><code>c468f11</code></a> <b>list:</b> ✨ show only base games, not their editions</summary>

  > Editions are IGDB games with a `version_parent`: lists and the Discover
  > carousels now skip them, leaving them to their base game's page. The
  > library scope keeps them, so entries saved against an edition stay
  > visible.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/797b0acb9e4ccf975ae1bca86e2cfac300c3531a"><code>797b0ac</code></a> <b>list:</b> ✨ hide bundles and minor add-ons from game lists</summary>

  > Bundles, DLCs, packs and updates belong on their game's page; expansions
  > stay since they are played and tracked on their own. Picking a category
  > in the filter sheet lifts the exclusion.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d6b188db81a179bec68014bca7228c7157e1f388"><code>d6b188d</code></a> <b>game:</b> ✨ list a game&#x27;s editions on its page</summary>

  > The detail multiquery also fetches the games whose `version_parent` is
  > this one and shows them in an "Editions" carousel, now that lists no
  > longer surface them.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3fb291e4f2adbf6679d0f64c460c3f35c2db4624"><code>3fb291e</code></a> <b>library:</b> ✨ add an edition as its base game with that edition selected</summary>

  > Library entries are keyed by the base game: from an edition's page the
  > quick status buttons and the add sheet save the base game's entry with
  > the edition in `editionsIds`, and the page reads that entry.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/aa26fbda14f297544dc5d8ebf516b2b7d87b2e8d"><code>aa26fbd</code></a> <b>game:</b> ✨ show each collection in its own carousel inside a card</summary>

  > The single carousel mixing every collection's games gives way to one
  > tonal card, like the events block on Discover, listing each collection
  > with its name, localized type and games in release order, the current
  > game left out.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4986d9682d1a96a696d7d351269aa2eba5453c22"><code>4986d96</code></a> <b>game:</b> ✨ skip editions, bundles and minor add-ons in collections</summary>

  > Collections list every related release (108 for Assassin's Creed). The
  > excluded game types now live in BUNDLE_OR_ADDON_GAME_TYPES, shared by the
  > list queries and the new client-side Game.isBaseGame check.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/79b7aa260f89823382ec5e7a022a665194aa5137"><code>79b7aa2</code></a> <b>game:</b> ✨ split the links into stores and resources on one row each</summary>

  > Each group is a single connected row; the links that don't fit move to
  > a menu behind a tonal overflow button. ButtonGroup must not get a
  > minimum width: it keeps it while measuring the overflow button and
  > crashes with maxWidth < minWidth.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/939a7540f8412b03f7d6b98a59b94c09e136f4f0"><code>939a754</code></a> <b>game:</b> ✨ leave bare game logos out of the media and the heroes</summary>

  > igdbclient 0.8 does not model artwork_type, but Wire keeps it among the
  > unknown fields, so the type is requested as a raw field and decoded
  > from there. Applies to the detail media and hero and to the Discover
  > popular carousel.

  </details>
- [`f7c8f97`](https://github.com/gamerlogue/app/commit/f7c8f975471227e3e78848ce13fb97dad960d192) **ui:** ✨ overlay the carousel arrows on hover, also on the hero and the ranking
- [`73d4c45`](https://github.com/gamerlogue/app/commit/73d4c4535331a669db6f18cf461e129b64888515) **discover:** ✨ pin the hero section title at the top

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/401970e225caaee5f1a8775eac075293f34ca047"><code>401970e</code></a> <b>services:</b> 🐛 fail the store API calls on an HTTP error</summary>

  > The four off-WebView store clients had no response validation, so a 401 or
  > 403 body was handed straight to the JSON parser and read as "no games" —
  > an expired store session looked like an empty library. UbisoftApi worked
  > around it with three runCatching + "unexpected response" logs, while PsnApi
  > and XboxApi threw from requireString: the same failure, handled two ways.
  >
  > The four identical client builders collapse into one storeApiClient() that
  > rejects 4xx/5xx. Not expectSuccess, which also rejects 3xx: the PSN
  > authorize step reads its auth code out of a 302 Location.
  >
  > UbisoftApi drops the workarounds and lets the failures propagate to the one
  > place that already logs them (ServiceWebView's DataSource.Api read). Its
  > session renewal keeps its soft failure on purpose — the captured session is
  > usually still valid — and the GraphQL call keeps its own body check, since
  > GraphQL reports a rejected query with a 200.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6c63f71648df6304038d221b5628d7c73eebd0bf"><code>6c63f71</code></a> <b>android:</b> 🔇 drop the stale permission overrides from the manifest</summary>

  > spraypaintkt-ktor-integration no longer makes the merger imply READ_PHONE_STATE and
  > the storage permissions, so the remove/replace markers matched nothing and warned.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6f0f0585f7dbc1b373fc2c423c0da2f8ecb801ce"><code>6f0f058</code></a> <b>game:</b> 🐛 read age ratings from the non-deprecated IGDB fields</summary>

  > category/rating are deprecated in favour of organization and rating_category.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a7c57d401576f3fd70aa911b6ebf3463955a8ffc"><code>a7c57d4</code></a> 🐛 treat empty IGDB strings as missing</summary>

  > Wire models default absent strings to "", never null, so the elvis fallbacks never
  > fired: editions without a version title got a blank label instead of their name.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2b774e4ef2cd6ff926dd1a96ac8b9d951ff02106"><code>2b774e4</code></a> <b>list:</b> 🐛 filter categories by game_type</summary>

  > IGDB no longer fills the deprecated `category` field, so the category
  > filter matched nothing. `game_type` ids equal the old category values.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ecb63d8b7dc47ac46ceefdb900b7d2b5c93c1954"><code>ecb63d8</code></a> <b>game:</b> 🐛 show the badge of age ratings that have no cover</summary>

  > IGDB leaves rating_cover_url empty for most ratings, so every chip fell
  > back to the info icon. Use the badge igdb.com serves for the
  > organization and rating instead.

  </details>
- [`5b86d35`](https://github.com/gamerlogue/app/commit/5b86d3589ccf4951c1d650917fe72b138bf44fde) **ui:** 🐛 let the mouse wheel scroll the page over carousels
- [`d0ec83d`](https://github.com/gamerlogue/app/commit/d0ec83d4b9314fec6ba109cd4dfb1c1bc0233794) **discover:** 🐛 align the upcoming date pill with the other badges
- [`0fb33c2`](https://github.com/gamerlogue/app/commit/0fb33c2a1ca8b2434b2a02d99c87b14d9c6d28a6) **ui:** 🐛 keep a mouse click from scrolling the carousel instead of opening the game
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d17274f3fec8fce66535f9db061b379b81874d3c"><code>d17274f</code></a> 🐛 make gradlew executable</summary>

  > The automatic dependency submission job runs ./gradlew without a chmod
  > step and failed with "Permission denied", falling back to the runner's
  > system Gradle.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c611e1e74a522e2af4e7a90864aa3a021694facd"><code>c611e1e</code></a> 🐛 make local.properties optional in sharedUI build</summary>

  > GitHub's automatic dependency submission doesn't create local.properties,
  > so configuring sharedUI failed. All values read from it already have
  > defaults.

  </details>

### 💄 UI & Style

- [`3bd31da`](https://github.com/gamerlogue/app/commit/3bd31dacbbeba9ae2dbe25a4ba413ce701bf4c25) **game:** 💄 make the IGDB overflow button tonal like back

### ♻️ Code Refactoring

- <details><summary><a href="https://github.com/gamerlogue/app/commit/74906c223a28f2e960a6f068ae997c649221dbe7"><code>74906c2</code></a> <b>services:</b> ♻️ share the connectors&#x27; DOM-waiting JavaScript</summary>

  > Every store script hand-rolled its own polling: 9 copies of "wait for this
  > selector to render", 4 of sleep(ms) and 2 poll-and-click login triggers,
  > with retry budgets that drifted between 30 and 40 tries for no reason.
  >
  > SyncScripts now ships __glSleep / __glWaitFor / __glWaitForEl /
  > __glWaitForAll / __glVisible / __glClickUntil in the preamble every wrapped
  > script already goes through, plus a clickWhenPresent() builder for the login
  > triggers, which are injected raw and so carry their own copy of the helpers.
  > __glClickUntil also unifies the click-then-verify-with-retry dance that PSN,
  > Xbox and Epic each wrote separately for React/SSR add-to-wishlist buttons.
  >
  > Behaviour is unchanged except that the few waits that used a 40-try budget
  > keep it explicitly (Ubisoft's store, the login triggers) instead of by
  > accident.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2dfc20de0eb239e591ca03252b35e1a8ceed043c"><code>2dfc20d</code></a> <b>services:</b> ♻️ carry an API credential as a string, not a game list</summary>

  > A DataSource.Api credential (the PSN npsso cookie, the Xbox MSA token, the
  > Epic auth code, the Ubisoft ticket) was smuggled through the games channel:
  > the script built an ExternalGameRef whose uid was the secret, and the reader
  > dug it back out with parseRefsJson(...).firstOrNull()?.uid. The scripts now
  > assign the string itself and parseCredentialJson reads it, telling a blank
  > credential apart from the wrapper's empty-array sentinel.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a2a5aeb80fc990c3b02ea702c29305788dcd67a1"><code>a2a5aeb</code></a> <b>di:</b> ♻️ key the connector registry off the connectors themselves</summary>

  > provideConnectors wrote out ExternalService.X to XConnector() by hand, so
  > the key duplicated the service the connector already declares and the two
  > could disagree — and since LinkedServicesViewModel reads the map with
  > getValue, a new enum entry without a connector compiles and then crashes on
  > the first lookup. The map is now built with associateBy { it.service }, and
  > a test asserts every service resolves.

  </details>
- [`49d3f25`](https://github.com/gamerlogue/app/commit/49d3f259e79984ed61729c47d7f8842d72ccd787) **services:** ♻️ dedupe the push rule and import handoff in the sync screen
- [`b449178`](https://github.com/gamerlogue/app/commit/b44917832710db48fc727795c6a990e1c183d823) **game:** ♻️ drop the redundant time-to-beat conversions
- [`bf7f497`](https://github.com/gamerlogue/app/commit/bf7f497d8b6e8d717bac4c242fc88655a634c0f1) **ui:** ♻️ move off the deprecated Material3 sheet, list item and slider APIs
- [`dae1e1d`](https://github.com/gamerlogue/app/commit/dae1e1d21ce77e0931ad5ca51b1993227a09935e) **services:** 🚨 resolve the detekt and KDoc warnings in the sync stack
- <details><summary><a href="https://github.com/gamerlogue/app/commit/43413fdf92708302d28e53eaaebe41e546088f78"><code>43413fd</code></a> <b>game:</b> 💄 reorder the detail sections around what a visitor asks</summary>

  > The description and media move up next to the ratings; the game's own
  > editions, add-ons and series follow how it plays, then its other
  > releases; reference data (details, age ratings, keywords, websites)
  > sinks lower, and similar games close the page.

  </details>

### 📝 Docs changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/ebb8d15f25777c4a11a940f92df5ddc6a4830117"><code>ebb8d15</code></a> 🐛 restore the line break before the Koin quirks bullet</summary>

  > The library_entries filter note added in 46cfdc4 swallowed the newline, so
  > the Koin bullet rendered as part of it.

  </details>
- [`66bcc86`](https://github.com/gamerlogue/app/commit/66bcc868c823dd2e18be5b0309092cc8213ca97a) **services:** 📝 import the KDoc link targets and use American spelling

### ✅ Tests

- <details><summary><a href="https://github.com/gamerlogue/app/commit/19cbcbe8f0f8729d7eadf1c493a05145143e146e"><code>19cbcbe</code></a> <b>services:</b> ✅ pin the connectors&#x27; store-URL regexes</summary>

  > uidFromUrl is what turns an IGDB external_games/websites URL back into a
  > store id for the wishlist push, so when a store changes its URL shape the
  > push silently stops finding anything — no error, no log. The package had no
  > test at all beyond parseRefsJson.
  >
  > Covers the Steam storeUrl/uidFromUrl round-trip, the GOG, Epic and Nintendo
  > page shapes (with and without a locale segment, plus a non-product URL that
  > must not match), Epic's push-URL normalisation, platformIdsFor for both a PC
  > store and a console family, and parseProfileJson's empty-username rule.

  </details>
- [`e637e3a`](https://github.com/gamerlogue/app/commit/e637e3a501661fcea4532f8620e6fa4d4ed9fb7f) 🔥 drop unused imports and a redundant type argument
- <details><summary><a href="https://github.com/gamerlogue/app/commit/63df146a9299d9265e58b7ab7306e4c741dc1e0f"><code>63df146</code></a> 🔥 suppress &quot;CanBeVal&quot; warnings in test files</summary>

  > - Added @Suppress("CanBeVal") annotations to prevent warnings for mutable variables in test cases.
  > - Ensures cleaner test code without unnecessary warnings.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/cddea76ee22b2bbd7bcd06f455aff4fb66031b2a"><code>cddea76</code></a> <b>library:</b> ✅ use a released game in the missing-status save test</summary>

  > Since unreleased games preselect the backlog, a game with no release date never lacks a
  > status, so the test could not reach the error it asserts.

  </details>

### 👷 Building scripts changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/087814091db96b4b82e4770f9860b7941cff9ec1"><code>0878140</code></a> <b>sharedUI:</b> ➖ drop the deprecated compose.desktop.currentOs</summary>

  > compose.ui already brings the Skiko runtime for every desktop OS (skiko-awt-runtime-all).

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5d0e49fe55c893bb76a2feb4a6a81761198eac38"><code>5d0e49f</code></a> <b>sharedUI:</b> 🔧 declare a JS executable so the JS tests can run</summary>

  > Compose 1.13's checkComposeUiTestConfigurationForJs fails the JS tests when they reach
  > Skiko without an executable binary to bundle its runtime (CMP-4906).

  </details>

### 👷 CI changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/b825ec36a8258f64f5e0abc31b63c6a30d9af3de"><code>b825ec3</code></a> <b>release:</b> 👷 cut releases from CI with the changelog commit tagged</summary>

  > A dispatch with a version commits the regenerated CHANGELOG.md, tags
  > that commit, creates the release with the version's notes and builds
  > from the tag. A release created with GITHUB_TOKEN triggers no
  > workflow, so the builds run in the same run and publishing a release
  > from the GitHub UI no longer does anything.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d858a80362294f12da5b51cad0b971d14d495b6e"><code>d858a80</code></a> ♻️ split the builds into a reusable workflow</summary>

  > build.yml builds every platform and is called by ci.yml on each push
  > and by release.yml on the release tag. It stays read-only, since a
  > called workflow can't get more permissions than its caller, so GitHub
  > Pages and Play Store publishing move to release.yml jobs that use the
  > build artifacts.

  </details>
- [`6f7bff4`](https://github.com/gamerlogue/app/commit/6f7bff42473b882281b51863e67d82cef4fca731) **release:** 🚧 disable Play Store publishing until the app is ready
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8f9fbe1bb871a711ab02434544f4855ce59e6405"><code>8f9fbe1</code></a> <b>release:</b> 👷 compute the version from the commits when none is given</summary>

  > git cliff --bumped-version picks the next version from the conventional
  > commits since the latest tag, which must be a full x.y.z. In 0.x a
  > breaking change bumps the minor, so 1.0.0 stays an explicit choice.
  > git-cliff is now installed and run directly, since the action can't
  > feed a computed version to the next steps.

  </details>

### Other changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/8c2890d93e4dbc891961cef884204ee0d7c06b2d"><code>8c2890d</code></a> 🔧 update Kotlin compiler settings and remove unused markdown configuration</summary>

  > - Added JVM target version 1.8 to Kotlin compiler arguments for compatibility.
  > - Removed obsolete markdown.xml configuration file to clean up the project.

  </details>
- [`7df2573`](https://github.com/gamerlogue/app/commit/7df25734e5a64030d7ec1fd15482ecde78684a3f) 🔧 add code style configuration for project
- <details><summary><a href="https://github.com/gamerlogue/app/commit/393b319f95e412af00392b810e35f2ff34783b3e"><code>393b319</code></a> 🔧 update .gitignore to exclude additional build artifacts</summary>

  > - Added `.agent-work` and `androidApp/*/release/mapping.txt` to ignore list
  > - Prevents unnecessary files from being tracked in the repository

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2580c2bd7e4d215bebcea11ec91588bbf0c3ccd9"><code>2580c2b</code></a> 🔧 update Gradle and library versions</summary>

  > - Upgraded Gradle from 9.8.0 to 9.8.1 for improved performance and stability.
  > - Updated compose-hot-reload to version 1.3.0-beta01 for new features and fixes.
  > - Bumped git-semantic-versioning-base to 7.0.25 for compatibility improvements.
  > - Updated Kotlin version from 2.4.20 to 2.4.21 to leverage the latest enhancements.

  </details>
- [`afee9d2`](https://github.com/gamerlogue/app/commit/afee9d251cd27587ff913d9caf0bf2debe42c5b5) **build:** 🔥 drop unused imports from the build scripts
- [`01757b5`](https://github.com/gamerlogue/app/commit/01757b5aff7f7db5e397aea9e570ef4e12b9c381) **i18n:** 🚨 suppress HttpUrlsUsage on the server address hint
- [`2004294`](https://github.com/gamerlogue/app/commit/20042948511f590cd90c596ff0500b1a86c7cab2) Chore(deps): 🔧 update compose-settings dependency to version 3.3.0
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ccf3aa93a63759acb8a5334ac191b4b91ad646c0"><code>ccf3aa9</code></a> <b>changelog:</b> 🔧 configure git-cliff for the changelog</summary>

  > The format follows the former chglog one (anchor, compare link, release
  > date, gitmoji groups, linked short hash), with the commit body collapsed
  > in a blockquote under the entry. Gitmoji placed before the type by older
  > commits are moved after the colon so those commits get grouped too.
  > docs(changelog) commits, which update CHANGELOG.md, are left out.

  </details>
- [`766cabe`](https://github.com/gamerlogue/app/commit/766cabe8e784b381f248b2b9ce96ba0f03929adc) **schema:** 🔧 add JSON schema configuration for git-cliff

<a name="0.5.0"></a>
## [0.5.0](https://github.com/gamerlogue/app/compare/0.4.0...0.5.0)

> Released on October 07, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/0d658a9ca070c37fbb4e41a3227f579812717d6e"><code>0d658a9</code></a> <b>library:</b> ✨ redesign the library screen in Material 3 Expressive</summary>

  > Align the screen with the expressive vocabulary the rest of the app already
  > uses (Discover, GameList, event sections):
  >
  > - Hero empty state: the status icon set in a MaterialShapes silhouette on a
  >   tertiary container, with a titleLargeEmphasized message instead of a line
  >   of body text.
  > - The "all" view now renders one section per status, each with an expressive
  >   header (shaped icon, emphasized title, game count) spanning the grid, so the
  >   statuses read by silhouette as well as by label.
  > - Prominent ContainedLoadingIndicator while the first load runs.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b9735ce495c0b886e28c18582cebaefb138a8042"><code>b9735ce</code></a> <b>gamelist:</b> ✨ scope the game list to a library status</summary>

  > A library status is one more id source for GameList: the user's entries in
  > that status are fetched once and paged client-side, like an event's games,
  > and each card shows the entry's rating and play time. The list therefore
  > gets search, filters and grid columns for free; as in event scope, the
  > time-to-beat filter and the sort order do not apply.
  >
  > GameListResults now takes the card metadata as a slot instead of a
  > DiscoverSection, and the nav key gains a libraryStatus argument (covered
  > by the back stack serialization test).

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a8f99c71a391ff320be7c70782fa897cb10d5df0"><code>a8f99c7</code></a> <b>library:</b> ✨ show the library as Discover-style status sections</summary>

  > Each status gets a section header with its shaped icon, the number of games
  > in it and "see all", which opens the status in GameList; below it, a cover
  > carousel previews the first games. Empty statuses are hidden, and the hero
  > empty state shows only when the whole library is empty.
  >
  > The view model now loads just the first page of each status, in parallel,
  > instead of the whole library, and reads the total from the page meta.
  > This replaces the status filter, the in-grid section headers and the
  > per-status empty messages.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/60d49712924f66aa1ade6b26f58c9a3e4c57bb3a"><code>60d4971</code></a> <b>http:</b> ✨ add logging for HTTP client requests</summary>

  > - Implemented a logging feature for the HTTP client to enhance debugging capabilities.
  > - Configured logging level to show headers only in local builds for security.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/46cfdc48ea3e2796ea853ad6d6f349f09b74a429"><code>46cfdc4</code></a> <b>gamelist:</b> ✨ filter and sort a library status by its entries</summary>

  > In library scope the filter sheet swaps the IGDB sort, which the library
  > list ignores, for the backend's library sort (last updated by default,
  > date added, rating, played time, start and end date) and adds the entry
  > filters: completion status, owned, rating range, played time bounds (two
  > open-ended fields, as play time has no natural maximum) and start/end date
  > spans from a date range picker. The time-to-beat filter is hidden there.
  >
  > LibraryFilterState.applyFilter maps them to filter[...]/sort parameters
  > (dates as yyyy-MM-dd, ranges as [gte]/[lte]); the entries are refetched on
  > every filter change and each one gets a removable chip. The sort direction
  > toggle is shared with the IGDB sort section.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/83774aa9ccfb77aebd311319f2acd56ecc8affe5"><code>83774aa</code></a> <b>gamelist:</b> ✨ group the library filters apart from the game filters</summary>

  > In library scope the filter sheet titles two groups, "Your library" for the
  > entry sort and filters and "Game details" for the IGDB ones, since they act
  > on different data.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/622c73801e0f485ad2bd6527686eb16b2fe2fa44"><code>622c738</code></a> <b>library:</b> ✨ allow only the backlog for unreleased games</summary>

  > A game without a past release date can only be backlogged and cannot be
  > marked as owned, both in the library sheet and in the detail toolbar. An
  > existing entry keeps its current status and owned flag editable.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/f715f3cc4af4d9bd6117fe3bdc763b704eb614be"><code>f715f3c</code></a> <b>library:</b> 🐛 send the page number the backend actually reads</summary>

  > spraypaintkt's page() sends page[number], which the backend silently ignores
  > and answers with the first page again: forEachPage then stopped on the
  > repeated ids, so allPages() returned only the first 30 entries (library sync
  > included). Send the plain page=N parameter instead.
  >
  > meta.totalItems was also never read, since meta holds JsonElements rather
  > than Numbers; it is now exposed as CollectionProxy.totalItems.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c81e9204f08fe6d917b2a483ec29f04a30ba52d3"><code>c81e920</code></a> <b>library:</b> 🐛 handle library dates as calendar days</summary>

  > The backend sends start_date/end_date with a time and offset
  > (2026-01-01T00:00:00+01:00); parsing them as an Instant and showing them in
  > the picker's UTC landed on the day before. They are now read as the
  > LocalDate of their date part and sent back as yyyy-MM-dd.
  >
  > The date field converts through UTC on both ways, as Material date pickers
  > expect, instead of the system zone; the end date field also received
  > seconds where the picker wants milliseconds.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/343ffaf284a1fd8a199c786524afa421add14277"><code>343ffaf</code></a> <b>discover:</b> 🐛 stack two-digit ranks in the most loved carousel</summary>

  > The strip left of each cover fits a single digit, so from 10 on the
  > second digit slid under the cover.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7a187fe9eb01ddce30e4d1dc6815fd4c363793fd"><code>7a187fe</code></a> <b>discover:</b> 🐛 keep &quot;see all&quot; at the end of section headers</summary>

  > The title and the spacer were both weighted, so the spacer only got half
  > of the free space and short titles left the button short of the edge.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/950fba304621b6658415f0d9a39efbac03c3a0ad"><code>950fba3</code></a> <b>user:</b> 🐛 align resource type and migrate cached profiles</summary>

  > Match the backend User resource type and migrate cached lowercase user profiles on restore. Cover API deserialization, cache migration and rejection of unrelated resource types.

  </details>

### ⚡ Performance Improvements

- <details><summary><a href="https://github.com/gamerlogue/app/commit/b9bcdd6efd7e2cb565baa97177983bfc67d96654"><code>b9bcdd6</code></a> <b>library:</b> ⚡️ filter sections client-side instead of refetching</summary>

  > loadLibraryEntries already populates every status in one pass, so selecting a
  > section no longer triggers a network round-trip (and no longer replaces the
  > grid with a full-screen spinner). Drops the now-unused section parameter and
  > the conditional clearing branch; mergeGames collapses to a single expression.

  </details>

### ♻️ Code Refactoring

- <details><summary><a href="https://github.com/gamerlogue/app/commit/102c68874901f2a7053594fe516872482c9a6208"><code>102c688</code></a> <b>library:</b> 🎨 derive empty-state text from GameLibraryStatus</summary>

  > Move the per-status empty message into the enum next to displayName/icon,
  > collapsing the duplicated `when` in EmptyLibraryState. Add a stable item key
  > to the grid (Game has structural equality, so the section map already
  > deduplicates), memoize the "all" section flattening and split LibraryGrid /
  > CenteredBox out of LibraryContent.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/bf9d9403559b3de88abc4798af87d80c5e074161"><code>bf9d940</code></a> <b>ui:</b> ♻️ extract the expressive empty state into a shared component</summary>

  > Lift GameListResults' shaped-icon empty state into ui/components/EmptyState
  > so the library can reuse it instead of keeping its own copy.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f985f10b99ae55e7ac3ccb29ada4ae0c50f544ca"><code>f985f10</code></a> <b>discover:</b> ♻️ make GameCarousel reusable outside Discover</summary>

  > Split the press-morphing cover carousel from Discover's section badges:
  > the core takes the card metadata and an overlay badge as slots, and the
  > DiscoverSection overload keeps its date-toggling badge on top of it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2ad8f4c9f7c1758dd11d6de54010924073ae9d80"><code>2ad8f4c</code></a> <b>schema:</b> ♻️ update ResourceSchema annotations for LibraryEntry and User schemas</summary>

  > - Added resourceType to LibraryEntrySchema for better clarity
  > - Removed unnecessary parameters from UserSchema ResourceSchema

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e50a9d3fc6e06cc013aec46e1e1befc6b48e89ed"><code>e50a9d3</code></a> <b>library:</b> ♻️ load status previews without ignored page params</summary>

  > The backend ignores page[number] and page[size], so the preview request
  > drops them and takes the fixed-size first page as is; the section count
  > comes from the shared totalItems accessor.

  </details>

### 👷 Building scripts changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/bf626a5a051cafc58371eae11d988e9f3eab6364"><code>bf626a5</code></a> <b>deps:</b> 🔧 bump Compose Multiplatform, Material3, Nav3, and spraypaintkt versions</summary>

  > - Updated `compose-multiplatform` to 1.13.0-alpha02 and `compose-hot-reload` to 1.3.0-alpha02
  > - Updated `material3` to 1.13.0-alpha02 and `material3AdaptiveNav3` to 1.3.0
  > - Updated `nav3Ui` to 1.2.0-rc01
  > - Updated `spraypaintkt` to 3.0.0-rc3

  </details>

### Other changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/3378a8f4c2ef3d81c8bb93a8f3637fc3e7a1eb74"><code>3378a8f</code></a> <b>ide:</b> ⚙️ enable showReviewInEditor in mcpServer config</summary>

  > - Added the `showReviewInEditor` option with value `true` in `.idea/mcpServer.xml`.

  </details>
- [`ab19e64`](https://github.com/gamerlogue/app/commit/ab19e6428924917d1fa46c3ba0987340a72018ae) **gradle:** 🔧 update androidCompileSdkMinor to 2
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a8bb42d4ded8908e8bf238ec5b51a7a9c149a1e9"><code>a8bb42d</code></a> <b>library:</b> 🔥 remove strings left unused by the section redesign</summary>

  > The "All" status filter and the per-status empty messages went away when
  > the library became Discover-style sections.

  </details>

<a name="0.4.0"></a>
## [0.4.0](https://github.com/gamerlogue/app/compare/0.3.0...0.4.0)

> Released on October 04, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/51d4411e4cea2c422d4af076e5d1cbb50eca2e20"><code>51d4411</code></a> <b>desktop:</b> ✨ version distributions from git and fix window setup</summary>

  > The desktop package version was pinned to 1.0.0 while Android already
  > derived its version from git tags. Apply the base git-sensitive semantic
  > versioning plugin (the Android fork already depends on it) and feed
  > jpackage the numeric part of the computed version; macOS additionally
  > rejects a major of 0, so 0.x builds ship as 1.x until the first stable
  > tag.
  >
  > Window setup ran inside the composable content lambda, so the minimum
  > size was reassigned on every recomposition. Only setWindowsAdaptiveTitleBar
  > is composable and stays there. The window also had no icon outside the
  > packaged distributions, and the default height exceeded a 1080p screen.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4cb88d5e0a06bfe7ba0c01c2f9e9c7ce2738f5dc"><code>4cb88d5</code></a> ✨ preserve game cover transition during detail loading</summary>

  > - Add `coverImageId` and `gameName` parameters to `NavKeys.GameDetail` to support preview and shared element transitions before full game details load
  > - Remove `GameHandoff` usage in `AppNavDisplay` when navigating to game details
  > - Extract standalone `GameCoverImage` composable that accepts raw image and game IDs instead of requiring a full `Game` object
  > - Add `GameDetailLoadingCover` component to render the cover placeholder in `GameDetailScreen` during loading state

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/398696e56a86d0e1468f806f78f3770873124570"><code>398696e</code></a> ✨ implement debounced search-as-you-type in game list</summary>

  > - Add `onQueryChange` callback to `GameListSearchBar` to support real-time query updates
  > - Improve `GameListSearchBar` internal state management to prevent external query updates from overriding active typing
  > - Implement debouncing in `GameListViewModel.setSearchQuery` to reduce API requests during active typing
  > - Add `GameListViewModel.submitSearchQuery` for immediate search execution on explicit actions (e.g., IME search)
  > - Update navigation entry to wire search-as-you-type and search submission to the ViewModel

  </details>
- [`57843d2`](https://github.com/gamerlogue/app/commit/57843d26133c9f05cf09c770805ca12c1c3c1fb9) **app:** ✨ apply navigation and authentication audit
- <details><summary><a href="https://github.com/gamerlogue/app/commit/617d631a188cf57073923b58deeae3e9a21f6c91"><code>617d631</code></a> <b>navigation:</b> ✨ implement navigation structure with nav3ksp codegen</summary>

  > - Introduced a new navigation system using Navigation 3 and nav3ksp for code generation.
  > - Added `RootTree` and corresponding navigation keys for various screens.
  > - Updated composables to utilize the new navigation structure, ensuring a more modular and maintainable codebase.
  > - Enhanced the navigation experience by integrating `ScreenScaffold` for consistent UI across screens.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4ec5986653e130eff2b4d93ce4c59d4f2c12fdde"><code>4ec5986</code></a> <b>icons:</b> ✨ update app icons and credits across platforms</summary>

  > - Added separate app icons for `dev` build variant.
  > - Updated and optimized web favicon to use `favicon.ico` and removed obsolete favicon sizes.
  > - Integrated proper attribution for icons in README.
  > - Refreshed Android adaptive icons and added new `dev` variant resources.
  > - Updated desktop app icons for Compose and added platform-specific adjustments.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8853d90e326c07779772432fac821335edcf81bd"><code>8853d90</code></a> <b>auth:</b> 🔐 implement rotating refresh tokens and Koin-managed authentication</summary>

  > - Add rotating refresh token support with single-flight refresh and revocation on logout
  > - Introduce NativeAuthenticationHandler, SanctumTokenClient, and multiplatform Pkce helpers
  > - Migrate session persistence to track access and refresh tokens across Android, JVM, and Web
  > - Register AuthenticationHandler in Koin PlatformModule and configure bearer auth in HttpModule
  > - Update Login, Profile, and Settings screens to resolve AuthenticationHandler from Koin
  > - Extract LoopbackAuthServer for desktop login flow
  > - Add PlatformModuleBindingTest and expand AuthenticationHandlerTest

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fbf739b31227cd8d34e01870eb3dc5e6dce40380"><code>fbf739b</code></a> <b>ui:</b> ✨ add dismiss action to GlobalExceptionBottomSheet</summary>

  > - Introduced "dismiss" action alongside the existing "close" action in the bottom sheet.
  > - Updated styles and button designs to differentiate actions.
  > - Enhanced error handling logic with `hideThen()` functionality for smoother animations.
  > - Localized dismiss button text for English and Italian.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d603e485da66565941882ca4d081986f77c3e4ff"><code>d603e48</code></a> <b>errors:</b> ✨ show every reported failure instead of only the last</summary>

  > report() overwrote whatever was on screen, so a retrying request erased the
  > failure the user was reading. It now appends, capped at ten, and only the
  > first report opens the sheet — later ones do not reopen a sheet that was
  > closed. The state stays null rather than holding an empty list, which keeps
  > "is there something to show" a single null check.
  >
  > In practice the list is the same exception repeated, so identical failures
  > are grouped with a count and the network hint is shown once for the whole
  > list rather than under each entry.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f89a9b4608a734f145d31046282ed87f04022311"><code>f89a9b4</code></a> <b>settings:</b> ✨ apply the in-app language instead of only storing it</summary>

  > LANGUAGE was written by the picker and never read: nothing applied it, and
  > the dialog marked the current selection from Locale.current rather than from
  > the stored value. Compose resources resolve strings against Locale.current,
  > which is platform state and not a composition local, so the override has to
  > be pushed down per platform.
  >
  > applyAppLanguage() does that: Android goes through AppCompatDelegate, which
  > covers both sides of API 33 — forwarding to the system picker above it and
  > applying and persisting the override below, where the system has none. JVM
  > sets the default Locale, keeping the one the OS reported so null can restore
  > it. Web is a no-op; the browser owns the language.
  >
  > That path needs an AppCompatActivity, which in turn refuses to start unless
  > the theme descends from AppCompat, so androidApp moves off the framework
  > Theme.Material parents. The windowBackground tuned against the cold-start
  > flash and NoActionBar are both kept, and the app draws no framework views
  > whose styling would change.
  >
  > App keys the content on the selected language so the tree recomposes and
  > re-reads the strings; the back stacks live above the key and survive.
  > Verified on desktop; the Android path compiles but is untested on a device.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/012c2aa1093e7beb567e95f9d6b183ee0989eab6"><code>012c2aa</code></a> <b>discover:</b> ✨ show failed sections and stop waiting on popularity</summary>

  > Sections now carry an error flag and say so instead of looking empty. A
  > failed popularity request used to fall back to POPULAR's bare query, i.e.
  > arbitrary games under a "Popular" title; it now marks the section failed.
  > An empty id list is skipped rather than sent as `id = ()`, an IGDB syntax
  > error that failed the whole multiquery and every section with it.
  >
  > Sections that do not rank by popularity no longer wait for that round trip:
  > they load in their own multiquery, in parallel.
  >
  > The card title threshold compared carouselItemDrawInfo.size, in pixels,
  > against a bare 200, so the title showed or hid depending on screen density.
  > It is now 100.dp converted with the local density.
  >
  > EventsViewModel takes its page size as a parameter: the Discover preview
  > asks for 20 events instead of the full list's 100.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5de50e5a02e85e58412fdb861e00106047f3097c"><code>5de50e5</code></a> <b>android:</b> ✨ request local network access at launch in debug builds</summary>

  > From API 37 ACCESS_LOCAL_NETWORK is a runtime permission, and without it
  > every request to the backend on 10.0.2.2 times out. The grantLocalNetworkAccess
  > task only runs after `install*Debug`, which Android Studio's Run button
  > skips, so AppActivity now asks for it on debuggable builds. Release builds
  > do not declare the permission and are left alone.
  >
  > Requests fired while the dialog is open still time out; reopening the app
  > after the first grant recovers. The Gradle task stays so Gradle installs and
  > UI tests are not interrupted by the dialog. Verified on an API 37 emulator.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/92a286918b6b5c84f50eaf3f57988c53887ca805"><code>92a2869</code></a> <b>discover:</b> 🎨 redesign discover screen with expressive M3 layout and hero component</summary>

  > - Introduce `ImmersiveHero` pager component with top scrims and page segment indicators
  > - Add `RankedCarousel`, `FeaturedEvent` component, and interactive release date countdown pills
  > - Support custom `InteractionSource` and press-morphing shapes in `EventCard` and `GameCoverCard`
  > - Implement floating search bar over the hero artwork that turns solid when scrolled
  > - Extract carousel and hero layouts into dedicated `DiscoverCarousels` and `DiscoverHero` files
  > - Refactor section headers, loading states, and simplify section labels across localized strings

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/489730c3d62daaec2c5c236ea8d71a953055d65b"><code>489730c</code></a> <b>icons:</b> 🎨 add script to generate monochrome layers from full-color icons</summary>

  > - Introduced a new script to derive adaptive-icon monochrome layers from full-color foreground layers.
  > - This change addresses the issue of Icon Kitchen copying raster foregrounds verbatim into the monochrome layer.
  > - The script utilizes the Pillow library for image processing and provides a method for handling solid and hole colors.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6a638d4c0d7ef86a77b072df8fcaebbaeab45cbc"><code>6a638d4</code></a> <b>events:</b> ✨ handle error states, retries, and pagination in event views</summary>

  > - Add localized string resources for event load error and retry actions
  > - Add `error` and `pastPageError` state tracking and safe null response handling in `EventsViewModel`
  > - Display error components with retry buttons in `DiscoverScreen` and `EventListScreen`
  > - Freeze epoch timestamp cutoff during `load()` to prevent event shifting during offset pagination
  > - Improve last visible item index computation in `EventListScreen` and `GameListResults`
  > - Render a tonal `Surface` background for missing event logos in `EventThumb`

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/621b2d9c81d8dfada8ed4ce85329e248eca8d5ab"><code>621b2d9</code></a> <b>events:</b> ✨ add event status pills and redesign event list layout</summary>

  > - Introduce EventStatusPill component to show "Live now" status and upcoming event countdown badges
  > - Display status pills on featured events in DiscoverScreen and event items in EventListScreen
  > - Group past events by start year under sticky headers in EventListScreen
  > - Update EventListScreen with expressive section headers, enlarged thumbnails, and refreshed empty and error states
  > - Add localized events__live_now string resources in English and Italian

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ddedaacc0b17c69f900a1621307c876ce36a5f5c"><code>ddedaac</code></a> <b>gamelist:</b> ✨ add active filter chips and redesign filter sheet UI</summary>

  > - Introduce ActiveFilterChips row to display active filters with individual chip removal and full reset
  > - Redesign GameListFilterSheet with card-based section containers and expressive Material 3 styling
  > - Update FilterButton to use IconToggleButton checked states instead of a badge dot
  > - Enhance empty state in GameListResults with expressive icon container and detailed hint message
  > - Support item animations in the results grid and use ContainedLoadingIndicator for initial load state
  > - Add search_off icon and new strings for empty filter states and chip removal actions

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7cf1468c071b679df40f3bb6176284aba9424372"><code>7cf1468</code></a> <b>auth:</b> ✨ add standalone login destination</summary>

  > Login screen reachable via RootNavTree.Login from screens outside the
  > auth-gated tabs; it pops itself once the session is authenticated.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7d5e4c9178c0d22dc4274f50479d7a9ab33093c5"><code>7d5e4c9</code></a> <b>navigation:</b> ✨ keep the navigation rail on game detail</summary>

  > The game detail hides the navigation only with a bottom bar, where its
  > floating toolbar would stack on it; on larger windows the rail stays so
  > list-detail panes keep their navigation.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8163159f2bdedf0f8dbcd5ba41f10876a7bc1de1"><code>8163159</code></a> <b>game:</b> 💄 redesign game detail in Material 3 Expressive style</summary>

  > - Header: taller banner, large centered cover across its edge, emphasized
  >   title, release date and developer, outlined platforms pill with chevron.
  >   Banner and cover open the fullscreen image viewer.
  > - Shared SectionHeader/GameSection with icon in an expressive shape;
  >   section spacing carried by sections so empty ones leave no gap.
  > - Ratings as wavy rings in a primary container card, with one accessible
  >   description per gauge; time to beat as connected tiles.
  > - Read-only info chips instead of no-op assist chips; expandable
  >   description and storyline cards.
  > - Toolbar: larger add/edit button with animated icon, primary toggles
  >   with filled icons when checked.
  > - Websites as connected link buttons instead of toggles.
  > - Expressive loading, error and not-found states.
  > - Simplify multiplayer details (non-null IGDB fields).

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/95f04c4adc70d8cbcc45154b120b763ed412f6d0"><code>95f04c4</code></a> <b>gamelist:</b> ✨ open the game list pre-filtered on a metadata value</summary>

  > GameListView takes a serializable GameListPreset (type, id, name) in its
  > nav key: the view model starts with that filter applied, the name labels
  > the search bar and the filter chip, including platforms outside the
  > popular list.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/75a2c8f08169aad224e3c6b0fe0579637431a77b"><code>75a2c8f</code></a> <b>game:</b> ✨ clickable metadata, IGDB menu and richer image viewer</summary>

  > - Metadata opens the game list filtered on it: genres, themes, modes,
  >   perspectives, keywords (chips), developers, publishers, engines,
  >   franchises (detail rows) and platforms (release dates sheet). Rows with
  >   several values open a chooser sheet, replacing the franchises sheet.
  >   Game type/status stay plain: the list filters on IGDB's deprecated
  >   category/status ids. Collections have no list filter.
  > - Top bar overflow menu to open or edit the game on IGDB, plus a sheet
  >   explaining the data comes from IGDB and can be corrected there.
  > - Image viewer: per-page zoom (a zoomed page no longer leaves the next one
  >   zoomed), position counter, overflow menu to open, copy, share (where
  >   supported) or save the image, arrow keys and Escape, snackbar feedback.
  >   Platform share/save in ImageActions for Android, desktop and web.
  > - Chip rows spaced by the touch target instead of an extra gap.

  </details>
- [`42869bd`](https://github.com/gamerlogue/app/commit/42869bde69b4615362ae9e9ff08f43ee020a3efb) **settings:** ✨ confirm logout with a dialog
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f4f7a484fe5f3fc8be3eeed3e14bacbdb15b5b6e"><code>f4f7a48</code></a> <b>settings:</b> 💄 redesign settings home in Material 3 Expressive style</summary>

  > - Entries grouped under "App" and "Account" headers.
  > - Leading icons in expressive shapes with tonal containers, summaries
  >   under navigation entries and a trailing chevron.
  > - Logout isolated in its own group with an error-tinted icon.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/909eadf2c448151d6cb08dd178dc57b25bc33344"><code>909eadf</code></a> <b>settings:</b> 💄 redesign appearance settings in Material 3 Expressive style</summary>

  > - Leading icons in expressive shapes with tonal containers.
  > - Language row shows the current language as its summary.
  > - Segment shapes follow the visible rows: without device colors the
  >   language row was still shaped as a middle item.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/916d9ef90282d834f0eb46bbb91a6ae3691e6fd4"><code>916d9ef</code></a> <b>settings:</b> 💄 redesign linked services in Material 3 Expressive style</summary>

  > - Services form a top-level segmented list; a connected service's
  >   wishlist and import actions are an indented second-level list that
  >   closes the top-level list, which then reopens below with some spacing.
  > - Rows are segmented list items: the service row connects or opens the
  >   linked profile, the whole wishlist row toggles auto-sync and the import
  >   row navigates with a chevron.
  > - Service logo in an expressive shape that turns primary when connected,
  >   emphasized service name and morphing connect/disconnect buttons.
  > - Disclaimer card with an info icon and larger corners.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/290ab68ff1ecb58b206e4ec18b3981cf92168732"><code>290ab68</code></a> <b>settings:</b> 💄 expressive states for service sync and library import</summary>

  > - Contained loading indicators and an emphasized working title.
  > - Sync error and import completion use the shared StatusMessage.
  > - Wavy matching progress, morphing buttons and shared group headers.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e92371ac3cb9c415143b0b2264219284519d786a"><code>e92371a</code></a> <b>game:</b> 🎨 add content scale option for cover images</summary>

  > - Introduced a `contentScale` parameter to the `CoverImage` composable for better image handling.
  > - Updated related image rendering functions to support the new parameter, enhancing flexibility in image display.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b6d3db627c8e872e7e64ca6cc9c1591cffec9954"><code>b6d3db6</code></a> <b>server:</b> ✨ make the backend and IGDB URLs runtime preferences</summary>

  > The Gamerlogue and IGDB URLs were compile-time values from local.properties,
  > so switching instance needed an edit and a rebuild. They now live in
  > AppPreferences: the default is http://10.0.2.2 on an Android emulator and
  > the official instance elsewhere, and IGDB follows <server>/api/igdb unless
  > overridden.
  >
  > Every consumer reads the value per request so a change applies at once:
  > AppJsonApiConfig.baseUrl is a getter, the auth handlers take a serverUrl
  > provider, and IgdbClient is built against a placeholder host that the
  > igdbBaseUrl plugin rewrites to the current endpoint.
  >
  > The GAMERLOGUE_URL and IGDB_API_URL build config fields are removed.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/10e1fb6b2aba1c7f9b5b41bdf1ebf35bc9d6fa5f"><code>10e1fb6</code></a> <b>settings:</b> ✨ add advanced server settings screen</summary>

  > Settings → Advanced → Server edits the Gamerlogue instance and the IGDB
  > endpoint (following the server or overridden), behind a warning that it is
  > meant for advanced users. The fields are a draft until saved; "Restore
  > defaults" clears both preferences.
  >
  > Switching instance while signed in asks for confirmation and signs out on
  > the old instance first; if that fails the instance is left unchanged, so
  > old tokens never reach the new server.
  >
  > URLs are checked for an http(s) scheme and host, then probed with a
  > separate client (not the JSON:API one, which drops the session on a 401):
  > the server must publish an OpenAPI document titled "Gamerlogue API", IGDB
  > must answer a minimal games query with a JSON array. The probe is advisory
  > and never blocks saving.

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/08a3c40268fe69f28a92859590e2eb04c6cdd3ef"><code>08a3c40</code></a> <b>android:</b> 🔒️ harden the app manifest and isolate debug builds</summary>

  > The manifest and its build config had accumulated several issues that
  > only show up outside a debug run:
  >
  > - the cleartext network security config applied to release builds too;
  >   it now lives in the debug source set, so release cannot opt into
  >   cleartext at all
  > - AUTHENTICATE_ACCOUNTS (removed in API 23) and GET_ACCOUNTS (not
  >   required from API 26 for accounts owned by the app) were declared but
  >   unnecessary; reading accounts through getAccountsByType makes the
  >   permission unneeded by construction
  > - READ_PHONE_STATE and the storage permissions were implied by the
  >   spraypaintkt-ktor-integration AAR, whose manifest declares no target
  >   SDK; they are removed until the library is fixed
  > - manifestPlaceholders["appIcon"] was never referenced, so alpha and
  >   beta shipped the production launcher icon
  > - singleInstance pushed activities started by the app into a separate
  >   task; singleTask delivers onNewIntent just the same
  > - the platform theme had no windowBackground, flashing on cold start
  >
  > Debug builds now use a .dev applicationId so they can sit next to a
  > release install, which in turn requires the AccountManager account type
  > to follow the applicationId instead of being hardcoded.
  >
  > Also documents why the shared composeResources directory is registered
  > as an Android res directory: res/xml/authenticator.xml resolves
  > @string/app_name from it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ebb9f1aac4298c8ea2ac5eab9d8e699ba39d7d7e"><code>ebb9f1a</code></a> <b>web:</b> 🐛 initialize locales once and complete the PWA metadata</summary>

  > webAppInit ran inside the ComposeViewport content lambda, which is
  > composable, so locale initialization was repeated on every recomposition
  > of the root.
  >
  > The web manifest was missing start_url and scope, which suppresses the
  > install prompt; both are relative because the app is published to a
  > GitHub Pages project subpath. Theme colors now follow the color scheme
  > instead of being pinned to white, and the boot placeholder no longer
  > flashes light on a dark background.
  >
  > Drops the jscanvas experimental flag, a leftover from the pre-ComposeViewport
  > Compose/Web canvas: the js target builds and bundles without it.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a9c60ea98947d07d563bb96ea822c1457c8cc830"><code>a9c60ea</code></a> <b>core:</b> 🐛 let cancellation escape safeRequest</summary>

  > kotlin-result's runCatching catches Throwable, so a CancellationException
  > was turned into an Err and swallowed. The caller then carried on past the
  > point where it should have stopped: in GameListViewModel a load cancelled
  > by a filter change still wrote games, loading and endReached back into the
  > state, clobbering the newer load.
  >
  > Cancellation is now rethrown, and the exhaustive-looking `when` no longer
  > has to double as a cancellation guard.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/46242c98b9bfded85cbb4b9dce610fb3cbd94d60"><code>46242c9</code></a> <b>auth:</b> 🔒️ harden token handling and move session state to StateFlow</summary>

  > The bearer token was reaching the logs from two directions: the Ktor
  > Logging plugin was pinned to HEADERS in every build, which prints the
  > Authorization header, and the auth state logger printed the token itself.
  > Logging now follows APP_ENV and only the authenticated flag is logged.
  >
  > Ktor caches the result of loadTokens until an explicit clearToken(), which
  > nobody called: logging out and back in kept sending the previous session's
  > token. The token is an in-memory read, so caching is simply disabled.
  >
  > Callback parsing dropped any query value containing an '=' — base64
  > padding in a token was enough to lose it. Parsing now splits at the first
  > '=' only, and the user id is decoded like the token.
  >
  > AuthTokenProvider and ExceptionReporter held Compose state despite being
  > DI singletons read from the Ktor client and the sync services; both now
  > expose StateFlow, collected at the UI edge. UserStore joins them in Koin
  > instead of building its own Settings instance.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/85739285604920fa3037e51ace1a283977ee2a6f"><code>8573928</code></a> <b>gamelist:</b> 🐛 drop stale company roles from the filter state</summary>

  > Deriving isActive from the default state made one case behave differently
  > from the old hand-written check: roles were written as `id to emptySet()`
  > and never removed, so toggling a role on and off — or deselecting the
  > company entirely — left `companyRoles` non-empty. The filter then read as
  > active (badge lit, Discover section query abandoned) while
  > companiesClause() added nothing to the query.
  >
  > Roles are now dropped when their set empties or their company is
  > deselected, which is what the empty set already meant.
  >
  > Also types the media carousel over a sealed wrapper instead of Any, and
  > replaces a tautological test that asserted MaxReleaseYear > MinReleaseYear
  > with one that checks it against the clock.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d0036d8e5625ac346079eb57605da32d86b5f43e"><code>d0036d8</code></a> <b>core:</b> 🐛 rethrow wrapped cancellation exceptions in SafeRequest</summary>

  > - Traverse the exception cause chain to find and rethrow `CancellationException`, ensuring wrapped cancellation from client libraries escapes properly rather than being reported as an error.
  > - Add unit test verifying wrapped cancellation exceptions in the cause chain are rethrown.

  </details>
- [`2c88fcd`](https://github.com/gamerlogue/app/commit/2c88fcd73c1460db144bb8f829a2221169cc8874) **sync:** 🐛 rethrow wishlist cancellation
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d7364cf76852017e3baa2e946b2ada687f820c57"><code>d7364cf</code></a> <b>http:</b> 🔒 stop caching responses on user-authenticated clients</summary>

  > Ktor keys HttpCache on the URL and ignores the Authorization header, so a
  > response fetched under one bearer token was replayed under the next one after a
  > logout and re-login. HttpCacheAuthTest reproduces it against a MockEngine.
  >
  > HttpCache now lives only on the IGDB client, whose credentials belong to the app
  > rather than to the user, so a URL-keyed cache cannot leak across accounts.
  >
  > Same file, related hardening of the shared client config:
  > - HttpTimeout on every client; a hung connection used to hang indefinitely.
  > - Retry extended to 429 (honouring Retry-After) and to non-cancellation
  >   exceptions, where it previously covered 5xx only.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/79348f8941fb06eb26abc8e4eec96ef481b60b81"><code>79348f8</code></a> <b>data:</b> 🐛 resolve the JSON:API client per access</summary>

  > AppJsonApiConfig is a data object, so the `by lazy` client outlived the Koin
  > instance it came from: after a stop/restart it kept routing requests through the
  > dead context. Resolving on each access costs a lookup plus a KtorHttpClient
  > wrapper whose constructor only stores the reference it is given.
  >
  > Registering the wrapper in HttpModule would be the better shape, but the Koin
  > compiler plugin (1.0.2) silently declines to register a KtorHttpClient provider
  > under every form tried — interface or concrete return type, binds = [...],
  > @Named or Scope parameter — with no diagnostic. Noted in the source; retry on the
  > next plugin release.
  >
  > HttpModuleBindingTest pins the wiring, which nothing checked at compile time: a
  > wrong qualifier would have surfaced only on the first backend call.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3c22d288d904f4e3f4f9f3e8b8658f559c0dd293"><code>3c22d28</code></a> <b>core:</b> 🐛 report every failed request, not just two exception types</summary>

  > The `when` had no else branch and was used as a statement, so anything that was
  > not an IgdbException or a JsonApiException — timeouts, IO failures,
  > deserialization errors — was swallowed and never reached ExceptionReporter. It
  > only went to printStackTrace, which is invisible in release while Kermit is
  > already a dependency.
  >
  > Cancellation still escapes, including when a client library wrapped it.
  >
  > Note this is user-visible during a linked-services sync: connector failures that
  > used to disappear now each open the global error sheet.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/747b880f10c4f4df0cf79fda07ddb2d6022c31a7"><code>747b880</code></a> <b>auth:</b> 🔒 keep the desktop session token in the OS credential store</summary>

  > java.util.prefs is a plaintext file or registry key readable by any process
  > running as the user. The bearer token now goes to Windows Credential Manager,
  > the macOS Keychain or the Linux Secret Service through java-keyring. The user id
  > stays in Preferences: it is not a secret, and keeping it there avoids a second
  > keyring round-trip on every start.
  >
  > A token written by the previous implementation is migrated into the keyring and
  > the plaintext copy deleted, so upgrading users are neither signed out nor left
  > with the old value in the clear.
  >
  > Where no credential store is usable the token is kept in memory and the failure
  > is logged: the session stops surviving a restart. It is deliberately not written
  > back to Preferences, since silently downgrading to plaintext would defeat the
  > point of the change.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/91f5bdf84029350f94731650139282dea942bab0"><code>91f5bdf</code></a> <b>auth:</b> 🐛 shut down the loopback login server on every path</summary>

  > The callback listener was stopped only from inside the request handler's finally
  > block, so abandoning a login left the server — and its executor's non-daemon
  > thread — alive for the rest of the process, one more per click on "login".
  >
  > The server and its executor are now tracked together and torn down through a
  > single stopFlow() reached from the callback, from every error path, and from a
  > five-minute watchdog for the browser that never comes back. Starting a login
  > also replaces any flow already in flight instead of stacking on it, and both
  > thread pools are daemon so a pending timeout cannot hold the JVM open.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e8f13a279a4b5ac65d0e077427db3ed5414481ce"><code>e8f13a2</code></a> <b>auth:</b> 🔒 open the Android login flow in a Custom Tab</summary>

  > ACTION_VIEW handed the authentication URL to whatever app happened to claim it.
  > A Custom Tab keeps the flow in a browser the user can inspect — URL bar, real
  > certificate state — and shares the browser's cookie jar, falling back to the
  > default browser when no provider supports it.
  >
  > androidx.browser was already on the classpath, so this adds no dependency.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/beb5de70a214761e91555e82b95653f7811abf11"><code>beb5de7</code></a> <b>auth:</b> 🐛 remove the account on logout instead of invalidating the token</summary>

  > invalidateAuthToken only drops a token from the cache — it means "this token is
  > stale", not "forget it" — and it no-ops when peekAuthToken returns null, so a
  > logout could leave the token in place. Removing the account is unambiguous; the
  > next login recreates it through getOrCreateAccount.
  >
  > saveUserId(null) no longer goes through getOrCreateAccount either: logout clears
  > the token first, which removes the account, and recreating an empty one there
  > would leave a stray account behind.

  </details>
- [`e7ac5bc`](https://github.com/gamerlogue/app/commit/e7ac5bce0c4e6a166e55137add4f5e27d283dcb1) **android:** 🐛 handle legacy callback URI scheme in AppActivity
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d844e75efd269063a2234ed7a495f601ed7aba53"><code>d844e75</code></a> <b>theme:</b> 🐛 make the dynamic colors switch do something</summary>

  > USE_DYNAMIC_COLORS was written by the Appearance screen and read back only
  > to populate the switch itself: Theme.kt never consulted it, so the seed was
  > always the brand color and the toggle did nothing.
  >
  > Adds deviceSeedColor(), an expect that returns the system palette seed where
  > one exists. Android reads dynamicLightColorScheme().primary; JVM and web have
  > no system palette and return null, falling back to the brand seed.
  >
  > The switch has always displayed itself as on by default, so Android 12+ users
  > who never touched it will see a wallpaper-derived palette from now on.
  >
  > Known limitation: the Monet role fed back into MaterialKolor's TonalSpot
  > generator tracks the wallpaper but does not reproduce the system palette, and
  > the light scheme is read even in dark. Untested on a device.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a148f410acc66d713d1765371ae0f603bb163ece"><code>a148f41</code></a> <b>navigation:</b> 🐛 stop keying the navigation state on a rebuilt map</summary>

  > remember(selectedRootIndex, backStacks) keyed on a map reallocated on every
  > composition. It is latent today because App() does not recompose, but a new
  > AppNavigationState handed to a staticCompositionLocalOf invalidates the whole
  > tree — precisely what App's KDoc says it avoids. The back stacks are already
  > remembered individually, so the wrapper needs no key at all.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a2eeb076f7f5f5cf4635110154d30aec23948ab3"><code>a2eeb07</code></a> <b>games:</b> 🐛 keep popular games in popularity order</summary>

  > The popularity ids came back ranked, but the games query filtered on them
  > with `id = (...)` and no sort, and IGDB ignores the order of that list: the
  > Popular carousel and its full list showed the right games in no particular
  > order. sortedByIds restores the order of the id source.
  >
  > GameList applies it to every id-driven page, so the time-to-beat filter now
  > follows its upstream ranking (most submitted times first) and events follow
  > the order of the event's games, both previously undefined.

  </details>
- [`89938d7`](https://github.com/gamerlogue/app/commit/89938d74f75adf498b647546e15c957b65e35de1) **i18n:** 🌐 mark deep link configuration and exception placeholder strings as non-translatable
- [`16d4214`](https://github.com/gamerlogue/app/commit/16d421468792c44b4f069f626f06dda2c5664001) 🐛 correct and simplify game detail rendering
- [`14f62fc`](https://github.com/gamerlogue/app/commit/14f62fc55b0a5038e66f468e8582a67eb88c8d59) **resources:** 🐛 remove unnecessary quote escaping in Compose string resources
- <details><summary><a href="https://github.com/gamerlogue/app/commit/604d920886fa93258e1d0b0e68cf341da4c454e8"><code>604d920</code></a> <b>game:</b> 🐛 handle signed-out users and load errors in game detail</summary>

  > - Load the library entry only when signed in, following session changes;
  >   library actions route to the login screen when signed out, and the
  >   library sheet closes on logout.
  > - Keep the known library entry when a reload fails instead of clearing it.
  > - Show a load error with retry, distinct from "game not found".
  > - Center the "not found" message.
  > - Replace LocalGameTopBarOverlayMode with an explicit parameter and
  >   callback; merge the screen branches into a single `when`.
  > - Track the in-flight toggle with a single pendingStatus; simplify the
  >   GameToolbar API.
  > - Inject the ViewModel in the @Branch body, as nav3ksp turns parameters
  >   into nav key properties.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/90b7a2a27ff55aca150e9507f3fc923fb6fe0893"><code>90b7a2a</code></a> <b>ui:</b> 🐛 handle single item shapes in ConnectedButtonGroup</summary>

  > - Fall back to standard fully rounded shapes when `ConnectedButtonGroup` contains only one option

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/05238e35780597ca05d59f81084e1c9cb5591522"><code>05238e3</code></a> <b>build:</b> 🐛 update mdi icon URL to avoid redirect issues</summary>

  > - Changed the URL template for mdi icons to a pinned version to prevent 302 redirects that SymbolCraft does not handle.

  </details>
- [`bce6126`](https://github.com/gamerlogue/app/commit/bce6126f7671a951c70a1eb37b679e6cc9a4785c) **strings:** 🐛 add pluralization for error and day counts in Italian localization
- <details><summary><a href="https://github.com/gamerlogue/app/commit/899ec2a74db76665d5f789e1d9fa496f27580f46"><code>899ec2a</code></a> <b>deps:</b> 🐛 use Material 1.13 compatible Compose Settings fork</summary>

  > Use the temporary GitHub Packages release and authenticate dependency resolution in CI. Align Compose Multiplatform with Material and document the upstream migration path.

  </details>

### ⚡ Performance Improvements

- <details><summary><a href="https://github.com/gamerlogue/app/commit/0eaaa2c784ddbcaade90f743372d3624a85668fb"><code>0eaaa2c</code></a> <b>sync:</b> ⚡️ read the library once per pull and save imports concurrently</summary>

  > pullWishlist fetched the whole paginated library three times: once inside
  > importWishlist and twice more for the push preview. The pre-import read is
  > now passed down, leaving one read before the import and one after it — the
  > second is still needed, because the preview must also list the entries the
  > import just created.
  >
  > persistEach awaited each save before starting the next one, so importing a
  > few hundred games was a few hundred serial round-trips. Saves now run
  > through a small semaphore instead.
  >
  > Also picks up the StateFlow session accessor from the auth change.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/005f7e9c9b0bf7c18874a6b79c054c119848e558"><code>005f7e9</code></a> <b>ui:</b> ⚡ read the current destination in the bottom bar only</summary>

  > App() read backStack.last(), so every push and pop recomposed it and, with it,
  > KoinApplication. That composable rebuilds its configuration on each recomposition
  > (composeMultiplatformConfiguration is not remembered), which re-provides both
  > Koin composition locals and invalidates every koinInject / koinViewModel in the
  > tree. The current destination is now read where it is needed — AppNavigationBar,
  > the only global chrome that depends on it — so a navigation invalidates the
  > bottom bar rather than the whole shell. AppScaffold no longer takes a nav key,
  > and NavigationBarContrastEnforced moved next to the bar whose visibility it
  > tracks.
  >
  > These changes ship together because they are interlocked: App.kt carries three of
  > them, and the AppScaffold signature ties the scaffold, the bottom bar and the nav
  > layer to the same compilable state.
  >
  > Also in this set:
  > - ExceptionReporter collapses three independent flags into StateFlow<ErrorState?>,
  >   so "sheet open with no error" and "dismissal pending with no sheet" stop being
  >   representable.
  > - The typealias NavBackStack becomes AppNavBackStack: sharing a name with the
  >   class it aliases meant the identifier denoted different things depending on a
  >   file's imports.
  > - NavKeys.Login is deleted. LoginView is rendered inline by the authenticated
  >   destinations, so the key was a destination with no entry that the type system
  >   still allowed onto the back stack; NavEntriesCoverageTest now needs no
  >   exemption list and walks sealed subclasses recursively, since sealedSubclasses
  >   is direct-only and an intermediate layer would have shrunk its coverage
  >   silently.
  > - The login callback is consumed once, so recreating the composition no longer
  >   replays the same URI through AuthHandler.
  > - KoinApp moves to di/, which removes the two same-named KoinApplication imports
  >   from App.kt without aliasing the annotation — the Koin plugin resolves that in
  >   FIR, where a miss shows up as a silently absent definition rather than an error.
  > - Column becomes Box: AppNavDisplay fills the available space, so the alignment
  >   did nothing and the sheet was a sibling with no room left.

  </details>

### 💄 UI & Style

- <details><summary><a href="https://github.com/gamerlogue/app/commit/aa20b31d993227fe5921d2acb59183a70507eb56"><code>aa20b31</code></a> 🎨 improve readability in AppTheme</summary>

  > - Add empty lines to separate logic blocks within the `AppTheme` composable function

  </details>
- [`422b6c5`](https://github.com/gamerlogue/app/commit/422b6c5231221281c7a1f43456e5f91a548bdf62) **services:** 🎨 reformat code blocks and Json configuration in ServiceConnector

### ♻️ Code Refactoring

- <details><summary><a href="https://github.com/gamerlogue/app/commit/8f3de49e9ae10379a504ced6cea018b135e2f8ca"><code>8f3de49</code></a> <b>ui:</b> ♻️ drive navigation bar contrast from shared code</summary>

  > Navigation bar contrast was an Android-only concern leaking into the
  > common App() signature as a callback the launcher had to wire up. Move
  > it behind an expect/actual composable next to SystemBarsVisible, which
  > already models the same kind of platform system-bar tweak.
  >
  > This drops the parameter from App(), the LaunchedEffect that forwarded
  > it and the SDK_INT branch in AppActivity.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5e4363ee4bc8df5ebb1c5dc6e808b5bd4b0d8b49"><code>5e4363e</code></a> <b>gamelist:</b> ♻️ derive the active-filter check and share filter sections</summary>

  > isActive listed 21 clauses that had to be extended by hand for every new
  > filter; it is exactly "differs from the default state", so it is now
  > written that way and cannot fall behind GameListFilterState again. Covered
  > by tests, since the behaviour is no longer obvious from reading it.
  >
  > The release-year bounds were literals repeated across the state defaults,
  > the query and the slider, with the upper one frozen at 2026; they are now
  > shared constants and the upper bound follows the clock.
  >
  > fetchPage carried three detekt suppressions for its size: the filter
  > clauses and the sort clause move into their own functions.
  >
  > The filter sheet repeated the same 15-line block for each of the seven
  > multi-select sections and the four range sliders. Two local composables
  > replace all eleven; the fixed option sets become top-level lists.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d5f309c104cdddf948cfd5c2407b9d642d2e7c33"><code>d5f309c</code></a> <b>ui:</b> ♻️ split the detail sections and the nav graph by concern</summary>

  > GameDetailContent held sixteen composables in one 730-line file; they now
  > sit in three files grouped by what they render (ratings and time to beat,
  > taxonomy chips, media and related games), leaving the entry point as the
  > section list it always was.
  >
  > AppNavDisplay's entryProvider was a 150-line lambda covering every
  > destination in the app. It is now four extension functions, one per area,
  > so a destination is found by its feature rather than by scrolling.
  >
  > Behaviour is unchanged; the repeated "read the session and fall back to
  > the login view" pair is the one thing that became shared.

  </details>
- [`16f14d0`](https://github.com/gamerlogue/app/commit/16f14d06c7757fcddd7a6fceb161ecb85a8b5395) **navigation:** ♻️ share one-shot handoffs
- [`5b0cddc`](https://github.com/gamerlogue/app/commit/5b0cddc1ff8f32a901179fc1a24aab2a5b5a3e73) **igdb:** ♻️ validate multiquery result types
- [`3e08c41`](https://github.com/gamerlogue/app/commit/3e08c4143c26fe476bcfd5e4006024174a2acee9) **game:** ♻️ simplify detail queries and status toggles
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6c863a46d493de78467f2b446a628f83f3227c00"><code>6c863a4</code></a> 🔄 remove NavHandoff and clean up game detail seeding</summary>

  > - Delete `NavHandoff` utility class
  > - Remove `GameHandoff` and initial seed state handling from `GameDetailViewModel`
  > - Remove unused `GameDetailViewModel.inject(Game)` overload
  > - Inline map-based storage directly into `ImportHandoff` in `LibraryImportViewModel`

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ef54ff7440c499efa7f43535cf6f867879cd6ff8"><code>ef54ff7</code></a> <b>desktop:</b> 📦 migrate app icon to Compose Multiplatform resources</summary>

  > - Move `AppIcon.png` to `composeResources/drawable/app_icon.png`
  > - Add `libs.compose.resources` dependency to `desktopApp`
  > - Update `Main.kt` window icon to use generated `Res.drawable.app_icon` with `org.jetbrains.compose.resources.painterResource`
  > - Update Linux packaging configuration to point to the new icon path

  </details>
- [`92a2f5b`](https://github.com/gamerlogue/app/commit/92a2f5b7cfcd3a6046354d88b108666043483ddc) **auth:** ♻️ use `apply` for concise Bundle initialization
- [`fba323f`](https://github.com/gamerlogue/app/commit/fba323f7e7c66a238c1f41e86c50e5cd3b808689) **app:** ♻️ remove experimental API annotation from KoinApp
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6f93144f7081dba47b78a849798ef410da22c326"><code>6f93144</code></a> <b>search:</b> 🔍 simplify GameSearchBar and fix keyboard behavior</summary>

  > - Remove redundant `SearchBar` wrapper and use `SearchBarDefaults.InputField` directly within `SearchBarShell`
  > - Eliminate unnecessary `InterceptPlatformTextInput` side effects from the standard `SearchBar` that interfered with the soft keyboard
  > - Apply `fillMaxWidth()` to the search input field modifier to ensure proper layout occupancy

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0d29d02b24f741b4e423b145c63ca297813f1ea3"><code>0d29d02</code></a> <b>game:</b> ♻️ preserve search query when resetting filters</summary>

  > - Update `resetFilter` in `GameListViewModel` to retain the current `searchQuery` while clearing all other filter states and searches.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3496c52622f9ef8424d70d329f1bbca4e8b0eb37"><code>3496c52</code></a> <b>navigation:</b> 🔄 update navigation keys to use sealed interface for better serialization</summary>

  > - Changed navigation keys to implement a sealed interface, improving serialization handling.
  > - Simplified navigation logic by removing the need for a SerializersModule.
  > - Ensured that overrides for title and showBottomBar use custom getters to avoid unnecessary serialization.

  </details>
- [`892a574`](https://github.com/gamerlogue/app/commit/892a5742d1fd6c8a4d370ad699fb660602b034af) **http:** 🔄 streamline imports and remove unused dependencies in HttpModule
- <details><summary><a href="https://github.com/gamerlogue/app/commit/82067fd9a033ace2d254e9df120d61cabf6afab9"><code>82067fd</code></a> <b>ui:</b> 🔄 improve layout readability and streamline modifier usage</summary>

  > - Fix import reordering for consistency.
  > - Enhance code readability by adding block structure in `GlobalExceptionBottomSheet`.
  > - Improve AnimatedVisibility and text formatting for technical details.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/097e02b65bdb315b3ae0f6caa701af2864d3139c"><code>097e02b</code></a> <b>ui:</b> ♻️ restructure AppTheme and improve theme management</summary>

  > - Refactor `AppTheme` to include `isDark` property for better theme mapping.
  > - Move `AppTheme` to `ui.theme` package.
  > - Simplify `isDarkTheme` determination logic in `Theme.kt`.
  > - Replace `derivedStateOf` with `AppTheme.of` for theme selection in `AppearanceScreen`.
  > - Update `SettingsViewModel` to handle dark mode logic using `isDark`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ab840f5ee89c63c41b2342b24010ef48615d297c"><code>ab840f5</code></a> <b>ui:</b> 🔄 remove unused title properties and streamline Scaffold initialization</summary>

  > - Remove redundant `title` parameters from `DiscoverScreen` and `GameListScreen`.
  > - Enhance `Scaffold` with seeded `NavigationSuiteScaffoldState` to prevent animation glitches.
  > - Set default value for the `title` property in `ScreenScaffold`.
  > - Adjust logic to simplify `topBar` initialization for cleaner code.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1a4a7f41d186dd5f735d04c2ae7c9cdfd9c2e804"><code>1a4a7f4</code></a> <b>ui:</b> ♻️ replace compositionLocalOf with staticCompositionLocalOf and centralize transition logic</summary>

  > - Refactor `LocalSharedTransitionScope` to use `staticCompositionLocalOf` for consistent static composition handling.
  > - Consolidate transition animations with a reusable `fadeTransition` definition.
  > - Optimize `entryProvider` initialization with `remember` for better performance.
  > - Simplify transition specifications by reusing `fadeTransition` across all scene strategies.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/39c21cacf68310ddcb8dec3aa579d3364b2d55c9"><code>39c21ca</code></a> <b>settings:</b> ♻️ centralize preferences behind AppPreferences</summary>

  > Theme.kt built its own settings StateFlow over a rememberCoroutineScope,
  > a composition-scoped flow for state that outlives every composition and a
  > second source over the same key as the ViewModel's. One injected facade now
  > owns the key names and the meaning of an absent value, and hands out typed
  > flows instead of Boolean?.
  >
  > SettingsViewModel is left with logout(); AppearanceScreen reads the facade
  > directly, injected in the body because nav3ksp turns @Branch parameters
  > into nav key properties.

  </details>
- [`58d8fa2`](https://github.com/gamerlogue/app/commit/58d8fa2cac245444370d2fb929d3c80aa36849e1) **ui:** 🔄 convert webViewNestedScrollModifier to Modifier extension function
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d4122522cd548b66859c0e7c7d183af6e14b63ba"><code>d412252</code></a> <b>ui:</b> 🌐 migrate count-based string resources to plurals</summary>

  > - Convert language count, imported items, selected items, and column count strings to plurals resources
  > - Update Italian localization resources with appropriate plural quantity rules
  > - Update GameDetailsList component to use pluralStringResource

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3516ad6689c2166b1d01ef1ff612122d3c7901aa"><code>3516ad6</code></a> <b>android:</b> 🎨 migrate variant launcher icons to flavor source sets</summary>

  > - Move variant launcher icons (`alpha`, `beta`, `debug`) from `main` to their respective `src/{flavor,buildType}/res` directories
  > - Standardize resource names to `ic_launcher*` across all variants, relying on Gradle source set overlaying
  > - Remove `appIcon` manifest placeholder from `build.gradle.kts` and set `android:icon="@mipmap/ic_launcher"` in `AndroidManifest.xml`
  > - Update `AGENTS.md` with new launcher icon structure and regeneration workflow

  </details>
- [`44049e2`](https://github.com/gamerlogue/app/commit/44049e2885cd484b9f7ec334eb81257abbfd910d) **ui:** 🔄 use explicit 'this' receiver in webViewNestedScrollModifier
- <details><summary><a href="https://github.com/gamerlogue/app/commit/42ecd2fab398315c0a6bdb402182663075dccba5"><code>42ecd2f</code></a> <b>services:</b> ♻️ remove secondary store login flow and clean up suppressions</summary>

  > - Remove `storeLoginUrl` from `ServiceConnector` and manual login handling from `WebSession` and `ServiceWebView`
  > - Update `LinkedServicesViewModel` and `ServiceSyncScreen` to remove store login confirmation and prompts
  > - Clean up redundant `@Suppress("unused")` annotations across dependency injection modules
  > - Add `@Suppress("EmptyMethod")` annotations to no-op JVM platform composable functions

  </details>
- [`7dfcc63`](https://github.com/gamerlogue/app/commit/7dfcc633f5629b642a58ad14a5fd44c6a1b046db) **services:** 🔄 convert isServiceSyncSupported from function to property
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f1f242cfbb0e01121857ef813c192a75d254da4e"><code>f1f242c</code></a> <b>auth:</b> 🔄 add `@Throws` annotations to API and auth helpers</summary>

  > - Add explicit `@Throws` annotation to `basicAuth` in `ApiClientSupport`
  > - Annotate `start`, `handleCallback`, and `writeResponse` in `LoopbackAuthServer` with `@Throws`

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/37fcf789fe58934ebc75e385af4a14f489673865"><code>37fcf78</code></a> 🔄 suppress SameReturnValue warnings across sharedUI</summary>

  > - Add `@Suppress("SameReturnValue")` annotations to constant getters in `Platform` and `ServiceConnector`

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c11f8bf2d1b986a5872bddac6a05c617899db6f1"><code>c11f8bf</code></a> 🔄 remove redundant @Throws annotations and refine Android URL handling</summary>

  > - Remove unnecessary `@Throws` annotations across `ApiClientSupport`, `LoopbackAuthServer`, and `UriHandler`
  > - Refactor `AndroidUriHandler.openURL` context reflection to use early returns and catch `NoSuchFieldException` and `ClassCastException`

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5f84586f308992a69261d43f0012b21d64eb834a"><code>5f84586</code></a> <b>ui:</b> 🔄 simplify service sync completion and clean up image viewer parameters</summary>

  > - Replace `CompletionContent` with dedicated `ErrorContent` in `ServiceSyncScreen`, automatically finishing on sync success
  > - Remove unused `settings__service_done` string resources and `CheckCircleW500Rounded` icon
  > - Remove unused overlay height and scrim parameters from `FullscreenImageViewer` and `TopOverlay`

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/55c8b0b42a63ac17cea82e5b70a1214be1b5b134"><code>55c8b0b</code></a> <b>auth:</b> 🔄 add explicit types and update coroutine delay duration</summary>

  > - Specify explicit return type for GamerlogueAuthenticatorService.onBind
  > - Add explicit ScheduledExecutorService type to watchdog in LoopbackAuthServer
  > - Update AuthenticationHandlerTest to use 50.milliseconds for coroutine delay

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/259bee0b2b79956b1d22d2eff43d6ae8e5ed1501"><code>259bee0</code></a> <b>services:</b> ♻️ use multi-dollar string interpolation in UbisoftApi</summary>

  > - Replace `${'$'}` string escaping with Kotlin multi-dollar raw string literal syntax (`$$"""`) in `GET_OWNED_GAMES_QUERY`

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9005ed9aebd4b9c0fadba9cfc23c927234698d08"><code>9005ed9</code></a> <b>sharedUI:</b> 🔄 use Kotlin Duration for coroutine delays and timeouts</summary>

  > - Convert raw millisecond constants to `Duration.milliseconds` across `GameMatcher`, `ServiceWebView`, and `GameListViewModel`
  > - Update `delay` and `withTimeoutOrNull` calls to use `kotlin.time.Duration` overloads

  </details>
- [`ed2b5d8`](https://github.com/gamerlogue/app/commit/ed2b5d879445c87b2f2949778730e84003bb4a4f) **auth:** 🔄 suppress SameParameterValue warning in JvmAuthTokenProvider
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c0829218c7ab082f3f08b9673ef0c0f0fb2aaec3"><code>c082921</code></a> 🧹 remove unused OptIn annotations and update inspection profiles</summary>

  > - Remove redundant `@OptIn` annotations for experimental APIs across shared UI screens, components, and view models
  > - Remove unused `@file:OptIn(ExperimentalWasmDsl::class)` annotations in `sharedUI` and `webApp` Gradle build scripts
  > - Disable `unused` and `UnnecessaryModuleDependencyInspection` in default project inspection settings

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/082a1c119c778da680c895b92ca8e5784ef1d2af"><code>082a1c1</code></a> <b>ui:</b> ♻️ move shared widgets to components and fix events lint</summary>

  > - Split DiscoverScreen: events block to DiscoverEvents.kt (detekt TooManyFunctions)
  > - Move FeaturedEvent/BucketLabel, pressMorphShape and SectionIcon to ui/components
  > - Move Game.ratingScore/ratingLabel and Event.startYear to extensions/igdb
  > - EventListScreen: status composables to EventListStatus.kt, read scroll position
  >   via snapshotFlow instead of in composition
  > - EventsViewModel: fix constant naming, ComplexCondition and ReturnCount
  > - AGENTS.md: shared code placement rule, AgentBridge get_problems check
  > - Drop unused OptIn imports and reformat long lines in Discover

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4bacf53e384f922d11ca7e4d119e6ad1424552b9"><code>4bacf53</code></a> <b>ui:</b> 🔄 optimize game list state management, filtering, and pagination</summary>

  > - Inject DiscoverSection and eventId parameters directly into GameListViewModel and execute initial fetch in init
  > - Defer filter range slider updates to onValueChangeFinished to eliminate redundant network requests while dragging
  > - Preserve searchable filter option names across sheet dismissals by tracking knownOptions in UiState
  > - Decouple GameListResults from GameListViewModel by accepting UiState directly and hoisting GameListFilterSheet to GameListScreen
  > - Optimize scroll pagination detection using snapshotFlow on LazyGridState to avoid recompositions
  > - Extract SortSection and update Material3 bottom sheet implementation in GameListFilterSheet

  </details>
- [`49a88ce`](https://github.com/gamerlogue/app/commit/49a88cedd528fd025e0f8d0a13a81ade7eb4e177) ♻️ support modern IGDB metadata localization
- [`c08e2ac`](https://github.com/gamerlogue/app/commit/c08e2ac87a466fef8d7c0d061149519d4bdd5344) **game:** 🔄 suppress SpreadOperator warning in GameDetailViewModel
- <details><summary><a href="https://github.com/gamerlogue/app/commit/18dcfa7fe9050203a256663c51f8cba10d9c26e5"><code>18dcfa7</code></a> <b>ui:</b> ♻️ add connected action button group and standard modifier param</summary>

  > - ConnectedActionButtonGroup: connected look with plain buttons, for
  >   options that act (open a link) rather than select.
  > - Shape choice shared between the toggle and action groups.
  > - rowModifier renamed to modifier and made the first optional parameter,
  >   per Compose conventions; callers updated.
  > - Drop unused imports.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c7095dca50d1803ea6c9ffed469cedde7494eacf"><code>c7095dc</code></a> <b>viewer:</b> ♻️ save images with FileKit</summary>

  > Replace the hand-written MediaStore, AWT FileDialog and JS download code
  > with FileKit: saveImageToGallery on Android, openFileSaver on desktop,
  > download on web. Image bytes are fetched in common code.
  >
  > On Android 8-9 the gallery is shared storage: WRITE_EXTERNAL_STORAGE is
  > now declared with maxSdkVersion 28 (replacing the implied, unbounded one
  > that was removed) and requested at runtime before saving.

  </details>
- [`0db7a06`](https://github.com/gamerlogue/app/commit/0db7a066c1bbfc10f708e6d2c55b10888f4b328c) **settings:** 🎨 make appearance TotalItems private
- <details><summary><a href="https://github.com/gamerlogue/app/commit/76c395426c4170919b7140d7d11d2cd5efe47fce"><code>76c3954</code></a> <b>settings:</b> ♻️ describe settings entries with a typed list</summary>

  > Replace the remembered map of Triples with a list of SettingsEntry, so
  > adding an entry is a single line and segmented shapes follow the list size.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/961439d9cb8e17cbe6ccc74479e05bc8e0227354"><code>961439d</code></a> <b>ui:</b> ♻️ promote game detail status to shared StatusMessage</summary>

  > Container colors and shape become parameters, defaulting to the game
  > detail look, so other screens can reuse the expressive status layout.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/86ed0e931f69abda750369094701ca93afeea5a8"><code>86ed0e9</code></a> <b>ui:</b> 🎨 opt-in to ExperimentalMaterial3Api for TooltipBox, GameToolbar, and AddToLibrarySheet</summary>

  > - Added @OptIn annotation to enable usage of ExperimentalMaterial3Api in multiple UI components.
  > - This change allows for the use of new Material3 features while maintaining compatibility.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2014b3afb515fc009d1465ec42a329fe0f6b00ca"><code>2014b3a</code></a> <b>ui:</b> 🎨 update ToggleButtonDefaults API calls in ConnectedButtonGroup</summary>

  > - Replaced `toggleButtonColors` with `colors` for `ToggleButtonDefaults`.
  > - Updated `shapes()` to `shapesFor(ToggleButtonDefaults.MinHeight)` for single item shapes configuration.

  </details>

### 📝 Docs changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/270b75816fe82b315f678bfe99673cac88286f0f"><code>270b758</code></a> 📝 record the http cache rule, token storage and Koin plugin quirks</summary>

  > Written down because each one cost time to rediscover:
  > - Never install HttpCache on a user-authenticated client, and why.
  > - Where the session token lives on each platform.
  > - App.kt must not read the back stack, with the recomposition chain that makes
  >   it matter.
  > - The Koin compiler plugin silently refuses to register a KtorHttpClient
  >   provider, and its checker reports false KOIN-D002 on qualified get calls.

  </details>
- [`4303896`](https://github.com/gamerlogue/app/commit/430389621bd0ae02e770e792a1041784d96981d1) **project:** 📝 refresh development guidance
- [`50c35ed`](https://github.com/gamerlogue/app/commit/50c35ed6d7dab30df70a0a16433f9493f9401f5c) 📝 add AGENTS.md for coding guidance and best practices
- [`8ab0ff9`](https://github.com/gamerlogue/app/commit/8ab0ff953dd034102f874899a194cecec17ad9fb) 📝 update AGENTS.md with auth architecture and local network guidance
- <details><summary><a href="https://github.com/gamerlogue/app/commit/28ffca841d33da641b87e9454377b76f42003c03"><code>28ffca8</code></a> 📝 update AGENTS.md with Kotlin 2.4 and Material 3 Expressive conventions</summary>

  > - Add conventions for Kotlin 2.4 features including explicit backing fields, guard conditions, and single-expression functions
  > - Document Material 3 Expressive UI design guidelines covering emphasized typography, shapes, loading indicators, and motion schemes

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/28ff8946e45ad386239ac64988c02e54bcd66e72"><code>28ff894</code></a> 📝 update AGENTS.md with Koin compiler plugin guidance</summary>

  > - Remove outdated Koin compiler Kotlin version warning
  > - Document Koin compiler 1.2.x test compilation safety workaround

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/06672228d74ec37be1b4ebac8b9506ca06bf1dca"><code>0667222</code></a> 📝 fix typos and grammar in documentation and string resources</summary>

  > - Fix spelling, grammar, and punctuation in KDocs and inline comments across connectors, view models, and modules
  > - Refine wording in `library__played_time_description` string resource for consistency
  > - Rename local variable `kdate` to `date` in `convertMillisToDate` helper function

  </details>

### ✅ Tests

- <details><summary><a href="https://github.com/gamerlogue/app/commit/4f06d4f06ecb6ce396f46c687e64b3d3eb9a1d50"><code>4f06d4f</code></a> ✅ follow ErrorState.error becoming a list</summary>

  > Missed in d603e48: the assertion still read the single-error field, so the
  > test source did not compile against the new state.

  </details>

### 👷 Building scripts changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/8a08566dc46fe32974125da597c37ff5d06f72c3"><code>8a08566</code></a> <b>deps:</b> ➕ add java-keyring and ktor-client-mock</summary>

  > java-keyring (jvmMain) backs the desktop session token with the OS credential
  > store; ktor-client-mock (jvmTest) is needed to exercise the HTTP client plugins
  > without a network.

  </details>
- [`0043e49`](https://github.com/gamerlogue/app/commit/0043e49aa815373a3a7d9541e5a63e8de462e1ac) **android:** 🔧 grant local network access on debug installs for API 36+
- [`9249a45`](https://github.com/gamerlogue/app/commit/9249a4595ce98465bd6030185324eec8989817da) **deps:** ➕ add okio dependency
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7da2c68267cc769d16cb37d4827a61f7349a0488"><code>7da2c68</code></a> <b>android:</b> 🔧 declare app_name via resValue and remove Compose resource directory mapping</summary>

  > - Add `app_name` as an Android `resValue` for use by platform XML resources like `authenticator.xml`
  > - Remove `sourceSets` mapping that linked shared UI Compose resources into Android resources

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c52b3a3b7f94b8da030a266456553755d4fc28d3"><code>c52b3a3</code></a> <b>sharedUI:</b> 🔧 disable Koin compile safety for JVM test compilation</summary>

  > - Disable Koin compiler plugin `compileSafety` for the `compileTestKotlinJvm` task to work around test definition visibility issues
  > - Update comments in `HttpCacheAuthTest` and `PlatformModuleBindingTest` to explain runtime resolution
  > - Add task description to `applyNodePolyfillPlugin` in Gradle configuration

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fabefa3b0e60a0a73d3bdf78d07df935434299b2"><code>fabefa3</code></a> <b>deps:</b> Bump the github-actions group with 5 updates</summary>

  > Bumps the github-actions group with 5 updates:
  >
  > | Package | From | To |
  > | --- | --- | --- |
  > | [actions/checkout](https://github.com/actions/checkout) | `4` | `7` |
  > | [actions/setup-java](https://github.com/actions/setup-java) | `4` | `6` |
  > | [actions/upload-artifact](https://github.com/actions/upload-artifact) | `4` | `7` |
  > | [actions/download-artifact](https://github.com/actions/download-artifact) | `4` | `8` |
  > | [softprops/action-gh-release](https://github.com/softprops/action-gh-release) | `1` | `3` |
  >
  >
  > Updates `actions/checkout` from 4 to 7
  > - [Release notes](https://github.com/actions/checkout/releases)
  > - [Changelog](https://github.com/actions/checkout/blob/main/CHANGELOG.md)
  > - [Commits](https://github.com/actions/checkout/compare/v4...v7)
  >
  > Updates `actions/setup-java` from 4 to 6
  > - [Release notes](https://github.com/actions/setup-java/releases)
  > - [Commits](https://github.com/actions/setup-java/compare/v4...v6)
  >
  > Updates `actions/upload-artifact` from 4 to 7
  > - [Release notes](https://github.com/actions/upload-artifact/releases)
  > - [Commits](https://github.com/actions/upload-artifact/compare/v4...v7)
  >
  > Updates `actions/download-artifact` from 4 to 8
  > - [Release notes](https://github.com/actions/download-artifact/releases)
  > - [Commits](https://github.com/actions/download-artifact/compare/v4...v8)
  >
  > Updates `softprops/action-gh-release` from 1 to 3
  > - [Release notes](https://github.com/softprops/action-gh-release/releases)
  > - [Changelog](https://github.com/softprops/action-gh-release/blob/master/CHANGELOG.md)
  > - [Commits](https://github.com/softprops/action-gh-release/compare/v1...v3)
  >
  > ---
  > updated-dependencies:
  > - dependency-name: actions/checkout
  >   dependency-version: '7'
  >   dependency-type: direct:production
  >   update-type: version-update:semver-major
  >   dependency-group: github-actions
  > - dependency-name: actions/setup-java
  >   dependency-version: '6'
  >   dependency-type: direct:production
  >   update-type: version-update:semver-major
  >   dependency-group: github-actions
  > - dependency-name: actions/upload-artifact
  >   dependency-version: '7'
  >   dependency-type: direct:production
  >   update-type: version-update:semver-major
  >   dependency-group: github-actions
  > - dependency-name: actions/download-artifact
  >   dependency-version: '8'
  >   dependency-type: direct:production
  >   update-type: version-update:semver-major
  >   dependency-group: github-actions
  > - dependency-name: softprops/action-gh-release
  >   dependency-version: '3'
  >   dependency-type: direct:production
  >   update-type: version-update:semver-major
  >   dependency-group: github-actions
  > ...

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0e69ac23aab702c1a3ed9d7ef871e064269e2d4f"><code>0e69ac2</code></a> <b>deps:</b> Bump the gradle group with 7 updates</summary>

  > Bumps the gradle group with 7 updates:
  >
  > | Package | From | To |
  > | --- | --- | --- |
  > | org.jetbrains.compose.material3:material3 | `1.12.0-alpha03` | `1.13.0-alpha01` |
  > | org.jetbrains.compose.material3:material3-adaptive-navigation-suite | `1.12.0-alpha03` | `1.13.0-alpha01` |
  > | [io.github.panpf.sketch4:sketch-compose](https://github.com/panpf/sketch) | `4.6.0` | `4.7.0` |
  > | [io.github.panpf.sketch4:sketch-http](https://github.com/panpf/sketch) | `4.6.0` | `4.7.0` |
  > | [uk.uuid.slf4j:slf4j-android](https://github.com/nomis/slf4j-android) | `2.0.19-0` | `2.0.20-0` |
  > | [io.github.panpf.zoomimage:zoomimage-compose](https://github.com/panpf/zoomimage) | `1.6.0` | `1.7.0` |
  > | [com.github.gmazzo.buildconfig](https://github.com/gmazzo/gradle-buildconfig-plugin) | `6.1.1` | `6.1.2` |
  >
  >
  > Updates `org.jetbrains.compose.material3:material3` from 1.12.0-alpha03 to 1.13.0-alpha01
  >
  > Updates `org.jetbrains.compose.material3:material3-adaptive-navigation-suite` from 1.12.0-alpha03 to 1.13.0-alpha01
  >
  > Updates `org.jetbrains.compose.material3:material3-adaptive-navigation-suite` from 1.12.0-alpha03 to 1.13.0-alpha01
  >
  > Updates `io.github.panpf.sketch4:sketch-compose` from 4.6.0 to 4.7.0
  > - [Release notes](https://github.com/panpf/sketch/releases)
  > - [Changelog](https://github.com/panpf/sketch/blob/main/CHANGELOG.md)
  > - [Commits](https://github.com/panpf/sketch/compare/4.6.0...4.7.0)
  >
  > Updates `io.github.panpf.sketch4:sketch-http` from 4.6.0 to 4.7.0
  > - [Release notes](https://github.com/panpf/sketch/releases)
  > - [Changelog](https://github.com/panpf/sketch/blob/main/CHANGELOG.md)
  > - [Commits](https://github.com/panpf/sketch/compare/4.6.0...4.7.0)
  >
  > Updates `io.github.panpf.sketch4:sketch-http` from 4.6.0 to 4.7.0
  > - [Release notes](https://github.com/panpf/sketch/releases)
  > - [Changelog](https://github.com/panpf/sketch/blob/main/CHANGELOG.md)
  > - [Commits](https://github.com/panpf/sketch/compare/4.6.0...4.7.0)
  >
  > Updates `uk.uuid.slf4j:slf4j-android` from 2.0.19-0 to 2.0.20-0
  > - [Commits](https://github.com/nomis/slf4j-android/compare/slf4j-android-2.0.19-0...slf4j-android-2.0.20-0)
  >
  > Updates `io.github.panpf.zoomimage:zoomimage-compose` from 1.6.0 to 1.7.0
  > - [Release notes](https://github.com/panpf/zoomimage/releases)
  > - [Changelog](https://github.com/panpf/zoomimage/blob/main/CHANGELOG.md)
  > - [Commits](https://github.com/panpf/zoomimage/compare/1.6.0...1.7.0)
  >
  > Updates `com.github.gmazzo.buildconfig` from 6.1.1 to 6.1.2
  > - [Release notes](https://github.com/gmazzo/gradle-buildconfig-plugin/releases)
  > - [Commits](https://github.com/gmazzo/gradle-buildconfig-plugin/compare/v6.1.1...v6.1.2)
  >
  > ---
  > updated-dependencies:
  > - dependency-name: org.jetbrains.compose.material3:material3
  >   dependency-version: 1.13.0-alpha01
  >   dependency-type: direct:production
  >   update-type: version-update:semver-minor
  >   dependency-group: gradle
  > - dependency-name: org.jetbrains.compose.material3:material3-adaptive-navigation-suite
  >   dependency-version: 1.13.0-alpha01
  >   dependency-type: direct:production
  >   update-type: version-update:semver-minor
  >   dependency-group: gradle
  > - dependency-name: org.jetbrains.compose.material3:material3-adaptive-navigation-suite
  >   dependency-version: 1.13.0-alpha01
  >   dependency-type: direct:production
  >   update-type: version-update:semver-minor
  >   dependency-group: gradle
  > - dependency-name: io.github.panpf.sketch4:sketch-compose
  >   dependency-version: 4.7.0
  >   dependency-type: direct:production
  >   update-type: version-update:semver-minor
  >   dependency-group: gradle
  > - dependency-name: io.github.panpf.sketch4:sketch-http
  >   dependency-version: 4.7.0
  >   dependency-type: direct:production
  >   update-type: version-update:semver-minor
  >   dependency-group: gradle
  > - dependency-name: io.github.panpf.sketch4:sketch-http
  >   dependency-version: 4.7.0
  >   dependency-type: direct:production
  >   update-type: version-update:semver-minor
  >   dependency-group: gradle
  > - dependency-name: uk.uuid.slf4j:slf4j-android
  >   dependency-version: 2.0.20-0
  >   dependency-type: direct:production
  >   update-type: version-update:semver-patch
  >   dependency-group: gradle
  > - dependency-name: io.github.panpf.zoomimage:zoomimage-compose
  >   dependency-version: 1.7.0
  >   dependency-type: direct:production
  >   update-type: version-update:semver-minor
  >   dependency-group: gradle
  > - dependency-name: com.github.gmazzo.buildconfig
  >   dependency-version: 6.1.2
  >   dependency-type: direct:production
  >   update-type: version-update:semver-patch
  >   dependency-group: gradle
  > ...

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f3edd6126c613c58b8414718aad431ecce72685a"><code>f3edd61</code></a> <b>deps:</b> 🔧 bump logbackClassic to version 1.6.5 and spraypaintkt to version 3.0.0-rc2</summary>

  > - Updated dependencies to ensure compatibility and access to the latest features and fixes.

  </details>

### 👷 CI changes

- [`89beff5`](https://github.com/gamerlogue/app/commit/89beff5f145aad0a3272bf10aeb1ecf2ba362b92) ⬆️ update JDK version from 21 to 25 in build_release workflow
- <details><summary><a href="https://github.com/gamerlogue/app/commit/49775e2f208bf143aad89929867c1fb0d7d8d81a"><code>49775e2</code></a> ✨ update permissions for GitHub Actions workflows</summary>

  > - Added read permission for contents in the main workflow
  > - Set write permission for contents in web_build and release_assets jobs
  > - Ensures proper access levels for build and release processes

  </details>

### Other changes

- [`948b745`](https://github.com/gamerlogue/app/commit/948b74585e65229792a70bc3c3cd7b7e188ca018) **deps:** 🔧 bump library versions and Gradle wrapper to 9.7.0
- [`0346940`](https://github.com/gamerlogue/app/commit/0346940283f97cf3d71d93181c10e5c70faae3bc) Update IDE project settings configuration
- [`b37d148`](https://github.com/gamerlogue/app/commit/b37d148a66ac24b60c66bc3064789c65609d80b2) **deps:** ⬆️ bump Gradle wrapper to 9.7.1
- [`b28bfbf`](https://github.com/gamerlogue/app/commit/b28bfbf09ab86e9ecbf62dcc3bd8b5603bfecb69) **deps:** 🔧 bump AGP to 9.3.2 and Compose Multiplatform to 1.12.0
- [`0a23678`](https://github.com/gamerlogue/app/commit/0a2367805f790bc32d8b91a9228135bfe48ede4f) **detekt:** 🔧 allow UPPER_SNAKE_CASE constants and increase destructuring limit
- [`8ec02ab`](https://github.com/gamerlogue/app/commit/8ec02abd7c37d66ffb3cc77e18faf2de8bb74299) **ide:** ⚙️ update MCP server configuration
- [`ffb3be8`](https://github.com/gamerlogue/app/commit/ffb3be8a69a516309044cff4caa32a678089685e) Chore(deps): ⬆️ update Gradle wrapper, Kotlin, and dependencies
- [`5110898`](https://github.com/gamerlogue/app/commit/5110898909f1b63c9f000a83caa170e6f5f64ebe) **mcp:** 🔧 update server port to 8643 and enable static port
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7d0bd296b1a0fcd3a4b333c1650381cccb72fdd0"><code>7d0bd29</code></a> <b>android:</b> 🎨 update monochrome launcher icons and cleanup unused icon assets</summary>

  > - Update `ic_launcher_monochrome.png` across all mipmap density buckets
  > - Remove unused launcher background resources for alpha, beta, and dev variants
  > - Delete obsolete `gen_monochrome_icons.py` script

  </details>
- [`8a50ee6`](https://github.com/gamerlogue/app/commit/8a50ee6fdbd99edf8e130934abf6d1dda93a8db4) **ide:** 🔧 add "Project files owned" custom scope

### 🔀 Pull Requests

- [`fd38918`](https://github.com/gamerlogue/app/commit/fd3891845285151cc8005a4cc218c31fdb93790e) Merge pull request #13 from gamerlogue/dependabot/github_actions/github-actions-c5f29f1f99
- [`fcd72a5`](https://github.com/gamerlogue/app/commit/fcd72a521d6eda2bc5eef23253e8b2da27be2518) Merge pull request #14 from gamerlogue/dependabot/gradle/gradle-8740273506

<a name="0.3.0"></a>
## [0.3.0](https://github.com/gamerlogue/app/compare/0.2.0...0.3.0)

> Released on August 14, 2026

### ✨ Features

- [`37fa634`](https://github.com/gamerlogue/app/commit/37fa63479f94ad32568c02e5b4454346a2008448) **ui:** ✨ add cross-platform AppVerticalScrollbar component
- [`87da061`](https://github.com/gamerlogue/app/commit/87da061603fb927d284a5e26964b898c74091a91) **search:** ✨ extract GameSearchButton and GameListSearchBar components
- <details><summary><a href="https://github.com/gamerlogue/app/commit/04cf04c6fb9c30411528fa73823f55749ea73882"><code>04cf04c</code></a> <b>events:</b> ✨ add IGDB events support with upcoming and past event lists</summary>

  > Introduced events as a new feature, including:
  > - Upcoming and past event lists.
  > - Event details with logos, descriptions, live stream links, and networks.
  > - Integration with game list scoped to an event's games.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/42a2cc40af775270add8d4ec132ae3138f9cdca5"><code>42a2cc4</code></a> <b>ui/android:</b> ✨ enable dynamic navigation bar contrast adjustment</summary>

  > - Added `LaunchedEffect` to toggle navigation bar contrast based on bottom bar visibility in `App`.
  > - Updated `AppActivity` to dynamically manage `isNavigationBarContrastEnforced` on supported Android versions.

  </details>

### 🐛 Bug Fixes

- [`25c172a`](https://github.com/gamerlogue/app/commit/25c172a815c453a9864c91dd8b695a92d4c8d1b5) **ui:** 🐛 animate bottom sheet dismissal before triggering onDismiss callback
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7f52d6025fd0f3f2103249d4385c445d5bf958dd"><code>7f52d60</code></a> <b>android:</b> 📱 change AppActivity windowSoftInputMode to adjustResize</summary>

  > Update `android:windowSoftInputMode` from `adjustPan` to `adjustResize` in `AndroidManifest.xml` so the activity resizes when the soft keyboard is displayed.

  </details>
- [`1f0341e`](https://github.com/gamerlogue/app/commit/1f0341e4f3e6499cb0a325b2114ece681b2a637f) **ui:** 🐛 add navigationBarsPadding to GameToolbar for proper bottom offset adjustment

### 💄 UI & Style

- [`f88bb84`](https://github.com/gamerlogue/app/commit/f88bb84dc22b04ad4bbea402cc2cdc8bfdb5d301) **ui:** 💄 unify GameCoverCard usage, carousel layout and library grid cards

### ♻️ Code Refactoring

- [`42e83e7`](https://github.com/gamerlogue/app/commit/42e83e773c142402d935233f4c73016d43e1f156) **nav:** ♻️ migrate game list view to dedicated top-level navigation destination

### 👷 CI changes

- [`632eea9`](https://github.com/gamerlogue/app/commit/632eea9970394f1296fa8c9d43818e7da2b2d6ce) Add GitHub Actions to Dependabot configuration

### Other changes

- [`492a4a9`](https://github.com/gamerlogue/app/commit/492a4a9245d7266f1abd65e0ebda4191dc0ddb14) **config:** 🔧 update IDE inspection profile and conventional commit settings

<a name="0.2.0"></a>
## [0.2.0](https://github.com/gamerlogue/app/compare/0.1.0...0.2.0)

> Released on August 02, 2026

### ✨ Features

- <details><summary><a href="https://github.com/gamerlogue/app/commit/4cec7bf719eb93e22018e6b9075070500fd82e0f"><code>4cec7bf</code></a> ⚙️ Implement Settings and app preferences</summary>

  > Introduces a comprehensive Settings section, allowing users to customize appearance, manage linked services, and persist preferences across sessions.
  >
  > **New Features:**
  > - Added **Settings**, **Appearance**, and **Linked Services** screens.
  > - Implemented persistent preference storage using `multiplatform-settings`.
  > - Added support for manual theme selection (System, Light, Dark) and Dynamic Colors (Android 12+).
  > - Introduced per-app language selection with platform-specific display name resolution for Android, JVM, and Web.
  > - Created a Linked Services UI with brand icons for Steam, PlayStation, Xbox, GOG, and Epic Games.
  >
  > **Architecture & Infrastructure:**
  > - Added `SettingsViewModel` to manage preference state and authentication logout.
  > - Updated `AppTheme` to observe and react to persistent theme settings.
  > - Expanded the navigation graph with `NavKeys` for the new settings screens and sub-pages.
  > - Added `appLanguageSettingsOpener` to handle system-level language settings on Android.
  >
  > **Dependency Updates:**
  > - Added `compose-settings` (UI, Extended, Expressive) for settings components.
  > - Added `multiplatform-settings` (Coroutines, Observable) for reactive preference management.
  > - Added `flagpack-compose` and `countries-core` for locale-related UI elements.
  >
  > **Other Changes:**
  > - Expanded `symbolCraft` configuration with new Material symbols and brand logos (Simple Icons, SVGL).
  > - Added a JS test workaround for Okio in the build script.
  > - Configured `AVAILABLE_LANGUAGES` via `BuildConfig` based on project resources.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/32a25fc8df850bf42d914fbe6d02d0c8aa8d34c6"><code>32a25fc</code></a> 👤 Add Profile screen</summary>

  > Introduces the `ProfileScreen` component, which manages the user's profile view and authentication state.
  >
  > - Shows `LoginView` if the user is not authenticated.
  > - Displays the profile content when a valid access token is present.
  > - Adds a "Settings" action button to the global top bar using `LocalTopBarState`.
  > - Integrates with Navigation3 using `NavKey` for screen transitions.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f5432d5f3e83bf807f87e2c701061de2cb1bf948"><code>f5432d5</code></a> 🌐 Provide skeletal AuthenticationHandler for Web</summary>

  > Replaces the `TODO` placeholder in `rememberAuthenticationHandler` with a stub implementation of `AuthenticationHandler` and `AuthTokenProvider` for the Web target.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/15399db6ac1e2c51cdbbb0f166bbf0a731f3c06c"><code>15399db</code></a> 🏗️ Add support for custom actions in TopBar</summary>

  > Updates the `TopBar` component and its associated state to allow for custom composable actions to be displayed in the app bar.
  >
  > - Adds a `customActions` property to `TopBarState` to hold an optional composable lambda.
  > - Updates `TopBar.kt` to invoke `customActions` within the `actions` block of the top app bar.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4512ca8deb31be3d92d74f14d65821240d4e5d5d"><code>4512ca8</code></a> <b>i18n:</b> 🇮🇹 Add Italian localization</summary>

  > Adds localized strings for the Italian (`it`) locale in the shared UI module.
  >
  > **Translations included for:**
  > - **Navigation:** Discover, Library, Calendar, Profile, and Settings.
  > - **Game Metadata:** Extensive lists for regions, genres, and themes.
  > - **Library Management:** Section titles (Backlog, Playing, Completed), completion statuses, and entry editing fields.
  > - **Authentication:** Login/logout flows and status feedback.
  > - **Settings:** Appearance, theme selection, and linked services (Steam, Xbox, PlayStation, etc.).
  > - **Common UI:** Error handling, technical details, and general action buttons.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c2b434aee339d8c3b9edc4fa30f718f89905ccad"><code>c2b434a</code></a> <b>skills:</b> 🤖 Add agent skill documentation and reference guides</summary>

  > Adds a comprehensive set of AI agent skill definitions and associated Android developer reference documentation to the `.agents/` and `.claude/` directories. These files provide contextual guidance and code patterns for modern Android development.
  >
  > **New Skills:**
  > - **Adaptive**: Documentation for `FlexBox`, `Grid`, and `MediaQuery` layouts.
  > - **AppFunctions**: Instructions for feature discovery, implementation, and testing of agent-exposed workflows.
  > - **Edge-to-Edge**: Support for drawing behind system bars and handling window insets.
  > - **Navigation 3**: Migration guides and implementation recipes for animations, bottom sheets, and multi-pane layouts.
  > - **R8 Analyzer**: Heuristic and quantitative analysis for ProGuard keep rules and app size optimization.
  > - **Styles**: Guidance for the experimental Compose Styles API and custom design systems.
  > - **Testing Setup**: Harnesses for unit, behavior UI, and screenshot testing (including Compose Preview and Dropshots).
  > - **Verified Email**: Retrieval of cryptographically verified email addresses via Credential Manager.
  >
  > **Other Changes:**
  > - Adds `skills-lock.json` to track versions and hashes of the installed skill sets.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c88d2492bbf4b1364bb99c63ce8b25b54fe747ba"><code>c88d249</code></a> ✨ Reactivate the GameList screen for discover sections</summary>

  > Rework GameListViewModel/Screen around DiscoverSection with pagination,
  > wire the navigation entry and Discover's "see all", and extract the
  > Navigation 3 host into ui/navigation/AppNavDisplay so App.kt is bootstrap only.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0d35b1d79483926163d1dc9422db611c43b4ac84"><code>0d35b1d</code></a> ✨ Implement shared element transitions for game images</summary>

  > Implements shared element transitions for game covers and hero banners when navigating from lists to the detail screen. This provides a seamless visual morphing effect for images across screen transitions.
  >
  > **Shared Transitions:**
  > - Added a `sharedGameElement` modifier to handle `sharedElement` registration within the navigation scope.
  > - Applied shared element keys to `CoverImage`, `Artwork.Image`, and `Screenshot.Image`.
  > - Updated `DiscoverScreen` and `GameHeader` to use consistent shared keys for banner images.
  >
  > **Navigation & Handoff:**
  > - Introduced `GameHandoff`, an in-memory utility to pass `Game` data between screens during navigation. This allows the detail screen to render the transition target instantly without waiting for a network request.
  > - Updated `GameDetailViewModel` to seed its initial state from `GameHandoff`.
  > - Configured `NavDisplay` with `LocalSharedTransitionScope` and custom fade transition specifications.
  >
  > **UI Adjustments:**
  > - Modified `GameDetailScreen` to prioritize rendering the game header if partial data is available from the handoff, even while full details are still loading.
  > - Wrapped navigation entries in a `CompositionLocalProvider` to expose the `SharedTransitionScope`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/13a7348f54a5500e06d6d562b50621469dbf9461"><code>13a7348</code></a> ✨ Stream library entries with page-based pagination</summary>

  > Load library entries page by page (forEachPage/allPages) and merge them
  > into the UI as they arrive, instead of a single capped request. Switch the
  > JSON:API pagination strategy to PAGE_BASED to match the backend, which was
  > ignoring offset params and capping results at 10.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b5b94ccd5ec7647357b221258e3567f5b1f01d00"><code>b5b94cc</code></a> ✨ Add client-side store sync engine for linked services</summary>

  > Connect Steam/PSN/Xbox/GOG/Epic and sync owned library + wishlist entirely
  > client-side (no backend, no API keys): the user logs into the official store
  > in a WebView and injected same-origin JS reads/writes the data.
  >
  > - ServiceConnector: one abstract per-service object holding identity, IGDB
  >   mapping metadata and the WebView automation recipe; connectors/* override
  >   only URLs + scripts. Per-operation API-vs-JS path (PSN reads owned via the
  >   trophy API, the rest via JS).
  > - GameMatcher: maps store games to IGDB via external_games + websites URL,
  >   with a throttled multiquery name fallback (429-safe).
  > - LibrarySync: importOwned/importWishlist, pullWishlist and the outgoing
  >   push computation (backlog -> store wishlist), platform-family aware.
  > - PsnApi: npsso -> token -> trophy titles (covers PS3/Vita/disc games).
  > - isServiceSyncSupported expect/actual (disabled on web).

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/69a35d3632dd52218b84642fc7be516c72ee5a28"><code>69a35d3</code></a> ✨ Add linked services screen with import &amp; wishlist previews</summary>

  > Wire the Linked Services UI on top of the sync engine.
  >
  > - ServiceWebView: drives one store automation flow in a WebView (shown only
  >   for login, then runs injected scripts via a JS bridge so reads work on
  >   desktop/CEF too) and hosts the outgoing wishlist push checklist, with
  >   matched / unmatched / off-platform rows.
  > - Library import: manual action opening an editable IGDB-mapping preview
  >   (LibraryImportViewModel/Screen, OWNED/WISHLIST modes), streaming matches
  >   with a progress bar.
  > - Wishlist: per-service toggle (automatic background sync) plus a manual
  >   sync-now action previewing both directions.
  > - Navigation, DI factories and strings for the above; sync icon in build.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/436cae61c9f5b094b66066909806b3b1e2bd4afd"><code>436cae6</code></a> 🤖 Implement Android platform version retrieval</summary>

  > Adds the platform-specific implementation for retrieving the Android SDK version in the `sharedUI` module.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/07c82a5ed2262410080f481e615712ef53680d2b"><code>07c82a5</code></a> 🎮 Implement Xbox Live API integration and enhance wishlist syncing</summary>

  > Replaces the scaffolded Xbox connector with a robust implementation that uses the Xbox Live API to fetch owned titles and improved DOM scraping for Microsoft Store wishlists.
  >
  > **Xbox Live API & Authentication:**
  > - Introduced `XboxApi` to handle the Xbox Live authentication chain (MSA `access_token` → User Token → XSTS Token).
  > - Implements `ownedGames` fetching via the Xbox Title Hub title history service.
  > - Configured a dedicated `HttpClient` in `HttpModule` for Xbox API requests with logging.
  >
  > **Xbox Connector Improvements:**
  > - Updated `XboxConnector` to use the new `XboxApi` for retrieving owned games.
  > - Implemented `credentialStep` to extract MSA tokens from the `login.live.com` redirect fragment.
  > - Enhanced `readWishlist` with a polling mechanism to wait for React-rendered product anchors on the Microsoft Store.
  > - Implemented `wishlistPushStep` with retry logic and state verification to handle asynchronous UI updates when adding games to the wishlist.
  >
  > **WebView & Infrastructure:**
  > - Added `storeLoginUrl` to `ServiceConnector` to handle services where the authentication provider and the store live on different origins.
  > - Updated `ServiceWebView` and `WebSession` to support an "await store login" flow, displaying a "Continue" button when manual interaction is required to set first-party cookies on a secondary domain.
  > - Refactored `LinkedServicesViewModel` to trigger the secondary store login flow during wishlist synchronization and previews.
  >
  > **Dependency Injection:**
  > - Updated `AppModule` to provide the `XboxApi` dependency to `XboxConnector`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2bed5dfd1a242208d62b8c2437acde61c4903b68"><code>2bed5df</code></a> 🎮 Improve GOG synchronization and library matching</summary>

  > Enhances the GOG service connector to support full library synchronization and improves game matching logic for services with slug-based URLs.
  >
  > **GOG Connector:**
  > - **Pagination support:** Updated `readOwned` and `readWishlist` to iterate through all result pages, ensuring large libraries are fully synchronized.
  > - **Request headers:** Added `X-Requested-With: XMLHttpRequest` to fetch calls to match site behavior.
  > - **URL recognition:** Implemented `uidFromUrl` using a regex to extract game slugs from GOG store URLs, enabling better matching with IGDB website metadata.
  >
  > **Matching Logic:**
  > - **UID-based matching:** Introduced `idMatchesUid` in `ServiceConnector` to support services like GOG where the store ID matches the IGDB `external_games.uid` directly, rather than a predictable URL template.
  > - **GameMatcher updates:**
  >     - Added a `matchByUid` routine to perform bulk IGDB lookups using numeric UIDs.
  >     - Included the `uid` field in external game metadata queries.
  >
  > **Base Service:**
  > - Added `idMatchesUid` property to `ServiceConnector` to allow sub-classes to opt into UID-based IGDB matching.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e8ef798fa7c6e79b528994f1a7e0846797a973bb"><code>e8ef798</code></a> 📋 Implement clipboard copy for exception details</summary>

  > Introduces a platform-agnostic way to copy text to the system clipboard and enables the "Copy" action within the global exception bottom sheet.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d1a3b34216c51d5d9c208edde0ab246ad91376b1"><code>d1a3b34</code></a> ✨ Auto-dismiss exception bottom sheet on successful request</summary>

  > Implements logic to automatically close the error bottom sheet when a request succeeds, improving the user experience during retries.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/33eb2512b2fec8eaf06e7c8e979d2bc751add6fd"><code>33eb251</code></a> ✨ Implement session clearing on service disconnect</summary>

  > Refactors service connectors to define session-related origins and clears their associated WebView cookies when a service is disconnected. This ensures that subsequent connection attempts start from a logged-out state and improves privacy when unlinking accounts.
  >
  > **Session Management:**
  > - **ServiceConnector**: Introduced a `sessionUrls()` method to identify all host origins that carry authenticated session cookies for a specific service.
  > - **LinkedServicesViewModel**: Integrated `PlatformCookieManager` to remove cookies for all defined session URLs during the `disconnect` flow.
  > - **Error Handling**: Implemented best-effort cookie removal with logging to handle platform-specific limitations (e.g., JCEF or JS browser environments).
  >
  > **Connector Updates:**
  > - **Steam**: Included both `store.steampowered.com` and `steamcommunity.com` to cover the full login session.
  > - **PSN**: Added library, store, and various Sony account origins (`ca.account.sony.com`, `my.account.sony.com`) where SSO cookies are stored.
  > - **Xbox**: Mapped `login.live.com`, Microsoft account, and Xbox/Store origins.
  > - **Epic**: Included the main domain and the store-specific subdomain.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5d5c909cb49acd9c9f7d061e0eb710bb00dfc067"><code>5d5c909</code></a> 👤 Implement user profile syncing for linked services</summary>

  > Introduces the ability to fetch and display account identity information—including usernames, avatars, and profile URLs—for all supported external services (Steam, Xbox, PlayStation, Epic Games, and GOG).
  >
  > **Service Connectors:**
  > - **Web-based (Steam, GOG, Epic):** Added `readProfile` implementations using injected JavaScript to scrape profile metadata directly from the store's DOM or internal APIs.
  > - **API-based (Xbox, PSN):** Implemented `apiProfile` methods to fetch gamertags and avatars using authenticated REST API calls.
  > - **Persistence:** Profiles are now serialized and stored in settings, ensuring account details remain visible across sessions.
  >
  > **UI & Interaction:**
  > - **Linked Services Screen:** Updated the service list items to display the connected account's avatar and username.
  > - **Profile Navigation:** Headers are now clickable, allowing users to open their public profile pages in a browser (where supported).
  > - **Manual Refresh:** Added a refresh button to each connected service to re-sync profile metadata without needing to reconnect.
  > - **Localization:** Added localized strings and a new `refresh` icon for the profile update action.
  >
  > **Technical Refinement:**
  > - **WebView Bridge:** Refactored `ServiceWebView` and `WebSession` to support generic JSON results from the JavaScript bridge, moving beyond only supporting game reference lists.
  > - **Data Model:** Introduced a shared `ServiceProfile` data class to standardize identity data across different platforms.
  > - **Error Handling:** Added logging and `runCatching` blocks for profile fetching to ensure that a failed profile sync doesn't break the overall service connection.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9e552a549ed22d8809fe53779f8fbe7b810cfd19"><code>9e552a5</code></a> 🎮 Enhance Epic Games Store integration and implement EpicApi</summary>

  > Refactors the Epic Games Store connector to use a dedicated Kotlin-based API client for library synchronization and improves wishlist management through automated browser interactions.
  >
  > **Epic API Integration:**
  > - Introduced `EpicApi` to handle OAuth token exchange, library fetching, and catalog resolution off-WebView, bypassing browser CORS restrictions.
  > - Uses the public launcher client credentials for token exchange and library access.
  > - Implements logic to filter library items, ensuring only games and DLC are imported while excluding software and Unreal Engine assets.
  >
  > **EpicConnector Improvements:**
  > - **Authentication:** Added `loginTriggerScript` to automatically click the "Continue with my account" button and updated `credentialStep` to extract authorization codes from the redirect API.
  > - **Library Sync:** Switched to `apiOwned` and `apiProfile` using the new `EpicApi` for more reliable data fetching.
  > - **Wishlist Management:**
  >     - Updated `readWishlist` to use same-origin GraphQL queries.
  >     - Implemented `wishlistPushStep` to automate adding games to the wishlist by detecting and clicking the bookmark button on product pages.
  > - **URL Handling:** Added `uidFromUrl` to match IGDB website URLs and `normalizePushUrl` to strip locale segments for consistent redirection.
  >
  > **Dependency Injection:**
  > - Updated `AppModule` and `HttpModule` to provide and inject `EpicApi` into the `EpicConnector`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ede1d193e78b3434d6c1e80d817aa1cdafd61a6e"><code>ede1d19</code></a> ✨ add ServiceSync navigation key and ServiceSyncAction enum</summary>

  > Create a new NavKey for store-sync flows that require login/loading with WebView:
  > - ServiceSyncAction enum: CONNECT, REFRESH_PROFILE, SYNC_WISHLIST, PREVIEW_WISHLIST, IMPORT_LIBRARY
  > - ServiceSync(service, action) data class, serializable for save/restore
  > - Register ServiceSync in savedStateConfiguration for persistence
  >
  > This replaces the inline WebView in LinkedServicesScreen with dedicated screen
  > navigation, enabling better UI separation and persistent WebView state in a
  > bottom sheet while the sync is running.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4ac77edf779d6378244158db4aede61e8e8e153a"><code>4ac77ed</code></a> ✨ create ServiceSyncScreen with persistent bottom sheet WebView</summary>

  > New dedicated screen hosting store-sync flows. Features:
  > - BottomSheetScaffold with persistent WebView in sheetContent
  >   - Expanded to full screen when login required (interactive)
  >   - Collapsed to peek height when working (non-interactive via overlay)
  > - Body shows: loading log (SyncPhase), outgoing push checklist, or completion
  > - Supports all sync flows: connect, refresh, wishlist sync, import/preview
  > - Import/preview flows navigate away, then push LibraryImportPreview screen
  >
  > TopAppBar with close button, manual Continue button for second-origin login.
  > Checklist is segmented-list selectable (no checkboxes, expressive M3 styling).

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8878771c12340037962559ef8faf3b7b58d57bc5"><code>8878771</code></a> 🔌 wire ServiceSync entry in AppNavDisplay</summary>

  > Register ServiceSync screen in the navigation display:
  > - Uses plain entry (not screen) because it draws its own chrome (BottomSheetScaffold)
  > - Maps to detailPane for list-detail strategy
  > - onFinish pops the sync screen
  > - navigateToImportPreview pops sync, then pushes LibraryImportPreview
  >
  > LinkedServicesScreen now navigates to sync via:
  >   navigateToSync: (service, action) -> backStack.add(NavKeys.ServiceSync(...))
  >
  > This separates the service list (clean, no inline WebView) from sync flows
  > (dedicated screen with persistent WebView state in bottom sheet).

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c804f6f1f52aefed412928f4a0c35711591347a7"><code>c804f6f</code></a> ✨ convert import preview to segmented selectable list with grouping</summary>

  > Replace flat LazyColumn checkbox list with three segmented-list groups:
  > 1. Da importare (confident & new): selectable rows, select-all controls apply here
  > 2. Da rivedere (no match or low confidence): read-only, tap opens match editor
  > 3. Già presenti: read-only informational
  >
  > Per-row changes:
  > - SegmentedListItem(selected=row.included, onClick=toggle) replaces Checkbox
  >   → Tap row = select/deselect, expressive M3 styling (no checkbox control)
  > - Add edit icon button for every row → opens MatchSearchDialog to change match
  > - Trailing: open-store IconButton + edit IconButton (for both, match editable)
  >
  > Helper composables:
  > - importGroup: renders a group by titleRes, returns early if empty
  > - GroupHeader: title with count
  > - ImportRow: SegmentedListItem with selection logic or edit-on-click

  </details>
- [`641bd2f`](https://github.com/gamerlogue/app/commit/641bd2f20f3e3610482ef6172fb8ab9c9675e371) **services:** ✨ add Nintendo service connector and wishlist resolution support
- <details><summary><a href="https://github.com/gamerlogue/app/commit/51b5b0b9bb47d219428fd34d2e8b48687fd625b2"><code>51b5b0b</code></a> ✨ add Ubisoft Connect integration and search-by-name wishlist write strategy</summary>

  > Add support for Ubisoft Connect as an external service:
  > - `UbisoftApi`: REST/GraphQL client for fetching owned PC game entitlements and resolving details without CORS issues.
  > - `UbisoftConnector`: handles authentication credential extraction from session, profile scraping, owned games loading, and wishlist read/write.
  > - `WishlistWrite.SearchByName`: new wishlist push strategy for services without fixed IGDB store URLs, searching store titles by game name.
  > - IGDB publisher verification: fetch `involved_companies` in `GameMatcher` and check `matchesPublisher` on `ServiceConnector` to prevent pushing unrelated backlog games to unsupported stores.
  >
  > UI & DI changes:
  > - Register `UbisoftApi` in `HttpModule` and `UbisoftConnector` in `AppModule`.
  > - Add Ubisoft Connect icon from simple-icons and label strings with "PC only" platform note badge.
  > - Update `PushChecklist` on `ServiceSyncScreen` to handle push eligibility for search-by-name connectors.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/84b4fe8810213ef0e56ea38f3d658e2a428bdcb5"><code>84b4fe8</code></a> ✨ support multiple game editions and auto-fill platforms on import</summary>

  > Schema & ViewModel changes:
  > - Replace single `editionId: Int?` with `editionsIds: List<Int>` in `LibraryEntrySchema`
  > - Load game editions asynchronously from IGDB in `AddToLibrarySheetViewModel`
  > - Support multi-edition selection (`selectedEditions`) and safely guard legacy entry attribute reads against missing fields
  >
  > UI updates:
  > - Render edition selection in `AddToLibrarySheet` as a horizontal cover list with selection borders and badges
  > - Convert platform selection in `AddToLibrarySheet` from `FlowRow` filter chips to `SegmentedListLayout` with `SegmentedListItem` checkboxes
  > - Add `library__standard_edition` string localization
  >
  > Store import & Platform matching:
  > - Include `platforms.id` and `platforms.platform_family` in `GameMatcher` IGDB queries
  > - Add `ServiceConnector.platformIdsFor(game)` helper mapping IGDB platforms by platform family or PC store allowlist
  > - Pass derived platform IDs in `LibrarySync` (`importOwned` / `importWishlist`) via `quickDraft` to auto-set platforms for newly imported entries without overwriting existing user selections

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8c8ef19e474c8d4d8f5535a86dc7faa9fe23341a"><code>8c8ef19</code></a> <b>platforms:</b> ✨ add vector icons for multiple gaming platforms</summary>

  > - Introduced vector icons for various platforms including PlayStation, Xbox, Windows, and more.
  > - Enhanced the `Platform.Image` composable to utilize vector icons when available, improving UI consistency and performance.
  > - Added support for additional platforms in the brand icons list.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e6a43a642e32fa0d38f4b088384449e52fb37bd7"><code>e6a43a6</code></a> ✨ add section descriptions and supporting texts to AddToLibrarySheet fields</summary>

  > - Add `supportingText` parameter support to `NumericField` composable
  > - Add string resources in English and Italian for library field descriptions (status, completion status, owned, edition, platforms, dates, played time, rating, and review)
  > - Update `AddToLibrarySheet` sections to display titles alongside descriptive secondary text headers
  > - Set supporting text on the played time numeric field and review text field
  > - Increase review text field height from 120.dp to 140.dp

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6f5b5f23a43e6c34fb50ab1716f8b2b0301b4fb0"><code>6f5b5f2</code></a> ✨ create SingleSelectConnectedButtonGroup and update completion status selection</summary>

  > ConnectedButtonGroup changes:
  > - Add customizable `containerColor` parameter (defaults to `surfaceContainerHighest`)
  > - Remove hardcoded horizontal padding from `FlowRow`
  > - Add `SingleSelectConnectedButtonGroup` helper function for managing single-selection states with optional deselection
  >
  > AddToLibrarySheet changes:
  > - Replace `FilterChip` status flow with `SingleSelectConnectedButtonGroup` using `surfaceVariant` container color

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1eae4bbc1477a83e6acf162c17b9a76522948f1a"><code>1eae4bb</code></a> ✨ expand GameDetailScreen with rich metadata, media, and related game carousels</summary>

  > - **IGDB Queries**: Expand `GameDetailViewModel` to fetch additional game metadata including age ratings, storylines, videos, websites, languages, game modes, perspectives, multiplayer details, and related game relationships.
  > - **UI & Layout Enhancements**:
  >   - Add sections for age ratings, multiplayer details, keywords, websites/links, and storylines.
  >   - Support video playback links with YouTube preview thumbnails in the media carousel.
  >   - Add horizontal carousels for related games (DLCs, expansions, parent games, remakes/remasters, similar games, and collections).
  >   - Add bottom sheets for alternative names, franchises, and language support details.
  >   - Adapt `GameDetailsList` to a multi-column responsive layout on wider screens.
  > - **Extensions & Assets**:
  >   - Add IGDB enum mappers for `AgeRating`, `GameCategory`, `GameMode`, `GameStatus`, and `PlayerPerspective`.
  >   - Refactor `Locale.getFlag()` to improve language-to-country code resolution and support region codes.
  >   - Include additional social and platform brand icons in `sharedUI/build.gradle.kts`.
  >   - Add localized string resources in English and Italian for all game details.
  > - **Navigation**: Pass `onGameClick` handler from `AppNavDisplay` to allow navigating directly to related games.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7442c9f3087650b19dc12e06a342f2e80948121c"><code>7442c9f</code></a> ✨ add Time to Beat section to game details screen</summary>

  > - Update IGDB request in `GameDetailViewModel` to use `multiquery` for fetching game details and `GameTimeToBeat` data simultaneously
  > - Add `GameTimeToBeatSection` and `TimeToBeatCard` components to display main, completionist, and rushed times in `GameDetailContent`
  > - Add localized strings for Time to Beat categories in English and Italian
  > - Include `schedule` and `timer` material symbols in `sharedUI/build.gradle.kts`
  > - Refactor library entry save and remove operations in `GameDetailViewModel`

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7bd5db79e7ad93db1ffe1939de6b0b2a3d7c8554"><code>7bd5db7</code></a> <b>ui:</b> ✨ let ConnectedButtonGroup show arbitrary leading content</summary>

  > `toggleButtonIcon` can only carry an ImageVector, so options backed by a
  > remote logo had no way to show it. Adds an optional composable slot that
  > takes precedence over the icon; the existing parameter is untouched so
  > the current call sites keep working.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/17b90a0a4e0a5a1101c133ea58374832cf4c7162"><code>17b90a0</code></a> <b>ui:</b> ✨ let a screen replace the ScreenScaffold top bar</summary>

  > Optional `topBar` slot, so a destination can host something other than
  > AppTopBar without dropping out of the shared scaffold.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9912d766e764df4df3c892a0226186a613ba5836"><code>9912d76</code></a> <b>search:</b> ✨ browse and filter games from a full-screen search bar</summary>

  > Replaces the GameList destination with a search bar hosted in Discover's
  > top bar. Its expanded pane is the paginated cover grid, so "see all" on a
  > carousel and a typed query narrow the same list; NavKeys.GameList and its
  > serializer registration are gone.
  >
  > The bar is a plain SearchBar rather than AppBarWithSearch, which clamps
  > to 720.dp and centres, and every affordance sits inside the input field
  > because ExpandedFullScreenSearchBar renders only that. The expanded pane
  > is its own dialog, outside the SharedTransitionLayout hierarchy, so the
  > shared-element scope is nulled there — leaving it in place crashed with
  > "layouts are not part of the same hierarchy".

  </details>

### 🐛 Bug Fixes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/ae7fb342f81d7abceedcec2d21324713a9623d14"><code>ae7fb34</code></a> 🔧 Specify anchor type for library sheet dropdown</summary>

  > Updates the `ExposedDropdownMenuBox` implementation in `AddToLibrarySheet.kt` to explicitly define the anchor type. This ensures the dropdown behaves correctly when used with an editable text field.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/58ce4124c7db863627720d40be9b691f1a0de437"><code>58ce412</code></a> 🛠️ Improve PSN wishlist synchronization reliability</summary>

  > Refactors the PlayStation Network (PSN) connector logic to handle React-based rendering delays and enhances the wishlist sync UI to identify games already present on the store.
  >
  > **PSN Connector:**
  > - **Robust Add-to-Wishlist:** Replaced the single-click logic with a retry-and-verify loop. This ensures the action is successful by waiting for React to bind event handlers and verifying the button state changes to "removeFromWishlist".
  > - **Polling for Tiles:** Updated the wishlist reader to poll for product tiles instead of performing a single DOM read, preventing empty results caused by late-rendering elements.
  > - **Visibility Filtering:** Added checks to ignore hidden edition-picker buttons when searching for the wishlist toggle.
  >
  > **Library Sync:**
  > - **Wishlist State Tracking:** Added an `alreadyOnWishlist` flag to `OutgoingGame` to track if a backlog item is already present on the target service.
  > - **Comprehensive Previews:** Modified `computeWishlistPush` to include all backlog games in the sync preview, allowing the UI to show why certain items are excluded from the push (e.g., already wishlisted or off-platform).
  >
  > **UI & Resources:**
  > - **Improved Sync Feedback:** Updated `ServiceWebView` to disable and deselect games already on the service's wishlist, adding a specific status subtitle.
  > - **Localization:** Added `settings__wishlist_already_present` strings in English and Italian.
  >
  > **Logic Adjustments:**
  > - Updated `LinkedServicesViewModel` to filter out games already on the wishlist before initiating a push session.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f6670c4dcb41d94795b383ee0086a07665eaf987"><code>f6670c4</code></a> <b>steam:</b> 🎮 Update wishlist retrieval to use WebAPI</summary>

  > Updates the `SteamConnector` to fetch wishlists using official WebAPI endpoints, as the previous `dynamicstore` method is no longer reliable.
  >
  > **Wishlist Retrieval:**
  > - Replaced the deprecated `dynamicstore/userdata` call with `IWishlistService/GetWishlist` to retrieve app IDs.
  > - Implemented bulk name resolution using `IStoreBrowseService/GetItems`, processing IDs in chunks of 100 to populate game titles.
  >
  > **Authentication & Identity:**
  > - Reuses the store's WebAPI token retrieved from `pointssummary/ajaxgetasyncconfig`.
  > - Decodes the user's `steamid` from the JWT token's `sub` claim to authorize API requests.
  >
  > **Internal Improvements:**
  > - Added debug logging for token acquisition, API response statuses, and item counts.
  > - Improved error handling during token extraction and name resolution phases.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5541b9d2868e88b8a15a12ba5f6969b953dad596"><code>5541b9d</code></a> 🍪 Enable third-party cookies in service WebView for Android</summary>

  > Configures the service-sync WebView to accept third-party cookies on Android. This resolves authentication failures in store OAuth flows (such as PlayStation Network) that require posting across origins, which previously surfaced as CORS errors due to Android's default security settings.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/245e037ee92bbd041fd346d22093a5de5bdb337b"><code>245e037</code></a> 🔗 Improve service synchronization and GOG login detection</summary>

  > Refines the JavaScript bridge initialization and data handling to improve reliability across different service providers, particularly for GOG.
  >
  > **GOG Connector:**
  > - Updated `isLoggedIn` to check for the `openlogin` string in the URL. GOG uses a hash-based login modal (e.g., `#openlogin`) rather than a dedicated `/login` path, which previously caused false positives for authentication status.
  >
  > **JavaScript Bridge & Injection:**
  > - **Polling Initialization:** Replaced the bridge-ready event listener with a polling mechanism (100ms intervals, up to 20s) in the injection script. This ensures the bridge is detected even if the initialization event fired before the script executed or if the bridge is injected late by the site.
  > - **Serialization Fix:** Removed manual `JSON.stringify` calls within the injected script to prevent double-encoding, as the native bridge handles its own serialization.
  >
  > **WebView Integration:**
  > - Updated `ServiceWebView` to register the `RESULT_METHOD` using `JsonElement` instead of a typed `String`. This prevents decoding errors when connectors return complex objects or arrays and ensures data is correctly re-serialized for the session deliverer.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/443d2fe7077d1ed7816a471ddcf2dae0317c36cf"><code>443d2fe</code></a> 🛠️ Fix GOG avatar image loading</summary>

  > Updates the GOG connector to correctly handle avatar URLs that lack file extensions, preventing 404 errors when fetching user profile pictures.
  >
  > **GOG Connector:**
  > - Modified the JavaScript injection to detect bare image hashes in the `userData.json` response.
  > - Appends a `.png` extension to the avatar URL if a standard image format extension (png, jpg, jpeg, or webp) is not already present.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2787b50472f7de3cd874e488a6683ecf7ff513c6"><code>2787b50</code></a> <b>psn:</b> 🎮 Fix profile fetching and secure avatar URLs</summary>

  > Corrects the PSN profile retrieval process to avoid API errors and ensures avatar images load correctly on Android.
  >
  > **PSN API Changes:**
  > - **Account Lookup:** Updated the `profile` method to first fetch the numeric `accountId` from the PlayStation account service, as the profile endpoint rejects the `me` alias with a 400 error.
  > - **Endpoint Constants:** Introduced `MY_ACCOUNT` and `PROFILE_BASE` constants to support the new two-step lookup flow.
  >
  > **UI & Security:**
  > - **HTTPS Enforcement:** Added a transformation to upgrade avatar URLs from `http` to `https`. This resolves issues on Android where cleartext traffic is blocked by default.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/844a5093d53fd3316b4254297ba30cb09fd4bd89"><code>844a509</code></a> 🎮 Update GOG wishlist search query</summary>

  > Updates the query parameters used for fetching the GOG wishlist in `GogConnector`.

  </details>
- [`e77555d`](https://github.com/gamerlogue/app/commit/e77555dfdf45897bface6e3c1821175c3ea057d5) **ui:** 🎨 improve service webview login flow, nested scrolling, and sync screen UX
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1d931ed7c9fc113a38c4c9116058de91e2a35be7"><code>1d931ed</code></a> 🔧 update hourglass icon reference in AddToLibrarySheetSections</summary>

  > - Replaced HourglassTopW500Rounded with HourglassW500Rounded for consistency in icon usage.
  > - Ensured the leading icon in the NumericField reflects the correct design.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3d60c1d66fbd1365c0338b4c75435892fb51e48c"><code>3d60c1d</code></a> <b>RemoteImage:</b> 🔧 disable result cache policy to avoid NoSuchMethodError</summary>

  > - Updated the image request to disable the result cache policy.
  > - This change addresses a known issue with the Sketch library.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a127cd46a08683184255a161f625a5627e40c973"><code>a127cd4</code></a> <b>igdb:</b> 🐛 emit valid apicalypse from the where builder</summary>

  > Two shapes were rejected by IGDB:
  >
  > - An empty `where { }` produced a bare `where ;`, answered with
  >   400 Syntax Error. The clause is now only emitted when non-empty.
  > - The string operators interpolated the operand unquoted, so
  >   `name ~ *foo*` failed with "Expecting a STRING as input". They now
  >   quote it, which is what makes name lookups work at all.
  >
  > Also adds `raw` for clauses the operators cannot express, such as an
  > OR group.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8b632401c187992813375dc65af9434638f3a817"><code>8b63240</code></a> <b>ui:</b> 🐛 let the parent size a game cover</summary>

  > CoverImage forced 150x200 after applying the caller's modifier, so a
  > grid cell could not narrow it and the overlaid title spilled past the
  > cover instead of being ellipsised. Both CoverImage and GameCoverCard now
  > take a `sizeModifier`, defaulting to the previous intrinsic size.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/86b16d43e1caf4d5c35669996d300e6c4ee1a46c"><code>86b16d4</code></a> <b>i18n:</b> 🔧 escape apostrophes in Italian strings.xml</summary>

  > Escape single quotes/apostrophes in `gamelist__search_companies` and `gamelist__sort_disabled_search` to ensure valid XML resource formatting.

  </details>

### 💄 UI & Style

- <details><summary><a href="https://github.com/gamerlogue/app/commit/33fc058cacdeba9b7cc1dfe41c4568b76cb4eb89"><code>33fc058</code></a> 💄 Rename WebAppInit to follow Kotlin conventions</summary>

  > Changes the `WebAppInit` function to `webAppInit` to adhere to the standard Kotlin coding convention for function names (lowerCamelCase). This affects the function declaration in `Platform.web.kt` and its call site in `Main.kt`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f410b1f6a4a32f1e01a10cb34922ec39e9910fdb"><code>f410b1f</code></a> 💄 Reorder imports in build script</summary>

  > Reorders the `JvmTarget` import in the `sharedUI/build.gradle.kts` file to follow idiomatic grouping. This change has no functional impact.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/901a4add4340696e39109eabc36ed96c08a413c1"><code>901a4ad</code></a> 💄 Sort imports in Theme.kt</summary>

  > Sorts the import statements alphabetically in the `Theme.kt` file.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/824c1e930bb80b8bfdbe7a071e68b4e5292d762b"><code>824c1e9</code></a> 🎨 Redesign Discover screen and improve game cards</summary>

  > Enhances the Discover screen layout with a new hero carousel for the featured section and adds contextual metadata badges to game cards.
  >
  > **UI Changes:**
  > - Implements `HeroCarousel` for the primary section, displaying game artwork or screenshots with a bottom scrim for better text legibility.
  > - Updates `GameCard` to display metadata badges (e.g., ratings or release dates) based on the section type.
  > - Refactors the Discover layout into specialized composables: `HeroCarousel`, `GameCarousel`, and `SectionHeader`.
  > - Standardizes card dimensions using `CardWidth`, `CardHeight`, `HeroWidth`, and `HeroHeight` constants.
  > - Adds an `EmptySection` view to handle empty states.
  > - Replaces `ListItem` in headers with a custom `Row` and `TextButton` for a more refined look.
  >
  > **Data Changes:**
  > - Updates `DiscoverViewModel` to include `rating`, `first_release_date`, `artworks.image_id`, and `screenshots.image_id` in IGDB multi-queries.
  >
  > **Resource Updates:**
  > - Adds `home__empty_section` string to English and Italian localization files.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9b351443b75afaabbcc201e6e94fa5f68f92178b"><code>9b35144</code></a> 🖥️ Update desktop window title</summary>

  > Updates the title of the desktop application window from "Gamerlogue App" to "Gamerlogue".

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/cbd776965890928c3560016608fd9a00c7c99bc9"><code>cbd7769</code></a> 🎨 Refine GlobalExceptionBottomSheet layout and styling</summary>

  > Improves the visual hierarchy, readability, and interaction of the global exception bottom sheet used for error reporting.
  >
  > **Layout & Interaction:**
  > - Configured the bottom sheet to skip the partially expanded state (`skipPartiallyExpanded = true`).
  > - Added a `dismiss` helper using `rememberCoroutineScope` to handle programmatic sheet dismissal.
  > - Added bottom padding to the content container for better spacing on mobile devices.
  >
  > **Visual Enhancements:**
  > - **Header:** Increased error icon size and updated the container shape to `large`.
  > - **Typography:** Updated the main error message to use `bodyLarge` for better readability.
  > - **Styling:** Switched hint and detail backgrounds to modern surface container tokens (`surfaceContainerHigh` and `surfaceContainerHighest`).
  > - **Technical Details:** Repositioned the copy button to the header row of the details section and added `AnimatedVisibility` for a smoother transition when toggling details.
  >
  > **New Actions:**
  > - Added a prominent, full-width "Close" button at the bottom of the sheet using the `error` color scheme to provide a clear exit point for the user.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e3634aee27bcb96a542bafce4002fc12a1927cd2"><code>e3634ae</code></a> ✨ Refine NavigationBar visibility transitions</summary>

  > Updates the `AnimatedVisibility` logic for the bottom navigation bar to provide a smoother transition when switching between screens that show or hide the bar.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/47967764d6a1da51a81444dcefbac8819bdf77e3"><code>4796776</code></a> ⏳ Add loading progress indicator to ServiceWebView</summary>

  > Introduces a visual progress indicator to `ServiceWebView` to improve the user experience during page initialization, preventing the display of a black screen before the first frame is rendered.

  </details>
- [`4059207`](https://github.com/gamerlogue/app/commit/40592078822c6cf1831bc63815e8da07ae710818) Style: 🎨 update colors for toggle buttons and segmented items in AddToLibrarySheet
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fce681106f72bbedeb0d79844f1d7feff78450c9"><code>fce6811</code></a> 💄 add icons to AddToLibrarySheet sections and form fields</summary>

  > - Import new Material icons (`category`, `devices`, `hourglass_top`, `inventory_2`, `rate_review`, `style`, `trophy`) in `build.gradle.kts`
  > - Update `DateField` to place its calendar icon as `leadingIcon` instead of `trailingIcon`
  > - Add section header icons in `AddToLibrarySheet`:
  >   - `Category` icon for Status header
  >   - `Trophy` icon for Completion Status header
  > - Add header and field icons in `AddToLibrarySheetSections`:
  >   - `Inventory2` leading icon for Owned list item
  >   - `Style` icon for Edition header
  >   - `Devices` icon for Platforms header
  >   - `HourglassTop` leading icon for Played Time field
  >   - `Star` icon for Rating header
  >   - `RateReview` leading icon for Review text field

  </details>

### 🌐 Translations

- <details><summary><a href="https://github.com/gamerlogue/app/commit/a6cbbf7251548b0f3db150f18c91a457152c8399"><code>a6cbbf7</code></a> 🌐 Move hardcoded UI strings to resources</summary>

  > Extract remaining hardcoded EN/IT strings into strings.xml (placeholders,
  > descriptions, the Profile/Calendar copy and content descriptions) and reuse
  > existing keys where present.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d96b83f238f6f70cc2fec09fd5d9f01408d5c6ed"><code>d96b83f</code></a> 🌐 add strings for sync loading and import grouping</summary>

  > English (values/strings.xml):
  > - settings__import_group_to_import: 'To import (%1\)'
  > - settings__import_group_to_review: 'To review (%1\)'
  > - settings__import_group_already_present: 'Already in your library (%1\)'
  > - settings__service_done: 'All done'
  >
  > Italian (values-it/strings.xml):
  > - settings__import_group_to_import: 'Da importare (%1\)'
  > - settings__import_group_to_review: 'Da rivedere (%1\)'
  > - settings__import_group_already_present: 'Già nella libreria (%1\)'
  > - settings__service_done: 'Fatto'
  >
  > Used by:
  > - ServiceSyncScreen: LoadingContent (done state message)
  > - LibraryImportPreviewScreen: importGroup section headers with item counts

  </details>

### ♻️ Code Refactoring

- <details><summary><a href="https://github.com/gamerlogue/app/commit/67d438ef7c587a69dae07d34dbff697596eac574"><code>67d438e</code></a> 🧱 Modularize project structure</summary>

  > Refactors the monolithic `composeApp` module into a more modular structure, separating concerns into `sharedUI`, `androidApp`, `desktopApp`, and `webApp`.
  >
  > This major restructuring includes:
  > - **`sharedUI` module:** A new Kotlin Multiplatform library module that now contains all the common UI code, ViewModels, data layers, and resources previously in `composeApp`. It targets Android, JVM, JS, and iOS.
  > - **`androidApp`, `desktopApp`, `webApp` modules:** New platform-specific application modules that replace the targets within the old `composeApp`. Each module now depends on `sharedUI` and contains only the platform-specific entry points and configurations.
  > - **Gradle Configuration:**
  >     - Updates the root `build.gradle.kts` and `settings.gradle.kts` to reflect the new module structure.
  >     - Moves platform-specific build logic from `composeApp/build.gradle.kts` to the respective new app modules (`androidApp/build.gradle.kts`, `desktopApp/build.gradle.kts`, `webApp/build.gradle.kts`).
  >     - The `composeApp` module has been completely removed.
  > - **File Relocation:** All source code, resources, and platform-specific files have been moved from `composeApp` to their corresponding new modules.
  > - **Build Scripts:** The `README.MD` and `.gitignore` files have been updated to align with the new project layout and build commands.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/251057204fbf6217f49169a154ecedda64b59c1b"><code>2510572</code></a> <b>auth:</b> ♻️ Refactor auth handling with Koin and a base provider</summary>

  > Refactors the authentication and token management logic to use Koin for dependency injection and a more structured, multiplatform approach.
  >
  > This change introduces a `BaseAuthTokenProvider` and platform-specific implementations (Android, JVM, Web) that handle token persistence. The `AuthState` object has been removed, and the `AuthTokenProvider` is now injected via Koin where needed.
  >
  > Key changes include:
  > - A `BaseAuthTokenProvider` to centralize token state management.
  > - `AndroidAuthTokenProvider` and `JvmAuthTokenProvider` moved to `sharedUI` and now inherit from the base provider.
  > - `AuthenticationHandler` is now an abstract class, simplifying platform implementations by providing common callback handling logic.
  > - `CompositionLocalProvider` for auth is replaced with Koin injection (`koinInject<AuthTokenProvider>()`).
  > - `platformModule` expect/actual has been created in `sharedUI` to provide the correct `AuthTokenProvider` for each target.
  > - The HTTP client configuration (`AppJsonApiConfig`) now gets the auth token from the injected `AuthTokenProvider`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8ea0c500d0aad1a16f16dda8083b6caa80ea77bb"><code>8ea0c50</code></a> 🚚 Move web app initialization to sharedUI</summary>

  > Moves the web-specific initialization logic, specifically for `kotlinx-datetime-ext` locales, from the `webApp` module to the `sharedUI` module.
  >
  > This is done by:
  > - Creating a new `WebAppInit()` function in `sharedUI/src/webMain` to handle the locale setup.
  > - Calling this new function from the `main()` entry point in the `webApp`.
  > - Changing the `kotlinx-datetime-ext` dependency in `sharedUI` from `api` to `implementation`, as it's no longer exposed to the `webApp` module.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1252a24ee84c4dd1ac3cd6627f689bd8ce03b452"><code>1252a24</code></a> 🤫 General code cleanup and modernization</summary>

  > This commit introduces a variety of cleanups, refactorings, and modernizations across the codebase.
  >
  > - **Auth Logic:** The authentication and user session handling logic has been extracted from the main `App` composable into a dedicated `AuthHandler` composable for better separation of concerns.
  > - **Apicalypse DSL:** The `equals` and `notEquals` methods in the `ApicalypseQueryBuilder` have been renamed to `equalTo` and `notEqualTo` to avoid conflicts with Kotlin's built-in `equals` function.
  > - **`AppUiState`:** The state properties `networkException` and `showExceptionBottomSheet` are now delegated properties (`by mutableStateOf`) instead of holding `MutableState` instances, simplifying state access.
  > - **Unused Code Removal:**
  >     - Several unused Material icons (`ic_cyclone.xml`, `ic_dark_mode.xml`, `ic_light_mode.xml`, `ic_rotate_right.xml`) have been deleted.
  >     - Unused imports and composable parameters have been cleaned up across multiple files.
  >     - Redundant functions like `getLibraryEntryForGame(game: Game)` have been removed.
  > - **Error Handling & Logging:**
  >     - Improved error logging in `JvmAuthenticationHandler` and when fetching library games.
  >     - Added robust try-catch blocks in the Android `UriHandler` to prevent crashes if context reflection fails.
  > - **Code Style & Suppressions:**
  >     - Added `@Suppress` annotations for lint warnings (e.g., `TooManyFunctions`, `unused`) to improve code clarity where intended.
  >     - Renamed the internal `GameDetailContent` composable to `gameDetailContent` to follow Kotlin's private function naming conventions.
  >     - Corrected the minimum window height for the desktop application.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fb60297608807e001bae5eb65ba176c7947f4102"><code>fb60297</code></a> ⬆️ Migrate from KoinApplication to KoinMultiplatformApplication</summary>

  > Updates the Koin dependency injection setup to use `KoinMultiplatformApplication` instead of the deprecated `KoinApplication`. This aligns with the latest Koin for Compose Multiplatform practices.
  >
  > The change also removes the `additionalModules` parameter, as it is no longer used.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9044bf9af5a9febc0618ef8c9ba632b62054765c"><code>9044bf9</code></a> 🏛️ Rename Home screen to Discover</summary>

  > Renames the "Home" screen and its related components to "Discover" to better reflect its purpose of finding new games.
  >
  > This includes:
  > - Renaming `HomeScreen.kt` to `DiscoverScreen.kt`.
  > - Renaming `HomeViewModel.kt` to `DiscoverViewModel.kt`.
  > - Updating the main `App` navigation graph to use `DiscoverScreen` instead of `Home`.
  > - Renaming internal composables from `homeSection` and `HomeSectionCarouselItem` to `discoverSection` and `DiscoverSectionCarouselItem`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/cd0bdd4e916272673a322e02af2b3965602eae04"><code>cd0bdd4</code></a> 🏛️ Rename expressiveColors to expressiveSegmentedColors</summary>

  > Updates the `ListItemDefaults` extension to align with the `ExperimentalMaterial3ExpressiveApi` and provide more granular control over component states.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/eada62c2f1102089a48d371531b72d5f593636ef"><code>eada62c</code></a> 🎨 Update Material symbol naming in NavigationBar</summary>

  > Updates the icon names used in the `NavigationBar` to match the updated naming convention in the symbol library.
  >
  > - Renames icon symbols with the `fill1` suffix to `Fill`.
  > - Affects `Explore`, `Newsstand`, `CalendarMonth`, and `Person` rounded symbols.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/663b9754f5b70a8af7f9ef5e5d90e3ac5a85a316"><code>663b975</code></a> ♻️ Add ViewModel bases, injectable JSON:API client and LibraryEntry helpers</summary>

  > Introduce core/BaseViewModel and StateViewModel (StateFlow with `update { copy() }`),
  > make the JSON:API Ktor client injectable via Koin so it can be swapped in tests,
  > and centralize LibraryEntry queries/mutations as reusable extensions.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e57e63bd61e3a43d5cb71c46f55935fba5f1c6fa"><code>e57e63b</code></a> ♻️ Migrate ViewModels to StateFlow and move navigation to callbacks</summary>

  > Replace Compose mutable state in the ViewModels with immutable nested UiState
  > exposed as StateFlow, drop the NavBackStack/VM-to-VM injections, and pass
  > navigation into screens as callbacks. Promote the shared section enum to
  > top-level DiscoverSection.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/0c0156e1fa89feb9aa97d197095eab8eeec90e80"><code>0c0156e</code></a> 🎨 Split large composables and drop dead code</summary>

  > Extract GameDetail content and the AddToLibrary sheet sections into focused
  > files (removing the TooManyFunctions suppression), and delete unused code
  > (the duplicate gamelist composable, DatePickerDocked, EditionDropdown).

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3e398107843321a655dff9cf43d982fea1b45ca8"><code>3e39810</code></a> 🏛️ Decentralize TopBar management and introduce ScreenScaffold</summary>

  > Replaces the global `TopBarState` with a per-screen scaffolding approach. This move simplifies navigation UI management and ensures that each screen (or adaptive pane) correctly manages its own TopBar state, improving consistency and supporting modern Compose navigation patterns.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d2cdbf41f13a88ce5d97a38935f1b597bacbfde6"><code>d2cdbf4</code></a> 🎨 Extract GameCoverCard and improve game ratings UI</summary>

  > Refactors the game card display into a reusable component and enhances the visual presentation of ratings in the game detail view.
  >
  > **UI Components:**
  > - Created `GameCoverCard` to unify the appearance of game covers across the Discover and List screens.
  > - Extracted `bottomScrim` modifier for better text legibility on image backgrounds.
  > - Introduced a `Dimens` object to centralize shared spacing and padding constants.
  >
  > **Game Details:**
  > - Redesigned the ratings section in `GameDetailContent` using a more prominent `RatingTile` layout with icons and score scales.
  > - Added a "Ratings" section header.
  >
  > **Discover & Lists:**
  > - Updated `GameListScreen` to include a scaffold with a title, metadata badges on cards, and a dedicated empty state view.
  > - Moved rating and metadata formatting logic from the UI layer to `DiscoverSection`.
  >
  > **Web Support:**
  > - Added `NodePolyfillPlugin` to the Webpack configuration to support Node.js polyfills in the JS target.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/158968ac81215954212adcac6f6ca0bbe59b26f7"><code>158968a</code></a> 🔐 Improve authentication flow and deep link handling</summary>

  > Refactors the authentication callback logic to move deep link processing from the Android Activity into the Compose layer. This ensures that authentication tokens are handled within the Koin DI scope, allowing for consistent state management across the shared UI module.
  >
  > **Authentication & Deep Links:**
  > - **Activity Refactoring:** Updated `AppActivity` to capture login deep links as state and pass them to the `App` composable instead of processing them locally.
  > - **Shared Auth Handler:** Centralized callback handling in `AuthHandler` using a `LaunchedEffect`.
  > - **Token Decoding:** Implemented a recursive URL decoding mechanism in the shared layer to correctly handle multi-encoded tokens from the backend.
  >
  > **Network & DI:**
  > - **Ktor Auth:** Improved the `Auth` feature configuration to re-evaluate the `AuthTokenProvider` during `refreshTokens`. This allows the client to pick up tokens saved after a login flow during 401 retries.
  > - **Dependencies:** Added `koin-android` to the project and `androidApp` module to support Android-specific Koin features.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5550a98850bec31119bf706bc4ebdabdf4b457d3"><code>5550a98</code></a> 🔗 Migrate to custom openURL extension for URI handling</summary>

  > Replaces standard `uriHandler.openUri` calls with a custom `openURL` extension function to standardize how external links are handled across the UI.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4e5ac1a4837e4f5befe987507763b1e0bad7039b"><code>4e5ac1a</code></a> 📦 Update Koin initialization API</summary>

  > Updates the Koin DI initialization in the main `App` entry point to use the standard `KoinApplication` component.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f3df94d22e7b952133f03f825c01bb51c580a558"><code>f3df94d</code></a> 💉 Migrate to Koin Annotations and refactor navigation state management</summary>

  > Migrates the project's dependency injection from Koin DSL to Koin Annotations and replaces Koin-managed navigation state with a `CompositionLocal` for better UI integration.
  >
  > **Dependency Injection:**
  > - Migrated all modules (`AppModule`, `HttpModule`, `PlatformModule`) from DSL definitions to annotation-based configurations using `@Module`, `@Single`, and `@ComponentScan`.
  > - Integrated the Koin KSP compiler plugin and added `koin-annotations` dependencies.
  > - Annotated all ViewModels with `@KoinViewModel` and replaced manual parameter factory logic with `@InjectedParam`.
  > - Refactored `HttpModule` to use a shared `ktorHttpClientConfig` for consistent logging and retry behavior across IGDB, PSN, and Xbox clients.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2979bc401d796568b54d72f3d1708f797da9a6b5"><code>2979bc4</code></a> 🛠️ Simplify NavKey serialization registration</summary>

  > Introduces a reified helper function to streamline the polymorphic serialization setup for navigation keys, reducing boilerplate and preventing potential class-serializer mismatch errors.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a25d619368e93f535bc089b41f697329aaafd9e2"><code>a25d619</code></a> 🔐 Refactor AuthTokenProvider and implement web persistence</summary>

  > Refactors the authentication token provider hierarchy to centralize state management and introduces persistent storage for the web platform.
  >
  > **Auth State Management:**
  > - Converted `AuthTokenProvider` from an interface to an abstract class to house shared logic.
  > - Merged functionality from the now-deleted `BaseAuthTokenProvider` into the main `AuthTokenProvider` class.
  > - Standardized observable state for `accessToken`, `currentUserId`, and `currentUser` using Compose `mutableStateOf`.
  > - Centralized `updateToken`, `updateUserId`, and `restore` logic to handle both in-memory state and platform-specific persistence.
  >
  > **Web Support:**
  > - Implemented `WebAuthTokenProvider` using `window.localStorage` to persist authentication data across sessions.
  > - Updated `rememberAuthenticationHandler` for web to inject the `AuthTokenProvider` via Koin instead of using a placeholder implementation.
  >
  > **Platform Implementations:**
  > - Updated `AndroidAuthTokenProvider` and `JvmAuthTokenProvider` to inherit directly from the new `AuthTokenProvider` base class.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a1269d7643185126c49d71796b3f99df78b2bed7"><code>a1269d7</code></a> 🔒 Restrict visibility of KoinApp object</summary>

  > Changes the `KoinApp` object to `private` and relocates its definition within `App.kt` for better encapsulation.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d6c965ad26ba61dae4221b0f7bac0f9e3c83bc84"><code>d6c965a</code></a> 🧹 Use expression body syntax in authentication modules</summary>

  > Refactors authentication-related classes to use Kotlin expression body syntax and more idiomatic patterns, improving code conciseness and readability.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1292380695ce696cfd66a2b7a72aba319b272d41"><code>1292380</code></a> 🛡️ Centralize exception reporting with ExceptionReporter</summary>

  > Replaces the global `AppUiState` and static `safeRequest` utility with a Koin-injected `ExceptionReporter` service. This transition decentralizes error handling logic while providing a cleaner, more testable way for ViewModels and services to report network and API errors.
  >
  > **Core Infrastructure:**
  > - **ExceptionReporter**: Introduced a new `@Single` service to manage the current exception state and the visibility of the error bottom sheet.
  > - **BaseViewModel**: Added a protected `safeRequest` helper that leverages the injected `ExceptionReporter`, making error-aware requests available to all ViewModels.
  > - **SafeRequest**: Relocated and refactored the `safeRequest` utility into the `core` package as an extension of `ExceptionReporter`.
  >
  > **UI & Layout:**
  > - **GlobalExceptionBottomSheet**: Now reacts to state from `ExceptionReporter` via Koin instead of relying on `CompositionLocal`.
  > - **TopBar**: Updated `NetworkErrorAction` to use the centralized reporter for visibility and interaction.
  > - **AppScaffold**: Simplified by removing the `AppUiState` provider and the `DisposableEffect` bridge used for static error reporting.
  > - **App.kt**: Integrated `ExceptionReporter` to manage the lifecycle of the global error sheet.
  >
  > **Data & Services:**
  > - **Service Updates**: Refactored `GameMatcher` and `LibrarySync` to inject `ExceptionReporter` for safe IGDB and API interactions.
  > - **ViewModel Refactoring**: Updated `GameDetailViewModel` and `AddToLibrarySheetViewModel` to use the new `safeRequest` pattern for library persistence.
  > - **Cleanup**: Deleted `AppUiState.kt` and the top-level `utils.kt`. Removed `LibraryEntry.persist()` and `LibraryEntry.remove()` extensions in favor of explicit `safeRequest` blocks.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7ce2d82c9f92f982402b5b0f33857666b57ebe2c"><code>7ce2d82</code></a> 📱 Update window adaptive info API</summary>

  > Updates the adaptive layout implementation in `AppNavDisplay` to use the latest version of the window adaptive info API.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1f0a0ca7f11a9568c5029ff08cb76097a45ffa8e"><code>1f0a0ca</code></a> ♻️ Consolidate game navigation logic in AppNavDisplay</summary>

  > Extracts the redundant logic for navigating to game details into a reusable lambda to simplify screen definitions and ensure consistent data handoff.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6c4efbfd597ddea663b4dc02c77301c1350c8a07"><code>6c4efbf</code></a> 🎨 Modernize Linked Services screen with Segmented Lists</summary>

  > Refactors the Linked Services settings screen to utilize the Material 3 Expressive APIs, replacing monolithic cards with a segmented list approach for better visual hierarchy and consistency.
  >
  > **UI Redesign:**
  > - Replaced `ServiceCard` with `ServiceSegmentedGroup` to group service-related actions.
  > - Migrated connection toggles, wishlist synchronization, and library import actions into `ListItem` components.
  > - Applied `expressiveShape` and `expressiveSegmentedColors` to dynamically handle clipping and background tinting for items within a group.
  > - Adjusted vertical spacing between service sections to 16dp for better separation.
  >
  > **New Components:**
  > - Introduced `SegmentedListLayout`, a reusable layout component that applies standard `ListItemDefaults.SegmentedGap` spacing to its children.
  >
  > **Technical Updates:**
  > - Adopted `ExperimentalMaterial3ExpressiveApi` across the linked services UI.
  > - Improved layout logic to conditionally clip items based on their position (first, middle, or last) within the service group.
  > - Cleaned up imports and updated the `uiState` message handling logic for clarity.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/28d4b706dbceb88f2a0f82d8bd845e0267067bd1"><code>28d4b70</code></a> 🛠️ Switch to mutable UI state and in-place updates</summary>

  > Refactors the `StateViewModel` architecture to use mutable state properties instead of immutable data class copies. This simplifies state management by allowing direct field assignments within update blocks.
  >
  > **Core State Management:**
  > - **`StateViewModel`**: Simplified the base class by removing the private backing flow and the `copy`-based `update` helper. It now exposes a `MutableStateFlow` directly.
  > - **`MutableStateFlow.update`**: Added a new extension function that provides an `apply`-style block to mutate the state object in-place.
  >
  > **ViewModel Refactoring:**
  > - Updated `UiState` definitions in `DiscoverViewModel`, `GameDetailViewModel`, `LibraryViewModel`, `GameListViewModel`, `LibraryImportViewModel`, and `LinkedServicesViewModel` to use `var` for state properties.
  > - Migrated all UI state updates to the new in-place mutation pattern (e.g., `uiState.update { isLoading = true }` instead of `update { copy(isLoading = true) }`).
  >
  > **Logic Adjustments:**
  > - **`LibraryImportViewModel`**: Refactored the matching batch processing and search result handling to use mutable list updates.
  > - **`LibraryViewModel`**: Simplified the merging of library entries by directly updating the mutable map of games.
  > - **`LinkedServicesViewModel`**: Updated service state and message handling to reflect the mutable state structure.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/561908999bb8d9dc8d91cd5e72791ec5c0379039"><code>5619089</code></a> 🔑 Improve service login flow and PSN authentication</summary>

  > Enhances the `ServiceConnector` architecture to support JavaScript-driven login triggers and cookie-based session validation. This specifically addresses issues with PSN authentication where direct OAuth navigation in a WebView can fail due to cross-origin restrictions.
  >
  > **Core Architecture:**
  > - **Asynchronous Session Checks:** Updated `isLoggedIn` in `ServiceConnector` to be a `suspend` function, allowing connectors to perform asynchronous operations like cookie lookups.
  > - **Login Triggers:** Introduced `loginTriggerScript` to allow connectors to inject JavaScript into the WebView to initiate login flows (e.g., clicking a specific "Sign In" button on a landing page).
  >
  > **Service Connectors:**
  > - **PSN:** Updated the login flow to land on the PlayStation home page instead of the library to ensure first-party cookies are set. Added a JS trigger to automate clicking the header sign-in button and implemented cookie-based session detection (checking for `isSignedIn`, `session`, or `userinfo` cookies).
  > - **Xbox:** Updated the `isLoggedIn` signature to match the new `suspend` requirement.
  >
  > **WebView Integration:**
  > - **Script Injection:** Modified `ServiceWebView` to execute a connector's `loginTriggerScript` once a landing page has finished loading.
  > - **UI Visibility:** Updated the visibility logic to reveal the WebView when the current URL contains "signin", ensuring consistent behavior across different store login patterns.
  > - **Cookie Management:** Integrated `PlatformCookieManager` to facilitate session detection via cookies.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/51cdde6cd044d279c522cc44ddf68552efa4ebbf"><code>51cdde6</code></a> 🎮 Update Xbox wishlist synchronization logic</summary>

  > Updates the Xbox connector to use the native `xbox.com` wishlist URL and refines the DOM selection logic for more reliable synchronization.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fec30a828030946cfbac04cac135a82bc036f859"><code>fec30a8</code></a> 🏗️ Introduce DataSource and WishlistWrite in ServiceConnector</summary>

  > - Add sealed DataSource<T> (Web/Api) and WishlistWrite (Batch/PerGame) types
  >   to collapse parallel read/write methods into unified sources
  > - Replace 13 duplicated read/write members (readOwned, apiOwned, ownedViaApi,
  >   readWishlist, apiWishlist, wishlistViaApi, readProfile, apiProfile,
  >   credentialStep, addToWishlist, pushesPerGame, wishlistPushStep) with 4:
  >   ownedGames, wishlist, profile, wishlistWrite
  > - Convert no-arg pure-return methods to properties: loginUrl, storeLoginUrl,
  >   sessionUrls, loginTriggerScript (idiomatic Kotlin)
  > - Add factory helpers webRefs(), webProfile(), apiRefs(), apiProfile()
  > - Delete dead code: wishlistViaApi, apiWishlist, apiAddToWishlist
  >   (no connector implemented them)
  > - Create ApiClientSupport.kt for shared JSON reader and auth helpers

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/39ea72160b723e8923118fee607d1e39b746f2d2"><code>39ea721</code></a> 🧹 Extract shared API client utilities (PSN, Xbox, Epic)</summary>

  > - Move shared Json instance to ApiClientSupport as apiJson
  > - Replace duplicated Base64.encode boilerplate with basicAuth(id, secret)
  > - Add JsonObject.string() and requireString(msg) extensions for cleaner
  >   tree-walking; maintain explicit error messages (CLAUDE.md requirement)
  > - Replace 15+ instances of manual jsonPrimitive?.content chains with extensions
  > - Remove duplicate Json companions and @OptIn(ExperimentalEncodingApi) from each client

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/cb819e893413195bb7f51fe044c2e41728dcca8e"><code>cb819e8</code></a> ♻️ Rewrite connectors to new DataSource&#x2F;WishlistWrite surface</summary>

  > - All 5 connectors (Steam, GOG, PSN, Xbox, Epic) now use the unified read/write model
  > - Eliminate parallel method pairs (readX/apiX) and selector flags (xViaApi)
  > - Adopt factory helpers (webRefs, apiRefs, etc.) for concise read definitions
  > - Private credentialStep fields in API-path connectors (PSN, Xbox, Epic)
  >   shared between owned + profile without wrapper boilerplate
  > - Convert all methods to properties where applicable
  > - Wishlist write now uses sealed WishlistWrite.Batch or .PerGame, improving type safety
  > - Remove dead apiOwned/apiProfile/apiWishlist overrides (never used)

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5866135a949c9bf647a050200b1464fa4181ac89"><code>5866135</code></a> 🔌 Simplify WebSession and ViewModel orchestration</summary>

  > WebSession changes:
  > - Add read<T>(source: DataSource<T>): T resolver; centralizes isBlank guard +
  >   runCatching + log + default fallback (was repeated 6 times in connectors)
  > - Remove runProfile() (merged into generic read)
  > - Update callers to pass properties (not method calls)
  >
  > ViewModel changes:
  > - Delete ownedRefs(), wishlistRefs(), credential() helpers
  > - Delete pushesPerGame() and wishlistViaApi() conditional logic
  > - Simplify fetchProfile to: connector.profile?.let { session.read(it) }
  > - Simplify pushWishlist to use when(WishlistWrite) sealed match
  > - Delete 6 instances of: if (xViaApi) apiX(...) else readX(...)
  > - Update sessionUrls/storeLoginUrl/loginUrl to property access

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/11b2815fa0f5edf68c5c554c0be8260e0b580972"><code>11b2815</code></a> 🎯 Extract igdbCall helper in GameMatcher</summary>

  > - Add private suspend fun <T> igdbCall(warn, request): T? helper
  >   to consolidate safeRequest + getError().let{Logger.w} pattern
  > - Replace 7 identical call-site patterns in:
  >   - matchByStoreId (external_games url lookup)
  >   - matchByUid (external_games uid lookup)
  >   - urlsForGames (external_games url → game mapping)
  >   - urlsForGames (websites fallback lookup)
  >   - gamesByIds (games by-id fetch)
  >   - searchByName (fuzzy search)
  >   - nameMultiquery (multiquery with search/where fallback)
  > - Eliminates 20+ lines of duplicated error handling boilerplate
  > - Maintains explicit error messages per call-site for debugging

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/dafa4b40b08bca787ae8734f12ac96f8730fe630"><code>dafa4b4</code></a> ♻️ Deduplicate sync scripts in GOG and Steam connectors</summary>

  > Refactors the GOG and Steam service connectors to share common JavaScript logic for fetching user data. This reduces code duplication and improves the maintainability of the synchronization scripts.
  >
  > **GOG Connector:**
  > - Extracted paginated product fetching logic into a private `paginated(url)` helper function.
  > - Unified the implementations for `ownedGames` and `wishlist` retrieval using the new helper, as they share the same API response structure.
  >
  > **Steam Connector:**
  > - Extracted the WebAPI token retrieval and SteamID decoding logic into a shared `TOKEN_PREAMBLE` constant.
  > - Cleaned up the `ownedGames` and `wishlist` implementations by injecting the shared preamble, reducing boilerplate in the sync scripts.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3b872016230c8569b5af7333c78a7fc7039a01f1"><code>3b87201</code></a> ♻️ hoist WebView session from ServiceWebView into reusable host</summary>

  > Extract WebSession interface, ServiceWebViewHost, and rememberServiceWebViewHost
  > composable from the monolithic ServiceWebView. This allows the WebView instance
  > to persist across navigation and be rendered in custom layouts (e.g., bottom
  > sheets) while keeping login state and scripts alive. Removes the old chrome
  > (login overlay, loading spinner, buttons) — now handled by hosting screen.
  >
  > - ServiceWebViewSession replaces WebSessionImpl, exposed publicly
  > - rememberServiceWebViewHost returns (session, webView composable)
  > - Callers provide the chrome, layout, and visibility logic
  > - Enables persistent bottom-sheet WebView during sync operations

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2e54525722d94743ac7fcb0a97e8d1f5b1d991e4"><code>2e54525</code></a> 🔄 simplify LinkedServicesScreen and ViewModel by removing inline WebView</summary>

  > LinkedServicesScreen changes:
  > - Remove inline ServiceWebView and full-screen replacement when action != null
  > - Remove message Card (sync result shown on sync screen now)
  > - Add LifecycleResumeEffect to refresh state when screen returns from sync
  > - Change callbacks to navigateToSync: (service, action) -> backStack.add(...)
  > - Remove busy spinner from rows (action nav means no inline state)
  > - Sync flow: toggle-on calls toggleWishlistSync + navigateToSync (so sync happens on screen)
  >
  > LinkedServicesViewModel changes:
  > - Remove sealed interface Action and action: Action? from UiState
  > - Remove intent methods: connect, refreshProfile, syncWishlistNow, previewWishlist, importLibrary, clearAction
  > - Add refreshAll() to re-read all services from settings (called on screen resume)
  > - Keep all run* suspend fns for sync screen to use

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c5d473891fe63434e527ffbfca03cbf2bda30093"><code>c5d4738</code></a> 🎨 convert OwnedSwitch to SegmentedListItem in AddToLibrarySheetSections</summary>

  > - Replace custom Row and Column layout with Material 3 Expressive `SegmentedListLayout` and `SegmentedListItem`
  > - Apply `expressiveSegmentedColors` and `segmentedShapes` defaults
  > - Pass description as `supportingContent` and move `Switch` to `trailingContent`

  </details>

### 📝 Docs changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/82d050cd0d0962ad12fce00d786372228851d9c0"><code>82d050c</code></a> 📝 Add IDE best practices for AgentBridge MCP</summary>

  > Updates `CLAUDE.md` with a new section detailing guidelines for working within an IntelliJ IDEA environment via the AgentBridge MCP.
  >
  > **Key Guidelines:**
  > - **Tooling & Workspace:** Emphasizes trusting MCP tool outputs and using `create_scratch_file` for temporary notes and plans to avoid project pollution.
  > - **Editing Workflow:** Provides specific instructions for managing sequential edits, including how to handle `auto_format_and_optimize_imports` to prevent accidental removal of new imports.
  > - **VCS Integration:** Mandates the use of dedicated `git_*` tools instead of shell commands to maintain synchronization with the IDE's version control layer.
  > - **Verification Hierarchy:** Defines a structured approach for verifying code changes, ranging from editor auto-highlights to full incremental builds.
  > - **Formatting:** Standardizes file references using the `FileName.ext:123-456` clickable link format.

  </details>

### ✅ Tests

- <details><summary><a href="https://github.com/gamerlogue/app/commit/0ceae7a97c59b034e415ce0db012423cfc8e14dd"><code>0ceae7a</code></a> ✅ Add Kotest unit tests and Android journey specs</summary>

  > Cover quickDraft and the add-to-library validation guard with Kotest, and add
  > android-cli journey specs for the discover, login-prompt and language flows.

  </details>
- [`1263822`](https://github.com/gamerlogue/app/commit/1263822365ad8f4897d1dfacf4d5186863b8fdd8) ✅ Cover WebView bridge ref JSON parsing

### 👷 Building scripts changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/9a1ed5d7a9678dcbcb36e5002a8a852618d7f764"><code>9a1ed5d</code></a> ⚙️ Centralize Android SDK versions in gradle.properties</summary>

  > Moves Android SDK versions (`compileSdk`, `minSdk`, `targetSdk`) into `gradle.properties` for centralized management. The `build.gradle.kts` files in `sharedUI` and `androidApp` are updated to consume these properties.
  >
  > This also raises the minimum SDK version from 23 to 24 in `sharedUI` to align with the new property.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/95b97b7ccc8f0626ca3bf2d70cc1efa2bd53f5c5"><code>95b97b7</code></a> 🏗️ Increase minSdk to 26</summary>

  > Increases the `androidMinSdk` from 24 to 26 in `gradle.properties`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1b4af82e900a1d25daa50d38544f42eb81850970"><code>1b4af82</code></a> ⚙️ Add collection literals compiler argument</summary>

  > Adds the `-Xcollection-literals` flag to the Kotlin compiler options in the `sharedUI` module.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/bb7c10b06ad3cba336cc69580fe8abd27a717132"><code>bb7c10b</code></a> 🔧 Set up Kotest tests and tidy build config</summary>

  > Add Kotest (JUnit5 runner + assertions) and coroutines-test to jvmTest,
  > enable the JUnit Platform, and drop the redundant -Xexplicit-backing-fields
  > flag (stable in Kotlin 2.4). Remove test dependencies added but left unused.

  </details>
- [`967c161`](https://github.com/gamerlogue/app/commit/967c161cf65ba0305cbc03684e98261d0832ad9d) **deps:** ⬆️ update project dependencies and gradle settings
- <details><summary><a href="https://github.com/gamerlogue/app/commit/383d1361d0f8b31f30b4163a0757184fe04e78f9"><code>383d136</code></a> ⬆️ update dependencies in libs.versions.toml</summary>

  > Bump versions for:
  > - agp: 9.3.0 -> 9.3.1
  > - compose-hot-reload: 1.2.0-rc01 -> 1.2.0
  > - logbackClassic: 1.5.38 -> 1.6.0

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/54524481c70a21968e253ff1dd9653fff244eac5"><code>5452448</code></a> ⚙️ enable native access JVM argument for desktop app</summary>

  > - Add `--enable-native-access=ALL-UNNAMED` to Compose desktop application `jvmArgs`
  > - Configure all `JavaExec` tasks in `desktopApp/build.gradle.kts` to include the `--enable-native-access=ALL-UNNAMED` JVM flag

  </details>
- [`9328fbc`](https://github.com/gamerlogue/app/commit/9328fbc66caea2f9e4ae63e61c1f8150d47c1090) ⬆️ bump Compose Multiplatform, Ktor, Koin plugin and Navigation 3
- <details><summary><a href="https://github.com/gamerlogue/app/commit/b03e5db376564c97b245cf2b80e24f11493d5e6b"><code>b03e5db</code></a> ➕ generate the filter, sort and company icons</summary>

  > Adds filter_list, sort, tune, arrow_downward, arrow_upward and domain to
  > the SymbolCraft set, used by the game list filter sheet.

  </details>

### 👷 CI changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/b3700149e18630d106b0dc3fa81e047f0989b7e5"><code>b370014</code></a> ⚙️ Add GitHub workflow for multiplatform builds and releases</summary>

  > Adds a new GitHub Actions workflow (`build_release.yml`) to automate the building, signing, and releasing of the Android, Desktop, and Web applications.
  >
  > This includes:
  > - **Android**:
  >   - Builds a debug APK on every push.
  >   - Builds, signs, and uploads a release AAB/APK for GitHub releases.
  >   - Automatically publishes the release bundle to the Play Store.
  >   - Adds release signing configuration to `androidApp/build.gradle.kts`.
  >
  > - **Desktop**:
  >   - Builds native packages for Linux (.deb), macOS (.dmg), and Windows (.exe) on each push.
  >   - Replaces the `.msi` target with `.exe` for Windows distributions.
  >   - Uploads the generated desktop artifacts.
  >
  > - **Web**:
  >   - Builds the production web distribution.
  >   - Deploys the web app to GitHub Pages upon a new release.
  >
  > The workflow is triggered by pushes to any branch, new published releases, and can also be run manually.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f415243029a545c434f280d6930426bbc7a9e728"><code>f415243</code></a> ⚙️ Ensure release assets are uploaded even if some builds fail</summary>

  > Updates the `build_release.yml` workflow to make the `release_assets` job run even if one of the platform-specific build jobs (Android, Desktop, Web) fails.
  >
  > The job will now proceed as long as it's a `release` event and at least one of the build jobs has succeeded. This prevents a complete failure of the release process if only a single platform's build is unsuccessful.

  </details>
- [`9376db1`](https://github.com/gamerlogue/app/commit/9376db1a1a289d7e6893a6a3c42e8be2db0adc2a) Set package ecosystem to 'gradle' in dependabot.yml

### Other changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/782329c2ade1e8bde97e61af0c3f196415f4d8a3"><code>782329c</code></a> ⚙️ Add project-specific IDE settings</summary>

  > Adds various IntelliJ IDEA/Android Studio configuration files to the `.idea` directory to ensure consistent project settings for developers.
  >
  > This includes:
  > - A `.gitignore` for the `.idea` directory itself.
  > - Inspection profiles (`Project_Default.xml`) to enforce code style and best practices.
  > - Run configuration and deployment target settings.
  > - Configuration for Detekt (`detekt.xml`).
  > - General project system, Kotlin compiler, and editor settings.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d6942c9185ceb8621d283dedc283c86ec581786e"><code>d6942c9</code></a> <b>deps:</b> ⬆️ Update dependencies and Gradle wrapper</summary>

  > Updates several dependencies and the Gradle wrapper version.
  >
  > - Bumps `ch.qos.logback:logback-classic` from 1.5.23 to 1.5.24.
  > - Bumps `io.github.goooler.shadow.git-semantic-versioning` from 5.0.5 to 5.0.6.
  > - Upgrades Gradle from version 9.1.0 to 9.2.1.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/96a712aff5eee952a9e19ab2b123e2d9ee2b5ae3"><code>96a712a</code></a> <b>deps:</b> ⬆️ Update AGP, Compose, and other dependencies</summary>

  > Updates several key dependencies to their newer versions:
  > - Android Gradle Plugin (AGP) to `9.0.0`
  > - Compose Multiplatform to `1.11.0-alpha01`
  > - Compose Hot Reload to `1.1.0-alpha04`
  > - Other minor version bumps
  >
  > This also includes migrating the build scripts to be compatible with AGP 9.0.0 by removing the explicit `kotlin-android` plugin and updating how `composeResources` and the `android` namespace are configured.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/fd720f21c2a7d68d39dfa69726d5422428e761b6"><code>fd720f2</code></a> <b>deps:</b> 🪵 Bump dependency versions</summary>

  > Updates several dependencies to their latest versions:
  > - `git-semantic-versioning` to `5.0.7`
  > - `kotlinx-serialization` to `1.10.0`
  > - `ktor` to `3.4.0`
  > - `logbackClassic` to `1.5.25`

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c938c3f1f9d02eb55280ffebed5b755ec61ec069"><code>c938c3f</code></a> <b>deps:</b> 🪵 Bump dependency versions and Gradle</summary>

  > Updates several dependencies to their latest versions and upgrades the Gradle wrapper.
  >
  > **Dependency Updates:**
  > - Android Gradle Plugin (AGP) to `9.0.1`
  > - Kotlin to `2.3.10`
  > - Compose Multiplatform to `1.11.0-alpha02`
  > - KSP to `2.3.6`
  > - `spraypaintkt` to `2.4.0`
  > - Various other AndroidX, Compose, and Material Design libraries.
  >
  > **New Dependencies:**
  > - `compose-webview` for web content display.
  > - `compose-settings` for building settings screens.
  > - `multiplatform-settings` coroutines and observable modules.
  >
  > **Other Changes:**
  > - Updates Gradle wrapper to `9.3.1`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/41e8fdac3f01cf2deea5899ddb4ff1a5dd711e62"><code>41e8fda</code></a> <b>deps:</b> 🪵 Bump dependency versions, Gradle, and Android SDK</summary>

  > Updates the project infrastructure, target SDK, and numerous dependencies to their latest versions.
  >
  > **Infrastructure and SDK Updates:**
  > - Gradle to `9.6.0`.
  > - Android `compileSdk` and `targetSdk` to `37`.
  > - Android Gradle Plugin (AGP) to `9.2.1`.
  >
  > **Core Dependency Updates:**
  > - Kotlin to `2.4.0`.
  > - Compose Multiplatform to `1.11.1`.
  > - Kotlinx Coroutines to `1.11.0`, Serialization to `1.11.0`, and Datetime to `0.8.0`.
  > - Koin to `4.2.2`.
  > - Ktor to `3.5.0`.
  > - KSP to `2.3.9`.
  >
  > **Library and UI Updates:**
  > - Navigation 3 (Nav3) components to `1.1.x` stable/beta.
  > - Material3 Adaptive to `1.3.0-beta02`.
  > - Compose Webview to `1.9.0`.
  > - Various updates to `sketch`, `kermit`, `symbolCraft`, and `compose-settings`.
  >
  > **Other Changes:**
  > - Refreshes `gradlew` and `gradlew.bat` scripts.
  > - Updates dependency reference in `sharedUI/build.gradle.kts` to use `libs.multiplatform.settings`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/537cc32e89e8adc5f1e2aa1f9c6b93db84d8f699"><code>537cc32</code></a> ⚙️ Update Kotlin version and IDE configurations</summary>

  > Updates the Kotlin compiler version and various IntelliJ/Android Studio project settings.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e0601e575339867efe00cc693d449ff9a8e902bf"><code>e0601e5</code></a> ⚙️ Add MCP configuration</summary>

  > Adds a `.mcp.json` file to configure Model Context Protocol (MCP) servers for the project.
  >
  > **Configured Servers:**
  > - `compose-hot-reload`: Executes the `hotMcpServer` Gradle task.
  > - `android-studio`: Connects to a local Server-Sent Events (SSE) endpoint at `http://127.0.0.1:64342/sse`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ec12917642403f38bd58f0f8a7608834649cd4bf"><code>ec12917</code></a> ⚙️ Update deployment target selection</summary>

  > Updates the IDE configuration to persist the selected deployment target for the "main" run configuration.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7e68f9ab19a10467584f1a9c23eb51faf16fbfdc"><code>7e68f9a</code></a> ⚙️ Update Compose Multiplatform and Kotest dependencies</summary>

  > Updates key library versions in `libs.versions.toml` to their latest releases.
  >
  > **Dependency Updates:**
  > - **Compose Multiplatform:** Bumped from `1.11.1` to `1.12.0-alpha02`.
  > - **Kotest:** Bumped from `5.9.1` to `6.2.1`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5d1040edb56c8297db6e3a1fc9533baf9b97a4d2"><code>5d1040e</code></a> 📖 Add CLAUDE.md project guide</summary>

  > Adds a comprehensive guide for Claude Code to understand the Gamerlogue project structure, technical architecture, and development conventions.
  >
  > **Project documentation includes:**
  > - **Overview:** Defines the Kotlin Multiplatform and Compose Multiplatform setup targeting Android, JVM Desktop, and JS Browser.
  > - **Build & Run:** Documents Gradle commands for platform-specific builds, hot reloading, and JVM-based unit testing.
  > - **Architecture:** Details the use of Koin for DI, `StateViewModel` for state management, and Navigation 3 for adaptive list-detail routing.
  > - **Data Layer:** Explains the JSON:API integration via SprayPaintKT, the IGDB metadata client, and the `safeRequest` network wrapper.
  > - **Linked Services:** Outlines the strategy for external store synchronization (Steam, PSN, Xbox, etc.) using WebView automation and specialized service connectors.
  > - **UI & Conventions:** Specifies coding standards for detekt, Material 3 Expressive components, and the SymbolCraft icon generation workflow.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/6c32ec9c4c8fa118b24944cbc3d46f1f9e828ce9"><code>6c32ec9</code></a> ⚙️ Enable Koin and Android IDE inspections</summary>

  > Updates the project's default inspection profile to include specialized checks for Koin dependency injection and general Android application issues.
  >
  > **Inspections enabled:**
  > - **Koin Validation:** Added `KoinApplicationValidation`, `KoinConfigurationValidation`, `KoinJsr330Validation`, `UndeclaredKoinUsage`, and `UnusedKoinDeclaration` to ensure DI health.
  > - **General:** Added `ApplicationIssue` and `ScopeArchetypeValidation` checks.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/d11c4f482c29bacf151c411bf05fd16bfa72551a"><code>d11c4f4</code></a> ⚙️ Add IDE configuration for Agent Bridge and MCP Server</summary>

  > Adds IntelliJ IDEA configuration files to manage settings for Agent Bridge memory and Model Context Protocol (MCP) server tools.
  >
  > **Agent Bridge:**
  > - Added `.idea/agentbridgeMemory.xml` to enable memory settings and backfill.
  >
  > **MCP Server:**
  > - Added `.idea/mcpServer.xml` with default configurations.
  > - Disabled specific tools: `set_theme`, `get_notifications`, `run_sonarqube_analysis`, `list_themes`, and `get_sonar_rule_description`.
  > - Enabled smooth scrolling for the MCP interface.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/3a57b20e820f5822c944a49f183d379389db2e34"><code>3a57b20</code></a> ⚙️ Enable auto-start for MCP server</summary>

  > Updates the IDE configuration to automatically start the Model Context Protocol (MCP) server.
  >
  > **IDE Configuration:**
  > - Sets `autoStart` to `true` in `.idea/mcpServer.xml` settings.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/cc18c5f79fc59bfbec0f4243d7ed5ff00d2b8b46"><code>cc18c5f</code></a> <b>deps:</b> ⬆️ Update navigation and UI dependencies</summary>

  > Updates several project dependencies to their latest beta and alpha versions in `libs.versions.toml`.
  >
  > **Updated Dependencies:**
  > - **Material 3:** Bumped from `1.9.0` to `1.12.0-alpha02`.
  > - **Nav3 UI:** Bumped from `1.1.1` to `1.2.0-alpha01`.
  > - **Lifecycle ViewModel Nav3:** Bumped from `2.10.0` to `2.11.0-beta02`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/05bae588af8902c4670fd82f978332890034c358"><code>05bae58</code></a> ⚙️ Update .gitignore</summary>

  > Adds `.idea/deploymentTargetSelector.xml` to the ignored files to prevent tracking local Android Studio deployment settings.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/97b9a8d58452fbaaff50ba100c2e9ddc44493801"><code>97b9a8d</code></a> ⚙️ Remove Android Studio MCP configuration</summary>

  > Removes the `android-studio` server entry from the Model Context Protocol (MCP) configuration.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/c16ad834e12ea1df319383ab706dce1988e40ce6"><code>c16ad83</code></a> ⚙️ Update MCP configuration to use Node.js wrapper</summary>

  > Updates the `compose-hot-reload` MCP server configuration to use a Node.js wrapper script. This ensures better process management and filters the standard output to maintain MCP protocol integrity by preventing non-JSON Gradle logs from polluting the communication channel.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/aeb555437a4f3e8efe9c182fcd096562c5c38bc6"><code>aeb5554</code></a> ⬆️ Update dependencies and Gradle wrapper</summary>

  > Updates Gradle to 9.6.1 and bumps various library versions, most notably moving Compose Multiplatform to the `1.12.0-beta01` release.
  >
  > **Dependency updates:**
  > - **Build:** Upgraded Gradle wrapper to `9.6.1`.
  > - **Compose Multiplatform:** Updated `compose-multiplatform` and `compose-hot-reload` to `1.12.0-beta01`.
  > - **Navigation & Lifecycle:** Updated `nav3-core`, `nav3-ui`, and `lifecycle-viewmodel-nav3` (promoted to `rc01`).
  > - **UI & Image Handling:** Bumped `material3` (`alpha03`), `sketch` (`4.5.0`), and `zoomimage-compose` (`1.5.0`).
  > - **Networking & Utilities:** Updated `ktor` to `3.5.1` and `logback-classic` to `1.5.37`.
  > - **Testing:** Updated `androidx-uiTest` to `1.11.4`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f16b583f96f4383aa1d1b13e8033d5af495d12b0"><code>f16b583</code></a> ⚙️ Configure MCP server port</summary>

  > Updates the IDE configuration to specify a dedicated port for the Model Context Protocol (MCP) server.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2a5840b827e85aaac4af13735206817ca418649d"><code>2a5840b</code></a> ⚙️ Automate adb reverse for local backend access</summary>

  > Adds a custom Gradle task to automatically establish an `adb reverse` tunnel after debug installations, ensuring the Android emulator can reach a local backend on `localhost:80`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/89cd49bf843191b5954186a001f8970b011fb957"><code>89cd49b</code></a> ⚙️ Add Android run configuration</summary>

  > Adds a shared run configuration for the Android application module in IntelliJ/Android Studio.
  >
  > **Configuration details:**
  > - **Run Configuration:** Created a new `main` Android App configuration for the `Gamerlogue.androidApp` module.
  > - **Pre-run Tasks:** Includes a custom Gradle task `:androidApp:adbReverseLocalhost` to automatically handle ADB port forwarding before deployment.
  > - **Settings:** Configures standard deployment, debugging, and logcat defaults.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7e009d92b06224ee193ce1e78296613cd08d76e1"><code>7e009d9</code></a> ⚙️ Enable host tests in sharedUI</summary>

  > Adds the `withHostTest` configuration to the `sharedUI` build script to support host-side unit testing within the Kotlin Multiplatform configuration.

  </details>

### ⏪ Reverts

- [`e94659d`](https://github.com/gamerlogue/app/commit/e94659df6729ab9c4edc0e6b84de462c307044b5) Revert "refactor: 🛠️ Switch to mutable UI state and in-place updates"

<a name="0.1.0"></a>
## 0.1.0

> Released on January 05, 2026

### ✨ Features

- [`81f503a`](https://github.com/gamerlogue/app/commit/81f503aeffab95870c19122bfae4e1d9461d6786) 🎉 Initial commit
- <details><summary><a href="https://github.com/gamerlogue/app/commit/a70e1232efbe002a23c38d107f2ad547e220cf8d"><code>a70e123</code></a> 🔁 Replace versioning plugin</summary>

  > Replaces the `com.gladed.androidgitversion` Gradle plugin with `io.github.andreabrighi.android-git-sensitive-semantic-versioning-gradle-plugin`.
  >
  > This change updates the versioning mechanism to use the new plugin for computing the application's `versionCode` and `versionName`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/ce3fa1f594a49cd5c9701e410dfbf55f83759c6a"><code>ce3fa1f</code></a> 🌐 Open links in Custom Tabs on Android</summary>

  > Adds the ability to open URLs in a Chrome Custom Tab on Android for a better user experience, instead of launching an external browser. On other platforms, it maintains the default behavior.
  >
  > This is achieved by creating a `UriHandler.openURL()` expect/actual function. The Android implementation uses the `androidx.browser` library and reflection to access the context from `AndroidUriHandler` and launch a `CustomTabsIntent`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/30ab8542eb70a651ffdb15c44e09a1abace09951"><code>30ab854</code></a> <b>desktop:</b> 🖥️ Add Compose for Desktop target</summary>

  > Adds a new Compose for Desktop (`jvm`) target to the Kotlin Multiplatform project.
  >
  > This includes:
  > - A new `main.kt` entry point for the desktop application.
  > - Configuration for native distributions (DMG, MSI, DEB) with package details and application icons.
  > - Addition of desktop-specific dependencies like `compose.desktop.currentOs`, `kotlinx-coroutines-swing`, and `platformtools`.
  > - Implementation of `UriHandler` and a no-op `SystemBarsVisible` for the JVM target.
  > - Integration of the Compose Hot Reload plugin for faster development.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e2af5723ff19644215c4d77ea128517e25a8f9e0"><code>e2af572</code></a> ✨ Snackbar support</summary>

  > Adds a `SnackbarHost` to the main `AppScaffold` to allow for displaying snackbars throughout the application.
  >
  > This is achieved by:
  > - Introducing a `LocalSnackbarHostState` CompositionLocal.
  > - Providing a `SnackbarHostState` instance through this local.
  > - Adding the `SnackbarHost` component to the `Scaffold`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f554080c76aec652176b58b8484c2876bdeb85c0"><code>f554080</code></a> 📱 Hide bottom navigation bar on GameDetail screen</summary>

  > Hides the bottom navigation bar when navigating to the `GameDetail` screen for a more focused view.
  >
  > This is achieved by:
  > - Converting `NavKeyWithMeta` from an `interface` to an `abstract class`.
  > - Adding a `showBottomBar` property to `NavKeyWithMeta`, defaulting to `true`.
  > - Overriding `showBottomBar` to `false` in the `GameDetail` navigation key.
  > - Wrapping the `NavigationBar` in an `AnimatedVisibility` composable that checks this new property to control its visibility with a slide animation.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f80ed68c5aa4dbc8584258ea9c46fcc634c08590"><code>f80ed68</code></a> <b>auth:</b> 🔐 Implement multiplatform authentication and library management</summary>

  > This commit introduces a comprehensive authentication system across Android, Desktop (JVM), and Web (WASM) platforms, along with the foundational features for managing a user's game library.
  >
  > ### Authentication
  > - **Multiplatform Auth Handling**:
  >   - An `expect`/`actual` `AuthTokenProvider` interface is implemented for each platform to securely store and retrieve authentication tokens (Android `AccountManager`, JVM Preferences, WASM in-memory).
  >   - A `rememberAuthenticationHandler` composable provides a platform-specific way to initiate the login flow, which opens the Gamerlogue website for authentication.
  >   - Deep linking on Android and a local callback server on JVM handle the token reception after a successful login.
  > - **Global Auth State**: A common `AuthState` object now holds the user's token and profile information, making it accessible throughout the app.
  > - **Login/Logout Flow**:
  >   - The Library, Calendar, and Profile screens are now protected and will show a `LoginView` if the user is not authenticated.
  >   - A basic logout button has been added to the profile screen.
  > - **API Integration**: The Ktor HTTP client is now configured with an `Auth` plugin to automatically attach the bearer token to all API requests.
  >
  > ### Library & Data
  > - **SpraypaintKT Integration**: Adds `spraypaint-kt` for JSON:API communication with the backend.
  > - **Data Models**: New `UserSchema` and `LibraryEntrySchema` are defined for handling user and library data from the API.
  > - **User Persistence**: The current user's data is now fetched after login and persisted locally using `multiplatform-settings`.
  > - **Library Management**:
  >   - A new `LibraryViewModel` handles fetching and managing the user's library entries.
  >   - The `GameDetailScreen` now displays library status and provides actions to add/edit/remove games from "Playing" or "Backlog".
  >   - A full "Add/Edit to Library" bottom sheet (`AddToLibrarySheet`) has been created, allowing users to modify all details of a library entry, such as status, platforms, dates, rating, and review.
  > - **New UI Components**: Adds several new and reusable UI components, including `ButtonProgress`, `NumericField`, `DatePickerFieldDialog`, and `ConnectedButtonGroup`.

  </details>

### 💄 UI & Style

- <details><summary><a href="https://github.com/gamerlogue/app/commit/2c9a390caf267f8458cda2eb49b6acfb77b859a1"><code>2c9a390</code></a> 💄 Increase max line length to 150</summary>

  > Increases the maximum line length for the `formatting` rule in the `detekt.yml` configuration to 150 characters.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/1d08fd30126f6ddc38bb75c0e8c09d00434efb6f"><code>1d08fd3</code></a> 💄 Remove top and bottom padding from section titles</summary>

  > Removes the top and bottom padding from the section title `Text` composable within the `GameDetailScreen`.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5f783a3580053724a9e2a820ae21e853a9c9f398"><code>5f783a3</code></a> 💄 Add spacing to GameDetailScreen</summary>

  > Adds a 12.dp spacer at the bottom of the `GameDetailScreen`'s content list to improve layout spacing.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/7149da2095e13ea62102eedf92065ea39f3e1a56"><code>7149da2</code></a> 💄 Rename main.kt to Main.kt for desktop</summary>

  > Renames the main entry point file for the desktop target from `main.kt` to `Main.kt`, following Kotlin's naming convention for files containing top-level functions. The import order was also adjusted.

  </details>

### ♻️ Code Refactoring

- <details><summary><a href="https://github.com/gamerlogue/app/commit/ee69b578fbb977badcb69b87e3ee000eaada553d"><code>ee69b57</code></a> 🤫 Ignore cancellation exceptions in error reporting</summary>

  > Prevents `CancellationException` from being reported as a network error within the `safeRequest` utility function. This avoids treating user-initiated cancellations (like navigating away) as actual failures.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/4a86af40c216c0b729526b8f1fbfb4f8bb641c23"><code>4a86af4</code></a> ♻️ Remove Koin KSP annotations</summary>

  > Removes the Koin KSP annotation processing library (`koin-annotations`) and refactors the dependency injection setup to use standard Koin DSL modules.
  >
  > This includes:
  > - Deleting the `koin-annotations` and `koin-ksp-compiler` dependencies.
  > - Removing the KSP plugin configuration from `build.gradle.kts`.
  > - Manually defining `appModule` and `httpModule` using the Koin DSL (`module`, `viewModel`, `single`).
  > - Updating the `KoinApplication` in `App.kt` to load the manually defined modules.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/e70e8c675b8e02bbdd51236fc45aba3087c50968"><code>e70e8c6</code></a> 🧑‍💻 Use Collection instead of List in ApicalypseQueryBuilder</summary>

  > Changes the parameter type for `where` clause functions (`in`, `notIn`, `inAny`, `notInAny`, `matchesAll`) from `List<String>` to the more generic `Collection<String>`.
  >
  > This refactoring makes the query builder more flexible, allowing it to accept any collection type (like `Set` or `List`) without requiring conversion. It also improves code style by adding newlines for better readability.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/44a0ff27f556cf3d3bdf35162620891026a8fa38"><code>44a0ff2</code></a> ♻️ Use direct Koin modules instead of KoinApp</summary>

  > Replaces the `KoinApp` import with direct imports for `appModule` and `httpModule`. This change simplifies dependency injection setup by using the modules directly.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/5456a5739d33606a353b7c73f1a6b1d3ac8f40d9"><code>5456a57</code></a> 📦 Move GameDetailsList to new package</summary>

  > Moves the `GameDetailsList.kt` composable from `ui.components.game` to `ui.views.game.components`. This change organizes the file structure by placing the component within its specific view-related package.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/96cff6e42104e03a31ec89bea7f6fa1fdb22791e"><code>96cff6e</code></a> 📦 Use enum for AppEnvironment and set BuildConfig package</summary>

  > Refactors the way the application environment is handled by introducing an `AppEnvironment` enum. The `build.gradle.kts` file is updated to use this enum for the `APP_ENV` build config field.
  >
  > Additionally, the `packageName` for the generated `BuildConfig` has been explicitly set to `it.maicol07.gamerlogue`, and all imports have been updated accordingly to reflect this change.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/832c005706f8663984b5a4aa2bc39a22c1217f07"><code>832c005</code></a> 🤫 Mark network exception as volatile</summary>

  > Marks the `networkException` variable in `AppUiState` with the `@Volatile` annotation. This ensures that changes to its value are always visible to all threads, preventing potential concurrency issues.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/f504854732cacb40c71d11a23face86e96131b6a"><code>f504854</code></a> 🗃️ Persist user ID using AuthTokenProvider</summary>

  > Refactors authentication handling to persist the user ID alongside the authentication token using the `AuthTokenProvider`. This ensures the user ID is saved and restored with the session.
  >
  > This includes:
  > - Adding `getUserId()` and `setUserId()` to the common `AuthTokenProvider` interface.
  > - Implementing user ID storage in `AndroidAuthTokenProvider` using `AccountManager` and `JvmAuthTokenProvider` using Java `Preferences`.
  > - Updating the Android deep link and JVM login server to use the new provider methods for setting the user ID.
  > - Adding a `redirect_uri` to the Android login intent for deep linking.
  > - Ensuring the user ID is loaded into `AuthState` on app startup for both platforms.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/460cabb7e10d67daa3014de15d714997d7d0f4af"><code>460cabb</code></a> 🤫 Report JSON:API exceptions as network errors</summary>

  > Extends the `safeRequest` utility to also handle and report `JsonApiException` as a network error, in addition to `IgdbException`.
  >
  > This ensures that errors originating from the JSON:API client are captured and reported through the UI, consistent with how IGDB errors are handled. The check to ignore `CancellationException` remains in place.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/60b5917dd21f6eb856f4fcddeb2fc3a98e7fcbdb"><code>60b5917</code></a> ♻️ Use Result for library and user handling</summary>

  > Replaces `try-catch` blocks and manual error handling with the `Result` type from `michaelbull/kotlin-result` for more robust and consistent error management across the app.
  >
  > This change affects:
  > - Fetching the current user in `App.kt`.
  > - All library-related operations in `LibraryViewModel`, including loading entries, updating, removing, and fetching an entry for a specific game.
  > - Handling the result of `getLibraryEntryForGame` in `GameDetailViewModel`.
  > - Simplifies the save operation in `AddToLibrarySheetViewModel` by removing a `try-catch` block.

  </details>

### 👷 Building scripts changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/6cc827202424f72902ef0ba1b13d91296208a4a7"><code>6cc8272</code></a> 🔧 Add Sonatype snapshots repository</summary>

  > Adds the Sonatype snapshots repository (`https://central.sonatype.com/repository/maven-snapshots/`) to the project's dependency resolution management.

  </details>

### Other changes

- <details><summary><a href="https://github.com/gamerlogue/app/commit/616c8bf10a0bdee0535b9451521f678555e62991"><code>616c8bf</code></a> <b>deps:</b> ⬆️ Bump dependencies</summary>

  > Updates various dependencies to their latest versions:
  >
  > - AGP: 8.13.1 -> 8.13.2
  > - Activity Compose: 1.12.0 -> 1.12.1
  > - UI Test: 1.9.5 -> 1.10.0
  > - BuildConfig: 6.0.1 -> 6.0.6
  > - Compose: 1.10.0-beta02 -> 1.10.0-rc02
  > - KSP: 2.3.0 -> 2.3.3
  > - Ktor: 3.3.2 -> 3.3.3
  > - Lifecycle ViewModel Nav3: 2.10.0-alpha05 -> 2.10.0-alpha06
  > - MaterialKolor: 5.0.0-alpha02 -> 5.0.0-alpha04
  > - Nav3 UI: 1.0.0-alpha05 -> 1.0.0-alpha06
  >
  > The `animation` library is now aligned with the `compose` version.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/76aef01f5e43b49af3b7211737669d0aef4c0f95"><code>76aef01</code></a> <b>deps:</b> 🪵 Add Logback dependency for desktop</summary>

  > Adds the `ch.qos.logback:logback-classic` dependency, version 1.5.22, specifically for the desktop (`jvm`) target. This is to provide logging capabilities for the desktop application.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/2fe672f5a00cc856cd37465ce397ac31b2a4ad9a"><code>2fe672f</code></a> <b>deps:</b> ⬆️ Update dependencies and Gradle version</summary>

  > Updates various dependencies to their latest versions and bumps the Gradle wrapper.
  >
  > **Dependency Updates:**
  > - Kotlin: `2.2.21` -> `2.3.0`
  > - KSP: `2.3.3` -> `2.3.4`
  > - AndroidX Activity Compose: `1.12.1` -> `1.12.2`
  > - Lifecycle ViewModel: `2.10.0-alpha06` -> `2.10.0-alpha07`
  > - Material 3 Adaptive Nav: `1.3.0-alpha02` -> `1.3.0-alpha03`
  > - Other minor version bumps for `buildConfig`, `composeHotReload`, `logbackClassic`, and `symbolCraft`.
  >
  > **Build & Tooling:**
  > - Gradle Wrapper upgraded from `9.0.0` to `9.1.0`.
  > - Adds the `spraypaintkt.processor` KSP dependency to the `commonMain` source set.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/9d38faaee943ee243597ef2a51a72b85758d86ca"><code>9d38faa</code></a> 🎨 Update placeholder URL for platform logos</summary>

  > Changes the placeholder image URL in the `PlatformImages` composable from "https://placehold.net/64x64.png" to "https://placehold.net/default.png".

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/8f1e305dd6e3196fe9e4958b252dc8b687f0fd0c"><code>8f1e305</code></a> <b>deps:</b> 🪵 Add SLF4J logging for Android</summary>

  > Adds the SLF4J API (`org.slf4j:slf4j-api`) and its Android implementation (`uk.uuid.slf4j:slf4j-android`) as dependencies for the `androidMain` source set. This provides a logging framework for the Android application.

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/190ad6924b241e22fa3530e97ffb6ad6ea3db34a"><code>190ad69</code></a> <b>deps:</b> ⬆️ Update mp-stools and spraypaintkt dependencies</summary>

  > Updates the versions of two dependencies:
  > - `mp_stools` is upgraded from `1.6.2` to `1.6.3`.
  > - `spraypaintkt` is updated from `2.3.0` to a snapshot version (`247280e-SNAPSHOT`).

  </details>
- <details><summary><a href="https://github.com/gamerlogue/app/commit/16372d9eb9254aaa49d8da30282fc97d49d6dcac"><code>16372d9</code></a> <b>logging:</b> 🪵 Integrate Kermit for logging</summary>

  > Integrates the Kermit logging library across the application for more structured and configurable logging.
  >
  > This includes:
  > - Setting the minimum log severity to `Verbose` when running in the `LOCAL` environment.
  > - Routing the Ktor `HttpClient`'s logging output through Kermit.
  > - Adding various log statements to track application lifecycle events, such as AuthState changes.

  </details>

