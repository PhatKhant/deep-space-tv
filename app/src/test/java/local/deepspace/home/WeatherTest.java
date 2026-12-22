package local.deepspace.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONException;
import org.junit.Test;

public class WeatherTest {
    private static String reply(double now, double max, double min) {
        return "{\"current\":{\"temperature_2m\":" + now + ",\"weather_code\":3,\"is_day\":0,"
                + "\"wind_speed_10m\":14.6,\"wind_direction_10m\":200},"
                + "\"daily\":{\"temperature_2m_max\":[" + max + "],\"temperature_2m_min\":[" + min + "]}}";
    }

    @Test public void readsAReply() throws JSONException {
        Weather w = Weather.parse(reply(17.6, 24.2, 11.4));
        assertEquals(18, w.temperature);
        assertEquals(24, w.max);
        assertEquals(11, w.min);
        assertEquals(15, w.wind);
        assertEquals("S", w.windFrom);
        assertFalse(w.day);
        assertEquals("Cloudy", Weather.describe(w.code, w.day));
    }

    @Test public void theRangeAlwaysHoldsThePresent() throws JSONException {
        assertEquals(26, Weather.parse(reply(26, 24, 11)).max);
        assertEquals(-3, Weather.parse(reply(-3, 4, -1)).min);
    }

    @Test(expected = JSONException.class) public void refusesAnErrorReply() throws JSONException {
        Weather.parse("{\"error\":true,\"reason\":\"x\"}");
    }

    @Test public void noPositionMeansNoWeather() {
        assertNull(Weather.url("", ""));
        assertNull(Weather.url("51.5", ""));
        assertTrue(Weather.url("51.5", "-0.12").contains("?latitude=51.5&longitude=-0.12&"));
    }

    @Test public void compassPoints() {
        assertEquals("N", Weather.compass(359));
        assertEquals("N", Weather.compass(0));
        assertEquals("NE", Weather.compass(45));
        assertEquals("W", Weather.compass(270));
        assertEquals("NW", Weather.compass(-45));
    }

    @Test public void everyDocumentedCodeHasAName() {
        int[] codes = {0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 99};
        for (int c : codes) assertTrue("code " + c, !Weather.describe(c, true).isEmpty());
        assertEquals("Clear", Weather.describe(0, false));
    }
}
