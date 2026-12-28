package com.goodcontent.threads;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

final class SurvivalPresentationBoundariesTest {
    @Test void strictCatalogueFieldsAndOptionalDefaults() {
        var row = JsonParser.parseString("""
            {"id":"first","concept_id":"first.unit","owner":"threads","category":"First use",
             "headline":"Start here","body":"Now prepare the item.","action":"Use the item carefully","art":"threads:first.png"}
            """).getAsJsonObject();
        assertEquals("", LoadingBrief.parse(row).requiresMod());
        row.addProperty("requires_mod", false);
        assertTrue(assertThrows(IllegalArgumentException.class, () -> LoadingBrief.parse(row)).getMessage().contains("requires_mod"));
        row.remove("requires_mod");
        row.addProperty("headline", 123);
        assertTrue(assertThrows(IllegalArgumentException.class, () -> LoadingBrief.parse(row)).getMessage().contains("headline"));
        row.addProperty("headline", "Start here");
        row.addProperty("category", "   ");
        assertThrows(IllegalArgumentException.class, () -> LoadingBrief.parse(row));
        var hint = JsonParser.parseString("""
            {"id":"first","concept_id":"first.unit","pool":"core","text":"Start here",
             "contexts":[],"sources":["unit"],"surfaces":["death"],"required_mods":[false]}
            """).getAsJsonObject();
        assertTrue(assertThrows(IllegalArgumentException.class, () -> DeathHint.parse(hint)).getMessage().contains("required_mods[0]"));
    }

    @Test void shortFinalRowAndResizeRetainVisibleSelection() {
        var wide = ThreadLibraryLayout.calculate(520, 105, 7, 0);
        var narrow = ThreadLibraryLayout.calculate(499, 105, 7, 0);
        assertEquals(3, wide.reveal(6, 0));
        assertEquals(6, narrow.reveal(6, 3));
        assertEquals(4, wide.moveRow(3, 1, 5));
        assertEquals(4, wide.moveRow(4, 1, 5));
        assertEquals(2, wide.moveRow(4, -1, 5));
        assertEquals(1, ThreadDeckScreen.stepSelection(0, 1, 2));
        assertEquals(4, ThreadDeckScreen.stepSelection(3, 1, 5));
    }

    @Test void visibleLessonHistoryOmitsSkippedPagesAndAllowsRevisits() {
        var a = LoadingBriefs.FALLBACK;
        var b = new LoadingBrief("middle", "unit.middle", a.owner(), "", "", a.category(), a.headline(), a.body(), a.action(), a.art());
        var c = new LoadingBrief("ending", "unit.ending", a.owner(), "", "", a.category(), a.headline(), a.body(), a.action(), a.art());
        var none = new LoadingBriefRotation.State(Set.of(), "");
        var session = new LoadingBriefSession(List.of(a,b,c), none);
        session.move(1); session.move(1);
        var seen = session.commitDisplayed(none);
        assertEquals(Set.of(c.id()), seen.seen());
        assertSame(seen, session.commitDisplayed(seen));
        session.move(1);
        seen = session.commitDisplayed(seen);
        session.move(-1);
        seen = session.commitDisplayed(seen);
        assertEquals(Set.of(a.id(),c.id()), seen.seen());
        assertEquals(c.id(), seen.last());
    }

    @Test void automaticOwnershipIsLimitedToKnownOperationConsumers() {
        assertTrue(OperationOwners.automaticallyTracked("com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity"));
        assertTrue(OperationOwners.automaticallyTracked("slimeknights.tconstruct.smeltery.block.entity.controller.SmelteryBlockEntity"));
        assertFalse(OperationOwners.automaticallyTracked("net.minecraft.world.level.block.entity.ChestBlockEntity"));
        assertFalse(OperationOwners.automaticallyTracked("net.minecraft.world.level.block.entity.SignBlockEntity"));
    }

    @Test void shippedDiscoveryHasNoSifterOrMalumRoute() {
        assertTrue(ThreadSignals.matchingRoutes("geology_sift", "completed").isEmpty());
        assertTrue(ThreadSignals.matchingRoutes("spirit_ritual", "malum").isEmpty());
        assertFalse(ThreadSignals.matchingRoutes("onboarding_elapsed", "active_30_seconds").isEmpty());
    }

    @Test void shortWideLessonArtKeepsBothPaddedBorders() {
        var layout = LoadingBriefLayout.calculate(724, 240, false, 2);
        assertTrue(layout.showArt());
        assertEquals(layout.artHeight() * 2, layout.artWidth());
        assertTrue(layout.artY() >= layout.panelY() + 12);
        assertTrue(layout.artY() + layout.artHeight() <= layout.panelY() + layout.panelHeight() - 12);
    }
}
