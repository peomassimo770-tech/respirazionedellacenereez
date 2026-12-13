package it.cenere;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

final class CenereHud {
    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !mc.player.getMainHandItem().is(CenereMod.KATANA)) return;
        int i = CenereClient.form, x = g.guiWidth() / 2, y = g.guiHeight() - 72;
        String text = (i + 1) + "ª Forma · " + Forms.NAMES[i];
        int half = Math.max(mc.font.width(text) / 2 + 8, 66);
        g.fill(x - half, y - 5, x + half, y + 18, 0xB0141010);
        g.fill(x - half, y - 5, x + half, y - 4, 0xFFFF7A1A);
        g.drawCenteredString(mc.font, text, x, y, 0xFFFFC27A);
        for (int k = 0; k < 10; k++) {
            g.fill(x - 59 + k * 12, y + 12, x - 49 + k * 12, y + 14, k == i ? 0xFFFF7A1A : 0xFF4A4442);
        }
        float cd = mc.player.getCooldowns().getCooldownPercent(CenereMod.KATANA, 0);
        if (cd > 0) g.fill(x - half, y + 17, x - half + (int) (2 * half * (1 - cd)), y + 18, 0xFFFF3B14);
    }
}
