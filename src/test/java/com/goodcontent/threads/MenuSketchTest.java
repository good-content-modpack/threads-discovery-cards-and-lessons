package com.goodcontent.threads;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MenuSketchTest {
    @Test void nativeCenteredMenuCollidesButRightPageControlsDoNot() {
        // 480x270 with the existing left-page sketch geometry.
        assertTrue(MenuSketchClient.overlaps(31, 70, 193, 129, 140, 115, 200, 20));
        assertFalse(MenuSketchClient.overlaps(31, 70, 193, 129, 238, 115, 200, 20));
        assertFalse(MenuSketchClient.overlaps(31, 70, 193, 129, 224, 100, 30, 20));
        assertFalse(MenuSketchClient.overlaps(31, 70, 193, 129, 140, 199, 200, 20));
    }
}
