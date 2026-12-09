package dev.liquid.messages

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.os.Bundle
import android.widget.VideoView
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorFilter
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF151518)
private val Muted = Color(0xFF929297)
private val Blue = Color(0xFF009DFF)
private val Orange = Color(0xFFFFBD62)
private val Capsule = RoundedCornerShape(50)
// navigationSlide — 320ms keeps both full-screen layers alive for one readable push/pop.
private const val NavigationSlideMs = 320
private val NavigationEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
// contactCardMorph — pill grows into the full contact page (~430ms at 60fps, iOS capture run
// 47567466235) and shrinks back into the pill on Back (~300ms). Durations, start size, corners and
// stepped growth are live hooks in Liquid Glass settings (GlassSetting.Contact*).
// iosOpenTiming (60 fps photo run, from first motion): card stays small to ~200 ms, ~75% at 234 ms, full by 300 ms
// -> slow-start ease-in-out, not the old front-loaded ease-out.
// closeShrink — close only: over the last 25% of progress the contact card keeps shrinking (width and height) down
// to nothing at the header photo instead of disappearing as a big rectangle (user 2026-12-07: "jarring when it vanish").
// rec 08:41 (user "jittery / first frame"): now applies to the OPEN too, so the card grows out of nothing at the
// header photo instead of popping in at 42% x 26%; smoothstep so the size speed has no kink at p = 0.25.
private fun closeShrink(@Suppress("UNUSED_PARAMETER") open: Boolean, p: Float) =
    (p / 0.25f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
// closeFade — close only: a very slight fade in the last 6% of progress, so the tiny card never pops.
private fun closeFade(open: Boolean, p: Float) = if (open) 1f else (p / 0.06f).coerceIn(0f, 1f)
// SendRiseEase — refit 2026-12-08 from the 60 fps screen.mov of run 47709765534 (send at ~451.6 s,
// phone at x 380..643 of the 1024x768 capture), ms after the tap:
//   position 64% @134, 82% @184, 94% @217, 100% @250, +3% overshoot @317-384, settled @467; size 0.77 -> 1.0 by 467.
// The sim recorder only refreshes every 2-4 frames, so its "field holds ~100 ms then the bubble is already 64% up" was a
// capture gap, not a real pause (user rec 07:23 of the hold-then-jump build: "Not smooth"). So everything runs on ONE
// clock from the tap: position, size and the older bubbles sliding up all use SendRiseEase over 467 ms. Fit error 0.0004.
// user 2026-12-08 "Use iOS easing": Apple's documented system default timing function (CAMediaTimingFunctionName.default,
// control points (0.25,0.1),(0.25,1.0)) for the card's move+shrink and the older bubbles' slide. No overshoot.
// SUPERSEDED 2026-12-08 by a real iPhone screen recording (YouTube C1FiQxDyAbU 46.2-46.9 s, 30 fps, no gaps):
// at the send frame the blue bubble (field-sized, with tail) is instantly BEHIND the Liquid Glass text field, which
// shows it as cyan; it narrows right-anchored and rises out of the field's top edge (true blue above the edge).
// Fitted on that recording: rise (0.4,0,0.3,1) over 433 ms; size (0.2,0.05,0.5,0.9) over the first 167 ms;
// older rows slide up at once, (0.15,0.35,0.4,1) over 250 ms. No tint phase, no placeholder fade, no overshoot.
// Bounce (same recording, measured to 900 ms): the new bubble overshoots ~3.3% past its slot at ~430-470 ms and
// settles back by ~770 ms; the older rows do NOT overshoot. Single overshoot curve (y2 > 1), fitted over 735 ms.
private val SendRiseEase = CubicBezierEasing(0.35f, 0.1f, 0f, 1.275f)
private const val SendRiseMs = 735
private val SendSizeEase = CubicBezierEasing(0.2f, 0.05f, 0.5f, 0.9f)
private const val SendSizeMs = 167
// Glass filter while a send is behind the field: maps bubble blue (35,148,245) to cyan, keeps white white.
// After the glass's 78% backdrop opacity + 18% white tint this lands near the measured (166,254,255).
private val SendGlassCyan = android.graphics.ColorMatrixColorFilter(
    floatArrayOf(
        0.35f, 0f, 0f, 0f, 165.75f,
        0f, 0f, 0f, 0f, 255f,
        0f, 0f, 0f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f,
    )
)
// Each send owns a fresh animation (rec 07:40: a shared Animatable left at 1 from the previous send).
private class SendMorph(val text: String, val from: Rect) {
    val move = Animatable(0f)
}
// Row slide runs ONLY while a send is in flight: animateItem otherwise animates every position change, incl. the
// keyboard resizing the list (user rec 09:10: rows jumped under the header, then slid back down, when the keyboard opened).
// user 2026-12-08: the older rows get pushed up a little extra, then settle back (the overshoot of builds a9254b22/5e5cc2b9).
private val SendSlide = tween<androidx.compose.ui.unit.IntOffset>(467, easing = CubicBezierEasing(0.55f, 1.25f, 0.5f, 1.05f))
private val ContactOpenEase = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
// user: "close hangs for a moment at the end" — no long ease-out tail; even in, even out.
private val ContactCloseEase = CubicBezierEasing(0.4f, 0f, 0.6f, 1f)
private val CardGray = Color(0xFFF2F2F7)
private val Red = Color(0xFFFF3B30)

// Conversation / demo inbox / pinned / poll data now live in MessagesData.kt (DemoMessages), read via LocalMessagesSource.

/**
 * Purpose: native two-screen messaging demo based on the supplied references. Invocation: launcher
 * → inbox → conversation; Back returns to the inbox. Contract: no SMS, network, contacts,
 * recording, or call permissions. Local demo only. Visual: white edge-to-edge canvas, circular
 * avatars, floating liquid-glass controls. Verification: source review only until a
 * compile-authorized device test is performed.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // maxRefreshRate — ask for the display's fastest mode at the current resolution (120 Hz on the
        // test phone) so the open/close animations run at the top rate instead of the 60/90 Hz default.
        display?.let { d ->
            val cur = d.mode
            d.supportedModes
                .filter { it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight }
                .maxByOrNull { it.refreshRate }
                ?.let { best -> window.attributes = window.attributes.apply { preferredDisplayModeId = best.modeId } }
        }
        setContent {
            MaterialTheme(
                colorScheme =
                    lightColorScheme(
                        primary = Blue,
                        background = Color.White,
                        surface = Color.White,
                        onSurface = Ink,
                    )
            ) {
                // iosPointDensity — lay the app out 402 units wide, like the iPhone 17 Pro captures, so every
                // iOS point value used as dp lands at the same proportion on this phone (it is 360dp wide at
                // the user's display size, which made everything ~12% too big). Font size follows the same unit.
                val metrics = LocalContext.current.resources.displayMetrics
                val iosDensity = minOf(metrics.widthPixels, metrics.heightPixels) / 402f
                CompositionLocalProvider(LocalDensity provides Density(iosDensity, 1f)) {
                    GlassTuningProvider { MessagesApp() }
                }
            }
        }
    }
}

/**
 * Purpose: own navigation, drafts, local sends and poll selection without a backend. Invocation:
 * all inbox, composer, poll and toolbar callbacks converge here. Contract: saveable JSON strings
 * survive activity recreation; drafts and sends are keyed by conversation. The list produces the
 * main backdrop; the header avatar has a separate capture combined only for its name pill. Glass
 * consumers are siblings of their captures; nothing captures its own glass. Local sends retain
 * stable IDs across the 50-message limit; reactions, selection and morph targets use those IDs.
 * Created conversations join the existing inbox/search/row-action sources for this session.
 * Camera/picker requests save their launch route separately and consume it once. Imported files
 * remain owned until append succeeds, with failed/cancelled imports cleaned up off main.
 * Visual: inbox pinned contacts/search; thread avatar header,
 * transcript, poll and composer. Navigation uses a 320ms eased horizontal push/pop with a
 * quarter-width inbox parallax and subtle fade. Each AnimatedContent route owns its backdrop and
 * transcript state until its exit completes; saveable data stays above the transition. Size
 * animation is disabled; all motion uses explicit tweens. No delayed navigation callbacks or
 * terminal-state timers are introduced. The transcript is newest-first with reverse layout so IME
 * resizing keeps its bottom anchored. Focus/new sends reset to item zero; measured composer height
 * reserves multiline clearance. The name pill overlaps the avatar's lower 8dp and draws in front,
 * refracting the captured avatar beneath it; a fading backdrop blur sits behind the header. The
 * top-right button opens an in-tree glass filter menu; folders and Unread filter the local
 * fixtures, and Manage Filtering explains the placeholder. Liquid Glass opens the in-app live
 * tuning panel without replacing inbox state. Opening a thread or selecting a menu row dismisses
 * the menu; filter changes reset list position. Verification: exercise search, unread filter, back,
 * local send, vote, rotation and rapid navigation reversal on device; source checks only so far.
 */
@Composable
private fun MessagesApp() {
    // dataSource — every name, preview, time, photo and message comes from here (MessagesData.kt); swap the
    // provided MessagesSource for real data. Inbox = normal rows, Pinned = the big circles at the top.
    val source = LocalMessagesSource.current
    val sourceConversations by source.conversations.collectAsState()
    val Inbox = sourceConversations.filter { !it.pinned }
    val Pinned = sourceConversations.filter { it.pinned }
    var destination by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf("") }
    // searchFocused — iOS 26 focused search (sim 005/007_A): list + top bar hidden, X replaces compose.
    var searchFocused by remember { mutableStateOf(false) }
    var unreadOnly by rememberSaveable { mutableStateOf(false) }
    var inboxFolder by rememberSaveable { mutableStateOf("Messages") }
    var filterMenuVisible by remember { mutableStateOf(false) }
    var glassSettingsVisible by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var readNames by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var drafts by rememberSaveable { mutableStateOf("{}") }
    var sent by rememberSaveable { mutableStateOf("{}") }
    var createdThreads by rememberSaveable { mutableStateOf("[]") }
    var pendingCameraRoute by rememberSaveable { mutableStateOf("") }
    var pendingPhotoRoute by rememberSaveable { mutableStateOf("") }
    var vote by rememberSaveable { mutableStateOf(0) }
    var extraChoices by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var dialog by rememberSaveable { mutableStateOf("") }
    var dialogInput by rememberSaveable { mutableStateOf("") }
    var contactOpen by rememberSaveable { mutableStateOf(false) }
    // contactMorphShown — true while the contact card is open or still animating; the header photo hides
    // so the travelling photo is the only copy on screen (user markup frames 58/127/130).
    var contactMorphShown by remember { mutableStateOf(false) }
    var newMessage by rememberSaveable { mutableStateOf(false) }
    var newTo by rememberSaveable { mutableStateOf("") }
    var newBody by rememberSaveable { mutableStateOf("") }
    var dialogBody by rememberSaveable { mutableStateOf("") }
    var reactions by rememberSaveable { mutableStateOf("{}") }
    var reactKey by rememberSaveable { mutableStateOf("") }
    var removed by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var bubbleMenu by remember { mutableStateOf<BubbleTarget?>(null) }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var selectedKeys by rememberSaveable { mutableStateOf("{}") }
    var plusOpen by rememberSaveable { mutableStateOf(false) }
    var photoSheet by rememberSaveable { mutableStateOf("") }
    // muted / blocked start from the data source (Conversation.muted/.blocked); changes go back via setMuted/setBlocked
    var muted by rememberSaveable { mutableStateOf(ArrayList(sourceConversations.filter { it.muted }.map { it.name })) }
    var deleted by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var pinnedExtra by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var unpinned by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    // pinnedRowShown — the big pinned circles are on screen. The iPhone recording (iOS 26, with pinned chats)
    // shows only the small centred "Messages" title then, no large title, so the large title is left out.
    val pinnedRowShown = query.isBlank() && !searchFocused && !unreadOnly && inboxFolder == "Messages" &&
        (Pinned.any { it.name !in unpinned && it.name !in deleted } || pinnedExtra.isNotEmpty())
    var markedUnread by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var blocked by rememberSaveable { mutableStateOf(ArrayList(sourceConversations.filter { it.blocked }.map { it.name })) }
    var rowMenu by remember { mutableStateOf("") }
    var swipedRow by remember { mutableStateOf("") }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val inboxState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val createdRecords = JSONArray(createdThreads)
    val created = (0 until createdRecords.length()).map { index ->
        val record = createdRecords.getJSONObject(index)
        Conversation(record.getString("name"), "This is the start of your demo conversation.", record.optLong("at", System.currentTimeMillis()), "")
    }
    val allConversations = Inbox + Pinned + created
    // Purpose: register local recipients once. Invocation: openThread, including New Message and
    // Forward. Contract: save only session metadata; retain every original fixture and its order.
    // Visual: reuse the existing inbox row/avatar; Verification: activity regression authored,
    // pending an authorized Android build and real UI execution.
    fun registerThread(name: String) {
        if ((Inbox + Pinned).any { it.name == name }) return
        val previous = JSONArray(createdThreads)
        if ((0 until previous.length()).any { previous.getJSONObject(it).getString("name") == name }) return
        val next = JSONArray().put(JSONObject().put("name", name).put("at", System.currentTimeMillis()))
        for (index in 0 until previous.length()) next.put(previous.getJSONObject(index))
        createdThreads = next.toString()
    }
    LaunchedEffect(inboxFolder, unreadOnly) { inboxState.scrollToItem(0) }
    val openThread: (String) -> Unit = { name ->
        registerThread(name)
        filterMenuVisible = false
        contactOpen = false
        selecting = false
        selectedKeys = "{}"
        plusOpen = false
        photoSheet = ""
        rowMenu = ""
        swipedRow = ""
        markedUnread = ArrayList(markedUnread - name)
        destination = name
        if (name !in readNames) readNames = ArrayList(readNames + name)
    }
    BackHandler(destination.isNotEmpty() && !contactOpen && !selecting) { destination = "" }
    BackHandler(selecting) {
        selecting = false
        selectedKeys = "{}"
    }
    fun note(title: String, body: String) {
        dialogBody = body
        dialog = title
    }
    fun isUnread(person: Conversation) =
        (person.unread && person.name !in readNames) || person.name in markedUnread
    fun isPinned(name: String) =
        (Pinned.any { it.name == name } && name !in unpinned) || name in pinnedExtra
    // Purpose: share stable identity allocation across all sends. Invocation: composer/media/
    // New Message/Forward. Contract: update JSON once and return the inserted bubble key.
    // Verification: host history tests passed; Android codec tests await an authorized build.
    // Visual: no presentation parameters.
    fun appendSent(route: String, value: String): String {
        val result = appendLocalMessageJson(sent, route, value)
        sent = result.encoded
        source.send(route, value)
        return result.message.key
    }
    fun toggleChosen(k: String, text: String) {
        val o = JSONObject(selectedKeys)
        if (o.has(k)) o.remove(k) else o.put(k, text)
        selectedKeys = o.toString()
    }
    fun setReaction(full: String, emoji: String) {
        val o = JSONObject(reactions)
        if (emoji.isBlank() || o.optString(full) == emoji) o.remove(full) else o.put(full, emoji.take(8))
        reactions = o.toString()
    }
    fun trashThread(name: String) {
        deleted = toggled(deleted, name)
        pinnedExtra = ArrayList(pinnedExtra - name)
    }
    fun startOrNote(intent: Intent, what: String) {
        try {
            context.startActivity(intent)
        } catch (error: ActivityNotFoundException) {
            note(what, "No app on this phone can handle this.")
        }
    }
    // Purpose: retain file ownership across IO return cancellation. Invocation: Camera and Photos.
    // Contract: append on main only after a completed write; failed/unaccepted output is deleted
    // on IO, including disposal. Cancellation is not converted into a send. No accepted-file GC.
    // Visual: existing failure dialogs; Verification: PhotoImport JVM tests passed; saved launcher
    // routes are source-reviewed, with actual device result delivery pending an authorized build.
    fun importPhoto(route: String, title: String, failure: String, suffix: String, write: (PhotoImport) -> String) {
        scope.launch {
            val photo = PhotoImport(File(context.applicationContext.filesDir, "photos"), suffix)
            try {
                val path = withContext(Dispatchers.IO) { write(photo) }
                appendSent(route, "img:$path")
                photo.accept()
            } catch (error: IOException) {
                note(title, failure)
            } catch (error: SecurityException) {
                note(title, failure)
            } finally {
                if (!photo.accepted) {
                    try {
                        withContext(NonCancellable) {
                            withContext(Dispatchers.IO) { photo.close() }
                        }
                    } catch (error: IOException) {
                        note(title, failure)
                    } catch (error: SecurityException) {
                        note(title, failure)
                    }
                }
            }
        }
    }
    val cameraLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
            val route = pendingCameraRoute
            pendingCameraRoute = ""
            if (bitmap != null && route.isNotEmpty())
                importPhoto(route, "Camera", "The photo couldn't be saved.", ".jpg") { photo ->
                    saveBitmap(photo, bitmap)
                }
        }
    val photoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            val route = pendingPhotoRoute
            pendingPhotoRoute = ""
            if (uri != null && route.isNotEmpty())
                importPhoto(route, "Photos", "That photo couldn't be read.", ".img") { photo ->
                    copyPicked(context, photo, uri)
                }
        }
    fun toggleMute(name: String) {
        muted = toggled(muted, name)
        source.setMuted(name, name in muted)
    }
    fun setBlock(name: String, on: Boolean) {
        blocked = ArrayList(if (on) (blocked - name) + name else blocked - name)
        source.setBlocked(name, on)
    }
    fun openApp(app: String) {
        when (app) {
            "Camera" ->
                if (pendingCameraRoute.isEmpty()) {
                    pendingCameraRoute = destination
                    try {
                        cameraLauncher.launch(null)
                    } catch (error: ActivityNotFoundException) {
                        pendingCameraRoute = ""
                        note("Camera", "No camera app is available on this phone.")
                    }
                }
            "Photos",
            "Stickers" -> photoSheet = app
            "Apple Cash" -> note(app, "Apple Cash isn't available on Android.")
            "Audio" ->
                note(app, "Audio messages need microphone access, which this demo app does not request.")
            "#images" ->
                note(app, "Image search needs a network service, which this demo app does not use.")
            else -> note(app, "Check In needs location access, which this demo app does not request.")
        }
    }
    fun contactAction(action: String) {
        val name = destination
        // phone number / address from the data source (Conversation.address), else digits in the name
        val number = ((Inbox + Pinned).find { it.name == name }?.address ?: name).filter { it.isDigit() || it == '+' }
        when (action) {
            // calls: the data source may place the call itself (source.call returns true); else the phone dialer
            "call" ->
                if (source.call(name, video = false)) Unit
                else if (number.length >= 3)
                    startOrNote(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")), "Phone")
                else note("Phone", "$name has no phone number in this demo.")
            "video" -> if (!source.call(name, video = true)) note("FaceTime", "Video calling isn't available in this demo app.")
            "mail" -> startOrNote(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")), "Mail")
            "create" ->
                startOrNote(
                    Intent(ContactsContract.Intents.Insert.ACTION)
                        .setType(ContactsContract.RawContacts.CONTENT_TYPE)
                        .apply {
                            if (number.length >= 3)
                                putExtra(ContactsContract.Intents.Insert.PHONE, number)
                            else putExtra(ContactsContract.Intents.Insert.NAME, name)
                        },
                    "Contacts",
                )
            "add" ->
                startOrNote(
                    Intent(Intent.ACTION_INSERT_OR_EDIT)
                        .setType(ContactsContract.Contacts.CONTENT_ITEM_TYPE)
                        .apply {
                            if (number.length >= 3)
                                putExtra(ContactsContract.Intents.Insert.PHONE, number)
                        },
                    "Contacts",
                )
            "mute" -> toggleMute(name)
            "block" ->
                if (name in blocked) setBlock(name, false)
                else note("Block Contact", "You will no longer receive messages or calls from $name in this demo.")
            else -> note("Encryption", "This demo sends nothing over the network; messages stay on this phone.")
        }
    }
    fun rowAction(name: String, action: String) {
        val person = allConversations.find { it.name == name }
        if (person != null)
            when (action) {
                "pin" ->
                    if (Pinned.any { it.name == name }) unpinned = toggled(unpinned, name)
                    else pinnedExtra = toggled(pinnedExtra, name)
                "unread" ->
                    if (isUnread(person)) {
                        readNames = ArrayList(readNames + name)
                        markedUnread = ArrayList(markedUnread - name)
                    } else markedUnread = ArrayList(markedUnread + name)
                "mute" -> toggleMute(name)
                else -> trashThread(name)
            }
        rowMenu = ""
    }
    AnimatedContent(
        targetState = destination,
        modifier = Modifier.fillMaxSize().background(Color.White).clipToBounds(),
        transitionSpec = {
            val returning = targetState.isEmpty()
            ContentTransform(
                targetContentEnter =
                    slideInHorizontally(tween(NavigationSlideMs, easing = NavigationEase)) {
                        if (returning) -it / 4 else it
                    } +
                        fadeIn(
                            tween(NavigationSlideMs, easing = NavigationEase),
                            initialAlpha = 0.8f,
                        ),
                initialContentExit =
                    slideOutHorizontally(tween(NavigationSlideMs, easing = NavigationEase)) {
                        if (returning) it else -it / 4
                    } +
                        fadeOut(
                            tween(NavigationSlideMs, easing = NavigationEase),
                            targetAlpha = 0.8f,
                        ),
                targetContentZIndex = if (returning) -1f else 1f,
                sizeTransform = null,
            )
        },
        label = "Inbox conversation push and pop",
    ) { route ->
        val backdrop = rememberLayerBackdrop()
        val listState = rememberLazyListState()
        // justSent = stable bubble key; the existing flight/tween still owns visibility and timing.
        var justSent by remember(route) { mutableStateOf<String?>(null) }
        var morph by remember(route) { mutableStateOf<SendMorph?>(null) }
        var morphTo by remember(route) { mutableStateOf<Rect?>(null) }
        var fieldRect by remember(route) { mutableStateOf(Rect.Zero) }
        var screenOrigin by remember(route) { mutableStateOf(Offset.Zero) }
        var composerFocused by remember { mutableStateOf(false) }
        var composerHeightPx by remember { mutableIntStateOf(0) }
        val composerClearance =
            maxOf(90.dp, with(LocalDensity.current) { composerHeightPx.toDp() } + 12.dp)
        val draft = JSONObject(drafts).optString(route)
        val messages = decodeLocalMessages(sent, route)
        val contact = allConversations.find { it.name == route }
        val threadItems by remember(route) { source.thread(route) }.collectAsState()
        val hidden =
            removed.filter { it.startsWith(route + KeySep) }.map { it.removePrefix(route + KeySep) }.toSet()
        val chosen = JSONObject(selectedKeys).keys().asSequence().toSet()
        val bubbleBounds = remember(route) { mutableMapOf<String, Rect>() }
        fun reactionOf(k: String) = JSONObject(reactions).optString(route + KeySep + k)
        fun bubbleMod(k: String, text: String, out: Boolean, face: String = "") =
            Modifier.onGloballyPositioned { bubbleBounds[k] = it.boundsInRoot() }
                .combinedClickable(
                interactionSource = null,
                indication = null,
                onLongClick = {
                    if (!selecting) {
                        focusManager.clearFocus()
                        bubbleMenu =
                            BubbleTarget(route, k, text, out, bubbleBounds[k] ?: Rect.Zero, face)
                    }
                },
                onClick = { if (selecting) toggleChosen(k, text) },
            )
        fun commitSent(text: String): String = appendSent(route, text)
        val sendMessage: () -> Unit = {
            if (route in blocked) note("Blocked", "Unblock $route to send messages.")
            else if (draft.isNotBlank()) {
                if (isBigEmoji(draft.trim()) || fieldRect.isEmpty) commitSent(draft.trim())
                else morph = SendMorph(draft.trim(), fieldRect)
                drafts = JSONObject(drafts).put(route, "").toString()
            }
        }
        // sendMorph driver: tint -> commit (the new bubble is laid out but hidden, older bubbles start sliding) ->
        // fly the card into the bubble's box -> show the real bubble. finally{} commits if the morph is cancelled
        // (leaving the chat, or a second send), so no message is ever lost.
        LaunchedEffect(morph) {
            val m = morph ?: return@LaunchedEffect
            var insertedKey: String? = null
            try {
                morphTo = null
                // commit at the tap (bubble laid out but hidden) so its box is known when the tint ends - rec 07:40
                // showed a ~100 ms hold between tint and move while it waited for the new bubble's layout.
                insertedKey = commitSent(m.text)
                justSent = insertedKey
                var target: Rect? = null
                for (i in 0 until 10) {
                    if (target != null) break
                    withFrameNanos { }
                    target = bubbleBounds[insertedKey]
                }
                morphTo = target
                // one linear clock; the card applies SendRiseEase (position) and SendSizeEase (size) to it
                if (target != null) m.move.animateTo(1f, tween(SendRiseMs, easing = LinearEasing))
            } finally {
                if (insertedKey == null) commitSent(m.text)
                justSent = null
                morphTo = null
                if (morph === m) morph = null
            }
        }
        LaunchedEffect(route, messages.lastOrNull()?.key, composerFocused) {
            // Discard only geometry for sends already evicted by the existing history cap.
            // Live morph targets and fixture bounds survive; no animation parameters change.
            pruneMessageBounds(bubbleBounds, messages)
            if (route.isNotEmpty() && (messages.isNotEmpty() || composerFocused)) {
                listState.scrollToItem(0)
            }
        }
        Box(Modifier.fillMaxSize().background(Color.White).safeDrawingPadding().imePadding().onGloballyPositioned { screenOrigin = it.boundsInRoot().topLeft }) {
            // transcriptBackdrop — captures only scrollable content, never the floating controls.
            Box(Modifier.fillMaxSize().layerBackdrop(backdrop).background(Color.White)) {
                if (route.isEmpty()) {
                    val pool =
                        if (inboxFolder == "Recently Deleted")
                            allConversations.filter { it.name in deleted }
                        else
                            (created + Inbox + Pinned.filter { it.name in unpinned }).filter {
                                it.name !in deleted &&
                                    it.name !in pinnedExtra &&
                                    (inboxFolder == "Messages" || it.folder == inboxFolder)
                            }
                    val visible =
                        pool.filter {
                            (!unreadOnly || isUnread(it)) &&
                                (it.name.contains(query, true) || it.preview.contains(query, true))
                        }
                    LazyColumn(
                        state = inboxState,
                        contentPadding = PaddingValues(top = 65.dp, bottom = 90.dp),
                        overscrollEffect = remember { IosRubberBand() }, // iOS rubber-band edge (item 8), not Android stretch
                        // iOS: focused search with no text shows an empty white page.
                        modifier = Modifier.graphicsLayer { alpha = if (searchFocused && query.isBlank()) 0f else 1f },
                    ) {
                        // searchNoResults — iOS 007_A: gray magnifier, bold "No Results", gray hint,
                        // centred ~210pt from the top.
                        if (query.isNotBlank() && visible.isEmpty())
                            item(key = "noResults") {
                                Column(
                                    Modifier.fillMaxWidth().padding(top = 135.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                        Box(Modifier.graphicsLayer { scaleX = 2f; scaleY = 2f }) { Symbol("search", Muted) }
                                    }
                                    Spacer(Modifier.height(16.dp))
                                    Text("No Results", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                    Spacer(Modifier.height(4.dp))
                                    Text("Check the spelling or try a new search.", fontSize = 15.sp, color = Muted)
                                }
                            }
                        // largeTitle — iOS large "Messages" title; scrolls away with the list and
                        // the small centred title in the button row fades in (see collapsedTitle).
                        if (!searchFocused && !pinnedRowShown) item(key = "largeTitle") {
                            Text(
                                if (unreadOnly) "Unread" else inboxFolder,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier =
                                    // user 2026-12-08: no early fade; it scrolls with the list like any row
                                    Modifier.fillMaxWidth()
                                        .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                            )
                        }
                        if (query.isBlank() && !searchFocused && !unreadOnly && inboxFolder == "Messages")
                            item {
                                Row(
                                    Modifier.fillMaxWidth()
                                        .padding(horizontal = 28.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    (Pinned.filter { it.name !in unpinned && it.name !in deleted } +
                                            (Inbox + created).filter { it.name in pinnedExtra && it.name !in deleted })
                                        .forEachIndexed { index, person ->
                                        Column(
                                            Modifier.combinedClickable(
                                                onLongClick = { rowMenu = person.name },
                                                onClick = { openThread(person.name) },
                                            ),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Box(Modifier.controlShadow(CircleShape)) {
                                                Avatar(person.avatar, 78.dp, index)
                                            }
                                            Text(
                                                person.name,
                                                color = Muted,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(top = 7.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        items(visible, key = { it.name }) { person ->
                            SwipeRow(
                                open = swipedRow == person.name,
                                muted = person.name in muted,
                                restoring = inboxFolder == "Recently Deleted",
                                onOpen = { swipedRow = if (it) person.name else "" },
                                onMute = {
                                    toggleMute(person.name)
                                    swipedRow = ""
                                },
                                onTrash = {
                                    trashThread(person.name)
                                    swipedRow = ""
                                },
                                unread = isUnread(person),
                                onUnread = {
                                    rowAction(person.name, "unread")
                                    swipedRow = ""
                                },
                            ) {
                                InboxRow(
                                    person,
                                    isUnread(person),
                                    editing,
                                    person.name in muted,
                                    { rowMenu = person.name },
                                ) {
                                    if (swipedRow.isNotEmpty()) swipedRow = ""
                                    else if (editing) readNames = ArrayList(readNames + person.name)
                                    else openThread(person.name)
                                }
                            }
                        }
                        if (visible.isEmpty())
                            item {
                                Text(
                                    if (inboxFolder == "Recently Deleted")
                                        "No recently deleted conversations"
                                    else "No conversations",
                                    color = Muted,
                                    modifier = Modifier.padding(32.dp),
                                )
                            }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        reverseLayout = true,
                        // item 6: iOS rubber-band edge in the conversation too (Scrollable passes overscroll the raw finger
                        // delta before reverseIfNeeded, so the list follows the finger in reverse layout as well)
                        overscrollEffect = remember { IosRubberBand() },
                        contentPadding =
                            PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 116.dp,
                                bottom = composerClearance,
                            ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (messages.isNotEmpty())
                            item(key = "demoNote") {
                                Text(
                                    "Local demo · not sent by SMS",
                                    color = Muted,
                                    fontSize = 11.sp,
                                    modifier = Modifier.fillMaxWidth().animateItem(fadeInSpec = null, placementSpec = if (morph != null) SendSlide else null, fadeOutSpec = null),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                                )
                            }
                        val sentShown =
                            messages.asReversed().filter { it.key !in hidden }
                        items(sentShown.size, key = { sentShown[it].key }) { n ->
                            val k = sentShown[n].key
                            val text = sentShown[n].text
                            // olderBubblesSlide — stable keys + animateItem: when a new bubble is inserted the older ones
                            // slide up on the send curve instead of jumping a full bubble height in one frame.
                            Box(Modifier.animateItem(fadeInSpec = null, placementSpec = if (morph != null) SendSlide else null, fadeOutSpec = null)) {
                            SelectRow(selecting, k in chosen, { toggleChosen(k, text) }) {
                                val rising = k == justSent
                                // risingBubble — the just-sent green/blue bubble, sliding up from the text field.
                                Box(
                                    Modifier.graphicsLayer {
                                        // hidden while the sendMorph card flies into this exact box (hard swap at landing)
                                        if (rising) alpha = 0f
                                    }
                                ) {
                                    Outgoing(text, n == 0, reactionOf(k), bubbleMod(k, text, true))
                                }
                            }
                            }
                        }
                        fun fixtureOut(k: String, text: String) {
                            if (k !in hidden)
                                item(key = k) {
                                  Box(Modifier.animateItem(fadeInSpec = null, placementSpec = if (morph != null) SendSlide else null, fadeOutSpec = null)) {
                                    SelectRow(selecting, k in chosen, { toggleChosen(k, text) }) {
                                        Outgoing(text, true, reactionOf(k), bubbleMod(k, text, true))
                                    }
                                  }
                                }
                        }
                        fun fixtureIn(k: String, name: String, emoji: String, text: String, tail: Boolean = true) {
                            if (k !in hidden)
                                item(key = k) {
                                  Box(Modifier.animateItem(fadeInSpec = null, placementSpec = if (morph != null) SendSlide else null, fadeOutSpec = null)) {
                                    SelectRow(selecting, k in chosen, { toggleChosen(k, text) }) {
                                        Incoming(
                                            name,
                                            emoji,
                                            text,
                                            tail,
                                            reactionOf(k),
                                            bubbleMod(k, text, false, emoji),
                                        )
                                    }
                                  }
                                }
                        }
                        // threadFromSource — bubbles, the Lucky 7 poll and the grey "Today" line come from
                        // LocalMessagesSource.thread(route) (oldest first; reversed here for the bottom-up list).
                        for (entry in threadItems.asReversed()) when (entry) {
                            is ThreadItem.TextOut -> fixtureOut(entry.key, entry.body)
                            is ThreadItem.TextIn -> fixtureIn(entry.key, entry.sender, entry.avatar, entry.body, entry.tail)
                            is ThreadItem.Poll ->
                                item(key = entry.key) {
                                  Box(Modifier.animateItem(fadeInSpec = null, placementSpec = if (morph != null) SendSlide else null, fadeOutSpec = null)) {
                                    Poll(
                                        entry.choices + extraChoices,
                                        vote,
                                        { vote = it },
                                        {
                                            dialog = "Add Choice"
                                            dialogInput = ""
                                        },
                                    )
                                  }
                                }
                            is ThreadItem.DayLabel ->
                                item(key = entry.key) {
                                    Text(
                                        entry.text,
                                        color = Muted,
                                        fontSize = 12.sp,
                                        modifier = Modifier.fillMaxWidth().animateItem(fadeInSpec = null, placementSpec = if (morph != null) SendSlide else null, fadeOutSpec = null),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    )
                                }
                        }
                    }
                }
                // sendBubbleUnderGlass — the just-sent blue "Hola"-style bubble (white text, tail bottom-right). Drawn
                // INSIDE the transcript backdrop layer, so the composer's glass field (drawn later, on top) renders the
                // part still under it (cyan, via sendTint) and the part that has risen above the field's top edge shows
                // true blue - as in the iPhone recording C1FiQxDyAbU. Starts exactly at the field's box, narrows
                // right-anchored over SendSizeMs and rises over SendRiseMs into the hidden real bubble's live box,
                // then the real bubble is shown (hard swap at landing). Status: compile-only, not seen on a device.
                morph?.let { m ->
                    val to = justSent?.let { bubbleBounds[it] } ?: morphTo
                    val x = m.move.value.coerceIn(0f, 1f)
                    val mv = SendRiseEase.transform(x)
                    val sz = SendSizeEase.transform((x * SendRiseMs / SendSizeMs).coerceAtMost(1f))
                    val from = m.from
                    val right = if (to == null) from.right else from.right + (to.right - from.right) * mv
                    val bottom = if (to == null) from.bottom else from.bottom + (to.bottom - from.bottom) * mv
                    val w = if (to == null) from.width else from.width + (to.width - from.width) * sz
                    val h = if (to == null) from.height else from.height + (to.height - from.height) * sz
                    val md = LocalDensity.current
                    Box(
                        Modifier.zIndex(11f)
                            .offset { IntOffset((right - w - screenOrigin.x).roundToInt(), (bottom - h - screenOrigin.y).roundToInt()) }
                            .size(with(md) { w.toDp() }, with(md) { h.toDp() })
                            .background(Blue, MessageBubbleShape(outgoing = true, tail = true))
                            .padding(start = (17f - 2f * sz).dp, end = 15.dp, bottom = MessageTailDrop * sz),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(m.text, color = Color.White, fontSize = 17.sp, lineHeight = 22.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
            // inboxTopEdge (item 7, user 18:01 markup: the small "Messages" title sat on top of the middle pinned
            // avatar after scrolling): the inbox edge is a strong blur + white wash so whatever scrolls under the
            // title fades into a soft white band; the conversation keeps its light 4dp edge.
            ScrollEdgeBlur(
                backdrop,
                Modifier.align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(if (route.isEmpty()) 90.dp else 116.dp),
                blurRadius = if (route.isEmpty()) 12.dp else 4.dp,
                whiten = if (route.isEmpty()) 0.85f else 0.08f,
            )
            if (route.isEmpty()) {
                if (!searchFocused) Row(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Glass(backdrop, Modifier.clickable { editing = !editing }) {
                        Text(
                            if (editing) "Done" else "Edit",
                            modifier = Modifier.padding(horizontal = 17.dp, vertical = 13.dp),
                            fontSize = 15.sp,
                        )
                    }
                    Text(
                        if (unreadOnly) "Unread" else inboxFolder,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier.weight(1f).padding(horizontal = 12.dp).graphicsLayer {
                                // collapsedTitle — fades in over the first 20-50px of scroll.
                                alpha =
                                    if (pinnedRowShown || inboxState.firstVisibleItemIndex > 0) 1f
                                    else ((inboxState.firstVisibleItemScrollOffset - 20f) / 30f).coerceIn(0f, 1f)
                            },
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    GlassIcon(backdrop, "filter", "Message filters") {
                        focusManager.clearFocus()
                        filterMenuVisible = !filterMenuVisible
                    }
                }
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Glass(backdrop, Modifier.weight(1f)) {
                        Row(
                            Modifier.padding(horizontal = 15.dp).height(50.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Symbol("search", if (searchFocused) Ink else Muted)
                            Spacer(Modifier.width(9.dp))
                            Input(
                                query,
                                { query = it },
                                "Search",
                                Modifier.weight(1f),
                                singleLine = true,
                                onFocus = { searchFocused = it },
                            )
                            // iOS 004_D: the mic puts search in its focused look (X button) and asks to enable dictation.
                            PlainIcon("mic", "Voice search placeholder") {
                                searchFocused = true
                                dialog = "Voice search"
                            }
                        }
                    }
                    if (searchFocused)
                        GlassIcon(backdrop, "close", "Cancel search") {
                            query = ""
                            focusManager.clearFocus()
                            searchFocused = false
                        }
                    else
                        GlassIcon(backdrop, "compose", "New message") {
                            newTo = ""
                            newBody = ""
                            newMessage = true
                        }
                }
            } else {
                Row(
                    Modifier.align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    GlassIcon(backdrop, "back", "Back to messages") { destination = "" }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f),
                    ) {
                        val avatarBackdrop = rememberLayerBackdrop()
                        val headerBackdrop = rememberCombinedBackdrop(backdrop, avatarBackdrop)
                        // headerPill — iOS tree (004/012_C): photo 60pt with its top level with the Back
                        // button's top; name pill 32.3pt tall starting 5pt above the photo's bottom; 15pt
                        // semibold number, light-gray (#A7A7A7) chevron. pt scaled by screen width / 402.
                        val hu = 1f // 1dp is already 1 iOS pt (iosPointDensity)
                        val hDensity = LocalDensity.current
                        // overlappingNamePill — glass sits over and samples the avatar's lower
                        // edge.
                        Box(Modifier.padding(top = 25.dp - (22f * hu).dp).graphicsLayer { alpha = if (contactMorphShown) 0f else 1f }.layerBackdrop(avatarBackdrop).controlShadow(CircleShape)) {
                            Avatar(contact?.avatar.orEmpty(), (60f * hu).dp, 2)
                        }
                        Glass(
                            headerBackdrop,
                            Modifier.zIndex(1f).offset(y = -(5f * hu).dp).clickable {
                                focusManager.clearFocus()
                                contactOpen = true
                            },
                        ) {
                            Row(
                                Modifier.height((32.3f * hu).dp).padding(start = (13f * hu).dp, end = (10f * hu).dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    route,
                                    fontSize = with(hDensity) { (15f * hu).dp.toSp() },
                                    fontWeight = FontWeight.SemiBold,
                                    color = Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Text(
                                    " ›",
                                    fontSize = with(hDensity) { (15f * hu).dp.toSp() },
                                    color = Color(0xFFA7A7A7),
                                )
                            }
                        }
                    }
                    if (selecting)
                        GlassIcon(backdrop, "close", "Cancel selection") {
                            selecting = false
                            selectedKeys = "{}"
                        }
                    else
                        // headerRightBalance (item 13): iOS 26 conversation header has no FaceTime/video button
                        // (iOS run 47720718002 msgrc-0005); an empty 50dp slot keeps the avatar pill centred.
                        Spacer(Modifier.size(50.dp))
                }
                if (selecting)
                    Row(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        GlassIcon(backdrop, "trash", "Delete selected") {
                            removed =
                                ArrayList(
                                    removed +
                                        JSONObject(selectedKeys).keys().asSequence().map {
                                            route + KeySep + it
                                        }
                                )
                            selecting = false
                            selectedKeys = "{}"
                        }
                        GlassIcon(backdrop, "forward", "Forward selected") {
                            dialog = "Forward"
                            dialogInput = ""
                        }
                    }
                else Row(
                    Modifier.align(Alignment.BottomCenter)
                        .onSizeChanged { composerHeightPx = it.height }
                        .padding(14.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassIcon(backdrop, "add", "Apps") {
                        focusManager.clearFocus()
                        plusOpen = true
                    }
                    // sendTint: while a sent bubble is behind the field, the glass shows it cyan (iOS recording).
                    // The placeholder shows at once on top of it, as on iOS (no field fade any more).
                    Glass(backdrop, Modifier.weight(1f).onGloballyPositioned { fieldRect = it.boundsInRoot() }, sendTint = morph != null) {
                      Box {
                        Row(
                            Modifier.heightIn(min = 50.dp)
                                .padding(start = 17.dp, end = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Input(
                                draft,
                                {
                                    drafts = JSONObject(drafts).put(route, it.take(2000)).toString()
                                },
                                "Message",
                                Modifier.weight(1f).padding(vertical = 11.dp),
                                onSend = sendMessage,
                                onFocus = { composerFocused = it },
                            )
                            if (draft.isBlank())
                                PlainIcon("mic", "Voice message placeholder") {
                                    dialog = "Voice message"
                                }
                            else PlainIcon("send", "Send demo message", Blue, sendMessage)
                        }
                      }
                    }
                }
            }
            if (route.isNotEmpty())
                PlusDrawer(backdrop, plusOpen, { plusOpen = false }) { app ->
                    plusOpen = false
                    openApp(app)
                }
            if (route.isEmpty()) {
                InboxFilterMenu(
                    backdrop = backdrop,
                    visible = filterMenuVisible,
                    folder = inboxFolder,
                    unreadOnly = unreadOnly,
                    unknownCount = Inbox.count { it.folder == "Unknown Senders" },
                    onDismiss = { filterMenuVisible = false },
                    onSelect = { choice ->
                        filterMenuVisible = false
                        if (choice == "Liquid Glass") {
                            focusManager.clearFocus()
                            glassSettingsVisible = true
                        } else if (choice == "Manage Filtering") {
                            dialog = choice
                        } else {
                            if (choice == "Unread") unreadOnly = !unreadOnly
                            else {
                                inboxFolder = choice
                                unreadOnly = false
                            }
                            query = ""
                            editing = false
                        }
                    },
                )
            }
        }
    }
    if (destination.isNotEmpty()) {
        val person = allConversations.find { it.name == destination }
        ContactMorph(
            contactOpen,
            destination,
            person?.avatar.orEmpty(),
            destination in muted,
            destination in blocked,
            { contactAction(it) },
            { contactMorphShown = it },
        ) {
            contactOpen = false
        }
        PhotoSheet(
            photoSheet,
            onPick = { value ->
                appendSent(destination, value)
                photoSheet = ""
            },
            onBrowse = {
                photoSheet = ""
                if (pendingPhotoRoute.isEmpty()) {
                    pendingPhotoRoute = destination
                    try {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    } catch (error: ActivityNotFoundException) {
                        pendingPhotoRoute = ""
                        note("Photos", "No photo picker is available on this phone.")
                    }
                }
            },
            onDismiss = { photoSheet = "" },
        )
    }
    bubbleMenu?.let { target ->
        val full = target.route + KeySep + target.key
        BubbleMenu(
            target,
            JSONObject(reactions).optString(full),
            onDismiss = { bubbleMenu = null },
            onReact = {
                setReaction(full, it)
                bubbleMenu = null
            },
            onCustom = {
                reactKey = full
                bubbleMenu = null
                dialogInput = ""
                dialog = "Custom Reaction"
            },
            onAction = { action ->
                bubbleMenu = null
                when (action) {
                    "Copy" ->
                        if (target.text.startsWith("img:") || target.text.startsWith("vid:") || target.text.startsWith("voice:"))
                            note("Copy", "Photos, videos and voice messages can't be copied in this demo.")
                        else clipboard.setText(AnnotatedString(target.text))
                    "Translate" ->
                        note(
                            "Translate",
                            "Translation needs a network service, which this demo app does not use.\n\n${target.text}",
                        )
                    "Select" -> note("Select", target.text)
                    else -> {
                        selecting = true
                        selectedKeys = JSONObject().put(target.key, target.text).toString()
                    }
                }
            },
        )
    }
    if (destination.isEmpty() && rowMenu.isNotEmpty()) {
        val person = allConversations.find { it.name == rowMenu }
        if (person != null)
            RowMenu(
                person,
                pinned = isPinned(person.name),
                unread = isUnread(person),
                muted = person.name in muted,
                deleted = person.name in deleted,
                onOpen = { openThread(person.name) },
                onAction = { rowAction(person.name, it) },
                onDismiss = { rowMenu = "" },
            )
    }
    NewMessageSheet(
        visible = newMessage,
        to = newTo,
        body = newBody,
        names = (Pinned.map { it.name } + Inbox.map { it.name } + created.map { it.name }).distinct(),
        onTo = { newTo = it.take(80) },
        onBody = { newBody = it.take(2000) },
        onClose = {
            focusManager.clearFocus()
            newMessage = false
        },
        onSend = {
            val target = newTo.trim()
            val text = newBody.trim()
            if (target.isNotEmpty() && text.isNotEmpty()) {
                focusManager.clearFocus()
                newMessage = false
                openThread(target)
                appendSent(target, text)
            }
        },
    )
    if (glassSettingsVisible) GlassTuningPanel { glassSettingsVisible = false }
    if (dialog == "Voice search") DictationAlert { dialog = "" }
    else if (dialog.isNotEmpty()) {
        val inputDialog =
            dialog == "New Message" ||
                dialog == "Add Choice" ||
                dialog == "Forward" ||
                dialog == "Custom Reaction"
        AlertDialog(
            onDismissRequest = {
                dialog = ""
                dialogBody = ""
            },
            title = { Text(dialog) },
            text = {
                if (inputDialog)
                    OutlinedTextField(
                        dialogInput,
                        { dialogInput = it.take(80) },
                        singleLine = true,
                        label = {
                            Text(
                                when (dialog) {
                                    "New Message",
                                    "Forward" -> "Name or phone number"
                                    "Custom Reaction" -> "Emoji"
                                    else -> "Choice"
                                }
                            )
                        },
                    )
                else if (dialogBody.isNotEmpty()) SelectionContainer { Text(dialogBody) }
                else
                    Text(
                        if (dialog == "Conversation details")
                            "$destination\nPlaceholder conversation. Messages and votes stay in this demo."
                        else if (dialog == "Manage Filtering")
                            "Filtering settings are a placeholder. Unknown Senders and Spam contain sample conversations only; no real messages are classified or deleted."
                        else
                            "This is a UI placeholder. No recording, calls, or attachments are sent."
                    )
            },
            confirmButton = {
                TextButton(
                    modifier = Modifier.controlShadow().background(Color.White, Capsule),
                    enabled = !inputDialog || dialogInput.isNotBlank(),
                    onClick = {
                        if (dialog == "New Message") openThread(dialogInput.trim())
                        if (dialog == "Add Choice")
                            extraChoices = ArrayList(extraChoices + dialogInput.trim())
                        if (dialog == "Forward") {
                            val picked = JSONObject(selectedKeys)
                            // forward in transcript order: data-source bubbles (oldest first), then local sends
                            val texts =
                                (source.thread(destination).value
                                    .filter { it is ThreadItem.TextIn || it is ThreadItem.TextOut }
                                    .map { it.key } + decodeLocalMessages(sent, destination).map { it.key })
                                    .filter { picked.has(it) }
                                    .map { picked.getString(it) }
                            val target = dialogInput.trim()
                            openThread(target)
                            texts.forEach { appendSent(target, it) }
                        }
                        if (dialog == "Custom Reaction") setReaction(reactKey, dialogInput.trim())
                        if (dialog == "Block Contact") setBlock(destination, true)
                        dialog = ""
                        dialogBody = ""
                    },
                ) {
                    Text(
                        when (dialog) {
                            "Forward" -> "Send"
                            "Custom Reaction" -> "React"
                            "Block Contact" -> "Block"
                            else -> if (inputDialog) "Add" else "OK"
                        }
                    )
                }
            },
            dismissButton = {
                if (inputDialog || dialog == "Block Contact")
                    TextButton(
                        onClick = {
                            dialog = ""
                            dialogBody = ""
                        },
                        modifier = Modifier.controlShadow().background(Color.White, Capsule),
                    ) {
                        Text("Cancel")
                    }
            },
        )
    }
}

/**
 * Purpose: the reference's floating filter menu. Invocation: top-right Message filters button.
 * Contract: reuse Glass in the same window as its capture; a separate Popup would cross that
 * capture boundary. Back/outside tap dismiss; the transparent blocker remains until the 160ms close
 * finishes, including an interrupted entrance; isIdle is required before removing the blocker. Rows
 * stop accepting input during exit. MutableTransitionState owns interruption and disposal, without
 * delayed callbacks. Content scrolls within the available screen height. Visual: top-right
 * 292dp-wide frosted panel, 32dp corners, soft shadow, selected checkmark, black line icons, two
 * dividers and Filter By label. Grow/fade uses explicit 220/160ms tweens. Verification: source/API
 * and parser checks only; filter actions, live tuning entry, Back, outside tap, large text and
 * rendered backdrop still require the compiled app on the phone.
 */
@Composable
private fun InboxFilterMenu(
    backdrop: Backdrop,
    visible: Boolean,
    folder: String,
    unreadOnly: Boolean,
    unknownCount: Int,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = visible
    val touchSource = remember { MutableInteractionSource() }
    val menuPresent = visibility.currentState || visibility.targetState || !visibility.isIdle
    BackHandler(menuPresent, onDismiss)
    if (menuPresent) {
        Box(Modifier.fillMaxSize().zIndex(10f)) {
            Box(
                Modifier.fillMaxSize()
                    .clickable(
                        interactionSource = touchSource,
                        indication = null,
                        onClick = onDismiss,
                    )
                    .semantics { contentDescription = "Dismiss message filters" }
            )
            AnimatedVisibility(
                visibleState = visibility,
                modifier = Modifier.align(Alignment.TopEnd).padding(14.dp),
                enter =
                    fadeIn(tween(220, easing = NavigationEase)) +
                        scaleIn(
                            tween(220, easing = NavigationEase),
                            initialScale = 0.72f,
                            transformOrigin = TransformOrigin(1f, 0f),
                        ),
                exit =
                    fadeOut(tween(160, easing = NavigationEase)) +
                        scaleOut(
                            tween(160, easing = NavigationEase),
                            targetScale = 0.72f,
                            transformOrigin = TransformOrigin(1f, 0f),
                        ),
                label = "Message filter menu",
            ) {
                Glass(
                    backdrop,
                    Modifier.widthIn(max = 292.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {}
                        .semantics { paneTitle = "Message filters" },
                    shape = RoundedCornerShape(32.dp),
                    frosted = true,
                ) {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp)
                    ) {
                        FilterMenuRow("Messages", "messages", folder == "Messages", visible) {
                            onSelect("Messages")
                        }
                        FilterMenuRow(
                            "Unknown Senders ($unknownCount)",
                            "unknown",
                            folder == "Unknown Senders",
                            visible,
                        ) {
                            onSelect("Unknown Senders")
                        }
                        FilterMenuRow("Spam", "spam", folder == "Spam", visible) {
                            onSelect("Spam")
                        }
                        FilterMenuRow(
                            "Recently Deleted",
                            "trash",
                            folder == "Recently Deleted",
                            visible,
                        ) {
                            onSelect("Recently Deleted")
                        }
                        HorizontalDivider(
                            Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                            color = Color.Black.copy(alpha = 0.09f),
                        )
                        Text(
                            "Filter By",
                            color = Muted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(start = 26.dp, bottom = 6.dp),
                        )
                        FilterMenuRow("Unread", "unread", unreadOnly, visible) {
                            onSelect("Unread")
                        }
                        HorizontalDivider(
                            Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                            color = Color.Black.copy(alpha = 0.09f),
                        )
                        FilterMenuRow("Manage Filtering", "", false, visible) {
                            onSelect("Manage Filtering")
                        }
                        FilterMenuRow("Liquid Glass", "", false, visible) {
                            onSelect("Liquid Glass")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Purpose: selectable reference menu row. Invocation: InboxFilterMenu's actions. Contract: parent
 * owns selection and callbacks; checkmark also exposes selected semantics. No individual row
 * shadow: all rows share the enclosing glass panel. Visual: 50dp minimum row, reserved check
 * gutter, optional 24dp line icon and wrapping 17sp text. Verification: parser-only; device
 * pending.
 */
@Composable
private fun FilterMenuRow(
    label: String,
    icon: String,
    checked: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { selected = checked }
            .heightIn(min = 50.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (checked) "✓" else "",
            color = Ink,
            fontSize = 17.sp,
            modifier = Modifier.width(22.dp),
        )
        if (icon.isNotEmpty()) {
            Symbol(icon)
            Spacer(Modifier.width(12.dp))
        }
        Text(label, color = Ink, fontSize = 17.sp, modifier = Modifier.weight(1f))
    }
}

/**
 * Purpose: reference-style compact inbox cell. Invocation: inbox lazy list. Contract: whole row is
 * one action; editing marks read, ordinary taps open the thread. Visual: blue unread dot, circular
 * avatar, bold name, gray preview/time and chevron. Verification: source-only; check truncation and
 * touch targets at large font scale.
 */
@Composable
private fun InboxRow(
    person: Conversation,
    unread: Boolean,
    editing: Boolean,
    muted: Boolean,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            // no own background: its only caller, SwipeRow, paints white at rest / the gray card while swiped
            .combinedClickable(onLongClick = onLongClick, onClick = onClick)
            .padding(start = 8.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(15.dp), contentAlignment = Alignment.Center) {
            if (unread) Box(Modifier.size(8.dp).background(Blue, CircleShape))
        }
        Avatar(person.avatar, 42.dp, person.name.length)
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Row(Modifier.padding(top = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    person.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (muted) Text("🔕 ", fontSize = 10.sp)
                Text(if (editing) "Mark read" else person.time, color = Muted, fontSize = 12.sp)
                Text(" ›", color = Color(0xFFCCCCD0), fontSize = 22.sp)
            }
            Text(
                person.preview,
                color = Muted,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 11.dp),
            )
            HorizontalDivider(color = Color(0xFFF0F0F2), thickness = 0.5.dp)
        }
    }
}

/**
 * Purpose: recognizable offline avatar placeholders. Invocation: pins, rows and thread. Contract:
 * no image fetch or personal data; empty avatars draw a native person silhouette. Visual: softly
 * colored circular discs with emoji or a white silhouette. Verification: inspect emoji rendering
 * and silhouette on the target Android device.
 */
/** Loads a contact photo (app file path, or content:// / file:// uri) off the main thread; null until ready. */
@Composable
private fun rememberPhoto(source: String, max: Int = 256): ImageBitmap? {
    val context = LocalContext.current
    val image by
        produceState<ImageBitmap?>(null, source) {
            value =
                withContext(Dispatchers.IO) {
                    try {
                        if (source.startsWith("content:") || source.startsWith("file:"))
                            context.contentResolver.openInputStream(Uri.parse(source))?.use {
                                BitmapFactory.decodeStream(it)
                            }?.asImageBitmap()
                        else decodeSampled(source, max)
                    } catch (error: IOException) {
                        null
                    } catch (error: SecurityException) {
                        null
                    }
                }
        }
    return image
}

@Composable
internal fun Avatar(emoji: String, diameter: Dp, index: Int = 0) {
    val colors = listOf(Color(0xFFB9A0DF), Color(0xFFA9C5B1), Color(0xFFA4CFE8), Color(0xFFE6A2BC))
    Box(
        Modifier.size(diameter)
            .background(
                Brush.linearGradient(listOf(colors[index % colors.size], Color(0xFFD8DCF0))),
                CircleShape,
            )
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // contactPhoto — "photo:<file path or content:// uri>" from the data source draws the real picture,
        // cropped to the circle; while it loads (or if it fails) the grey silhouette shows.
        val photo = if (emoji.startsWith("photo:")) rememberPhoto(emoji.removePrefix("photo:")) else null
        if (photo != null) Image(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else if (emoji.isNotEmpty() && !emoji.startsWith("photo:")) Text(emoji, fontSize = (diameter.value * 0.57f).sp)
        else
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    Color.White,
                    size.width * 0.18f,
                    Offset(size.width * 0.5f, size.height * 0.34f),
                )
                drawOval(
                    Color.White,
                    Offset(size.width * 0.19f, size.height * 0.60f),
                    Size(size.width * 0.62f, size.height * 0.47f),
                )
            }
    }
}

/**
 * Purpose: reference transcript bubbles. Invocation: thread lazy list. Contract: incoming labels
 * remain outside bubbles; long text wraps without fixed heights. Visual: left gray rounded bubbles
 * and tiny avatars, with a small downward-curved tail on the sender side. Grouped messages omit the
 * tail; bottom padding reserves MessageTailDrop and horizontal padding stays symmetric.
 * Verification: source-only; inspect wrapping and scroll/keyboard placement on device.
 */
@Composable
private fun Incoming(
    name: String,
    emoji: String,
    text: String,
    tail: Boolean = true,
    reaction: String = "",
    modifier: Modifier = Modifier,
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Avatar(emoji, 28.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f).padding(end = 28.dp)) {
            if (name.isNotEmpty())
                Text(
                    name,
                    color = Muted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 12.dp, bottom = 5.dp),
                )
            Box(Modifier.padding(top = if (reaction.isEmpty()) 0.dp else 14.dp)) {
                BubbleFace(text, false, tail, modifier)
                if (reaction.isNotEmpty())
                    ReactionBadge(reaction, Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-14).dp))
            }
        }
    }
}

/**
 * Purpose: outgoing text. Invocation: fixture or local Send action. Contract: rendered text is demo
 * data, not delivery confirmation. Visual: right-aligned cyan bubble with white text and a curved
 * lower tail; only the last bubble in a local-send group has a tail and reserved bottom space.
 * Symmetric horizontal padding and a 44dp minimum width keep one-letter bodies rounded.
 * Verification: source-only; test long/multiline local sends.
 */
@Composable
private fun Outgoing(
    text: String,
    tail: Boolean = true,
    reaction: String = "",
    modifier: Modifier = Modifier,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Box(Modifier.padding(start = 48.dp, top = if (reaction.isEmpty()) 0.dp else 14.dp)) {
            BubbleFace(text, true, tail, modifier)
            if (reaction.isNotEmpty())
                ReactionBadge(reaction, Modifier.align(Alignment.TopStart).offset(x = (-12).dp, y = (-14).dp))
        }
    }
}

/**
 * Purpose: interactive trip-date poll matching the second reference. Invocation: Lucky 7. Contract:
 * single selected option and added choices are saveable local placeholder state. Visual: amber
 * selected pill, pale amber alternatives, voter emoji and selection rings. Every choice and Add
 * Choice button has a soft external shadow, applied before clipping the face. Verification:
 * source-only; tap all four options, add a choice and rotate.
 */
@Composable
private fun Poll(choices: List<String>, selected: Int, onSelect: (Int) -> Unit, onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(start = 48.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        choices.forEachIndexed { index, choice ->
            Row(
                Modifier.fillMaxWidth()
                    .controlShadow()
                    .clip(Capsule)
                    .background(if (selected == index) Orange else Color(0xFFFFF3E0))
                    .clickable(role = Role.RadioButton) { onSelect(index) }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .semantics {
                        contentDescription =
                            "$choice, ${if (selected == index) "selected" else "not selected"}"
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    choice,
                    color = if (selected == index) Color.White else Color(0xFFC28527),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    listOf("👨🏻👩🏽", "👩🏼👩🏼‍🦰", "👨🏻", "👩🏻").getOrElse(index) { "" },
                    fontSize = 16.sp,
                )
                Box(
                    Modifier.padding(start = 5.dp)
                        .size(21.dp)
                        .border(
                            1.5.dp,
                            if (selected == index) Color.White else Orange,
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected == index) Text("✓", color = Color.White, fontSize = 13.sp)
                }
            }
        }
        TextButton(
            onClick = onAdd,
            modifier = Modifier.controlShadow().background(Color.White, Capsule),
        ) {
            Text("Add Choice", color = Color(0xFFC28527), fontSize = 12.sp)
        }
    }
}

/**
 * Purpose: shared native liquid-glass surface. Invocation: toolbar, search, composer. Contract:
 * Backdrop 1.0.6 owns capture, blur, AGSL lens and highlights; Compose owns the full-shape shadow.
 * API 33+ is enforced by minSdk. Capture is a sibling, never this surface or its parent. Visual:
 * translucent white capsule with refractive edges, 18% white tint, 3dp blur and a visible soft
 * shadow; children stay sharp and list content remains visible through search. The backdrop alone
 * is composited at 78% opacity so the shadow underneath supplies subtle contrast through the glass.
 * There is no flat gray face tint and no center cutout in the shadow. The Paint is remembered per
 * surface; withSaveLayer restores the canvas before drawing the opaque icons/text. Controls use a
 * 10dp refraction band and 14dp displacement; the 32dp-corner menu uses 12/18dp, 6dp blur and 42%
 * white frosting. Color separation and depth boost are disabled after the installed full-band
 * effect visibly over-stretched text and produced rainbow fringes. Lens values remain bounded by
 * measured dimensions, and deferred until size is valid; text stays outside the effect. Original
 * highlights, shadows and corrected header capture are retained as reset defaults. LocalGlassTuning
 * supplies live Controls/Menu values, including highlight geometry, opacity and lens switches. The
 * preview reuses this owner; changing backdrop opacity also updates the remembered Paint. Dp
 * effects are bounded by the current display extent before conversion to pixels; the lens band is
 * further bounded by the smallest actual corner radius, including the menu's 32dp corners. These
 * are tuning values, not measured iOS constants. Verification: installed 1a1d49 passed two phone
 * interaction tests but user rejected its optics; this milder adjustment awaits compilation and
 * visual comparison.
 */
@Composable
internal fun Glass(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = Capsule,
    frosted: Boolean = false,
    sendTint: Boolean = false, // composer only: shows a sent bubble behind the field as cyan (SendGlassCyan)
    content: @Composable () -> Unit,
) {
    val tuning = LocalGlassTuning.current
    val glassShape = shape
    val extent = LocalGlassExtent.current
    fun value(setting: GlassSetting) = tuning.value(setting, frosted)
    fun distance(setting: GlassSetting) = value(setting).coerceAtMost(extent).dp
    val backdropAlpha = value(GlassSetting.Opacity)
    val backdropPaint = remember(backdropAlpha) { Paint().apply { alpha = backdropAlpha } }
    Box(
        modifier
            .controlShadow(shape, frosted)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    blur(distance(GlassSetting.Blur).toPx())
                    if (size != Size.Unspecified && size.minDimension > 0f) {
                        lens(
                            refractionHeight =
                                minOf(
                                    distance(GlassSetting.Band).toPx(),
                                    minOf(
                                        glassShape.topStart.toPx(size, this),
                                        glassShape.topEnd.toPx(size, this),
                                        glassShape.bottomStart.toPx(size, this),
                                        glassShape.bottomEnd.toPx(size, this),
                                        size.minDimension / 2f,
                                    ),
                                ),
                            refractionAmount =
                                minOf(distance(GlassSetting.Refraction).toPx(), size.minDimension),
                            chromaticAberration = value(GlassSetting.ColorSplit) > 0.5f,
                            depthEffect = value(GlassSetting.Depth) > 0.5f,
                        )
                    }
                    if (sendTint) colorFilter(SendGlassCyan)
                },
                shadow = null,
                highlight = {
                    Highlight(
                        width = distance(GlassSetting.HighlightWidth),
                        blurRadius = distance(GlassSetting.HighlightBlur),
                        alpha = value(GlassSetting.HighlightOpacity),
                    )
                },
                onDrawBackdrop = { drawBackdrop ->
                    drawContext.canvas.withSaveLayer(Rect(Offset.Zero, size), backdropPaint) {
                        drawBackdrop()
                    }
                },
                onDrawSurface = { drawRect(Color.White.copy(alpha = value(GlassSetting.Tint))) },
            )
    ) {
        content()
    }
}

/**
 * Purpose: shared 50dp glass action. Invocation: toolbar and composer controls. Contract: one
 * semantic button with a descriptive label; no hidden platform actions. Visual: round translucent
 * control containing a black line icon and soft external shadow. Only the inner touch/ripple face
 * is clipped so the shadow remains visible. Verification: source-only; device click path pending.
 */
@Composable
private fun GlassIcon(backdrop: Backdrop, icon: String, label: String, onClick: () -> Unit) {
    Glass(backdrop, Modifier.size(50.dp)) {
        Box(
            Modifier.fillMaxSize()
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClick)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Symbol(icon)
        }
    }
}

/**
 * Purpose: accessible inline action. Invocation: microphone or send within text fields. Contract:
 * 48dp target; action is provided by the screen owner. Visual: gray microphone or blue send arrow,
 * on a 34dp white circular face with a soft shadow, without its own backdrop capture. Verification:
 * source-only; IME send and button must invoke the same action.
 */
@Composable
private fun PlainIcon(icon: String, label: String, tint: Color = Muted, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick).semantics {
            contentDescription = label
        },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(34.dp)
                .controlShadow(CircleShape)
                .background(Color.White.copy(alpha = 0.9f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Symbol(icon, tint)
        }
    }
}

/**
 * DictationAlert — iOS 26 "Enable Dictation?" alert shown by the inbox search mic (sim capture
 * 004_D_list_b0_dictate). Look: light-gray (#EFEFEF) rounded card 319pt wide, 34pt corners; bold left
 * title, gray left body; two gray (#D3D3D3) 48pt pill buttons "Enable Dictation" / "Not Now" and a blue
 * (#0088FF) pill "About Siri, Dictation & Privacy…" with white semibold text; the screen behind dims to
 * light gray (window dim 0.2). Every button just closes it: this demo app records nothing.
 * Status: compile-only, on-device UNVERIFIED.
 */
@Composable
private fun DictationAlert(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        (LocalView.current.parent as? DialogWindowProvider)?.window?.setDimAmount(0.2f)
        Column(
            Modifier.width(319.dp)
                .background(Color(0xFFEFEFEF), RoundedCornerShape(34.dp))
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 15.dp),
        ) {
            Text(
                "Enable Dictation?",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Dictation sends information like your voice input, contacts, and location to Apple to process your requests.",
                fontSize = 15.sp,
                lineHeight = 20.sp,
                color = Color(0xFF6E6E73),
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            Spacer(Modifier.height(22.dp))
            listOf("Enable Dictation", "Not Now", "About Siri, Dictation & Privacy…").forEachIndexed { i, label ->
                val blue = i == 2
                if (i > 0) Spacer(Modifier.height(8.dp))
                Box(
                    Modifier.fillMaxWidth()
                        .height(48.dp)
                        .background(if (blue) Color(0xFF0088FF) else Color(0xFFD3D3D3), Capsule)
                        .clip(Capsule)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        fontSize = 17.sp,
                        fontWeight = if (blue) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (blue) Color.White else Color.Black,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Purpose: real editable search/composer. Invocation: bottom glass capsule. Contract: caller owns
 * text; keyboard Send shares the visible button callback. Focus notifies the thread owner to anchor
 * the latest message as the keyboard resizes its viewport. Search uses the no-op default. Visual:
 * gray placeholder becomes dark text, blue cursor, at most five visible lines. Verification:
 * source-only; test typing, empty input, IME Send and restoration.
 */
@Composable
private fun Input(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier,
    singleLine: Boolean = false,
    onSend: () -> Unit = {},
    onFocus: (Boolean) -> Unit = {},
) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier =
            modifier
                .onFocusChanged { onFocus(it.isFocused) }
                .semantics { contentDescription = placeholder },
        textStyle = TextStyle(color = Ink, fontSize = 17.sp),
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 5,
        cursorBrush = Brush.verticalGradient(listOf(Blue, Blue)),
        keyboardOptions =
            // message fields: keyboard key is Return (new line), like iOS Messages; sending is the blue arrow only
            KeyboardOptions(imeAction = if (singleLine) ImeAction.Search else ImeAction.Default),
        keyboardActions = KeyboardActions(onSend = { onSend() }),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(placeholder, color = Muted, fontSize = 17.sp)
                inner()
            }
        },
    )
}

/**
 * Purpose: small native vector icons without external image assets. Invocation: buttons. Contract:
 * enclosing interactive control owns semantics and the 48–50dp hit target. Visual: 24dp
 * rounded-stroke search, filter, compose, video, microphone and navigation icons. Compose uses an
 * open rounded square and diagonal filled pencil matching the close-up. Menu rows use speech
 * bubbles, unknown-person, unread-dot and trash/bin outlines. Verification: canvas geometry
 * inspected; visual result requires the Android runtime.
 */
@Composable
private fun Symbol(kind: String, tint: Color = Ink) {
    Canvas(Modifier.size(24.dp)) {
        val s = size.width / 24f
        val stroke = 1.7f * s
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, Offset(x1 * s, y1 * s), Offset(x2 * s, y2 * s), stroke, StrokeCap.Round)
        when (kind) {
            "messages",
            "unread" -> {
                drawRoundRect(
                    tint,
                    Offset(2f * s, 3f * s),
                    Size(17f * s, 15f * s),
                    CornerRadius(6f * s),
                    style = Stroke(stroke),
                )
                line(5f, 17f, 3f, 21f)
                line(3f, 21f, 9f, 18f)
                if (kind == "unread") {
                    drawCircle(Color.White, 4f * s, Offset(19f * s, 4f * s))
                    drawCircle(tint, 3f * s, Offset(19f * s, 4f * s))
                } else {
                    drawRoundRect(
                        Color.White,
                        Offset(11f * s, 11f * s),
                        Size(12f * s, 10f * s),
                        CornerRadius(4f * s),
                    )
                    drawRoundRect(
                        tint,
                        Offset(11f * s, 11f * s),
                        Size(12f * s, 10f * s),
                        CornerRadius(4f * s),
                        style = Stroke(stroke),
                    )
                }
            }
            "unknown" -> {
                drawCircle(tint, 9f * s, Offset(12f * s, 12f * s), style = Stroke(stroke))
                drawCircle(tint, 3f * s, Offset(12f * s, 8f * s))
                drawArc(tint, 180f, 180f, true, Offset(6f * s, 13f * s), Size(12f * s, 12f * s))
                drawCircle(Color.White, 5f * s, Offset(5f * s, 18f * s))
                drawCircle(tint, 4f * s, Offset(5f * s, 18f * s), style = Stroke(stroke))
                line(5f, 16f, 5f, 18f)
                drawCircle(tint, 0.7f * s, Offset(5f * s, 20f * s))
            }
            "trash",
            "spam" -> {
                drawRoundRect(
                    tint,
                    Offset(6f * s, 6f * s),
                    Size(13f * s, 16f * s),
                    CornerRadius(2f * s),
                    style = Stroke(stroke),
                )
                line(4f, 5f, 21f, 5f)
                line(9f, 2f, 16f, 2f)
                if (kind == "spam") {
                    line(10f, 10f, 15f, 17f)
                    line(15f, 10f, 10f, 17f)
                } else {
                    line(10f, 9f, 10f, 19f)
                    line(15f, 9f, 15f, 19f)
                }
            }
            "pin" -> { // thumbtack, iOS row-menu Pin
                line(8f, 3f, 16f, 3f)
                line(9.5f, 3f, 9.5f, 10f)
                line(14.5f, 3f, 14.5f, 10f)
                line(9.5f, 10f, 6f, 14f)
                line(14.5f, 10f, 18f, 14f)
                line(6f, 14f, 18f, 14f)
                line(12f, 14f, 12f, 21f)
            }
            "bellslash" -> { // bell with a slash, iOS row-menu Hide Alerts
                drawArc(tint, 180f, 180f, false, Offset(6f * s, 5f * s), Size(12f * s, 12f * s), style = Stroke(stroke, cap = StrokeCap.Round))
                line(6f, 11f, 6f, 15f)
                line(18f, 11f, 18f, 15f)
                line(6f, 15f, 4.5f, 17f)
                line(18f, 15f, 19.5f, 17f)
                line(4.5f, 17f, 19.5f, 17f)
                drawArc(tint, 0f, 180f, false, Offset(10f * s, 17.5f * s), Size(4f * s, 3.5f * s), style = Stroke(stroke, cap = StrokeCap.Round))
                line(4f, 3f, 20f, 21f)
            }
            "back" -> {
                line(15f, 4f, 7f, 12f)
                line(7f, 12f, 15f, 20f)
            }
            "close" -> {
                line(6f, 6f, 18f, 18f)
                line(18f, 6f, 6f, 18f)
            }
            "forward" -> {
                line(4f, 18f, 4f, 15f)
                drawArc(
                    tint,
                    180f,
                    90f,
                    false,
                    Offset(4f * s, 9f * s),
                    Size(14f * s, 12f * s),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                line(11f, 9f, 20f, 9f)
                line(16f, 5f, 20f, 9f)
                line(16f, 13f, 20f, 9f)
            }
            "phone" -> {
                drawPath(
                    Path().apply {
                        moveTo(6f * s, 3f * s)
                        lineTo(9.5f * s, 3f * s)
                        lineTo(11f * s, 7.5f * s)
                        lineTo(8.5f * s, 9.5f * s)
                        quadraticTo(10.5f * s, 13.5f * s, 14.5f * s, 15.5f * s)
                        lineTo(16.5f * s, 13f * s)
                        lineTo(21f * s, 14.5f * s)
                        lineTo(21f * s, 18f * s)
                        quadraticTo(21f * s, 21f * s, 18f * s, 21f * s)
                        quadraticTo(4f * s, 20f * s, 3f * s, 6f * s)
                        quadraticTo(3f * s, 3f * s, 6f * s, 3f * s)
                        close()
                    },
                    tint,
                )
            }
            "mail" -> {
                drawRoundRect(
                    tint,
                    Offset(2f * s, 5f * s),
                    Size(20f * s, 14f * s),
                    CornerRadius(3f * s),
                    style = Stroke(stroke),
                )
                line(3f, 6.5f, 12f, 13f)
                line(12f, 13f, 21f, 6.5f)
            }
            "copy" -> {
                drawRoundRect(tint, Offset(8f * s, 7f * s), Size(12f * s, 15f * s), CornerRadius(2.5f * s), style = Stroke(stroke))
                line(5f, 17f, 5f, 4f)
                line(5f, 4f, 14f, 4f)
                line(11f, 12f, 17f, 12f)
                line(11f, 16f, 17f, 16f)
            }
            "translate" -> {
                drawRoundRect(tint, Offset(1f * s, 3f * s), Size(12f * s, 11f * s), CornerRadius(3f * s), style = Stroke(stroke))
                line(4f, 12f, 7f, 5f)
                line(7f, 5f, 10f, 12f)
                line(5f, 10f, 9f, 10f)
                drawRoundRect(tint, Offset(10f * s, 9f * s), Size(13f * s, 11f * s), CornerRadius(3f * s))
                line(17f, 20f, 18f, 23f)
                drawLine(Color.White, Offset(13f * s, 12f * s), Offset(20f * s, 12f * s), stroke, StrokeCap.Round)
                drawLine(Color.White, Offset(16.5f * s, 11f * s), Offset(16.5f * s, 18f * s), stroke, StrokeCap.Round)
                drawLine(Color.White, Offset(14f * s, 17f * s), Offset(19f * s, 15f * s), stroke, StrokeCap.Round)
            }
            "select" -> {
                line(7f, 2f, 7f, 18f)
                line(7f, 18f, 21f, 18f)
                line(3f, 6f, 17f, 6f)
                line(17f, 6f, 17f, 22f)
                drawCircle(tint, 1.4f * s, Offset(7f * s, 2f * s))
                drawCircle(tint, 1.4f * s, Offset(17f * s, 22f * s))
            }
            "more" -> {
                drawCircle(tint, 9.5f * s, Offset(12f * s, 12f * s), style = Stroke(stroke))
                drawCircle(tint, 1.3f * s, Offset(8f * s, 12f * s))
                drawCircle(tint, 1.3f * s, Offset(12f * s, 12f * s))
                drawCircle(tint, 1.3f * s, Offset(16f * s, 12f * s))
            }
            "add" -> {
                line(12f, 4f, 12f, 20f)
                line(4f, 12f, 20f, 12f)
            }
            "search" -> {
                drawCircle(tint, 6.5f * s, Offset(10f * s, 10f * s), style = Stroke(stroke))
                line(15f, 15f, 21f, 21f)
            }
            "filter" -> {
                line(3f, 6f, 21f, 6f)
                line(6f, 12f, 18f, 12f)
                line(9f, 18f, 15f, 18f)
            }
            "send" -> {
                drawCircle(Blue)
                line(12f, 17f, 12f, 7f)
                drawPath(
                    Path().apply {
                        moveTo(7f * s, 12f * s)
                        lineTo(12f * s, 7f * s)
                        lineTo(17f * s, 12f * s)
                    },
                    Color.White,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                drawLine(
                    Color.White,
                    Offset(12f * s, 7f * s),
                    Offset(12f * s, 18f * s),
                    stroke,
                    StrokeCap.Round,
                )
            }
            "video" -> {
                drawRoundRect(
                    tint,
                    Offset(2f * s, 5f * s),
                    Size(13f * s, 14f * s),
                    CornerRadius(3f * s),
                    style = Stroke(stroke),
                )
                line(15f, 9f, 22f, 5f)
                line(22f, 5f, 22f, 19f)
                line(22f, 19f, 15f, 15f)
            }
            "compose" -> {
                drawPath(
                    Path().apply {
                        moveTo(14f * s, 5f * s)
                        lineTo(5f * s, 5f * s)
                        quadraticTo(3f * s, 5f * s, 3f * s, 7f * s)
                        lineTo(3f * s, 20f * s)
                        quadraticTo(3f * s, 22f * s, 5f * s, 22f * s)
                        lineTo(18f * s, 22f * s)
                        quadraticTo(20f * s, 22f * s, 20f * s, 20f * s)
                        lineTo(20f * s, 11f * s)
                    },
                    tint,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                drawPath(
                    Path().apply {
                        moveTo(9f * s, 16f * s)
                        lineTo(10f * s, 12.5f * s)
                        lineTo(19.5f * s, 3f * s)
                        lineTo(22f * s, 5.5f * s)
                        lineTo(12.5f * s, 15f * s)
                        close()
                    },
                    tint,
                )
                line(21f, 1.5f, 23.5f, 4f)
            }
            "mic" -> {
                drawRoundRect(
                    tint,
                    Offset(9f * s, 2f * s),
                    Size(6f * s, 13f * s),
                    CornerRadius(3f * s),
                    style = Stroke(stroke),
                )
                drawArc(
                    tint,
                    0f,
                    180f,
                    false,
                    Offset(5f * s, 5f * s),
                    Size(14f * s, 14f * s),
                    style = Stroke(stroke),
                )
                line(12f, 19f, 12f, 23f)
                line(8f, 23f, 16f, 23f)
            }
        }
    }
}

/**
 * contactCardMorph — Purpose: the iOS contact page opened from the conversation's name pill.
 * Invocation: tap the "<name> ›" pill under the header avatar; Back (button or system) closes it.
 * Visual (from iOS 26.5 Simulator capture run 47567466235, light mode): a white rounded card
 * holding a miniature of the page grows out of the pill at the top, widens to full screen and
 * loses its corners (~600ms); Back shrinks it into the pill and fades it out (~320ms). The chat
 * stays visible, unchanged, behind the card. All motion is tween; no physics bounce. Contract:
 * local placeholder actions only; no contacts, calls, mail or blocking are performed.
 * Verification: compile-only until installed and tapped on a device.
 */
@Composable
private fun ContactMorph(
    open: Boolean,
    name: String,
    avatar: String,
    muted: Boolean,
    blocked: Boolean,
    onAction: (String) -> Unit,
    onShown: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val tuning = LocalGlassTuning.current
    val openMs = tuning.value(GlassSetting.ContactOpenMs).toInt().coerceIn(0, 5000)
    val closeMs = tuning.value(GlassSetting.ContactCloseMs).toInt().coerceIn(0, 5000)
    val startScale = tuning.value(GlassSetting.ContactStartScale).coerceIn(0.05f, 1f)
    val corner = tuning.value(GlassSetting.ContactCorner)
    val stepped = tuning.value(GlassSetting.ContactStepped) > .5f
    val progress = remember { Animatable(0f) }
    // iosOpenTimeline (60 fps capture run 47702658686, photo contact): page full at ~300 ms, empty gray
    // avatar until +150 ms after that, then the photo and black icons, then Hide Alerts at +370 ms.
    var hideAlertsShown by remember { mutableStateOf(false) }
    LaunchedEffect(open) {
        if (open) {
            hideAlertsShown = false
            // smoothOpen — one continuous curve (the simulator capture's stepped frames were render
            // stutter; copying them as keyframes made the open jump twice — user: "jaggd").
            progress.animateTo(1f, tween(openMs, easing = ContactOpenEase)) // no start delay: rec 08:41 f64-67 showed the start pose held ~50 ms, then a jump // iOS: card shows ~50-67 ms after the tap, full by ~300 ms
            delay(200L) // iOS: photo pops into the slot ~500 ms after the tap
            delay(170L) // iOS: Hide Alerts row ~370 ms after the page is full
            hideAlertsShown = true
        } else {
            progress.animateTo(0f, tween(closeMs, easing = ContactCloseEase))
        }
    }
    BackHandler(open, onClose)
    val shown = open || progress.value > 0f
    LaunchedEffect(shown) { onShown(shown) }
    if (!shown) return
    val density = LocalDensity.current
    val topInset = WindowInsets.safeDrawing.getTop(density)
    // blurDiscSpot — the page avatar now sits on the safe-area top line (80pt, iOS tree).
    val avatarTop = with(density) { topInset.toDp() }
    val u = 1f // 1dp is already 1 iOS pt (iosPointDensity)
    // displayCornerPx — the card grows its corners out to the phone screen's own corner radius (iOS keeps
    // the page concentric with the display) instead of squaring off; fallback 1.3x the start radius.
    val view = androidx.compose.ui.platform.LocalView.current
    val displayCornerPx =
        view.rootWindowInsets?.getRoundedCorner(android.view.RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat()
            ?: with(density) { (corner * 1.3f).dp.toPx() }
    fun cardRadius(p: Float, startPx: Float) = startPx + (maxOf(displayCornerPx, startPx) - startPx) * p
    // steppedGrowth — optional: small card, then ~80% card, then full screen.
    fun phase(): Float =
        if (stepped && open)
            when {
                progress.value < 0.45f -> progress.value * 0.4f / 0.45f
                progress.value < 0.85f -> 0.75f + (progress.value - 0.45f) * 0.2f
                else -> 0.83f + (progress.value - 0.85f) / 0.15f * 0.17f
            }
        else progress.value
    // iosCardShadow — iOS f17/f27 (run 47702658686): soft dark halo ~40-50pt wide, darkest (~0.33) just
    // under the bottom edge and ~0.25 at the sides, pushed ~8pt down; gone once the card fills the screen.
    val shadowPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK }
    }
    Box(
        Modifier.fillMaxSize().drawBehind {
            val p = phase()
            // iOS close (no-photo burst f81-f98) shows no card shadow — the page just fades as it shrinks.
            // user: "the close is just a fade away" — the close keeps the card's shadow, same as the open in reverse.
            // close: shadow fades with the card (rec 20:02 f103-f106: a dark blob stayed behind the fading card; iOS has none)
            // user 2026-12-07: "the card should not fade" — card stays solid on close, so its shadow does too.
            // user 2026-12-07: "zero alpha in open or close, no fade" — shadow never fades with the card.
            // iosShadowTune (item 4, 2026-12-07): iOS photo run 47720718002 @124.20s measured ~36% dark right under the
            // card falling off over ~50pt, but only ~10% at the sides; ours (rec 08:14 f96-98) was ~33% under (falling
            // off in ~30pt) and ~25% at the sides. So: weaker (0.42), softer (32dp), pushed further down (24dp) and
            // inset 8dp at the sides, which keeps the bottom dark and lightens the sides.
            val a = 0.42f * ((1f - p) / 0.15f).coerceIn(0f, 1f) * closeFade(open, p)
            if (a > 0.01f) {
                val z = closeShrink(open, p) // close: keeps shrinking to nothing at the header photo
                val width = size.width * (startScale + (1f - startScale) * p) * z
                val height = size.height * (0.26f + 0.74f * p) * z
                val inset = minOf((8f * u).dp.toPx(), width * 0.1f) // lighter sides
                val left = (size.width - width) / 2f + inset
                val top = (topInset + (37.dp + (8f * u).dp).toPx()) * (1f - p) + (24f * u).dp.toPx()
                val radius = cardRadius(p, (corner * u).dp.toPx()).coerceAtMost(minOf(width, height) / 2f)
                val right = left + width - 2f * inset
                shadowPaint.alpha = (a * 255).toInt()
                shadowPaint.maskFilter =
                    android.graphics.BlurMaskFilter((32f * u).dp.toPx(), android.graphics.BlurMaskFilter.Blur.NORMAL)
                drawIntoCanvas { it.nativeCanvas.drawRoundRect(left, top, right, top + height, radius, radius, shadowPaint) }
            }
        }
    )
    // revealCard — iOS keeps the page at full size and grows a rounded window around it (capture
    // frames show cropped full-size text at the card edges), so this clips instead of scaling.
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                val p = phase()
                val z = closeShrink(open, p) // close: keeps shrinking to nothing at the header photo
                val width = size.width * (startScale + (1f - startScale) * p) * z
                val height = size.height * (0.26f + 0.74f * p) * z // iOS f079: first card ~0.26H tall
                val left = (size.width - width) / 2f
                // iosCardCorners — round from the start (user: "corners not round enough") and growing to the
                // display's own corner radius, never squared off.
                val radius = cardRadius(p, (corner * u).dp.toPx()).coerceAtMost(minOf(width, height) / 2f)
                translationY = (topInset + (37.dp + (8f * u).dp).toPx()) * (1f - p) // card top starts at the header photo centre
                // iosClose: the page fades out as it shrinks (no-photo burst: ~45% by f88, ~10% by f94).
                // user: "the close is just a fade away" — the card stays solid and shrinks back into the header pill
                // (open in reverse); it only vanishes in the last few percent.
                // user 2026-12-07: "zero alpha in open or close, no fade" — the card is solid; then "it's jarring when it
                // vanishes" — on close it shrinks into nothing (closeShrink) with only a very slight fade at the very end.
                alpha = closeFade(open, p)
                shape =
                    object : androidx.compose.ui.graphics.Shape {
                        override fun createOutline(
                            size: Size,
                            layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                            density: androidx.compose.ui.unit.Density,
                        ) =
                            androidx.compose.ui.graphics.Outline.Rounded(
                                androidx.compose.ui.geometry.RoundRect(
                                    left,
                                    0f,
                                    left + width,
                                    height,
                                    CornerRadius(radius),
                                )
                            )
                    }
                clip = true
            }
            .background(Color.White)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
    ) {
        // miniaturePage — iOS f079 shows the whole page shrunk (~2/3) inside the first small card;
        // it reaches full size as the card fills the screen.
        Box(
            Modifier.graphicsLayer {
                val s = 0.66f + 0.34f * phase()
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
        ) {
            ContactPage(name, avatar, muted, blocked, onAction, onClose, { hideAlertsShown || !open }) {
                // user: "pic is blank til the end" — no empty-slot gap: the travelling photo sits on the slot until the
                // card is full, then the page photo replaces it in the same frame (see photoOnCardProgress).
                // user 2026-12-07 "zero alpha, no fade": the page photo is either shown or hidden, never faded. It is
                // hidden while the travelling photo is on screen and appears in the same frame that photo lands on it.
                // rec 08:14 f101->f102: the photo ran on its own clock and snapped when swapped; now the page photo
                // appears on the exact frame the card is full, where the travelling photo already sits on it.
                if (open && progress.value >= 1f) 1f else 0f
            }
        }
    }
    // iosPhotoTimeline — ONE photo on screen at a time, frame-matched to iOS 26:
    // OPEN (60 fps photo run 47702658686, from 127.1 s): 0-33 ms header photo unchanged; ~66 ms 1.5x and
    // dropping; 100-233 ms one big see-through photo 2.5x, ~63 pt below the header photo, covering the
    // avatar slot; ~266 ms it melts into a blurred glow that is gone by ~370 ms; the slot stays an empty
    // grey circle until ~500 ms; here (user request) the page photo fades in during the glow instead.
    // CLOSE (no-photo burst run47567466235 back f80-f99, ~23 ms/frame): 0-115 ms a big see-through copy
    // (~1.4x the 80 pt slot) over the slot; then solid ~80 pt at the header spot, shrinking to the 60 pt
    // header photo by the end. The header photo itself is hidden the whole time (contactMorphShown).
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.align(Alignment.TopCenter)
                .padding(top = with(density) { topInset.toDp() } + 15.dp) // header photo spot
                .graphicsLayer {
                    // photoOnCardProgress (user 2026-12-07 "fix the timing, more smooth"): the photo is driven by the
                    // card's own progress phase(), so photo and card move together every frame (no separate clock).
                    // It travels from the 60 pt header photo to the page's 80 pt photo slot, which moves with the
                    // card (card top T, page scale s), with a gentle swell in the middle; open and close are mirrors.
                    val p = phase()
                    fun lerp(a: Float, b: Float, f: Float) = a + (b - a) * f.coerceIn(0f, 1f)
                    val s = 0.66f + 0.34f * p // miniaturePage scale
                    val cardTop = (topInset + (37.dp + (8f * u).dp).toPx()) * (1f - p) // revealCard translationY
                    val slotCentre = cardTop + s * (topInset + 40.dp.toPx()) // page avatar centre on screen
                    val headerCentre = topInset + 45.dp.toPx() // this Box's own centre (top + 15 + 30)
                    val bl = p // same progress as the card (rec 08:41: a separate faster curve made photo and card move at different speeds)
                    val swell = 0.35f * kotlin.math.sin(Math.PI.toFloat() * bl) // gentle grow-and-settle, never a jump
                    val k = lerp(1f, 80f * s / 60f, bl) * (1f + swell)
                    scaleX = k
                    scaleY = k
                    translationY = lerp(0f, slotCentre - headerCentre, bl)
                    alpha = if (open && progress.value >= 1f) 0f else 1f // swapped (not faded) for the page photo
                }
        ) {
            Avatar(avatar, (60f * u).dp, 2)
        }
    }
}

/**
 * contactPage — Purpose: static layout of the iOS contact page. Visual: round back button
 * top-left; 96dp avatar; large bold name/number; three gray circle buttons (phone, video, mail);
 * gray rounded cards for "phone RECENT", blue Create New Contact / Add to Existing Contact, Hide
 * Alerts toggle and red Block Contact; gray footer text.
 */
@Composable
private fun ContactPage(
    name: String,
    avatar: String,
    muted: Boolean,
    blocked: Boolean,
    onAction: (String) -> Unit,
    onClose: () -> Unit,
    hideAlertsShown: () -> Boolean = { true },
    avatarAlpha: () -> Float = { 1f },
) {
    // contactDetailsLayout — every size is the iOS 26 point value from capture
    // art/sim-messages-iPhone_17_Pro-light/013_C_convo_b1_contact_photo (+ _tree.txt), scaled by
    // screen width / 402pt so the page has the same proportions as the iPhone 17 Pro.
    val u = 1f // 1dp is already 1 iOS pt (iosPointDensity)
    val density = LocalDensity.current
    fun pt(v: Float) = (v * u).dp
    fun fs(v: Float) = with(density) { (v * u).dp.toSp() }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = pt(16f)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // detailsHeader — iOS: Back 36pt at (20,66) and avatar 80pt at (161,62), both on the safe-area top line.
        Box(Modifier.fillMaxWidth().height(pt(80f))) {
            Box(
                Modifier.padding(start = pt(4f), top = pt(4f)).size(pt(36f))
                    .controlShadow(CircleShape)
                    .background(Color.White, CircleShape)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onClose)
                    .semantics { contentDescription = "Back to conversation" },
                contentAlignment = Alignment.Center,
            ) {
                Symbol("back")
            }
            // user 2026-12-07 (rec 20:23 f55-59, f114-117): no empty grey placeholder circle — the travelling photo
            // covers this slot during open/close, so nothing blank is ever shown here.
            Box(Modifier.align(Alignment.TopCenter).graphicsLayer { alpha = avatarAlpha() }) { Avatar(avatar, pt(80f), 2) }
        }
        // detailsTitle — 28pt bold, line 33.7pt, 4pt under the avatar.
        Text(
            name,
            fontSize = fs(28f),
            lineHeight = fs(33.7f),
            fontWeight = FontWeight.Bold,
            color = Ink,
            maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(top = pt(4f)),
        )
        // detailsActions — Call/Video/Mail: 48pt circles #EEEEEF, 20pt apart, 16pt under the title.
        Row(Modifier.padding(top = pt(16f)), horizontalArrangement = Arrangement.spacedBy(pt(20f))) {
            listOf("phone" to "Call", "video" to "Video call", "mail" to "Mail").forEach { (icon, label) ->
                Box(
                    Modifier.size(pt(48f))
                        .background(Color(0xFFEEEEEF), CircleShape)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onAction(if (icon == "phone") "call" else icon) }
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    // iOS: the icons stay gray until the photo appears, then turn black.
                    Box(Modifier.size(pt(24f))) { Symbol(icon, if (avatarAlpha() > 0.5f) Color.Black else Color(0xFFAEAEAE)) }
                }
            }
        }
        // phoneCard — 70.7pt: "phone" 13pt at 19pt, RECENT badge (gray fill, card-colour letters), number 17pt.
        ContactCard(u) {
            Row(
                Modifier.fillMaxWidth().height(pt(70.7f)).clickable(role = Role.Button) { onAction("call") }
                    .padding(horizontal = pt(16f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("phone", fontSize = fs(13f), lineHeight = fs(15.7f), color = Ink)
                        Text(
                            "RECENT",
                            fontSize = fs(8.5f),
                            lineHeight = fs(10.5f),
                            fontWeight = FontWeight.Bold,
                            color = ContactCardGray,
                            modifier =
                                Modifier.padding(start = pt(5f))
                                    .background(Color(0xFF848488), RoundedCornerShape(pt(2.5f)))
                                    .padding(horizontal = pt(3f)),
                        )
                    }
                    Text(name, fontSize = fs(17f), lineHeight = fs(20.3f), color = Ink, modifier = Modifier.padding(top = pt(0.6f)))
                }
                Box(Modifier.size(pt(14f))) { Symbol("phone", Muted) }
            }
        }
        ContactCard(u) {
            Column {
                ContactRow("Create New Contact", ContactBlue, u) { onAction("create") }
                Box(Modifier.padding(horizontal = pt(16f)).fillMaxWidth().height(0.5.dp).background(Color(0xFFDADADB)))
                ContactRow("Add to Existing Contact", ContactBlue, u) { onAction("add") }
            }
        }
        // hideAlertsRow — inserted together with the avatar (avatarAlpha), as on iOS. Switch 63x28pt, 14pt from the right.
        if (hideAlertsShown()) ContactCard(u) {
            Row(
                Modifier.fillMaxWidth().height(pt(52f)).padding(start = pt(16f), end = pt(14f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Hide Alerts", fontSize = fs(17f), color = Ink, modifier = Modifier.weight(1f))
                IosSwitch(muted, u) { onAction("mute") }
            }
        }
        ContactCard(u) {
            ContactRow(if (blocked) "Unblock Contact" else "Block Contact", Red, u) { onAction("block") }
        }
        // encryptionNotice — 13pt #8A8A8E, "Learn more…" link #0088FF, directly under Block (8pt down, 16pt in).
        Text(
            androidx.compose.ui.text.buildAnnotatedString {
                append("This conversation is not encrypted. ")
                pushStyle(androidx.compose.ui.text.SpanStyle(color = ContactBlue))
                append("Learn more…")
                pop()
            },
            fontSize = fs(13f),
            lineHeight = fs(15.5f),
            color = Color(0xFF8A8A8E),
            modifier =
                Modifier.fillMaxWidth()
                    .clickable(role = Role.Button) { onAction("learn") }
                    .padding(start = pt(16f), end = pt(16f), top = pt(8f), bottom = pt(6.2f)),
        )
        Spacer(Modifier.height(pt(40f)))
    }
}

// Light-mode colours sampled from the iOS 26 contact-details capture (013_C_convo_b1_contact_photo).
private val ContactCardGray = Color(0xFFEFEFF0)
private val ContactBlue = Color(0xFF0088FF)

// ContactCard — inset grouped card: 20pt above each card, corner ~27pt (measured from the capture).
@Composable
private fun ContactCard(u: Float, content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxWidth()
            .padding(top = (20f * u).dp)
            .background(ContactCardGray, RoundedCornerShape((27f * u).dp))
            .clip(RoundedCornerShape((27f * u).dp))
    ) {
        content()
    }
}

// ContactRow — 52pt row, 17pt text, 16pt inset.
@Composable
private fun ContactRow(label: String, color: Color, u: Float, onClick: () -> Unit) {
    val density = LocalDensity.current
    Box(
        Modifier.fillMaxWidth().height((52f * u).dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = (16f * u).dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(label, fontSize = with(density) { (17f * u).dp.toSp() }, color = color)
    }
}

// IosSwitch — iOS 26 switch: 63x28pt track (off #BABABC, on #34C759), white 38x24pt pill knob inset 2pt
// with a soft shadow, sliding over 200 ms. Off-state values sampled from the capture.
@Composable
private fun IosSwitch(on: Boolean, u: Float, onToggle: () -> Unit) {
    val t by animateFloatAsState(if (on) 1f else 0f, tween(200, easing = FastOutSlowInEasing), label = "iosSwitch")
    val track = lerp(Color(0xFFBABABC), Color(0xFF34C759), t)
    Box(
        Modifier.size((63f * u).dp, (28f * u).dp)
            .background(track, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .clickable(role = Role.Switch, onClick = onToggle)
            .semantics { contentDescription = "Hide Alerts" },
    ) {
        Box(
            Modifier.padding(start = ((2f + 21f * t) * u).dp, top = (2f * u).dp)
                .size((38f * u).dp, (24f * u).dp)
                .shadow((2f * u).dp, RoundedCornerShape(50))
                .background(Color.White, RoundedCornerShape(50))
        )
    }
}

// messageKeys — transcript items are addressed as "<route><KeySep><key>"; fixtures use "f:<text>",
// local sends use "s<stable ID>". Reactions and deletions are stored against these keys.
private const val KeySep = "\u0001"

private data class BubbleTarget(
    val route: String,
    val key: String,
    val text: String,
    val outgoing: Boolean,
    val bounds: Rect,
    val avatar: String,
)

// tapbackBar — the eight iOS reaction cells captured in the iOS 26.5 Simulator (heart, thumbs up,
// thumbs down, ha, exclamation, question mark, 😂, ❤️).
private val Tapbacks = listOf("♥", "👍", "👎", "HA", "‼", "?", "😂", "❤️")
private val StickerSet =
    listOf("😀", "😂", "😍", "🥳", "😎", "🤔", "👍", "🙏", "🎉", "❤️", "🔥", "✨", "🐶", "🐱", "🌸", "☕")
private val SampleGradients =
    listOf(
        listOf(Color(0xFF8BC6EC), Color(0xFF9599E2)),
        listOf(Color(0xFFF6D365), Color(0xFFFDA085)),
        listOf(Color(0xFF84FAB0), Color(0xFF8FD3F4)),
        listOf(Color(0xFFA18CD1), Color(0xFFFBC2EB)),
        listOf(Color(0xFF43E97B), Color(0xFF38F9D7)),
        listOf(Color(0xFFFA709A), Color(0xFFFEE140)),
        listOf(Color(0xFF30CFD0), Color(0xFF330867)),
        listOf(Color(0xFFFFECD2), Color(0xFFFCB69F)),
        listOf(Color(0xFF667EEA), Color(0xFF764BA2)),
        listOf(Color(0xFF96FBC4), Color(0xFFF9F586)),
        listOf(Color(0xFF2AF598), Color(0xFF009EFD)),
        listOf(Color(0xFFFDDB92), Color(0xFFD1FDFF)),
    )

private fun samplePhoto(index: Int) = Brush.linearGradient(SampleGradients[index % SampleGradients.size])

private fun toggled(list: ArrayList<String>, value: String) =
    ArrayList(if (value in list) list - value else list + value)

// bigEmojiMessage — iOS draws an emoji-only message large with no bubble (87 x 110.7pt capture).
private fun isBigEmoji(text: String) =
    text.isNotEmpty() &&
        text.length <= 8 &&
        text.all { Character.isSurrogate(it) || it == '‍' || it == '️' || it.code in 0x2600..0x27BF }

/**
 * Purpose: keep the original camera JPEG encoding with checked success and owned cleanup.
 * Invocation: importPhoto on IO; Contract: PhotoImport owns unpublished output; quality stays 90.
 * Verification: false encoder and file failures covered by host storage tests; camera needs Android.
 */
private fun saveBitmap(photo: PhotoImport, bitmap: Bitmap): String =
    photo.write { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }

/**
 * Purpose: preserve picked bytes while retaining unpublished-file ownership on failure.
 * Invocation: importPhoto on IO; Contract: null/denied input uses the existing Photos error dialog;
 * no image re-encoding or decoder changes. Verification: host stream tests; picker needs Android.
 */
private fun copyPicked(context: Context, photo: PhotoImport, uri: Uri): String =
    photo.write { output ->
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Photo input unavailable")
        input.use { source -> source.copyTo(output) }
        true
    }

private fun decodeSampled(path: String, max: Int): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= max && bounds.outHeight / (sample * 2) >= max) sample *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
        ?.asImageBitmap()
}

/**
 * messagePhoto — rounded 220x165dp photo in a sent message. Sources: "grad:N" sample tiles from
 * the Photos sheet, or an app-private file path from Camera / the system photo picker. Decoding
 * runs on IO; a gray "Photo" tile shows while loading or if the file is gone.
 */
@Composable
private fun MessageImage(source: String, modifier: Modifier) {
    val shape = RoundedCornerShape(18.dp)
    if (source.startsWith("grad:")) {
        Box(
            modifier
                .size(220.dp, 165.dp)
                .clip(shape)
                .background(samplePhoto(source.removePrefix("grad:").toIntOrNull() ?: 0))
                .semantics { contentDescription = "Photo" }
        )
    } else {
        val image = rememberPhoto(source, 720)
        Box(
            modifier.size(220.dp, 165.dp).clip(shape).background(CardGray),
            contentAlignment = Alignment.Center,
        ) {
            val bitmap = image
            if (bitmap != null)
                Image(bitmap, "Photo", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Text("Photo", color = Muted, fontSize = 13.sp)
        }
    }
}

/** reactionBadge — small white circle with the chosen tapback, pinned to a bubble's top corner. */
@Composable
private fun ReactionBadge(reaction: String, modifier: Modifier) {
    Box(
        modifier
            .size(30.dp)
            .controlShadow(CircleShape)
            .background(Color.White, CircleShape)
            .semantics { contentDescription = "Reaction $reaction" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            reaction,
            fontSize = if (reaction.first().isLetter()) 11.sp else 14.sp,
            fontWeight = FontWeight.Bold,
            color = Blue,
        )
    }
}

/**
 * selectModeRow — in select mode each bubble gets a round checkbox on the left (blue with a white
 * check when chosen), as in the iOS "More…" mode. Outside select mode it just shows the bubble.
 */
@Composable
private fun SelectRow(
    selecting: Boolean,
    selected: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (selecting)
            Box(
                Modifier.padding(end = 8.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (selected) Blue else Color.Transparent, CircleShape)
                    .border(1.5.dp, if (selected) Blue else Color(0xFFC7C7CC), CircleShape)
                    .clickable(role = Role.Checkbox, onClick = onToggle)
                    .semantics {
                        this.selected = selected
                        contentDescription = "Select message"
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Text("✓", color = Color.White, fontSize = 14.sp)
            }
        Box(Modifier.weight(1f)) { content() }
    }
}

/**
 * bubbleLongPressMenu — long-press a message: the screen dims, a white capsule reaction bar
 * (8 tapbacks) floats above the copied bubble, a round "+" opens a custom emoji reaction, and a
 * 250dp white menu card offers Copy, Translate, Select and More… (More… = select mode). Scale/fade
 * in over 200ms tween. Tap outside or Back to dismiss.
 */
/**
 * tapbackGlyph — one tapback as iOS 26 draws it in the picker: pink heart, yellow thumbs up,
 * orange-ish thumbs down, blue stacked "HA HA", red double-bang, purple "?", then recent emoji.
 * The stored reaction string is unchanged (Tapbacks list); only the rendering is iOS-coloured.
 */
@Composable
private fun TapbackGlyph(tapback: String, size: Dp) {
    when (tapback) {
        "♥" -> {
            val d = size * 0.6f
            Canvas(Modifier.size(d)) {
                val w = this.size.width
                val h = this.size.height
                val heart =
                    Path().apply {
                        moveTo(w / 2f, h * 0.92f)
                        cubicTo(w * -0.12f, h * 0.45f, w * 0.18f, h * -0.08f, w / 2f, h * 0.24f)
                        cubicTo(w * 0.82f, h * -0.08f, w * 1.12f, h * 0.45f, w / 2f, h * 0.92f)
                        close()
                    }
                drawPath(heart, Brush.verticalGradient(listOf(Color(0xFFFF9BD0), Color(0xFFFF4FA8))))
            }
        }
        "HA" ->
            Text(
                "HA\nHA",
                fontSize = (size.value * 0.3f).sp,
                lineHeight = (size.value * 0.3f).sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF2F9BFF),
                textAlign = TextAlign.Center,
            )
        "‼" -> Text("‼", fontSize = (size.value * 0.58f).sp, fontWeight = FontWeight.Black, color = Color(0xFFFF3B30))
        "?" -> Text("?", fontSize = (size.value * 0.58f).sp, fontWeight = FontWeight.Black, color = Color(0xFFA160F5))
        else -> Text(tapback, fontSize = (size.value * 0.5f).sp)
    }
}

/**
 * bubbleLongPressMenu — iOS 26 Messages long-press, measured from the simulator capture
 * msgrc-0017 (points on a 402pt-wide screen):
 *  - the pressed bubble stays EXACTLY where it was (same bounds, same face); the rest dims;
 *  - TapbackPickerBalloonView: a 64pt-tall capsule spanning x 10.9..386 (bubble side edge),
 *    ending 11pt above the bubble; 49pt cells with 44pt colour glyphs, horizontally scrollable
 *    (the 8th is cut off at the edge, as on iOS); under the bar's far end a round bump holding the
 *    gray grinning-face "Add custom emoji reaction" button (44pt) and two trailing thought dots
 *    (15.8pt, 7.9pt) — the balloon's tail;
 *  - the action card: 250x188, corner 34, aligned to the bubble's side edge, 29pt below the
 *    bubble (clears the "Delivered" line); four 42pt rows (Copy, Translate, Select, More…) with
 *    10pt top/bottom insets, icon centred 40pt in, label at 65pt;
 *  - if the card would run off the bottom (or the bar off the top) the whole group shifts.
 * Light mode colours (white balloon, light gray card). Fade+scale in over 200ms tween.
 */
@Composable
private fun BubbleMenu(
    target: BubbleTarget,
    current: String,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onCustom: () -> Unit,
    onAction: (String) -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val shown = remember { MutableTransitionState(false) }
    shown.targetState = true
    val density = LocalDensity.current
    val balloon = Color(0xFFEDEDEF) // sim 2026-12-08 msgrc-0016: bar and card both render #EDEDEF
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .zIndex(25f)
            .background(Color.Black.copy(alpha = 0.19f)) // msgrc-0016: white page dims to (206,205,210)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .semantics { paneTitle = "Message actions" }
    ) {
        val b = target.bounds
        val left = with(density) { b.left.toDp() }
        val top = with(density) { b.top.toDp() }
        val width = with(density) { b.width.toDp() }
        val height = with(density) { b.height.toDp() }
        val out = target.outgoing
        val barHeight = 64.dp
        // msgrc-0016 (2026-12-08, outgoing 'Bring the cake'): bar bottom 6pt above the bubble, card top
        // 17pt below the bubble's tail (just under the Delivered line).
        val barGap = 6.dp
        val menuGap = 17.dp
        val menuHeight = 188.dp
        val safeTop = with(density) { WindowInsets.safeDrawing.getTop(density).toDp() } + 8.dp
        val overflow = top + height + menuGap + menuHeight - (maxHeight - 24.dp)
        val shift =
            if (overflow > 0.dp) overflow
            else minOf(0.dp, top - barHeight - barGap - safeTop)
        val bubbleTop = top - shift
        val barTop = bubbleTop - barGap - barHeight
        // balloon spans from the far screen margin to the bubble's side edge
        val barLeft = if (out) 11.dp else maxOf(11.dp, left)
        val barRight = if (out) minOf(maxWidth - 11.dp, left + width) else maxWidth - 11.dp
        val barWidth = barRight - barLeft
        // the tail bump sits under the bar end AWAY from the bubble's side (left for outgoing)
        // msgrc-0016: the grin-face bump centre sits 29pt outside the bubble's inner edge (x 200pt for a
        // bubble starting at 229pt), clamped to stay under the bar.
        val bumpCx =
            if (out) (left - 29.dp).coerceIn(barLeft + 25.dp, barRight - 25.dp)
            else (left + width + 29.dp).coerceIn(barLeft + 25.dp, barRight - 25.dp)
        val bumpCy = barTop + barHeight + 14.dp
        val tailDir = if (out) -1f else 1f
        val cellW = maxWidth * (49f / 402f)
        AnimatedVisibility(
            visibleState = shown,
            enter =
                fadeIn(tween(200, easing = NavigationEase)) +
                    scaleIn(tween(200, easing = NavigationEase), initialScale = 0.92f),
        ) {
            Box(Modifier.fillMaxSize()) {
                // tapbackBalloon — tail dots + bump drawn first so the capsule merges over them
                Box(
                    Modifier.offset(x = bumpCx + (tailDir * 13.2f).dp - 7.9.dp, y = bumpCy + 19.6.dp - 7.9.dp)
                        .size(15.8.dp)
                        .controlShadow(CircleShape)
                        .background(balloon, CircleShape)
                )
                Box(
                    Modifier.offset(x = bumpCx + (tailDir * 22.1f).dp - 3.95.dp, y = bumpCy + 31.6.dp - 3.95.dp)
                        .size(7.9.dp)
                        .controlShadow(CircleShape)
                        .background(balloon, CircleShape)
                )
                Box(
                    Modifier.offset(x = bumpCx - 25.dp, y = bumpCy - 25.dp)
                        .size(50.dp)
                        .controlShadow(CircleShape)
                        .background(balloon, CircleShape)
                )
                Box(
                    Modifier.offset(x = barLeft, y = barTop)
                        .size(barWidth, barHeight)
                        .controlShadow(Capsule)
                        .background(balloon, Capsule)
                        .clip(Capsule)
                ) {
                    Row(
                        Modifier.fillMaxSize()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 7.6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Tapbacks.forEach { tapback ->
                            Box(
                                Modifier.size(width = cellW, height = barHeight)
                                    .clickable(role = Role.Button) { onReact(tapback) }
                                    .semantics { contentDescription = "React $tapback" },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (tapback == current)
                                    Box(Modifier.size(44.dp).background(Color(0xFFE5E5EA), CircleShape))
                                TapbackGlyph(tapback, 44.dp)
                            }
                        }
                    }
                }
                // re-paint the bump top over the capsule edge so they read as one balloon shape
                Box(
                    Modifier.offset(x = bumpCx - 20.dp, y = barTop + barHeight - 8.dp)
                        .size(40.dp, 12.dp)
                        .background(balloon)
                )
                Box(
                    Modifier.offset(x = bumpCx - 22.dp, y = bumpCy - 22.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onCustom)
                        .semantics { contentDescription = "Add custom emoji reaction" },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(26.dp)) {
                        val g = Color(0xFF8E8E93)
                        val r = size.minDimension / 2f
                        drawCircle(g, r * 0.9f, center, style = Stroke(r * 0.13f))
                        drawCircle(g, r * 0.11f, Offset(center.x - r * 0.32f, center.y - r * 0.22f))
                        drawCircle(g, r * 0.11f, Offset(center.x + r * 0.32f, center.y - r * 0.22f))
                        drawArc(
                            g,
                            0f,
                            180f,
                            true,
                            Offset(center.x - r * 0.48f, center.y - r * 0.12f),
                            Size(r * 0.96f, r * 0.8f),
                        )
                    }
                }
                // pressedBubbleCopy — same face, same size, same place as the original bubble.
                if (!out && target.avatar.isNotEmpty())
                    Box(Modifier.offset(x = left - 36.dp, y = bubbleTop + height - 28.dp)) {
                        Avatar(target.avatar, 28.dp)
                    }
                Box(Modifier.offset(x = left, y = bubbleTop).width(width)) {
                    BubbleFace(target.text, out, true, Modifier.width(width))
                }
                // actionMenuCard — 250x188 light card under the bubble, aligned to its side edge.
                val cardShape = RoundedCornerShape(34.dp)
                Column(
                    Modifier.offset(
                            x = if (out) maxOf(11.dp, left + width - 250.dp) else left,
                            y = bubbleTop + height + menuGap,
                        )
                        .width(250.dp)
                        .controlShadow(cardShape)
                        .background(Color(0xFFEDEDEF), cardShape)
                        .clip(cardShape)
                        .padding(vertical = 10.dp)
                ) {
                    listOf("copy" to "Copy", "translate" to "Translate", "select" to "Select", "more" to "More…")
                        .forEach { (icon, label) ->
                            Row(
                                Modifier.fillMaxWidth()
                                    .height(42.dp)
                                    .clickable(role = Role.Button) { onAction(label) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Spacer(Modifier.width(28.dp))
                                Symbol(icon, Ink)
                                Spacer(Modifier.width(13.dp))
                                Text(label, fontSize = 17.sp, color = Ink)
                            }
                        }
                }
            }
        }
    }
}

// plusDrawerApps — the seven iMessage apps in the captured order with their tile colours.
private val PlusApps =
    listOf(
        Triple("Camera", "◉", Color(0xFF1C1C1E)),
        Triple("Photos", "✿", Color(0xFFFF9F0A)),
        Triple("Stickers", "☾", Color(0xFFAF52DE)),
        Triple("Apple Cash", "$", Color(0xFF3A3A3C)),
        Triple("Audio", "≋", Color(0xFFFF9500)),
        Triple("#images", "#", Color(0xFFFF3B30)),
        Triple("Check In", "✓", Color(0xFFFFCC00)),
    )

/**
 * plusAppsDrawer — tap the round "+" left of the composer: a 320dp frosted-glass popover grows
 * from the bottom-left (220ms in / 160ms out) over a whitened chat, listing seven 66dp app rows
 * with coloured round icons. Back or tap outside closes it.
 */
@Composable
private fun PlusDrawer(
    backdrop: Backdrop,
    visible: Boolean,
    onDismiss: () -> Unit,
    onApp: (String) -> Unit,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    BackHandler(visible, onDismiss)
    if (!(state.currentState || state.targetState || !state.isIdle)) return
    Box(Modifier.fillMaxSize().zIndex(12f)) {
        Box(
            Modifier.fillMaxSize()
                .background(Color.White.copy(alpha = 0.35f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .semantics { contentDescription = "Dismiss apps" }
        )
        AnimatedVisibility(
            visibleState = state,
            // iOS 022 tree: card x=10, top 373pt, bottom ~828pt (overlaps the composer, clips the last row).
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 46.dp),
            enter =
                fadeIn(tween(220, easing = NavigationEase)) +
                    scaleIn(
                        tween(220, easing = NavigationEase),
                        initialScale = 0.6f,
                        transformOrigin = TransformOrigin(0f, 1f),
                    ),
            exit =
                fadeOut(tween(160, easing = NavigationEase)) +
                    scaleOut(
                        tween(160, easing = NavigationEase),
                        targetScale = 0.6f,
                        transformOrigin = TransformOrigin(0f, 1f),
                    ),
        ) {
            Glass(
                backdrop,
                Modifier.width(320.dp).height(455.dp).semantics { paneTitle = "Apps" },
                shape = RoundedCornerShape(44.dp),
                frosted = true,
            ) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 21.dp, bottom = 10.dp)) {
                    PlusApps.forEach { (name, glyph, color) ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable(enabled = visible, role = Role.Button) { onApp(name) }
                                .height(66.dp)
                                .padding(start = 35.dp, end = 16.dp), // iOS: icon centre x 54 in card, label x 99
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(38.dp).background(color, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(glyph, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(26.dp))
                            Text(name, fontSize = 24.sp, color = Ink) // iOS label frame 28.7pt tall = 24pt text
                        }
                    }
                }
            }
        }
    }
}

/**
 * photosSheet — white bottom sheet (62% height, 26dp top corners) sliding up over a dimmed chat
 * (320ms in / 240ms out). Top: gray grabber, Photos | Collections segmented tabs, search and close
 * buttons. Photos: 3-column grid, first cell "All Photos…" opens the phone's photo picker, the rest
 * are sample tiles that send immediately. Stickers mode shows a 4-column emoji grid.
 */
@Composable
private fun PhotoSheet(
    mode: String,
    onPick: (String) -> Unit,
    onBrowse: () -> Unit,
    onDismiss: () -> Unit,
) {
    val state = remember { MutableTransitionState(false) }
    state.targetState = mode.isNotEmpty()
    var shownMode by remember { mutableStateOf("Photos") }
    if (mode.isNotEmpty()) shownMode = mode
    var tab by remember { mutableStateOf("Photos") }
    BackHandler(mode.isNotEmpty(), onDismiss)
    if (!(state.currentState || state.targetState || !state.isIdle)) return
    Box(Modifier.fillMaxSize().zIndex(20f)) {
        AnimatedVisibility(
            visibleState = state,
            enter = fadeIn(tween(320)),
            exit = fadeOut(tween(240)),
        ) {
            Box(
                Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.2f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
            )
        }
        AnimatedVisibility(
            visibleState = state,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(320, easing = NavigationEase)) { it },
            exit = slideOutVertically(tween(240, easing = NavigationEase)) { it },
        ) {
            Column(
                Modifier.fillMaxWidth()
                    .fillMaxHeight(0.62f)
                    .background(Color.White, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {}
                    .navigationBarsPadding()
                    .semantics { paneTitle = shownMode }
            ) {
                Box(
                    Modifier.padding(top = 8.dp)
                        .align(Alignment.CenterHorizontally)
                        .size(36.dp, 5.dp)
                        .background(Color(0xFFC7C7CC), Capsule)
                        .semantics { contentDescription = "Sheet Grabber" }
                )
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (shownMode == "Photos") {
                        Row(Modifier.background(CardGray, Capsule).padding(3.dp)) {
                            listOf("Photos", "Collections").forEach { name ->
                                Text(
                                    name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Ink,
                                    modifier =
                                        Modifier.clip(Capsule)
                                            .background(
                                                if (tab == name) Color.White else Color.Transparent,
                                                Capsule,
                                            )
                                            .clickable(role = Role.Tab) { tab = name }
                                            .padding(horizontal = 16.dp, vertical = 7.dp),
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Box(
                            Modifier.size(40.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onBrowse)
                                .semantics { contentDescription = "Search" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Symbol("search")
                        }
                    } else
                        Text(
                            "Stickers",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                    Box(
                        Modifier.size(40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics { contentDescription = "Close" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Symbol("close")
                    }
                }
                if (shownMode == "Stickers")
                    LazyVerticalGrid(
                        GridCells.Fixed(4),
                        Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(12.dp),
                    ) {
                        items(StickerSet.size) { index ->
                            Box(
                                Modifier.aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.Button) { onPick(StickerSet[index]) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(StickerSet[index], fontSize = 40.sp)
                            }
                        }
                    }
                else if (tab == "Collections")
                    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
                        listOf("Recents", "Favorites", "Screenshots", "All Photos on this phone").forEach {
                            name ->
                            Text(
                                name,
                                fontSize = 17.sp,
                                color = Ink,
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .clickable(role = Role.Button) {
                                            if (name.startsWith("All")) onBrowse() else tab = "Photos"
                                        }
                                        .padding(horizontal = 20.dp, vertical = 15.dp),
                            )
                        }
                    }
                else
                    LazyVerticalGrid(
                        GridCells.Fixed(3),
                        Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        item {
                            Box(
                                Modifier.aspectRatio(1f)
                                    .background(CardGray)
                                    .clickable(role = Role.Button, onClick = onBrowse),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("All Photos…", fontSize = 13.sp, color = Blue)
                            }
                        }
                        items(SampleGradients.size) { index ->
                            Box(
                                Modifier.aspectRatio(1f)
                                    .background(samplePhoto(index))
                                    .clickable(role = Role.Button) { onPick("img:grad:$index") }
                                    .semantics { contentDescription = "Sample photo ${index + 1}" }
                            )
                        }
                    }
            }
        }
    }
}

/**
 * conversationSwipeRow — drag a conversation left to reveal two 50dp round buttons: purple bell
 * (Hide/Show Alerts) and red trash (Delete; blue Recover in Recently Deleted); drag it right to reveal
 * one blue "Mark as Unread/Read" button. Releasing past half snaps open (130dp left / 70dp right),
 * otherwise closes; 220ms tween. Only one row stays open at a time. While moved, the row turns into a
 * light-gray (#E5E5EA) rounded card. Measured from iOS captures art/.../002_E_swipe_left and
 * 004_E_swipe_right (3px per pt): 50pt buttons, 10pt gaps/margins, purple #6155F5, red #FF383C,
 * blue #0088FF, reveal 130pt / 70pt (item 12 screen pass, 2026-12-07).
 */
@Composable
private fun SwipeRow(
    open: Boolean,
    muted: Boolean,
    restoring: Boolean,
    onOpen: (Boolean) -> Unit,
    onMute: () -> Unit,
    onTrash: () -> Unit,
    unread: Boolean = false,
    onUnread: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val reveal = with(LocalDensity.current) { 130.dp.toPx() }
    val lead = with(LocalDensity.current) { 70.dp.toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var leading by remember { mutableStateOf(false) } // which side is open
    LaunchedEffect(open) {
        offset.animateTo(if (!open) 0f else if (leading) lead else -reveal, tween(220, easing = NavigationEase))
    }
    Box(Modifier.fillMaxWidth().clipToBounds()) {
        Row(
            Modifier.matchParentSize().padding(end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SwipeAction(
                if (muted) "🔔" else "🔕",
                if (muted) "Show Alerts" else "Hide Alerts",
                Color(0xFF6155F5),
                onMute,
            )
            SwipeAction("", if (restoring) "Recover" else "Delete", if (restoring) Blue else Color(0xFFFF383C), onTrash)
        }
        // leadingSwipeAction — blue round "Mark as Unread" button revealed by dragging the row right.
        Row(
            Modifier.matchParentSize().padding(start = 10.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SwipeAction("", if (unread) "Mark as Read" else "Mark as Unread", Color(0xFF0088FF), onUnread, symbol = "unread")
        }
        Box(
            Modifier.offset { IntOffset(offset.value.roundToInt(), 0) }
                // swipedRowCard — light-gray rounded card under the row while it is moved (iOS).
                .drawBehind {
                    if (offset.value != 0f)
                        drawRoundRect(Color(0xFFE5E5EA), cornerRadius = CornerRadius(24.dp.toPx()))
                    else drawRect(Color.White) // covers the swipe buttons at rest
                }
                .pointerInput(Unit) {
                    fun settle() {
                        val trailingOpen = offset.value < -reveal / 2
                        val leadingOpen = offset.value > lead / 2
                        leading = leadingOpen
                        onOpen(trailingOpen || leadingOpen)
                        scope.launch {
                            offset.animateTo(
                                if (trailingOpen) -reveal else if (leadingOpen) lead else 0f,
                                tween(220, easing = NavigationEase),
                            )
                        }
                    }
                    detectHorizontalDragGestures(onDragEnd = { settle() }, onDragCancel = { settle() }) {
                        change,
                        drag ->
                        change.consume()
                        scope.launch { offset.snapTo((offset.value + drag).coerceIn(-reveal * 1.25f, lead * 1.25f)) }
                    }
                }
        ) {
            content()
        }
    }
}

@Composable
private fun SwipeAction(glyph: String, label: String, color: Color, onClick: () -> Unit, symbol: String = "trash") {
    Box(
        Modifier.size(50.dp)
            .background(color, CircleShape)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (glyph.isEmpty()) Symbol(symbol, Color.White) else Text(glyph, fontSize = 20.sp)
    }
}

/**
 * conversationLongPressMenu — long-press a conversation row or pinned avatar: the inbox dims, a
 * white rounded preview card (avatar, name, last message) appears — tap it to open the chat — and a
 * 250dp menu card below offers Pin/Unpin, Mark as Unread/Read, Hide/Show Alerts and red Delete
 * (Recover in Recently Deleted).
 */
@Composable
private fun RowMenu(
    person: Conversation,
    pinned: Boolean,
    unread: Boolean,
    muted: Boolean,
    deleted: Boolean,
    onOpen: () -> Unit,
    onAction: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val shown = remember { MutableTransitionState(false) }
    shown.targetState = true
    Box(
        Modifier.fillMaxSize()
            .zIndex(25f)
            .background(Color(0xFF15152E).copy(alpha = 0.19f)) // iOS dim: white list -> #CECED2
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            )
            .semantics { paneTitle = "Conversation actions" },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visibleState = shown,
            enter =
                fadeIn(tween(200, easing = NavigationEase)) +
                    scaleIn(tween(200, easing = NavigationEase), initialScale = 0.9f),
        ) {
            // rowMenuLayout — iOS 005_E_rowmenu_open: tall preview from 21pt under the status bar (16pt side
            // margins, ~38pt corners) down to 17pt above a 250pt #EFEFF2 menu card (corner 29, no dividers,
            // icon + label rows ~44pt) that ends 22pt above the home indicator.
            Column(
                Modifier.fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = 16.dp, end = 16.dp, top = 21.dp, bottom = 22.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .weight(1f)
                        .controlShadow(RoundedCornerShape(38.dp))
                        .background(Color.White, RoundedCornerShape(38.dp))
                        .clip(RoundedCornerShape(38.dp))
                        .clickable(role = Role.Button, onClick = onOpen)
                        .semantics { contentDescription = "Open ${person.name}" }
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(person.avatar, 36.dp, person.name.length)
                        Text(
                            person.name,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Incoming("", person.avatar, person.preview)
                }
                Spacer(Modifier.height(17.dp))
                Column(
                    Modifier.width(250.dp)
                        .controlShadow(RoundedCornerShape(29.dp))
                        .background(Color(0xFFEFEFF2), RoundedCornerShape(29.dp))
                        .clip(RoundedCornerShape(29.dp))
                        .padding(vertical = 6.dp)
                ) {
                    listOf(
                            Triple(if (pinned) "Unpin" else "Pin", "pin", "pin"),
                            Triple(if (unread) "Mark as Read" else "Mark as Unread", "unread", "unread"),
                            Triple(if (muted) "Show Alerts" else "Hide Alerts", "mute", "bellslash"),
                            Triple(if (deleted) "Recover" else "Delete", "delete", "trash"),
                        )
                        .forEach { (label, action, icon) ->
                            val tint = if (action == "delete" && !deleted) Red else Ink
                            Row(
                                Modifier.fillMaxWidth()
                                    .height(44.dp)
                                    .clickable(role = Role.Button) { onAction(action) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Spacer(Modifier.width(25.dp))
                                Box(Modifier.size(22.dp)) { Symbol(icon, tint) }
                                Spacer(Modifier.width(15.dp))
                                Text(label, fontSize = 17.sp, color = tint)
                            }
                        }
                }
            }
        }
    }
}

/** First frame of a video (app file path or content:// / https:// uri), or null. Runs on IO. */
private fun videoFrame(context: Context, source: String): ImageBitmap? =
    try {
        MediaMetadataRetriever().use { r ->
            if (source.contains("://")) r.setDataSource(context, Uri.parse(source)) else r.setDataSource(source)
            r.getFrameAtTime(0)?.asImageBitmap()
        }
    } catch (error: Exception) {
        null
    }

/** Length of an audio/video file in ms (0 if unknown). Runs on IO. */
private fun mediaDurationMs(context: Context, source: String): Int =
    try {
        MediaMetadataRetriever().use { r ->
            if (source.contains("://")) r.setDataSource(context, Uri.parse(source)) else r.setDataSource(source)
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull() ?: 0
        }
    } catch (error: Exception) {
        0
    }

/**
 * messageVideo — rounded 220x165dp video tile in a message ("vid:<path or uri>", sent or received):
 * first frame as the picture, a dark round play button with a white triangle in the middle. Tapping
 * the play button opens a black full-screen player (VideoView); tapping the black area closes it.
 * Status: compile-only, not seen on a device.
 */
@Composable
private fun MessageVideo(source: String, modifier: Modifier) {
    val context = LocalContext.current
    var playing by remember { mutableStateOf(false) }
    val frame by
        produceState<ImageBitmap?>(null, source) {
            value = withContext(Dispatchers.IO) { videoFrame(context, source) }
        }
    Box(
        modifier
            .size(220.dp, 165.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF2C2C2E))
            .semantics { contentDescription = "Video" },
        contentAlignment = Alignment.Center,
    ) {
        frame?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        // videoPlayButton — 46dp dark translucent circle with a white play triangle, centre of the tile
        Box(
            Modifier.size(46.dp)
                .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                .clickable(role = Role.Button) { playing = true },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(18.dp)) {
                drawPath(
                    Path().apply {
                        moveTo(size.width * 0.2f, 0f)
                        lineTo(size.width, size.height / 2f)
                        lineTo(size.width * 0.2f, size.height)
                        close()
                    },
                    Color.White,
                )
            }
        }
    }
    if (playing)
        Dialog(onDismissRequest = { playing = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            // videoPlayer — black full-screen page, the video centred; tap anywhere to close
            Box(
                Modifier.fillMaxSize().background(Color.Black).clickable { playing = false },
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            if (source.contains("://")) setVideoURI(Uri.parse(source)) else setVideoPath(source)
                            setOnPreparedListener { start() }
                            setOnCompletionListener { playing = false }
                            setOnErrorListener { _, _, _ ->
                                playing = false
                                true
                            }
                        }
                    },
                    onRelease = { it.stopPlayback() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
}

/**
 * voiceBubble — iOS-style audio message ("voice:<path or uri>", sent or received): a normal bubble
 * (blue outgoing / light gray incoming, same tail) holding a small play/pause glyph, 26 rounded
 * waveform bars (the played part full colour, the rest faded) and the time left ("0:07").
 * Plays with MediaPlayer (prepared off the main thread); stops when it ends or leaves the screen.
 * The bar heights are a fixed pattern from the file name, not the real audio shape.
 * Status: compile-only, not heard on a device.
 */
@Composable
private fun VoiceBubble(source: String, outgoing: Boolean, tail: Boolean, modifier: Modifier) {
    val context = LocalContext.current
    val fg = if (outgoing) Color.White else Ink
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var ready by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    val durationMs by
        produceState(0, source) { value = withContext(Dispatchers.IO) { mediaDurationMs(context, source) } }
    fun stop() {
        player?.release()
        player = null
        ready = false
        progress = 0f
    }
    fun start() {
        val p = MediaPlayer()
        try {
            if (source.contains("://")) p.setDataSource(context, Uri.parse(source)) else p.setDataSource(source)
            p.setOnPreparedListener {
                ready = true
                it.start()
            }
            p.setOnCompletionListener { stop() }
            p.setOnErrorListener { _, _, _ ->
                stop()
                true
            }
            p.prepareAsync()
            player = p
        } catch (error: Exception) {
            p.release()
        }
    }
    DisposableEffect(source) { onDispose { stop() } }
    LaunchedEffect(player, ready) {
        val p = player ?: return@LaunchedEffect
        while (ready && player === p) {
            progress = p.currentPosition.toFloat() / p.duration.coerceAtLeast(1)
            delay(50)
        }
    }
    val seed = source.hashCode()
    val leftSec = ((durationMs * (1f - progress)) / 1000f).toInt().coerceAtLeast(0)
    Row(
        modifier
            .background(
                if (outgoing) Blue else Color(0xFFECECEE),
                MessageBubbleShape(outgoing = outgoing, tail = tail),
            )
            .padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp + if (tail) MessageTailDrop else 0.dp)
            .semantics { contentDescription = "Voice message" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // voicePlayButton — 28dp tap area: play triangle, or two pause bars while playing
        Box(
            Modifier.size(28.dp).clickable(role = Role.Button) { if (player != null) stop() else start() },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(13.dp)) {
                if (player != null) {
                    drawRect(fg, Offset(size.width * 0.1f, 0f), Size(size.width * 0.28f, size.height))
                    drawRect(fg, Offset(size.width * 0.62f, 0f), Size(size.width * 0.28f, size.height))
                } else
                    drawPath(
                        Path().apply {
                            moveTo(size.width * 0.1f, 0f)
                            lineTo(size.width, size.height / 2f)
                            lineTo(size.width * 0.1f, size.height)
                            close()
                        },
                        fg,
                    )
            }
        }
        Spacer(Modifier.width(6.dp))
        // voiceWaveform — 26 rounded vertical bars
        Canvas(Modifier.size(width = 118.dp, height = 24.dp)) {
            val n = 26
            val w = size.width / n
            for (i in 0 until n) {
                val h = (0.25f + 0.75f * (((seed ushr (i % 29)) and 7) / 7f)) * size.height
                drawRoundRect(
                    fg.copy(alpha = if ((i + 0.5f) / n <= progress) 1f else 0.45f),
                    Offset(i * w + w * 0.2f, (size.height - h) / 2f),
                    Size(w * 0.6f, h),
                    CornerRadius(w * 0.3f),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text("%d:%02d".format(leftSec / 60, leftSec % 60), color = fg, fontSize = 13.sp)
    }
}

/**
 * bubbleFace — the coloured message bubble itself (cyan outgoing / light gray incoming with a curved
 * tail), a photo, or a large bubble-less emoji. Shared by the transcript and the long-press copy so
 * both render identically.
 */
@Composable
private fun BubbleFace(text: String, outgoing: Boolean, tail: Boolean, modifier: Modifier) {
    when {
        // media bodies work in both directions (received photos/videos/voice come from the data source)
        text.startsWith("img:") -> MessageImage(text.removePrefix("img:"), modifier)
        text.startsWith("vid:") -> MessageVideo(text.removePrefix("vid:"), modifier)
        text.startsWith("voice:") -> VoiceBubble(text.removePrefix("voice:"), outgoing, tail, modifier)
        isBigEmoji(text) -> Text(text, fontSize = 56.sp, modifier = modifier)
        outgoing ->
            Text(
                text,
                color = Color.White,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                modifier =
                    modifier
                        .widthIn(min = 44.dp)
                        .background(Blue, MessageBubbleShape(outgoing = true, tail = tail))
                        .padding(
                            start = 15.dp,
                            end = 15.dp,
                            top = 11.dp,
                            bottom = 11.dp + if (tail) MessageTailDrop else 0.dp,
                        ),
            )
        else ->
            Text(
                text,
                color = Ink,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                modifier =
                    modifier
                        .widthIn(min = 44.dp)
                        .background(Color(0xFFECECEE), MessageBubbleShape(outgoing = false, tail = tail))
                        .padding(
                            start = 14.dp,
                            end = 14.dp,
                            top = 10.dp,
                            bottom = 10.dp + if (tail) MessageTailDrop else 0.dp,
                        ),
            )
    }
}

/**
 * newMessageSheet — iOS 26 "New Message" compose sheet. Measured from the light-mode simulator
 * capture art2/Pro-light/003_B_smsurl_open (+ its _tree.txt), points on a 402x874 screen:
 *  - sheet top at the status-bar edge (y 62) with 38pt top corners; the list behind dims;
 *  - header: centred semibold 17pt "New Message" and a 44pt white shadowed circle X (Cancel)
 *    at the right, both centred 38pt below the sheet top;
 *  - "To:" capsule 48pt tall, x 16..386, top 80pt below the sheet top, gray "To:" label;
 *  - gray two-line "Text Message • SMS" / lock "Encrypted" centred under it;
 *  - entry bar pinned above the keyboard: 40pt "+" circle (disabled until a recipient exists)
 *    12pt from a capsule field with a mic, which becomes a blue send arrow once text is typed.
 * Sending opens the conversation with the message appended. Slides up over 350ms (tween).
 * NOT in the captures (our layout): the matching-contacts list shown under To: while typing.
 */
@Composable
private fun NewMessageSheet(
    visible: Boolean,
    to: String,
    body: String,
    names: List<String>,
    onTo: (String) -> Unit,
    onBody: (String) -> Unit,
    onClose: () -> Unit,
    onSend: () -> Unit,
) {
    BackHandler(visible, onBack = onClose)
    val field = Color(0xFFFCFCFC)
    val gray = Color(0xFF8A8A8E)
    AnimatedVisibility(
        visible,
        enter = fadeIn(tween(350, easing = NavigationEase)),
        exit = fadeOut(tween(250)),
        modifier = Modifier.zIndex(30f),
    ) {
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.2f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                )
        )
    }
    AnimatedVisibility(
        visible,
        enter = slideInVertically(tween(350, easing = NavigationEase)) { it },
        exit = slideOutVertically(tween(250, easing = ContactCloseEase)) { it },
        modifier = Modifier.zIndex(31f),
    ) {
        val focus = remember { FocusRequester() }
        val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
        // iOS opens New Message with the keyboard already up under the To: field.
        LaunchedEffect(Unit) {
            focus.requestFocus()
            keyboard?.show()
        }
        val ready = to.isNotBlank()
        Column(
            Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .clip(RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp))
                .background(Color.White)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .imePadding()
                .navigationBarsPadding()
                .semantics { paneTitle = "New Message" }
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 16.dp, start = 16.dp, end = 16.dp).height(44.dp)) {
                Text(
                    "New Message",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black,
                    modifier = Modifier.align(Alignment.Center),
                )
                Box(
                    Modifier.align(Alignment.CenterEnd)
                        .size(44.dp)
                        .controlShadow(CircleShape)
                        .background(Color.White, CircleShape)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onClose)
                        .semantics { contentDescription = "Cancel" },
                    contentAlignment = Alignment.Center,
                ) {
                    Symbol("close", Ink)
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .height(48.dp)
                    .controlShadow(Capsule)
                    .background(field, Capsule)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("To:", fontSize = 17.sp, color = gray)
                Spacer(Modifier.width(6.dp))
                BasicTextField(
                    value = to,
                    onValueChange = onTo,
                    modifier = Modifier.weight(1f).focusRequester(focus).semantics { contentDescription = "To:" },
                    textStyle = TextStyle(color = Ink, fontSize = 17.sp),
                    singleLine = true,
                    cursorBrush = Brush.verticalGradient(listOf(Blue, Blue)),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
            }
            val typed = to.trim()
            val matches =
                if (typed.isEmpty()) emptyList()
                else names.filter { it.contains(typed, ignoreCase = true) && !it.equals(typed, ignoreCase = true) }.take(6)
            if (matches.isNotEmpty())
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    matches.forEach { name ->
                        Text(
                            name,
                            fontSize = 17.sp,
                            color = Ink,
                            modifier =
                                Modifier.fillMaxWidth()
                                    .clickable(role = Role.Button) { onTo(name) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            else {
                Spacer(Modifier.height(19.dp))
                Text(
                    "Text Message • SMS",
                    fontSize = 13.sp,
                    color = gray,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(width = 9.dp, height = 12.dp)) {
                        val w = size.width
                        drawArc(
                            gray,
                            180f,
                            180f,
                            false,
                            Offset(w * 0.18f, 0f),
                            Size(w * 0.64f, size.height * 0.7f),
                            style = Stroke(w * 0.16f),
                        )
                        drawRoundRect(
                            gray,
                            Offset(0f, size.height * 0.42f),
                            Size(w, size.height * 0.58f),
                            CornerRadius(w * 0.18f),
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("Encrypted", fontSize = 13.sp, color = gray)
                }
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(40.dp)
                        .controlShadow(CircleShape)
                        .background(field, CircleShape)
                        .semantics { contentDescription = if (ready) "add" else "add, disabled" },
                    contentAlignment = Alignment.Center,
                ) {
                    Symbol("add", if (ready) Muted else Color(0xFFC7C7CC))
                }
                Row(
                    Modifier.weight(1f)
                        .heightIn(min = 40.dp)
                        .controlShadow(Capsule)
                        .background(field, Capsule)
                        .padding(start = 11.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Input(
                        body,
                        onBody,
                        "",
                        Modifier.weight(1f).padding(vertical = 9.dp),
                        onSend = { if (ready && body.isNotBlank()) onSend() },
                    )
                    if (body.isBlank())
                        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { Symbol("mic", Muted) }
                    else
                        Box(
                            Modifier.size(32.dp)
                                .clip(CircleShape)
                                .clickable(enabled = ready, role = Role.Button, onClick = onSend)
                                .semantics { contentDescription = "Send" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Symbol("send", Blue)
                        }
                }
            }
        }
    }
}
