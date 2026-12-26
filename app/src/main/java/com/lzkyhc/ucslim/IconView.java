package com.lzkyhc.ucslim;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** 轻量矢量图标，避免依赖模块资源与外部字体。 */
public class IconView extends View {
    public static final int SEARCH = 0;
    public static final int CLOCK = 1;
    public static final int DOWNLOAD = 2;
    public static final int SLIDERS = 3;
    public static final int CHEVRON = 4;
    public static final int SHIELD = 5;
    public static final int HOME = 6;
    public static final int DRAMA = 7;
    public static final int REFRESH = 8;
    public static final int HEART = 9;
    public static final int SPARKLE = 10;
    public static final int SCAN = 11;
    public static final int BOOK = 12;
    public static final int FOLDER = 13;
    public static final int CLOSE = 14;

    private final int type;
    private final Paint paint;

    public IconView(Context context, int type, int color) {
        super(context);
        this.type = type;
        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float s = Math.min(w, h);
        float cx = w / 2f;
        float cy = h / 2f;
        float r = s * 0.30f;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(s * 0.088f);
        switch (type) {
            case SEARCH:
                canvas.drawCircle(cx - s * 0.055f, cy - s * 0.055f, r * 0.82f, paint);
                canvas.drawLine(cx + r * 0.48f, cy + r * 0.48f, cx + r * 1.18f, cy + r * 1.18f, paint);
                break;
            case CLOCK:
                canvas.drawCircle(cx, cy, r * 1.05f, paint);
                canvas.drawLine(cx, cy, cx, cy - r * 0.62f, paint);
                canvas.drawLine(cx, cy, cx + r * 0.5f, cy + r * 0.22f, paint);
                break;
            case DOWNLOAD:
                canvas.drawLine(cx, cy - r, cx, cy + r * 0.35f, paint);
                canvas.drawLine(cx - r * 0.55f, cy - r * 0.1f, cx, cy + r * 0.35f, paint);
                canvas.drawLine(cx + r * 0.55f, cy - r * 0.1f, cx, cy + r * 0.35f, paint);
                canvas.drawLine(cx - r * 0.95f, cy + r * 0.95f, cx + r * 0.95f, cy + r * 0.95f, paint);
                break;
            case SLIDERS:
                canvas.drawLine(cx - r, cy - r * 0.68f, cx + r, cy - r * 0.68f, paint);
                canvas.drawLine(cx - r, cy, cx + r, cy, paint);
                canvas.drawLine(cx - r, cy + r * 0.68f, cx + r, cy + r * 0.68f, paint);
                paint.setStyle(Paint.Style.FILL);
                canvas.drawCircle(cx - r * 0.35f, cy - r * 0.68f, s * 0.072f, paint);
                canvas.drawCircle(cx + r * 0.42f, cy, s * 0.072f, paint);
                canvas.drawCircle(cx - r * 0.15f, cy + r * 0.68f, s * 0.072f, paint);
                break;
            case CHEVRON:
                canvas.drawLine(cx - r * 0.25f, cy - r * 0.75f, cx + r * 0.45f, cy, paint);
                canvas.drawLine(cx + r * 0.45f, cy, cx - r * 0.25f, cy + r * 0.75f, paint);
                break;
            case SHIELD: {
                Path p = new Path();
                p.moveTo(cx, cy - r * 1.1f);
                p.lineTo(cx + r * 0.95f, cy - r * 0.6f);
                p.lineTo(cx + r * 0.8f, cy + r * 0.45f);
                p.quadTo(cx, cy + r * 1.25f, cx - r * 0.8f, cy + r * 0.45f);
                p.lineTo(cx - r * 0.95f, cy - r * 0.6f);
                p.close();
                canvas.drawPath(p, paint);
                canvas.drawLine(cx - r * 0.35f, cy, cx - r * 0.05f, cy + r * 0.32f, paint);
                canvas.drawLine(cx - r * 0.05f, cy + r * 0.32f, cx + r * 0.42f, cy - r * 0.3f, paint);
                break;
            }
            case HOME: {
                Path hp = new Path();
                hp.moveTo(cx - r * 1.05f, cy - r * 0.05f);
                hp.lineTo(cx, cy - r * 1.0f);
                hp.lineTo(cx + r * 1.05f, cy - r * 0.05f);
                canvas.drawPath(hp, paint);
                canvas.drawLine(cx - r * 0.75f, cy - r * 0.1f, cx - r * 0.75f, cy + r * 0.95f, paint);
                canvas.drawLine(cx + r * 0.75f, cy - r * 0.1f, cx + r * 0.75f, cy + r * 0.95f, paint);
                canvas.drawLine(cx - r * 0.75f, cy + r * 0.95f, cx + r * 0.75f, cy + r * 0.95f, paint);
                break;
            }
            case DRAMA: {
                RectF rf = new RectF(cx - r * 0.95f, cy - r * 0.8f, cx + r * 0.95f, cy + r * 0.8f);
                canvas.drawRoundRect(rf, r * 0.32f, r * 0.32f, paint);
                paint.setStyle(Paint.Style.FILL);
                Path tri = new Path();
                tri.moveTo(cx - r * 0.2f, cy - r * 0.38f);
                tri.lineTo(cx + r * 0.45f, cy);
                tri.lineTo(cx - r * 0.2f, cy + r * 0.38f);
                tri.close();
                canvas.drawPath(tri, paint);
                break;
            }
            case REFRESH:
                canvas.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), -50, 290, false, paint);
                canvas.drawLine(cx + r * 0.1f, cy - r * 0.98f, cx + r * 0.78f, cy - r * 0.72f, paint);
                canvas.drawLine(cx + r * 0.78f, cy - r * 0.72f, cx + r * 0.62f, cy - r * 0.05f, paint);
                break;
            case HEART: {
                Path hpath = new Path();
                hpath.moveTo(cx, cy + r * 0.92f);
                hpath.cubicTo(cx - r * 1.55f, cy - r * 0.05f, cx - r * 0.92f, cy - r * 1.05f, cx, cy - r * 0.32f);
                hpath.cubicTo(cx + r * 0.92f, cy - r * 1.05f, cx + r * 1.55f, cy - r * 0.05f, cx, cy + r * 0.92f);
                hpath.close();
                canvas.drawPath(hpath, paint);
                break;
            }
            case SPARKLE:
                drawStar(canvas, cx, cy, r * 1.15f, r * 0.36f, paint, 4);
                drawStar(canvas, cx + r * 0.85f, cy - r * 0.75f, r * 0.42f, r * 0.15f, paint, 4);
                break;
            case SCAN: {
                float l = cx - r * 0.95f, t = cy - r * 0.95f;
                float rr = cx + r * 0.95f, b = cy + r * 0.95f;
                float k = r * 0.48f;
                canvas.drawLine(l, t + k, l, t, paint);
                canvas.drawLine(l, t, l + k, t, paint);
                canvas.drawLine(rr - k, t, rr, t, paint);
                canvas.drawLine(rr, t, rr, t + k, paint);
                canvas.drawLine(l, b - k, l, b, paint);
                canvas.drawLine(l, b, l + k, b, paint);
                canvas.drawLine(rr - k, b, rr, b, paint);
                canvas.drawLine(rr, b, rr, b - k, paint);
                canvas.drawLine(l + r * 0.25f, cy, rr - r * 0.25f, cy, paint);
                break;
            }
            case BOOK: {
                RectF br = new RectF(cx - r * 0.88f, cy - r * 1.02f, cx + r * 0.88f, cy + r * 1.02f);
                canvas.drawRoundRect(br, r * 0.18f, r * 0.18f, paint);
                canvas.drawLine(cx - r * 0.88f, cy + r * 0.58f, cx + r * 0.88f, cy + r * 0.58f, paint);
                break;
            }
            case FOLDER: {
                Path fp = new Path();
                fp.moveTo(cx - r * 1.05f, cy - r * 0.75f);
                fp.lineTo(cx - r * 0.2f, cy - r * 0.75f);
                fp.lineTo(cx + r * 0.05f, cy - r * 0.42f);
                fp.lineTo(cx + r * 1.05f, cy - r * 0.42f);
                fp.lineTo(cx + r * 1.05f, cy + r * 0.8f);
                fp.lineTo(cx - r * 1.05f, cy + r * 0.8f);
                fp.close();
                canvas.drawPath(fp, paint);
                break;
            }
            case CLOSE:
                canvas.drawLine(cx - r * 0.62f, cy - r * 0.62f, cx + r * 0.62f, cy + r * 0.62f, paint);
                canvas.drawLine(cx + r * 0.62f, cy - r * 0.62f, cx - r * 0.62f, cy + r * 0.62f, paint);
                break;
            default:
                canvas.drawCircle(cx, cy, r, paint);
                break;
        }
    }

    private static void drawStar(Canvas canvas, float cx, float cy, float outer, float inner, Paint paint, int points) {
        Path p = new Path();
        for (int i = 0; i < points * 2; i++) {
            double a = Math.toRadians(-90 + i * (360.0 / (points * 2)));
            float rad = (i % 2 == 0) ? outer : inner;
            float x = (float) (cx + Math.cos(a) * rad);
            float y = (float) (cy + Math.sin(a) * rad);
            if (i == 0) p.moveTo(x, y);
            else p.lineTo(x, y);
        }
        p.close();
        Paint.Style old = paint.getStyle();
        paint.setStyle(Paint.Style.STROKE);
        canvas.drawPath(p, paint);
        paint.setStyle(old);
    }
}
