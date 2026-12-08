# Liquid Messages

An Android app that looks and moves like iOS 26 Messages: inbox, pinned contacts, chats,
send animation, long-press menus, contact page and Liquid Glass bars and buttons.

- Kotlin + Jetpack Compose, Android 13+ (minSdk 33), JDK 17, Android SDK 36.
- Glass effect: Kyant Backdrop 1.0.6.
- Build: `./gradlew :app:assembleDebug`.
- Every push to `main` is built by GitHub Actions; the APK is on the [latest release](../../releases/tag/latest).

The app ships with **sample data only**. It sends no SMS/RCS/iMessage and reads no contacts.
All data comes through one plug point, described below, so real data can be connected
without touching the screens.

## Plugging in real data

Every name, preview, time, photo and message the screens show comes from a
`MessagesSource` (file `app/src/main/java/dev/liquid/messages/MessagesData.kt`).
The app uses `DemoMessages` (the sample data) unless you provide your own.

### 1. Implement `MessagesSource`

```kotlin
internal object MySource : MessagesSource {
    // Inbox rows + pinned contacts. Emit a new list whenever anything changes.
    override val conversations: StateFlow<List<Conversation>> = ...

    // Messages of one conversation (id = Conversation.name), OLDEST first.
    override fun thread(id: String): StateFlow<List<ThreadItem>> = ...

    // Optional hooks (all have do-nothing defaults):
    override fun send(id: String, body: String) { /* deliver it */ }
    override fun setMuted(id: String, muted: Boolean) { /* Hide Alerts on/off */ }
    override fun setBlocked(id: String, blocked: Boolean) { /* block/unblock */ }
    override fun call(id: String, video: Boolean): Boolean = false // true = you placed the call
}
```

The types are `internal`, so the class must live in the `app` module.

### 2. Provide it

In `MainActivity.setContent`, wrap the app:

```kotlin
CompositionLocalProvider(LocalMessagesSource provides MySource) {
    GlassTuningProvider { MessagesApp() }
}
```

### What each field means

**`Conversation`** (one inbox row or pinned contact)

| field | meaning |
|---|---|
| `name` | display name, also the conversation id |
| `preview` | last message text under the name |
| `lastMessageAt` | epoch millis; shown iOS-style ("8:43 PM", "Yesterday", "Tuesday", short date) |
| `avatar` | an emoji, `""` for the grey silhouette, or `"photo:<file path or content:// uri>"` for a real picture |
| `unread` | blue dot |
| `folder` | `"Messages"`, `"Unknown Senders"` or `"Spam"` (filter menu) |
| `pinned` | shown as a big circle at the top of the inbox |
| `muted`, `blocked` | starting state of Hide Alerts / Block |
| `address` | phone number or email used by the Call button (null = digits from `name`) |

**`ThreadItem`** (one entry in a chat, oldest first; `key` must be stable)

| type | shows |
|---|---|
| `TextIn(key, sender, avatar, body, sentAt, tail)` | grey incoming bubble; `sender` label above it ("" = none) |
| `TextOut(key, body, sentAt)` | blue outgoing bubble |
| `Poll(key, choices)` | poll card |
| `DayLabel(key, text)` | centred grey date line |

**Message bodies** (`TextIn.body`, `TextOut.body`, `send()`), sent or received:

| body | shows |
|---|---|
| plain text | bubble; a message of only a few emoji draws large with no bubble |
| `img:<file path or content:// uri>` | photo |
| `vid:<file path or content:// / https:// uri>` | video tile with play button, full-screen player |
| `voice:<file path or uri>` | voice message: play/pause, waveform, time left |

### Receiving a message

Add a `TextIn` to that conversation's `thread(id)` flow and update its `preview`,
`lastMessageAt` and `unread` in `conversations`. The open chat and the inbox redraw by themselves.

### Known gap

Messages the user types are still kept in the chat screen's own list, because that list
drives the send animation. `send()` is called for each one. Until that list moves into the
source, a real source should not also return those same outgoing messages from `thread()`,
or they will show twice.

## History

Every build is listed in `CHANGELOG.md`.
