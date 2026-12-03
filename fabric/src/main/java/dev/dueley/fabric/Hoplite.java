package dev.dueley.fabric;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Hoplitified mode: the starting kit (with the Trapper's Shovel) and the two craftable Hoplite items (Smelter's
 * Pickaxe, Lumberjack's Axe). The craftable items and their recipes are data-driven
 * ({@code data/dueley/recipe/*.json}); this class builds the kit, gates the recipes and runs the abilities. A Hoplite
 * item is recognised by its {@code minecraft:custom_data} marker {@code {dueley_hoplite_item:"..."}}, never by its name
 * (so renaming it in an anvil changes nothing).
 */
public final class Hoplite {
    /** Custom data key of the marker (the plugin uses the persistent-data key {@code dueley:hoplite_item}). */
    public static final String MARKER_KEY = "dueley_hoplite_item";
    public static final String SMELTERS_PICKAXE = "smelters_pickaxe";
    public static final String LUMBERJACKS_AXE = "lumberjacks_axe";
    public static final String TRAPPERS_SHOVEL = "trappers_shovel";

    /** The recipes (data/dueley/recipe/<id>.json), unlocked in the recipe book when the kit is given. */
    public static final List<ResourceKey<Recipe<?>>> RECIPES = List.of(recipeKey(SMELTERS_PICKAXE), recipeKey(LUMBERJACKS_AXE));

    /** Lumberjack's Axe: at most this many extra logs per swing. */
    public static final int LUMBERJACK_MAX_LOGS = 128;

    /** Smelter's Pickaxe: an explicit map (a generic furnace lookup would also smelt sand into glass etc.). */
    private static final Map<Item, Item> SMELTED = Map.ofEntries(
            Map.entry(Items.RAW_IRON, Items.IRON_INGOT),
            Map.entry(Items.RAW_GOLD, Items.GOLD_INGOT),
            Map.entry(Items.RAW_COPPER, Items.COPPER_INGOT),
            Map.entry(Items.ANCIENT_DEBRIS, Items.NETHERITE_SCRAP),
            // the ore blocks themselves (Silk Touch)
            Map.entry(Items.IRON_ORE, Items.IRON_INGOT),
            Map.entry(Items.DEEPSLATE_IRON_ORE, Items.IRON_INGOT),
            Map.entry(Items.GOLD_ORE, Items.GOLD_INGOT),
            Map.entry(Items.DEEPSLATE_GOLD_ORE, Items.GOLD_INGOT),
            Map.entry(Items.NETHER_GOLD_ORE, Items.GOLD_INGOT),
            Map.entry(Items.COPPER_ORE, Items.COPPER_INGOT),
            Map.entry(Items.DEEPSLATE_COPPER_ORE, Items.COPPER_INGOT));

    /** Set while the Lumberjack's Axe breaks the extra logs, so those breaks don't trigger the ability again. */
    private static boolean felling;

    private Hoplite() {
    }

    private static ResourceKey<Recipe<?>> recipeKey(String id) {
        return ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("dueley", id));
    }

    static void register() {
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer p && level instanceof ServerLevel serverLevel) {
                fellTree(serverLevel, p, pos, state);
            }
        });
    }

    // ═════════════════════════ items ═════════════════════════

    /** The Hoplite marker of this item ("smelters_pickaxe", ...), or null. Works on stacks and recipe results. */
    public static String marker(DataComponentGetter item) {
        if (item == null || (item instanceof ItemStack stack && stack.isEmpty())) {
            return null;
        }
        CustomData data = item.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        return data.copyTag().getString(MARKER_KEY).orElse(null);
    }

    public static boolean is(ItemStack stack, String id) {
        return id.equals(marker(stack));
    }

    /** The starting kit, in hotbar order: plain vanilla items, except the Trapper's Shovel. */
    public static List<ItemStack> kit(RegistryAccess registries) {
        return List.of(
                new ItemStack(Items.STONE_SWORD),
                new ItemStack(Items.STONE_PICKAXE),
                new ItemStack(Items.STONE_AXE),
                trappersShovel(registries),
                new ItemStack(Items.COOKED_BEEF, 64),
                new ItemStack(Items.OAK_LOG, 16));
    }

    /** Trapper's Shovel: diamond shovel, Efficiency V, Unbreaking X; gravel mined with it always drops flint. */
    public static ItemStack trappersShovel(RegistryAccess registries) {
        ItemStack shovel = new ItemStack(Items.DIAMOND_SHOVEL);
        shovel.set(DataComponents.CUSTOM_NAME, Msg.item("<aqua><b>Trapper's Shovel"));
        shovel.set(DataComponents.LORE, new ItemLore(List.of(
                Msg.item("<gray>Gravel you mine with it"),
                Msg.item("<gray>always drops flint."))));
        HolderLookup.RegistryLookup<Enchantment> enchantments = registries.lookupOrThrow(Registries.ENCHANTMENT);
        ItemEnchantments.Mutable levels = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        levels.set(enchantments.getOrThrow(Enchantments.EFFICIENCY), 5);
        levels.set(enchantments.getOrThrow(Enchantments.UNBREAKING), 10);
        shovel.set(DataComponents.ENCHANTMENTS, levels.toImmutable());
        CompoundTag tag = new CompoundTag();
        tag.putString(MARKER_KEY, TRAPPERS_SHOVEL);
        shovel.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return shovel;
    }

    // ═════════════════════════ recipes ═════════════════════════

    /** Do the Hoplite recipes work right now? Only during a Hoplitified match (countdown, gather or fight). */
    public static boolean craftingAllowed() {
        GameManager game = DueleyMod.game();
        if (game == null || game.matchMode() != MatchMode.HOPLITIFIED) {
            return false;
        }
        GameState state = game.state();
        return state == GameState.COUNTDOWN || state == GameState.GATHER || state == GameState.FIGHT;
    }

    // ═════════════════════════ abilities ═════════════════════════

    private static boolean survival(Entity entity) {
        return entity instanceof ServerPlayer p && p.gameMode() == GameType.SURVIVAL;
    }

    /**
     * Smelter's Pickaxe and Trapper's Shovel: change the drops of a block a player mined. Called with the drops
     * vanilla computed (Fortune already applied); returns the list to drop instead.
     */
    public static List<ItemStack> modifyDrops(BlockState state, Entity entity, ItemInstance tool, List<ItemStack> drops) {
        if (!survival(entity)) {
            return drops;
        }
        String id = marker(tool);
        if (TRAPPERS_SHOVEL.equals(id) && state.is(Blocks.GRAVEL)) {
            List<ItemStack> flint = new ArrayList<>();
            flint.add(new ItemStack(Items.FLINT));
            return flint;
        }
        if (SMELTERS_PICKAXE.equals(id)) {
            List<ItemStack> smelted = new ArrayList<>(drops.size());
            for (ItemStack drop : drops) {
                Item result = SMELTED.get(drop.getItem());
                smelted.add(result == null ? drop : new ItemStack(result, drop.getCount())); // keep the count
            }
            return smelted;
        }
        return drops;
    }

    /**
     * Lumberjack's Axe: breaking a log (not sneaking) also breaks every log connected to it (26-neighbourhood, any
     * #logs), up to {@link #LUMBERJACK_MAX_LOGS}. Each extra log is broken like the player mined it, so it drops
     * normally and costs 1 durability (Unbreaking applies); it stops before the axe would break.
     */
    private static void fellTree(ServerLevel level, ServerPlayer p, BlockPos origin, BlockState state) {
        if (felling || p.isShiftKeyDown() || !survival(p) || !state.is(BlockTags.LOGS)) {
            return;
        }
        ItemStack axe = p.getMainHandItem();
        if (!is(axe, LUMBERJACKS_AXE)) {
            return;
        }
        felling = true;
        try {
            Deque<BlockPos> queue = new ArrayDeque<>();
            Set<BlockPos> seen = new HashSet<>();
            queue.add(origin);
            seen.add(origin);
            int broken = 0;
            while (!queue.isEmpty() && broken < LUMBERJACK_MAX_LOGS) {
                BlockPos pos = queue.poll();
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            BlockPos next = pos.offset(dx, dy, dz);
                            if (broken >= LUMBERJACK_MAX_LOGS || !seen.add(next) || !level.getBlockState(next).is(BlockTags.LOGS)) {
                                continue;
                            }
                            // the axe must still be the Lumberjack's Axe and survive one more point of damage. Fabric's
                            // AFTER event fires before vanilla damages the tool for the first log, so that point is
                            // still owed: keep it in reserve (+1), or the first log's damage would break the axe.
                            ItemStack held = p.getMainHandItem();
                            if (!is(held, LUMBERJACKS_AXE)
                                    || (held.isDamageableItem() && held.getDamageValue() + 2 >= held.getMaxDamage())) {
                                return;
                            }
                            // like a player breaking it: Fabric's break events (protection), drops with the tool's
                            // enchantments, tool damage (1 per log, Unbreaking applies), stats and hunger
                            if (p.gameMode.destroyBlock(next)) {
                                broken++;
                                queue.add(next);
                            }
                        }
                    }
                }
            }
        } finally {
            felling = false;
        }
    }
}
