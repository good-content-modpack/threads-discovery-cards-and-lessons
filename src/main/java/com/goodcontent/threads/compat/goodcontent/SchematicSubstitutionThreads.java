package com.goodcontent.threads.compat.goodcontent;
import com.goodcontent.lineage.api.event.SchematicSubstitutionEvent;
import com.goodcontent.threads.ThreadSignals;
import net.minecraftforge.eventbus.api.SubscribeEvent;
public final class SchematicSubstitutionThreads {
 @SubscribeEvent public static void placed(SchematicSubstitutionEvent event){ThreadSignals.emit(event.level.getServer(),event.owner,"schematic_substitute","placed",event.operation.toString(),event.source+" replaced by "+event.target+" at "+event.position.toShortString());}
}
