package net.lghast.jiagu.client.screen.widget;

import net.lghast.jiagu.client.screen.LookupSection;

import java.util.function.BooleanSupplier;

public class LookupCheckbox extends QualityCheckbox {
    public LookupCheckbox(int x, int y, LookupSection section, BooleanSupplier checked, Runnable onToggle) {
        super(x, y, section.getTranslationKey(), checked, onToggle);
    }
}
