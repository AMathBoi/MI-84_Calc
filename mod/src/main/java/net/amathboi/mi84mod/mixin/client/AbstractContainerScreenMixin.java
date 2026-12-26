package net.amathboi.mi84mod.mixin.client;

//? if !forge {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//?}
import net.amathboi.mi84mod.client.calculator.CalculatorInventorySidecar;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
//? if forge
//import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
//? if forge {
/*import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

/**
 * Releasing a button outside the container throws the stack on the pointer. The calculator lies outside, so a press
 * over it would drop the carried stack into the world. Answering false here keeps the stack without bypassing
 * vanilla's own release handling or other mods' mixins.
 */
@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
	//? if >=26.4 {
	/*@WrapOperation(
		method = "mouseReleased(Lnet/minecraft/client/input/MouseButtonEvent;)Z",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;hasClickedOutside(DD)Z"
		)
	)
	private boolean mi84_calc$keepStackOverCalculator(
		AbstractContainerScreen<?> screen, double mouseX, double mouseY, Operation<Boolean> original
	) {
		if (!CalculatorInventorySidecar.INSTANCE.isOnCalculator(screen, mouseX, mouseY)) {
			return original.call(screen, mouseX, mouseY);
		}
		// Asked for the container's own corner, because Creative keeps the answer and drops the stack later.
		AbstractContainerScreenAccessor container = (AbstractContainerScreenAccessor) screen;
		original.call(screen, container.mi84_calc$getLeftPos() + 1.0, container.mi84_calc$getTopPos() + 1.0);
		return false;
	}
	*///?} elif >=1.21.11 {
	/*@WrapOperation(
		method = "mouseReleased(Lnet/minecraft/client/input/MouseButtonEvent;)Z",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;hasClickedOutside(DDII)Z"
		)
	)
	private boolean mi84_calc$keepStackOverCalculator(
		AbstractContainerScreen<?> screen, double mouseX, double mouseY, int left, int top, Operation<Boolean> original
	) {
		if (!CalculatorInventorySidecar.INSTANCE.isOnCalculator(screen, mouseX, mouseY)) {
			return original.call(screen, mouseX, mouseY, left, top);
		}
		// Asked for the container's own corner, because Creative keeps the answer and drops the stack later.
		original.call(screen, left + 1.0, top + 1.0, left, top);
		return false;
	}
	*///?} elif !forge {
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
	//?} else {
	/*// Forge has no MixinExtras. The question is asked for the container's own corner here as well, by changing its
	// two coordinates, which other mods can still do too.
	@Unique
	private boolean mi84_calc$releasedOnCalculator;

	@Inject(method = "mouseReleased(DDI)Z", at = @At("HEAD"))
	private void mi84_calc$noteRelease(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
		mi84_calc$releasedOnCalculator =
			CalculatorInventorySidecar.INSTANCE.isOnCalculator((AbstractContainerScreen<?>) (Object) this, mouseX, mouseY);
	}

	@ModifyArg(
		method = "mouseReleased(DDI)Z",
		index = 0,
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;hasClickedOutside(DDIII)Z"
		)
	)
	private double mi84_calc$keepStackOverCalculatorX(double mouseX, double mouseY, int left, int top, int button) {
		return mi84_calc$releasedOnCalculator ? left + 1.0 : mouseX;
	}

	@ModifyArg(
		method = "mouseReleased(DDI)Z",
		index = 1,
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;hasClickedOutside(DDIII)Z"
		)
	)
	private double mi84_calc$keepStackOverCalculatorY(double mouseX, double mouseY, int left, int top, int button) {
		return mi84_calc$releasedOnCalculator ? top + 1.0 : mouseY;
	}
	*///?}
}
