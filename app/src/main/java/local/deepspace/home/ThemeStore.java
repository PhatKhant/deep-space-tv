package local.deepspace.home;

import android.content.Context;
import android.content.SharedPreferences;

/** Remembers the theme, for the home screen and the screensaver alike. */
final class ThemeStore {
    private ThemeStore() {}

    private static SharedPreferences store(Context context) {
        return context.getSharedPreferences("look", Context.MODE_PRIVATE);
    }

    static Theme load(Context context) { return Theme.byId(store(context).getString("theme", "")); }

    static void save(Context context, Theme theme) { store(context).edit().putString("theme", theme.id).apply(); }
}
