package net.amathboi.mi84mod.mixin.client;

import net.amathboi.mi84mod.client.calculator.CalculatorInventorySidecar;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
//? if >=26.4 {
/*import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
*///?} elif >=1.21.11 {
/*import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
*///?} else {
import org.lwjgl.glfw.GLFW;
//?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Other mods handle keys here, before the screen and Fabric's screen events, some of them at the very start. The
 * calculator runs earlier still so typing into it does not sort the inventory, open a viewer recipe or close the
 * screen; everything else passes straight through.
 */
@Mixin(value = KeyboardHandler.class, priority = -1000)
abstract class KeyboardHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	//? if >=26.4 {
	/*@Inject(method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$claimKeyForCalculator(long window, int action, KeyEvent event, CallbackInfo ci) {
		Screen screen = minecraft.gui.screen();
		if (screen != null && action != InputConstants.RELEASE && window == minecraft.getWindow().handle()
				&& CalculatorInventorySidecar.INSTANCE.claimKey(screen, event.key(), event.keycode(), event.modifiers())) {
			// Otherwise the game takes the player for absent and lowers the frame rate.
			minecraft.getFramerateLimitTracker().onInputReceived();
			ci.cancel();
		}
	}
	*///?} elif >=1.21.11 {
	/*@Inject(method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$claimKeyForCalculator(long window, int action, KeyEvent event, CallbackInfo ci) {
		Screen screen = minecraft.screen;
		if (screen != null && action != GLFW.GLFW_RELEASE && window == minecraft.getWindow().handle()
				&& CalculatorInventorySidecar.INSTANCE.claimKey(screen, event.key(), event.scancode(), event.modifiers())) {
			// Otherwise the game takes the player for absent and lowers the frame rate.
			minecraft.getFramerateLimitTracker().onInputReceived();
			ci.cancel();
		}
	}
	*///?} else {
	@Inject(method = "keyPress(JIIII)V", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$claimKeyForCalculator(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
		Screen screen = minecraft.screen;
		if (screen != null && action != GLFW.GLFW_RELEASE && window == minecraft.getWindow().getWindow()
				&& CalculatorInventorySidecar.INSTANCE.claimKey(screen, key, scancode, modifiers)) {
			ci.cancel();
		}
	}
	//?}
}
