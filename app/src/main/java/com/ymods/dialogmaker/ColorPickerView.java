package com.ymods.dialogmaker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ComposeShader;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

/**
 * Seletor HSV + alfa simples (substitui a lib danielnilsson9/ColorPickerView
 * que no original estava compilada dentro da libarm.so).
 * Layout: quadrado Saturacao/Valor | barra de Matiz, e barra de Alfa embaixo.
 */
public class ColorPickerView extends View {

    public interface OnColorChangedListener {
        void onColorChanged(int color);
    }

    private final float dp;
    private final Paint svPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint huePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint alphaPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tracker = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checker = new Paint();

    private final RectF svRect = new RectF();
    private final RectF hueRect = new RectF();
    private final RectF alphaRect = new RectF();

    private float hue = 0f, sat = 0f, val = 0f;
    private int alpha = 255;
    private int touching = 0; // 1 = sv, 2 = hue, 3 = alpha
    private OnColorChangedListener listener;

    public ColorPickerView(Context ctx) {
        super(ctx);
        dp = ctx.getResources().getDisplayMetrics().density;
        tracker.setStyle(Paint.Style.STROKE);
        tracker.setStrokeWidth(2 * dp);
        tracker.setColor(Color.WHITE);
        checker.setColor(0xFF9E9E9E);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    public void setOnColorChangedListener(OnColorChangedListener l) {
        listener = l;
    }

    public void setColor(int color) {
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
        alpha = Color.alpha(color);
        invalidate();
    }

    public int getColor() {
        return Color.HSVToColor(alpha, new float[]{hue, sat, val});
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int h = (int) (w * 0.85f);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        float pad = 8 * dp, bar = 28 * dp, gap = 12 * dp;
        svRect.set(pad, pad, w - pad - bar - gap, h - pad - bar - gap);
        hueRect.set(svRect.right + gap, pad, w - pad, svRect.bottom);
        alphaRect.set(pad, svRect.bottom + gap, w - pad, h - pad);

        float[] cols = new float[7];
        int[] hues = new int[7];
        for (int k = 0; k < 7; k++) {
            cols[k] = k / 6f;
            hues[k] = Color.HSVToColor(new float[]{360f - k * 60f, 1f, 1f});
        }
        huePaint.setShader(new LinearGradient(0, hueRect.top, 0, hueRect.bottom,
                hues, cols, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        // Quadrado S/V
        int pure = Color.HSVToColor(new float[]{hue, 1f, 1f});
        Shader satS = new LinearGradient(svRect.left, 0, svRect.right, 0,
                Color.WHITE, pure, Shader.TileMode.CLAMP);
        Shader valS = new LinearGradient(0, svRect.top, 0, svRect.bottom,
                Color.WHITE, Color.BLACK, Shader.TileMode.CLAMP);
        svPaint.setShader(new ComposeShader(valS, satS, PorterDuff.Mode.MULTIPLY));
        canvas.drawRect(svRect, svPaint);
        float sx = svRect.left + sat * svRect.width();
        float sy = svRect.top + (1f - val) * svRect.height();
        canvas.drawCircle(sx, sy, 7 * dp, tracker);

        // Barra de matiz
        canvas.drawRect(hueRect, huePaint);
        float hy = hueRect.top + (1f - hue / 360f) * hueRect.height();
        canvas.drawRect(hueRect.left - 2 * dp, hy - 2 * dp, hueRect.right + 2 * dp, hy + 2 * dp, tracker);

        // Barra de alfa (xadrez + gradiente)
        float cell = 6 * dp;
        for (float x = alphaRect.left; x < alphaRect.right; x += cell) {
            for (float y = alphaRect.top; y < alphaRect.bottom; y += cell) {
                int ix = (int) ((x - alphaRect.left) / cell), iy = (int) ((y - alphaRect.top) / cell);
                if (((ix + iy) & 1) == 0) {
                    canvas.drawRect(x, y, Math.min(x + cell, alphaRect.right),
                            Math.min(y + cell, alphaRect.bottom), checker);
                }
            }
        }
        int opaque = Color.HSVToColor(new float[]{hue, sat, val});
        alphaPaint.setShader(new LinearGradient(alphaRect.left, 0, alphaRect.right, 0,
                opaque & 0x00FFFFFF, opaque | 0xFF000000, Shader.TileMode.CLAMP));
        canvas.drawRect(alphaRect, alphaPaint);
        float ax = alphaRect.left + alpha / 255f * alphaRect.width();
        canvas.drawRect(ax - 2 * dp, alphaRect.top - 2 * dp, ax + 2 * dp, alphaRect.bottom + 2 * dp, tracker);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            getParent().requestDisallowInterceptTouchEvent(true);
            if (svRect.contains(x, y)) touching = 1;
            else if (hueRect.contains(x, y)) touching = 2;
            else if (alphaRect.contains(x, y)) touching = 3;
            else touching = 0;
        }
        if (touching == 1) {
            sat = clamp((x - svRect.left) / svRect.width());
            val = 1f - clamp((y - svRect.top) / svRect.height());
        } else if (touching == 2) {
            hue = 360f * (1f - clamp((y - hueRect.top) / hueRect.height()));
        } else if (touching == 3) {
            alpha = Math.round(255 * clamp((x - alphaRect.left) / alphaRect.width()));
        }
        if (touching != 0) {
            invalidate();
            if (listener != null) listener.onColorChanged(getColor());
        }
        if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
            touching = 0;
        }
        return true;
    }

    private static float clamp(float f) {
        return f < 0f ? 0f : (f > 1f ? 1f : f);
    }
}
