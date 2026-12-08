package dev.liquid.messages

import androidx.compose.runtime.staticCompositionLocalOf
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/*
 * MessagesData — the ONE place the screens get their data from (user 2026-12-08: "all the data
 * points need to have input places ... pictures, dates, messages ... places to plug in real data").
 *
 * The screens never hold contact names, previews, times, photos or message text themselves. They
 * read a [MessagesSource] from [LocalMessagesSource]. Today that is [DemoMessages] (the sample
 * data that used to be written into MainActivity). To use real data, write a class that implements
 * [MessagesSource] (SMS/RCS provider, a server, a database...) and provide it at the top:
 *
 *     CompositionLocalProvider(LocalMessagesSource provides MyRealSource) { MessagesApp() }
 *
 * Plug points:
 *  - conversations: inbox rows + pinned contacts (name, last message, time, photo, unread, folder).
 *  - thread(id): the messages inside one conversation, oldest first (text in/out, polls, day labels).
 *  - send(id, body): called when the user sends text or a photo ("img:<path>").
 *  - setMuted / setBlocked: Hide Alerts and Block from the row menu, swipe and contact page; the
 *    starting state comes from Conversation.muted / .blocked.
 *  - call(id, video): Call / Video call buttons; return true to place the call yourself.
 *  - Receiving: emit the new message in thread(id) (TextIn) and update that conversation's preview,
 *    lastMessageAt and unread in [conversations]; the open chat and the inbox redraw by themselves.
 *  - Message body formats (TextIn.body / TextOut.body / send()), sent or received:
 *      plain text (emoji included; a few emoji alone draw large with no bubble, like iOS)
 *      "img:<file path or content:// uri>"    photo
 *      "vid:<file path or content:// / https:// uri>"  video (first frame + play button, full-screen player)
 *      "voice:<file path or uri>"             voice message (play/pause, waveform, time left)
 *  - Pictures: Conversation.avatar / ThreadItem.TextIn.avatar accept an emoji, "" (grey silhouette)
 *    or "photo:<file path or content:// uri>" for a real contact photo.
 *  - Dates: every row/message carries epoch millis; the screens format them iOS-style
 *    ([formatListTime]).
 *
 * Known gap: messages the user types are still echoed by the conversation screen's own local list
 * (it drives the send animation). A real source should therefore not return those same outgoing
 * messages from thread() until that list is moved into the source.
 */

/** One conversation (inbox row or pinned contact). [name] is also its id today. */
internal data class Conversation(
    val name: String,
    /** Last message text shown under the name. */
    val preview: String,
    /** When the last message arrived, epoch millis. Shown via [formatListTime]. */
    val lastMessageAt: Long,
    /** Emoji, "" for the silhouette, or "photo:<path or content:// uri>" for a real picture. */
    val avatar: String,
    val unread: Boolean = false,
    /** "Messages", "Unknown Senders" or "Spam" (inbox filter menu). */
    val folder: String = "Messages",
    /** Shown in the pinned row at the top of the inbox. */
    val pinned: Boolean = false,
    /** Hide Alerts is on (bell-slash in the row). Changed by the user -> [MessagesSource.setMuted]. */
    val muted: Boolean = false,
    /** Blocked: sending is refused. Changed by the user -> [MessagesSource.setBlocked]. */
    val blocked: Boolean = false,
    /** Phone number or email used for calls; null = take digits from [name]. */
    val address: String? = null,
) {
    /** Inbox row time text: "8:43 PM", "Yesterday", "Tuesday" or a short date. */
    val time: String get() = formatListTime(lastMessageAt)
}

/** One entry in a conversation, oldest first. [key] must be stable (reactions/deletes use it). */
internal sealed interface ThreadItem {
    val key: String

    data class TextIn(
        override val key: String,
        /** Sender label above the bubble ("" = none, e.g. a second bubble from the same person). */
        val sender: String,
        /** Same format as [Conversation.avatar]. */
        val avatar: String,
        /** Message body: text, "img:", "vid:" or "voice:" (see the format list at the top). */
        val body: String,
        val sentAt: Long,
        /** Last bubble of a group draws the tail. */
        val tail: Boolean = true,
    ) : ThreadItem

    data class TextOut(override val key: String, val body: String, val sentAt: Long) : ThreadItem

    data class Poll(override val key: String, val choices: List<String>) : ThreadItem

    /** Centred grey date line ("Today", "Yesterday", "Mon, Dec 1"). */
    data class DayLabel(override val key: String, val text: String) : ThreadItem
}

/** The data plug. Implement this to feed the screens real data. */
internal interface MessagesSource {
    val conversations: StateFlow<List<Conversation>>

    /** Messages of conversation [id] (= [Conversation.name]), oldest first. */
    fun thread(id: String): StateFlow<List<ThreadItem>>

    /** The user sent [body] (text, or "img:<path>" for a photo) to conversation [id]. */
    fun send(id: String, body: String) {}

    /** The user turned Hide Alerts on/off for [id]. A real source stops notifying for it. */
    fun setMuted(id: String, muted: Boolean) {}

    /** The user blocked/unblocked [id]. A real source should stop delivering its messages and calls. */
    fun setBlocked(id: String, blocked: Boolean) {}

    /**
     * Call or video-call [id] (contact page buttons). Return true if the source placed the call itself.
     * false = the app falls back: voice opens the phone dialer, video shows "not available".
     */
    fun call(id: String, video: Boolean): Boolean = false
}

internal val LocalMessagesSource = staticCompositionLocalOf<MessagesSource> { DemoMessages }

/** iOS list time: time of day if today, "Yesterday", weekday within a week, else a short date. */
internal fun formatListTime(millis: Long, now: Long = System.currentTimeMillis()): String {
    val zone = ZoneId.systemDefault()
    val day = Instant.ofEpochMilli(millis).atZone(zone)
    val days = ChronoUnit.DAYS.between(day.toLocalDate(), Instant.ofEpochMilli(now).atZone(zone).toLocalDate())
    return when {
        days <= 0L -> day.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault()))
        days == 1L -> "Yesterday"
        days < 7L -> day.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()))
        else -> day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(Locale.getDefault()))
    }
}

/** The sample data (moved here unchanged from MainActivity). Local only: send() does nothing. */
internal object DemoMessages : MessagesSource {
    private fun today(h: Int, m: Int, daysAgo: Long = 0) =
        LocalDate.now().minusDays(daysAgo).atTime(LocalTime.of(h, m))
            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val pollChoices = listOf("July 26–30", "August 15–19", "Early September", "Maybe next year")

    override val conversations: StateFlow<List<Conversation>> =
        MutableStateFlow(
            listOf(
                Conversation(
                    "+1 (415) 555-0122",
                    "Your table at Curry Spices is ready!",
                    today(20, 43),
                    "",
                    true,
                    folder = "Unknown Senders",
                ),
                Conversation(
                    "Maybe: Elena Lanot",
                    "Great connecting with you today. Will follow up with a recap and next steps for us in an email.",
                    today(19, 8),
                    "👩🏽",
                    true,
                    folder = "Unknown Senders",
                ),
                Conversation(
                    "+1 (206) 555-0180",
                    "Hello, I’m Sarah from Wuuf. We have an opportunity for you to earn cash from home.",
                    today(18, 39),
                    "",
                    true,
                    folder = "Spam",
                ),
                Conversation(
                    "Sophie Sun",
                    "Just got off the train. Gonna walk over to the restaurant now!",
                    today(18, 12),
                    "👩🏼",
                    true,
                ),
                Conversation(
                    "266278",
                    "Your code is 403592. Do not share this code. It will expire in five minutes.",
                    today(17, 8),
                    "",
                ),
                Conversation(
                    "+1 (866) 555-0197",
                    "Final reminder: You have an unpaid toll bill and are soon to face penalties.",
                    today(17, 3),
                    "",
                    true,
                    folder = "Spam",
                ),
                Conversation("Paitoon Srichaisawat", "See you there!", today(16, 48), "👨🏻"),
                Conversation("Lucky 7", "Let a Type A take the wheel", today(16, 32), "🍇", true),
                Conversation("Dad", "Sounds good! See you Sunday.", today(12, 0, 1), "👨🏻‍🦳", pinned = true),
                Conversation("#1 Niece 💗", "Can’t wait to see you!", today(12, 0, 1), "👩🏽", pinned = true),
                Conversation("Aga", "That was so much fun 😂", today(12, 0, 1), "👩🏻‍🦰", pinned = true),
            )
        ).asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val threads = mutableMapOf<String, StateFlow<List<ThreadItem>>>()

    override fun thread(id: String): StateFlow<List<ThreadItem>> =
        threads.getOrPut(id) {
            conversations.map { all -> demoThread(id, all.find { it.name == id }) }
                .stateIn(scope, SharingStarted.Eagerly, demoThread(id, conversations.value.find { it.name == id }))
        }

    private fun demoThread(id: String, c: Conversation?): List<ThreadItem> {
        fun inn(sender: String, avatar: String, body: String, tail: Boolean = true) =
            ThreadItem.TextIn("f:$body", sender, avatar, body, c?.lastMessageAt ?: 0L, tail)
        return if (id == "Lucky 7")
            listOf(
                inn("Daria Davidson", "👩🏼‍🦰", "I think the third weekend of August works"),
                inn("Naomi Yamamoto", "👩🏻", "Hold up, gotta look at the cal"),
                inn("Margot Konig", "👩🏼", "I’m free between the hours of 8am and 3pm on August 17th", tail = false),
                inn("", "👩🏼", "Been a busy year for me"),
                inn("Shuhei Aoyama", "👨🏻", "I don’t even know what day it is"),
                ThreadItem.TextOut("f:Let a Type A take the wheel", "Let a Type A take the wheel", c?.lastMessageAt ?: 0L),
                ThreadItem.Poll("poll", pollChoices),
            )
        else
            listOf(
                ThreadItem.DayLabel("today", "Today"),
                inn(id, c?.avatar.orEmpty(), c?.preview ?: "This is the start of your demo conversation."),
            )
    }
}
