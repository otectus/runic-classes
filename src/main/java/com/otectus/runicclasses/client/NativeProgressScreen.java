package com.otectus.runicclasses.client;

import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.host.NativeProgress;
import com.otectus.runicclasses.host.ProgressionHost;
import com.otectus.runicclasses.network.C2SClassAction;
import com.otectus.runicclasses.network.RCNetwork;
import com.otectus.runicclasses.state.ClassState;
import com.otectus.runicclasses.state.RCCapabilities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Standalone Forge progression screen opened via {@code /runicclasses progress} when Runic Skills is absent (1B).
 * Displays earned and effective rank, allows whole-XP-level promotion, toggles unlocked class Perks,
 * and equips/unequips Mark (Lv 13), Seal (Lv 21), and Crown (Lv 29) Powers with server authority.
 */
public final class NativeProgressScreen extends Screen {

    private ProgressionHost.ProgressView view;

    public NativeProgressScreen(ProgressionHost.ProgressView view) {
        super(Component.translatable("screen.runicclasses.progress.title"));
        this.view = view;
    }

    public void updateView(ProgressionHost.ProgressView next) {
        this.view = next;
        rebuildWidgets();
    }

    @Override
    protected void init() {
        clearWidgets();
        int panelW = Math.min(440, this.width - 24);
        int panelH = Math.min(276, this.height - 24);
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        ClassState state = RCCapabilities.get(Minecraft.getInstance().player);
        ClassDefinition def = state != null && state.hasAppliedClass()
                ? ClassDataManager.client().byId(ResourceLocation.tryParse(state.appliedClass))
                : null;

        if (def != null && !def.isClassless()) {
            boolean canPromote = view.effectiveRank() < view.maxRank() && view.promotionCostLevels() > 0;
            Component promoteLabel = canPromote
                    ? Component.translatable("screen.runicclasses.progress.promote", view.promotionCostLevels())
                    : Component.translatable("screen.runicclasses.progress.max_rank");
            Button promoteBtn = addRenderableWidget(Button.builder(promoteLabel, b ->
                            RCNetwork.CHANNEL.sendToServer(new C2SClassAction(C2SClassAction.Action.PROMOTE_RANK, "", 0L, 0)))
                    .bounds(left + panelW - 140, top + 24, 130, 20)
                    .build());
            promoteBtn.active = canPromote;

            // 6 perk toggles (left column)
            int y = top + 64;
            for (ClassDefinition.PerkBinding binding : def.perks()) {
                String path = binding.path();
                boolean unlocked = view.unlockedPerks().contains(path);
                boolean enabled = view.enabledPerks().contains(path);
                Component stateTag = !unlocked
                        ? Component.literal("Lv " + binding.level())
                        : Component.translatable(enabled ? "options.on" : "options.off");
                Button btn = addRenderableWidget(Button.builder(stateTag, b ->
                                RCNetwork.CHANNEL.sendToServer(new C2SClassAction(C2SClassAction.Action.TOGGLE_PERK, path, 0L, 0)))
                        .bounds(left + 166, y, 44, 18)
                        .build());
                btn.active = unlocked;
                y += 24;
            }

            // 3 power equip toggles (right column)
            if (def.powers() != null) {
                List<ResourceLocation> powers = def.powers().all();
                int[] gates = {NativeProgress.MARK_RANK, NativeProgress.SEAL_RANK, NativeProgress.CROWN_RANK};
                int py = top + 64;
                for (int i = 0; i < powers.size() && i < 3; i++) {
                    String path = powers.get(i).getPath();
                    String status = view.powerStates().getOrDefault(path, "locked");
                    boolean equipped = view.equippedPowers().contains(path);
                    boolean eligible = "eligible".equals(status) || equipped;
                    Component label = equipped
                            ? Component.translatable("screen.runicclasses.progress.unequip")
                            : (eligible
                            ? Component.translatable("screen.runicclasses.progress.equip")
                            : Component.literal("Lv " + gates[i]));
                    Button btn = addRenderableWidget(Button.builder(label, b ->
                                    RCNetwork.CHANNEL.sendToServer(new C2SClassAction(C2SClassAction.Action.TOGGLE_POWER, path, 0L, 0)))
                            .bounds(left + panelW - 64, py, 54, 18)
                            .build());
                    btn.active = eligible;
                    py += 44;
                }
            }
        }

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(left + panelW / 2 - 50, top + panelH - 26, 100, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int panelW = Math.min(440, this.width - 24);
        int panelH = Math.min(276, this.height - 24);
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        g.fill(left - 1, top - 1, left + panelW + 1, top + panelH + 1, 0xFF4A4035);
        g.fill(left, top, left + panelW, top + panelH, 0xF019171D);
        g.drawCenteredString(font, title, this.width / 2, top + 8, 0xFFF2D27A);

        ClassState state = RCCapabilities.get(Minecraft.getInstance().player);
        ClassDefinition def = state != null && state.hasAppliedClass()
                ? ClassDataManager.client().byId(ResourceLocation.tryParse(state.appliedClass))
                : null;

        if (def == null || def.isClassless()) {
            g.drawCenteredString(font, Component.translatable("screen.runicclasses.progress.no_class"),
                    this.width / 2, top + 80, 0xFFB8AC94);
            super.render(g, mouseX, mouseY, partialTick);
            return;
        }

        g.renderItem(ClassIconCache.iconFor(def), left + 12, top + 24);
        g.drawString(font, ClassText.className(def.path()), left + 32, top + 24, 0xFF000000 | def.color(), true);
        g.drawString(font, Component.translatable("screen.runicclasses.progress.ranks",
                        view.earnedRank(), view.effectiveRank(), view.maxRank(), view.discountBankHundredths()),
                left + 32, top + 36, 0xFFEAE2D0, false);

        g.drawString(font, Component.translatable("screen.runicclasses.progress.perks_heading"), left + 12, top + 52, 0xFFF2D27A, false);
        int y = top + 68;
        for (ClassDefinition.PerkBinding binding : def.perks()) {
            boolean unlocked = view.unlockedPerks().contains(binding.path());
            int color = unlocked ? 0xFFEAE2D0 : 0xFF7A736A;
            g.drawString(font, ClassText.elide(font, ClassText.perkName(binding.path()), 148), left + 12, y, color, false);
            y += 24;
        }

        int pLeft = left + 224;
        g.drawString(font, Component.translatable("screen.runicclasses.progress.powers_heading"), pLeft, top + 52, 0xFFF2D27A, false);
        if (def.powers() != null) {
            int py = top + 66;
            String[] tiers = {"Mark (Lv 13)", "Seal (Lv 21)", "Crown (Lv 29)"};
            List<ResourceLocation> powers = def.powers().all();
            for (int i = 0; i < powers.size() && i < 3; i++) {
                String path = powers.get(i).getPath();
                boolean eq = view.equippedPowers().contains(path);
                long cdTicks = view.cooldownRemainingTicks().getOrDefault(path, 0L);
                g.drawString(font, ClassText.elide(font, ClassText.powerName(path), panelW - 296),
                        pLeft, py, eq ? 0xFFF2D27A : 0xFFEAE2D0, false);
                String sub = tiers[i] + (cdTicks > 0 ? " · CD " + ((cdTicks + 19) / 20) + "s" : "");
                g.drawString(font, sub, pLeft, py + 12, 0xFFB8AC94, false);
                py += 44;
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
