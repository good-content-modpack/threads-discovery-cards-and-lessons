package com.goodcontent.threads.compat.goodcontent;

import com.goodcontent.threads.ThreadSignals;
import com.goodcontent.lineage.PrestigeService;
import com.goodcontent.lineage.api.LineagePlayerDataApi;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.io.IOException;
import java.util.UUID;

/** Maps World Lifecycle Manager's durable lineage actions into correlated Thread evidence. */
public final class WorldLifecycleThreads {
    private WorldLifecycleThreads() {}

    /** Player visit history is itself stored in this lineage; a new visitor is not a successor. */
    public static boolean verifySuccessor(net.minecraft.server.level.ServerPlayer player) {
        try {
            ResourceLocation key = new ResourceLocation("threads", "discovery_visit");
            CompoundTag previous = readPlayerData(player.server, key, player.getUUID());
            long current = generation(player.server);
            String lineage = lineageId(player.server);
            var visit = nextVisit(previous, lineage, current);
            if (visit == null) return false;
            if (visit != previous) writePlayerData(player.server, key, player.getUUID(), visit);
            return visit.getBoolean("pending");
        } catch (IOException failure) {
            com.mojang.logging.LogUtils.getLogger().warn("Could not verify the auxiliary Threads successor visit", failure);
            return false;
        }
    }

    static CompoundTag nextVisit(CompoundTag previous, String lineage, long current) {
        boolean sameLineage = previous.contains("generation", net.minecraft.nbt.Tag.TAG_LONG)
                && lineage.equals(previous.getString("lineage"));
        if (sameLineage && current < previous.getLong("generation")) return null;
        if (sameLineage && current == previous.getLong("generation") && previous.contains("pending", net.minecraft.nbt.Tag.TAG_BYTE)) return previous;
        boolean successor = sameLineage && (current > previous.getLong("generation") || previous.getBoolean("pending"));
        CompoundTag visit = new CompoundTag();
        visit.putString("lineage", lineage); visit.putLong("generation", current); visit.putBoolean("pending", successor);
        return visit;
    }

    public static void successorRecorded(net.minecraft.server.level.ServerPlayer player) {
        try {
            ResourceLocation key = new ResourceLocation("threads", "discovery_visit");
            CompoundTag visit = readPlayerData(player.server, key, player.getUUID());
            visit.putBoolean("pending", false); writePlayerData(player.server, key, player.getUUID(), visit);
        } catch (IOException failure) {
            com.mojang.logging.LogUtils.getLogger().warn("Could not acknowledge the Threads successor visit; keeping it pending", failure);
        }
    }

    public static long generation(MinecraftServer server) throws IOException {
        return PrestigeService.lineage(server).generation();
    }

    public static String lineageId(MinecraftServer server) throws IOException {
        return PrestigeService.lineage(server).lineageId();
    }

    public static CompoundTag readPlayerData(
        MinecraftServer server,
        ResourceLocation key,
        UUID playerId
    ) throws IOException {
        return LineagePlayerDataApi.read(server, key, playerId);
    }

    public static void writePlayerData(
        MinecraftServer server,
        ResourceLocation key,
        UUID playerId,
        CompoundTag value
    ) throws IOException {
        LineagePlayerDataApi.write(server, key, playerId, value);
    }
}
