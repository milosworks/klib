package xyz.milosworks.klib.ui.layer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.gui.screens.Screen
import org.lwjgl.glfw.GLFW
import xyz.milosworks.klib.KLibConfig
import xyz.milosworks.klib.ui.animation.AnimationSpec
import xyz.milosworks.klib.ui.animation.Easing
import xyz.milosworks.klib.ui.animation.Easings
import xyz.milosworks.klib.ui.animation.animateFloatAsState
import xyz.milosworks.klib.ui.animation.animateIntAsState
import xyz.milosworks.klib.ui.composables.containers.RootContainer
import xyz.milosworks.klib.ui.composables.modal.AlertDialog
import xyz.milosworks.klib.ui.composables.modal.ChoiceDialog
import xyz.milosworks.klib.ui.composables.modal.ConfirmDialog
import xyz.milosworks.klib.ui.composables.modal.ModalChoice
import xyz.milosworks.klib.ui.composables.modal.PromptDialog
import xyz.milosworks.klib.ui.composables.modal.onEscape
import xyz.milosworks.klib.ui.layout.containers.Box
import xyz.milosworks.klib.ui.layout.primitive.Alignment
import xyz.milosworks.klib.ui.layout.primitive.IntCoordinates
import xyz.milosworks.klib.ui.layout.primitive.Size
import xyz.milosworks.klib.ui.modifiers.core.Modifier
import xyz.milosworks.klib.ui.modifiers.appearance.background
import xyz.milosworks.klib.ui.modifiers.layout.fillMaxSize
import xyz.milosworks.klib.ui.modifiers.input.PointerEventType
import xyz.milosworks.klib.ui.modifiers.input.onPointerEvent
import xyz.milosworks.klib.ui.modifiers.position.offset
import xyz.milosworks.klib.ui.base.UINode
import net.minecraft.network.chat.Component
import java.util.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import xyz.milosworks.klib.ui.modifiers.position.zIndex
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** The layers of the screen, to open a dialog or another layer. It throws outside of a klib screen. */
val LocalLayerManager = compositionLocalOf<LayerStackManager> {
    error("No LayerManager provided. Are you inside a ComposeScreen?")
}

/** How many layers are under the current one. It is `0` in the content of the screen. */
val LocalLayerDepth = compositionLocalOf { 0 }

/**
 * Gives the layers that are opened after this the same theme, and the rest of the composition locals, that
 * there are here. Without it, a dialog doesn't have the theme of its screen. If a screen has several, the last
 * one is used.
 *
 * ### Example
 * ```kotlin
 * Theme(mode = if (dark) "dark" else "default") {
 *     ProvideLayerContext {
 *         // dialogs opened here use this theme
 *     }
 * }
 * ```
 */
@Composable
fun ProvideLayerContext(content: @Composable () -> Unit) {
    val manager = LocalLayerManager.current
    val context = rememberCompositionContext()
    DisposableEffect(manager, context) {
        manager.adoptLayerContext(context)
        onDispose {}
    }
    content()
}

/** What the content of a modal can use. */
interface ModalScope {
    /** Closes the modal, with its animation. */
    fun dismiss()
}

/**
 * The animation of a modal when it opens and closes.
 *
 * @property enterOffsetY How many pixels below its place it starts.
 * @property maxBackdropAlpha How dark the rest of the screen gets, from 0 to 255.
 */
data class ModalTransitionSpec(
    val durationMillis: Duration = 180.milliseconds,
    val easing: Easing = Easings.OutCubic,
    val enterOffsetY: Int = 8,
    val maxBackdropAlpha: Int = 132,
)

/**
 * The layers of a screen. They are drawn in order, and only the top one gets the mouse and the keys. Get it
 * from [LocalLayerManager].
 *
 * ### Example
 * ```kotlin
 * val layers = LocalLayerManager.current
 *
 * Button(onClick = {
 *     layers.confirmDialog(onConfirm = { items.clear() }) {
 *         Text(Component.literal("Delete everything?"))
 *     }
 * }) {
 *     Text(Component.literal("Delete"))
 * }
 * ```
 *
 * @param parentComposition The Compose runtime of the screen.
 */
class LayerStackManager(private val parentComposition: CompositionContext) {

    /** The layers that are open, from the bottom one to the top one. */
    val layers = mutableStateListOf<Layer>()

    // a recomposer has no composition locals, ProvideLayerContext changes this for one that does
    private var layerParent: CompositionContext = parentComposition

    /**
     * The size of the [RootContainer][xyz.milosworks.klib.ui.composables.containers.RootContainer] of the screen,
     * or 0 by 0 if it has none. The layers on top don't count.
     */
    val screenSize: Size
        get() = baseLayers().fold(Size(0, 0)) { acc, layer ->
            val node = layer.rootContainerNode ?: return@fold acc
            Size(max(node.width, acc.width), max(node.height, acc.height))
        }

    /**
     * Where the [RootContainer][xyz.milosworks.klib.ui.composables.containers.RootContainer] of the screen is, or
     * 0, 0 if it has none. The layers on top don't count.
     */
    val screenPos: IntCoordinates
        get() = baseLayers().fold(null) { acc: IntCoordinates?, layer ->
            val node = layer.rootContainerNode ?: return@fold acc
            IntCoordinates(min(acc?.x ?: node.x, node.x), min(acc?.y ?: node.y, node.y))
        } ?: IntCoordinates(0, 0)

    // only the base layer, a modal on top must not move the vanilla slots
    private fun baseLayers(): List<Layer> = layers.take(1)

    /** Uses the composition locals of [context] in the layers that are opened after this. See [ProvideLayerContext]. */
    internal fun adoptLayerContext(context: CompositionContext) {
        layerParent = context
    }

    /**
     * Opens a layer on top of the others. While it is open, the ones under it don't get the mouse or the keys, not
     * even where this one is empty. Escape closes it. For a dialog, [modal] is easier.
     *
     * @param layerContent What the layer has. It gets a function that closes it.
     * @return A function that closes the layer.
     */
    fun push(layerContent: @Composable (dismiss: () -> Unit) -> Unit): () -> Unit {
        val layerId = UUID.randomUUID()
        val layerDepth = layers.size
        val layer = Layer(id = layerId, parentComposition = layerParent, depth = layerDepth) {
            CompositionLocalProvider(LocalLayerDepth provides layerDepth) {
                layerContent { popById(layerId) }
            }
        }
        layers.add(layer)
        layer.compose()
        return { popById(layerId) }
    }

    /**
     * Opens [content] on top of the screen with an animation, and darkens the rest. Escape closes it.
     *
     * @param dismissOnClickOutside Whether a click outside of [content] closes it.
     * @param onDismissRequest Called when it starts to close, by a click outside, by Escape or by [ModalScope.dismiss].
     */
    fun modal(
        alignment: Alignment = Alignment.Center,
        dismissOnClickOutside: Boolean = true,
        transitionSpec: ModalTransitionSpec = ModalTransitionSpec(),
        onDismissRequest: () -> Unit = {},
        content: @Composable ModalScope.() -> Unit,
    ) {
        push { popLayer ->
            var entered by remember { mutableStateOf(false) }
            var closing by remember { mutableStateOf(false) }
            val closeScope = rememberCoroutineScope()
            val progress by animateFloatAsState(
                targetValue = if (entered) 1f else 0f,
                animationSpec = AnimationSpec(durationMillis = transitionSpec.durationMillis, easing = transitionSpec.easing),
            )

            fun requestDismiss() {
                if (closing) return
                closing = true
                entered = false
                onDismissRequest()
                closeScope.launch {
                    delay(transitionSpec.durationMillis)
                    popLayer()
                }
            }

            val scope = object : ModalScope {
                override fun dismiss() = requestDismiss()
            }

            LaunchedEffect(Unit) {
                entered = true
            }

            ModalLayout(
                alignment = alignment,
                dismissOnClickOutside = dismissOnClickOutside,
                onDismissRequest = ::requestDismiss,
                transitionSpec = transitionSpec,
                transitionProgress = progress,
                content = { scope.content() },
            )
        }
    }

    /**
     * Opens a [ConfirmDialog], which has a button to confirm and one to cancel. Both close it.
     *
     * @param content What it has above the buttons.
     */
    fun confirmDialog(
        title: Component = Component.literal("Confirm Dialog"),
        confirmText: Component = Component.literal("Confirm"),
        cancelText: Component = Component.literal("Cancel"),
        onConfirm: () -> Unit = {},
        onCancel: () -> Unit = {},
        content: @Composable () -> Unit
    ) {
        modal(
            dismissOnClickOutside = false
        ) {

            ConfirmDialog(
                title = title,
                confirmText = confirmText,
                cancelText = cancelText,
                onConfirm = onConfirm,
                onCancel = onCancel,
                content = content
            )
        }
    }

    /** Opens an [AlertDialog], which has a message and a button that closes it. */
    fun alertDialog(
        title: Component = Component.literal("Alert"),
        message: Component,
        confirmText: Component = Component.literal("OK"),
        onConfirm: () -> Unit = {},
    ) {
        modal(dismissOnClickOutside = false) {
            AlertDialog(
                title = title,
                message = message,
                confirmText = confirmText,
                onConfirm = onConfirm,
            )
        }
    }

    /**
     * Opens a [PromptDialog], which asks for a text.
     *
     * @param initialValue The text that is already written when it opens.
     * @param validator Returns whether the text is valid. If it is not, it can't be confirmed.
     * @param onConfirm Called with the text.
     */
    fun promptDialog(
        title: Component = Component.literal("Enter Value"),
        initialValue: String = "",
        prompt: Component = Component.literal("Enter a value:"),
        confirmText: Component = Component.literal("Confirm"),
        cancelText: Component = Component.literal("Cancel"),
        validator: (String) -> Boolean = { true },
        onConfirm: (String) -> Unit,
        onCancel: () -> Unit = {},
    ) {
        modal(dismissOnClickOutside = false) {
            PromptDialog(
                title = title,
                initialValue = initialValue,
                prompt = prompt,
                confirmText = confirmText,
                cancelText = cancelText,
                validator = validator,
                onConfirm = onConfirm,
                onCancel = onCancel,
            )
        }
    }

    /**
     * Opens a [ChoiceDialog], which has a button for each one of [choices].
     *
     * @param onSelected Called with the [ModalChoice.value] of the one that was chosen.
     */
    fun <T> choiceDialog(
        title: Component = Component.literal("Choose an Option"),
        message: Component? = null,
        choices: List<ModalChoice<T>>,
        cancelText: Component = Component.literal("Cancel"),
        onSelected: (T) -> Unit,
        onCancel: () -> Unit = {},
    ) {
        modal(dismissOnClickOutside = false) {
            ChoiceDialog(
                title = title,
                message = message,
                choices = choices,
                cancelText = cancelText,
                onSelected = onSelected,
                onCancel = onCancel,
            )
        }
    }

    /**
     * Shows or hides the debug overlay of every layer with Ctrl+Shift+D, if the debug mode is on in the config of
     * klib. While Shift is held, the overlay has more information.
     */
    fun handleDebugKeyPressed(keyCode: Int, modifiers: Int) {
        // GLFW also puts Caps Lock and Num Lock here, and leaves out the key that was just pressed
        val chord = GLFW.GLFW_MOD_CONTROL or GLFW.GLFW_MOD_SHIFT
        val chordHeld = (modifiers and chord) == chord || (Screen.hasControlDown() && Screen.hasShiftDown())
        if (keyCode == InputConstants.KEY_D && chordHeld && KLibConfig.debugMode) {
            val enabled = layers.firstOrNull()?.rootNode?.debug != true
            layers.forEach { it.rootNode.debug = enabled }
        }
        if (keyCode == InputConstants.KEY_LSHIFT || keyCode == InputConstants.KEY_RSHIFT) {
            layers.forEach { if (it.rootNode.debug) it.rootNode.extraDebug = true }
        }
    }

    /** Hides the extra information of the debug overlay when Shift is released. */
    fun handleDebugKeyReleased(keyCode: Int) {
        if (keyCode == InputConstants.KEY_LSHIFT || keyCode == InputConstants.KEY_RSHIFT) {
            layers.forEach { it.rootNode.extraDebug = false }
        }
    }

    /** Closes the top layer if the key is Escape and it is not the content of the screen. Returns whether it did. */
    internal fun closeOnEscape(keyCode: Int): Boolean {
        if (keyCode != InputConstants.KEY_ESCAPE || layers.size <= 1) return false
        pop()
        return true
    }

    /** Closes the top layer, without its animation. */
    fun pop() = layers.removeLastOrNull()?.dispose()

    /** Closes the layer with that [id], without its animation. If there is none, it does nothing. */
    fun popById(id: UUID) {
        val layer = layers.find { it.id == id } ?: return
        layer.dispose()
        layers.remove(layer)
    }

    /** The top layer, the only one that gets the mouse and the keys. It is `null` if there are none. */
    val top: Layer? get() = layers.lastOrNull()

    @Composable
    private fun ModalLayout(
        alignment: Alignment,
        onDismissRequest: () -> Unit,
        dismissOnClickOutside: Boolean,
        transitionSpec: ModalTransitionSpec,
        transitionProgress: Float,
        content: @Composable () -> Unit,
    ) {
        val alpha by animateIntAsState(
            targetValue = (transitionSpec.maxBackdropAlpha * transitionProgress.coerceIn(0f, 1f)).roundToInt(),
            animationSpec = AnimationSpec(durationMillis = transitionSpec.durationMillis, easing = transitionSpec.easing),
        )
        val offsetY by animateIntAsState(
            targetValue = ((1f - transitionProgress.coerceIn(0f, 1f)) * transitionSpec.enterOffsetY).roundToInt(),
            animationSpec = AnimationSpec(durationMillis = transitionSpec.durationMillis, easing = transitionSpec.easing),
        )
        var rootModifier = Modifier.fillMaxSize()
            .background((alpha.coerceIn(0, 255) shl 24))
            .onEscape(onDismissRequest)
        if (dismissOnClickOutside) {
            rootModifier = rootModifier.onPointerEvent<UINode>(PointerEventType.Press) { _, event ->
                // the backdrop also gets the clicks made inside the modal
                if (event.isConsumed) return@onPointerEvent
                onDismissRequest()
                event.consume()
            }
        }
        Box(modifier = rootModifier, contentAlignment = alignment) {
            RootContainer(
                modifier = Modifier
                    .offset(x = 0, y = offsetY)
                    .onPointerEvent<UINode>(PointerEventType.Press) { _, event -> event.consume() }
                    .zIndex(1f)
            ) {
                content()
            }
        }
    }
}
