package com.cardgame.client.view.components;

import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.View;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;

public final class WrappedLabel extends JLabel {
    private final int maxWidth;
    private final int alignment;
    private int knownWidth = -1;

    public WrappedLabel(String text, int maxWidth) {
        this(text, maxWidth, SwingConstants.LEFT);
    }

    public WrappedLabel(String text, int maxWidth, int alignment) {
        super((String) null, alignment);
        this.maxWidth = maxWidth;
        this.alignment = alignment;
        setText(text);
    }

    private String toHtml(String text) {
        if (text == null || text.regionMatches(true, 0, "<html>", 0, 6)) return text;
        String align = this.alignment == SwingConstants.CENTER ? "center"
                : this.alignment == SwingConstants.RIGHT ? "right" : "left";
        return "<html><div style='text-align:" + align + "'>" + text + "</div></html>";
    }

    @Override
    public void setText(String text) {
        super.setText(toHtml(text));
    }

    private int availableWidth() {
        Container parent = getParent();
        if (parent == null || parent.getWidth() <= 0) return maxWidth;
        Insets insets = parent.getInsets();
        int width = parent.getWidth() - insets.left - insets.right;
        return Math.min(maxWidth, Math.max(40, width));
    }

    @Override
    public Dimension getPreferredSize() {
        View view = (View) getClientProperty(BasicHTML.propertyKey);
        if (view == null) return super.getPreferredSize();
        Insets insets = getInsets();
        int width = Math.max(40, availableWidth() - insets.left - insets.right);
        view.setSize(width, 0);
        int height = (int) Math.ceil(view.getPreferredSpan(View.Y_AXIS)) + insets.top + insets.bottom;
        return new Dimension(width + insets.left + insets.right,
                Math.max(height, getFontMetrics(getFont()).getHeight()));
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(0, getPreferredSize().height);
    }

    @Override
    public Dimension getMaximumSize() {
        Insets insets = getInsets();
        return new Dimension(maxWidth + insets.left + insets.right, getPreferredSize().height);
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        boolean widthChanged = width != getWidth();
        super.setBounds(x, y, width, height);
        if (widthChanged && width != knownWidth) {
            knownWidth = width;
            SwingUtilities.invokeLater(this::revalidate);
        }
    }
}
