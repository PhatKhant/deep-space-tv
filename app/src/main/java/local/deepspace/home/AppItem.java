package local.deepspace.home;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** One installed TV app, with its icon drawn as a small planet. */
final class AppItem {
    static final int SIZE = 176;

    /** Change this to suit yourself. First orbit first; anything else installed follows in alphabetical order. */
    private static final List<String> FIRST = Arrays.asList(
            "com.google.android.youtube.tv", "com.google.android.youtube.tvmusic",
            "com.soundcloud.android", "org.videolan.vlc",
            "tv.twitch.android.app", "com.netflix.ninja",
            "com.amazon.amazonvideo.livingroom", "com.android.vending");

    /** Live TV is in the Inputs menu; CleanYourTV's home screen, if installed, is only a fallback. */
    private static final Set<String> HIDDEN = new HashSet<>(Arrays.asList(
            "com.sony.dtv.tvx", "com.gathin.tvhome"));

    final String label;
    final ComponentName component;
    final Bitmap planet;
    final int colour;

    private AppItem(String label, ComponentName component, Bitmap planet, int colour) {
        this.label = label;
        this.component = component;
        this.planet = planet;
        this.colour = colour;
    }

    Intent launchIntent() {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
                .setComponent(component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
    }

    /** Slow (decodes every icon): call it off the main thread. */
    static List<AppItem> load(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<AppItem> items = new ArrayList<>();
        Set<String> seen = new HashSet<>(HIDDEN);
        seen.add(context.getPackageName());
        for (ResolveInfo info : pm.queryIntentActivities(query, 0)) {
            String pkg = info.activityInfo.packageName;
            if (!seen.add(pkg)) continue;
            Bitmap icon = planet(info.activityInfo.loadIcon(pm));
            items.add(new AppItem(String.valueOf(info.activityInfo.applicationInfo.loadLabel(pm)),
                    new ComponentName(pkg, info.activityInfo.name), icon, average(icon)));
        }
        items.sort((a, b) -> {
            int x = rank(a), y = rank(b);
            return x != y ? Integer.compare(x, y) : a.label.compareToIgnoreCase(b.label);
        });
        return items;
    }

    private static int rank(AppItem item) {
        int i = FIRST.indexOf(item.component.getPackageName());
        return i < 0 ? FIRST.size() : i;
    }

    private static Bitmap planet(Drawable icon) {
        Bitmap bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bitmap);
        float r = SIZE / 2f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path disc = new Path();
        disc.addCircle(r, r, r - 2, Path.Direction.CW);
        c.save();
        c.clipPath(disc);
        c.drawColor(0xFF111A30);
        if (icon instanceof AdaptiveIconDrawable) {
            AdaptiveIconDrawable a = (AdaptiveIconDrawable) icon;
            int out = SIZE / 4; // the layers are 1.5 times the visible icon
            for (Drawable layer : new Drawable[] {a.getBackground(), a.getForeground()}) {
                if (layer == null) continue;
                layer.setBounds(-out, -out, SIZE + out, SIZE + out);
                layer.draw(c);
            }
        } else {
            // A full square icon fills the disc; one with a cut-out shape is drawn whole, inside it.
            Bitmap probe = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888);
            icon.setBounds(0, 0, 32, 32);
            icon.draw(new Canvas(probe));
            boolean square = Color.alpha(probe.getPixel(3, 3)) > 200 && Color.alpha(probe.getPixel(28, 28)) > 200;
            int in = square ? 0 : Math.round(SIZE * .15f);
            icon.setBounds(in, in, SIZE - in, SIZE - in);
            icon.draw(c);
        }
        // Shade the far side, as if lit from the upper left.
        p.setShader(new RadialGradient(r * .72f, r * .62f, r * 1.5f,
                new int[] {0x26FFFFFF, 0x00000000, 0x8C000010}, new float[] {0, .5f, 1}, Shader.TileMode.CLAMP));
        c.drawPaint(p);
        c.restore();
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        p.setColor(0x59FFFFFF);
        c.drawCircle(r, r, r - 2.5f, p);
        return bitmap;
    }

    /** A bright version of the icon's average colour, for its glow. */
    private static int average(Bitmap b) {
        Bitmap dot = Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(b, 8, 8, true), 1, 1, true);
        float[] hsv = new float[3];
        Color.colorToHSV(dot.getPixel(0, 0), hsv);
        hsv[1] = Math.min(1, hsv[1] * 1.2f);
        hsv[2] = 1;
        return Color.HSVToColor(hsv);
    }
}
