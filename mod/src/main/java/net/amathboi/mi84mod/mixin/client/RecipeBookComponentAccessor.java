package net.amathboi.mi84mod.mixin.client;

import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How far left of the screen's center the open recipe book stands; 0 where it covers the inventory. */
@Mixin(RecipeBookComponent.class)
public interface RecipeBookComponentAccessor {
	@Accessor("xOffset")
	int mi84_calc$getXOffset();
}
