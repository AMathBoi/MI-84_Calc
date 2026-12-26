package net.amathboi.mi84mod.mixin.client;

import net.amathboi.mi84mod.client.calculator.CalculatorInventorySidecar;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
//? if >=1.21.11
//import net.minecraft.client.input.CharacterEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Creative sends typed characters straight to its search box (or drops them on other tabs) without
 * offering them to focused widgets first. Route them to the calculator while it holds entry focus.
 */
@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeModeInventoryScreenMixin {
	//? if >=26.4 {
	/*@Inject(method = "charTyped(Lnet/minecraft/client/input/CharacterEvent;)Z", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$routeCalculatorCharacters(CharacterEvent event, CallbackInfoReturnable<Boolean> cir) {
		CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) (Object) this;
		boolean consumed = false;
		for (char codeUnit : Character.toChars(event.codepoint())) {
			consumed |= CalculatorInventorySidecar.INSTANCE.consumeCreativeChar(screen, codeUnit, 0);
		}
		if (consumed) {
			cir.setReturnValue(true);
		}
	}
	*///?} elif >=1.21.11 {
	/*@Inject(method = "charTyped(Lnet/minecraft/client/input/CharacterEvent;)Z", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$routeCalculatorCharacters(CharacterEvent event, CallbackInfoReturnable<Boolean> cir) {
		CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) (Object) this;
		// A character that needs two halves is nothing the calculator can type, but it must not reach search either.
		char codePoint = Character.toChars(event.codepoint())[0];
		if (CalculatorInventorySidecar.INSTANCE.consumeCreativeChar(screen, codePoint, event.modifiers())) {
			cir.setReturnValue(true);
		}
	}
	*///?} else {
	@Inject(method = "charTyped(CI)Z", at = @At("HEAD"), cancellable = true)
	private void mi84_calc$routeCalculatorCharacters(char codePoint, int modifiers, CallbackInfoReturnable<Boolean> cir) {
		CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) (Object) this;
		if (CalculatorInventorySidecar.INSTANCE.consumeCreativeChar(screen, codePoint, modifiers)) {
			cir.setReturnValue(true);
		}
	}
	//?}
}
