package xox.labvorty.skillworks.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import xox.labvorty.skillworks.data.TreeData;
import xox.labvorty.skillworks.init.SkillworksAttachments;
import xox.labvorty.skillworks.network.SkillStatePayload;
import xox.labvorty.skillworks.network.SkillworksSession;
import xox.labvorty.skillworks.network.UpgradePayload;
import xox.labvorty.skillworks.skill.SkillTooltip;
import xox.labvorty.skillworks.skill.SkillConnection;
import xox.labvorty.skillworks.skill.Skill;
import xox.labvorty.skillworks.skill.SkillIcon;
import xox.labvorty.skillworks.skill.SkillRegistry;
import xox.labvorty.skillworks.skill.SkillTree;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.function.Consumer;

public final class SkillTreeScreen extends Screen {
    private static final int TOP = 31;
    private static final int BOTTOM = 58;
    private static final int TAB_SIZE = 26;
    private static final int TAB_STEP = 30;
    private static final int TAB_START = 56;
    private static final int TAB_RIGHT_MARGIN = 24;
    private static final int CLOSE_X = 4;
    private static final int CLOSE_Y = 5;
    private static final int CLOSE_SIZE = 20;
    private static final ResourceLocation BUTTON_NORMAL = ResourceLocation.fromNamespaceAndPath("skillworks", "textures/gui/close_button.png");
    private static final ResourceLocation BUTTON_HIGHLIGHTED = ResourceLocation.fromNamespaceAndPath("skillworks", "textures/gui/close_button_highlighted.png");
    private static final ResourceLocation FOOTER_FRAME = ResourceLocation.withDefaultNamespace("advancements/title_box");
    private static final ResourceLocation TAB_NORMAL = ResourceLocation.withDefaultNamespace("advancements/task_frame_unobtained");
    private static final ResourceLocation TAB_SELECTED = ResourceLocation.withDefaultNamespace("advancements/task_frame_obtained");
    private static final int FOOTER_MARGIN = 3;
    private static final long UPGRADE_FLASH_MS = 850L;
    private static final ResourceLocation XP_BACKGROUND = ResourceLocation.fromNamespaceAndPath("skillworks", "textures/gui/experience_bar_background.png");
    private static final ResourceLocation XP_PROGRESS = ResourceLocation.fromNamespaceAndPath("skillworks", "textures/gui/experience_bar_progress.png");
    private final Screen parent;
    private final Consumer<UpgradePayload> sender;
    private SkillTree selected;
    private double panX;
    private double panY;
    private double zoom = 1;
    private int tabOffset;
    private boolean draggingCanvas;
    private int footerWidth = 206;
    private final Map<ResourceLocation, Integer> lastRanks = new HashMap<>();
    private final Map<ResourceLocation, Long> upgradeFlashes = new HashMap<>();

    public SkillTreeScreen(Screen parent, Consumer<UpgradePayload> sender) {
        super(Component.translatable("screen.skillworks.title"));
        this.parent = parent;
        this.sender = sender;
    }

    private List<SkillTree> trees() {
        SkillStatePayload state = SkillworksSession.clientState();
        if (state == null) {
            return List.of();
        }
        return SkillRegistry.trees().stream().filter(tree -> state.trees().containsKey(tree.id()) && state.trees().get(tree.id()).available()).toList();
    }

    private List<Skill> skills() {
        SkillStatePayload state = SkillworksSession.clientState();
        if (state == null) {
            return List.of();
        }
        return SkillRegistry.skills(selected.id()).stream().filter(skill -> state.skills().containsKey(skill.id())).toList();
    }

    private int centerX(Skill skill) {
        return (int) Math.round(width / 2.0 + panX + skill.x() * zoom);
    }

    private int centerY(Skill skill) {
        return (int) Math.round((TOP + height - BOTTOM) / 2.0 + panY + skill.y() * zoom);
    }

    private int size(Skill skill) {
        return Math.max(12, (int) Math.round(skill.size() * zoom));
    }

    private int tabCapacity() {
        return Math.max(0, (width - TAB_START - TAB_RIGHT_MARGIN + TAB_STEP - TAB_SIZE) / TAB_STEP);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xff171717);
        if (minecraft.player == null) {
            return;
        }

        List<SkillTree> trees = trees();
        if (trees.isEmpty()) {
            selected = null;
            tabOffset = 0;
            graphics.drawCenteredString(font, Component.translatable(SkillworksSession.clientState() == null ? "screen.skillworks.loading" : "screen.skillworks.no_trees"), width / 2, height / 2, 0xFFFFFF);
            renderTabs(graphics, trees, mouseX, mouseY);

            return;
        }

        if (!trees.contains(selected)) {
            selected = trees.getFirst();
        }

        tabOffset = Mth.clamp(tabOffset, 0, Math.max(0, trees.size() - tabCapacity()));
        TreeData data = SkillworksAttachments.PROGRESSION.get(minecraft.player).tree(selected.id());
        updateFooterWidth(data);
        int offsetX = Math.floorMod((int) (panX * 0.35), 32);
        int offsetY = Math.floorMod((int) (panY * 0.35), 32);
        for (int x = offsetX - 32; x < width; x += 32) {
            for (int y = offsetY - 32; y < height; y += 32) {
                graphics.blit(selected.background(), x, y, 32, 32, 0, 0, 16, 16, 16, 16);
            }
        }

        graphics.fill(0, 0, width, height, 0x99000000);
        graphics.enableScissor(0, TOP, width, height);
        List<Skill> skills = skills();
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        Map<Set<ResourceLocation>, RenderedConnection> edges = new LinkedHashMap<>();
        for (Skill skill : skills.stream().sorted(java.util.Comparator.comparing(value -> value.id().toString())).toList()) {
            for (SkillConnection connection : skill.connections()) {
                Skill target = SkillRegistry.skill(connection.target());
                if (target == null || target.id().equals(skill.id()) || !skills.contains(target)) {
                    continue;
                }

                Set<ResourceLocation> key = Set.of(skill.id(), target.id());
                RenderedConnection existing = edges.get(key);
                if (existing == null || (existing.texture() == null && connection.texture() != null)) {
                    edges.put(key, new RenderedConnection(skill, target, connection.texture()));
                }
            }
        }

        for (RenderedConnection edge : edges.values()) {
            ResourceLocation texture = edge.texture() == null
                    ? selected.connectionTexture() : edge.texture();
            line(graphics, centerX(edge.from()), centerY(edge.from()),
                    centerX(edge.to()), centerY(edge.to()), texture, selected.connectionWidth());
        }

        Skill hovered = null;
        for (Skill skill : skills) {
            int x = centerX(skill);
            int y = centerY(skill);
            int size = size(skill);
            int rank = data.skillLevel(skill.id());
            boolean maxed = rank >= skill.maxLevel();
            ResourceLocation background = maxed && skill.maxLevelBackground() != null ? skill.maxLevelBackground() : skill.background();
            if (background != null) {
                graphics.blit(background, x - size / 2, y - size / 2, size, size,
                        0, 0, 16, 16, 16, 16);
            }

            SkillIcon displayedIcon = maxed && skill.completedIcon() != null ? skill.completedIcon() : skill.icon();
            int iconSize = background == null ? size : Math.max(8, size * 16 / 26);
            icon(graphics, displayedIcon, x - iconSize / 2, y - iconSize / 2, iconSize);
            renderRank(graphics, skill, rank, maxed, x, y, size);
            if (isCanvas(mouseX, mouseY) && Math.abs(mouseX - x) <= size / 2 && Math.abs(mouseY - y) <= size / 2) {
                hovered = skill;
            }
        }

        graphics.disableScissor();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        renderTabs(graphics, trees, mouseX, mouseY);
        renderProgression(graphics, data);
        graphics.pose().popPose();
        if (hovered != null) {
            int rank = data.skillLevel(hovered.id());
            SkillStatePayload.State state = SkillworksSession.clientState().skills().get(hovered.id());
            if (state != null) {
                SkillTooltip.Context context = new SkillTooltip.Context(
                        hovered, data, rank, state.upgradeCost(), state.canUpgrade(),
                        state.canDowngrade(), state.requirements()
                );
                List<Component> tooltip = hovered.tooltip().getLines(context);
                if (!tooltip.isEmpty()) {
                    List<Component> lines = new java.util.ArrayList<>(tooltip);
                    Component first = lines.getFirst();
                    if (first.getStyle().getColor() == null) {
                        lines.set(0, first.copy().withColor(hovered.tooltipColor()));
                    }

                    graphics.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
                }
            }
        } else if (mouseY >= 3 && mouseY < 29 && mouseX >= TAB_START && mouseX < width - TAB_RIGHT_MARGIN
                && (mouseX - TAB_START) % TAB_STEP < TAB_SIZE) {
            int i = tabOffset + (mouseX - TAB_START) / TAB_STEP;
            if (i < trees.size() && i < tabOffset + tabCapacity()) {
                graphics.renderTooltip(font, trees.get(i).name(), mouseX, mouseY);
            }
        }
    }

    private void renderTabs(GuiGraphics graphics, List<SkillTree> trees, int mouseX, int mouseY) {
        graphics.enableScissor(0, 0, width, TOP);
        try {
            for (int x = 0; x < width; x += 32) {
                graphics.blit(selected == null ? SkillTree.DEFAULT_HEADER_BACKGROUND : selected.headerBackground(), x, 0, 32, 32, 0, 0, 16, 16, 16, 16);
            }
            graphics.fill(0, 0, width, TOP, 0x66000000);
        } finally {
            graphics.disableScissor();
        }

        graphics.fillGradient(0, TOP, width, TOP + 8, 0x90000000, 0x00000000);
        boolean closeHovered = isCloseButton(mouseX, mouseY);
        graphics.blit(closeHovered ? BUTTON_HIGHLIGHTED : BUTTON_NORMAL,
                CLOSE_X, CLOSE_Y, CLOSE_SIZE, CLOSE_SIZE,
                0, 0, 20, 20, 20, 20);
        for (int i = tabOffset; i < Math.min(trees.size(), tabOffset + tabCapacity()); i++) {
            int x = TAB_START + (i - tabOffset) * TAB_STEP;
            SkillTree tree = trees.get(i);
            graphics.blitSprite(tree == selected ? TAB_SELECTED : TAB_NORMAL, x, 3, TAB_SIZE, TAB_SIZE);
            icon(graphics, tree.icon(), x + 5, 8, 16);
        }

        if (tabOffset > 0) {
            graphics.drawCenteredString(font, "<", 40, 12, 0xFFFFFF);
        }

        if (tabOffset + tabCapacity() < trees.size()) {
            graphics.drawCenteredString(font, ">", width - 12, 12, 0xFFFFFF);
        }
    }

    private boolean isCloseButton(double x, double y) {
        return x >= CLOSE_X && x < CLOSE_X + CLOSE_SIZE && y >= CLOSE_Y && y < CLOSE_Y + CLOSE_SIZE;
    }

    private void renderRank(GuiGraphics graphics, Skill skill, int rank, boolean maxed, int x, int y, int nodeSize) {
        int color = rankColor(skill.id(), rank, maxed);
        float scale = (float) zoom;
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(x, y + nodeSize / 2.0F + 2 * scale, 0);
            graphics.pose().scale(scale, scale, 1.0F);
            graphics.drawCenteredString(font, rank + "/" + skill.maxLevel(), 0, 0, color);
        } finally {
            graphics.pose().popPose();
        }
    }

    private int footerTop() {
        return height - BOTTOM;
    }

    private int footerLeft() {
        return (width - footerWidth) / 2;
    }

    private boolean isCanvas(double x, double y) {
        return y >= TOP && y < height && x >= 0 && x < width && !(y >= footerTop() && x >= footerLeft() && x < footerLeft() + footerWidth);
    }

    private Component footerTitle(TreeData data) {
        return Component.empty().append(selected.name()).append(" - ")
                .append(Component.translatable("screen.skillworks.level", data.level()));
    }

    private void updateFooterWidth(TreeData data) {
        int pointsWidth = font.width(Component.translatable("screen.skillworks.skill_points", data.skillPoints()))
                + font.width(Component.translatable("screen.skillworks.perk_points", data.perkPoints())) + 12;
        SkillStatePayload.TreeState settings = SkillworksSession.clientState().trees().get(selected.id());
        Component experience = settings.maxed()
                ? Component.translatable("screen.skillworks.max_level")
                : Component.translatable("screen.skillworks.experience", data.experience(),
                settings.requiredExperience());
        int contentWidth = Math.max(182, Math.max(pointsWidth,
                Math.max(font.width(footerTitle(data)), font.width(experience))));
        footerWidth = Math.min(Math.max(1, width - 2 * FOOTER_MARGIN), contentWidth + 24);
    }

    private int rankColor(ResourceLocation id, int rank, boolean maxed) {
        long now = Util.getMillis();
        Integer previous = lastRanks.put(id, rank);
        if (previous != null && rank > previous) {
            upgradeFlashes.put(id, now);
        }

        if (previous != null && rank < previous) {
            upgradeFlashes.remove(id);
        }

        Long started = upgradeFlashes.get(id);
        if (started != null && now - started >= UPGRADE_FLASH_MS) {
            upgradeFlashes.remove(id);
            started = null;
        }

        if (maxed) {
            return 0xFFD700;
        }

        if (started == null) {
            return 0xFFFFFF;
        }

        float fade = Mth.clamp((now - started) / (float) UPGRADE_FLASH_MS, 0.0F, 1.0F);
        int channel = Math.round(85 + 170 * fade);
        return (channel << 16) | 0x00FF00 | channel;
    }

    private static void icon(GuiGraphics graphics, SkillIcon icon, int x, int y, int size) {
        if (icon.texture() != null) {
            graphics.blit(icon.texture(), x, y, size, size, 0, 0, 16, 16, 16, 16);
        } else {
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale(size / 16f, size / 16f, 1);
            graphics.renderItem(icon.item(), 0, 0);
            graphics.pose().popPose();
        }
    }

    private void renderProgression(GuiGraphics graphics, TreeData data) {
        int top = footerTop();
        int left = footerLeft();
        int panelHeight = BOTTOM - FOOTER_MARGIN;
        graphics.fill(left + 8, top + 8, left + footerWidth - 8, top + panelHeight - 8, 0xE0202020);
        graphics.blitSprite(FOOTER_FRAME, left, top, footerWidth, panelHeight);

        SkillStatePayload.TreeState settings = SkillworksSession.clientState().trees().get(selected.id());
        long needed = settings.requiredExperience();
        boolean maxed = settings.maxed();
        double progress = maxed ? 1.0 : Mth.clamp((double) data.experience() / Math.max(1L, needed), 0.0, 1.0);

        drawFitted(graphics, footerTitle(data), width / 2, top + 10, footerWidth - 24);
        Component skillPoints = Component.translatable("screen.skillworks.skill_points", data.skillPoints());
        Component perkPoints = Component.translatable("screen.skillworks.perk_points", data.perkPoints());
        Component points = Component.empty().append(skillPoints).append("    ").append(perkPoints);
        drawFitted(graphics, points, width / 2, top + 21, footerWidth - 24);

        int barWidth = Math.max(1, Math.min(182, footerWidth - 24));
        int barX = (width - barWidth) / 2;
        int barY = top + 32;
        tintedBar(graphics, XP_BACKGROUND, barX, barY, barWidth,
                selected.experienceBarBackgroundColor());
        int filled = (int) Math.floor(barWidth * progress);
        if (filled > 0) {
            graphics.enableScissor(barX, barY, barX + filled, barY + 5);
            try {
                tintedBar(graphics, XP_PROGRESS, barX, barY, barWidth, selected.experienceBarColor());
            } finally {
                graphics.disableScissor();
            }
        }
        Component experience = maxed ? Component.translatable("screen.skillworks.max_level") : Component.translatable("screen.skillworks.experience", data.experience(), needed);
        drawFitted(graphics, experience, width / 2, top + 39, footerWidth - 24);
    }

    private void drawFitted(GuiGraphics graphics, Component text, int x, int y, int maxWidth) {
        float scale = Math.min(1.0F, Math.max(1, maxWidth) / (float) Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale(scale, scale, 1.0F);
            graphics.drawCenteredString(font, text, 0, 0, 0xFFFFFF);
        } finally {
            graphics.pose().popPose();
        }
    }

    private static void tintedBar(GuiGraphics graphics, ResourceLocation texture, int x, int y, int width, int color) {
        graphics.flush();
        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            graphics.setColor(((color >> 16) & 255) / 255.0F,
                    ((color >> 8) & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
            graphics.blit(texture, x, y, width, 5, 0, 0, 182, 5, 182, 5);
            graphics.flush();
        } finally {
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
        }
    }

    private static void line(GuiGraphics graphics, int x1, int y1, int x2, int y2, ResourceLocation texture, int thickness) {
        double dx = (double) x2 - x1;
        double dy = (double) y2 - y1;
        double length = Math.hypot(dx, dy);
        if (length == 0) {
            return;
        }

        graphics.pose().pushPose();
        try {
            graphics.pose().translate(x1, y1, 0);
            graphics.pose().mulPose(Axis.ZP.rotation((float) Math.atan2(dy, dx)));
            graphics.pose().scale((float) (length / 16.0), thickness / 3.0F, 1.0F);
            graphics.pose().translate(0, -1.5F, 0);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            graphics.blit(texture, 0, 0, 16, 3, 0, 0, 16, 3, 16, 3);
            graphics.flush();
        } finally {
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) {
            draggingCanvas = false;
        }

        if (minecraft.player == null) {
            return false;
        }

        if (y < TOP && button == 0) {
            if (isCloseButton(x, y)) {
                onClose();
                return true;
            }

            List<SkillTree> trees = trees();
            if (y >= 3 && y < 29) {
                if (x >= 30 && x < 50 && tabOffset > 0) {
                    tabOffset--;
                } else if (x >= width - TAB_RIGHT_MARGIN && tabOffset + tabCapacity() < trees.size()) {
                    tabOffset++;
                } else if (x >= TAB_START && x < width - TAB_RIGHT_MARGIN
                        && (int) (x - TAB_START) % TAB_STEP < TAB_SIZE) {
                    int i = tabOffset + (int) (x - TAB_START) / TAB_STEP;
                    if (i < trees.size() && i < tabOffset + tabCapacity() && selected != trees.get(i)) {
                        selected = trees.get(i);
                        panX = panY = 0;
                        zoom = 1;
                    }
                }
            }

            return true;
        }

        if (selected != null && isCanvas(x, y) && (button == 0 || button == 1)) {
            List<Skill> visibleSkills = skills();
            for (Skill skill : visibleSkills.reversed()) {
                if (Math.abs(x - centerX(skill)) <= size(skill) / 2 && Math.abs(y - centerY(skill)) <= size(skill) / 2) {
                    SkillStatePayload state = SkillworksSession.clientState();
                    SkillStatePayload.State skillState = state == null ? null : state.skills().get(skill.id());
                    if (skillState != null && (button == 1 ? skillState.canDowngrade() : skillState.canUpgrade())) {
                        sender.accept(new UpgradePayload(skill.id(), button == 1));
                    }

                    return true;
                }
            }
        }

        if (button == 0 && selected != null && isCanvas(x, y)) {
            draggingCanvas = true;
            return true;
        }

        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && draggingCanvas) {
            draggingCanvas = false;
            return true;
        }

        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button == 0 && draggingCanvas) {
            panX = Mth.clamp(panX + dx, -100000, 100000);
            panY = Mth.clamp(panY + dy, -100000, 100000);
            return true;
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (!isCanvas(x, y)) {
            return false;
        }

        double previous = zoom;
        zoom = Mth.clamp(zoom * Math.pow(1.15, vertical), 0.4, 2.5);
        double centerX = width / 2.0, centerY = (TOP + height - BOTTOM) / 2.0;
        panX = x - centerX - (x - centerX - panX) * zoom / previous;
        panY = y - centerY - (y - centerY - panY) * zoom / previous;
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record RenderedConnection(Skill from, Skill to, ResourceLocation texture) {
    }
}
