package net.lghast.jiagu.client.screen.widget;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class IdiomFilterCheckbox extends AbstractButton {
    private static final int SIZE = 8;

    private final boolean collectedFilter;
    private final BooleanSupplier checked;
    private final Consumer<Boolean> onToggle;

    public IdiomFilterCheckbox(int x, int y, boolean collectedFilter, BooleanSupplier checked, Consumer<Boolean> onToggle) {
        super(x, y, SIZE, SIZE, Component.empty());
        this.collectedFilter = collectedFilter;
        this.checked = checked;
        this.onToggle = onToggle;
    }

    @Override
    public void onPress() {
        onToggle.accept(collectedFilter);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean isChecked = checked.getAsBoolean();
        graphics.fill(getX(), getY(), getX() + SIZE, getY() + SIZE, 0xFF90764a);
        graphics.fill(getX() + 1, getY() + 1, getX() + SIZE - 1, getY() + SIZE - 1, 0xFFbea884);
        if (isChecked) {
            graphics.fill(getX() + 2, getY() + 2, getX() + SIZE - 2, getY() + SIZE - 2, 0xFFb0925f);
        }
        if (isHovered()) {
            graphics.renderTooltip(Minecraft.getInstance().font,
                    Component.translatable(collectedFilter
                            ? "gui.jiagureappear.dictionary.idiom_filter_collected"
                            : "gui.jiagureappear.dictionary.idiom_filter_uncollected"),
                    mouseX, mouseY);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        narrationElementOutput.add(NarratedElementType.TITLE, Component.empty());
    }
}
