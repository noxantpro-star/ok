package com.noxantgames.catastrophes.client;

import com.noxantgames.catastrophes.WandPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Menu custom de la Cataclysm Wand : puissance (I-V) + 6 cartes de catastrophes + STOP + destruction. */
public class WandScreen extends Screen {
    private static final String[] NAME = {"METEOR", "TSUNAMI", "HURRICANE", "NUKE", "EARTHQUAKE", "MELTDOWN"};
    private static final String[] DESC = {"Impact from orbit", "Rolling mega-wave", "Spinning superstorm", "Nuclear blast", "Fissures and collapse", "Reactor core failure"};
    private static final int[] ACC = {0xFFFF8A3A, 0xFF3AA0FF, 0xFF8FB0C0, 0xFFFF4040, 0xFFC08A50, 0xFF5CFF5C};
    private static final String[] POWER = {"SMALL", "MEDIUM", "LARGE", "HUGE", "APOCALYPTIC"};
    private static final String[] ROMAN = {"I", "II", "III", "IV", "V"};
    private static final String[][] ICON = {
        {"r", ".or", "..oor", "...ooyr", "....oyyr", ".....yywr", "......wwwy", ".......wwwyo", "........yyoo", ".........oo", "", ""},
        {"........cc..", "......ccbbc.", ".....cbbbbbc", "....cbbwbbbb", "...cbbwbbbbb", "..cbbbbbbbbb", ".cbbbbbbbbbb", "cbbbbbbbbbbb", "bbbbbbbbbbbb", "bbbbbbbbbbbb", "kbbbkbbbkbbb", "kkkkkkkkkkkk"},
        {"...gggggg...", ".ggg....ggg.", "gg..gggg..gg", "g..gg..gg..g", "g.gg.cc.gg.g", "g.g.cccc.g.g", "g.g.cccc.g.g", "g.gg.cc.gg.g", "g..gg..gg..g", "gg..gggg..gg", ".ggg....ggg.", "...gggggg..."},
        {"...rrrrrr...", "..rrooooorr.", ".rroyyyyoorr", ".rooyyyyyoor", ".rrooyyyoorr", "..rrooooorr.", "....roor....", ".....oo.....", ".....oo.....", "....kooook..", "..kkkkkkkkk.", "kkkkkkkkkkkk"},
        {"", "", "ggggggg.gggg", "nnnnnn..nnnn", "nnnn.o..nnnn", "nnn.oyo.nnnn", "nnnn.o.onnnn", "nnn.oyo.nnnn", "nnnn.o..nnnn", "nnnnn.o.nnnn", "nnnnnn..nnnn", "kkkkkkkkkkkk"},
        {"....llll....", "..lllllllll.", ".llllkkkllll", ".llllkkklll.", "llllkkkkklll", "lllkkllkklll", "llkkllllkkll", ".lkllllllkl.", ".lllllllllll", "..lllllllll.", "....llll....", ""}
    };

    private static final int PW = 372, PH = 268, CW = 108, CH = 66;
    private int level = 3;
    private boolean destruction = true;

    public WandScreen() { super(Component.literal("Cataclysm Wand")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0xB0060610, 0xD0140820);
    }

    private int px() { return (width - PW) / 2; }
    private int py() { return (height - PH) / 2; }
    private int pillX(int i) { return px() + (PW - 334) / 2 + i * 68; }
    private int pillY() { return py() + 66; }
    private int cardX(int i) { return px() + 16 + (i % 3) * (CW + 8); }
    private int cardY(int i) { return py() + 98 + (i / 3) * (CH + 8); }
    private int stopX() { return px() + 16; }
    private int togX() { return px() + PW - 16 - 170; }
    private int footY() { return py() + 246; }

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    private static void box(GuiGraphics g, int x, int y, int w, int h, int fill, int border) {
        g.fill(x, y, x + w, y + h, border);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    private static int alpha(int color, int a) { return (a << 24) | (color & 0xFFFFFF); }

    private static int icolor(char c) {
        return switch (c) {
            case 'r' -> 0xFFE04030; case 'o' -> 0xFFFF8A20; case 'y' -> 0xFFFFD84A; case 'w' -> 0xFFFFFFFF;
            case 'g' -> 0xFF8FA6B0; case 'b' -> 0xFF2F86D6; case 'c' -> 0xFF8FE0FF; case 'k' -> 0xFF1C1C24;
            case 'n' -> 0xFF8A5A32; case 'l' -> 0xFF5CE05C; default -> 0;
        };
    }

    private static void icon(GuiGraphics g, String[] rows, int x, int y, int s) {
        for (int j = 0; j < 12; j++) {
            String row = j < rows.length ? rows[j] : "";
            for (int i = 0; i < 12; i++) {
                int col = icolor(i < row.length() ? row.charAt(i) : '.');
                if (col != 0) g.fill(x + i * s, y + j * s, x + i * s + s, y + j * s + s, col);
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        double time = System.nanoTime() / 1e9;
        int x = px(), y = py();
        int pulse = 40 + (int) (25 * (0.5 + 0.5 * Math.sin(time * 2)));
        for (int k = 4; k >= 1; k--) g.fill(x - k, y - k, x + PW + k, y + PH + k, alpha(0xFF7A30, pulse / (k + 1)));
        box(g, x, y, PW, PH, 0xF2101018, 0xFF4A2A5A);
        g.fill(x + 4, y + 4, x + PW - 4, y + 5, 0xFFFF8A3A);

        g.pose().pushPose();
        g.pose().scale(2f, 2f, 1f);
        String title = "CATACLYSM WAND";
        g.drawString(font, title, (int) ((x + PW / 2f - font.width(title)) / 2f), (y + 12) / 2, 0xFFFFC060, true);
        g.pose().popPose();
        String sub = "Choose a power level, then click a cataclysm";
        g.drawString(font, sub, x + (PW - font.width(sub)) / 2, y + 36, 0xFF9A9AB0, false);
        String pw = "POWER:  LEVEL " + ROMAN[level - 1] + "  -  " + POWER[level - 1];
        g.drawString(font, pw, x + (PW - font.width(pw)) / 2, y + 52, ACC[Math.min(5, level)] , true);

        for (int i = 0; i < 5; i++) {
            int bx = pillX(i), by = pillY();
            boolean sel = level == i + 1, hov = in(mx, my, bx, by, 62, 22);
            int acc = 0xFFFF8A3A;
            if (sel) for (int k = 3; k >= 1; k--) g.fill(bx - k, by - k, bx + 62 + k, by + 22 + k, alpha(acc, 30 / k));
            box(g, bx, by, 62, 22, sel ? 0xFF3A2010 : (hov ? 0xFF22222E : 0xFF16161E), sel ? acc : (hov ? 0xFF7A7A90 : 0xFF3A3A4A));
            String r = ROMAN[i];
            g.drawString(font, r, bx + (62 - font.width(r)) / 2, by + 7, sel ? 0xFFFFD060 : 0xFFB0B0C0, sel);
        }

        for (int i = 0; i < 6; i++) {
            int bx = cardX(i), by = cardY(i), acc = ACC[i];
            boolean hov = in(mx, my, bx, by, CW, CH);
            if (hov) for (int k = 4; k >= 1; k--) g.fill(bx - k, by - k, bx + CW + k, by + CH + k, alpha(acc, 44 / k));
            box(g, bx, by, CW, CH, hov ? 0xFF1E1E2C : 0xFF14141C, hov ? acc : alpha(acc, 150));
            g.fill(bx + 1, by + 1, bx + CW - 1, by + 3, alpha(acc, hov ? 255 : 170));
            icon(g, ICON[i], bx + 8, by + 17, 3);
            g.drawString(font, NAME[i], bx + 50, by + 18, hov ? 0xFFFFFFFF : acc, true);
            String d = DESC[i];
            g.pose().pushPose();
            g.pose().scale(0.75f, 0.75f, 1f);
            g.drawString(font, d, (int) ((bx + 50) / 0.75f), (int) ((by + 32) / 0.75f), 0xFF9A9AB0, false);
            g.pose().popPose();
            String lv = "LV " + ROMAN[level - 1];
            g.drawString(font, lv, bx + 50, by + 47, alpha(acc, 200), false);
        }

        boolean hs = in(mx, my, stopX(), footY(), 100, 16), ht = in(mx, my, togX(), footY(), 170, 16);
        box(g, stopX(), footY(), 100, 16, hs ? 0xFF4A1414 : 0xFF2A1010, hs ? 0xFFFF5050 : 0xFF8A2A2A);
        g.drawString(font, "STOP ALL", stopX() + (100 - font.width("STOP ALL")) / 2, footY() + 4, 0xFFFF7070, true);
        String tg = "Block damage: " + (destruction ? "ON" : "OFF");
        box(g, togX(), footY(), 170, 16, ht ? 0xFF22222E : 0xFF16161E, destruction ? 0xFF5CE05C : 0xFF8A8A9A);
        g.drawString(font, tg, togX() + (170 - font.width(tg)) / 2, footY() + 4, destruction ? 0xFF8CFF8C : 0xFFB0B0C0, false);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        for (int i = 0; i < 5; i++)
            if (in(mx, my, pillX(i), pillY(), 62, 22)) { level = i + 1; return true; }
        for (int i = 0; i < 6; i++)
            if (in(mx, my, cardX(i), cardY(i), CW, CH)) {
                ClientPlayNetworking.send(new WandPayload(0, i, level));
                onClose();
                return true;
            }
        if (in(mx, my, stopX(), footY(), 100, 16)) { ClientPlayNetworking.send(new WandPayload(1, 0, 0)); return true; }
        if (in(mx, my, togX(), footY(), 170, 16)) {
            destruction = !destruction;
            ClientPlayNetworking.send(new WandPayload(2, 0, destruction ? 1 : 0));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }
}
