package org.telegram.ui;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;

final class SupergramLanguages {
    static final String[] NAMES = {
        "Русский", "Английский", "Немецкий", "Французский", "Испанский", "Итальянский",
        "Португальский", "Украинский", "Польский", "Турецкий", "Китайский", "Японский",
        "Корейский", "Арабский", "Хинди"
    };
    private static final String[] CODES = {
        "ru", "en", "de", "fr", "es", "it", "pt", "uk", "pl", "tr", "zh", "ja", "ko", "ar", "hi"
    };

    private SupergramLanguages() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("supergram_extra", Context.MODE_PRIVATE);
    }

    private static String key(boolean draft) {
        return draft ? "draft_translation_language" : "translation_language";
    }

    static int index(boolean draft) {
        String saved = prefs().getString(key(draft), null);
        for (int i = 0; i < CODES.length; i++) {
            if (CODES[i].equals(saved)) return i;
        }
        return draft ? 1 : 0;
    }

    static String currentName(boolean draft) {
        return NAMES[index(draft)];
    }

    static String code(boolean draft) {
        return CODES[index(draft)];
    }

    static void select(boolean draft, int index) {
        prefs().edit().putString(key(draft), CODES[index]).apply();
    }
}
