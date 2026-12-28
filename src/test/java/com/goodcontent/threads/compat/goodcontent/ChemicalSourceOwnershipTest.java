package com.goodcontent.threads.compat.goodcontent;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class ChemicalSourceOwnershipTest {
    @Test void attributionSurvivesSaveAndRejectsReplacedMaterial() {
        UUID placer = UUID.randomUUID();
        BlockPos ore = new BlockPos(12, 47, -23), other = ore.east();
        var data = new ChemicalDiscoveryThreads.Sources();
        data.record(ore, placer, "ore_deposits:uranium_host");
        data.record(other, placer, "ore_deposits:thorium_host");
        var restored = ChemicalDiscoveryThreads.Sources.load(data.save(new CompoundTag()));
        assertEquals(placer, restored.owner(ore, "ore_deposits:uranium_host"));
        assertNull(restored.owner(ore, "minecraft:stone"));
        assertTrue(restored.isDirty());
        assertNull(restored.owner(ore, "ore_deposits:uranium_host"), "Stale attribution is removed, not merely hidden");
        assertEquals(placer, restored.owner(other, "ore_deposits:thorium_host"), "Another source keeps its owner");
        var nextRestart = ChemicalDiscoveryThreads.Sources.load(restored.save(new CompoundTag()));
        assertNull(nextRestart.owner(ore, "ore_deposits:uranium_host"));
        assertEquals(placer, nextRestart.owner(other, "ore_deposits:thorium_host"));
    }

    @Test void malformedDuplicateRowsCannotDisplaceAValidOriginOwner() {
        String block = "ore_deposits:uranium_host";
        UUID validOwner = UUID.randomUUID();
        var original = new ChemicalDiscoveryThreads.Sources();
        original.record(BlockPos.ZERO, validOwner, block);
        for (java.util.function.Consumer<CompoundTag> makeMalformed : java.util.List.<java.util.function.Consumer<CompoundTag>>of(
                row -> row.remove("pos"), row -> row.putInt("pos", 0), row -> row.remove("block"),
                row -> row.putInt("block", 0), row -> row.putString("block", "ore_deposits:"),
                row -> row.putString("block", "uranium_host"), row -> row.putString("block", "ore_deposits:INVALID"),
                row -> row.putString("owner", "not-a-uuid"))) {
            CompoundTag saved = original.save(new CompoundTag());
            var list = saved.getList("sources", Tag.TAG_COMPOUND);
            var malformed = list.getCompound(0).copy();
            malformed.putUUID("owner", UUID.randomUUID());
            makeMalformed.accept(malformed);
            list.add(malformed);
            var loaded = ChemicalDiscoveryThreads.Sources.load(saved);
            assertEquals(validOwner, loaded.owner(BlockPos.ZERO, block), malformed.toString());
            assertFalse(loaded.isDirty(), "Load must not rewrite the existing save on its own");
        }
    }

    @Test void NewPlacementReplacesPriorOwnerAndBreakClearsIt() {
        BlockPos pos = new BlockPos(-10, 20, 30);
        UUID first = UUID.randomUUID(), second = UUID.randomUUID();
        var data = new ChemicalDiscoveryThreads.Sources();
        data.record(pos, first, "ore_deposits:uranium_host");
        data.record(pos, second, "ore_deposits:uranium_host");
        var restored = ChemicalDiscoveryThreads.Sources.load(data.save(new CompoundTag()));
        assertEquals(second, restored.owner(pos, "ore_deposits:uranium_host"));
        restored.remove(pos);
        assertNull(ChemicalDiscoveryThreads.Sources.load(restored.save(new CompoundTag()))
            .owner(pos, "ore_deposits:uranium_host"));
    }
}
