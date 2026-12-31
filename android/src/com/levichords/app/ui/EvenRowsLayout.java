package com.levichords.app.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.List;

public final class EvenRowsLayout extends ViewGroup {
    private static final int SMALLEST_CELL_WIDTH_DP = 76;

    private final int smallestCellWidth;

    public EvenRowsLayout(Context context, AttributeSet attributes) {
        super(context, attributes);
        smallestCellWidth = (int) (SMALLEST_CELL_WIDTH_DP * getResources().getDisplayMetrics().density);
    }

    @Override
    public LayoutParams generateLayoutParams(AttributeSet attributes) {
        return new MarginLayoutParams(getContext(), attributes);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        List<View> cells = visibleCells();
        int cellWidth = innerWidth(width) / Math.max(1, cellsPerRow(cells.size(), width));
        for (View cell : cells) {
            MarginLayoutParams params = (MarginLayoutParams) cell.getLayoutParams();
            int contentWidth = Math.max(0, cellWidth - params.leftMargin - params.rightMargin);
            cell.measure(MeasureSpec.makeMeasureSpec(contentWidth, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(params.height, MeasureSpec.EXACTLY));
        }
        int height = rowCount(cells.size(), width) * rowHeight(cells);
        setMeasuredDimension(width, height + getPaddingTop() + getPaddingBottom());
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int width = right - left;
        List<View> cells = visibleCells();
        int perRow = Math.max(1, cellsPerRow(cells.size(), width));
        int rowHeight = rowHeight(cells);
        for (int index = 0; index < cells.size(); index++) {
            View cell = cells.get(index);
            MarginLayoutParams params = (MarginLayoutParams) cell.getLayoutParams();
            int cellLeft = getPaddingLeft() + innerWidth(width) * (index % perRow) / perRow + params.leftMargin;
            int cellTop = getPaddingTop() + index / perRow * rowHeight + params.topMargin;
            cell.layout(cellLeft, cellTop, cellLeft + cell.getMeasuredWidth(), cellTop + cell.getMeasuredHeight());
        }
    }

    private List<View> visibleCells() {
        List<View> cells = new ArrayList<View>();
        for (int index = 0; index < getChildCount(); index++) {
            if (getChildAt(index).getVisibility() != GONE) {
                cells.add(getChildAt(index));
            }
        }
        return cells;
    }

    private int innerWidth(int width) {
        return width - getPaddingLeft() - getPaddingRight();
    }

    private int rowCount(int cellCount, int width) {
        int mostPerRow = Math.max(1, innerWidth(width) / smallestCellWidth);
        return divideRoundingUp(cellCount, mostPerRow);
    }

    private int cellsPerRow(int cellCount, int width) {
        return divideRoundingUp(cellCount, Math.max(1, rowCount(cellCount, width)));
    }

    private static int rowHeight(List<View> cells) {
        int tallest = 0;
        for (View cell : cells) {
            MarginLayoutParams params = (MarginLayoutParams) cell.getLayoutParams();
            tallest = Math.max(tallest, params.height + params.topMargin + params.bottomMargin);
        }
        return tallest;
    }

    private static int divideRoundingUp(int dividend, int divisor) {
        return (dividend + divisor - 1) / divisor;
    }
}
