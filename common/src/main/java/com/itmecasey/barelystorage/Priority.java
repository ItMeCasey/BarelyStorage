package com.itmecasey.barelystorage;

/** The order in which a network fills its storage: the highest number first. It empties the lowest number first. */
public final class Priority {
    public static final int HIGH = 10;
    public static final int NORMAL = 0;
    public static final int LOW = -10;
    public static final int LIMIT = 999;

    private Priority() {
    }

    public static int clamp(int priority) {
        return Math.max(-LIMIT, Math.min(LIMIT, priority));
    }

    /** What older versions saved: 0 for High, 1 for Normal, 2 for Low. */
    public static int fromOld(int saved) {
        return saved == 0 ? HIGH : saved == 2 ? LOW : NORMAL;
    }
}
