package com.dostoevsky.library.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Преобразование объектов в JSON и обратно.
 *
 * <p>Настройка одинаковая на клиенте и на сервере: даты передаются в формате
 * ISO ({@code 2026-12-08}), поэтому обе стороны понимают их без дополнительных
 * соглашений. Отдельный адаптер нужен потому, что модель использует
 * {@link java.sql.Date}, а стандартный Gson пишет такие даты в локализованном
 * виде.</p>
 */
public final class Json {

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(Date.class, new DateWriter())
            .registerTypeAdapter(Date.class, new DateReader())
            .create();

    private Json() {
    }

    public static String write(Object value) {
        return GSON.toJson(value);
    }

    public static <T> T read(String json, Class<T> type) {
        return GSON.fromJson(json, type);
    }

    /** Читает JSON-массив в список объектов указанного класса. */
    public static <T> List<T> readList(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        Type listType = TypeToken.getParameterized(List.class, type).getType();
        List<T> result = GSON.fromJson(json, listType);
        return result == null ? List.of() : result;
    }

    private static final class DateWriter implements JsonSerializer<Date> {
        @Override
        public JsonElement serialize(Date value, Type type, JsonSerializationContext context) {
            return value == null
                    ? JsonNull.INSTANCE
                    : new JsonPrimitive(value.toLocalDate().toString());
        }
    }

    private static final class DateReader implements JsonDeserializer<Date> {
        @Override
        public Date deserialize(JsonElement json, Type type, JsonDeserializationContext context)
                throws JsonSyntaxException {
            if (json == null || json.isJsonNull()) {
                return null;
            }
            try {
                return Date.valueOf(LocalDate.parse(json.getAsString()));
            } catch (DateTimeParseException e) {
                throw new JsonSyntaxException("Ожидалась дата в формате ГГГГ-ММ-ДД", e);
            }
        }
    }
}
