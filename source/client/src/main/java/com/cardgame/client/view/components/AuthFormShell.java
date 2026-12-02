package com.cardgame.client.view.components;

import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.JViewport;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Rectangle;

public final class AuthFormShell {
    private AuthFormShell() {
    }

    private static final class FormHolder extends JPanel implements Scrollable {
        private FormHolder(Color background) {
            super(new GridBagLayout());
            setBackground(background);
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle rect, int orientation, int direction) { return 18; }
        @Override public int getScrollableBlockIncrement(Rectangle rect, int orientation, int direction) { return 80; }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() {
            return !(getParent() instanceof JViewport viewport)
                    || viewport.getHeight() >= getPreferredSize().height;
        }
    }

    public static JPanel build(JComponent art, JComponent heroToHide, JComponent formContent,
                              JComponent compactBrand, Color pageBackground, Color cardBackground,
                              Color borderColor, int maxWidth, int maxHeight) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(cardBackground);
        card.setBorder(javax.swing.BorderFactory.createLineBorder(borderColor));

        FormHolder holder = new FormHolder(cardBackground);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.weightx = 1;
        constraints.weighty = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.CENTER;
        constraints.insets = new Insets(20, 36, 20, 36);
        holder.add(formContent, constraints);

        JScrollPane formScroll = new JScrollPane(holder,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.setBorder(null);
        formScroll.getViewport().setBackground(cardBackground);
        formScroll.getVerticalScrollBar().setUnitIncrement(18);
        card.add(art, BorderLayout.WEST);
        card.add(formScroll, BorderLayout.CENTER);

        JPanel outer = new JPanel(null);
        outer.setBackground(pageBackground);
        outer.setLayout(new CenterFitLayout(maxWidth, maxHeight, 16, (width, height) -> {
            boolean wide = width >= 720;
            art.setVisible(wide);
            compactBrand.setVisible(!wide);
            heroToHide.setVisible(height >= 520);
            art.setPreferredSize(new Dimension(width / 2, 10));
        }));
        outer.add(card);
        return outer;
    }
}
