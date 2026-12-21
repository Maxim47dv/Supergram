package org.telegram.messenger;

import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.languageid.LanguageIdentification;
import com.google.mlkit.nl.languageid.LanguageIdentifier;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

/** Independent on-device translation. Does not call Telegram's translation API. */
public final class SupergramOfflineTranslator {
    private SupergramOfflineTranslator() {}
    public interface Callback {
        void success(String result);
        void failure(String explanation);
    }
    public static void translate(String text, String targetTag, boolean wifiOnly, Callback callback) {
        if (text == null || text.trim().isEmpty()) {
            callback.failure("Нет текста для перевода");
            return;
        }
        final String target = TranslateLanguage.fromLanguageTag(targetTag);
        if (target == null) {
            callback.failure("Язык перевода не поддерживается");
            return;
        }
        final LanguageIdentifier identifier = LanguageIdentification.getClient();
        identifier.identifyLanguage(text).addOnCompleteListener(task -> {
            identifier.close();
            if (!task.isSuccessful()) {
                callback.failure("Не удалось определить язык сообщения");
                return;
            }
            String detected = task.getResult();
            String source = detected == null ? null : TranslateLanguage.fromLanguageTag(detected);
            if (source == null || "und".equals(detected)) {
                callback.failure("Язык не распознан или не поддерживается");
                return;
            }
            if (source.equals(target)) {
                callback.success(text);
                return;
            }
            final Translator translator = Translation.getClient(new TranslatorOptions.Builder()
                    .setSourceLanguage(source).setTargetLanguage(target).build());
            DownloadConditions.Builder conditions = new DownloadConditions.Builder();
            if (wifiOnly) conditions.requireWifi();
            translator.downloadModelIfNeeded(conditions.build()).addOnCompleteListener(download -> {
                if (!download.isSuccessful()) {
                    translator.close();
                    callback.failure(wifiOnly
                            ? "Не удалось загрузить языковую модель. Подключитесь к Wi-Fi и повторите."
                            : "Не удалось загрузить языковую модель. Проверьте подключение.");
                    return;
                }
                translator.translate(text).addOnCompleteListener(result -> {
                    translator.close();
                    if (result.isSuccessful()) callback.success(result.getResult());
                    else callback.failure("Перевод не выполнен. Попробуйте ещё раз.");
                });
            });
        });
    }
}
