package com.itmecasey.barelystorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The guide book's file, words, numbers and pictures belong together. */
class GuideBookTest {
    private static final String ASSETS = "/assets/barelystorage/";

    @Test
    void everyPageIsComplete() throws Exception {
        Map<?, ?> lang;
        try (InputStreamReader in = new InputStreamReader(GuideBookTest.class.getResourceAsStream(ASSETS + "lang/en_us.json"), StandardCharsets.UTF_8)) {
            lang = new Gson().fromJson(in, Map.class);
        }
        Set<String> used = new HashSet<>();
        for (GuideBook.Chapter chapter : GuideBook.load().chapters) {
            assertNotNull(lang.get("book.barelystorage.chapter." + chapter.key), chapter.key);
            assertFalse(chapter.pages.isEmpty(), chapter.key);
            for (GuideBook.Page page : chapter.pages) {
                assertNotNull(lang.get("book.barelystorage." + page.key + ".title"), page.key);
                if (page.recipes.isEmpty()) {
                    String words = (String) lang.get("book.barelystorage." + page.key);
                    assertNotNull(words, page.key);
                    assertFalse(String.format(words, page.settings.stream().map(GuideBook::setting).toArray()).contains("%s"), page.key);
                    assertEquals(page.settings.size(), words.split("%s", -1).length - 1, page.key);
                }
                if (!page.picture.isEmpty()) {
                    assertNotNull(GuideBookTest.class.getResource(ASSETS + "textures/gui/guide/" + page.picture + ".png"), page.picture);
                }
                for (GuideBook.Recipe recipe : page.recipes) {
                    assertEquals(9, recipe.cells.size(), recipe.result);
                    used.add(recipe.result);
                }
            }
        }
        assertEquals(43, used.size(), "recipes in the book");
    }

    @Test
    void numbersFollowTheSettings() {
        Settings.reset();
        assertEquals("400,000", GuideBook.setting("power.buffer"));
        assertEquals("8K", GuideBook.setting("size:iron"));
        assertEquals("128M", GuideBook.setting("size:quantum"));
    }
}
