package com.goodcontent.threads.gametest;

import com.goodcontent.seednurseries.api.event.CultivarHarvestEvent;
import com.goodcontent.seednurseries.api.event.WildVegetableDropEvent;
import com.goodcontent.depthscaledcaveencounters.api.event.CavePressureStartedEvent;
import com.goodcontent.depthscaledcaveencounters.api.event.CaveWarningEvent;
import com.goodcontent.timedexpeditions.api.event.FontEnterEvent;
import com.goodcontent.spiritshardtrading.api.event.SpiritAcquiredEvent;
import com.goodcontent.heatpipes.api.event.FoodThermalEpisodeEvent;
import com.goodcontent.threads.FirstUseCues;
import com.goodcontent.threads.ThreadPlayerState;
import com.goodcontent.nutritionandmetabolism.api.event.MetabolicDiscoveryEvent;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Real provider events traverse the Forge bus into the registered adapters. */
@GameTestHolder("threads")
@PrefixGameTestTemplate(false)
public final class ProviderRouteGameTests {
    @GameTest(template = "empty") public static void found_tools_teach_the_owner_before_travel(GameTestHelper h) {
        for (String provider : new String[]{"tconstruct", "seed_nurseries", "depth_scaled_cave_encounters",
                "timed_expeditions", "spirit_shard_trading", "heat_pipes", "nutrition_and_metabolism"}) {
            h.assertTrue(ModList.get().isLoaded(provider), "Provider route fixture requires loaded mod " + provider);
        }
        withPlayer(h, p -> {
            var close = new PlayerContainerEvent.Close(p, p.inventoryMenu);
            p.setItemInHand(InteractionHand.MAIN_HAND, tinkersItem("hand_axe"));
            FirstUseCues.containerClosed(close);
            known(h, p, "start_tinkers_tools");
            FirstUseCues.containerClosed(close);
            h.assertTrue(ThreadPlayerState.get(p).generationCounts.get("start_tinkers_tools") == 1, "Repeated inventory checks must not repeat the lesson");
        });
    }

    @GameTest(template = "empty") public static void found_pick_and_loose_part_routes(GameTestHelper h) {
        withPlayer(h, p -> {
            var close = new PlayerContainerEvent.Close(p, p.inventoryMenu);
            p.setItemInHand(InteractionHand.MAIN_HAND, tinkersItem("pickaxe"));
            p.setItemInHand(InteractionHand.OFF_HAND, tinkersItem("repair_kit"));
            FirstUseCues.containerClosed(close);
            known(h, p, "start_tinkers_tools");
            notAwarded(h, p, "maintain_tinkers_tool", "find_dimensional_font");
            p.setItemInHand(InteractionHand.OFF_HAND, tinkersItem("pick_head"));
            FirstUseCues.containerClosed(close);
            known(h, p, "maintain_tinkers_tool");
            var pos = h.absolutePos(BlockPos.ZERO);
            FirstUseCues.brokeBlock(new BlockEvent.BreakEvent(h.getLevel(), pos, Blocks.DIRT.defaultBlockState(), p));
            notAwarded(h, p, "find_dimensional_font");
            FirstUseCues.brokeBlock(new BlockEvent.BreakEvent(h.getLevel(), pos, Blocks.STONE.defaultBlockState(), p));
            known(h, p, "find_dimensional_font");
        });
    }

    private static net.minecraft.world.item.ItemStack tinkersItem(String path) {
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tconstruct", path));
        if (item == null) throw new AssertionError("Missing Tinkers item: " + path);
        return item.getDefaultInstance();
    }

    @GameTest(template = "empty") public static void depth_pressure_and_warning_routes(GameTestHelper h) {
        withPlayer(h, p -> {
            MinecraftForge.EVENT_BUS.post(new CavePressureStartedEvent(p, 21));
            MinecraftForge.EVENT_BUS.post(new CaveWarningEvent(p, UUID.randomUUID(), BlockPos.ZERO));
            notAwarded(h, p, "underground_pressure_builds", "cave_warning");
        });
    }

    @GameTest(template = "empty") public static void wild_cultivar_and_owned_harvest_routes(GameTestHelper h) {
        withPlayer(h, p -> {
            MinecraftForge.EVENT_BUS.post(new WildVegetableDropEvent(p, BlockPos.ZERO));
            MinecraftForge.EVENT_BUS.post(new CultivarHarvestEvent(p.serverLevel(), p.getUUID(), BlockPos.ZERO,
                "test_cultivar", UUID.randomUUID()));
            notAwarded(h, p, "bring_planting_stock_home");
            known(h, p, "transplanted_cultivar");
        });
    }

    @GameTest(template = "empty") public static void thermal_food_route(GameTestHelper h) {
        withPlayer(h, p -> {
            MinecraftForge.EVENT_BUS.post(new FoodThermalEpisodeEvent(p,
                new ResourceLocation("minecraft", "apple"), "gametest:frozen", FoodThermalEpisodeEvent.Stage.FROZEN_USE_REJECTED));
            notAwarded(h, p, "frozen_food");
        });
    }

    @GameTest(template = "empty") public static void metabolic_episode_route(GameTestHelper h) {
        withPlayer(h, p -> {
            MinecraftForge.EVENT_BUS.post(new MetabolicDiscoveryEvent(p,
                MetabolicDiscoveryEvent.Kind.SUGAR_CRASH, "Confirmed tempo crash"));
            notAwarded(h, p, "sugar_crash");
        });
    }

    @GameTest(template = "empty") public static void spirit_acquisition_route(GameTestHelper h) {
        withPlayer(h, p -> {
            MinecraftForge.EVENT_BUS.post(new SpiritAcquiredEvent(p,
                new ResourceLocation("malum", "arcane_spirit"), 1, UUID.randomUUID()));
            notAwarded(h, p, "spirits_are_materials");
        });
    }

    @GameTest(template = "empty") public static void font_transit_route(GameTestHelper h) {
        withPlayer(h, p -> {
            MinecraftForge.EVENT_BUS.post(new FontEnterEvent(p, UUID.randomUUID(),
                new ResourceLocation("timed_expeditions", "test_font"), p.serverLevel().dimension(),
                new ResourceLocation("timed_expeditions", "test_aggregate")));
            notAwarded(h, p, "font_travel");
        });
    }

    private static void known(GameTestHelper h, ServerPlayer p, String... ids) {
        for (String id : ids) h.assertTrue(ThreadPlayerState.get(p).known.contains(id), "Expected provider route " + id);
    }

    private static void notAwarded(GameTestHelper h, ServerPlayer p, String... ids) {
        var state = ThreadPlayerState.get(p);
        for (String id : ids) {
            h.assertFalse(state.known.contains(id), "Unexpected provider card: " + id);
            h.assertFalse(state.pendingNotices.contains(id), "Unexpected provider notice: " + id);
        }
    }

    private static void withPlayer(GameTestHelper h, Consumer<ServerPlayer> scenario) {
        var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "route-test"));
        try { scenario.accept(player); h.succeed(); }
        finally { ThreadPlayerState.forget(player); }
    }
}
