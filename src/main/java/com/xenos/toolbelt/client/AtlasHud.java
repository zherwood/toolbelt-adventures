package com.xenos.toolbelt.client;

import com.xenos.toolbelt.atlas.AtlasCategory;
import com.xenos.toolbelt.net.AtlasPayload;
import com.xenos.toolbelt.net.ClientAtlas;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * The atlas: a small parchment map at the top of the screen. Deliberately abstract: no terrain, no mobs,
 * just the places you have found, as little ink symbols, with north at the top and an arrow for where
 * you are facing. It is drawn with plain rectangles, so it needs no texture files.
 */
public final class AtlasHud {
    private static final int SIZE = 80;
    private static final int TOP = 4;
    /** Blocks from the player to the edge of the map. */
    private static final double RANGE = 256.0;

    private static final int EDGE = 0xFF4B3319;
    private static final int RIM = 0xFF8B6B3D;
    private static final int PAPER = 0xFFD8C190;
    private static final int STAIN = 0x18805030;
    private static final int GRID = 0x30705028;
    private static final int INK = 0xFF2E2210;
    private static final int YOU = 0xFFB22222;
    /** Sea: a faded blue wash, with every other row a little darker, like engraving. */
    private static final int SEA_A = 0x72467AAA;
    private static final int SEA_B = 0x8A3B6B9A;
    /** The coastline: land cells touching sea. */
    private static final int COAST = 0xFF3D2E18;

    /** 5x5 symbols, one per category. */
    private static final String[][] GLYPHS = {
            {"..#..", ".###.", "#####", "#####", "##.##"},   // village: a house
            {"#.#.#", "#####", ".###.", ".###.", ".###."},   // outpost: a tower
            {"#####", "#.#.#", "#####", "#.#.#", "#####"},   // mansion: a big house
            {".....", ".#.#.", "#.#.#", ".....", "#####"},   // sea: waves
            {"..#..", "..#..", ".###.", ".###.", "#####"},   // temple: a pyramid
            {"#.#.#", "#####", ".###.", ".###.", "#####"},   // fort: a castle
            {"..#..", ".###.", "#####", ".###.", "..#.."},   // deep: a diamond
            {"..#..", "..#..", "#####", "..#..", "..#.."},   // other: a cross
    };
    private static final int[] COLOURS = {
            0xFF2F5D1E, 0xFF8B2E2E, 0xFF7A1F5C, 0xFF1F4F8B, 0xFF8B6A1F, 0xFF3A3A3A, 0xFF1F6B6B, INK};

    /** Pixels of map inside the border, and what each one is (0 nothing, 1 sea, 2 coast). Redrawn only when it changes. */
    private static final int INNER = SIZE - 6;
    private static final byte[] CELLS = new byte[INNER * INNER];
    private static int cachedBlockX = Integer.MIN_VALUE;
    private static int cachedBlockZ;
    private static int cachedVersion = -1;

    private AtlasHud() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !ClientAtlas.enabled() || mc.getDebugOverlay().showDebugScreen()) return;
        // The marks belong to the dimension the server last said; hide until it catches up after a dimension change.
        if (ClientAtlas.dimension() == null || !ClientAtlas.dimension().equals(player.level().dimension().location())) return;

        int x = (g.guiWidth() - SIZE) / 2;
        int y = TOP;
        paper(g, x, y);

        int cx = x + SIZE / 2;
        int cy = y + SIZE / 2;
        double scale = (SIZE / 2.0 - 5) / RANGE;
        terrain(g, x + 3, y + 3, cx, cy, player.getX(), player.getZ(), scale);

        AtlasPayload.Mark nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (AtlasPayload.Mark m : ClientAtlas.marks()) {
            double dx = m.x() + 0.5 - player.getX();
            double dz = m.z() + 0.5 - player.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = m;
            }
            int px = cx + (int) Math.round(dx * scale);
            int py = cy + (int) Math.round(dz * scale);
            if (Math.abs(px - cx) <= SIZE / 2 - 5 && Math.abs(py - cy) <= SIZE / 2 - 5) glyph(g, px, py, m.category());
        }

        // You, and the way you are facing (north is up, so east is right and south is down).
        double yaw = Math.toRadians(player.getYRot());
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        for (int i = 1; i <= 5; i++) {
            g.fill(cx + (int) Math.round(fx * i), cy + (int) Math.round(fz * i), cx + (int) Math.round(fx * i) + 1, cy + (int) Math.round(fz * i) + 1, YOU);
        }
        g.fill(cx - 1, cy - 1, cx + 1, cy + 1, YOU);

        g.drawString(mc.font, "N", cx - 2, y + 3, INK, false);

        if (nearest != null) {
            Component label = Component.translatable("atlas.xenostoolbelt.nearest",
                    Component.translatable(AtlasCategory.byIndex(nearest.category()).langKey()), (int) nearestDist);
            g.drawCenteredString(mc.font, label, cx, y + SIZE + 3, 0xFFFFFFFF);
        }
    }

    /** The parchment: dark edge with cut corners, a lighter rim, paper, faint stains and a quarter grid. */
    private static void paper(GuiGraphics g, int x, int y) {
        g.fill(x + 1, y, x + SIZE - 1, y + SIZE, EDGE);
        g.fill(x, y + 1, x + SIZE, y + SIZE - 1, EDGE);
        g.fill(x + 2, y + 1, x + SIZE - 2, y + SIZE - 1, RIM);
        g.fill(x + 1, y + 2, x + SIZE - 1, y + SIZE - 2, RIM);
        g.fill(x + 3, y + 3, x + SIZE - 3, y + SIZE - 3, PAPER);
        // A few fixed stains so it reads as old paper rather than a flat colour.
        g.fill(x + 8, y + 12, x + 26, y + 24, STAIN);
        g.fill(x + SIZE - 30, y + SIZE - 26, x + SIZE - 10, y + SIZE - 12, STAIN);
        g.fill(x + SIZE - 22, y + 10, x + SIZE - 12, y + 18, STAIN);
        for (int i = 1; i < 4; i++) {
            int o = i * SIZE / 4;
            g.fill(x + 3, y + o, x + SIZE - 3, y + o + 1, GRID);
            g.fill(x + o, y + 3, x + o + 1, y + SIZE - 3, GRID);
        }
    }

    /**
     * Sea and coastlines for the land you have explored, drawn over the paper. Unexplored places stay blank,
     * so the map fills in as you travel, like a treasure map.
     */
    private static void terrain(GuiGraphics g, int left, int top, int cx, int cy, double playerX, double playerZ, double scale) {
        int bx = (int) Math.floor(playerX);
        int bz = (int) Math.floor(playerZ);
        if (bx != cachedBlockX || bz != cachedBlockZ || ClientAtlas.version() != cachedVersion) {
            cachedBlockX = bx;
            cachedBlockZ = bz;
            cachedVersion = ClientAtlas.version();
            classify(left, top, cx, cy, playerX, playerZ, scale);
        }
        for (int j = 0; j < INNER; j++) {
            int sea = (j & 1) == 0 ? SEA_A : SEA_B;
            int i = 0;
            while (i < INNER) {
                byte kind = CELLS[j * INNER + i];
                int start = i;
                while (i < INNER && CELLS[j * INNER + i] == kind) i++;
                if (kind == 1) g.fill(left + start, top + j, left + i, top + j + 1, sea);
                else if (kind == 2) g.fill(left + start, top + j, left + i, top + j + 1, COAST);
            }
        }
    }

    /** Looks up what is under each map pixel; a land pixel next to a sea pixel is coast. */
    private static void classify(int left, int top, int cx, int cy, double playerX, double playerZ, double scale) {
        byte[] known = new byte[INNER * INNER]; // 0 unexplored, 1 land, 2 sea
        for (int j = 0; j < INNER; j++) {
            for (int i = 0; i < INNER; i++) {
                int wx = (int) Math.floor(playerX + (left + i + 0.5 - cx) / scale);
                int wz = (int) Math.floor(playerZ + (top + j + 0.5 - cy) / scale);
                known[j * INNER + i] = (byte) ClientAtlas.terrainAt(wx, wz);
            }
        }
        for (int j = 0; j < INNER; j++) {
            for (int i = 0; i < INNER; i++) {
                byte k = known[j * INNER + i];
                byte out = 0;
                if (k == 2) {
                    out = 1;
                } else if (k == 1 && (seaAt(known, i - 1, j) || seaAt(known, i + 1, j) || seaAt(known, i, j - 1) || seaAt(known, i, j + 1))) {
                    out = 2;
                }
                CELLS[j * INNER + i] = out;
            }
        }
    }

    private static boolean seaAt(byte[] known, int i, int j) {
        return i >= 0 && j >= 0 && i < INNER && j < INNER && known[j * INNER + i] == 2;
    }

    private static void glyph(GuiGraphics g, int cx, int cy, int category) {
        String[] rows = GLYPHS[Math.max(0, Math.min(category, GLYPHS.length - 1))];
        int colour = COLOURS[Math.max(0, Math.min(category, COLOURS.length - 1))];
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                if (rows[r].charAt(c) == '#') g.fill(cx - 2 + c, cy - 2 + r, cx - 1 + c, cy - 1 + r, colour);
            }
        }
    }
}
