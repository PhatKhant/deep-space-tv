package local.deepspace.home;

/** How everything looks, and nothing else: no theme changes what moves or what a button does. Plain Java, for tests. */
final class Theme {
    static final int PLAIN = 0, GRID = 1, SWEEP = 2, HORIZON = 3;
    static final int CLEAR = 0, RAINBOW = 1, GLASSES = 2;

    /** The Themes button goes through these in order. Only the first one uses the NASA pictures. */
    static final Theme[] ALL = {
            new Theme("space", "Deep Space"),
            new Theme("contrast", "Black & White", PLAIN, 0xFF000000, 0xFFFFFFFF, 0xFFFFFFFF),
            throughLens("prism", "Prism", RAINBOW),
            throughLens("glasses", "3D Glasses", GLASSES),
            new Theme("blueprint", "Blueprint", GRID, 0xFF06245A, 0xFFF2F8FF, 0xFF9FD4FF),
            new Theme("radar", "Radar", SWEEP, 0xFF000A04, 0xFF7DFFA8, 0xFF3BE67A),
            neon()};

    final String id, name;
    /** photos: the NASA pictures are on. outline: line drawings instead of filled shapes and coloured icons. */
    final boolean photos, outline;
    final int pattern, background;
    /** What the finished picture is seen through: see LensLayout. */
    int lens = CLEAR;
    /** Main text, headings and lines, highlights, small print. */
    int ink = 0xFFFFFFFF, accent = 0xFFA9C8FF, warm = 0xFFFFC46B, dim = 0xB3FFFFFF;
    /** Fills: buttons, the clock, name tags, the menu, what is behind the menu. */
    int button = 0x99101830, clock = 0xD9060A18, tag = 0xE1060A18, card = 0xFF0B1228, scrim = 0xAA000008;
    /** The selected button or row, when it is filled. */
    int select = 0xFFEAF1FF, selectInk = 0xFF0A1026, selectDim = 0xFF33415F;
    /** The glow round the clock: at its edge, and fading out. */
    int glowNear = 0x66FFB04D, glowFar = 0x00FF8A3D;
    /** How strongly an orbit is drawn before the cursor is on it. */
    int orbit = 70;

    /** The original look; its colours are the defaults above. */
    private Theme(String id, String name) {
        this(id, name, PLAIN, 0xFF000000, true, false);
    }

    /** Line drawings in one or two colours on a plain background. */
    private Theme(String id, String name, int pattern, int background, int ink, int accent) {
        this(id, name, pattern, background, false, true);
        this.ink = dim = ink;
        this.accent = warm = accent;
        button = clock = tag = card = background;
        scrim = background & 0xFFFFFF | 0xE6000000;
        orbit = pattern == PLAIN ? 255 : 165;
    }

    private Theme(String id, String name, int pattern, int background, boolean photos, boolean outline) {
        this.id = id;
        this.name = name;
        this.pattern = pattern;
        this.background = background;
        this.photos = photos;
        this.outline = outline;
    }

    /** Black & White again, with its white split into colours. */
    private static Theme throughLens(String id, String name, int lens) {
        Theme t = new Theme(id, name, PLAIN, 0xFF000000, 0xFFFFFFFF, 0xFFFFFFFF);
        t.lens = lens;
        return t;
    }

    /** How strong the colour split is: 10% at the top (0), 50% in the middle, 90% at the bottom (1), evenly between. */
    static float split(float down) { return .1f + .8f * down; }

    /**
     * How near the picture is in the 3D theme, on the same gradient: 50% is at the screen itself, less is behind it and
     * more is in front. So the top is furthest away (-.4) and the bottom nearest (.4).
     */
    static float nearness(float down) { return split(down) - .5f; }

    private static Theme neon() {
        Theme t = new Theme("neon", "Neon", HORIZON, 0xFF12041F, false, false);
        t.accent = 0xFF5CEBFF;
        t.warm = 0xFFFF6BD0;
        t.dim = 0xFFD9C4F0;
        t.button = 0xFF1F0A35;
        t.clock = t.tag = t.card = 0xFF1A0730;
        t.scrim = 0xCC0A0214;
        t.select = 0xFFFF8AD9;
        t.selectInk = t.selectDim = 0xFF1A0730;
        t.glowNear = 0x80FF4FC4;
        t.glowFar = 0x005C2BFF;
        t.orbit = 130;
        return t;
    }

    Theme next() {
        for (int i = 0; i < ALL.length; i++) if (ALL[i] == this) return ALL[(i + 1) % ALL.length];
        return ALL[0];
    }

    static Theme byId(String id) {
        for (Theme t : ALL) if (t.id.equals(id)) return t;
        return ALL[0];
    }
}
