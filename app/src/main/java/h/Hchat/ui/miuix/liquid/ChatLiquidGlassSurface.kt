package h.Hchat.ui.miuix.liquid

import android.os.Bundle
import android.view.View
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import h.Hchat.ui.miuix.EmbeddedComposeOwnerInstaller
import h.Hchat.ui.miuix.EmbeddedComposeRuntime

internal class ChatEmbeddedComposeOwner :
    LifecycleOwner,
    SavedStateRegistryOwner,
    ViewModelStoreOwner,
    NavigationEventDispatcherOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()
    private val navigationDispatcher = NavigationEventDispatcher()
    private val composeRuntime = lazy(LazyThreadSafetyMode.NONE) {
        EmbeddedComposeRuntime(lifecycleRegistry)
    }
    private var restored = false

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val navigationEventDispatcher: NavigationEventDispatcher get() = navigationDispatcher

    fun install(view: View) {
        EmbeddedComposeOwnerInstaller.install(view, this, this, this, this)
    }

    fun clear(view: View) {
        EmbeddedComposeOwnerInstaller.clear(view)
    }

    fun installComposition(view: ComposeView) {
        composeRuntime.value.install(view)
    }

    fun syncVisibility(host: View) {
        if (composeRuntime.isInitialized()) {
            composeRuntime.value.syncVisibility(host)
        } else {
            val current = lifecycleRegistry.currentState
            if (current == Lifecycle.State.DESTROYED || !current.isAtLeast(Lifecycle.State.CREATED)) return
            val target = when {
                !host.isAttachedToWindow || host.windowVisibility != View.VISIBLE || host.visibility == View.GONE ->
                    Lifecycle.State.CREATED
                host.isShown -> Lifecycle.State.RESUMED
                host.measuredWidth > 0 && host.measuredHeight > 0 -> Lifecycle.State.CREATED
                else -> Lifecycle.State.STARTED
            }
            if (current != target) lifecycleRegistry.currentState = target
        }
    }

    fun attach() {
        if (lifecycleRegistry.currentState == Lifecycle.State.DESTROYED) return
        if (!restored) {
            savedStateRegistryController.performRestore(Bundle.EMPTY)
            restored = true
        }
        if (!lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
        if (!lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.currentState = Lifecycle.State.STARTED
        }
        if (!lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }
    }

    fun destroy() {
        val state = lifecycleRegistry.currentState
        if (state.isAtLeast(Lifecycle.State.CREATED) && state != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        }
        if (composeRuntime.isInitialized()) composeRuntime.value.destroy()
        navigationDispatcher.dispose()
        store.clear()
    }
}
