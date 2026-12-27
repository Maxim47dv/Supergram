package org.telegram.messenger;

import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.languageid.LanguageIdentification;
import com.google.mlkit.nl.languageid.LanguageIdentifier;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import org.telegram.messenger.SupergramTranslationSession.Request;

/** Independent on-device translation. Does not call Telegram's translation API. */
public final class SupergramOfflineTranslator {
    private SupergramOfflineTranslator() {}
    public interface Callback {
        void success(String result);
        void failure(String explanation);
    }
    private static void fail(Request<Callback> request, String error) {
        Callback callback = request.take();
        if (callback != null) callback.failure(error);
    }
    private static void done(Request<Callback> request, String result) {
        Callback callback = request.take();
        if (callback != null) callback.success(result);
    }
    public static void translate(String text, String targetTag, boolean wifiOnly, Request<Callback> request) {
        if (!request.active()) return;
        if (text == null || text.trim().isEmpty()) {
            fail(request, "Нет текста для перевода");
            return;
        }
        final String target = targetTag == null ? null : TranslateLanguage.fromLanguageTag(targetTag);
        if (target == null) {
            fail(request, "Язык перевода не поддерживается");
            return;
        }
        try {
            final LanguageIdentifier identifier = LanguageIdentification.getClient();
            try {
                identifier.identifyLanguage(text).addOnCompleteListener(task -> {
                    identifier.close();
                    if (!request.active()) return;
                    if (!task.isSuccessful()) {
                        fail(request, "Не удалось определить язык сообщения");
                        return;
                    }
                    String detected = task.getResult();
                    String source = detected == null ? null : TranslateLanguage.fromLanguageTag(detected);
                    if (source == null || "und".equals(detected)) {
                        fail(request, "Язык не распознан или не поддерживается");
                    } else if (source.equals(target)) {
                        done(request, text);
                    } else {
                        translateIdentified(text, source, target, wifiOnly, request);
                    }
                });
            } catch (RuntimeException error) {
                identifier.close();
                throw error;
            }
        } catch (RuntimeException error) {
            fail(request, "Не удалось запустить определение языка");
        }
    }

    private static void translateIdentified(String text, String source, String target, boolean wifiOnly, Request<Callback> request) {
        if (!request.active()) return;
        try {
            final Translator translator = Translation.getClient(new TranslatorOptions.Builder()
                    .setSourceLanguage(source).setTargetLanguage(target).build());
            try {
                DownloadConditions.Builder conditions = new DownloadConditions.Builder();
                if (wifiOnly) conditions.requireWifi();
                translator.downloadModelIfNeeded(conditions.build()).addOnCompleteListener(download -> {
                    if (!request.active()) {
                        translator.close();
                        return;
                    }
                    if (!download.isSuccessful()) {
                        translator.close();
                        fail(request, wifiOnly
                                ? "Не удалось загрузить языковую модель. Подключитесь к Wi-Fi и повторите."
                                : "Не удалось загрузить языковую модель. Проверьте подключение.");
                        return;
                    }
                    try {
                        translator.translate(text).addOnCompleteListener(result -> {
                            translator.close();
                            if (result.isSuccessful() && result.getResult() != null) done(request, result.getResult());
                            else fail(request, "Перевод не выполнен. Попробуйте ещё раз.");
                        });
                    } catch (RuntimeException error) {
                        translator.close();
                        fail(request, "Перевод не выполнен. Попробуйте ещё раз.");
                    }
                });
            } catch (RuntimeException error) {
                translator.close();
                throw error;
            }
        } catch (RuntimeException error) {
            fail(request, "Не удалось подготовить переводчик. Попробуйте ещё раз.");
        }
    }
}
