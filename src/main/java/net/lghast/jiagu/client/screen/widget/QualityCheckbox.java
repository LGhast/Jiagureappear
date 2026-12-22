package net.lghast.jiagu.client.screen.widget;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;

public class QualityCheckbox extends AbstractButton {
    private static final int SIZE = 12;

    private final String translationKey;
    private final BooleanSupplier checked;
    private final Runnable onToggle;

    public QualityCheckbox(int x, int y, String translationKey, BooleanSupplier checked, Runnable onToggle) {
        super(x, y, SIZE, SIZE, Component.empty());
        this.translationKey = translationKey;
        this.checked = checked;
        this.onToggle = onToggle;
    }

    @Override
    public void onPress() {
        onToggle.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(getX(), getY(), getX() + SIZE, getY() + SIZE, 0xFF90764a);
        graphics.fill(getX() + 1, getY() + 1, getX() + SIZE - 1, getY() + SIZE - 1, 0xFFbea884);
        if (checked.getAsBoolean()) {
            graphics.fill(getX() + 3, getY() + 3, getX() + SIZE - 3, getY() + SIZE - 3, 0xFFb0925f);
        }
        if (isHovered()) {
            graphics.fill(getX(), getY(), getX() + SIZE, getY() + SIZE, 0x33FFFFFF);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        narrationElementOutput.add(NarratedElementType.TITLE, Component.translatable(translationKey));
    }
}
