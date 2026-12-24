package com.goodcontent.threads;

import com.goodcontent.hudnotifications.PersistentLayout;
import com.goodcontent.hudnotifications.PersistentNotices;

/** Right-side view of the shared geometry for the existing unread badge layout contract. */
final class UnreadBadgeLayout {
    private UnreadBadgeLayout() {}

    static int visibleRows(int screenHeight) {
        return PersistentLayout.visibleRows(screenHeight);
    }

    static PersistentLayout calculate(int width, int height, int keyWidth, int lines) {
        return PersistentLayout.calculate(PersistentNotices.Side.RIGHT, width, height, keyWidth, lines, true, 0);
    }
}
