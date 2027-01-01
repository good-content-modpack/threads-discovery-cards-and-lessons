package com.goodcontent.threads;

import java.awt.Rectangle;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MenuSketchTest {
    @Test void leftPageLayoutIsKeptEvenWhereNativeCenteredControlsOverlap() {
        var page = MenuSketchClient.layout(480, 270);
        var sketch = new Rectangle(page.x(), page.y(), page.width(), page.height());
        assertEquals(new Rectangle(31, 70, 194, 130), sketch);
        assertTrue(sketch.intersects(140, 115, 200, 20));
        assertFalse(sketch.intersects(238, 115, 200, 20));
        assertFalse(sketch.intersects(225, 100, 30, 20));
        assertFalse(sketch.intersects(140, 200, 200, 20));
    }
}
