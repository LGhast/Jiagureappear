package net.lghast.jiagu.client.screen.widget;

import net.minecraft.client.renderer.Rect2i;

public class ClickableItem {
    private final Rect2i area;
    private final String character;

    public ClickableItem(int x, int y, String character) {
        this.area = new Rect2i(x, y, 16, 16);
        this.character = character;
    }

    public boolean contains(double mouseX, double mouseY) {
        return area.contains((int) mouseX, (int) mouseY);
    }

    public String getCharacter() {
        return character;
    }
}
