package com.goodcontent.threads.compat.goodcontent;
import com.goodcontent.partaffixes.api.event.RuinousFluxEvent;
import com.goodcontent.threads.ThreadSignals;
import net.minecraftforge.eventbus.api.SubscribeEvent;
public final class RuinousFluxThreads {
 @SubscribeEvent public static void mutated(RuinousFluxEvent event){ThreadSignals.emit(event.getPlayer(),"ruinous_flux","resolved",event.getPlayer().getUUID()+":mutation:"+event.getOperation(),event.getPart()+": "+(event.getDestroyed()?"destroyed":"permanently mutated"));}
}
