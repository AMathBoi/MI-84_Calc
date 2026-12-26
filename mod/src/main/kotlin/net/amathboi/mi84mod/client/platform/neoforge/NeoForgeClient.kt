/*!stonecutter-disabled
package net.amathboi.mi84mod.client.platform.neoforge

import java.nio.file.Path
import net.amathboi.mi84mod.client.Mi84Client
import net.amathboi.mi84mod.client.platform.ClientHooks
import net.amathboi.mi84mod.client.platform.ScreenListener
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.screens.Screen
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.Event
import net.neoforged.bus.api.EventPriority
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.ModList
import net.neoforged.fml.common.Mod
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent
import net.neoforged.fml.loading.FMLPaths
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent
import net.neoforged.neoforge.client.event.ScreenEvent
import net.neoforged.neoforge.common.NeoForge

/**
 * NeoForge's entrypoint, which a dedicated server leaves out. Mods are constructed on several threads at once and
 * key mappings are not made for that, so the client starts with the event that collects them, on the game's own thread.
 */
@Mod(value = "mi84_calc", dist = [Dist.CLIENT])
class NeoForgeClient(modBus: IEventBus, container: ModContainer) {
    init {
        modBus.listen<RegisterKeyMappingsEvent> { Mi84Client.start(NeoForgeHooks(modBus, container, it)) }
    }
}

private class NeoForgeHooks(
    private val modBus: IEventBus,
    container: ModContainer,
    private val keyMappings: RegisterKeyMappingsEvent
) : ClientHooks {
    /** The calculator is on one screen at a time; setting a screen up again replaces its listener. */
    private var listening: Pair<Screen, ScreenListener>? = null

    /** The screen being set up, which takes widgets through its event only. */
    private var setup: ScreenEvent.Init.Post? = null

    override val configDir: Path get() = FMLPaths.CONFIGDIR.get()
    override val modVersion: String? = container.modInfo.version.toString()

    init {
        onScreen<ScreenEvent.Render.Pre> { beforeRender() }
        onScreen<ScreenEvent.KeyPressed.Pre> { if (!allowKeyPress(it.keyCode, it.scanCode, it.modifiers)) it.isCanceled = true }
        // The event after a release is missing when the screen used the key. No release may be missed, so this takes
        // the one before it, even when another mod keeps the key from the screen.
        onScreen<ScreenEvent.KeyReleased.Pre>(EventPriority.LOWEST, evenCanceled = true) {
            afterKeyRelease(it.keyCode, it.scanCode, it.modifiers)
        }
        onScreen<ScreenEvent.MouseButtonPressed.Pre> { if (!allowMouseClick(it.mouseX, it.mouseY, it.button)) it.isCanceled = true }
        // Last of all: only a click that nobody canceled arrives here.
        onScreen<ScreenEvent.MouseButtonPressed.Pre>(EventPriority.LOWEST) { beforeMouseClick(it.mouseX, it.mouseY, it.button) }
        onScreen<ScreenEvent.MouseButtonReleased.Pre> { if (!allowMouseRelease(it.button)) it.isCanceled = true }
        onScreen<ScreenEvent.Closing> {
            listening = null
            removed()
        }
    }

    override fun isModLoaded(id: String): Boolean = ModList.get().isLoaded(id)

    override fun registerKey(mapping: KeyMapping): KeyMapping = mapping.also(keyMappings::register)

    override fun onClientStarted(action: () -> Unit) =
        modBus.listen<FMLLoadCompleteEvent> { it.enqueueWork(action) }

    override fun onClientTick(action: (Minecraft) -> Unit) =
        NeoForge.EVENT_BUS.listen<ClientTickEvent.Post> { action(Minecraft.getInstance()) }

    override fun onScreenReady(action: (Minecraft, Screen) -> Unit) = NeoForge.EVENT_BUS.listen<ScreenEvent.Init.Post> { event ->
        // Setting up one screen can open another, which is then set up first.
        val outer = setup
        setup = event
        try {
            action(Minecraft.getInstance(), event.screen)
        } finally {
            setup = outer
        }
    }

    override fun listen(screen: Screen, listener: ScreenListener) {
        listening = screen to listener
    }

    override fun widgets(screen: Screen): List<AbstractWidget> = screen.renderables.filterIsInstance<AbstractWidget>()

    override fun addWidget(screen: Screen, widget: AbstractWidget) {
        val event = checkNotNull(setup?.takeIf { it.screen === screen }) { "Widgets can be added only while a screen is set up" }
        event.addListener(widget)
    }

    /** Passes events of the screen that is listened to on to its listener. */
    private inline fun <reified T : ScreenEvent> onScreen(
        priority: EventPriority = EventPriority.NORMAL,
        evenCanceled: Boolean = false,
        crossinline action: ScreenListener.(T) -> Unit
    ) = NeoForge.EVENT_BUS.listen<T>(priority, evenCanceled) { event ->
        listening?.let { (screen, listener) -> if (screen === event.screen) listener.action(event) }
    }
}

/** Names the event's class, which the bus cannot find out from a Kotlin function. */
private inline fun <reified T : Event> IEventBus.listen(
    priority: EventPriority = EventPriority.NORMAL,
    evenCanceled: Boolean = false,
    crossinline action: (T) -> Unit
) = addListener(priority, evenCanceled, T::class.java) { action(it) }
*/