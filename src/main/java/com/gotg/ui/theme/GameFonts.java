package com.gotg.ui.theme;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;

/**
 * Font management system with Google Fonts
 * Cinzel for titles (colonial elegance)
 * EB Garamond for body/narration (manuscript feel)
 * Roboto for UI (clean readability)
 */
public final class GameFonts {
    private GameFonts() {}

    private static Font cinzelRegular;
    private static Font cinzelBold;
    private static Font garamondRegular;
    private static Font garamondBold;
    private static Font robotoRegular;
    private static Font robotoBold;
    private static boolean loaded = false;

    public static void loadFonts() {
        if (loaded) return;

        // Load primary bundled families first for deterministic cross-platform rendering.
        cinzelRegular = loadOrFallback("/fonts/Cinzel-Regular.ttf", 24f, new Font("Serif", Font.PLAIN, 24));
        cinzelBold = loadOrFallback("/fonts/Cinzel-Bold.ttf", 24f, new Font("Serif", Font.BOLD, 24));
        robotoRegular = loadOrFallback("/fonts/Roboto-Regular.ttf", 14f, new Font("SansSerif", Font.PLAIN, 14));
        robotoBold = loadOrFallback("/fonts/Roboto-Bold.ttf", 14f, new Font("SansSerif", Font.BOLD, 14));

        // Garamond resources are optional; if absent, use bundled Roboto for consistent UX.
        garamondRegular = loadOrFallback("/fonts/EBGaramond-Regular.ttf", 14f, robotoRegular);
        garamondBold = loadOrFallback("/fonts/EBGaramond-Bold.ttf", 14f, robotoBold);

        loaded = true;
    }

    private static Font loadOrFallback(String resourcePath, float defaultSize, Font fallback) {
        try {
            return loadFont(resourcePath, defaultSize);
        } catch (Exception e) {
            return fallback.deriveFont(defaultSize);
        }
    }

    private static Font loadFont(String resourcePath, float defaultSize) throws IOException, FontFormatException {
        try (InputStream is = GameFonts.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IOException("Font not found: " + resourcePath);
            }
            Font font = Font.createFont(Font.TRUETYPE_FONT, is);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            return font.deriveFont(defaultSize);
        }
    }

    // Title fonts (Cinzel)
    public static Font titleHuge() { return cinzelBold.deriveFont(48f); }
    public static Font titleLarge() { return cinzelBold.deriveFont(36f); }
    public static Font titleMedium() { return cinzelBold.deriveFont(24f); }
    public static Font titleSmall() { return cinzelRegular.deriveFont(18f); }

    // Body/narration fonts (EB Garamond — manuscript feel)
    public static Font bodyRegular() { return garamondRegular.deriveFont(14f); }
    public static Font bodyBold() { return garamondBold.deriveFont(14f); }
    public static Font bodyLarge() { return garamondBold.deriveFont(18f); }

    // UI fonts (Roboto)
    public static Font uiLarge() { return robotoBold.deriveFont(18f); }
    public static Font uiRegular() { return robotoRegular.deriveFont(14f); }
    public static Font uiSmall() { return robotoRegular.deriveFont(12f); }
    public static Font uiTiny() { return robotoRegular.deriveFont(10f); }

    // Piece label font (Cinzel for colonial gravitas on pieces)
    public static Font pieceLabel() { return cinzelBold.deriveFont(13f); }

    // Badge fonts (for rank symbols)
    public static Font badgeFont() { return new Font("SansSerif", Font.BOLD, 16); }

    // Monospace for coordinates
    public static Font coordinateFont() { return cinzelRegular.deriveFont(12f); }
}
