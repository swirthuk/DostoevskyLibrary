package com.dostoevsky.library.util;

import com.dostoevsky.library.api.ApiClient;
import javafx.scene.image.Image;

import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Обложки в интерфейсе.
 *
 * <p>Обложка — файл на сервере; клиент скачивает её один раз и держит
 * в памяти, чтобы не запрашивать заново при каждом открытии раздела.</p>
 */
public final class Covers {

    private static final Map<String, Image> CACHE = new HashMap<>();

    private Covers() {
    }

    /** Картинка обложки или null, если обложки нет. */
    public static Image load(String isbn) {
        if (isbn == null || isbn.isBlank()) {
            return null;
        }
        if (CACHE.containsKey(isbn)) {
            return CACHE.get(isbn);
        }
        Image image = download(isbn);
        CACHE.put(isbn, image);
        return image;
    }

    /** Забыть обложку книги (после загрузки или удаления). */
    public static void forget(String isbn) {
        if (isbn != null) {
            CACHE.remove(isbn);
        }
    }

    public static void clearCache() {
        CACHE.clear();
    }

    private static Image download(String isbn) {
        byte[] data = ApiClient.get().cover(isbn);
        if (data == null || data.length == 0) {
            return null;
        }
        return new Image(new ByteArrayInputStream(data), 600, 900, true, true);
    }
}
