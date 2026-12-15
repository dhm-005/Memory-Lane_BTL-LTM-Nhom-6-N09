package com.cardgame.client.view.components;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JPanel;
public class RoundedPanel extends JPanel {
    private final Color color;
    public RoundedPanel(Color color) {
        this.color = color;
        setOpaque(false);
    }
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(
        RenderingHints.KEY_ANTIALIASING,
        RenderingHints.VALUE_ANTIALIAS_ON
        );
        g2.setColor(color);
        g2.fillRoundRect(
        0, 0,
        getWidth() - 1,
        getHeight() - 1,
        26, 26
        );
        g2.dispose();
    }
}
// =====================================================
