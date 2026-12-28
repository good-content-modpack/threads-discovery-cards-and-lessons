package com.goodcontent.threads;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Keep one illustration on the left-hand page for the duration of a launch. */
@Mod.EventBusSubscriber(modid = LearningSurfaces.MOD_ID, value = Dist.CLIENT)
public final class MenuSketchClient {
    private static ResourceLocation sketch;

    @SubscribeEvent public static void init(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof TitleScreen)) return;
        var resources = Minecraft.getInstance().getResourceManager();
        if (sketch != null && resources.getResource(sketch).isPresent()) return;
        var art = resources.listResources("textures/gui/menu_sketches",
            id -> id.getNamespace().equals(LearningSurfaces.MOD_ID) && id.getPath().endsWith(".png"))
            .keySet().stream().toList();
        sketch = art.isEmpty() ? null : art.get(ThreadLocalRandom.current().nextInt(art.size()));
    }

    @SubscribeEvent public static void render(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof TitleScreen screen) || sketch == null
                || screen.width < 320 || screen.height < 200) return;
        float scale = Math.min(screen.width * .405f / 512, screen.height * .79f / 342);
        int width = Math.round(512 * scale), height = Math.round(342 * scale);
        int x = Math.round(screen.width * .2675f) - width / 2;
        int y = (screen.height - height) / 2;
        for (var child : screen.children()) {
            if (child instanceof AbstractWidget widget && widget.visible && overlaps(x, y, width, height,
                    widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight())) return;
        }
        var graphics = event.getGuiGraphics();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        graphics.blit(sketch, x, y, width, height, 0, 0, 512, 342, 512, 342);
        graphics.pose().popPose();
    }

    static boolean overlaps(int x, int y, int w, int h, int bx, int by, int bw, int bh) {
        return bw > 0 && bh > 0 && x < bx + bw && bx < x + w && y < by + bh && by < y + h;
    }
}
