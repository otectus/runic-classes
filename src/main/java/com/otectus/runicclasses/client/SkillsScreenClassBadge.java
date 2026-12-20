package com.otectus.runicclasses.client;

import com.otectus.runicskills.client.screen.RunicSkillsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * Class badge shown in the top-left corner of Runic Skills' screen.
 * Loaded reflectively by {@link RCClient} ONLY when Runic Skills is installed.
 * Uses {@link ClassIconCache} so rendering does zero per-frame ItemStack or Tooltip allocations (LOW-03).
 */
public final class SkillsScreenClassBadge extends AbstractWidget {

    private static final int MAX_WIDTH = 128;

    private SkillsScreenClassBadge(int x, int y) {
        super(x, y, MAX_WIDTH, 18, Component.empty());
        this.active = false;
    }

    public static void register() {
        MinecraftForge.EVENT_BUS.addListener(SkillsScreenClassBadge::attach);
    }

    static void attach(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof RunicSkillsScreen)) return;
        event.addListener(new SkillsScreenClassBadge(6, 6));
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        ClassIconCache.BadgePresentation pres = ClassIconCache.badgeForLocalPlayer();
        graphics.renderItem(pres.icon(), getX(), getY());
        Component label = ClassText.elide(mc.font, pres.name(), getWidth() - 22);
        graphics.drawString(mc.font, label, getX() + 20, getY() + 5, pres.color(), true);
        if (getTooltip() != pres.tooltip()) {
            setTooltip(pres.tooltip());
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return false;
    }
}
