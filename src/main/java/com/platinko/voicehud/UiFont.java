package com.platinko.voicehud;

import net.kyori.adventure.key.Key;

/**
 * Шрифт voicehud:ui из ресурпака (assets/voicehud/font/ui.json):
 *  - U+E000+k: сдвиг на +2^k px, U+E100+k: сдвиг на -2^k px (k = 0..9);
 *  - U+E200+k: серая плашка шириной 2^k px (k = 0..7), её advance = ширина + 1;
 *  - U+E300: значок микрофона (5 px, advance 6).
 */
final class UiFont {
    static final Key FONT = Key.key("voicehud", "ui");
    static final char MIC = '';
    static final int MIC_ADVANCE = 6;

    private UiFont() {}

    static String shift(int px) {
        boolean negative = px < 0;
        int rest = Math.abs(px);
        StringBuilder sb = new StringBuilder();
        for (int k = 9; k >= 0; k--) {
            int w = 1 << k;
            while (rest >= w) {
                sb.append((char) ((negative ? 0xE100 : 0xE000) + k));
                rest -= w;
            }
        }
        return sb.toString();
    }

    /** Плашка ровно width px: куски 128..1 px, после каждого шаг -1 (у bitmap-глифа advance = ширина + 1). */
    static String plate(int width) {
        StringBuilder sb = new StringBuilder();
        int rest = Math.max(0, width);
        for (int k = 7; k >= 0; k--) {
            int w = 1 << k;
            while (rest >= w) {
                sb.append((char) (0xE200 + k)).append((char) 0xE100);
                rest -= w;
            }
        }
        return sb.toString();
    }
}
