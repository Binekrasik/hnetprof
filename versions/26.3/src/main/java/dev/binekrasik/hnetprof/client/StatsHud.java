package dev.binekrasik.hnetprof.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.neoforged.neoforge.client.gui.GuiLayer;

/** Draws the player's own connection statistics in a corner of the screen. */
public final class StatsHud implements GuiLayer {
    @Override
    public void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.hud.isHidden()) {
            return;
        }
        HudLayout layout = HudLayout.compute(minecraft, graphics.guiWidth(), graphics.guiHeight());
        if (layout == null) {
            return;
        }

        graphics.pose().pushMatrix();
        graphics.pose().translate(layout.x(), layout.y());
        graphics.pose().scale(layout.scale(), layout.scale());
        if (layout.backgroundColor() != 0) {
            graphics.fill(0, 0, layout.width(), layout.height(), layout.backgroundColor());
        }
        for (HudLayout.Text text : layout.texts()) {
            graphics.text(minecraft.font, text.text(), text.x(), text.y(), text.color(), layout.shadow());
        }
        graphics.pose().popMatrix();
    }
}
