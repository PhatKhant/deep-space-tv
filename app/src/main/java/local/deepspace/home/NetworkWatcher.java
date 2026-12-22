package local.deepspace.home;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.Looper;

/** Reports whether the TV is on Ethernet, on Wi-Fi or offline, and again each time that changes. */
final class NetworkWatcher {
    static final int OFFLINE = 0, WIFI = 1, ETHERNET = 2;

    interface Listener { void onNetwork(int kind); }

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ConnectivityManager cm;
    private final Listener listener;
    private boolean registered;

    private final ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
        @Override public void onAvailable(Network n) { changed(); }
        @Override public void onLost(Network n) { changed(); }
        @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities c) { changed(); }
    };
    private final Runnable report = this::report;

    NetworkWatcher(Context context, Listener listener) {
        cm = context.getSystemService(ConnectivityManager.class);
        this.listener = listener;
    }

    void start() {
        if (!registered) {
            // Every network, VPNs included: with a VPN on, the cable or Wi-Fi beneath it is what counts.
            cm.registerNetworkCallback(new NetworkRequest.Builder()
                    .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build(), callback);
            registered = true;
        }
        report();
    }

    void stop() {
        if (registered) cm.unregisterNetworkCallback(callback);
        registered = false;
        handler.removeCallbacks(report);
    }

    private void changed() {
        handler.removeCallbacks(report);
        handler.postDelayed(report, 300); // several callbacks arrive for one change
    }

    @SuppressWarnings("deprecation") // the simple way to list networks, and still supported
    private void report() {
        int kind = kindOf(cm.getNetworkCapabilities(cm.getActiveNetwork()));
        if (kind == OFFLINE && cm.getActiveNetwork() != null) { // a VPN that doesn't say what it runs over
            for (Network n : cm.getAllNetworks()) kind = Math.max(kind, kindOf(cm.getNetworkCapabilities(n)));
        }
        listener.onNetwork(kind);
    }

    private static int kindOf(NetworkCapabilities c) {
        if (c == null) return OFFLINE;
        if (c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return ETHERNET;
        return c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? WIFI : OFFLINE;
    }
}
