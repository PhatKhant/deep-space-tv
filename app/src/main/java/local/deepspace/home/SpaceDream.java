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
import android.widget.FrameLayout;

import java.util.Date;

/** The screensaver: NASA pictures of the solar system's planets, a new one every two minutes. */
public class SpaceDream extends DreamService {
    private static final long SHOW_MS = 120_000;

    private SlideshowView slides;
    private Info info;
    private Weather.Feed weather;

    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(true); // so Left and Right can skip; every other button still wakes the TV
        setFullscreen(true);
        info = new Info(this);
        slides = new SlideshowView(this, "planets/", SHOW_MS, true, info::setSlide);
        weather = new Weather.Feed(this, info::setWeather);
        FrameLayout root = new FrameLayout(this);
        root.addView(slides);
        root.addView(info);
        setContentView(root);
    }

    @Override public void onDreamingStarted() {
        super.onDreamingStarted();
        slides.start();
        weather.start();
        info.tick();
    }

    @Override public void onDreamingStopped() {
        slides.stop();
        weather.stop();
        info.removeCallbacks(info.ticker);
        super.onDreamingStopped();
    }

    @Override public void onDetachedFromWindow() {
        slides.release();
        weather.release();
        super.onDetachedFromWindow();
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) slides.next();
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
        private String title = "", credit = "";
        private Weather weather;
        private boolean swapped;

        Info(Context context) { super(context); }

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
            text.setShadowLayer(12, 0, 1, 0xF2000000);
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
            label(thin, 84, 0xF2FFFFFF, swapped);
            text.setFakeBoldText(true);
            c.drawText(time, clockX, weather == null ? 1012 : 964, text);
            text.setFakeBoldText(false);
            if (weather == null) return;
            String line = weather.temperature + "°  " + Weather.describe(weather.code, weather.day);
            label(light, 30, 0xE6FFFFFF, swapped);
            float w = text.measureText(line);
            c.drawText(line, swapped ? clockX : clockX + 54, 1012, text);
            icon.draw(c, weather.code, weather.day, swapped ? clockX - w - 34 : clockX + 20, 1002, 20);
        }
    }
}
