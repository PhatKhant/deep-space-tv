package local.deepspace.home;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.tv.TvContract;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String LIVE_TV = "com.sony.dtv.tvx";

    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private SlideshowView slides;
    private OrbitView orbits;
    private LensLayout root;
    private NetworkWatcher network;
    private Weather.Feed weather;
    private Theme theme;
    private boolean okDown, started;

    private final BroadcastReceiver packages = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { loadApps(); }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        orbits = new OrbitView(this);
        slides = new SlideshowView(this, "space/", 40_000, false, orbits::setSlide);
        network = new NetworkWatcher(this, orbits::setNetwork);
        weather = new Weather.Feed(this, orbits::setWeather);
        root = new LensLayout(this);
        applyTheme(ThemeStore.load(this));
        root.addView(slides);
        root.addView(orbits);
        setContentView(root);
        orbits.requestFocus();

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addDataScheme("package");
        registerReceiver(packages, f); // system broadcasts only
        loadApps();
    }

    /** The Home button, from anywhere, puts the cursor back on the clock. */
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        orbits.toCentre();
    }

    @Override protected void onStart() {
        super.onStart();
        network.start();
        weather.start();
        started = true;
        if (theme.photos) slides.start();
        orbits.start();
    }

    /** Changes the look only: the orbits keep turning and the cursor stays where it is. */
    private void applyTheme(Theme theme) {
        this.theme = theme;
        orbits.setTheme(theme);
        root.setTheme(theme);
        slides.setVisibility(theme.photos ? View.VISIBLE : View.GONE);
        if (!theme.photos) slides.stop();
        else if (started) slides.start();
    }

    @Override protected void onStop() {
        started = false;
        slides.stop();
        orbits.stop();
        network.stop();
        weather.stop();
        okDown = false;
        super.onStop();
    }

    @Override protected void onDestroy() {
        unregisterReceiver(packages);
        slides.release();
        weather.release();
        loader.shutdownNow();
        super.onDestroy();
    }

    private void loadApps() {
        loader.execute(() -> {
            List<AppItem> items = AppItem.load(getApplicationContext());
            runOnUiThread(() -> { if (!isDestroyed()) orbits.setApps(items); });
        });
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (down && !orbits.menuOpen()) orbits.horizontal(e.getKeyCode() == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : -1);
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
                boolean up = e.getKeyCode() == KeyEvent.KEYCODE_DPAD_UP;
                if (down && orbits.menuOpen()) orbits.moveMenu(up ? -1 : 1);
                else if (down && e.getRepeatCount() == 0) orbits.vertical(up);
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (down && e.getRepeatCount() == 0) {
                    okDown = true;
                } else if (down && okDown && e.isLongPress() && orbits.selected() != null && !orbits.menuOpen()) {
                    okDown = false; // held: the app's own page, where it can be uninstalled
                    appInfo(orbits.selected());
                } else if (down && okDown && e.isLongPress() && orbits.cursor() == Orbits.THEMES && !orbits.menuOpen()) {
                    okDown = false; // held: the TV's settings, which have no button of their own
                    openSettings(new Intent(Settings.ACTION_SETTINGS));
                } else if (!down && okDown) {
                    okDown = false;
                    if (!e.isCanceled()) press();
                }
                return true;
            case KeyEvent.KEYCODE_BACK:
                if (!down) {
                    if (orbits.menuOpen()) orbits.closeMenu(); else orbits.toCentre();
                }
                return true;
            default:
                return super.dispatchKeyEvent(e);
        }
    }

    private void press() {
        if (orbits.menuOpen()) {
            orbits.openMenuRow();
            return;
        }
        AppItem app = orbits.selected();
        if (app != null) open(app.launchIntent());
        else if (orbits.cursor() == Orbits.THEMES) {
            applyTheme(theme.next());
            ThemeStore.save(this, theme);
        }
        else if (orbits.cursor() == Orbits.WIFI) openSettings(new Intent(Settings.ACTION_WIFI_SETTINGS));
        else orbits.openMenu(inputs());
    }

    private void appInfo(AppItem app) {
        openSettings(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", app.component.getPackageName(), null)));
    }

    /** Starts afresh: otherwise Settings comes back on whichever page was open last. */
    private void openSettings(Intent intent) {
        open(intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    private boolean open(Intent intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (RuntimeException e) { // not found, or not allowed
            Log.w("DeepSpace", "cannot open " + intent, e);
            Toast.makeText(this, "This couldn't be opened", Toast.LENGTH_LONG).show();
            return false;
        }
    }

    private List<OrbitView.Row> inputs() {
        List<OrbitView.Row> rows = new ArrayList<>();
        TvInputManager tim = getSystemService(TvInputManager.class);
        if (tim != null) {
            List<TvInputInfo> list = new ArrayList<>(tim.getTvInputList());
            list.sort((a, b) -> String.valueOf(a.loadLabel(this)).compareToIgnoreCase(String.valueOf(b.loadLabel(this))));
            for (TvInputInfo info : list) {
                // A device behind a port has a parent; the port itself is enough.
                if (!info.isPassthroughInput() || info.isHidden(this) || info.getParentId() != null) continue;
                CharSequence label = info.loadLabel(this), custom = info.loadCustomLabel(this);
                String name = label == null ? info.getId() : label.toString();
                if (custom != null && custom.length() > 0 && !custom.toString().equals(name)) name = custom + " · " + name;
                boolean connected = tim.getInputState(info.getId()) == TvInputManager.INPUT_STATE_CONNECTED;
                String id = info.getId();
                rows.add(new OrbitView.Row(name, connected ? "Connected" : "", () -> openInput(id)));
            }
        }
        Intent live = getPackageManager().getLeanbackLaunchIntentForPackage(LIVE_TV);
        if (live != null) rows.add(new OrbitView.Row("Live TV", "", () -> open(live)));
        return rows;
    }

    private void openInput(String id) {
        open(new Intent(Intent.ACTION_VIEW)
                .setDataAndType(TvContract.buildChannelUriForPassthroughInput(id), TvContract.Channels.CONTENT_ITEM_TYPE)
                .setPackage(LIVE_TV));
    }
}
