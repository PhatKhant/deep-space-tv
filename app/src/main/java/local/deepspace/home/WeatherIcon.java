package local.deepspace.home;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Small drawn weather symbols. */
final class WeatherIcon {
    private static final int SUN = 0xFFFFC46B, MOON = 0xFFE8EEFF, CLOUD = 0xFFDCE6FA, GREY = 0xFF9FB0CF, RAIN = 0xFF6FB4FF;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path(), cut = new Path();

    WeatherIcon() {
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
    }

    void draw(Canvas c, int code, boolean day, float x, float y, float r) {
        boolean cloudy = code >= 2;
        if (code <= 2 || code == 80 || code == 81) {
            float s = cloudy ? .62f : 1;
            float sx = cloudy ? x + r * .3f : x, sy = cloudy ? y - r * .32f : y;
            if (day) sun(c, sx, sy, r * s); else moon(c, sx, sy, r * s);
        }
        if (!cloudy) return;
        boolean falls = code >= 51;
        float cy = falls ? y - r * .12f : y + r * .12f;
        cloud(c, x - r * .08f, cy, r, code == 2 || code == 80 || code == 81 ? CLOUD : GREY);
        float base = cy + r * .56f;
        line.setStrokeWidth(r * .1f);
        if (code == 45 || code == 48) {
            line.setColor(CLOUD);
            c.drawLine(x - r * .7f, base + r * .12f, x + r * .55f, base + r * .12f, line);
        } else if (code >= 95) {
            path.reset();
            path.moveTo(x + r * .08f, base - r * .2f);
            path.lineTo(x - r * .24f, base + r * .3f);
            path.lineTo(x + r * .02f, base + r * .26f);
            path.lineTo(x - r * .12f, base + r * .66f);
            path.lineTo(x + r * .32f, base + r * .1f);
            path.lineTo(x + r * .06f, base + r * .14f);
            path.close();
            fill.setColor(SUN);
            c.drawPath(path, fill);
        } else if (code >= 71 && code <= 77 || code >= 85) {
            fill.setColor(0xFFFFFFFF);
            for (int i = -1; i <= 1; i++) c.drawCircle(x + r * .4f * i - r * .08f, base + r * (i == 0 ? .42f : .24f), r * .09f, fill);
        } else if (falls) {
            line.setColor(RAIN);
            for (int i = -1; i <= 1; i++) {
                float dx = x + r * .4f * i;
                c.drawLine(dx, base + r * .14f, dx - r * .14f, base + r * .44f, line);
            }
        }
    }

    private void sun(Canvas c, float x, float y, float r) {
        fill.setColor(SUN);
        c.drawCircle(x, y, r * .46f, fill);
        line.setColor(SUN);
        line.setStrokeWidth(r * .11f);
        for (int k = 0; k < 8; k++) {
            float a = (float) Math.cos(Math.PI * k / 4), b = (float) Math.sin(Math.PI * k / 4);
            c.drawLine(x + a * r * .68f, y + b * r * .68f, x + a * r * .92f, y + b * r * .92f, line);
        }
    }

    private void moon(Canvas c, float x, float y, float r) {
        path.reset();
        path.addCircle(x, y, r * .7f, Path.Direction.CW);
        cut.reset();
        cut.addCircle(x + r * .36f, y - r * .2f, r * .6f, Path.Direction.CW);
        path.op(cut, Path.Op.DIFFERENCE);
        fill.setColor(MOON);
        c.drawPath(path, fill);
    }

    private void cloud(Canvas c, float x, float y, float r, int colour) {
        fill.setColor(colour);
        c.drawCircle(x - r * .42f, y + r * .12f, r * .32f, fill);
        c.drawCircle(x, y - r * .1f, r * .44f, fill);
        c.drawCircle(x + r * .46f, y + r * .14f, r * .3f, fill);
        c.drawRoundRect(x - r * .74f, y + r * .02f, x + r * .76f, y + r * .44f, r * .21f, r * .21f, fill);
    }
}
