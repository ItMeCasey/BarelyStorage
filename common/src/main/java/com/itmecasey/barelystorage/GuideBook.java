package com.itmecasey.barelystorage;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/** What is in the guide book. scripts/guide.py writes it; the words are in the language file as {@code book.barelystorage.<key>}. */
public final class GuideBook {
    private static final String FILE = "/assets/barelystorage/guide.json";

    /** A recipe as it is shown: nine item ids, "" for an empty place. An Etcher's has energy and a time in ticks. */
    public static final class Recipe {
        public String result = "";
        public int count = 1;
        public List<String> cells = List.of();
        public int energy;
        public int time;
    }

    /** A page: words, words under a picture, or up to two recipes. The settings are the numbers in its words. */
    public static final class Page {
        public String key = "";
        public String picture = "";
        public List<String> settings = List.of();
        public List<Recipe> recipes = List.of();
    }

    public static final class Chapter {
        public String key = "";
        public String icon = "";
        public List<Page> pages = List.of();
    }

    public List<Chapter> chapters = List.of();

    public static GuideBook load() {
        try (InputStream in = GuideBook.class.getResourceAsStream(FILE)) {
            if (in == null) {
                throw new IOException("missing " + FILE);
            }
            return new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), GuideBook.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The number a setting has now, or the size a drive goes by for {@code size:<tier>}. */
    public static String setting(String name) {
        return name.startsWith("size:") ? Tier.byId(name.substring(5)).size() : String.format(Locale.ROOT, "%,d", Settings.getInt(name));
    }
}
