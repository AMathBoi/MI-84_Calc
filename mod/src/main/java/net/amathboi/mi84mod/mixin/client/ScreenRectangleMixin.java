/*!stonecutter-disabled
package net.amathboi.mi84mod.mixin.client;

import net.amathboi.mi84mod.client.calculator.PixelClip;
import net.amathboi.mi84mod.client.calculator.PixelClipHolder;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/^* Lets a clip of the calculator carry its exact pixels to {@link GuiRendererMixin}. ^/
@Mixin(ScreenRectangle.class)
abstract class ScreenRectangleMixin implements PixelClipHolder {
	@Unique
	private PixelClip mi84_calc$pixels;

	@Override
	public PixelClip mi84_calc$getPixels() {
		return mi84_calc$pixels;
	}

	@Override
	public void mi84_calc$setPixels(PixelClip pixels) {
		mi84_calc$pixels = pixels;
	}
}
*/