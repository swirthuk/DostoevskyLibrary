package com.dostoevsky.library.util;

import javafx.scene.control.Label;
import javafx.scene.control.TableView;

/** Единый вид «пустой таблицы»: вместо белого поля — поясняющий текст. */
public final class EmptyStates {

    private EmptyStates() {
    }

    public static void apply(TableView<?> table, String message) {
        Label placeholder = new Label(message);
        placeholder.getStyleClass().add("muted");
        placeholder.setWrapText(true);
        table.setPlaceholder(placeholder);
    }
}
