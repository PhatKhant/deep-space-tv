package local.deepspace.home;

/** Which app sits on which orbit, and where the cursor goes. Plain Java, so it can be unit tested. */
final class Orbits {
    static final int CENTRE = -1;
    static final int SETTINGS = -2;
    static final int WIFI = -3;

    private Orbits() {}

    /** Apps per orbit, inner to outer: four, then up to five, then the rest. */
    static int[] split(int apps) {
        int inner = Math.min(4, apps);
        int rest = apps - inner;
        int middle = Math.min(5, (rest + 1) / 2);
        return new int[] {inner, middle, rest - middle};
    }

    /** Right moves outwards app by app, Left moves back in; both pass through the centre when they wrap. */
    static int step(int cursor, int direction, int apps) {
        int next = cursor + direction;
        if (next >= apps) return CENTRE;
        if (next < CENTRE) return apps - 1;
        return next;
    }

    /** Up goes to Settings and Down to Wi-Fi; the opposite key goes back to where the cursor was. */
    static int vertical(int cursor, boolean up, int before) {
        if (cursor == SETTINGS) return up ? SETTINGS : before;
        if (cursor == WIFI) return up ? before : WIFI;
        return up ? SETTINGS : WIFI;
    }
}
