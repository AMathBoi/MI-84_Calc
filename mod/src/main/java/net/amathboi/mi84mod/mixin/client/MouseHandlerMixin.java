package net.amathboi.mi84mod.mixin.client;

import net.amathboi.mi84mod.client.calculator.CalculatorInventorySidecar;
import net.amathboi.mi84mod.client.calculator.ui.SidecarInput;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.11
//import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives the calculator its mouse input before any other mod handles it; see {@link KeyboardHandlerMixin}. A press
 * while a viewer's search box has focus is shared so the viewer sees it and clears its focus, then the calculator
 * handles it on the screen's own event; every other press on the calculator runs directly and stops here.
 */
@Mixin(value = MouseHandler.class, priority = -1000)
abstract class MouseHandlerMixin {
	private static final int PRESS = 1;

	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	private double xpos;

	@Shadow
	private double ypos;

	@Shadow
	private double mousePressedTime;

	//? if >=1.21.11 {
	/*@Inject(method = "onButton(JLnet/minecraft/client/input/MouseButtonInfo;I)V", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$claimButtonForCalculator(long windowId, MouseButtonInfo info, int action, CallbackInfo ci) {
		if (mi84_calc$claims(windowId, info.button(), action, info.modifiers())) mi84_calc$keepFromGame(ci);
	}

	// Without the time of its press, a shared press starts no drag over the inventory.
	@Inject(method = "onButton(JLnet/minecraft/client/input/MouseButtonInfo;I)V", at = @At("RETURN"))
	private void mi84_calc$sharedPressDragsNothing(long windowId, MouseButtonInfo info, int action, CallbackInfo ci) {
		if (action == PRESS && CalculatorInventorySidecar.INSTANCE.ownsButton(mi84_calc$screen(), info.button())) {
			mousePressedTime = 0;
		}
	}
	*///?} else {
	@Inject(method = "onPress(JIII)V", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$claimButtonForCalculator(long windowId, int button, int action, int modifiers, CallbackInfo ci) {
		if (mi84_calc$claims(windowId, button, action, modifiers)) mi84_calc$keepFromGame(ci);
	}

	/** Without the time of its press, a shared press starts no drag over the inventory. */
	@Inject(method = "onPress(JIII)V", at = @At("RETURN"))
	private void mi84_calc$sharedPressDragsNothing(long windowId, int button, int action, int modifiers, CallbackInfo ci) {
		if (action == PRESS && CalculatorInventorySidecar.INSTANCE.ownsButton(mi84_calc$screen(), button)) {
			mousePressedTime = 0;
		}
	}
	//?}

	@Inject(method = "onScroll(JDD)V", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$keepScrollingFromInventory(long windowId, double horizontal, double vertical, CallbackInfo ci) {
		if (mi84_calc$screenTakesInput(windowId)
				&& CalculatorInventorySidecar.INSTANCE.isOnCalculator(mi84_calc$screen(), mi84_calc$guiX(), mi84_calc$guiY())) {
			mi84_calc$keepFromGame(ci);
		}
	}

	private void mi84_calc$keepFromGame(CallbackInfo ci) {
		//? if >=1.21.11 {
		/*// Otherwise the game takes the player for absent and lowers the frame rate.
		minecraft.getFramerateLimitTracker().onInputReceived();
		*///?}
		ci.cancel();
	}

	private boolean mi84_calc$claims(long windowId, int button, int action, int modifiers) {
		if (!mi84_calc$screenTakesInput(windowId)) return false;
		if (action != PRESS) return CalculatorInventorySidecar.INSTANCE.releaseButton(mi84_calc$screen(), button);
		// Nothing is under the pointer for the game while the keyboard was used last.
		//? if >=26.4
		//minecraft.setLastInputType(InputType.MOUSE);
		SidecarInput.Press press = CalculatorInventorySidecar.INSTANCE.pressButton(
			mi84_calc$screen(), mi84_calc$guiX(), mi84_calc$guiY(), button, modifiers
		);
		if (press != SidecarInput.Press.CALCULATOR) return false;
		minecraft.setLastInputType(InputType.MOUSE);
		return true;
	}

	private boolean mi84_calc$screenTakesInput(long windowId) {
		//? if >=26.4 {
		/*return minecraft.gui.screen() != null && minecraft.gui.overlay() == null && windowId == minecraft.getWindow().handle();
		*///?} elif >=1.21.11 {
		/*return minecraft.screen != null && minecraft.getOverlay() == null && windowId == minecraft.getWindow().handle();
		*///?} else {
		return minecraft.screen != null && minecraft.getOverlay() == null && windowId == minecraft.getWindow().getWindow();
		//?}
	}

	private Screen mi84_calc$screen() {
		//? if >=26.4 {
		/*return minecraft.gui.screen();
		*///?} else {
		return minecraft.screen;
		//?}
	}

	private double mi84_calc$guiX() {
		return xpos * minecraft.getWindow().getGuiScaledWidth() / Math.max(1, minecraft.getWindow().getScreenWidth());
	}

	private double mi84_calc$guiY() {
		return ypos * minecraft.getWindow().getGuiScaledHeight() / Math.max(1, minecraft.getWindow().getScreenHeight());
	}
}
