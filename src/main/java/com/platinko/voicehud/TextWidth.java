package com.platinko.voicehud;

/**
 * Ширина (advance) символов стандартного шрифта Minecraft в пикселях интерфейса, включая 1 px зазора.
 * Для ников [A-Za-z0-9_] значения точные; для остальных символов взято 6 (приблизительно).
 */
final class TextWidth {
    private TextWidth() {}

    static int advance(char c) {
        switch (c) {
            case ' ':
                return 4;
            case 'i': case '!': case '.': case ',': case ':': case ';': case '|':
                return 2;
            case 'l': case '\'': case '`':
                return 3;
            case 't': case 'I': case '[': case ']':
                return 4;
            case 'f': case 'k': case '<': case '>': case '(': case ')': case '{': case '}': case '*': case '"':
                return 5;
            case '@': case '~':
                return 7;
            default:
                return 6;
        }
    }

    static int advance(String s) {
        int sum = 0;
        for (int i = 0; i < s.length(); i++) {
            sum += advance(s.charAt(i));
        }
        return sum;
    }
}
