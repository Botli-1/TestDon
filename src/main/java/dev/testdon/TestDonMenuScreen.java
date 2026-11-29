package dev.testdon;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import org.lwjgl.glfw.GLFW;

public final class TestDonMenuScreen extends Screen {

private String selectedCategory = "VISUALS";

private static final String[] CATEGORIES = {
    "COMBAT", "MOVEMENT", "PLAYER",
    "WORLD", "RENDER", "VISUALS",
    "CLIENT", "MISC", "FAVORITES"
};

private int panelX, panelY, panelW, panelH;
private int sidebarW, contentX, contentW;
private int cardStartY, cardH, cardGap;
private int actionY, actionW;

private int listBottom;
private int listHeight;
private int scrollOffset = 0;
private int maxScroll = 0;

private boolean compact, tiny;

private boolean chestSettingsOpen = false;
private int draggingSlider = -1;

public TestDonMenuScreen() {
    super(Text.literal("Test Don"));
}

private void calculateLayout() {
    panelW = Math.min(width - 24,
        Math.max(280, (int) (width * 0.62)));

    panelH = Math.min(height - 24,
        Math.max(220, (int) (height * 0.70)));

    panelX = (width - panelW) / 2;
    panelY = (height - panelH) / 2;

    compact = panelW < 620 || panelH < 390;
    tiny = panelW < 390 || panelH < 300;

    sidebarW = tiny ? 82 : compact ? 105 : 150;

    contentX = panelX + sidebarW + 18;
    contentW = Math.max(1,
        panelX + panelW - contentX - 20);

    cardStartY = panelY + 55;

    cardH = tiny ? 32 : compact ? 38 : 44;
    cardGap = tiny ? 6 : 7;

    actionY = panelY + panelH - 31;
    actionW = Math.max(1, (contentW - 10) / 2);

    listBottom = actionY - 8;
    listHeight = Math.max(1, listBottom - cardStartY);

    int totalContentHeight =
        getModules().length * (cardH + cardGap) - cardGap;

    maxScroll = Math.max(0,
        totalContentHeight - listHeight);

    clampScroll();
}

private void clampScroll() {
    scrollOffset = Math.max(0,
        Math.min(scrollOffset, maxScroll));
}

private String[] getModules() {
    return switch (selectedCategory) {
        case "VISUALS" -> new String[] {
            "Entity ESP",
            "Chest ESP",
            "Sound ESP"
        };

        case "WORLD" -> new String[] {
            "Chunk Finder"
        };

        case "PLAYER" -> new String[] {
            "Freecam"
        };

        default -> new String[] {};
    };
}

private boolean isEnabled(String module) {
    return switch (module) {
        case "Entity ESP" -> TestDonSettings.entities;
        case "Chest ESP" -> TestDonSettings.chests;
        case "Sound ESP" -> TestDonSettings.sounds;
        case "Chunk Finder" -> TestDonSettings.chunkFinder;
        case "Freecam" -> TestDonSettings.freecam;
        default -> false;
    };
}

private void toggleModule(String module) {
    switch (module) {
        case "Entity ESP" ->
            TestDonSettings.entities = !TestDonSettings.entities;

        case "Chest ESP" ->
            TestDonSettings.chests = !TestDonSettings.chests;

        case "Sound ESP" ->
            TestDonSettings.sounds = !TestDonSettings.sounds;

        case "Chunk Finder" ->
            TestDonSettings.chunkFinder = !TestDonSettings.chunkFinder;

        case "Freecam" ->
            TestDonSettings.freecam = !TestDonSettings.freecam;
    }
}

private void setAll(boolean value) {
    TestDonSettings.entities = value;
    TestDonSettings.chests = value;
    TestDonSettings.sounds = value;
    TestDonSettings.chunkFinder = value;
    TestDonSettings.freecam = value;
}

private int enabledCount() {
    int count = 0;

    if (TestDonSettings.entities) count++;
    if (TestDonSettings.chests) count++;
    if (TestDonSettings.sounds) count++;
    if (TestDonSettings.chunkFinder) count++;
    if (TestDonSettings.freecam) count++;

    return count;
}

private boolean inside(double mx, double my,
        int x, int y, int w, int h) {
    return mx >= x && mx <= x + w
        && my >= y && my <= y + h;
}

private void fillRoundedRect(
        DrawContext context,
        int x, int y, int w, int h,
        int radius, int color) {

    for (int row = 0; row < h; row++) {
        int dy = 0;

        if (row < radius) {
            dy = radius - row;
        } else if (row >= h - radius) {
            dy = radius - (h - 1 - row);
        }

        int inset = 0;

        if (dy > 0) {
            inset = (int) Math.ceil(
                radius - Math.sqrt(
                    radius * radius - dy * dy
                )
            );
        }

        context.fill(
            x + inset,
            y + row,
            x + w - inset,
            y + row + 1,
            color
        );
    }
}

private void fillTopRoundedRect(
        DrawContext context,
        int x, int y, int w, int h,
        int radius, int color) {

    for (int row = 0; row < h; row++) {
        int dy = row < radius ? radius - row : 0;

        int inset = 0;

        if (dy > 0) {
            inset = (int) Math.ceil(
                radius - Math.sqrt(
                    radius * radius - dy * dy
                )
            );
        }

        context.fill(
            x + inset,
            y + row,
            x + w - inset,
            y + row + 1,
            color
        );
    }
}

private int getSliderValue(int slider) {
    return switch (slider) {
        case 0 -> TestDonSettings.chestRed;
        case 1 -> TestDonSettings.chestGreen;
        case 2 -> TestDonSettings.chestBlue;
        case 3 -> TestDonSettings.chestOpacity;
        default -> 0;
    };
}

private void setSliderValue(int slider, int value) {
    value = Math.max(0, Math.min(255, value));

    switch (slider) {
        case 0 -> TestDonSettings.chestRed = value;
        case 1 -> TestDonSettings.chestGreen = value;
        case 2 -> TestDonSettings.chestBlue = value;
        case 3 -> TestDonSettings.chestOpacity = value;
    }
}

private int getSliderColor(int slider) {
    return switch (slider) {
        case 0 -> 0xFFFF4545;
        case 1 -> 0xFF45E878;
        case 2 -> 0xFF459BFF;
        case 3 -> 0xFFB9C9DC;
        default -> 0xFFFFFFFF;
    };
}

// تم تحريك المنزلقات للأسفل لمنع تداخلها مع المعاينة.
private int sliderY(int slider) {
    return cardStartY + 55 + slider * 27;
}

private int sliderX() {
    return contentX + 12;
}

private int sliderW() {
    return Math.max(1, contentW - 24);
}

private void updateSlider(int slider, double mouseX) {
    int x = sliderX();
    int w = sliderW();

    double progress = (mouseX - x) / w;
    progress = Math.max(0.0, Math.min(1.0, progress));

    setSliderValue(slider, (int) Math.round(progress * 255));
}

private void drawSlider(
        DrawContext context,
        int slider,
        String label,
        int mouseX,
        int mouseY) {

    int x = sliderX();
    int y = sliderY(slider);
    int w = sliderW();

    int value = getSliderValue(slider);
    int color = getSliderColor(slider);

    context.drawText(
        textRenderer,
        label,
        x,
        y,
        0xFFEAF2FC,
        false
    );

    context.drawText(
        textRenderer,
        String.valueOf(value),
        x + w - 24,
        y,
        0xFF8DBDE5,
        false
    );

    int trackY = y + 14;

    context.fill(
        x,
        trackY,
        x + w,
        trackY + 5,
        0xFF29394D
    );

    int filled = (w * value) / 255;

    if (filled > 0) {
        context.fill(
            x,
            trackY,
            x + filled,
            trackY + 5,
            color
        );
    }

    int knobX = x + filled - 4;
    knobX = Math.max(x - 1, Math.min(x + w - 7, knobX));

    context.fill(
        knobX,
        trackY - 3,
        knobX + 8,
        trackY + 8,
        0xFFFFFFFF
    );

    if (inside(mouseX, mouseY, x, trackY - 5, w, 15)) {
        context.fill(
            x,
            trackY + 5,
            x + w,
            trackY + 6,
            0xFF557A9E
        );
    }
}

private void renderChestSettings(
        DrawContext context,
        int mouseX,
        int mouseY) {

    context.drawText(
        textRenderer,
        "CHEST ESP SETTINGS",
        contentX,
        panelY + 55,
        0xFF62C4FF,
        false
    );

    int backX = contentX + contentW - 52;

    context.fill(
        backX,
        panelY + 51,
        backX + 52,
        panelY + 70,
        0xFF193B63
    );

    context.drawCenteredTextWithShadow(
        textRenderer,
        "BACK",
        backX + 26,
        panelY + 57,
        0xFFFFFFFF
    );

    // Color preview
    int previewY = cardStartY + 25;

    context.drawText(
        textRenderer,
        "COLOR PREVIEW",
        contentX + 12,
        previewY,
        0xFF9AAAC0,
        false
    );

    int red = TestDonSettings.chestRed;
    int green = TestDonSettings.chestGreen;
    int blue = TestDonSettings.chestBlue;
    int alpha = TestDonSettings.chestOpacity;

    int previewColor =
        (alpha << 24)
        | (red << 16)
        | (green << 8)
        | blue;

    int previewX = contentX + contentW - 48;

    context.fill(
        previewX,
        previewY - 3,
        previewX + 32,
        previewY + 13,
        0xFF29394D
    );

    context.fill(
        previewX + 2,
        previewY - 1,
        previewX + 30,
        previewY + 11,
        previewColor
    );

    drawSlider(context, 0, "RED", mouseX, mouseY);
    drawSlider(context, 1, "GREEN", mouseX, mouseY);
    drawSlider(context, 2, "BLUE", mouseX, mouseY);
    drawSlider(context, 3, "OPACITY", mouseX, mouseY);
}

@Override
public void render(DrawContext context,
        int mouseX, int mouseY, float delta) {

    calculateLayout();

    context.fill(0, 0, width, height, 0x99000000);

    fillRoundedRect(context,
        panelX - 2, panelY - 2,
        panelW + 4, panelH + 4,
        16, 0xFF263B55);

    fillRoundedRect(context,
        panelX, panelY,
        panelW, panelH,
        14, 0xFF080E19);

    // Header
    fillTopRoundedRect(context,
        panelX, panelY,
        panelW, 43,
        13, 0xFF0D1728);

    context.fill(panelX, panelY + 42,
        panelX + panelW, panelY + 43,
        0xFF1B3550);

    context.drawText(textRenderer, "TEST DON",
        panelX + 17, panelY + 14,
        0xFF42B9FF, false);

    if (!tiny) {
        context.drawText(textRenderer, "CLIENT MOD",
            panelX + 130, panelY + 15,
            0xFF899CB5, false);
    }

    // Sidebar
    int sideX = panelX + 8;
    int sideY = panelY + 55;
    int sideButtonW = sidebarW - 13;
    int categoryGap = panelH < 360 ? 22 : 27;

    context.drawText(textRenderer, "CATEGORIES",
        sideX + 5, sideY,
        0xFF8295AE, false);

    for (int i = 0; i < CATEGORIES.length; i++) {
        String category = CATEGORIES[i];
        int cy = sideY + 22 + i * categoryGap;

        if (cy + 22 > panelY + panelH - 8) break;

        boolean selected = category.equals(selectedCategory);
        boolean hovered = inside(mouseX, mouseY,
            sideX, cy, sideButtonW, 22);

        if (selected) {
            context.fill(sideX, cy,
                sideX + sideButtonW, cy + 22,
                0xFF193B63);

            context.fill(sideX, cy,
                sideX + 3, cy + 22,
                0xFF35B5FF);

        } else if (hovered) {
            context.fill(sideX, cy,
                sideX + sideButtonW, cy + 22,
                0xFF17283C);
        }

        String label = category;

        if (tiny) {
            label = switch (category) {
                case "MOVEMENT" -> "MOVE";
                case "FAVORITES" -> "FAVS";
                default -> category;
            };
        }

        context.drawText(textRenderer, label,
            sideX + 7, cy + 7,
            selected ? 0xFF62C4FF : 0xFF9AAAC0,
            false);
    }

    if (chestSettingsOpen) {
        renderChestSettings(context, mouseX, mouseY);

    } else {
        // Module cards
        String[] modules = getModules();

        context.enableScissor(
            contentX,
            cardStartY,
            contentX + contentW,
            listBottom
        );

        for (int i = 0; i < modules.length; i++) {
            String module = modules[i];

            int cardY = cardStartY
                + i * (cardH + cardGap)
                - scrollOffset;

            if (cardY + cardH < cardStartY
                    || cardY > listBottom) {
                continue;
            }

            boolean enabled = isEnabled(module);

            boolean hovered = inside(mouseX, mouseY,
                contentX, cardY, contentW, cardH);

            context.fill(contentX, cardY,
                contentX + contentW, cardY + cardH,
                hovered ? 0xFF1C3047 : 0xFF111E2E);

            context.fill(contentX, cardY,
                contentX + 3, cardY + cardH,
                enabled ? 0xFF35B5FF : 0xFF34465D);

            context.drawText(textRenderer, module,
                contentX + 10,
                cardY + (cardH - 8) / 2,
                0xFFEAF2FC, false);

            int tx = contentX + contentW - 38;
            int ty = cardY + (cardH - 16) / 2;

            context.fill(tx, ty, tx + 28, ty + 16,
                enabled ? 0xFF168BD0 : 0xFF35465C);

            int knobX = enabled ? tx + 15 : tx + 2;

            context.fill(knobX, ty + 2,
                knobX + 11, ty + 14,
                0xFFFFFFFF);
        }

        context.disableScissor();

        // Scrollbar
        if (maxScroll > 0) {
            int barX = contentX + contentW - 3;
            int barY = cardStartY;
            int barH = listHeight;

            context.fill(barX, barY,
                barX + 3, barY + barH,
                0xFF17283C);

            int thumbH = Math.max(18,
                barH * barH / (barH + maxScroll));

            int thumbY = barY
                + (barH - thumbH) * scrollOffset
                / maxScroll;

            context.fill(barX, thumbY,
                barX + 3, thumbY + thumbH,
                0xFF35B5FF);
        }

        // Quick actions
        drawAction(context, mouseX, mouseY,
            contentX, actionY, actionW, "ENABLE ALL");

        drawAction(context, mouseX, mouseY,
            contentX + actionW + 10, actionY,
            actionW, "DISABLE ALL");
    }

    if (!compact) {
        context.drawText(textRenderer,
            "ENABLED: " + enabledCount(),
            panelX + panelW - 115,
            panelY + 15,
            0xFF55B9FF, false);
    }

    super.render(context, mouseX, mouseY, delta);
}

private void drawAction(DrawContext context,
        int mouseX, int mouseY,
        int x, int y, int w, String label) {

    boolean hovered = inside(mouseX, mouseY, x, y, w, 23);

    context.fill(x, y, x + w, y + 23,
        hovered ? 0xFF244D75 : 0xFF172B43);

    context.fill(x, y, x + w, y + 1,
        0xFF28527A);

    context.drawCenteredTextWithShadow(
        textRenderer, label,
        x + w / 2, y + 8,
        0xFFE8F3FF
    );
}

@Override
public boolean mouseClicked(Click click, boolean doubled) {
    if (click.button() != 0) {
        return super.mouseClicked(click, doubled);
    }

    calculateLayout();

    double mx = click.x();
    double my = click.y();

    if (chestSettingsOpen) {
        int backX = contentX + contentW - 52;

        if (inside(mx, my,
                backX, panelY + 51, 52, 19)) {
            chestSettingsOpen = false;
            draggingSlider = -1;
            return true;
        }

        for (int i = 0; i < 4; i++) {
            int y = sliderY(i) + 9;

            if (inside(mx, my,
                    sliderX(), y, sliderW(), 15)) {
                draggingSlider = i;
                updateSlider(i, mx);
                return true;
            }
        }

        return true;
    }

    // Category selection
    int sideX = panelX + 8;
    int sideY = panelY + 55;
    int sideButtonW = sidebarW - 13;
    int categoryGap = panelH < 360 ? 22 : 27;

    for (int i = 0; i < CATEGORIES.length; i++) {
        int cy = sideY + 22 + i * categoryGap;

        if (cy + 22 > panelY + panelH - 8) break;

        if (inside(mx, my, sideX, cy, sideButtonW, 22)) {
            selectedCategory = CATEGORIES[i];
            scrollOffset = 0;
            chestSettingsOpen = false;
            return true;
        }
    }

    // Module selection
    if (inside(mx, my,
            contentX, cardStartY,
            contentW, listHeight)) {

        String[] modules = getModules();

        for (int i = 0; i < modules.length; i++) {
            int cardY = cardStartY
                + i * (cardH + cardGap)
                - scrollOffset;

            if (inside(mx, my,
                    contentX, cardY, contentW, cardH)) {

                String module = modules[i];

                if ("Chest ESP".equals(module)) {
                    int toggleX = contentX + contentW - 42;

                    if (mx < toggleX) {
                        chestSettingsOpen = true;
                    } else {
                        toggleModule(module);
                    }
                } else {
                    toggleModule(module);
                }

                return true;
            }
        }
    }

    if (inside(mx, my, contentX, actionY, actionW, 23)) {
        setAll(true);
        return true;
    }

    if (inside(mx, my,
            contentX + actionW + 10,
            actionY, actionW, 23)) {
        setAll(false);
        return true;
    }

    return super.mouseClicked(click, doubled);
}

@Override
public boolean mouseDragged(
        Click click,
        double offsetX,
        double offsetY) {

    if (chestSettingsOpen && draggingSlider != -1) {
        updateSlider(draggingSlider, click.x());
        return true;
    }

    return super.mouseDragged(click, offsetX, offsetY);
}

@Override
public boolean mouseReleased(Click click) {
    draggingSlider = -1;
    return super.mouseReleased(click);
}

@Override
public boolean mouseScrolled(double mouseX, double mouseY,
        double horizontalAmount, double verticalAmount) {

    calculateLayout();

    if (chestSettingsOpen) {
        return true;
    }

    if (inside(mouseX, mouseY,
            contentX, cardStartY,
            contentW, listHeight)
            && maxScroll > 0) {

        scrollOffset -= (int) (verticalAmount * 20);
        clampScroll();
        return true;
    }

    return super.mouseScrolled(
        mouseX, mouseY, horizontalAmount, verticalAmount
    );
}

@Override
public boolean keyPressed(KeyInput input) {
    if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
        if (chestSettingsOpen) {
            chestSettingsOpen = false;
            draggingSlider = -1;
        } else {
            close();
        }
        return true;
    }

    if (!chestSettingsOpen) {
        if (input.key() == GLFW.GLFW_KEY_DOWN) {
            scrollOffset += 25;
            clampScroll();
            return true;
        }

        if (input.key() == GLFW.GLFW_KEY_UP) {
            scrollOffset -= 25;
            clampScroll();
            return true;
        }
    }

    return super.keyPressed(input);
}

                       }
