package dev.dueley.fabric.mixin;

import dev.dueley.fabric.Hoplite;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Hoplite recipes (data/dueley/recipe, recognised by the marker on their result) only match during a Hoplitified
 * match; otherwise the crafting result stays empty. Recipes are only matched on the server.
 */
@Mixin(ShapelessRecipe.class)
public abstract class ShapelessRecipeMixin {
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
