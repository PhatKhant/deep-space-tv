package local.deepspace.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

public class PicturesTest {
    private static List<String> captions(String set, int count) throws IOException {
        Path dir = Paths.get("src/main/assets", set);
        List<String> lines = Files.readAllLines(dir.resolve("captions.txt"));
        assertEquals(count, lines.size());
        for (String line : lines) {
            String[] parts = line.split("\\|");
            assertEquals(line, 3, parts.length);
            assertTrue(line, Files.size(dir.resolve(parts[0])) > 10_000);
        }
        return lines;
    }

    @Test public void homeKeepsItsTenPictures() throws IOException {
        captions("space", 10);
    }

    @Test public void theScreensaverHasEveryPlanet() throws IOException {
        String all = String.join("\n", captions("planets", 12));
        for (String p : new String[]{"Mercury", "Venus", "Earth", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune"}) {
            assertTrue(p, all.contains(p));
        }
    }
}
