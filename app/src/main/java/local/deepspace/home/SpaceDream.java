package local.deepspace.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.service.dreams.DreamService;
import android.text.TextPaint;
import android.text.format.DateFormat;
import android.view.KeyEvent;
import android.view.View;

import java.util.Date;

/** The screensaver: NASA pictures of the planets, or a drawn planet in the plain themes. A new one every two minutes. */
public class SpaceDream extends DreamService {
    private static final long SHOW_MS = 120_000;

    private SlideshowView slides; // one of these two, depending on the theme
    private GlobeView globe;
    private Info info;
    private Weather.Feed weather;

    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(true); // so Left and Right can skip; every other button still wakes the TV
        setFullscreen(true);
        Theme theme = ThemeStore.load(this);
        info = new Info(this, theme);
        if (theme.photos) slides = new SlideshowView(this, "planets/", SHOW_MS, true, info::setSlide);
        else globe = new GlobeView(this, theme, SHOW_MS, () -> info.setSlide("", ""));
        weather = new Weather.Feed(this, info::setWeather);
        LensLayout root = new LensLayout(this);
        root.setTheme(theme);
        root.addView(slides != null ? slides : globe);
        root.addView(info);
        setContentView(root);
    }

    @Override public void onDreamingStarted() {
        super.onDreamingStarted();
        if (slides != null) slides.start(); else globe.start();
        weather.start();
        info.tick();
    }

    @Override public void onDreamingStopped() {
        if (slides != null) slides.stop(); else globe.stop();
        weather.stop();
        info.removeCallbacks(info.ticker);
        super.onDreamingStopped();
    }

    @Override public void onDetachedFromWindow() {
        if (slides != null) slides.release(); else globe.stop();
        weather.release();
        super.onDetachedFromWindow();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                    if (slides != null) slides.next(); else globe.next();
                }
                return true;
            case KeyEvent.KEYCODE_VOLUME_UP:
            case KeyEvent.KEYCODE_VOLUME_DOWN:
            case KeyEvent.KEYCODE_VOLUME_MUTE:
                return super.dispatchKeyEvent(e);
            default:
                if (e.getAction() == KeyEvent.ACTION_UP) wakeUp(); // on release, so Home never sees half a press
                return true;
        }
    }

    /** Time, temperature and caption. They change sides with each picture, so nothing sits still for long. */
    private static final class Info extends View {
        final Runnable ticker = this::tick;
        private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final WeatherIcon icon = new WeatherIcon();
        private final Typeface thin = Typeface.create("sans-serif-thin", Typeface.NORMAL);
        private final Typeface light = Typeface.create("sans-serif-light", Typeface.NORMAL);
        private final Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        private final Theme theme;
        private String title = "", credit = "";
        private Weather weather;
        private boolean swapped;

        Info(Context context, Theme theme) {
            super(context);
            this.theme = theme;
            icon.setTheme(theme);
        }

        void tick() {
            invalidate();
            removeCallbacks(ticker);
            postDelayed(ticker, 60_000 - System.currentTimeMillis() % 60_000 + 50);
        }

        void setSlide(String title, String credit) {
            this.title = title;
            this.credit = credit;
            swapped = !swapped;
            invalidate();
        }

        void setWeather(Weather weather) {
            this.weather = weather;
            invalidate();
        }

        private void label(Typeface face, float px, int colour, boolean right) {
            text.setTypeface(face);
            text.setTextSize(px);
            text.setColor(colour);
            text.setTextAlign(right ? Paint.Align.RIGHT : Paint.Align.LEFT);
            if (theme.photos) text.setShadowLayer(12, 0, 1, 0xF2000000);
        }

        @Override protected void onDraw(Canvas c) {
            c.scale(getWidth() / 1920f, getHeight() / 1080f);
            float near = 72, far = 1920 - 72;
            float captionX = swapped ? near : far, clockX = swapped ? far : near;
            label(light, 28, 0xE6FFFFFF, !swapped);
            c.drawText(title, captionX, 980, text);
            label(light, 20, 0xB3FFFFFF, !swapped);
            c.drawText(credit, captionX, 1012, text);

            String time = DateFormat.getTimeFormat(getContext()).format(new Date());
            label(theme.outline ? medium : thin, 84, theme.photos ? 0xF2FFFFFF : theme.ink, swapped);
            text.setFakeBoldText(!theme.outline);
            float clockY = weather == null ? 1012 : 964;
            if (theme.outline) OrbitView.hollow(c, time, clockX, clockY, text, 2.4f); else c.drawText(time, clockX, clockY, text);
            text.setFakeBoldText(false);
            if (weather == null) return;
            String line = weather.temperature + "°  " + Weather.describe(weather.code, weather.day);
            label(light, 30, theme.photos ? 0xE6FFFFFF : theme.ink, swapped);
            float w = text.measureText(line);
            c.drawText(line, swapped ? clockX : clockX + 54, 1012, text);
            icon.draw(c, weather.code, weather.day, swapped ? clockX - w - 34 : clockX + 20, 1002, 20);
        }
    }
}
