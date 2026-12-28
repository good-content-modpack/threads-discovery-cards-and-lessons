package com.goodcontent.threads;

/** Stable geometry rules for the pack-owned lesson library. */
record ThreadLibraryLayout(int columns, int cellWidth, int visibleRows, int maximumScroll) {
    int reveal(int selected, int scroll) {
        int row = Math.max(0, selected) / columns;
        return Math.max(0, Math.min(maximumScroll, Math.max(row - visibleRows + 1, Math.min(scroll, row))));
    }

    int moveRow(int selected, int direction, int count) {
        if (count <= 0) return 0;
        int row = selected / columns;
        int target = Math.max(0, Math.min((count - 1) / columns, row + direction));
        return Math.min(count - 1, target * columns + selected % columns);
    }

    static ThreadLibraryLayout calculate(int width, int height, int itemCount, int scrollRow) {
        int columns = width < 500 ? 1 : 2;
        int cellWidth = Math.min(560, Math.max(1, (width - 24) / columns));
        int visibleRows = Math.max(1, (height - 48 - 18) / 34);
        int rows = Math.max(1, (itemCount + columns - 1) / columns);
        return new ThreadLibraryLayout(columns, cellWidth, visibleRows, Math.max(0, rows - visibleRows));
    }
}
