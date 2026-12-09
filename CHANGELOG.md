# Changelog

## 2026-12-09 UTC — No large "Messages" title when pinned chats show (c016df5d)

- User: the real iPhone recording has no large Messages header. With the pinned row on screen the inbox now shows only the small centred "Messages" title (always visible); the large title stays only when there are no pinned chats (search, Unread, other folders), matching the earlier simulator captures.

## 2026-12-08 UTC — GitHub auto-build (.github/workflows/build-apk.yml)

- Builds the debug APK on every push to main, every pull request and on demand; uploads it as a run artifact and, on main, to the "latest" release. Signs with the fixed project debug key restored from the repo secret LIQUID_MESSAGES_DEBUG_KEYSTORE_B64 (app/build.gradle.kts reads LIQUID_MESSAGES_DEBUG_KEYSTORE_FILE), so GitHub builds install over local ones (SHA-256 EE:B7:99:52...).

## 2026-12-08 UTC — README: how to plug in real data

- README rewritten (old one described the first demo): build info, MessagesSource plug point with example, Conversation/ThreadItem field tables, message body formats (text, img:, vid:, voice:), receiving, known gap.

## 2026-12-08 20:41 UTC — Merged Codex internal fixes (session 01a255df, branch codex/liquid-messages-internal-fixes-20261208 c095651) (b85bc8ee)

- From Codex (no visible-UI changes intended): stable IDs for sent messages (reactions/deletes/send animation keep working after the 50-message limit trims old ones), Forward keeps transcript order, camera/photo-picker results go to the chat they were opened from, unique photo file names + cleanup of failed/cancelled imports, new recipients get a real inbox row. New files LocalMessageCodec.kt, LocalMessageState.kt, PhotoImport.kt, androidTest LocalInternalsTest/LocalMessageCodecTest.
- Merge by Claude: Codex branched from the ~14:17 source, so 4 conflicts resolved by hand: kept the data-source thread rendering and source.send(); Codex's stable-ID appendSent/commitSent; the source's conversation list renamed sourceConversations (Codex's allConversations = source rows + new recipients); new-recipient time stored as a timestamp; Forward now orders by the data-source thread keys.
- assembleDebug + compileDebugAndroidTestKotlin pass. Not run on a device; instrumented tests not run.

## 2026-12-08 UTC — Block / Hide Alerts / Call / Video call plug points (f905c8e1)

- Conversation gains muted, blocked, address. The screens start Hide Alerts and Block from those, and every toggle (row menu, swipe, contact page, Block dialog) now calls source.setMuted / source.setBlocked.
- Call and Video call buttons ask source.call(id, video) first; if the source does not place the call, voice falls back to the phone dialer (using Conversation.address when set) and video shows the not-available note as before.
- Compile-only; not tested on a phone.

## 2026-12-08 UTC — Received/sent photos, videos, voice messages and big emoji (c33a2f43)

- Message bodies from the data source (and sends) now support, in both directions: text, "img:" photo (file path or content:// uri), "vid:" video (first-frame tile + play button, full-screen VideoView player), "voice:" voice message (iOS-style bubble: play/pause, 26-bar waveform, time left; MediaPlayer prepared async). Emoji-only messages draw large for received messages too (was sent only).
- Receiving documented in MessagesData.kt: emit TextIn in thread(id) + update the conversation in conversations.
- Copy on a video/voice bubble shows a note instead of copying the raw body. Waveform bars are a fixed pattern, not the real audio shape.
- Compile-only; nothing here played on a device yet. The demo data has no video/voice messages, so these only appear once a real source sends them.

## 2026-12-08 UTC — Data plug-in points for real data (4eaad3c9)

- New `MessagesData.kt`: `MessagesSource` interface (conversations flow, thread(id) flow, send(id, body)), `LocalMessagesSource`, and `DemoMessages` holding the sample data that used to be written into MainActivity (inbox, pinned, Lucky 7 group chat + poll, "Today" line).
- Screens now read everything from the source: inbox rows, pinned circles, chat bubbles, poll, date line. Times are real timestamps formatted iOS-style (time today / Yesterday / weekday / short date). Contact pictures accept `photo:<path or content:// uri>` (loaded off the main thread, silhouette while loading). Sends call `source.send()`.
- Known gap: the chat screen still keeps its own list of just-typed messages (drives the send animation); a real source must not echo those back until that list moves into the source.
- Compile-only; not run on a phone yet. Screens should look the same as 1ef0f65e.

## 2026-12-08 UTC — Pushed to GitHub (private)

- https://github.com/IvanChanPing/liquid-messages main = 3767dde, one snapshot commit of the source at build 1ef0f65e (21 files; no APKs, build folders or keys). Author IvanChanPing (no-reply email), no Claude trailer. Pushed from export copy /tmp/lm-export because the project sits inside the shared parent repo.

## 2026-12-08 UTC — Large "Messages" title scrolls with the list, no early fade (1ef0f65e)

- User: the text that disappeared too quick was the "Messages" header. Removed its scroll fade so it moves up with the list like a row. Reverted ae4fff69's inbox wash change (back to 90 dp).

## 2026-12-08 16:41 UTC — Inbox rows stay readable longer under the top bar (ae4fff69)

- User rec 09:25: message text faded out too early when scrolling the inbox. The inbox top white wash now ends at 70 dp (just past the 64 dp top bar) instead of 90 dp. Chat screen unchanged (116 dp).
- Served liquid-messages-ae4fff69.apk (served sha matches).

## 2026-11-29 22:19 UTC — Private GitHub repository created

- Parent created https://github.com/IvanChanPing/liquid-messages and checked visibility PRIVATE and isEmpty true. Source has NOT been pushed.
- Local project remains untracked under the shared parent git repository; no local git setup, commit or push changed. Future source publication must be project-only, never the shared parent repository.
- Preserve approved saved phone Controls and installed 739af88/three UI test evidence. Bookkeeping only; no source, APK, settings, build, test, cleanup, finalization or root memory/index changes.

## 2026-11-29 22:13 UTC — Live glass tuning compiled, installed and approved

- Parent reports app/androidTest build successful in 2m9s, both signatures passed, canonical project-root APKs retained and installed base hashes matched. App SHA256 `739af88bb7a3cce84cb6b6277774e33dce6f7f80284425ff2dff56560d25511d`; test SHA256 `17ec1106ab0e2893906f1ef8a69e0540f21de42fa64b5df55feed77c4064ffe3`. No source edits this compile turn.
- Published liquid-messages-739af88bb7a3.apk ; HTTP 200, 43,969,193 exact matching downloaded bytes. Logs/receipt: `.gradle/compile-live-tuning.log`, `.gradle/publication-live-tuning.json`, `.gradle/live-install-app.txt`, `.gradle/live-install-test.txt`, `.gradle/live-installed-hashes.txt`.
- Three real phone UI tests passed in 6.593s: startup/conversation, independent glass settings across Activity recreation, and filter selection/return. Log `.gradle/live-tuning-instrumentation.txt`. Actual inbox/settings screenshots viewed; process-death persistence and exhaustive bubble/keyboard visuals were not tested.
- Removed only two transferred phone installers after matching installs/tests; absence confirmed and canonical root APKs retained. User approves their saved Controls: Refraction 19.75dp, Band 19.39dp, Blur 4.61dp, White Tint 0.57, and may edit them later. Preserve these saved phone values; they are not APK/reset defaults. No further tuning requested; literal button-to-menu morph remains parked.
- Bookkeeping only; no finalization, commit, push, binary tracking, root memory/index or Claude-owned writes.

## 2026-11-29 22:05 UTC — Live Liquid Glass settings source-only

- Add Message filters → Liquid Glass with independent Controls/Menu profiles, 13 tunables, numeric inputs/sliders, real shared glass/avatar/text scroll preview and per-profile reset. Persist through application-scoped DataStore 1.1.1 with IO/conflated writes and loading/Saved/error/Retry states.
- Connect existing glass and control shadows to live values; retain milder defaults and exact downward bubble shape. Avatar surface shading remains canceled; button-to-menu morph remains deferred.
- Parent reports Kotlin parser/formatter/dry-run and static wiring/diff checks passed. Corrected bubble-comparison helper passed without source changes. Added profile-switch/recreation/reset UI test is NOT RUN; Android compile/typecheck and actual UI/persistence tests remain pending under compile_allowed:false.

## 2026-11-29 21:50 UTC — Milder glass/downward tails source-only; preceding APK installed and cleaned

- Reduce shared-control glass to 10dp band/14dp amount/3dp blur and menu to 12dp band/18dp amount/6dp blur; disable depth and chromatic boosts while preserving original rim/shadow/header capture. User rejected the preceding APK's excessive warping/rainbow fringes.
- Replace sideways bubble flare with compact downward curved tails and shared 6dp bottom reservation; retain full body width, clamped 22dp corners, RTL mirroring and tailless groups. Both text owners use symmetric padding and 44dp minimum width without fixed height. Geometry follows the user reference; no exact Apple constants claimed.
- Parent reports formatter/parser, eight source assertions and bounded diff review passed for MainActivity.kt `e74dcf35` and MessageAppearance.kt `7d2fa1b7`. Latest correction is uncompiled, uninstalled and visually untested; explicit compile authorization is required before build/install and real visual/regression checks.
- Preceding app `1a1d49bbe854` installed with matching base hash; real instrumentation passed 2/2 tests in 4.079s. After hash confirmation and tests, exactly five enumerated/hash-confirmed transferred installer APKs were removed from phone `~/.cache/liquid-messages`, with absence confirmed; canonical project APK retained. Log `.gradle/phone-refraction-instrumentation.txt`.
- Morph remains deferred until current visuals are resolved; avatar surface shading remains canceled. No new APK, finalization, commit, push or root memory write.

## 2026-11-29 21:40 UTC — Optics/header APK compiled and published

- Parent reports current MainActivity.kt `918f5dac` compiled successfully in 52s; both app and androidTest canonical project-root APK signatures passed. No source edit this compile turn; canceled avatar shading omitted.
- Current app SHA256 `1a1d49bbe854c370f639d6b1b3460d9efbf91db4d01afe413019337f10d19464`; test SHA256 `fb1661d3d756a5e8eb60e182275e377e1003cc39d889ac167963e5e01b611549`. AAPT confirms dev.liquid.messages code 1/version 0.1, minSdk 33, targetSdk 36.
- Published liquid-messages-1a1d49bbe854.apk ; HTTP 200, 43,968,550 downloaded bytes, exact byte/hash match; receipt `.gradle/publication-refraction.json`.
- No morph added; assess after visual validation. No finalization, commit, push, root memory write or binary tracking.

## 2026-11-29 21:35 UTC — Source-only underlying-image refraction and header overlap

- Preserve original Kyant rim highlight and Muted search styling. Widen shared-control lens height to half the minimum dimension while retaining prior lens amounts, blur/tint, depth/chromatic effects and full-shape shadows.
- Draw the name pill in front of the avatar's lower overlap and supply its glass with combined transcript/avatar capture; keep avatar capture independent of the consumer.
- Parent reports formatter/parser, static assertions and bounded diff review passed for MainActivity.kt SHA256 `918f5dacfd29cd05b18a85cdd9d65855b9ed9454779f4a6d112b5ba629f52d00`. Latest source remains uncompiled, uninstalled and visually untested under the closed compile gate; installed `6a635611` and 2/2 UI passes cover the preceding version.
- Next: explicitly authorized rebuild/install, actual foreground app visual/keyboard checks and both regressions, then assess literal button-to-menu morph. No new APK, finalization, commit, push or root memory write.

## 2026-11-29 21:29 UTC — Stronger refraction source; preceding menu build installed

- Increase existing Kyant lens strength for shared controls to 12/24dp and menu to 18/32dp; enable chromatic aberration, reduce blur/tint, preserve native shadow/backdrop alpha and cap lens dimensions safely. MainActivity.kt only; formatter/parser, static assertions and exact diff review passed. Latest optics remain uncompiled, uninstalled and visually untested under the closed compile gate.
- Parent reports OK (2 tests): actual launch/search/open/back and menu/Recently Deleted/return to Messages actions passed. Installed base.apk hash matches. Captures named current-inbox show Codex, so they do not establish Liquid Messages pixels. Stronger refraction requires a newly authorized build/install, both regressions and actual foreground app visual inspection.
- No finalization, commit, push or root memory write in this bookkeeping step. Earlier untested build entries below remain historical; latest source is distinct from installed/published APK.

## 2026-11-29 21:24 UTC — Source-only inbox filter menu

- Add the reference six-row frosted inbox menu with selected checkmarks, line icons, dividers, outside/Back dismissal and scroll support. Reuse the existing glass/native shadow and retain overlay exit through interrupted entrance with the transition idle gate.
- Add saveable category filtering over explicitly tagged local demo fixtures; Recently Deleted is empty and Manage Filtering is a placeholder. Add activity regression source for menu selection and returning to Messages; preserve the earlier startup regression.
- Parent reports Kotlin formatter/parser, bounded diff review and static checks passed. Android typecheck, regression execution and actual device pixels/interactions remain INCOMPLETE under the compile gate. No new APK, finalization, commit or push.

## 2026-11-29 21:18 UTC — Source-only glass and conversation corrections

- Refine full-shape native shadows and translucent glass compositing, avatar/name overlap, progressive edge blur, curved grouped bubble tails, compose icon, and newest-first transcript/composer clearance. Add MessageAppearance.kt and update owner documentation.
- Correct the Lucky7 regression selector to exclude the editable search field; retain preceding Material3 1.3.0 crash repair. The earlier phone regression reached launch/search but failed on the ambiguous selector.
- Parent reports all three Kotlin files formatted/parser checked, 11 static assertions and XML parsing passed, and final shadow diff reviewed. Latest Android compile/typecheck, rebuilt regression and rendered/device verification remain INCOMPLETE under the compile gate. Prior phone captures show the preceding installed app only.

## 2026-11-29 20:25 UTC — Build 0.1 compiled, signed and delivered

- Correct the single Kotlin String length invocation to its length property; both native screens and 320ms transitions compile.
- Gradle assembleDebug succeeded in 6m35s (35 tasks); apksigner v2 verified one signer. Package dev.liquid.messages, version 0.1/code 1, minSdk 33, targetSdk 36.
- Canonical liquid-messages-debug.apk: 26,489,094 bytes; SHA256 db6715155c6ece007ce330f44877f420e4ef510932b375401ba2c22ac894a150.
- Download: liquid-messages-db6715155c6e.apk — HTTPS 200, downloaded bytes and SHA256 match the built APK.
- No Android device was attached; installation, runtime and UI click/visual paths remain untested. This entry supersedes earlier pending compile/delivery status.
- Finalization remains deferred because its helper requires unauthorized root-filesystem writes. No manual commit, tracking of the APK exceeding 1MB, or push.

## 2026-11-29 20:11 UTC — Source-only messaging screens and navigation

- Implement both requested screens, local placeholder interactions, Kyant Backdrop 1.0.6 glass, and 320ms forward/reverse tween navigation.
- Kotlin parser/formatter and XML/static checks passed in parent commands b626c1, 967696 and 373e4b. Android compilation and real UI testing remain pending; no APK was built.
- Finalization blocked: supported hk-finalize launcher hardcodes root-filesystem state and log writes without a supported storage override. No commit or push was performed.

## 2026-12-08 13:03 — build 963add75: send animation rebuilt from a real iPhone recording
- Reference: real iOS 26 screen recording (YouTube C1FiQxDyAbU, 46.2-46.9 s, 30 fps), measured frame by frame.
- The sent bubble now starts exactly at the text field, BEHIND the composer glass (drawn in the transcript backdrop layer); the glass shows it cyan while it is under the field (SendGlassCyan colour filter, only during a send), and it turns true blue as it rises out of the field's top edge.
- Removed the 180 ms blue tint phase and the placeholder fade-in: the "Message" placeholder shows at once, as on iOS.
- Timing fitted to the recording: rise (0.4,0,0.3,1) over 433 ms, narrowing (0.2,0.05,0.5,0.9) over the first 167 ms, older rows slide up at once (0.15,0.35,0.4,1) over 250 ms. No overshoot.
- File: app/src/main/java/dev/liquid/messages/MainActivity.kt. Status: compiles; not yet seen on a device.

## 2026-12-08 13:15 — build d11591e2: keyboard Return key adds a new line
- Message fields now use ImeAction.Default, so the keyboard shows Return (new line) instead of a send key, like iOS Messages; sending is the blue arrow only. File: MainActivity.kt (Input). Status: compiles; not yet seen on a device.

## 2026-12-08 13:20 — build 3379be2f: keyboard jump fixed + send bounce
- Bug (user rec 09:10, introduced by the send slide in e6b689d6): opening/closing the keyboard made the messages jump up under the header and slide back. Cause: animateItem placementSpec animates every position change (official docs), incl. the keyboard resizing the list. Fix: the row slide is only active while a send is in flight.
- Send bubble bounce measured on the iPhone recording: overshoots ~3.3% at ~450 ms, settles by ~770 ms; rows do not bounce. Rise curve now (0.35,0.1,0,1.275) over 735 ms.
- Status: compiles; not yet seen on a device.

## 2026-12-08 13:30 — build 8d69e0e9: older messages overshoot again on send
- User: earlier builds pushed the older bubbles up a little extra before settling. Restored that slide exactly: (0.55,1.25,0.5,1.05) over 467 ms (from builds a9254b22/5e5cc2b9). Still only active during a send, so the keyboard does not trigger it.
- Status: compiles; not yet seen on a device.
