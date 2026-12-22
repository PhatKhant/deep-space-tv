package local.deepspace.home;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The NASA pictures. Each one drifts slowly closer while it is shown. Behind the home screen they fade into each
 * other; the screensaver flies through one picture into the next, every second time with warp stars.
 */
final class SlideshowView extends FrameLayout {
    interface Listener { void onSlide(String title, String credit); }

    private static final long FADE_MS = 3_000, FLY_MS = 5_000, WARP_MS = 4_500;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService decoder = Executors.newSingleThreadExecutor();
    private final List<String[]> slides = new ArrayList<>();
    private final Listener listener;
    private final String dir;
    private final long showMs;
    private final boolean fly;
    private final WarpView warp;
    private final Runnable advance = this::next;
    private ImageView front, back;
    private ValueAnimator change;
    private int index = -1, changes;
    private boolean running, loading;

    /** dir: the assets folder holding the pictures and their captions.txt. */
    SlideshowView(Context context, String dir, long showMs, boolean fly, Listener listener) {
        super(context);
        this.listener = listener;
        this.dir = dir;
        this.showMs = showMs;
        this.fly = fly;
        back = layer();
        front = layer();
        warp = fly ? new WarpView(context) : null;
        if (fly) addView(warp, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                context.getAssets().open(dir + "captions.txt"), StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                String[] parts = line.split("\\|");
                if (parts.length == 3) slides.add(parts);
            }
        } catch (IOException e) {
            Log.w("DeepSpace", "no captions", e);
        }
        Collections.shuffle(slides);
    }

    private ImageView layer() {
        ImageView v = new ImageView(getContext());
        v.setScaleType(ImageView.ScaleType.CENTER_CROP);
        v.setAlpha(0f);
        addView(v, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        return v;
    }

    void start() {
        if (running) return;
        running = true;
        if (index < 0) next(); else handler.postDelayed(advance, showMs / 2);
    }

    void stop() {
        running = false;
        handler.removeCallbacks(advance);
    }

    void release() {
        stop();
        if (change != null) change.cancel();
        decoder.shutdownNow();
    }

    /** The next picture, now. Ignored while one is already on its way in. */
    void next() {
        if (!running || loading || change != null || slides.isEmpty()) return;
        loading = true;
        handler.removeCallbacks(advance);
        index = (index + 1) % slides.size();
        String[] slide = slides.get(index);
        decoder.execute(() -> {
            Bitmap b = null;
            try (InputStream in = getContext().getAssets().open(dir + slide[0])) {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inPreferredConfig = Bitmap.Config.HARDWARE; // kept in graphics memory only
                b = BitmapFactory.decodeStream(in, null, o);
            } catch (IOException e) {
                Log.w("DeepSpace", "cannot read " + slide[0], e);
            }
            Bitmap ready = b;
            handler.post(() -> show(ready, slide));
        });
    }

    private void show(Bitmap bitmap, String[] slide) {
        loading = false;
        if (running) handler.postDelayed(advance, showMs);
        if (bitmap == null) return;
        ImageView in = back, out = front;
        front = in;
        back = out;
        in.animate().cancel();
        in.setImageBitmap(bitmap);
        boolean first = out.getDrawable() == null;
        listener.onSlide(slide[1], slide[2]);
        if (fly && !first) flyThrough(in, out, changes++ % 2 == 0); else fade(in, out);
    }

    /** Closer by an eighth over the time a picture is up. */
    private void drift(ImageView v, long ms) {
        v.animate().scaleX(1.12f).scaleY(1.12f).setDuration(ms).setInterpolator(new LinearInterpolator());
    }

    private void fade(ImageView in, ImageView out) {
        in.setAlpha(0f);
        in.setScaleX(1f);
        in.setScaleY(1f);
        raise(in);
        drift(in, showMs + FADE_MS);
        run(FADE_MS, out, null, t -> in.setAlpha(t));
    }

    /** The old picture rushes past the viewer and the new one settles into place behind it. */
    private void flyThrough(ImageView in, ImageView out, boolean stars) {
        float from = out.getScaleX(), reach = stars ? 4.2f : 1.7f, depth = stars ? .7f : .3f;
        out.animate().cancel();
        in.setAlpha(1f);
        raise(out);
        run(stars ? WARP_MS : FLY_MS, out, () -> drift(in, showMs), t -> {
            float rush = t * t * t, settle = (1 - t) * (1 - t) * (1 - t);
            out.setScaleX(from * (1 + (reach - 1) * rush));
            out.setScaleY(out.getScaleX());
            float gone = Math.max(0, Math.min(1, (t - .3f) / .5f));
            out.setAlpha(1 - gone * gone * (3 - 2 * gone));
            in.setScaleX(1 + depth * settle);
            in.setScaleY(in.getScaleX());
            if (stars) warp.setProgress(t);
        });
    }

    private void raise(ImageView v) {
        v.bringToFront();
        if (warp != null) warp.bringToFront();
    }

    private interface Step { void at(float t); }

    private void run(long ms, ImageView out, Runnable after, Step step) {
        change = ValueAnimator.ofFloat(0, 1);
        change.setDuration(ms);
        change.setInterpolator(new LinearInterpolator());
        change.addUpdateListener(a -> step.at((float) a.getAnimatedValue()));
        change.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) {
                change = null;
                out.animate().cancel();
                out.setImageDrawable(null); // frees the previous picture
                out.setAlpha(0f);
                if (after != null) after.run();
            }
        });
        step.at(0);
        change.start();
    }
}
