package local.deepspace.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.util.Random;

/** The screensaver for themes without pictures: a turning planet drawn in lines, among drifting stars. */
final class GlobeView extends View {
    private static final int STARS = 170, KINDS = 3, PLAIN = 0, RINGED = 1, WITH_MOON = 2;
    private static final float WARP_S = 4.5f, RADIUS = 270;
    private static final float TAU = (float) (Math.PI * 2);
    private static final float[] RINGS = {1.45f, 1.6f, 1.66f, 1.95f};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] cos = new float[STARS], sin = new float[STARS], at = new float[STARS], pace = new float[STARS];
    private final float[] segments = new float[4 * 1000];
    private final Theme theme;
    private final long showMs;
    private final Runnable changed, advance = this::next;
    private int count, kind;
    private float spin, warp = -1, tiltCos, tiltSin, leanCos, leanSin;
    private float px, py, pz;
    private boolean running, swapped;
    private long last;

    /** changed runs as each new planet comes into view. */
    GlobeView(Context context, Theme theme, long showMs, Runnable changed) {
        super(context);
        this.theme = theme;
        this.showMs = showMs;
        this.changed = changed;
        line.setStyle(Paint.Style.STROKE);
        Random random = new Random();
        kind = random.nextInt(KINDS);
        for (int i = 0; i < STARS; i++) {
            double a = random.nextDouble() * TAU;
            cos[i] = (float) Math.cos(a);
            sin[i] = (float) Math.sin(a);
            at[i] = random.nextFloat();
            pace[i] = .5f + random.nextFloat();
        }
    }

    void start() {
        running = true;
        last = 0;
        handler.removeCallbacks(advance);
        handler.postDelayed(advance, showMs);
        invalidate();
    }

    void stop() {
        running = false;
        handler.removeCallbacks(advance);
    }

    /** Warps to the next planet. Ignored during a warp. */
    void next() {
        if (!running || warp >= 0) return;
        warp = 0;
        swapped = false;
        handler.removeCallbacks(advance);
        handler.postDelayed(advance, showMs);
    }

    @Override protected void onDraw(Canvas c) {
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min(.05f, (now - last) / 1e9f);
        last = now;
        spin = (spin + dt * .16f) % TAU;
        if (warp >= 0) {
            warp += dt / WARP_S;
            if (warp >= .5f && !swapped) {
                swapped = true;
                kind = (kind + 1) % KINDS;
                changed.run();
            }
            if (warp >= 1) warp = -1;
        }
        c.drawColor(theme.background);
        c.save();
        c.scale(getWidth() / 1920f, getHeight() / 1080f);
        c.translate(960, 500);
        drawStars(c, dt, warp < 0 ? 0 : (float) Math.sin(Math.PI * warp));
        float scale = 1, shown = 1;
        if (warp >= 0 && warp < .5f) { // the old planet rushes past
            float t = warp * 2;
            scale = 1 + 4 * t * t * t;
            shown = 1 - t * t;
        } else if (warp >= .5f) { // and the next one arrives
            float t = 1 - (warp - .5f) * 2;
            scale = 1 - t * t * t;
            shown = 1 - t * t;
        }
        if (scale > .01f) drawPlanet(c, RADIUS * scale, shown);
        c.restore();
        if (running) postInvalidateOnAnimation();
    }

    private void drawStars(Canvas c, float dt, float rush) {
        line.setColor(theme.ink);
        for (int i = 0; i < STARS; i++) {
            at[i] = (at[i] + dt * pace[i] * (.012f + .75f * rush * rush)) % 1;
            float width = 1.5f + 2 * at[i], head = 40 + 1070 * at[i];
            float tail = Math.min(head - width, Math.max(40, head - 420 * rush * (.1f + at[i]))); // at rest, a dot
            line.setAlpha((int) (255 * Math.min(1, at[i] * 4)));
            line.setStrokeWidth(width);
            c.drawLine(cos[i] * tail, sin[i] * tail, cos[i] * head, sin[i] * head, line);
        }
    }

    private void drawPlanet(Canvas c, float r, float shown) {
        double tilt = kind == RINGED ? .38 : .3, lean = kind == RINGED ? -.32 : .2;
        tiltCos = (float) Math.cos(tilt);
        tiltSin = (float) Math.sin(tilt);
        leanCos = (float) Math.cos(lean);
        leanSin = (float) Math.sin(lean);
        ball(c, 0, 0, r, shown);

        for (int m = 0; m < 12; m++) {
            float a = spin + TAU * m / 12, ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            for (int k = 0; k <= 36; k++) {
                double lat = Math.PI * (k / 36.0 - .5);
                float w = (float) Math.cos(lat);
                point(w * ca, (float) Math.sin(lat), w * sa, k > 0, r, false);
            }
        }
        for (int p = -2; p <= 2; p++) {
            double lat = Math.PI * p / 6;
            circle((float) Math.cos(lat), (float) Math.sin(lat), r, false);
        }
        flush(c, theme.accent, 1.8f, theme.orbit * shown);
        if (kind == RINGED) {
            for (float ring : RINGS) circle(ring, 0, r, true);
            flush(c, theme.ink, 2.6f, 255 * shown);
        } else if (kind == WITH_MOON) {
            circle(1.7f, 0, r, true);
            flush(c, theme.accent, 1.6f, theme.orbit * shown);
            float a = spin * 3;
            place((float) Math.cos(a) * 1.7f, 0, (float) Math.sin(a) * 1.7f);
            if (pz > 0 || Math.hypot(px, py) > 1.14) ball(c, px * r, py * r, r * .13f, shown);
        }
    }

    /** An outlined disc that hides what is behind it. */
    private void ball(Canvas c, float x, float y, float r, float shown) {
        line.setStyle(Paint.Style.FILL);
        line.setColor(theme.background);
        line.setAlpha((int) (255 * shown));
        c.drawCircle(x, y, r, line);
        line.setStyle(Paint.Style.STROKE);
        line.setColor(theme.ink);
        line.setAlpha((int) (255 * shown));
        line.setStrokeWidth(4);
        c.drawCircle(x, y, r, line);
    }

    private void circle(float radius, float height, float r, boolean outside) {
        for (int k = 0; k <= 72; k++) {
            float a = TAU * k / 72;
            point((float) Math.cos(a) * radius, height, (float) Math.sin(a) * radius, k > 0, r, outside);
        }
    }

    /** Turns a point on the planet to face the viewer: px and py on screen, pz towards the viewer. */
    private void place(float x, float y, float z) {
        float ty = y * tiltCos + z * tiltSin;
        pz = z * tiltCos - y * tiltSin;
        px = x * leanCos - ty * leanSin;
        py = x * leanSin + ty * leanCos;
    }

    /** Adds the line from the previous point to this one, unless the planet is in front of it. */
    private void point(float x, float y, float z, boolean join, float r, boolean outside) {
        float ox = px, oy = py;
        place(x, y, z);
        if (!join || count + 4 > segments.length) return;
        if (pz < 0 && (!outside || Math.hypot(px, py) < 1)) return;
        segments[count++] = ox * r;
        segments[count++] = oy * r;
        segments[count++] = px * r;
        segments[count++] = py * r;
    }

    private void flush(Canvas c, int colour, float width, float alpha) {
        line.setColor(colour);
        line.setAlpha((int) alpha);
        line.setStrokeWidth(width);
        c.drawLines(segments, 0, count, line);
        count = 0;
    }
}
