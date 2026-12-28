package com.goodcontent.threads;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.*;

final class EarlyTeachingTest {
    @Test void timerPausesAndAwardsExactlyOnce() {
        var timer = new OnboardingTimer(600);
        for (int i=0;i<600;i++) assertFalse(timer.tick(true));
        assertEquals(600,timer.remaining());
        for (int i=0;i<599;i++) assertFalse(timer.tick(false));
        assertEquals(1,timer.remaining());
        assertFalse(timer.tick(true));
        assertTrue(timer.tick(false));
        assertFalse(timer.tick(false));
    }
    @Test void persistedRemainderAndSpectatorTransitionsResumeWithoutReset() {
        var timer = new OnboardingTimer(17);
        assertFalse(timer.tick(false));
        assertFalse(timer.tick(true));
        var reconnected = new OnboardingTimer(timer.remaining());
        for(int i=0;i<15;i++) assertFalse(reconnected.tick(false));
        assertTrue(reconnected.tick(false));
        var zero = new OnboardingTimer(0);
        assertFalse(zero.tick(true)); assertTrue(zero.tick(false)); assertFalse(zero.tick(false));
    }
    @Test void backpackMatchesOnlyCraftedTableAndRouteIsConsistent() {
        var route = ThreadArt.BY_ID.get("make_backpack").discoveryRoutes().get(0);
        assertEquals("crafting_table_crafted",route.type()); assertEquals("first",route.value());
    }
    @Test void blockBreakChecksHeldTinkersToolWithoutPollingOrCountingTools() throws Exception {
        var source = Files.readString(Path.of("src/main/java/com/goodcontent/threads/FirstUseCues.java"));
        var handler = source.substring(source.indexOf("@SubscribeEvent(priority = EventPriority.LOWEST)\n    public static void brokeBlock"),
            source.indexOf("@SubscribeEvent public static void pickedUp"));
        assertTrue(handler.contains("BlockEvent.BreakEvent event"));
        assertTrue(handler.contains("event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player)"));
        assertTrue(handler.contains("ItemStack held = player.getMainHandItem()"));
        assertTrue(handler.contains("key.getNamespace().equals(\"tconstruct\")"));
        assertTrue(handler.contains("inspectItem(player, held)"));
        assertTrue(source.contains("stack.getDamageValue() * 5 >= stack.getMaxDamage() * 4"));
        assertTrue(source.contains("once(player, \"maintain_tinkers_tool\", \"tinkers_tool_low\", \"first\")"));
    }
    @Test void fieldToolsTeachAssemblyBeforeTravelAndWarnAboutDestructiveSwaps() {
        var start = ThreadArt.BY_ID.get("start_tinkers_tools");
        var route = start.discoveryRoutes().get(0);
        assertEquals("tinkers_tool_acquired", route.type());
        assertEquals("axe_or_pick", route.value());
        assertFalse(start.event().contains("You made"));
        assertTrue(start.cause().contains("Keep the flint whole"));
        assertTrue(start.action().contains("Part Builder") && start.action().contains("Tinker Station"));
        var font = ThreadArt.BY_ID.get("find_dimensional_font").discoveryRoutes().get(0);
        assertEquals("tinkers_pick_use", font.type());
        assertEquals("mining", font.value());
        var maintenance = ThreadArt.BY_ID.get("maintain_tinkers_tool");
        assertEquals(Set.of("tinkers_tool_low", "tinkers_part_acquired"), maintenance.discoveryRoutes().stream()
            .map(ThreadDefinition.Route::type).collect(Collectors.toSet()));
        assertTrue(maintenance.discoveryRoutes().stream().allMatch(r -> r.value().equals("first")));
        assertTrue(maintenance.cause().contains("inventory crafting grid"));
        assertTrue(maintenance.action().contains("destroys the old part and its affixes"));
    }
    @Test void authoredAndPackagedIdsMatchAndCutsHaveNoRoutes() throws Exception {
        var authored=JsonParser.parseString(Files.readString(Path.of("authoring/discoveries.json")))
            .getAsJsonObject().getAsJsonArray("cards");
        var ids = new java.util.HashSet<String>();
        authored.forEach(row -> ids.add(row.getAsJsonObject().get("id").getAsString()));
        assertEquals(Set.copyOf(ThreadArt.IDS),ids); assertEquals(8,ids.size());
        assertTrue(java.util.Collections.disjoint(ids,Set.of("spirits_are_materials","underground_pressure_builds","returned_traces","deaths_door")));
        var types=ThreadArt.BY_ID.values().stream().flatMap(d->d.discoveryRoutes().stream()).map(ThreadDefinition.Route::type).collect(Collectors.toSet());
        assertTrue(java.util.Collections.disjoint(types,Set.of("spirit_acquired","depth_pressure","trace_return","deaths_door","straw_acquired","depth_warning","spirit_market_contact")));
        assertFalse(ThreadArt.BY_ID.containsKey("font_trip_time_budget"));
    }
    @Test void absentFontBudgetCueDoesNotStartAProximityScanOrLoadChunks() throws Exception {
        assertFalse(ThreadDefinitions.INSTANCE.contains("font_trip_time_budget"));
        String source = Files.readString(Path.of("src/main/java/com/goodcontent/threads/FirstUseCues.java"));
        int handler = source.indexOf("private static void inspectProximity(");
        int admission = source.indexOf("if (!ThreadDefinitions.INSTANCE.contains(FONT_BUDGET_CUE)) return;", handler);
        int scan = source.indexOf("BlockPos.betweenClosed(", handler);
        int loaded = source.indexOf("if (!level.hasChunkAt(pos)) continue;", handler);
        int read = source.indexOf("level.getBlockState(pos)", handler);
        assertTrue(handler >= 0 && admission > handler && scan > admission && loaded > scan && read > loaded);
    }
    @Test void clampedFacsimilePropertySelectsTheReviewedArtAcrossTheRange() throws Exception {
        var root = JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/assets/threads/models/item/thread_facsimile.json"))).getAsJsonObject();
        var overrides = root.getAsJsonArray("overrides");
        assertEquals(0f, ThreadArt.itemIndex("missing"));
        assertEquals(ThreadArt.BY_ID.size(), overrides.size());
        for (int i = 0; i < overrides.size(); i++) {
            String id = ThreadArt.IDS.get(i);
            var row = overrides.get(i).getAsJsonObject();
            float value = Math.max(0, Math.min(1, ThreadArt.itemIndex(id)));
            assertEquals(value, row.getAsJsonObject("predicate").get("threads:thread_index").getAsFloat());
            assertEquals("threads:item/thread_cards/" + (id.equals("sharp_edge") ? "first_hand_axe" : id),
                    row.get("model").getAsString());
        }
        assertNotEquals(ThreadArt.itemIndex("choose_return_point"), ThreadArt.itemIndex("find_dimensional_font"));
    }

    @Test void retiredProducersAreNotRegisteredAgainstThePackagedCatalogue() throws Exception {
        var roots = Path.of("src/main/java/com/goodcontent/threads");
        String hooks = Files.readString(roots.resolve("ProviderHooks.java"));
        var retired = Set.of("PackActionThreads", "WeatherTwoThreads", "DynamicTreeThreads", "PneumaticThreads",
                "DownedRevivalThreads", "PillagerCampaignThreads", "PlayerTraceThreads", "RailBeetleThreads",
                "SchematicSubstitutionThreads", "EconomyThreads", "RelicsThreads", "ArsNouveauThreads");
        for (String adapter : retired) assertFalse(hooks.contains(adapter + ".class"), adapter);
        var mixins = Files.readString(Path.of("src/main/resources/threads.mixins.json"));
        assertFalse(mixins.contains("ArsUpdateCasterMixin"));
        String cues = Files.readString(roots.resolve("FirstUseCues.java"));
        for (String witness : Set.of("LivingEntityUseItemEvent", "EntityMountEvent", "RightClickBlock",
                "AbstractFurnaceMenu", "EntityPlaceEvent", "AttackEntityEvent", "DRYABLE")) {
            assertFalse(cues.contains(witness), witness);
        }
        String ores = Files.readString(roots.resolve("compat/goodcontent/RealisticOresThreads.java"));
        assertFalse(ores.contains("EntityItemPickupEvent"));
        assertTrue(ores.contains("DepositSurveyEvent event"));
        var liveRoutes = ThreadDefinitions.INSTANCE.all().stream().flatMap(x -> x.discoveryRoutes().stream())
                .map(ThreadDefinition.Route::type).collect(Collectors.toSet());
        assertTrue(java.util.Collections.disjoint(liveRoutes, Set.of("vessel_moved", "storm_exposure", "storm_shelter",
                "relic_developed", "spell_effect", "geological_chunk", "create_manual_complete", "alloy_cast")));
        String press = Files.readString(roots.resolve("compat/CreateOutcomeThreads.java"));
        assertTrue(press.indexOf("PowerGridThreads.completed(press)") < press.indexOf("if (!OperationOwners.hasWorkObserver())"));
        assertTrue(press.contains("OperationOwners.workCompleted(crank"));
    }

    @Test void retiredVesselSamplerCannotObserveReconnectDisplacement() throws Exception {
        var sources = Path.of("src/main/java");
        try (var files = Files.walk(sources)) {
            for (var file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                String name = file.getFileName().toString();
                String source = Files.readString(file);
                if (name.equals("PackActionThreads.java")) {
                    assertFalse(source.contains("EventBusSubscriber"), "Retired sampler must not auto-register");
                } else if (!name.equals("ValkyrienSkiesThreads.java")) {
                    assertFalse(source.contains("PackActionThreads") || source.contains("ValkyrienSkiesThreads")
                            || source.contains("LearningSurfacesVessel"), "Live dependency on retired vessel sampling: " + file);
                }
            }
        }
        assertTrue(ThreadSignals.matchingRoutes("vessel_moved", "carried").isEmpty());
    }

    @Test void onlyTheEightSelectedCardsAreActive() {
        var catalogue = ThreadDefinitions.INSTANCE;
        assertEquals(java.util.List.of("choose_return_point", "sharp_edge", "first_hand_axe", "start_tinkers_tools",
            "make_backpack", "transplanted_cultivar", "maintain_tinkers_tool", "find_dimensional_font"),
            catalogue.all().stream().map(ThreadDefinition::id).toList());
        var state = new ThreadPlayerState();
        for (var id : ThreadArt.IDS) {
            boolean active = catalogue.all().stream().anyMatch(d -> d.id().equals(id));
            assertEquals(active, catalogue.contains(id), id);
            assertEquals(active, state.discover(id, "native", "test:1", "", 0), id);
        }
    }
    @Test void reloadDropsRetiredHistoryButPreservesRemainingCards() {
        var state = new ThreadPlayerState();
        state.known.addAll(Set.of("deaths_door", "manual_work"));
        state.discovered.add("manual_work");
        state.unread.add("manual_work");
        state.pendingNotices.add("manual_work");
        state.generationCounts.put("manual_work", 2);
        state.discover("first_hand_axe", "native", "keep:1", "", 0);
        state.markRead("first_hand_axe");
        var restored = ThreadPlayerState.fromTag(state.toTag());
        assertEquals(Set.of("first_hand_axe"), restored.known);
        assertTrue(restored.unread.isEmpty());
        assertEquals(Set.of("first_hand_axe"), restored.discovered);
        assertEquals(Set.of("first_hand_axe"), restored.pendingNotices);
        assertEquals(Set.of("first_hand_axe"), restored.generationCounts.keySet());
        assertFalse(restored.discover("manual_work", "native", "cut:1", "", 0));
        assertEquals(java.util.List.of("first_hand_axe"), ThreadDefinitions.INSTANCE.known(restored).stream().map(ThreadDefinition::id).toList());
    }
}
