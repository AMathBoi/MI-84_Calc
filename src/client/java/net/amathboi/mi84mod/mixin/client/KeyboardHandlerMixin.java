package net.amathboi.mi84mod.mixin.client;

import net.amathboi.mi84mod.client.calculator.CalculatorInventorySidecar;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Other mods handle keys here, before the screen and Fabric's screen events, some of them at the very start. The
 * low priority puts the focused calculator ahead of them all, so typing in it never triggers their shortcuts.
 * Releases are left to everybody, so that no key sticks.
 */
@Mixin(value = KeyboardHandler.class, priority = -1000)
abstract class KeyboardHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "keyPress(JIIII)V", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$claimKeyForCalculator(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
		Screen screen = minecraft.screen;
		if (screen != null && action != GLFW.GLFW_RELEASE && window == minecraft.getWindow().getWindow()
				&& CalculatorInventorySidecar.INSTANCE.claimKey(screen, key, scancode, modifiers)) {
			ci.cancel();
		}
	}
}
