package com.goodcontent.threads;

import com.goodcontent.threads.compat.Ae2Threads;
import com.goodcontent.threads.compat.BloodMagicThreads;
import com.goodcontent.threads.compat.PowerGridThreads;
import com.goodcontent.threads.compat.TConstructThreads;
import com.goodcontent.threads.compat.goodcontent.DimensionDrinkThreads;
import com.goodcontent.threads.compat.goodcontent.ArcaneChunkLoaderThreads;
import com.goodcontent.threads.compat.goodcontent.HeatSyncThreads;
import com.goodcontent.threads.compat.goodcontent.RpgStatsThreads;
import com.goodcontent.threads.compat.goodcontent.RealisticOresThreads;
import com.goodcontent.threads.compat.goodcontent.WaterSurvivalThreads;
import com.goodcontent.threads.compat.goodcontent.WorldLifecycleThreads;
import com.goodcontent.threads.compat.goodcontent.BetterContentFixesThreads;
import com.goodcontent.threads.compat.goodcontent.SystemicSalienceThreads;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;

/** Optional provider adapters; gameplay authority stays with each provider. */
final class ProviderHooks {
    private ProviderHooks() {}

    static void register() {
        // Only register observers needed by an authored discovery or independent provider work.
        if (ModList.get().isLoaded("depth_scaled_cave_encounters")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.DepthDirectorThreads.class);
        if (ModList.get().isLoaded("seed_nurseries")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.CultivarThreads.class);
        if (ModList.get().isLoaded("part_affixes")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.RuinousFluxThreads.class);
        if (ModList.get().isLoaded("oc2r_machine_controls")) MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.ComputerOperationThreads.class);
        if (ModList.get().isLoaded("ae2")) {
            MinecraftForge.EVENT_BUS.register(Ae2Threads.class);
        }
        if (ModList.get().isLoaded("powered_chunk_loaders")) {
            MinecraftForge.EVENT_BUS.register(ArcaneChunkLoaderThreads.class);
        }
        if (ModList.get().isLoaded("heat_pipes")) {
            MinecraftForge.EVENT_BUS.register(HeatSyncThreads.class);
        }
        if (ModList.get().isLoaded("water_collection")) {
            MinecraftForge.EVENT_BUS.register(WaterSurvivalThreads.class);
        }
        if (ModList.get().isLoaded("lineage")) {
            MinecraftForge.EVENT_BUS.register(WorldLifecycleThreads.class);
        }
        if (ModList.get().isLoaded("cross_mod_fixes")) {
            MinecraftForge.EVENT_BUS.register(BetterContentFixesThreads.class);
        }
        if (ModList.get().isLoaded("nutrition_and_metabolism")) {
            MinecraftForge.EVENT_BUS.register(SystemicSalienceThreads.class);
            MinecraftForge.EVENT_BUS.register(com.goodcontent.threads.compat.goodcontent.MetabolicDiscoveryThreads.class);
        }
        if (ModList.get().isLoaded("timed_expeditions")) {
            MinecraftForge.EVENT_BUS.register(DimensionDrinkThreads.class);
        }
        if (ModList.get().isLoaded("per_life_rpg_stats")) {
            MinecraftForge.EVENT_BUS.register(RpgStatsThreads.class);
        }
        if (ModList.get().isLoaded("ore_deposits")) {
            MinecraftForge.EVENT_BUS.register(RealisticOresThreads.class);
        }
        if (ModList.get().isLoaded("powergrid")) {
            MinecraftForge.EVENT_BUS.register(PowerGridThreads.class);
        }
        if (ModList.get().isLoaded("bloodmagic")) {
            MinecraftForge.EVENT_BUS.register(BloodMagicThreads.class);
        }
        if (ModList.get().isLoaded("tconstruct")) {
            MinecraftForge.EVENT_BUS.register(TConstructThreads.class);
        }
    }
}
