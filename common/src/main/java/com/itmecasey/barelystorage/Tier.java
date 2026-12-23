package com.itmecasey.barelystorage;

/** Storage cartridge tiers. Capacity and distinct-type limits come from the settings file. */
public enum Tier {
    IRON("iron"), STEEL("steel"), GOLD("gold"), OBSIDIAN("obsidian"), QUANTUM("quantum");

    private final String id;

    Tier(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public long capacity() {
        return (long) Settings.getDouble("tier." + id + ".capacity");
    }

    public int maxTypes() {
        return Settings.getInt("tier." + id + ".types");
    }

    /** The size a drive is named by, such as 8K or 128M. */
    public String size() {
        long n = capacity();
        String[] units = {"", "K", "M", "G"};
        int unit = 0;
        double value = n;
        while (value >= 1000 && unit < units.length - 1) {
            value /= n % 1024 == 0 ? 1024 : 1000;
            unit++;
        }
        return (value < 10 && value != Math.rint(value) ? String.format(java.util.Locale.ROOT, "%.1f", value) : Long.toString(Math.round(value))) + units[unit];
    }

    public static Tier byId(String id) {
        for (Tier t : values()) {
            if (t.id.equals(id)) {
                return t;
            }
        }
        return IRON;
    }
}
