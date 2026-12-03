package dev.dueley.fabric.mixin;

import dev.dueley.fabric.Hoplite;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Hoplite recipes (data/dueley/recipe, recognised by the marker on their result) only match during a Hoplitified
 * match; otherwise the crafting result stays empty. Vanilla shaped recipes (no marker) are never touched, and no vanilla
 * recipe uses the Hoplite patterns, so a gated-off Hoplite grid simply crafts nothing. Recipes are only matched on the
 * server.
 */
@Mixin(ShapedRecipe.class)
public abstract class ShapedRecipeMixin {
    @Shadow
    @Final
    private ItemStackTemplate result;

    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z",
            at = @At("HEAD"), cancellable = true)
    private void dueley$hopliteOnly(CraftingInput input, Level level, CallbackInfoReturnable<Boolean> cir) {
        if (Hoplite.marker(result) != null && !Hoplite.craftingAllowed()) {
            cir.setReturnValue(false);
        }
    }
}
