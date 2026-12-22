package net.lghast.jiagu.client.screen.widget;

import net.lghast.jiagu.client.screen.DictionaryTab;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Consumer;

public class BookmarkButton extends AbstractButton {
    private static final int WIDTH = 7;
    private static final int HEIGHT = 8;
    private static final int TEXTURE_HEIGHT = 24;

    private final DictionaryTab tab;
    private final ResourceLocation texture;
    private final Consumer<DictionaryTab> onPress;

    public BookmarkButton(int x, int y, DictionaryTab tab, ResourceLocation texture, Consumer<DictionaryTab> onPress) {
        super(x, y, WIDTH, HEIGHT, Component.empty());
        this.tab = tab;
        this.texture = texture;
        this.onPress = onPress;
    }

    @Override
    public void onPress() {
        onPress.accept(tab);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int v = tab.ordinal() * HEIGHT;
        graphics.blit(texture, getX(), getY(), 0, v, WIDTH, HEIGHT, WIDTH, TEXTURE_HEIGHT);

        if (isHovered()) {
            graphics.fill(getX(), getY(), getX() + WIDTH, getY() + HEIGHT, 0x66FFFFFF);
            graphics.renderTooltip(Minecraft.getInstance().font,
                    Component.translatable(tab.getTranslationKey()), mouseX, mouseY);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        narrationElementOutput.add(NarratedElementType.TITLE, Component.translatable(tab.getTranslationKey()));
    }
}
