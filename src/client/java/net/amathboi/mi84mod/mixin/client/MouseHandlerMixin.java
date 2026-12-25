package net.amathboi.mi84mod.mixin.client;

import com.mojang.blaze3d.platform.Window;
import net.amathboi.mi84mod.client.calculator.CalculatorInventorySidecar;
import net.amathboi.mi84mod.client.calculator.ui.SidecarInput;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives the calculator its mouse input before any other mod handles it; see {@link KeyboardHandlerMixin}. A press
 * the calculator claims is unknown to the game and to every mod, so none of them drags or drops items with it.
 */
@Mixin(value = MouseHandler.class, priority = -1000)
abstract class MouseHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;
	@Shadow
	private double xpos;
	@Shadow
	private double ypos;
	@Shadow
	private double mousePressedTime;

	@Inject(method = "onPress(JIII)V", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$claimButtonForCalculator(long windowId, int button, int action, int modifiers, CallbackInfo ci) {
		if (!mi84_calc$screenTakesInput(windowId)) return;
		if (action != GLFW.GLFW_PRESS) {
			if (CalculatorInventorySidecar.INSTANCE.releaseButton(minecraft.screen, button)) ci.cancel();
			return;
		}
		SidecarInput.Press press =
			CalculatorInventorySidecar.INSTANCE.pressButton(minecraft.screen, mi84_calc$guiX(), mi84_calc$guiY(), button, modifiers);
		if (press == SidecarInput.Press.CALCULATOR) {
			minecraft.setLastInputType(InputType.MOUSE);
			ci.cancel();
		}
	}

	/** Without the time of its press, a shared press starts no drag over the inventory. */
	@Inject(method = "onPress(JIII)V", at = @At("RETURN"))
	private void mi84_calc$sharedPressDragsNothing(long windowId, int button, int action, int modifiers, CallbackInfo ci) {
		if (action == GLFW.GLFW_PRESS && CalculatorInventorySidecar.INSTANCE.ownsButton(minecraft.screen, button)) {
			mousePressedTime = 0;
		}
	}

	@Inject(method = "onScroll(JDD)V", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$keepScrollingFromInventory(long windowId, double horizontal, double vertical, CallbackInfo ci) {
		if (mi84_calc$screenTakesInput(windowId)
				&& CalculatorInventorySidecar.INSTANCE.isOnCalculator(minecraft.screen, mi84_calc$guiX(), mi84_calc$guiY())) {
			ci.cancel();
		}
	}

	private boolean mi84_calc$screenTakesInput(long windowId) {
		return minecraft.screen != null && minecraft.getOverlay() == null && windowId == minecraft.getWindow().getWindow();
	}

	private double mi84_calc$guiX() {
		Window window = minecraft.getWindow();
		return xpos * window.getGuiScaledWidth() / window.getScreenWidth();
	}

	private double mi84_calc$guiY() {
		Window window = minecraft.getWindow();
		return ypos * window.getGuiScaledHeight() / window.getScreenHeight();
	}
}
