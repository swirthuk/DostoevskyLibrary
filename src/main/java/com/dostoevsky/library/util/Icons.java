package com.dostoevsky.library.util;

import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

import java.util.Map;

/**
 * Линейные иконки интерфейса (SVG-контуры 24×24, обводка вместо символов
 * и эмодзи). Цвет задаётся при создании, размер — размером иконки.
 */
public final class Icons {

    private static final Map<String, String> PATHS = Map.ofEntries(
            Map.entry("home", "M3 10.5 L12 3 L21 10.5 M5.5 9 V20 H18.5 V9"),
            Map.entry("catalog", "M5 4 H10 V20 H5 Z M14 4 H19 V20 H14 Z"),
            Map.entry("issue", "M4 12 H14 M10 8 L14 12 L10 16 M16 4 H20 V20 H16"),
            Map.entry("return", "M20 12 H10 M14 8 L10 12 L14 16 M8 4 H4 V20 H8"),
            Map.entry("history", "M12 3 A9 9 0 1 0 21 12 M12 7 V12 L15 14 M12 3 V6 M12 3 H15"),
            Map.entry("copies", "M4 8 L12 4 L20 8 L12 12 Z M4 8 V16 L12 20 L20 16 V8 M12 12 V20"),
            Map.entry("readers", "M8 11 A3.2 3.2 0 1 0 8 4.6 A3.2 3.2 0 0 0 8 11 "
                    + "M2.5 20 C2.5 16.5 5 15 8 15 C11 15 13.5 16.5 13.5 20 "
                    + "M16 11 A3 3 0 0 0 16 5 M21.5 20 C21.5 17 19.5 15.5 17 15.5"),
            Map.entry("halls", "M4 20 V7 L10 4 V20 M10 20 H20 V10 L14 7 "
                    + "M7 10 V10.01 M7 14 V14.01 M14 12 V12.01 M17 12 V12.01 M14 16 V16.01 M17 16 V16.01"),
            Map.entry("search", "M11 4 A7 7 0 1 0 11 18 A7 7 0 0 0 11 4 M16 16 L21 21"),
            Map.entry("bell", "M6 16 V10 A6 6 0 0 1 18 10 V16 L20 18 H4 Z M10 21 A2 2 0 0 0 14 21"),
            Map.entry("user", "M12 12 A4 4 0 1 0 12 4 A4 4 0 0 0 12 12 M4 21 C4 17 7.5 15 12 15 "
                    + "C16.5 15 20 17 20 21"),
            Map.entry("refresh", "M20 12 A8 8 0 1 1 18 6.5 M20 4 V9 H15"),
            Map.entry("plus", "M12 5 V19 M5 12 H19"),
            Map.entry("logout", "M10 4 H5 V20 H10 M14 8 L18 12 L14 16 M7 12 H18"),
            Map.entry("book", "M4 5 H9 A3 3 0 0 1 12 8 V20 M12 8 A3 3 0 0 1 15 5 H20 V20 H15 "
                    + "A3 3 0 0 0 12 23"),
            Map.entry("chevron", "M9 6 L15 12 L9 18"),
            Map.entry("check", "M4 12 L9 17 L20 6"),
            Map.entry("alert", "M12 4 L21 20 H3 Z M12 10 V14 M12 17 V17.01"),
            Map.entry("close", "M6 6 L18 18 M18 6 L6 18")
    );

    private Icons() {
    }

    public static SVGPath create(String name, double size, String color) {
        String path = PATHS.get(name);
        if (path == null) {
            path = PATHS.get("book");
        }
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        double scale = size / 24.0;
        icon.setScaleX(scale);
        icon.setScaleY(scale);
        icon.setFill(null);
        icon.setStroke(javafx.scene.paint.Color.web(color));
        icon.setStrokeWidth(1.7);
        icon.setStrokeLineCap(StrokeLineCap.ROUND);
        icon.setStrokeLineJoin(StrokeLineJoin.ROUND);
        return icon;
    }
}
