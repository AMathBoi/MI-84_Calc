package net.amathboi.mi84mod.mixin.client;

import net.amathboi.mi84mod.client.calculator.CalculatorInventorySidecar;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Creative sends typed characters straight to its search box (or drops them on other tabs) without
 * consulting the focused widget, and Fabric has no character event. Offer them to the sidecar first.
 */
@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeModeInventoryScreenMixin {
	@Inject(method = "charTyped(CI)Z", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$routeCalculatorCharacters(char codePoint, int modifiers, CallbackInfoReturnable<Boolean> cir) {
		CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) (Object) this;
		if (CalculatorInventorySidecar.INSTANCE.consumeCreativeChar(screen, codePoint, modifiers)) {
			cir.setReturnValue(true);
		}
	}
}
