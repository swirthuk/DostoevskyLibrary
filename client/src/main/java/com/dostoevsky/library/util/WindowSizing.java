package com.dostoevsky.library.util;

import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * Размер и положение окон: рабочая область 70% ширины и 60% высоты экрана,
 * по центру. Для модальных окон — просто центрирование.
 */
public final class WindowSizing {

    private static final double WIDTH_FRACTION = 0.70;
    private static final double HEIGHT_FRACTION = 0.60;
    private static final double MIN_WIDTH = 900;
    private static final double MIN_HEIGHT = 480;

    private WindowSizing() {
    }

    /** Основное окно: 70% ширины, 60% высоты экрана, по центру. */
    public static void applyMainSize(Stage stage) {
        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        double width = Math.max(MIN_WIDTH, bounds.getWidth() * WIDTH_FRACTION);
        double height = Math.max(MIN_HEIGHT, bounds.getHeight() * HEIGHT_FRACTION);

        // Не даём сжать окно ниже минимального размера интерфейса:
        // иначе нижний блок профиля уезжает за границу окна.
        stage.setMinWidth(MIN_WIDTH);
        stage.setMinHeight(MIN_HEIGHT);
        stage.setWidth(width);
        stage.setHeight(height);
        stage.setX(bounds.getMinX() + (bounds.getWidth() - width) / 2);
        stage.setY(bounds.getMinY() + (bounds.getHeight() - height) / 2);
    }

    /** Ставит окно по центру экрана, не меняя размер. */
    public static void center(Stage stage) {
        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        double width = stage.getWidth() > 0 ? stage.getWidth() : 640;
        double height = stage.getHeight() > 0 ? stage.getHeight() : 480;
        stage.setX(bounds.getMinX() + (bounds.getWidth() - width) / 2);
        stage.setY(bounds.getMinY() + (bounds.getHeight() - height) / 2);
    }
}
