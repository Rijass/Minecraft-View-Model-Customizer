package com.viewmodel.client.gui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.viewmodel.mixin.GuiGraphicsExtractorAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

/** Vector controls submitted through Blaze3D, on both OpenGL and Vulkan. */
final class GuiCanvas {
    private static final int CORNER_SEGMENTS = 8;
    private final GuiGraphicsExtractor graphics;
    private final GuiRenderState renderState;
    private final float fringe = 1f / Minecraft.getInstance().getWindow().getGuiScale();

    GuiCanvas(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
        renderState = ((GuiGraphicsExtractorAccessor) graphics).viewmodel$getRenderState();
    }

    void roundedRect(float x, float y, float width, float height, float radius, int color) {
        verticalGradient(x, y, width, height, radius, color, color);
    }

    void panel(EditorLayout.Rect rect) {
        roundedRect(rect.x() + 2, rect.y() + 4, rect.width(), rect.height(), UiTheme.PANEL_RADIUS, UiTheme.PANEL_SHADOW);
        roundedRect(rect.x(), rect.y(), rect.width(), rect.height(), UiTheme.PANEL_RADIUS, UiTheme.PANEL_BORDER);
        roundedRect(rect.x() + 1, rect.y() + 1, rect.width() - 2, rect.height() - 2,
            UiTheme.PANEL_RADIUS - 1, UiTheme.PANEL);
    }

    void verticalGradient(float x, float y, float width, float height, float radius, int top, int bottom) {
        if (width <= 0 || height <= 0) return;
        radius = Math.max(0, Math.min(radius, Math.min(width, height) / 2));
        int count = 4 * (CORNER_SEGMENTS + 1);
        float[] inner = new float[count * 2];
        float[] outer = new float[count * 2];
        for (int corner = 0; corner < 4; corner++) {
            float cx = x + (corner < 2 ? width - radius : radius);
            float cy = y + (corner == 0 || corner == 3 ? radius : height - radius);
            for (int step = 0; step <= CORNER_SEGMENTS; step++) {
                double angle = (corner - 1 + (double) step / CORNER_SEGMENTS) * Math.PI / 2;
                float cos = (float) Math.cos(angle);
                float sin = (float) Math.sin(angle);
                int index = (corner * (CORNER_SEGMENTS + 1) + step) * 2;
                inner[index] = cx + cos * radius;
                inner[index + 1] = cy + sin * radius;
                outer[index] = cx + cos * (radius + fringe);
                outer[index + 1] = cy + sin * (radius + fringe);
            }
        }
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        int left = (int) Math.floor(x - fringe);
        int upper = (int) Math.floor(y - fringe);
        ScreenRectangle bounds = new ScreenRectangle(left, upper,
            (int) Math.ceil(x + width + fringe) - left, (int) Math.ceil(y + height + fringe) - upper)
            .transformMaxBounds(pose);
        renderState.addGuiElement(new Shape(pose, inner, outer, x + width / 2, y + height / 2,
            y, height, top, bottom, bounds));
    }

    void resetIcon(float x, float y, float size, int color) {
        float scale = size / 24f;
        float previousX = x + 2 * scale;
        float previousY = y + 10 * scale;
        // The reset arrow follows the original rounded arc and arrowhead.
        for (int step = 1; step <= 32; step++) {
            double angle = Math.toRadians(-167 + step * 331.0 / 32);
            float nextX = x + (12 + 9 * (float) Math.cos(angle)) * scale;
            float nextY = y + (12 + 9 * (float) Math.sin(angle)) * scale;
            line(previousX, previousY, nextX, nextY, 2 * scale, color);
            previousX = nextX;
            previousY = nextY;
        }
        line(x + 2 * scale, y + 3 * scale, x + 2 * scale, y + 10 * scale, 2 * scale, color);
        line(x + 2 * scale, y + 10 * scale, x + 9 * scale, y + 10 * scale, 2 * scale, color);
    }

    void chevron(float x, float y, float size, boolean up, int color) {
        float direction = up ? -1 : 1;
        line(x, y - direction * size * .25f, x + size / 2, y + direction * size * .25f, 1.4f, color);
        line(x + size / 2, y + direction * size * .25f, x + size, y - direction * size * .25f, 1.4f, color);
    }

    private void line(float x0, float y0, float x1, float y1, float thickness, int color) {
        graphics.pose().pushMatrix();
        try {
            graphics.pose().translate(x0, y0).rotate((float) Math.atan2(y1 - y0, x1 - x0));
            roundedRect(-thickness / 2, -thickness / 2,
                (float) Math.hypot(x1 - x0, y1 - y0) + thickness, thickness, thickness / 2, color);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private record Shape(Matrix3x2fc pose, float[] inner, float[] outer, float centerX, float centerY,
                         float y, float height, int top, int bottom, ScreenRectangle bounds)
        implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
        @Override public ScreenRectangle scissorArea() { return null; }

        @Override
        public void buildVertices(VertexConsumer vertices) {
            for (int i = 0; i < inner.length; i += 2) {
                int next = (i + 2) % inner.length;
                // Match vanilla's counter-clockwise winding so GUI face culling keeps the shapes.
                // GUI uses quads; duplicating the last vertex makes a triangle fan.
                vertex(vertices, centerX, centerY, colorAt(centerY));
                vertex(vertices, inner[next], inner[next + 1], colorAt(inner[next + 1]));
                vertex(vertices, inner[i], inner[i + 1], colorAt(inner[i + 1]));
                vertex(vertices, inner[i], inner[i + 1], colorAt(inner[i + 1]));
                // A one-pixel transparent fringe antialiases the vector boundary.
                vertex(vertices, inner[i], inner[i + 1], colorAt(inner[i + 1]));
                vertex(vertices, inner[next], inner[next + 1], colorAt(inner[next + 1]));
                vertex(vertices, outer[next], outer[next + 1], colorAt(outer[next + 1]) & 0x00FFFFFF);
                vertex(vertices, outer[i], outer[i + 1], colorAt(outer[i + 1]) & 0x00FFFFFF);
            }
        }

        private void vertex(VertexConsumer vertices, float x, float y, int color) {
            vertices.addVertexWith2DPose(pose, x, y).setColor(color);
        }

        private int colorAt(float atY) {
            float amount = Math.clamp((atY - y) / height, 0, 1);
            int color = 0;
            for (int shift = 0; shift <= 24; shift += 8) {
                int start = top >>> shift & 255;
                int end = bottom >>> shift & 255;
                color |= Math.round(start + (end - start) * amount) << shift;
            }
            return color;
        }
    }
}
