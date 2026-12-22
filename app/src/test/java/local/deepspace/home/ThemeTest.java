package local.deepspace.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

public class ThemeTest {
    @Test public void theButtonVisitsEveryThemeAndComesBack() {
        Set<Theme> seen = new HashSet<>();
        Theme t = Theme.ALL[0];
        for (int i = 0; i < Theme.ALL.length; i++) {
            assertTrue(t.name, seen.add(t));
            assertSame(t, Theme.byId(t.id));
            t = t.next();
        }
        assertSame(Theme.ALL[0], t);
    }

    @Test public void nothingSavedMeansTheOriginalLook() {
        assertEquals("Deep Space", Theme.byId("").name);
        assertEquals("Deep Space", Theme.byId("gone").name);
    }

    @Test public void onlyTheOriginalUsesPictures() {
        for (Theme t : Theme.ALL) assertEquals(t.name, t == Theme.ALL[0], t.photos);
    }

    @Test public void blackAndWhiteIsExactlyThat() {
        for (Theme t : new Theme[] {Theme.byId("contrast"), Theme.byId("prism"), Theme.byId("glasses")}) { // a lens comes after
            assertTrue(t.outline);
            assertFalse(t.photos);
            for (int white : new int[] {t.ink, t.accent, t.warm, t.dim}) assertEquals(0xFFFFFFFF, white);
            for (int black : new int[] {t.background, t.button, t.clock, t.tag, t.card}) assertEquals(0xFF000000, black);
        }
    }

    @Test public void theColourSplitGrowsEvenlyTowardsTheBottom() {
        assertEquals(Theme.RAINBOW, Theme.byId("prism").lens);
        assertEquals(Theme.GLASSES, Theme.byId("glasses").lens);
        for (String id : new String[] {"space", "contrast", "blueprint", "radar", "neon"}) assertEquals(id, Theme.CLEAR, Theme.byId(id).lens);
        assertEquals(.1, Theme.split(0), 1e-6);
        assertEquals(.3, Theme.split(.25f), 1e-6);
        assertEquals(.5, Theme.split(.5f), 1e-6);
        assertEquals(.7, Theme.split(.75f), 1e-6);
        assertEquals(.9, Theme.split(1), 1e-6);
    }

    @Test public void in3dTheTopIsBehindTheScreenAndTheBottomInFront() {
        assertEquals(-.4, Theme.nearness(0), 1e-6);
        assertEquals(0, Theme.nearness(.5f), 1e-6);
        assertEquals(.4, Theme.nearness(1), 1e-6);
    }

    @Test public void textIsEasyToReadInEveryPlainTheme() {
        for (Theme t : Theme.ALL) {
            if (t.photos) continue;
            for (int text : new int[] {t.ink, t.accent, t.warm, t.dim}) {
                for (int behind : new int[] {t.background, t.button, t.card}) assertTrue(t.name, contrast(text, behind) >= 7);
            }
            if (!t.outline) assertTrue(t.name, contrast(t.selectInk, t.select) >= 7);
        }
    }

    /** The WCAG contrast ratio; 7 is its stricter level. */
    private static double contrast(int a, int b) {
        double x = light(a), y = light(b);
        return (Math.max(x, y) + .05) / (Math.min(x, y) + .05);
    }

    private static double light(int c) {
        double[] weight = {.2126, .7152, .0722};
        double sum = 0;
        for (int i = 0; i < 3; i++) {
            double v = (c >> (16 - 8 * i) & 255) / 255.0;
            sum += weight[i] * (v <= .03928 ? v / 12.92 : Math.pow((v + .055) / 1.055, 2.4));
        }
        return sum;
    }
}
