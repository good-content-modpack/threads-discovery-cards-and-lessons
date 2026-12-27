package com.goodcontent.threads;

import static com.goodcontent.hudnotifications.BetterUiTheme.*;

import com.goodcontent.threads.mixin.LevelLoadingScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Loading artwork and on-demand Lessons presentation. */
@Mod.EventBusSubscriber(modid = LearningSurfaces.MOD_ID, value = Dist.CLIENT)
public final class LoadingLessonClient {
    private static LoadingBriefSession currentBriefs;
    private static net.minecraft.client.gui.screens.Screen attachedScreen;

    private LoadingLessonClient() {}

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var minecraft = Minecraft.getInstance();
        if (currentBriefs != null && !isLoadingScreen(minecraft.screen)) discardBrief();
    }

    @SubscribeEvent public static void opening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof LevelLoadingScreen levelLoading
                && !(levelLoading instanceof LearningLevelLoadingScreen)
                && Minecraft.getInstance().level == null) {
            var progress = ((LevelLoadingScreenAccessor) levelLoading).learningSurfaces$progressListener();
            // Opening can be canceled by another subscriber. Nothing is published
            // or discarded until the selected screen actually initializes.
            event.setNewScreen(new LearningLevelLoadingScreen(progress, currentBriefs == null ? newBrief() : currentBriefs));
        }
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        discardBrief();
    }

    @SubscribeEvent public static void screen(ScreenEvent.Init.Post event) {
        var screen = event.getScreen();
        if (!isLoadingScreen(screen)) return;
        if (screen instanceof LearningLevelLoadingScreen authored) {
            attachedScreen = screen;
            currentBriefs = authored.session();
            return;
        }
        if (currentBriefs == null || screen instanceof ConnectScreen && screen != attachedScreen) currentBriefs = newBrief();
        attachedScreen = screen;
        var session = currentBriefs;
        var layout = LoadingBriefBackdropLayout.calculate(screen.width, screen.height, false, nativeControlRows(screen));
        event.addListener(Button.builder(Component.translatable("screen.threads.loading_previous"),
                button -> session.move(-1))
            .bounds(screen.width / 2 - 92, layout.controlsY(), 88, 20).build());
        event.addListener(Button.builder(Component.translatable("screen.threads.loading_next"),
                button -> session.move(1))
            .bounds(screen.width / 2 + 4, layout.controlsY(), 88, 20).build());
    }

    private static void drawOutlinedCentered(GuiGraphics graphics, Component text, int centerX, int y,
            float scale, float alpha) {
        int textWidth = Minecraft.getInstance().font.width(text);
        int colorAlpha = Math.round(alpha * 255.0f) << 24;
        graphics.pose().pushPose();
        graphics.pose().translate(centerX, y, 0);
        graphics.pose().scale(scale, scale, 1.0f);
        for (int ox = -1; ox <= 1; ox++) for (int oy = -1; oy <= 1; oy++) {
            if (ox != 0 || oy != 0) graphics.drawString(Minecraft.getInstance().font, text,
                -textWidth / 2 + ox, oy, colorAlpha, false);
        }
        graphics.drawString(Minecraft.getInstance().font, text, -textWidth / 2, 0,
            colorAlpha | (TEXT & 0xffffff), false);
        graphics.pose().popPose();
    }

    private static boolean isLoadingScreen(net.minecraft.client.gui.screens.Screen screen) {
        return screen instanceof ConnectScreen || screen instanceof ReceivingLevelScreen || screen instanceof LevelLoadingScreen;
    }

    private static int nativeControlRows(net.minecraft.client.gui.screens.Screen screen) {
        return screen instanceof ConnectScreen ? 2 : 1;
    }

    private static LoadingBriefSession newBrief() {
        // Browsing artwork must not read or advance the Threads lesson history.
        var session = new LoadingBriefSession(LoadingBriefs.INSTANCE.all(),
            new LoadingBriefRotation.State(java.util.Set.of(), ""));
        session.move(java.util.concurrent.ThreadLocalRandom.current().nextInt(session.size()));
        return session;
    }

    private static void discardBrief() {
        currentBriefs = null;
        attachedScreen = null;
    }

    static void renderWorldGenerationBrief(GuiGraphics graphics, LoadingBriefSession session, int progress,
                                             int screenWidth, int screenHeight) {
        var layout = LoadingBriefBackdropLayout.calculate(screenWidth, screenHeight, true);
        renderLoadingBackdrop(graphics, session, layout, screenWidth, screenHeight);
        drawOutlinedCentered(graphics,
            Component.translatable("screen.threads.generating_world"), screenWidth / 2,
            layout.headerY(), 1.0f, 1.0f);
        int percent = Mth.clamp(progress, 0, 100);
        graphics.fill(layout.barX() - 1, layout.barY() - 1, layout.barX() + layout.barWidth() + 1,
            layout.barY() + 9, BORDER);
        graphics.fill(layout.barX(), layout.barY(), layout.barX() + layout.barWidth(), layout.barY() + 8, SURFACE);
        graphics.fill(layout.barX(), layout.barY(), layout.barX() + Math.round(layout.barWidth() * percent / 100.0f),
            layout.barY() + 8, PROGRESS);
        drawOutlinedCentered(graphics,
            Component.translatable("screen.threads.building_spawn", percent), screenWidth / 2,
            layout.barY() + 11, 1.0f, 1.0f);
    }

    static void renderArrivalBrief(GuiGraphics graphics, LoadingBriefSession session, int screenWidth, int screenHeight) {
        var layout = LoadingBriefBackdropLayout.calculate(screenWidth, screenHeight, false);
        renderLoadingBackdrop(graphics, session, layout, screenWidth, screenHeight);
        drawOutlinedCentered(graphics,
            Component.translatable("screen.threads.world_ready"), screenWidth / 2,
            layout.headerY(), 1.0f, 1.0f);
    }

    public static boolean renderJoiningBrief(GuiGraphics graphics, Component status, int screenWidth, int screenHeight) {
        return renderNativeLoadingBrief(graphics, status, screenWidth, screenHeight, 2);
    }

    public static boolean renderTerrainBrief(GuiGraphics graphics, int screenWidth, int screenHeight) {
        return renderNativeLoadingBrief(graphics, Component.translatable("multiplayer.downloadingTerrain"),
            screenWidth, screenHeight, 1);
    }

    private static boolean renderNativeLoadingBrief(GuiGraphics graphics, Component status,
                                                     int screenWidth, int screenHeight, int controlRows) {
        var session = currentBriefs;
        if (session == null) return false;
        var layout = LoadingBriefBackdropLayout.calculate(screenWidth, screenHeight, false,
            controlRows);
        renderLoadingBackdrop(graphics, session, layout, screenWidth, screenHeight);
        drawOutlinedCentered(graphics, status, screenWidth / 2, layout.headerY(), 1.0f, 1.0f);
        return true;
    }

    private static void renderLoadingBackdrop(GuiGraphics graphics, LoadingBriefSession session,
                                               LoadingBriefBackdropLayout layout, int screenWidth,
                                               int screenHeight) {
        graphics.fill(0, 0, screenWidth, screenHeight, BACKGROUND);
        graphics.blit(session.current().art(), layout.artX(), layout.artY(), layout.artWidth(), layout.artHeight(),
            0, 0, 512, 256, 512, 256);
    }

    static String lessonBody(LoadingBrief brief) {
        if (brief.id().equals("threads")) return brief.body().replace("{threads}", ThreadClient.readerBinding().getString());
        if (brief.id().equals("movement")) return brief.body().replace("{fast_run}", keyLabel("key.parcool.fast_move", "see Controls"))
            .replace("{skill_tree}", keyLabel("key.parcool.open_setting_skilltree", "see Controls"))
            .replace("{dodge}", keyLabel("key.parcool.dodge", "see Controls"));
        if (brief.id().equals("plonk")) return brief.body().replace("the shown key", keyLabel("key.plonk.place", "Minus"));
        return brief.body();
    }

    static String lessonAction(LoadingBrief brief) {
        return brief.id().equals("plonk")
            ? brief.action().replace("the shown key", keyLabel("key.plonk.place", "Minus"))
            : brief.action();
    }

    private static String keyLabel(String name, String fallback) {
        for (var key : Minecraft.getInstance().options.keyMappings)
            if (key.getName().equals(name)) return key.isUnbound() ? "an unbound key (set it in Controls)" : key.getTranslatedKeyMessage().getString();
        return fallback;
    }

    static ReadingText lessonText(LoadingBriefSession session, int width) {
        var brief = session.current();
        var text = new ReadingText(Minecraft.getInstance().font, width);
        text.add(brief.category().toUpperCase() + " · LESSON " + (session.index() + 1) + " OF " + session.size(), MUTED_TEXT);
        text.gap();
        text.add(brief.headline(), HEADING);
        text.gap();
        text.add(lessonBody(brief), TEXT);
        text.gap();
        text.add("TRY THIS: " + lessonAction(brief), EMERALD);
        return text;
    }

    static void renderLessonCard(GuiGraphics graphics, LoadingBriefSession session, LoadingBriefLayout layout, int scroll) {
        graphics.fill(layout.panelX() - 1, layout.panelY() - 1,
            layout.panelX() + layout.panelWidth() + 1, layout.panelY() + layout.panelHeight() + 1, BORDER);
        graphics.fill(layout.panelX(), layout.panelY(), layout.panelX() + layout.panelWidth(),
            layout.panelY() + layout.panelHeight(), BACKGROUND);
        if (layout.showArt()) graphics.blit(session.current().art(), layout.artX(), layout.artY(), layout.artWidth(), layout.artHeight(),
            0, 0, 512, 256, 512, 256);
        lessonText(session, layout.textWidth() - 8).render(graphics, layout.textX(), layout.textY(),
            layout.textWidth(), layout.panelHeight() - 24, scroll);
    }

}
