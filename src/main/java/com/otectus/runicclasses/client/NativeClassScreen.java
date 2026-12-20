package com.otectus.runicclasses.client;

import com.otectus.runicclasses.data.ClassDataManager;
import com.otectus.runicclasses.data.ClassDefinition;
import com.otectus.runicclasses.data.ClassIds;
import com.otectus.runicclasses.data.ClassKit;
import com.otectus.runicclasses.network.C2SClassAction;
import com.otectus.runicclasses.network.RCNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Standalone Forge class selection screen used ONLY when Origins is absent (1B).
 * Displays all 14 choices in canonical order with bespoke emblem icons, live summaries,
 * keyboard navigation, scroll support, cancel (no-op), and server-validated confirmation.
 */
public final class NativeClassScreen extends Screen {

    private static final int LIST_WIDTH = 136;
    private static final int ROW_HEIGHT = 20;

    private final long nonce;
    private final long epoch;
    private final int dataRevision;
    private final int modeOrdinal;
    private final List<String> slugs = new ArrayList<>();

    private int selectedIndex = 0;
    private int listScroll = 0;
    private int detailScroll = 0;
    private Button confirmButton;

    public NativeClassScreen(long nonce, long epoch, int dataRevision, int modeOrdinal) {
        super(Component.translatable("layer.runicclasses.class.choose"));
        this.nonce = nonce;
        this.epoch = epoch;
        this.dataRevision = dataRevision;
        this.modeOrdinal = modeOrdinal;
        slugs.addAll(ClassKit.CLASSES);
        slugs.add("classless");
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(460, this.width - 24);
        int panelHeight = Math.min(260, this.height - 32);
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;
        int btnY = top + panelHeight - 24;

        confirmButton = addRenderableWidget(Button.builder(Component.translatable("screen.runicclasses.native.confirm"), b -> confirmSelection())
                .bounds(left + panelWidth - 110, btnY, 102, 20)
                .build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(left + panelWidth - 200, btnY, 82, 20)
                .build());
    }

    private void confirmSelection() {
        if (selectedIndex < 0 || selectedIndex >= slugs.size()) return;
        String slug = slugs.get(selectedIndex);
        RCNetwork.CHANNEL.sendToServer(new C2SClassAction(
                C2SClassAction.Action.CONFIRM_CLASS,
                ClassIds.id(slug).toString(),
                nonce,
                dataRevision));
        onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_UP) {
            select(selectedIndex - 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN) {
            select(selectedIndex + 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            confirmSelection();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void select(int index) {
        if (slugs.isEmpty()) return;
        selectedIndex = Math.max(0, Math.min(slugs.size() - 1, index));
        detailScroll = 0;
        int visibleRows = visibleRows();
        if (selectedIndex < listScroll) listScroll = selectedIndex;
        if (selectedIndex >= listScroll + visibleRows) listScroll = selectedIndex - visibleRows + 1;
    }

    private int visibleRows() {
        int panelHeight = Math.min(260, this.height - 32);
        return Math.max(1, (panelHeight - 54) / ROW_HEIGHT);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int panelWidth = Math.min(460, this.width - 24);
        int panelHeight = Math.min(260, this.height - 32);
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;
        int listTop = top + 24;
        int listBottom = top + panelHeight - 30;
        if (mouseX >= left + 8 && mouseX <= left + 8 + LIST_WIDTH && mouseY >= listTop && mouseY <= listBottom) {
            int row = (int) ((mouseY - listTop) / ROW_HEIGHT) + listScroll;
            if (row >= 0 && row < slugs.size()) {
                select(row);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int panelWidth = Math.min(460, this.width - 24);
        int left = (this.width - panelWidth) / 2;
        int step = delta > 0 ? -1 : 1;
        if (mouseX <= left + 12 + LIST_WIDTH) {
            int maxScroll = Math.max(0, slugs.size() - visibleRows());
            listScroll = Math.max(0, Math.min(maxScroll, listScroll + step));
        } else {
            detailScroll = Math.max(0, detailScroll + step * 12);
        }
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int panelWidth = Math.min(460, this.width - 24);
        int panelHeight = Math.min(260, this.height - 32);
        int left = (this.width - panelWidth) / 2;
        int top = (this.height - panelHeight) / 2;

        // Stoneborn-aligned dark medieval panel frame
        graphics.fill(left - 1, top - 1, left + panelWidth + 1, top + panelHeight + 1, 0xFF4A4035);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, 0xF019171D);
        graphics.drawCenteredString(font, title, this.width / 2, top + 8, 0xFFF2D27A);

        // Class list
        int listTop = top + 24;
        int visible = visibleRows();
        for (int i = 0; i < visible && (listScroll + i) < slugs.size(); i++) {
            int idx = listScroll + i;
            String slug = slugs.get(idx);
            ClassDefinition def = ClassDataManager.client().byId(ClassIds.id(slug));
            int rowY = listTop + i * ROW_HEIGHT;
            boolean sel = idx == selectedIndex;
            boolean hov = mouseX >= left + 8 && mouseX <= left + 8 + LIST_WIDTH && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            int bg = sel ? 0xFF342C24 : (hov ? 0xFF262229 : 0xFF1F1C22);
            graphics.fill(left + 8, rowY, left + 8 + LIST_WIDTH, rowY + ROW_HEIGHT - 2, bg);
            if (sel) graphics.fill(left + 8, rowY, left + 10, rowY + ROW_HEIGHT - 2, 0xFFF2D27A);
            graphics.renderItem(ClassIconCache.iconFor(def), left + 12, rowY + 1);
            int color = def == null ? 0xFFEAE2D0 : (0xFF000000 | def.color());
            graphics.drawString(font, ClassText.elide(font, ClassText.className(slug), LIST_WIDTH - 26),
                    left + 32, rowY + 5, color, true);
        }

        // Right detail pane
        int detailLeft = left + LIST_WIDTH + 18;
        int detailWidth = panelWidth - LIST_WIDTH - 26;
        int detailTop = top + 24;
        int detailBottom = top + panelHeight - 30;
        graphics.fill(detailLeft - 4, detailTop, detailLeft + detailWidth, detailBottom, 0xCC121016);

        if (selectedIndex >= 0 && selectedIndex < slugs.size()) {
            String slug = slugs.get(selectedIndex);
            ClassDefinition def = ClassDataManager.client().byId(ClassIds.id(slug));
            graphics.enableScissor(detailLeft - 2, detailTop + 2, detailLeft + detailWidth - 2, detailBottom - 2);
            int y = detailTop + 6 - detailScroll;
            graphics.renderItem(ClassIconCache.iconFor(def), detailLeft + 2, y);
            int color = def == null ? 0xFFF2D27A : (0xFF000000 | def.color());
            graphics.drawString(font, ClassText.className(slug), detailLeft + 22, y + 4, color, true);
            y += 22;
            y = drawWrapped(graphics, ClassText.classLore(slug), detailLeft + 2, y, detailWidth - 8, 0xFFEAE2D0) + 6;

            if (def != null) {
                y = drawWrapped(graphics, ClassText.modeSummary(def), detailLeft + 2, y, detailWidth - 8, 0xFFB8AC94) + 6;
                if (!def.isClassless()) {
                    y = drawWrapped(graphics, Component.translatable("power.runicclasses.display_" + slug + "_1.description"),
                            detailLeft + 2, y, detailWidth - 8, 0xFFD9CFAF) + 6;
                    y = drawWrapped(graphics, Component.translatable("power.runicclasses.display_" + slug + "_2.description"),
                            detailLeft + 2, y, detailWidth - 8, 0xFFD9CFAF) + 6;
                    y = drawWrapped(graphics, Component.translatable("power.runicclasses.display_" + slug + "_3.description"),
                            detailLeft + 2, y, detailWidth - 8, 0xFFD9CFAF) + 6;
                }
            }
            int contentHeight = (y + detailScroll) - (detailTop + 6);
            int maxDetailScroll = Math.max(0, contentHeight - (detailBottom - detailTop - 8));
            if (detailScroll > maxDetailScroll) detailScroll = maxDetailScroll;
            graphics.disableScissor();
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private int drawWrapped(GuiGraphics g, Component text, int x, int y, int width, int color) {
        for (FormattedCharSequence line : font.split(text, Math.max(40, width))) {
            g.drawString(font, line, x, y, color, false);
            y += font.lineHeight + 2;
        }
        return y;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
