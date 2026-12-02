package com.cardgame.client.view.components;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.util.function.BiConsumer;

public final class CenterFitLayout implements LayoutManager {
    private final int maxWidth;
    private final int maxHeight;
    private final int margin;
    private final BiConsumer<Integer, Integer> onSize;

    public CenterFitLayout(int maxWidth, int maxHeight, int margin,
                           BiConsumer<Integer, Integer> onSize) {
        this.maxWidth = maxWidth;
        this.maxHeight = maxHeight;
        this.margin = margin;
        this.onSize = onSize;
    }

    @Override
    public void addLayoutComponent(String name, Component component) {
    }

    @Override
    public void removeLayoutComponent(Component component) {
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        return new Dimension(maxWidth + margin * 2, maxHeight + margin * 2);
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return new Dimension(0, 0);
    }

    @Override
    public void layoutContainer(Container parent) {
        Insets insets = parent.getInsets();
        int availableWidth = parent.getWidth() - insets.left - insets.right - margin * 2;
        int availableHeight = parent.getHeight() - insets.top - insets.bottom - margin * 2;
        int width = Math.max(0, Math.min(maxWidth, availableWidth));
        int height = Math.max(0, Math.min(maxHeight, availableHeight));
        if (onSize != null) onSize.accept(width, height);
        int x = insets.left + (parent.getWidth() - insets.left - insets.right - width) / 2;
        int y = insets.top + (parent.getHeight() - insets.top - insets.bottom - height) / 2;
        for (Component component : parent.getComponents()) {
            if (component.isVisible()) component.setBounds(x, y, width, height);
        }
    }
}
