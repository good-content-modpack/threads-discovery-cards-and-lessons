package com.goodcontent.threads;

import com.goodcontent.threads.compat.TConstructThreads;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** One-time personal teaching cues; item and movement work follows relevant changes. */
public final class FirstUseCues {
    private static final String FONT_BUDGET_CUE = "font_trip_time_budget";
    private static final TagKey<net.minecraft.world.item.Item> SHARDS = TagKey.create(Registries.ITEM, new ResourceLocation("cross_mod_fixes", "knapped_shards"));
    private static final TagKey<net.minecraft.world.item.Item> PARTS = TagKey.create(Registries.ITEM, new ResourceLocation("tconstruct", "parts"));
    private static final TagKey<net.minecraft.world.item.Item> MULTIPART = TagKey.create(Registries.ITEM, new ResourceLocation("tconstruct", "modifiable/multipart"));
    private static final Map<UUID, OnboardingTimer> ACTIVE_TIMERS = new HashMap<>();
    private static final Map<UUID, BlockPos> LAST_PROXIMITY_CHECK = new HashMap<>();

    private FirstUseCues() {}

    private static void once(ServerPlayer player, String id, String type, String value) {
        if (!ThreadDefinitions.INSTANCE.contains(id) || ThreadPlayerState.get(player).known.contains(id)) return;
        ThreadSignals.emit(player, type, value, player.getUUID() + ":" + id);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isSpectator()) once(player, "choose_return_point", "first_spectator_spawn", "entered");
        inspectInventory(player);
        inspectProximity(player, true);
        if (!ThreadPlayerState.get(player).known.contains("sharp_edge")) {
            ACTIVE_TIMERS.put(player.getUUID(), OnboardingTimer.restore(player.getPersistentData()));
        }
    }

    @SubscribeEvent public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        OnboardingTimer timer = ACTIVE_TIMERS.get(player.getUUID());
        if (timer == null) return;
        if (ThreadPlayerState.get(player).known.contains("sharp_edge")) {
            ACTIVE_TIMERS.remove(player.getUUID());
            return;
        }
        if (timer.tick(player.isSpectator())) {
            ACTIVE_TIMERS.remove(player.getUUID());
            once(player, "sharp_edge", "onboarding_elapsed", "active_30_seconds");
            timer.checkpoint(player.getPersistentData());
        }
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        OnboardingTimer timer = ACTIVE_TIMERS.remove(player.getUUID());
        if (timer != null) timer.checkpoint(player.getPersistentData());
        LAST_PROXIMITY_CHECK.remove(player.getUUID());
    }

    @SubscribeEvent public static void stopping(ServerStoppingEvent event) {
        for (var player : event.getServer().getPlayerList().getPlayers()) {
            var timer = ACTIVE_TIMERS.get(player.getUUID());
            if (timer != null) timer.checkpoint(player.getPersistentData());
        }
    }

    @SubscribeEvent public static void stopped(ServerStoppedEvent event) {
        ACTIVE_TIMERS.clear();
        LAST_PROXIMITY_CHECK.clear();
    }

    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LAST_PROXIMITY_CHECK.remove(player.getUUID());
            inspectProximity(player, true);
        }
    }

    /** Called after the server accepts a movement packet, not from a player tick. */
    public static void moved(ServerPlayer player) {
        inspectProximity(player, false);
    }

    private static void inspectProximity(ServerPlayer player, boolean force) {
        if (!ThreadDefinitions.INSTANCE.contains(FONT_BUDGET_CUE)) return;
        BlockPos center = player.blockPosition();
        BlockPos last = LAST_PROXIMITY_CHECK.get(player.getUUID());
        if (!force && last != null && last.distManhattan(center) < 3) return;
        LAST_PROXIMITY_CHECK.put(player.getUUID(), center.immutable());
        if (ThreadPlayerState.get(player).known.contains(FONT_BUDGET_CUE)) return;
        var level = player.serverLevel();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -2, -4), center.offset(4, 2, 4))) {
            if (!level.hasChunkAt(pos)) continue;
            ResourceLocation key = ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos).getBlock());
            if (key != null && key.toString().equals("timed_expeditions:dimensional_font")) {
                once(player, FONT_BUDGET_CUE, "font_approach", "first");
                break;
            }
        }
    }

    private static void inspectInventory(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().items) inspectItem(player, stack);
        inspectItem(player, player.getOffhandItem());
    }

    private static void inspectItem(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null) return;
        String item = key.toString();
        if (!player.isSpectator() && stack.is(SHARDS)) once(player, "first_hand_axe", "knapped_shard_acquired", "first");
        if (player.isSpectator()) return;
        if (item.equals("tconstruct:hand_axe") || item.equals("tconstruct:pickaxe"))
            once(player, "start_tinkers_tools", "tinkers_tool_acquired", "axe_or_pick");
        if ((key.getNamespace().equals("tconstruct") || stack.is(MULTIPART)) && stack.isDamageableItem()
                && stack.getDamageValue() * 5 >= stack.getMaxDamage() * 4)
            once(player, "maintain_tinkers_tool", "tinkers_tool_low", "first");
        else if (stack.is(PARTS) && ModList.get().isLoaded("tconstruct") && TConstructThreads.isToolPart(stack))
            once(player, "maintain_tinkers_tool", "tinkers_part_acquired", "first");
    }

    // BreakEvent precedes this block's durability cost; inspect the current wear on each break.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void brokeBlock(BlockEvent.BreakEvent event) {
        if (event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player)) return;
        ItemStack held = player.getMainHandItem();
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(held.getItem());
        if (key == null || player.isSpectator()) return;
        if (key.getNamespace().equals("tconstruct") || held.is(MULTIPART)) inspectItem(player, held);
        if (key.toString().equals("tconstruct:pickaxe") && event.getState().is(BlockTags.MINEABLE_WITH_PICKAXE))
            once(player, "find_dimensional_font", "tinkers_pick_use", "mining");
    }

    @SubscribeEvent public static void pickedUp(PlayerEvent.ItemPickupEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) inspectItem(player, event.getStack());
    }
    @SubscribeEvent public static void containerClosed(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player) inspectInventory(player);
    }
    @SubscribeEvent public static void equipmentChanged(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSlot() == EquipmentSlot.MAINHAND)
            inspectItem(player, event.getTo());
    }
    @SubscribeEvent public static void crafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        inspectItem(player, event.getCrafting());
        ResourceLocation item = ForgeRegistries.ITEMS.getKey(event.getCrafting().getItem());
        if (item != null && isBackpackCraft(item.toString()))
            once(player, "make_backpack", "crafting_table_crafted", "first");
    }
    static boolean isBackpackCraft(String item) { return item.equals("minecraft:crafting_table"); }

    @SubscribeEvent public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        LAST_PROXIMITY_CHECK.remove(player.getUUID());
        inspectProximity(player, true);
    }

}
