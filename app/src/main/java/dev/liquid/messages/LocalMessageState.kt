package dev.liquid.messages

/**
 * Purpose: retain a sent bubble's identity when the oldest of 50 local messages is evicted.
 * Invocation: every local send, reaction, selection, deletion, forwarding and morph target.
 * Contract: IDs increase within a thread; array positions never identify a message. Legacy
 * messages keep their former index as their initial ID. This is session data, not a transport.
 * Visual: existing bubble content and motion specifications are unchanged.
 * Verification: LocalInternalsTest exercises pruning, duplicate text and forwarding order on JVM.
 */
internal data class LocalMessage(val id: Long, val text: String) {
    val key: String get() = "s$id"
}

/**
 * Purpose: enforce the existing history limit without recycling keys.
 * Invocation: appendLocalMessageJson, shared by every send entry point.
 * Contract: input is not mutated; the newly allocated ID survives trimming.
 * Verification: host regression sends beyond 50 and checks surviving IDs and duplicate bodies.
 */
internal fun appendLocalMessage(messages: List<LocalMessage>, text: String): List<LocalMessage> {
    val nextId = Math.addExact(messages.maxOfOrNull { it.id } ?: -1L, 1L)
    return (messages + LocalMessage(nextId, text)).takeLast(50)
}

/**
 * Purpose: prevent stable IDs from growing the existing measured-bubble bounds map indefinitely.
 * Invocation: the transcript's existing keyed scroll effect after a committed history change.
 * Contract: prune only local-send keys absent from the authoritative retained history; preserve
 * fixture keys and every live send target. Runs on the composition dispatcher, with no IO or
 * observable state writes. This is disposable geometry, not message or attachment deletion.
 * Visual: leaves current bounds and animation geometry intact.
 * Verification: JVM regression checks a long send sequence, live targets and fixture preservation.
 */
internal fun <T> pruneMessageBounds(bounds: MutableMap<String, T>, messages: List<LocalMessage>) {
    val retained = messages.mapTo(mutableSetOf()) { it.key }
    bounds.keys.retainAll { !it.startsWith("s") || it in retained }
}

/**
 * Purpose: one ordered source for existing fixture rendering and chronological forwarding.
 * Invocation: transcript fixture rows and Forward selected.
 * Contract: entries below are newest-first, matching the existing reverse-layout transcript.
 * Visual: names, emoji, text, outgoing direction and grouped tails retain their exact values.
 * Verification: host tests check fixture order; source preservation compares presentation code.
 */
internal data class FixtureMessage(
    val name: String,
    val avatar: String,
    val text: String,
    val outgoing: Boolean = false,
    val tail: Boolean = true,
) {
    val key: String get() = "f:$text"
}

internal fun threadFixtureMessages(
    route: String,
    preview: String?,
    avatar: String,
): List<FixtureMessage> =
    if (route == "Lucky 7")
        listOf(
            FixtureMessage("", "", "Let a Type A take the wheel", outgoing = true),
            FixtureMessage("Shuhei Aoyama", "👨🏻", "I don’t even know what day it is"),
            FixtureMessage("", "👩🏼", "Been a busy year for me"),
            FixtureMessage("Margot Konig", "👩🏼", "I’m free between the hours of 8am and 3pm on August 17th", tail = false),
            FixtureMessage("Naomi Yamamoto", "👩🏻", "Hold up, gotta look at the cal"),
            FixtureMessage("Daria Davidson", "👩🏼‍🦰", "I think the third weekend of August works"),
        )
    else listOf(FixtureMessage(route, avatar, preview ?: "This is the start of your demo conversation."))

/**
 * Purpose: forward selected messages in transcript order rather than JSONObject iteration order.
 * Invocation: Forward confirmation before navigation clears selection.
 * Contract: fixtures are oldest-first, then local sends; evicted keys are not forwarded.
 * Verification: host test supplies deliberately reversed selection insertion order.
 */
internal fun orderedForwardKeys(
    fixtures: List<FixtureMessage>,
    messages: List<LocalMessage>,
    selected: Set<String>,
): List<String> =
    (fixtures.asReversed().map { it.key } + messages.map { it.key }).filter { it in selected }
