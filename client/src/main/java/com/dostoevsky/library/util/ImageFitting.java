package com.dostoevsky.library.util;

import javafx.geometry.Rectangle2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/** Вписывание обложки в слот без искажений: заполняет слот и обрезает лишнее по центру. */
public final class ImageFitting {

    private ImageFitting() {
    }

    public static ImageView fill(Image image, double width, double height) {
        double iw = image.getWidth();
        double ih = image.getHeight();
        ImageView view = new ImageView(image);
        if (iw <= 0 || ih <= 0) {
            view.setFitWidth(width);
            view.setFitHeight(height);
            return view;
        }
        double scale = Math.max(width / iw, height / ih);
        double viewWidth = width / scale;
        double viewHeight = height / scale;
        view.setViewport(new Rectangle2D(
                (iw - viewWidth) / 2,
                (ih - viewHeight) / 2,
                viewWidth,
                viewHeight));
        view.setFitWidth(width);
        view.setFitHeight(height);
        view.setPreserveRatio(false);
        view.setSmooth(true);
        return view;
    }
}
