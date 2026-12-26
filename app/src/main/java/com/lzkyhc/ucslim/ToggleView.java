package com.lzkyhc.ucslim;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** 自绘开关，保证在 UC 进程里不受宿主主题影响，带平滑滑动动画。 */
public class ToggleView extends View {
    public interface OnCheckedChangeListener {
        void onCheckedChanged(ToggleView view, boolean checked);
    }

    private boolean checked;
    private float slide = 0f; // 0=关, 1=开
    private ValueAnimator animator;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private OnCheckedChangeListener listener;

    public ToggleView(Context context) {
        super(context);
        setClickable(true);
        setFocusable(true);
    }

    public void setChecked(boolean checked) {
        if (this.checked != checked) {
            this.checked = checked;
            animateTo(checked ? 1f : 0f);
        }
    }

    public boolean isChecked() {
        return checked;
    }

    public void setOnCheckedChangeListener(OnCheckedChangeListener l) {
        this.listener = l;
    }

    private void animateTo(float target) {
        if (animator != null) animator.cancel();
        if (!isAttachedToWindow()) {
            slide = target;
            invalidate();
            return;
        }
        animator = ValueAnimator.ofFloat(slide, target);
        animator.setDuration(120);
        animator.addUpdateListener(a -> {
            slide = (Float) a.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        setMeasuredDimension(Ui.dp(getContext(), 44), Ui.dp(getContext(), 25));
    }

    @Override
    public boolean performClick() {
        checked = !checked;
        animateTo(checked ? 1f : 0f);
        if (listener != null) listener.onCheckedChanged(this, checked);
        return super.performClick();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float r = h / 2f;
        // 开启程度 0~1 之间平滑过渡轨道颜色
        int track = blend(Theme.toggleOff(getContext()), Theme.accent(getContext()), slide);
        paint.setColor(track);
        canvas.drawRoundRect(new RectF(0, 0, w, h), r, r, paint);
        paint.setColor(Color.WHITE);
        float margin = h * 0.12f;
        float knob = h - margin * 2f;
        float cx = r + (w - 2f * r) * slide;
        canvas.drawCircle(cx, h / 2f, knob / 2f, paint);
    }

    private static int blend(int from, int to, float t) {
        int a = Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t);
        int r = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * t);
        int g = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * t);
        int b = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
        return Color.argb(a, r, g, b);
    }
}
