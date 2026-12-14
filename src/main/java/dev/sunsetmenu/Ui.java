package dev.sunsetmenu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Drawing helpers. All coordinates are physical window pixels. */
public final class Ui {
    public static final Identifier BACKGROUND = id("textures/background.png");
    private static final StyleSpriteSource FONT = new StyleSpriteSource.Font(id("ui"));
    /** True while the user has asked for the vanilla title screen. */
    public static boolean classic;

    public static Identifier id(String path) { return Identifier.of("sunsetmenu", path); }

    public static float clamp(float v) { return v < 0 ? 0 : Math.min(v, 1); }

    /** Ease-out quint: fast start, long soft landing. */
    public static float ease(float t) { float i = 1 - clamp(t); return 1 - i * i * i * i * i; }

    /** Frame-rate independent exponential smoothing. */
    public static float approach(float value, float target, float speed, float dt) {
        return target + (value - target) * (float) Math.exp(-speed * dt);
    }

    public static int color(int rgb, float alpha) { return ((int) (clamp(alpha) * 255) << 24) | (rgb & 0xFFFFFF); }

    /** Full-screen background covering any aspect ratio, with a very slow "breathing" zoom. */
    public static void background(DrawContext c, int w, int h, float alpha) {
        if (alpha <= 0.004f) return;
        float zoom = 1.025f + 0.02f * (float) Math.sin(System.currentTimeMillis() % 40000L / 40000.0 * Math.PI * 2);
        float scale = Math.max(w / 16f, h / 9f) * zoom;
        int tw = (int) Math.ceil(16 * scale), th = (int) Math.ceil(9 * scale);
        c.drawTexture(RenderPipelines.GUI_TEXTURED, BACKGROUND, (w - tw) / 2, (h - th) / 2, 0, 0,
                tw, th, tw, th, tw, th, color(0xFFFFFF, alpha));
    }

    private static float inset(int row, int height, float radius) {
        float d = Math.min(row, height - 1 - row) + 0.5f;
        if (d >= radius) return 0;
        float y = radius - d;
        return radius - (float) Math.sqrt(radius * radius - y * y);
    }

    /** Anti-aliased rounded rectangle. */
    public static void rect(DrawContext c, int x, int y, int w, int h, float radius, int argb) {
        int alpha = argb >>> 24;
        if (alpha == 0 || w <= 0 || h <= 0) return;
        radius = Math.min(radius, Math.min(w, h) / 2f);
        int corner = (int) Math.ceil(radius);
        for (int row = 0; row < corner; row++) {
            float in = inset(row, h, radius);
            int solid = (int) Math.ceil(in);
            int edge = ((int) (alpha * (solid - in)) << 24) | (argb & 0xFFFFFF);
            for (int yy : new int[]{y + row, y + h - 1 - row}) {
                c.fill(x + solid, yy, x + w - solid, yy + 1, argb);
                if (solid > 0 && edge >>> 24 > 0) {
                    c.fill(x + solid - 1, yy, x + solid, yy + 1, edge);
                    c.fill(x + w - solid, yy, x + w - solid + 1, yy + 1, edge);
                }
            }
        }
        c.fill(x, y + corner, x + w, y + h - corner, argb);
    }

    /** Texture with rounded corners, centre-cropped to the requested size. */
    public static void image(DrawContext c, Identifier tex, int x, int y, int w, int h, float radius, float aspect, float alpha) {
        if (alpha <= 0.004f || w <= 0 || h <= 0) return;
        float cover = Math.max(w / aspect, h);
        int vw = Math.max(w, Math.round(cover * aspect)), vh = Math.max(h, Math.round(cover));
        int ox = (vw - w) / 2, oy = (vh - h) / 2, tint = color(0xFFFFFF, alpha);
        int corner = (int) Math.ceil(Math.min(radius, Math.min(w, h) / 2f));
        for (int row = 0; row < h; ) {
            boolean round = row < corner || row >= h - corner;
            int in = round ? Math.round(inset(row, h, radius)) : 0;
            int rows = round ? 1 : h - 2 * corner;
            c.drawTexture(RenderPipelines.GUI_TEXTURED, tex, x + in, y + row, ox + in, oy + row,
                    w - 2 * in, rows, w - 2 * in, rows, vw, vh, tint);
            row += rows;
        }
    }

    public static void icon(DrawContext c, String name, int cx, int cy, int size, float alpha) {
        if (alpha <= 0.004f) return;
        c.drawTexture(RenderPipelines.GUI_TEXTURED, id("textures/" + name + ".png"), cx - size / 2, cy - size / 2,
                0, 0, size, size, size, size, size, size, color(0xFFFFFF, alpha));
    }

    private static Text styled(String s) { return Text.literal(s).styled(st -> st.withFont(FONT)); }

    public static String tr(String key, Object... args) { return Text.translatable("sunsetmenu." + key, args).getString(); }

    public static int width(String s, float px) {
        return (int) (MinecraftClient.getInstance().textRenderer.getWidth(styled(s)) * px / 9f);
    }

    /** Text centred horizontally on cx; px is the line height in window pixels. */
    public static void text(DrawContext c, String s, float cx, float y, float px, float alpha) {
        if (alpha < 0.02f) return;
        float k = px / 9f;
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(cx - width(s, px) / 2f, y);
        c.getMatrices().scale(k, k);
        c.drawText(MinecraftClient.getInstance().textRenderer, styled(s), 0, 0, color(0xFFFFFF, alpha), false);
        c.getMatrices().popMatrix();
    }

    private Ui() {}
}
