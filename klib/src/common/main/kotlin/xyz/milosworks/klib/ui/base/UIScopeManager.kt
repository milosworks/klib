package xyz.milosworks.klib.ui.base

import kotlinx.coroutines.CoroutineScope

/**
 * The coroutine scopes of every klib UI that is open. Use it to launch something in all of them, for
 * example from an event. A scope is removed when its UI closes.
 */
object UIScopeManager {
    /** The scope of each UI that is open. */
    val scopes = mutableSetOf<CoroutineScope>()
}
