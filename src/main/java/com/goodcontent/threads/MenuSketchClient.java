package com.goodcontent.threads;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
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
        var page = layout(screen.width, screen.height);
        var graphics = event.getGuiGraphics();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        graphics.blit(sketch, page.x(), page.y(), page.width(), page.height(), 0, 0, 512, 342, 512, 342);
        graphics.pose().popPose();
    }

    record Bounds(int x, int y, int width, int height) {}

    static Bounds layout(int screenWidth, int screenHeight) {
        float scale = Math.min(screenWidth * .405f / 512, screenHeight * .79f / 342);
        int width = Math.round(512 * scale), height = Math.round(342 * scale);
        return new Bounds(Math.round(screenWidth * .2675f) - width / 2,
            (screenHeight - height) / 2, width, height);
    }
}
