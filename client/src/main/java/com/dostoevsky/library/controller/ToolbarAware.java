package com.dostoevsky.library.controller;

import javafx.scene.Node;

/** Экран, который умеет отдавать кнопки для шапки раздела. */
public interface ToolbarAware {

    /** Кнопки действий в правой части заголовка раздела (может быть null). */
    Node toolbar();
}
