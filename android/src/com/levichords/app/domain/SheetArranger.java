package com.levichords.app.domain;

import java.util.ArrayList;
import java.util.List;

public final class SheetArranger {
    public static final float LINE_HEIGHT = 1.3f;

    private static final float BLOCK_MARGIN = 1.3f;
    private static final float SECTION_MARGIN = 0.6f;
    private static final float COLUMN_GAP = 2f;
    private static final float ROUNDING_TOLERANCE = 0.01f;
    private static final int BALANCE_STEPS = 24;

    private final List<SheetBlock> blocks;
    private final int columns;
    private final float width;
    private final float characterWidth;

    public SheetArranger(List<SheetBlock> allBlocks, boolean hidingTabs, int columns, float width,
                         float characterWidth) {
        this.blocks = visible(allBlocks, hidingTabs);
        this.columns = columns;
        this.width = width;
        this.characterWidth = characterWidth;
    }

    public SheetArranger wrappedFor(int size) {
        int limit = (int) (columnWidth(size) / (characterWidth * size) + ROUNDING_TOLERANCE);
        List<SheetBlock> wrapped = new LineWrapper(limit).wrap(blocks);
        return new SheetArranger(wrapped, false, columns, width, characterWidth);
    }

    public int largestFontThatFits() {
        return largestThatFitsWidth(ReadingPreferences.MAX_FONT_SIZE);
    }

    public SheetLayout flow(int preferredSize) {
        return flowAt(largestThatFitsWidth(preferredSize));
    }

    public SheetLayout fit(float height) {
        int low = ReadingPreferences.MIN_FONT_SIZE;
        int high = ReadingPreferences.MAX_FONT_SIZE;
        SheetLayout best = flowAt(low);
        while (low <= high) {
            int middle = (low + high) / 2;
            SheetLayout candidate = flowAt(middle);
            if (candidate.height() <= height && fitsWidth(middle)) {
                best = candidate;
                low = middle + 1;
            } else {
                high = middle - 1;
            }
        }
        return best;
    }

    public SheetLayout book(int preferredSize, float height) {
        int size = largestThatFitsWidth(preferredSize);
        List<PlacedLine> placed = new ArrayList<PlacedLine>();
        int column = 0;
        float top = 0;
        for (SheetBlock block : blocks) {
            float blockSize = sizeOf(block, size);
            top += top > 0 ? BLOCK_MARGIN * size : 0;
            int start = 0;
            while (start < block.lines().size()) {
                int end = endOfGroup(block.lines(), start);
                float needed = (end - start) * LINE_HEIGHT * blockSize + marginBefore(block, start, blockSize);
                if (top > 0 && top + needed > height + ROUNDING_TOLERANCE) {
                    column++;
                    top = 0;
                }
                top = place(block, start, end, blockSize, column, top, placed);
                start = end;
            }
        }
        return layout(placed, size, column + 1, height);
    }

    private SheetLayout flowAt(int size) {
        float limit = balancedHeight(size);
        List<PlacedLine> placed = new ArrayList<PlacedLine>();
        int column = 0;
        float top = 0;
        float tallest = 0;
        for (SheetBlock block : blocks) {
            float start = top > 0 ? top + BLOCK_MARGIN * size : 0;
            if (top > 0 && start + heightOf(block, size) > limit + ROUNDING_TOLERANCE) {
                column++;
                start = 0;
            }
            top = place(block, 0, block.lines().size(), sizeOf(block, size), column, start, placed);
            tallest = Math.max(tallest, top);
        }
        return layout(placed, size, column + 1, tallest);
    }

    private float balancedHeight(int size) {
        float low = 0;
        float high = 0;
        for (SheetBlock block : blocks) {
            float height = heightOf(block, size);
            low = Math.max(low, height);
            high += height + BLOCK_MARGIN * size;
        }
        if (columns == 1) {
            return high;
        }
        for (int step = 0; step < BALANCE_STEPS; step++) {
            float middle = (low + high) / 2;
            if (columnsNeeded(size, middle) <= columns) {
                high = middle;
            } else {
                low = middle;
            }
        }
        return high;
    }

    private int columnsNeeded(int size, float limit) {
        int needed = 1;
        float top = 0;
        for (SheetBlock block : blocks) {
            float height = heightOf(block, size);
            float bottom = top > 0 ? top + BLOCK_MARGIN * size + height : height;
            if (top > 0 && bottom > limit) {
                needed++;
                bottom = height;
            }
            top = bottom;
        }
        return needed;
    }

    private SheetLayout layout(List<PlacedLine> placed, int size, int usedColumns, float height) {
        return new SheetLayout(placed, size, columns, usedColumns, columnWidth(size) + COLUMN_GAP * size, height);
    }

    private float place(SheetBlock block, int start, int end, float size, int column, float top,
                        List<PlacedLine> placed) {
        float current = top;
        for (int index = start; index < end; index++) {
            if (current > 0) {
                current += marginBefore(block, index, size);
            }
            placed.add(new PlacedLine(block.lines().get(index), column, current, size));
            current += LINE_HEIGHT * size;
        }
        return current;
    }

    private int largestThatFitsWidth(int preferredSize) {
        int size = preferredSize;
        while (size > ReadingPreferences.MIN_FONT_SIZE && !fitsWidth(size)) {
            size--;
        }
        return size;
    }

    private boolean fitsWidth(int size) {
        for (SheetBlock block : blocks) {
            if (!block.isTab() && widthOf(block, size) > columnWidth(size) + ROUNDING_TOLERANCE) {
                return false;
            }
        }
        return true;
    }

    private float sizeOf(SheetBlock block, int size) {
        float blockWidth = widthOf(block, size);
        float available = columnWidth(size);
        return blockWidth > available ? size * available / blockWidth : size;
    }

    private float heightOf(SheetBlock block, int size) {
        float blockSize = sizeOf(block, size);
        float height = 0;
        for (int index = 0; index < block.lines().size(); index++) {
            height += LINE_HEIGHT * blockSize + marginBefore(block, index, blockSize);
        }
        return height;
    }

    private float widthOf(SheetBlock block, int size) {
        return block.longestLine() * characterWidth * size;
    }

    private float columnWidth(int size) {
        return (width - COLUMN_GAP * size * (columns - 1)) / columns;
    }

    private static float marginBefore(SheetBlock block, int index, float size) {
        boolean spacedSection = index > 0 && block.lines().get(index).kind() == LineKind.SECTION;
        return spacedSection ? SECTION_MARGIN * size : 0;
    }

    private static int endOfGroup(List<SheetLine> lines, int start) {
        int index = start;
        while (index < lines.size() - 1 && staysWithNext(lines.get(index))) {
            index++;
        }
        return index + 1;
    }

    private static boolean staysWithNext(SheetLine line) {
        return line.kind() == LineKind.CHORDS || line.kind() == LineKind.SECTION;
    }

    private static List<SheetBlock> visible(List<SheetBlock> blocks, boolean hidingTabs) {
        List<SheetBlock> visible = new ArrayList<SheetBlock>();
        for (SheetBlock block : blocks) {
            if (!hidingTabs || !block.isTab()) {
                visible.add(block);
            }
        }
        return visible;
    }
}
