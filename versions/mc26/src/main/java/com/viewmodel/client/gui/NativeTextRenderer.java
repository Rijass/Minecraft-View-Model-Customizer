package com.viewmodel.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

final class NativeTextRenderer {
    private static final FontDescription.Resource UI_FONT = new FontDescription.Resource(
        Identifier.fromNamespaceAndPath("viewmodel", "ui"));
    private static final FontDescription.Resource UI_FONT_SMALL = new FontDescription.Resource(
        Identifier.fromNamespaceAndPath("viewmodel", "ui_small"));

    private final Font font = Minecraft.getInstance().font;
    private final GuiGraphicsExtractor graphics;

    NativeTextRenderer(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
    }

    void textLeft(String text, float x, float centerY, float size, int color) {
        draw(text, x, centerY, size, color, 0);
    }

    void textCenter(String text, float centerX, float centerY, float size, int color) {
        draw(text, centerX, centerY, size, color, 1);
    }

    void textRight(String text, float rightX, float centerY, float size, int color) {
        draw(text, rightX, centerY, size, color, 2);
    }

    private void draw(String text, float anchorX, float centerY, float size, int color, int alignment) {
        FontDescription.Resource selectedFont = size <= 8.5f ? UI_FONT_SMALL : UI_FONT;
        Component styled = Component.literal(text).withStyle(style -> style.withFont(selectedFont));
        float width = font.width(styled);
        float x = switch (alignment) {
            case 1 -> anchorX - width / 2;
            case 2 -> anchorX - width;
            default -> anchorX;
        };
        float y = centerY - font.lineHeight / 2f;
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(x, y);
            graphics.text(font, styled, 0, 0, color, false);
        } finally {
            graphics.pose().popMatrix();
        }
    }
}
