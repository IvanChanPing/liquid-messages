package dev.liquid.messages

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Purpose: one discoverable catalog for live optics and reset defaults. Invocation: renderer,
 * sliders and persistence share these keys. Contract: finite values only; alpha is 0..1. Dp slider
 * ranges are useful editing scales, not renderer limits: the numeric field accepts larger finite
 * values. Lens geometry is additionally clamped to the actual shape by Glass. Switches are 0/1.
 * Native shadow/blur sizing is limited by the available display extent before rendering, so an
 * extreme typed value cannot request an unbounded offscreen allocation. Visual: separate
 * Controls/Menu profiles retain the milder defaults. Verification: source-only; check extremes,
 * reset and persisted profiles on the compiled app.
 */
internal enum class GlassSetting(
    val label: String,
    val controlDefault: Float,
    val menuDefault: Float = controlDefault,
    val sliderMax: Float,
    val fraction: Boolean = false,
    val toggle: Boolean = false,
    val unit: String = "dp",
) {
    Refraction("Refraction", 14f, 18f, 64f),
    Band("Refraction band", 10f, 12f, 32f),
    Blur("Blur", 3f, 6f, 32f),
    Tint("White tint", .18f, .42f, 1f, fraction = true),
    Opacity("Backdrop opacity", .78f, sliderMax = 1f, fraction = true),
    ShadowOpacity("Shadow opacity", .18f, sliderMax = 1f, fraction = true),
    ShadowBlur("Shadow softness", 10f, sliderMax = 32f),
    ShadowOffset("Shadow below", 3f, sliderMax = 16f),
    HighlightOpacity("Rim opacity", 1f, sliderMax = 1f, fraction = true),
    HighlightWidth("Rim width", .5f, sliderMax = 4f),
    HighlightBlur("Rim softness", .25f, sliderMax = 8f),
    ColorSplit("Color separation", 0f, sliderMax = 1f, toggle = true),
    Depth("Depth boost", 0f, sliderMax = 1f, toggle = true),
    // contactCardMorph hooks (read from the Controls profile).
    ContactOpenMs("Contact open time", 250f, sliderMax = 1500f, unit = "ms"),
    ContactCloseMs("Contact close time", 260f, sliderMax = 1500f, unit = "ms"),
    ContactStartScale("Contact start width", .42f, sliderMax = 1f, fraction = true),
    ContactCorner("Contact card corners", 70f, sliderMax = 120f), // iOS photo run 47720718002 @124.20s: circle fit ~90px@2x = ~70pt on a ~232pt card
    ContactStepped("Contact stepped growth", 0f, sliderMax = 1f, toggle = true);

    fun key(menu: Boolean) = "${if (menu) "menu" else "controls"}.$name"

    fun default(menu: Boolean) = if (menu) menuDefault else controlDefault

    fun valid(value: Float) =
        value.isFinite() && value >= 0f && (!(fraction || toggle) || value <= 1f)
}

internal data class GlassTuning(
    val values: Map<String, Float> = emptyMap(),
    val ready: Boolean = false,
    val status: String = "Loading settings…",
) {
    fun value(setting: GlassSetting, menu: Boolean = false): Float =
        values[setting.key(menu)] ?: setting.default(menu)
}

internal val LocalGlassTuning = compositionLocalOf { GlassTuning() }
internal val LocalGlassExtent = compositionLocalOf { 1f }
private val LocalGlassStore =
    staticCompositionLocalOf<GlassTuningStore> { error("Missing glass settings owner") }
private val Context.glassPreferences by preferencesDataStore(name = "liquid_glass")

/**
 * Purpose: immediate preview plus durable preferences across recreation/relaunch. Invocation:
 * application singleton loaded by GlassTuningProvider; UI calls change/reset/retry. Contract: only
 * application Context is retained. DataStore and serial writes run on IO; conflated pending
 * snapshots preserve the newest edit without an unbounded queue. Writes survive panel/activity
 * disposal. Editing waits for loading; failed reads never overwrite stored data. A failed write
 * retains live values and exposes Retry. Completion cannot mark a newer edit Saved. No network,
 * permissions or diagnostic logging. Visual: Loading/Saving/Saved/error status in the panel.
 * Verification: source review only; device relaunch and write-failure checks remain pending.
 */
internal class GlassTuningStore private constructor(context: Context) {
    private val preferences = context.applicationContext.glassPreferences
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val state = MutableStateFlow(GlassTuning())
    private val pending = Channel<Map<String, Float>>(Channel.CONFLATED)

    init {
        load()
        scope.launch {
            for (values in pending) {
                try {
                    preferences.edit { saved ->
                        for (menu in listOf(false, true)) for (setting in GlassSetting.entries) {
                            val key = floatPreferencesKey(setting.key(menu))
                            val value = values[setting.key(menu)]
                            if (value == null) saved.remove(key) else saved[key] = value
                        }
                    }
                    state.update { if (it.values == values) it.copy(status = "Saved") else it }
                } catch (error: IOException) {
                    state.update {
                        if (it.values == values) it.copy(status = "Couldn't save settings. Retry.")
                        else it
                    }
                }
            }
        }
    }

    private fun load() {
        state.update { it.copy(status = "Loading settings…") }
        scope.launch {
            try {
                val saved = preferences.data.first()
                val values = buildMap {
                    for (menu in listOf(false, true)) for (setting in GlassSetting.entries) {
                        val value = saved[floatPreferencesKey(setting.key(menu))]
                        if (value != null && setting.valid(value)) put(setting.key(menu), value)
                    }
                }
                state.value = GlassTuning(values, ready = true, status = "Saved")
            } catch (error: IOException) {
                state.update { it.copy(status = "Couldn't load settings. Retry.") }
            }
        }
    }

    fun change(setting: GlassSetting, menu: Boolean, value: Float) {
        if (!state.value.ready || !setting.valid(value)) return
        publish(state.value.values + (setting.key(menu) to value))
    }

    fun reset(menu: Boolean) {
        if (state.value.ready)
            publish(state.value.values - GlassSetting.entries.map { it.key(menu) }.toSet())
    }

    private fun publish(values: Map<String, Float>) {
        state.value = GlassTuning(values, ready = true, status = "Saving…")
        check(pending.trySend(values).isSuccess)
    }

    fun retry() {
        if (state.value.ready) publish(state.value.values)
        else if (state.value.status.startsWith("Couldn't")) load()
    }

    companion object {
        private var instance: GlassTuningStore? = null

        @Synchronized
        fun get(context: Context): GlassTuningStore =
            instance ?: GlassTuningStore(context).also { instance = it }
    }
}

/**
 * Purpose: publish live settings to every production glass/shadow consumer. Invocation: launcher
 * above MessagesApp. Contract: Compose collection ends on disposal; the singleton owns persistence,
 * never an Activity. The available display extent bounds native effect allocation before dp→px
 * conversion, including very large numeric input. Visual: defaults remain visible while loading.
 * Verification: source-only.
 */
@Composable
internal fun GlassTuningProvider(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    val store = remember(context) { GlassTuningStore.get(context) }
    val tuning by store.state.collectAsState()
    val configuration = LocalConfiguration.current
    val extent = maxOf(configuration.screenWidthDp, configuration.screenHeightDp, 1).toFloat()
    CompositionLocalProvider(
        LocalGlassTuning provides tuning,
        LocalGlassExtent provides extent,
        LocalGlassStore provides store,
        content = content,
    )
}

/**
 * Purpose: tune real glass without another rebuild. Invocation: Message filters → Liquid Glass.
 * Contract: in-tree opaque panel intercepts input and Back; retains inbox state underneath. Preview
 * capture includes only the sample avatar/text, never Glass. Profiles are independent; Reset resets
 * only the selected profile. Sliders and numeric inputs share the same live/persisted values.
 * Visual: top Done button, Controls/Menu tabs, fixed avatar/text preview, scrollable labeled
 * sliders and switches, visible save status and Retry on errors. Verification: pending compiled
 * phone UI, profile switching, rotation/relaunch, large fonts, zero lens and resetting while
 * saving.
 */
@Composable
internal fun GlassTuningPanel(onClose: () -> Unit) {
    val tuning = LocalGlassTuning.current
    val store = LocalGlassStore.current
    var menu by rememberSaveable { mutableStateOf(false) }
    BackHandler(onBack = onClose)
    Column(
        Modifier.fillMaxSize()
            .zIndex(30f)
            .background(Color.White)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {}
            .safeDrawingPadding()
            .imePadding()
            .semantics { paneTitle = "Liquid Glass settings" }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Liquid Glass",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onClose,
                modifier = Modifier.controlShadow().background(Color.White, RoundedCornerShape(50)),
            ) {
                Text("Done")
            }
        }
        Row(
            Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilterChip(
                selected = !menu,
                onClick = { menu = false },
                label = { Text("Controls") },
                modifier = Modifier.controlShadow(RoundedCornerShape(8.dp)),
            )
            FilterChip(
                selected = menu,
                onClick = { menu = true },
                label = { Text("Menu") },
                modifier = Modifier.controlShadow(RoundedCornerShape(8.dp)),
            )
        }
        val backdrop = rememberLayerBackdrop()
        Box(Modifier.fillMaxWidth().height(150.dp).padding(horizontal = 24.dp)) {
            Column(
                Modifier.fillMaxSize().layerBackdrop(backdrop).verticalScroll(rememberScrollState())
            ) {
                repeat(3) {
                    Row(
                        Modifier.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(if (it == 0) "👩🏽" else "", 64.dp, it + 1)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text("Elena Lanot", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            Text("See you there!", color = Color.Gray, fontSize = 18.sp)
                        }
                    }
                }
            }
            Glass(
                backdrop,
                Modifier.align(Alignment.Center).fillMaxWidth(),
                shape = RoundedCornerShape(if (menu) 32.dp else 50.dp),
                frosted = menu,
            ) {
                Text(
                    if (menu) "Messages  ›" else "⌕  Search",
                    fontSize = 20.sp,
                    modifier =
                        Modifier.padding(horizontal = 20.dp, vertical = if (menu) 26.dp else 14.dp),
                )
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
        ) {
            Text(
                "Changes apply live. Drag the preview to see content move beneath the glass.",
                fontSize = 13.sp,
                color = Color.Gray,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tuning.status, modifier = Modifier.weight(1f), fontSize = 13.sp)
                if (tuning.status.startsWith("Couldn't"))
                    TextButton(
                        onClick = store::retry,
                        modifier =
                            Modifier.controlShadow().background(Color.White, RoundedCornerShape(50)),
                    ) {
                        Text("Retry")
                    }
                TextButton(
                    enabled = tuning.ready,
                    onClick = { store.reset(menu) },
                    modifier =
                        Modifier.controlShadow().background(Color.White, RoundedCornerShape(50)),
                ) {
                    Text("Reset ${if (menu) "menu" else "controls"}")
                }
            }
            for (setting in GlassSetting.entries) key(menu, setting) {
                val value = tuning.value(setting, menu)
                if (setting.toggle) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(setting.label, modifier = Modifier.weight(1f))
                        Switch(
                            checked = value > .5f,
                            enabled = tuning.ready,
                            onCheckedChange = { store.change(setting, menu, if (it) 1f else 0f) },
                            modifier = Modifier.semantics { contentDescription = setting.label },
                        )
                    }
                } else {
                    GlassSettingSlider(setting, value, tuning.ready) {
                        store.change(setting, menu, it)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * Purpose: accessible live slider with precise numeric entry. Invocation: each optical parameter.
 * Contract: no physics animation or disk IO; invalid/unfinished text leaves last valid value
 * intact. Dp entry can exceed the suggested slider scale; fraction entry is restricted to 0..1. The
 * text draft is not reformatted while focused, allowing decimal entry and cursor movement. Visual:
 * label and numeric field above a continuous slider. Verification: device typing/dragging pending.
 */
@Composable
private fun GlassSettingSlider(
    setting: GlassSetting,
    value: Float,
    enabled: Boolean,
    onChange: (Float) -> Unit,
) {
    var text by remember { mutableStateOf(String.format(Locale.ROOT, "%.2f", value)) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(value, focused) {
        if (!focused) text = String.format(Locale.ROOT, "%.2f", value)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(setting.label, modifier = Modifier.weight(1f))
        OutlinedTextField(
            value = text,
            onValueChange = { entered ->
                text = entered
                entered.toFloatOrNull()?.takeIf(setting::valid)?.let(onChange)
            },
            enabled = enabled,
            singleLine = true,
            modifier =
                Modifier.width(100.dp)
                    .onFocusChanged { focused = it.isFocused }
                    .semantics { contentDescription = "${setting.label} value" },
            suffix = { if (!setting.fraction) Text(setting.unit) },
        )
    }
    Slider(
        value = value,
        onValueChange = onChange,
        enabled = enabled,
        valueRange = 0f..maxOf(setting.sliderMax, value),
        modifier = Modifier.semantics { contentDescription = setting.label },
    )
}
