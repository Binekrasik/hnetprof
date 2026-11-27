package dev.binekrasik.hnetprof.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;

/** Draws the player's own connection statistics in a corner of the screen. */
public final class StatsHud implements LayeredDraw.Layer {
    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui) {
            return;
        }
        HudLayout layout = HudLayout.compute(minecraft, graphics.guiWidth(), graphics.guiHeight());
        if (layout == null) {
            return;
        }

        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(layout.x(), layout.y(), 0);
        pose.scale(layout.scale(), layout.scale(), 1);
        if (layout.backgroundColor() != 0) {
            graphics.fill(0, 0, layout.width(), layout.height(), layout.backgroundColor());
        }
        for (HudLayout.Text text : layout.texts()) {
            graphics.drawString(minecraft.font, text.text(), text.x(), text.y(), text.color(), layout.shadow());
        }
        pose.popPose();
    }
}
