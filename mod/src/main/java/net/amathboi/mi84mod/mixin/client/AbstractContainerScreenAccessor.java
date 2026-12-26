package net.amathboi.mi84mod.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The container's real position and size, which other mods and the recipe book may change. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
	@Accessor("leftPos")
	int mi84_calc$getLeftPos();

	@Accessor("topPos")
	int mi84_calc$getTopPos();

	@Accessor("imageWidth")
	int mi84_calc$getImageWidth();

	@Accessor("imageHeight")
	int mi84_calc$getImageHeight();
}
