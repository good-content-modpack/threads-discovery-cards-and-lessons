package com.goodcontent.threads;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ThreadItemPreviewTest {
    @Test void previewCountsFitTheNativeSignedByteTransport() {
        assertFalse(ThreadItemPreview.supportsCount(0));
        assertFalse(ThreadItemPreview.supportsCount(-1));
        assertTrue(ThreadItemPreview.supportsCount(1));
        assertTrue(ThreadItemPreview.supportsCount(Byte.MAX_VALUE));
        assertFalse(ThreadItemPreview.supportsCount(Byte.MAX_VALUE + 1));
        assertFalse(ThreadItemPreview.supportsCount(Integer.MAX_VALUE));
    }
}
