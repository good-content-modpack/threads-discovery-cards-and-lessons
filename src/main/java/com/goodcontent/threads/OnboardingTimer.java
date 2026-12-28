package com.goodcontent.threads;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

/** Connected non-spectator ticks only; the remainder survives logout and player replacement. */
final class OnboardingTimer {
    private static final String TIMER_KEY = "threads_hand_axe_onboarding_remaining";
    private int remaining;
    private boolean awarded;

    OnboardingTimer(int remaining) { this.remaining = Math.max(0, remaining); }
    int remaining() { return remaining; }

    static OnboardingTimer restore(CompoundTag data) {
        var saved = data.getCompound(Player.PERSISTED_NBT_TAG);
        return new OnboardingTimer(saved.contains(TIMER_KEY, Tag.TAG_INT) ? saved.getInt(TIMER_KEY) : 600);
    }

    void checkpoint(CompoundTag data) {
        var persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putInt(TIMER_KEY, remaining);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    boolean tick(boolean spectator) {
        if (spectator || awarded) return false;
        if (remaining > 0) remaining--;
        if (remaining != 0) return false;
        awarded = true;
        return true;
    }
}
