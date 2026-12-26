/*!stonecutter-disabled
package net.amathboi.mi84mod.mixin.client;

import com.mojang.blaze3d.systems.RenderPass;
import java.util.Objects;
import net.amathboi.mi84mod.client.calculator.PixelClip;
import net.amathboi.mi84mod.client.calculator.PixelClipHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/^*
 * The game clips to whole GUI units, but a calculator texel can be a fraction of one. Clips that carry their exact
 * pixels, which only the calculator's do, are applied as such; all others are left to the game.
 ^/
@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
	@Inject(
		method = "enableScissor(Lnet/minecraft/client/gui/navigation/ScreenRectangle;Lcom/mojang/blaze3d/systems/RenderPass;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void mi84_calc$clipToPixels(ScreenRectangle area, RenderPass renderPass, CallbackInfo ci) {
		PixelClip pixels = mi84_calc$pixels(area);
		if (pixels == null) return;
		int windowHeight = Minecraft.getInstance().getWindow().getHeight();
		renderPass.enableScissor(pixels.getLeft(), windowHeight - pixels.getBottom(), pixels.getWidth(), pixels.getHeight());
		ci.cancel();
	}

	/^* Two clips can cover the same GUI units and still differ in pixels. ^/
	@Inject(
		method = "scissorChanged(Lnet/minecraft/client/gui/navigation/ScreenRectangle;Lnet/minecraft/client/gui/navigation/ScreenRectangle;)Z",
		at = @At("HEAD"),
		cancellable = true
	)
	private void mi84_calc$comparePixels(ScreenRectangle area, ScreenRectangle previous, CallbackInfoReturnable<Boolean> cir) {
		if (!Objects.equals(mi84_calc$pixels(area), mi84_calc$pixels(previous))) cir.setReturnValue(true);
	}

	@Unique
	private static PixelClip mi84_calc$pixels(ScreenRectangle area) {
		return area == null ? null : ((PixelClipHolder) (Object) area).mi84_calc$getPixels();
	}
}
*/