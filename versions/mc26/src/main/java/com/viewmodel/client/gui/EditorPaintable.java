package com.viewmodel.client.gui;

interface EditorPaintable {
    void paint(GuiCanvas canvas);

    default void paintText(NativeTextRenderer text) {}
}
