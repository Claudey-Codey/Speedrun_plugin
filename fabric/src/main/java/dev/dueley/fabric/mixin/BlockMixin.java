package dev.dueley.fabric.mixin;

import dev.dueley.fabric.Hoplite;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Hoplite abilities that change block drops (Smelter's Pickaxe, Trapper's Shovel): the drops of a block broken by an
 * entity with a tool (what Block#playerDestroy drops). Server only (takes a ServerLevel).
 */
@Mixin(Block.class)
public abstract class BlockMixin {
    @Inject(method = "getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemInstance;)Ljava/util/List;",
            at = @At("RETURN"), cancellable = true)
    private static void dueley$hopliteDrops(BlockState state, ServerLevel level, BlockPos pos, BlockEntity blockEntity,
                                            Entity entity, ItemInstance tool, CallbackInfoReturnable<List<ItemStack>> cir) {
        List<ItemStack> drops = cir.getReturnValue();
        List<ItemStack> changed = Hoplite.modifyDrops(state, entity, tool, drops);
        if (changed != drops) {
            cir.setReturnValue(changed);
        }
    }
}
