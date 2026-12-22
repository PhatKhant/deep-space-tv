package local.deepspace.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.View;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Everything in front of the background: the clock, the orbits, the two buttons and the Inputs menu. */
final class OrbitView extends View {
    /** One line of the Inputs menu. */
    static final class Row {
        final String label, status;
        final Runnable open;

        Row(String label, String status, Runnable open) {
            this.label = label;
            this.status = status;
            this.open = open;
        }
    }

    // Sizes are in pixels of a 1920x1080 screen; the canvas is scaled to fit.
    private static final float W = 1920, H = 1080, CX = W / 2, CY = H / 2;
    private static final float[] RX = {345, 600, 850}, RY = {195, 310, 425};
    private static final float[] PERIOD_S = {80, 120, 170};
    private static final float ICON_R = 46, CLOCK_R = 128;
    private static final float TAU = (float) (Math.PI * 2);

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint vignette = new Paint(), corona = new Paint(Paint.ANTI_ALIAS_FLAG), glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path path = new Path();
    private final Typeface thin = Typeface.create("sans-serif-thin", Typeface.NORMAL);
    private final Typeface light = Typeface.create("sans-serif-light", Typeface.NORMAL);
    private final Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private List<AppItem> apps = Collections.emptyList();
    private int[] counts = {0, 0, 0};
    private int[] ringOf = {}, order = {};
    private float[] slot = {}, focus = {}, x = {}, y = {}, size = {};
    private Shader[] halo = {};
    private final float[] turn = {-1.2f, .5f, 2.4f};
    private final float[] ringGlow = new float[3];

    private int cursor = Orbits.CENTRE, before = Orbits.CENTRE;
    private float centreFocus = 1, themesFocus, wifiFocus, speed = 1, menuShown;
    private boolean running;
    private Theme theme;
    private Shader sweep;
    private int network = NetworkWatcher.WIFI;
    private Weather weather;
    private final WeatherIcon weatherIcon = new WeatherIcon();
    private long last;

    private String time = "", suffix = "", date = "", title = "", credit = "";
    private long minute = -1;

    private List<Row> menu = new ArrayList<>();
    private boolean menuOpen;
    private int menuRow;

    OrbitView(Context context) {
        super(context);
        setFocusable(true);
        line.setStyle(Paint.Style.STROKE);
        vignette.setShader(new RadialGradient(CX, CY, 1100,
                new int[] {0xA6000008, 0x4D000008, 0x59000008, 0xB3000008}, new float[] {0, .3f, .6f, 1}, Shader.TileMode.CLAMP));
        setTheme(Theme.ALL[0]);
    }

    // ---- state -------------------------------------------------------------------------------------------

    void setApps(List<AppItem> items) {
        AppItem was = selected();
        apps = items;
        int n = items.size();
        counts = Orbits.split(n);
        ringOf = new int[n];
        slot = new float[n];
        focus = new float[n];
        x = new float[n];
        y = new float[n];
        size = new float[n];
        order = new int[n];
        halo = new Shader[n];
        int i = 0;
        for (int ring = 0; ring < 3; ring++) {
            for (int k = 0; k < counts[ring]; k++, i++) {
                ringOf[i] = ring;
                slot[i] = TAU * k / counts[ring];
                order[i] = i;
                int c = items.get(i).colour & 0xFFFFFF;
                halo[i] = new RadialGradient(0, 0, 1, new int[] {0xCC000000 | c, 0x66000000 | c, c},
                        new float[] {0, .6f, 1}, Shader.TileMode.CLAMP);
            }
        }
        if (cursor >= 0) {
            cursor = Orbits.CENTRE;
            for (int j = 0; was != null && j < n; j++) {
                if (items.get(j).component.equals(was.component)) cursor = j;
            }
        }
        if (before >= n) before = Orbits.CENTRE;
        invalidate();
    }

    /** Colours and shapes only: what is where, and what is selected, stays as it is. */
    void setTheme(Theme theme) {
        this.theme = theme;
        int clear = theme.warm & 0xFFFFFF, beam = theme.accent & 0xFFFFFF;
        corona.setShader(new RadialGradient(CX, CY, CLOCK_R * 2.1f,
                new int[] {clear, clear, theme.glowNear, theme.glowFar}, new float[] {0, .44f, .49f, 1}, Shader.TileMode.CLAMP));
        sweep = new SweepGradient(0, 0, new int[] {beam, beam, 0x48000000 | beam}, new float[] {0, .8f, 1});
        weatherIcon.setTheme(theme);
        invalidate();
    }

    AppItem selected() {
        return cursor >= 0 && cursor < apps.size() ? apps.get(cursor) : null;
    }

    int cursor() { return cursor; }

    void toCentre() {
        menuOpen = false;
        cursor = before = Orbits.CENTRE;
    }

    void horizontal(int direction) {
        if (cursor < Orbits.CENTRE) cursor = before;
        else cursor = Orbits.step(cursor, direction, apps.size());
    }

    void vertical(boolean up) {
        if (cursor >= Orbits.CENTRE) before = cursor;
        cursor = Orbits.vertical(cursor, up, before);
    }

    void setSlide(String title, String credit) {
        this.title = title;
        this.credit = credit;
    }

    void setNetwork(int kind) { network = kind; }

    void setWeather(Weather weather) { this.weather = weather; }

    void openMenu(List<Row> rows) {
        menu = rows;
        menuRow = 0;
        menuOpen = !rows.isEmpty();
    }

    boolean menuOpen() { return menuOpen; }

    void closeMenu() { menuOpen = false; }

    void moveMenu(int by) { menuRow = Math.max(0, Math.min(menu.size() - 1, menuRow + by)); }

    void openMenuRow() {
        menuOpen = false;
        menu.get(menuRow).open.run();
    }

    void start() {
        running = true;
        last = 0;
        minute = -1;
        invalidate();
    }

    void stop() { running = false; }

    // ---- drawing -----------------------------------------------------------------------------------------

    private static float ease(float value, float target, float dt, float rate) {
        return value + (target - value) * Math.min(1, dt * rate);
    }

    @Override protected void onDraw(Canvas c) {
        long now = System.nanoTime();
        float dt = last == 0 ? 0 : Math.min(.05f, (now - last) / 1e9f);
        last = now;
        update(dt);

        c.save();
        c.scale(getWidth() / W, getHeight() / H);
        if (theme.photos) c.drawRect(0, 0, W, H, vignette); else drawBackdrop(c, now / 1e9);
        drawOrbits(c);
        int focused = selected() == null ? -1 : cursor;
        if (focused >= 0) drawTether(c, focused);
        for (int i : order) if (i != focused) drawPlanet(c, i);
        drawClock(c, now / 1e9);
        if (focused >= 0) {
            drawPlanet(c, focused);
            drawName(c, focused);
        }
        drawButton(c, true, themesFocus);
        drawButton(c, false, wifiFocus);
        drawCaption(c);
        drawWeather(c);
        if (menuShown > .01f) drawMenu(c);
        c.restore();
        if (running) postInvalidateOnAnimation();
    }

    private void update(float dt) {
        speed = ease(speed, cursor >= 0 || menuOpen ? .25f : 1, dt, 3);
        centreFocus = ease(centreFocus, cursor == Orbits.CENTRE ? 1 : 0, dt, 9);
        themesFocus = ease(themesFocus, cursor == Orbits.THEMES ? 1 : 0, dt, 12);
        wifiFocus = ease(wifiFocus, cursor == Orbits.WIFI ? 1 : 0, dt, 12);
        menuShown = ease(menuShown, menuOpen ? 1 : 0, dt, 12);
        for (int r = 0; r < 3; r++) {
            turn[r] = (turn[r] + TAU / PERIOD_S[r] * dt * speed) % TAU;
            ringGlow[r] = ease(ringGlow[r], cursor >= 0 && cursor < ringOf.length && ringOf[cursor] == r ? 1 : 0, dt, 6);
        }
        for (int i = 0; i < apps.size(); i++) {
            focus[i] = ease(focus[i], i == cursor ? 1 : 0, dt, 10);
            int r = ringOf[i];
            double a = turn[r] + slot[i];
            float s = (float) Math.sin(a);
            x[i] = CX + RX[r] * (float) Math.cos(a);
            y[i] = CY + RY[r] * s;
            float crowd = counts[r] > 10 ? 10f / counts[r] : 1;
            size[i] = ICON_R * crowd * (1 + .14f * s) * (1 + .5f * focus[i]); // nearer planets look larger
        }
        for (int i = 1; i < order.length; i++) { // far to near; almost sorted already
            int v = order[i], j = i - 1;
            while (j >= 0 && y[order[j]] > y[v]) order[j + 1] = order[j--];
            order[j + 1] = v;
        }
        long m = System.currentTimeMillis() / 60_000;
        if (m != minute) {
            minute = m;
            Date d = new Date();
            boolean h24 = DateFormat.is24HourFormat(getContext());
            time = DateFormat.format(h24 ? "HH:mm" : "h:mm", d).toString();
            suffix = h24 ? "" : DateFormat.format("a", d).toString().toUpperCase(Locale.getDefault());
            date = DateFormat.format("EEE d MMM", d).toString().toUpperCase(Locale.getDefault());
        }
    }

    /** What the themes without pictures have behind everything. */
    private void drawBackdrop(Canvas c, double seconds) {
        c.drawColor(theme.background);
        line.setColor(theme.accent);
        line.setStrokeWidth(1.5f);
        if (theme.pattern == Theme.GRID) {
            for (int i = 1; i < 32; i++) {
                line.setAlpha(i % 4 == 0 ? 62 : 26);
                c.drawLine(i * 60, 0, i * 60, H, line);
                if (i < 18) c.drawLine(0, i * 60, W, i * 60, line);
            }
        } else if (theme.pattern == Theme.SWEEP) {
            line.setAlpha(44);
            for (int r = 220; r <= 1100; r += 220) c.drawCircle(CX, CY, r, line);
            c.drawLine(0, CY, W, CY, line);
            c.drawLine(CX, 0, CX, H, line);
            c.save();
            c.translate(CX, CY);
            c.rotate((float) (seconds % 12 * 30));
            glow.setShader(sweep);
            glow.setAlpha(255);
            c.drawCircle(0, 0, 1110, glow);
            c.restore();
        } else if (theme.pattern == Theme.HORIZON) {
            float far = 640;
            line.setColor(theme.warm);
            line.setAlpha(80);
            for (int i = -16; i <= 16; i++) c.drawLine(CX + i * 62, far, CX + i * 330, H, line);
            float roll = (float) (seconds % 6 / 6); // the floor rolls slowly towards the viewer
            for (int i = 0; i < 12; i++) {
                float t = (i + roll) / 12, at = far + (H - far) * t * t;
                line.setAlpha((int) (20 + 80 * t));
                c.drawLine(0, at, W, at, line);
            }
            line.setAlpha(150);
            line.setStrokeWidth(2.5f);
            c.drawLine(0, far, W, far, line);
        }
    }

    private void drawOrbits(Canvas c) {
        for (int r = 0; r < 3; r++) {
            if (counts[r] == 0) continue;
            rect.set(CX - RX[r], CY - RY[r], CX + RX[r], CY + RY[r]);
            line.setColor(theme.accent);
            if (ringGlow[r] > .02f && !theme.outline) {
                line.setStrokeWidth(9);
                line.setAlpha((int) (46 * ringGlow[r]));
                c.drawOval(rect, line);
            }
            line.setStrokeWidth(theme.outline ? 1.6f + 2.4f * ringGlow[r] : 1.6f);
            line.setAlpha(Math.min(255, (int) (theme.orbit + 130 * ringGlow[r])));
            c.drawOval(rect, line);
        }
    }

    private void drawTether(Canvas c, int i) {
        float dx = x[i] - CX, dy = y[i] - CY, d = (float) Math.hypot(dx, dy);
        float from = CLOCK_R + 6, to = d - size[i] - 6;
        if (to <= from) return;
        line.setColor(theme.outline ? theme.ink : apps.get(i).colour);
        line.setAlpha((int) ((theme.outline ? 255 : 120) * focus[i]));
        line.setStrokeWidth(2);
        c.drawLine(CX + dx / d * from, CY + dy / d * from, CX + dx / d * to, CY + dy / d * to, line);
    }

    private void drawPlanet(Canvas c, int i) {
        float r = size[i], f = focus[i];
        if (theme.outline) {
            drawOutlinedPlanet(c, i, r, f);
            return;
        }
        if (f > .02f) {
            c.save();
            c.translate(x[i], y[i]);
            c.scale(r * 1.75f, r * 1.75f);
            glow.setShader(halo[i]);
            glow.setAlpha((int) (255 * f));
            c.drawCircle(0, 0, 1, glow);
            c.restore();
        }
        rect.set(x[i] - r, y[i] - r, x[i] + r, y[i] + r);
        paint.setAlpha(255);
        c.drawBitmap(apps.get(i).planet, null, rect, paint);
        if (f > .02f) {
            line.setColor(Color.WHITE);
            line.setAlpha((int) (240 * f));
            line.setStrokeWidth(4);
            c.drawCircle(x[i], y[i], r + 5, line);
        }
    }

    private void drawOutlinedPlanet(Canvas c, int i, float r, float f) {
        paint.setColor(theme.background);
        c.drawCircle(x[i], y[i], r, paint);
        rect.set(x[i] - r, y[i] - r, x[i] + r, y[i] + r);
        paint.setColor(theme.ink); // the drawing is a mask, so it takes the paint's colour
        c.drawBitmap(apps.get(i).outline, null, rect, paint);
        line.setColor(theme.ink);
        line.setStrokeWidth(2.5f + 1.5f * f);
        c.drawCircle(x[i], y[i], r - 2, line);
        if (f > .02f) {
            line.setAlpha((int) (255 * f));
            line.setStrokeWidth(4);
            c.drawCircle(x[i], y[i], r + 8, line);
        }
    }

    private void label(Typeface face, float px, int colour, float spacing, Paint.Align align) {
        text.setTypeface(face);
        text.setTextSize(px);
        text.setColor(colour);
        text.setLetterSpacing(spacing);
        text.setTextAlign(align);
        if (theme.photos) text.setShadowLayer(8, 0, 1, 0xE6000000); else text.clearShadowLayer();
    }

    /** The big figures: hollow in the outline themes. */
    private void figures(Canvas c, String s, float tx, float ty) {
        if (theme.outline) hollow(c, s, tx, ty, text, 2.2f); else c.drawText(s, tx, ty, text);
    }

    /** Outlined text. The font's own overlapping strokes are merged first, or their edges would show inside. */
    static void hollow(Canvas c, String s, float tx, float ty, TextPaint text, float width) {
        Path shape = new Path();
        text.getTextPath(s, 0, s.length(), tx, ty, shape);
        shape.op(new Path(), Path.Op.UNION);
        text.setStyle(Paint.Style.STROKE);
        text.setStrokeWidth(width);
        c.drawPath(shape, text);
        text.setStyle(Paint.Style.FILL);
    }

    private void drawName(Canvas c, int i) {
        label(medium, 30, theme.ink, .02f, Paint.Align.CENTER);
        text.setAlpha((int) (255 * focus[i]));
        String name = apps.get(i).label;
        float half = text.measureText(name) / 2 + 40;
        float tx = Math.max(half, Math.min(W - half, x[i]));
        float ty = y[i] > CY + 250 ? y[i] - size[i] - 32 : y[i] + size[i] + 52;
        rect.set(tx - half + 16, ty - 36, tx + half - 16, ty + 16);
        paint.setColor(theme.tag); // a solid tag, so a planet passing behind never hides the name
        paint.setAlpha((int) ((theme.tag >>> 24) * focus[i]));
        c.drawRoundRect(rect, 26, 26, paint);
        if (theme.outline) {
            line.setColor(theme.ink);
            line.setAlpha((int) (255 * focus[i]));
            line.setStrokeWidth(2.5f);
            c.drawRoundRect(rect, 26, 26, line);
        }
        c.drawText(name, tx, ty, text);
    }

    private void drawClock(Canvas c, double seconds) {
        if (!theme.outline) {
            corona.setAlpha((int) (150 + 90 * centreFocus + 15 * Math.sin(seconds * 1.6)));
            c.drawCircle(CX, CY, CLOCK_R * 2.1f, corona);
        }
        paint.setColor(theme.clock);
        c.drawCircle(CX, CY, CLOCK_R, paint);
        line.setColor(theme.warm);
        line.setAlpha(theme.outline ? 255 : (int) (110 + 145 * centreFocus));
        line.setStrokeWidth(2 + (theme.outline ? 5 : 2.5f) * centreFocus);
        c.drawCircle(CX, CY, CLOCK_R, line);
        label(theme.outline ? medium : thin, 78, theme.ink, 0, Paint.Align.CENTER);
        text.setFakeBoldText(!theme.outline);
        figures(c, time, CX, CY + 14);
        text.setFakeBoldText(false);
        label(medium, 19, theme.warm, .14f, Paint.Align.CENTER);
        if (!suffix.isEmpty()) c.drawText(suffix, CX, CY - 62, text);
        label(medium, 22, theme.accent, .1f, Paint.Align.CENTER);
        c.drawText(date, CX, CY + 54, text);
        if (centreFocus > .05f) {
            label(medium, 17, theme.ink, .08f, Paint.Align.CENTER);
            text.setAlpha((int) ((theme.outline ? 255 : 190) * centreFocus));
            c.drawText("OK  INPUTS", CX, CY + 88, text);
        }
    }

    /** Themes at the top right (Up), the network in use at the bottom right (Down). */
    private void drawButton(Canvas c, boolean themes, float f) {
        float w = 236, h = 76, right = W - 64, top = themes ? 54 : H - 54 - h;
        rect.set(right - w, top, right, top + h);
        boolean filled = f > .5f && !theme.outline;
        paint.setColor(filled ? theme.select : theme.button);
        c.drawRoundRect(rect, h / 2, h / 2, paint);
        line.setColor(theme.accent);
        line.setAlpha(theme.outline ? 255 : (int) (90 + 165 * f));
        line.setStrokeWidth(2 + (theme.outline ? 5 : 2) * f);
        c.drawRoundRect(rect, h / 2, h / 2, line);
        int ink = filled ? theme.selectInk : theme.ink;
        float ix = rect.left + 48, iy = rect.centerY();
        line.setColor(ink);
        line.setStrokeWidth(3.4f);
        if (themes) { // a circle, half of it filled
            c.drawCircle(ix, iy, 16, line);
            paint.setColor(ink);
            c.drawArc(ix - 16, iy - 16, ix + 16, iy + 16, -90, 180, true, paint);
        } else if (network == NetworkWatcher.ETHERNET) { // a network socket: outline, pins and the clip's notch
            line.setStrokeWidth(3);
            c.drawRoundRect(ix - 18, iy - 16, ix + 18, iy + 16, 5, 5, line);
            for (int k = -2; k <= 2; k++) c.drawLine(ix + k * 5.6f, iy - 9, ix + k * 5.6f, iy - 1, line);
            paint.setColor(ink);
            c.drawRect(ix - 7, iy + 7, ix + 7, iy + 16, paint);
        } else {
            for (int k = 1; k <= 3; k++) {
                float r = 8.5f * k;
                path.reset();
                path.addArc(ix - r, iy + 12 - r, ix + r, iy + 12 + r, 225, 90);
                c.drawPath(path, line);
            }
            paint.setColor(ink);
            c.drawCircle(ix, iy + 11, 3.4f, paint);
            if (network == NetworkWatcher.OFFLINE) c.drawLine(ix - 17, iy + 14, ix + 17, iy - 16, line);
        }
        label(medium, 27, ink, .01f, Paint.Align.LEFT);
        if (filled) text.clearShadowLayer();
        c.drawText(themes ? "Themes" : network == NetworkWatcher.ETHERNET ? "Ethernet"
                : network == NetworkWatcher.WIFI ? "Wi-Fi" : "Offline", rect.left + 84, iy + 10, text);
        if (themes && f > .02f) { // which one is on
            label(medium, 24, theme.accent, .02f, Paint.Align.CENTER);
            text.setAlpha((int) (255 * f));
            c.drawText(theme.name, rect.centerX(), rect.bottom + 40, text);
        }
    }

    /** Top left: now, today's range, wind, and where it is for. */
    private void drawWeather(Canvas c) {
        if (weather == null) return;
        weatherIcon.draw(c, weather.code, weather.day, 102, 100, 38);
        label(theme.outline ? medium : light, 68, theme.ink, 0, Paint.Align.LEFT);
        String now = weather.temperature + "\u00B0";
        figures(c, now, 160, 124);
        float tx = 160 + text.measureText(now) + 16;
        label(medium, 26, theme.ink, 0, Paint.Align.LEFT);
        c.drawText(Weather.describe(weather.code, weather.day), tx, 94, text);
        label(medium, 22, theme.accent, 0, Paint.Align.LEFT);
        c.drawText("Max " + weather.max + "\u00B0   Min " + weather.min + "\u00B0", tx, 125, text);
        c.drawText("Wind " + weather.wind + " km/h " + weather.windFrom, 64, 172, text);
        label(light, 18, theme.dim, .02f, Paint.Align.LEFT);
        c.drawText((Weather.PLACE.isEmpty() ? "" : Weather.PLACE + "  \u00B7  ") + "Open-Meteo", 64, 202, text);
    }

    private void drawCaption(Canvas c) {
        if (title.isEmpty() || !theme.photos) return; // it names the picture
        label(light, 24, 0xE6FFFFFF, .02f, Paint.Align.LEFT);
        c.drawText(TextUtils.ellipsize(title, text, 460, TextUtils.TruncateAt.END).toString(), 64, H - 92, text);
        label(light, 18, 0xB3FFFFFF, .02f, Paint.Align.LEFT);
        c.drawText(TextUtils.ellipsize(credit, text, 460, TextUtils.TruncateAt.END).toString(), 64, H - 62, text);
    }

    private void drawMenu(Canvas c) {
        int a = (int) (255 * menuShown);
        paint.setColor(theme.scrim);
        paint.setAlpha((int) ((theme.scrim >>> 24) * menuShown));
        c.drawRect(0, 0, W, H, paint);
        float w = 660, rowH = 84, h = 118 + rowH * menu.size() + 26;
        float left = CX - w / 2, top = CY - h / 2 + 30 * (1 - menuShown);
        rect.set(left, top, left + w, top + h);
        paint.setColor(theme.card);
        paint.setAlpha(a);
        c.drawRoundRect(rect, 36, 36, paint);
        line.setColor(theme.accent);
        line.setAlpha(theme.outline ? a : a * 110 / 255);
        line.setStrokeWidth(2);
        c.drawRoundRect(rect, 36, 36, line);
        label(medium, 22, theme.warm, .16f, Paint.Align.LEFT);
        text.setAlpha(a);
        c.drawText("INPUTS", left + 48, top + 68, text);
        for (int i = 0; i < menu.size(); i++) {
            Row row = menu.get(i);
            float t = top + 104 + rowH * i;
            boolean on = i == menuRow, filled = on && !theme.outline;
            if (on) {
                rect.set(left + 22, t, left + w - 22, t + rowH - 8);
                if (theme.outline) {
                    line.setColor(theme.ink);
                    line.setAlpha(a);
                    line.setStrokeWidth(5);
                    c.drawRoundRect(rect, 24, 24, line);
                } else {
                    paint.setColor(theme.select);
                    paint.setAlpha(a);
                    c.drawRoundRect(rect, 24, 24, paint);
                }
            }
            label(medium, 30, filled ? theme.selectInk : theme.ink, 0, Paint.Align.LEFT);
            text.clearShadowLayer();
            text.setAlpha(a);
            c.drawText(TextUtils.ellipsize(row.label, text, 380, TextUtils.TruncateAt.END).toString(), left + 48, t + 49, text);
            label(light, 22, filled ? theme.selectDim : theme.accent, 0, Paint.Align.RIGHT);
            text.clearShadowLayer();
            text.setAlpha(a);
            c.drawText(row.status, left + w - 48, t + 47, text);
        }
    }
}
