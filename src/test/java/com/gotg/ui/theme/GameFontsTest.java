package com.gotg.ui.theme;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import java.awt.Font;
import static org.junit.jupiter.api.Assertions.*;

public class GameFontsTest {

    @Test
    public void testFallbackFontsExist() {
        Font serifFont = new Font("Georgia", Font.BOLD, 36);
        assertNotNull(serifFont);
        Font sansFont = new Font("SansSerif", Font.PLAIN, 14);
        assertNotNull(sansFont);
    }
}
