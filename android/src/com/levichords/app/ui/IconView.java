package com.levichords.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

public final class IconView extends View {
    private static final float ICON_SHARE_OF_VIEW = 0.5f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path scaledPath = new Path();
    private final Matrix matrix = new Matrix();
    private Icon icon;

    public IconView(Context context, AttributeSet attributes) {
        super(context, attributes);
        paint.setStyle(Paint.Style.FILL);
    }

    void show(Icon newIcon, int colorResource) {
        setIcon(newIcon);
        setIconColor(getResources().getColor(colorResource));
        setVisibility(VISIBLE);
    }

    void setIcon(Icon newIcon) {
        if (newIcon != icon) {
            icon = newIcon;
            invalidate();
        }
    }

    void setIconColor(int color) {
        if (paint.getColor() != color) {
            paint.setColor(color);
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (icon == null) {
            return;
        }
        float iconSize = Math.min(getWidth(), getHeight()) * ICON_SHARE_OF_VIEW;
        float scale = iconSize / Icon.VIEWPORT_SIZE;
        matrix.setScale(scale, scale);
        matrix.postTranslate((getWidth() - iconSize) / 2f, (getHeight() - iconSize) / 2f);
        icon.path().transform(matrix, scaledPath);
        canvas.drawPath(scaledPath, paint);
    }
}
