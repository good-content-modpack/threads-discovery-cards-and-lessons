package com.goodcontent.threads.compat.goodcontent;
import com.goodcontent.seednurseries.api.event.CultivarHarvestEvent;
import com.goodcontent.seednurseries.api.event.WildVegetableDropEvent;
import com.goodcontent.threads.ThreadSignals;
import net.minecraftforge.eventbus.api.SubscribeEvent;
public final class CultivarThreads {
 @SubscribeEvent public static void harvest(CultivarHarvestEvent event){ThreadSignals.emit(event.level.getServer(),event.owner,"cultivar_harvest","overworld",event.planting.toString(),event.cultivar+" at "+event.position.toShortString());}
 @SubscribeEvent public static void wildVegetable(WildVegetableDropEvent event){ThreadSignals.emit(event.player,"wild_vegetable_seedless","first",event.player.getUUID()+":wild:"+event.position.asLong());}
}
