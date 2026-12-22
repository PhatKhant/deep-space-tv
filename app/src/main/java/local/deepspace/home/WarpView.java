package local.deepspace.home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import java.util.Random;

/** Stars streaking past from the centre, for the warp between two pictures. Draws nothing outside a warp. */
final class WarpView extends View {
    private static final int STARS = 320;
    private static final int[] COLOURS = {0xFFFFFF, 0xCFE0FF, 0x9CC2FF, 0xFFE3B8};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[] cos = new float[STARS], sin = new float[STARS], start = new float[STARS], pace = new float[STARS];
    private float progress;

    WarpView(Context context) {
        super(context);
        paint.setStrokeCap(Paint.Cap.ROUND);
        Random random = new Random();
        for (int i = 0; i < STARS; i++) {
            double a = random.nextDouble() * Math.PI * 2;
            cos[i] = (float) Math.cos(a);
            sin[i] = (float) Math.sin(a);
            start[i] = random.nextFloat();
            pace[i] = .6f + random.nextFloat() * .9f;
        }
    }

    /** 0 to 1 over the whole warp; both ends are empty. */
    void setProgress(float progress) {
        this.progress = progress;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        if (progress <= 0 || progress >= 1) return;
        float strength = (float) Math.sin(Math.PI * progress);
        float cx = getWidth() / 2f, cy = getHeight() / 2f, far = (float) Math.hypot(cx, cy);
        c.drawColor(((int) (70 * strength) << 24) | 0x02040F); // darkens the pictures a little behind the stars
        for (int i = 0; i < STARS; i++) {
            float at = (start[i] + progress * progress * 2.6f * pace[i]) % 1;
            float head = far * (.05f + .95f * at * at), tail = Math.max(far * .04f, head - far * .42f * strength * (.15f + at));
            paint.setColor(COLOURS[i % COLOURS.length]);
            paint.setAlpha((int) (235 * strength * Math.min(1, at * 3)));
            paint.setStrokeWidth(1.2f + 3.2f * at);
            c.drawLine(cx + cos[i] * tail, cy + sin[i] * tail, cx + cos[i] * head, cy + sin[i] * head, paint);
        }
    }
}
