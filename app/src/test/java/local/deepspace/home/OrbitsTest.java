package local.deepspace.home;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class OrbitsTest {
    @Test public void everyAppGetsAPlace() {
        for (int n = 0; n < 40; n++) {
            int[] s = Orbits.split(n);
            assertEquals(n, s[0] + s[1] + s[2]);
        }
        assertArrayEquals(new int[] {4, 4, 4}, Orbits.split(12));
        assertArrayEquals(new int[] {0, 0, 0}, Orbits.split(0));
    }

    @Test public void rightVisitsEveryAppFromTheCentreOut() {
        int c = Orbits.CENTRE;
        for (int i = 0; i < 12; i++) assertEquals(i, c = Orbits.step(c, 1, 12));
        assertEquals(Orbits.CENTRE, Orbits.step(c, 1, 12));
    }

    @Test public void leftComesBackIn() {
        assertEquals(4, Orbits.step(5, -1, 12));
        assertEquals(Orbits.CENTRE, Orbits.step(0, -1, 12));
        assertEquals(11, Orbits.step(Orbits.CENTRE, -1, 12));
    }

    @Test public void noAppsStaysInTheCentre() {
        assertEquals(Orbits.CENTRE, Orbits.step(Orbits.CENTRE, 1, 0));
        assertEquals(Orbits.CENTRE, Orbits.step(Orbits.CENTRE, -1, 0));
    }

    @Test public void upAndDownReachThePillsAndReturn() {
        assertEquals(Orbits.SETTINGS, Orbits.vertical(3, true, 3));
        assertEquals(3, Orbits.vertical(Orbits.SETTINGS, false, 3));
        assertEquals(Orbits.WIFI, Orbits.vertical(Orbits.CENTRE, false, Orbits.CENTRE));
        assertEquals(Orbits.CENTRE, Orbits.vertical(Orbits.WIFI, true, Orbits.CENTRE));
        assertEquals(Orbits.SETTINGS, Orbits.vertical(Orbits.SETTINGS, true, 3));
    }
}
