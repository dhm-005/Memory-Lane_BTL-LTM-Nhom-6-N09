package com.cardgame.client.view.components;

import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;

public final class WrapLayout extends FlowLayout {
    public WrapLayout(int alignment, int horizontalGap, int verticalGap) {
        super(alignment, horizontalGap, verticalGap);
    }

    @Override
    public Dimension preferredLayoutSize(Container target) {
        return layoutSize(target, true);
    }

    @Override
    public Dimension minimumLayoutSize(Container target) {
        Dimension minimum = layoutSize(target, false);
        int widest = 0;
        for (Component component : target.getComponents()) {
            if (component.isVisible()) widest = Math.max(widest, component.getMinimumSize().width);
        }
        Insets insets = target.getInsets();
        minimum.width = widest + insets.left + insets.right + getHgap() * 2;
        return minimum;
    }

    private Dimension layoutSize(Container target, boolean preferred) {
        synchronized (target.getTreeLock()) {
            Container parent = target;
            while (parent.getSize().width == 0 && parent.getParent() != null) {
                parent = parent.getParent();
            }
            int targetWidth = parent.getSize().width;
            if (targetWidth == 0) targetWidth = Integer.MAX_VALUE;

            int horizontalGap = getHgap();
            int verticalGap = getVgap();
            Insets insets = target.getInsets();
            int horizontalInsets = insets.left + insets.right + horizontalGap * 2;
            int maxWidth = targetWidth - horizontalInsets;
            Dimension size = new Dimension(0, 0);
            int rowWidth = 0;
            int rowHeight = 0;

            for (Component component : target.getComponents()) {
                if (!component.isVisible()) continue;
                Dimension componentSize = preferred
                        ? component.getPreferredSize() : component.getMinimumSize();
                if (rowWidth + componentSize.width > maxWidth && rowWidth > 0) {
                    addRow(size, rowWidth, rowHeight);
                    rowWidth = 0;
                    rowHeight = 0;
                }
                if (rowWidth != 0) rowWidth += horizontalGap;
                rowWidth += componentSize.width;
                rowHeight = Math.max(rowHeight, componentSize.height);
            }
            addRow(size, rowWidth, rowHeight);
            size.width += horizontalInsets;
            size.height += insets.top + insets.bottom + verticalGap * 2;
            if (SwingUtilities.getAncestorOfClass(JScrollPane.class, target) != null && target.isValid()) {
                size.width -= horizontalGap + 1;
            }
            return size;
        }
    }

    private void addRow(Dimension size, int rowWidth, int rowHeight) {
        size.width = Math.max(size.width, rowWidth);
        if (size.height > 0) size.height += getVgap();
        size.height += rowHeight;
    }
}
