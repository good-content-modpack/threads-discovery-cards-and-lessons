package com.goodcontent.threads.compat.goodcontent;
import com.goodcontent.timedexpeditions.api.event.FontEnterEvent;
import com.goodcontent.threads.ThreadSignals;
import net.minecraftforge.eventbus.api.SubscribeEvent;
public final class DimensionDrinkThreads {
    private DimensionDrinkThreads() {}
    @SubscribeEvent public static void enteredFont(FontEnterEvent event) {
        ThreadSignals.emit(event.getPlayer(), "font_transit", "depart", event.getRunId().toString());
    }
}
