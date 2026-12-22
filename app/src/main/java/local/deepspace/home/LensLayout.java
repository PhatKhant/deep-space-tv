package local.deepspace.home;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.BlendMode;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;
import android.widget.FrameLayout;

/**
 * Holds the whole screen, and in some themes shows it through a lens: Prism splits the white into red, green and blue
 * with a glow, and 3D Glasses makes one picture for each eye. Both need Android 12; before that those themes are plain
 * black and white. Sizes are in pixels of a 1920 pixel wide screen.
 */
final class LensLayout extends FrameLayout {
    private Lens lens;
    private int kind = Theme.CLEAR;

    LensLayout(Context context) { super(context); }

    void setTheme(Theme theme) {
        int wanted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? theme.lens : Theme.CLEAR;
        if (wanted == kind) return;
        kind = wanted;
        lens = kind == Theme.RAINBOW ? new Rainbow() : kind == Theme.GLASSES ? new Glasses() : null;
        invalidate();
    }

    @Override protected void dispatchDraw(Canvas c) {
        if (lens == null || !c.isHardwareAccelerated()) {
            super.dispatchDraw(c);
            return;
        }
        lens.scene.setPosition(0, 0, getWidth(), getHeight());
        super.dispatchDraw(lens.scene.beginRecording());
        lens.scene.endRecording();
        lens.draw(c, getWidth(), getHeight());
    }

    /** Every step is kept as a finished picture, so the lines and text themselves are drawn only once a frame. */
    @TargetApi(Build.VERSION_CODES.S)
    private abstract static class Lens {
        final RenderNode scene = layer(null);

        abstract void draw(Canvas c, int w, int h);

        static RenderNode layer(Paint paint) {
            RenderNode node = new RenderNode("lens");
            node.setUseCompositingLayer(true, paint);
            return node;
        }

        static ColorMatrixColorFilter tint(float r, float g, float b) {
            ColorMatrix m = new ColorMatrix();
            m.setScale(r, g, b, 1);
            return new ColorMatrixColorFilter(m);
        }

        static Paint adding(ColorMatrixColorFilter tint) {
            Paint p = new Paint();
            p.setBlendMode(BlendMode.PLUS);
            p.setColorFilter(tint);
            return p;
        }

        /** Draws a picture moved by (dx, dy) times an amount that goes evenly from top to bottom of the screen. */
        static void shifted(Canvas c, RenderNode node, float dx, float dy, float top, float bottom, int h) {
            float more = (bottom - top) / h;
            Matrix m = new Matrix();
            m.setValues(new float[] {1, dx * more, dx * top, 0, 1 + dy * more, dy * top, 0, 0, 1});
            c.save();
            c.concat(m);
            c.drawRenderNode(node);
            c.restore();
        }
    }

    /** A thin white picture with red, green and blue ones added round it. The soft parts are made small: it's quicker. */
    @TargetApi(Build.VERSION_CODES.S)
    private static final class Rainbow extends Lens {
        private static final float FULL = 17; // how far blue, the furthest, is from the white at 100%
        private static final float GLOW = 26, GAIN = 7, MOST = .24f; // MOST keeps dense icons readable
        /** Where red, green and blue go: up to the right, down to the left, and straight down. */
        private static final float[][] TO = {{.75f, -.49f}, {-.49f, .51f}, {0, 1}};

        private final RenderNode half = layer(null), glow = layer(adding(null)), all = layer(adding(null));
        /** Over 1, as thin lines fade when they are made small. */
        private final RenderNode[] colours = {
                layer(adding(tint(1.8f, 0, 0))), layer(adding(tint(0, 1.7f, 0))), layer(adding(tint(0, .12f, 2)))};

        Rainbow() {
            glow.setRenderEffect(RenderEffect.createColorFilterEffect(tint(MOST, MOST, MOST),
                    RenderEffect.createColorFilterEffect(tint(GAIN, GAIN, GAIN),
                            RenderEffect.createBlurEffect(GLOW / 4, GLOW / 4, Shader.TileMode.CLAMP))));
        }

        @Override void draw(Canvas c, int w, int h) {
            shrink(scene, half, w / 2, h / 2);
            shrink(half, glow, w / 4, h / 4);
            all.setPosition(0, 0, w / 2, h / 2);
            Canvas a = all.beginRecording();
            float full = FULL * w / 1920 / 2;
            for (int i = 0; i < colours.length; i++) {
                colours[i].setPosition(0, 0, w / 2, h / 2);
                Canvas r = colours[i].beginRecording();
                r.drawRenderNode(half);
                r.scale(2, 2);
                r.drawRenderNode(glow);
                colours[i].endRecording();
                shifted(a, colours[i], TO[i][0] * full, TO[i][1] * full, Theme.split(0), Theme.split(1), h / 2);
            }
            all.endRecording();
            c.drawRenderNode(scene);
            c.save();
            c.scale(2, 2);
            c.drawRenderNode(all);
            c.restore();
        }

        private static void shrink(RenderNode from, RenderNode to, int w, int h) {
            to.setPosition(0, 0, w, h);
            Canvas r = to.beginRecording();
            r.scale(.5f, .5f);
            r.drawRenderNode(from);
            to.endRecording();
        }
    }

    /**
     * For glasses with red over the left eye and blue (or cyan) over the right. What is nearer than the screen is further
     * right for the left eye than for the right eye; what is behind the screen, the other way round. No glow and no white:
     * either would show through the wrong side of the glasses.
     */
    @TargetApi(Build.VERSION_CODES.S)
    private static final class Glasses extends Lens {
        private static final float FULL = 30; // how far each eye's picture moves for a nearness of 1

        private final RenderNode left = layer(adding(tint(1, 0, 0))), right = layer(adding(tint(0, .35f, 1)));

        @Override void draw(Canvas c, int w, int h) {
            c.drawColor(0xFF000000);
            eye(c, left, FULL * w / 1920, w, h);
            eye(c, right, -FULL * w / 1920, w, h);
        }

        private void eye(Canvas c, RenderNode node, float full, int w, int h) {
            node.setPosition(0, 0, w, h);
            node.beginRecording().drawRenderNode(scene);
            node.endRecording();
            shifted(c, node, full, 0, Theme.nearness(0), Theme.nearness(1), h);
        }
    }
}
