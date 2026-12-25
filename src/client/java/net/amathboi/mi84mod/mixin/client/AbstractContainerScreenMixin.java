package net.amathboi.mi84mod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.amathboi.mi84mod.client.calculator.CalculatorInventorySidecar;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Releasing a button outside the container throws the stack on the pointer. The calculator lies outside, so a press
 * that began on the inventory and ends over the calculator would throw it as well: there, the stack stays.
 */
@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
	@WrapOperation(
		method = "mouseReleased(DDI)Z",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;hasClickedOutside(DDIII)Z"
		)
	)
	private boolean mi84_calc$keepStackOverCalculator(
		AbstractContainerScreen<?> screen, double mouseX, double mouseY, int left, int top, int button, Operation<Boolean> original
	) {
		if (!CalculatorInventorySidecar.INSTANCE.isOnCalculator(screen, mouseX, mouseY)) {
			return original.call(screen, mouseX, mouseY, left, top, button);
		}
		// Asked for the container's own corner, because Creative keeps the answer and drops the stack later.
		original.call(screen, left + 1.0, top + 1.0, left, top, button);
		return false;
	}
}
