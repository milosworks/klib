package xyz.milosworks.klib.ui.base

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.ControlledComposition
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import xyz.milosworks.klib.ui.layer.LayerStackManager
import xyz.milosworks.klib.ui.layout.primitive.IntSize
import xyz.milosworks.klib.util.Util
import kotlin.coroutines.CoroutineContext

/**
 * The Compose runtime of a screen or a HUD, with its layers. Whoever has one measures and draws the layers, and
 * sends them the input.
 *
 * @param asynchronous With `true` it recomposes on another thread between frames, and [beginFrame] waits for
 *   it. With `false` it recomposes inside [beginFrame].
 */
internal class ComposeScene(private val asynchronous: Boolean) {
    @Volatile
    private var hasFrameWaiters = false
    private val clock = BroadcastFrameClock { hasFrameWaiters = true }

    private val scope = CoroutineScope(Dispatchers.Default) + clock
    val coroutineContext: CoroutineContext get() = scope.coroutineContext

    private var recomposer: Recomposer? = null
    private var recomposeJob: Job? = null

    @Volatile
    private var applyScheduled = false
    private val snapshotHandle = Snapshot.registerGlobalWriteObserver {
        if (!applyScheduled) {
            applyScheduled = true
            scope.launch {
                applyScheduled = false
                Snapshot.sendApplyNotifications()
            }
        }
    }

    // the Recomposer can miss changes from another thread while it is busy, so they are saved here and handed over before each frame
    private val changedStates = HashSet<Any>()
    private val applyHandle = Snapshot.registerApplyObserver { changed, _ ->
        synchronized(changedStates) { changedStates.addAll(changed) }
    }

    /** The layers of the UI. It can only be used after [start]. */
    lateinit var layerManager: LayerStackManager
        private set

    /** The size of the screen, in GUI pixels. */
    var size by mutableStateOf(IntSize(0, 0))

    val isStarted: Boolean get() = ::layerManager.isInitialized && !isClosed

    var isClosed = false
        private set

    /** Starts recomposing with no layers. If it was already started, the ones it had are removed. */
    fun start() {
        stop()
        val recomposer = Recomposer(coroutineContext).also { recomposer = it }
        layerManager = LayerStackManager(recomposer)
        UIScopeManager.scopes += scope
        scope.launch { recomposer.runRecomposeAndApplyChanges() }
    }

    /** Applies the changes of the state. Call it before measuring. */
    fun beginFrame() {
        if (asynchronous) {
            recomposeJob?.let { runBlocking { it.join() } }
            recomposeJob = null
        } else {
            recordChanges()
            if (hasFrameWaiters) {
                hasFrameWaiters = false
                clock.sendFrame(Util.getNanos())
            }
        }
    }

    /**
     * Measures and draws the layers inside [block]. While it runs, the state does not change even if another
     * thread writes to it.
     */
    inline fun withSnapshot(block: () -> Unit) {
        val snapshot = Snapshot.takeMutableSnapshot()
        try {
            snapshot.enter(block)
            snapshot.apply().check()
        } finally {
            snapshot.dispose()
        }
    }

    /** Starts recomposing for the next frame, if it is [asynchronous]. Call it after drawing everything. */
    fun endFrame() {
        if (!asynchronous) return
        recordChanges()
        if (hasFrameWaiters) {
            hasFrameWaiters = false
            val now = Util.getNanos()
            recomposeJob = scope.launch { clock.sendFrame(now) }
        }
    }

    /** Removes the layers and stops recomposing. After this it can't be started again. */
    fun close() {
        if (isClosed) return
        isClosed = true
        stop()
        snapshotHandle.dispose()
        applyHandle.dispose()
        UIScopeManager.scopes -= scope
        scope.cancel()
    }

    private fun recordChanges() {
        Snapshot.sendApplyNotifications()

        val changed = synchronized(changedStates) {
            if (changedStates.isEmpty()) return
            changedStates.toSet().also { changedStates.clear() }
        }
        layerManager.layers.toList().forEach { layer ->
            (layer.composition as ControlledComposition).recordModificationsOf(changed)
        }
    }

    private fun stop() {
        val recomposer = recomposer ?: return
        recomposeJob?.cancel()
        recomposeJob = null
        recomposer.cancel()
        layerManager.layers.forEach { it.dispose() }
        this.recomposer = null
    }
}
