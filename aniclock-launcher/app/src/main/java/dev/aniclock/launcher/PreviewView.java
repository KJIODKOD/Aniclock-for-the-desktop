package dev.aniclock.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Preview of the launcher clock in the settings app. */
final class PreviewView extends View implements Drawable.Callback {
    private final ClockRenderer renderer;
    private Config cfg = new Config();
    private boolean ready;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            ready = renderer.update(cfg);
            invalidate();
            postDelayed(this, 250);
        }
    };

    PreviewView(Context c) {
        super(c);
        renderer = new ClockRenderer(c, this);
        setBackgroundColor(0xFF15101C);
    }

    void setConfig(Config c) {
        cfg = c;
        ready = renderer.update(cfg);
        invalidate();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        post(tick);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        renderer.stop();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (ready) renderer.draw(canvas, getWidth(), getHeight(), cfg);
    }

    @Override public void invalidateDrawable(Drawable who) { invalidate(); }

    @Override public void scheduleDrawable(Drawable who, Runnable what, long when) {
        postDelayed(what, Math.max(0, when - android.os.SystemClock.uptimeMillis()));
    }

    @Override public void unscheduleDrawable(Drawable who, Runnable what) { removeCallbacks(what); }
}
