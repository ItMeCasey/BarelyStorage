package com.itmecasey.barelystorage;

/**
 * What makes two things "the same" in a network: whether it is an item or a fluid, its registry id, and an opaque string of its
 * data components.
 */
public record ItemKey(Kind kind, String id, String data) implements Comparable<ItemKey> {
    public enum Kind { ITEM, FLUID }

    /** Comes before the id in the text form of a fluid. Items have nothing there, as in every older version. */
    private static final char FLUID_MARK = '\u001f';
    private static final char DATA_MARK = '\u001e';

    public ItemKey {
        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException("empty id");
        }
        data = data == null ? "" : data;
    }

    public ItemKey(String id, String data) {
        this(Kind.ITEM, id, data);
    }

    public static ItemKey of(String id) {
        return new ItemKey(id, "");
    }

    public static ItemKey fluid(String id, String data) {
        return new ItemKey(Kind.FLUID, id, data);
    }

    public boolean isItem() {
        return kind == Kind.ITEM;
    }

    @Override
    public int compareTo(ItemKey o) {
        int c = kind.compareTo(o.kind);
        c = c != 0 ? c : id.compareTo(o.id);
        return c != 0 ? c : data.compareTo(o.data);
    }

    /** One line text form, stable across versions, used by saved data. */
    public String encode() {
        String text = data.isEmpty() ? id : id + DATA_MARK + data;
        return isItem() ? text : FLUID_MARK + text;
    }

    public static ItemKey decode(String text) {
        Kind kind = !text.isEmpty() && text.charAt(0) == FLUID_MARK ? Kind.FLUID : Kind.ITEM;
        String rest = kind == Kind.FLUID ? text.substring(1) : text;
        int i = rest.indexOf(DATA_MARK);
        return i < 0 ? new ItemKey(kind, rest, "") : new ItemKey(kind, rest.substring(0, i), rest.substring(i + 1));
    }
}
