package com.wordscramble.game.ui;

import com.wordscramble.game.util.Constants;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Reusable Neo-Brutalism UI building blocks matching the Tangle design system:
 * warm cream canvas, vibrant flat surfaces, bold 2px {@code #1A1A1A} outlines,
 * hard 4px offset drop shadows, and high-contrast dark {@code #1A1A1A} typography.
 */
public final class NeoBrutalStyle {

    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 44);
    public static final Font FONT_HEADING = new Font("SansSerif", Font.BOLD, 24);
    public static final Font FONT_SUBHEADING = new Font("SansSerif", Font.BOLD, 16);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 14);
    public static final Font FONT_BODY_BOLD = new Font("SansSerif", Font.BOLD, 14);
    public static final Font FONT_PILL = new Font("SansSerif", Font.BOLD, 12);
    public static final Font FONT_SCRAMBLED_TILE = new Font("SansSerif", Font.BOLD, 28);

    private NeoBrutalStyle() {
    }

    /**
     * Warm cream background panel with subtle Neo-Brutalist geometric confetti accents.
     */
    public static class CanvasPanel extends JPanel {
        public CanvasPanel(LayoutManager layout) {
            super(layout);
            setBackground(Constants.COLOR_BACKGROUND);
            setOpaque(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // Subtle geometric confetti shapes along corners, echoing UI.jpg
            drawDiamond(g2, 42, 46, 12, Constants.COLOR_HIGHLIGHT);
            drawRotatedSquare(g2, w - 58, 52, 13, Constants.COLOR_ACCENT);
            drawCircle(g2, 64, h - 56, 12, Constants.COLOR_PRIMARY);
            drawRotatedSquare(g2, w - 70, h - 64, 14, Constants.COLOR_SECONDARY);
            drawDiamond(g2, w - 130, 36, 10, Constants.COLOR_WARNING);
            drawCircle(g2, 125, 34, 9, Constants.COLOR_SUBTLE_SURFACE);

            g2.dispose();
        }

        private void drawRotatedSquare(Graphics2D g2, int cx, int cy, int size, Color fill) {
            Graphics2D copy = (Graphics2D) g2.create();
            copy.translate(cx, cy);
            copy.rotate(Math.toRadians(18));
            copy.setColor(fill);
            copy.fillRect(-size / 2, -size / 2, size, size);
            copy.setColor(Constants.COLOR_TEXT_MAIN);
            copy.setStroke(new BasicStroke(1.8f));
            copy.drawRect(-size / 2, -size / 2, size, size);
            copy.dispose();
        }

        private void drawDiamond(Graphics2D g2, int cx, int cy, int size, Color fill) {
            Graphics2D copy = (Graphics2D) g2.create();
            copy.translate(cx, cy);
            copy.rotate(Math.toRadians(45));
            copy.setColor(fill);
            copy.fillRect(-size / 2, -size / 2, size, size);
            copy.setColor(Constants.COLOR_TEXT_MAIN);
            copy.setStroke(new BasicStroke(1.8f));
            copy.drawRect(-size / 2, -size / 2, size, size);
            copy.dispose();
        }

        private void drawCircle(Graphics2D g2, int cx, int cy, int diameter, Color fill) {
            g2.setColor(fill);
            g2.fillOval(cx - diameter / 2, cy - diameter / 2, diameter, diameter);
            g2.setColor(Constants.COLOR_TEXT_MAIN);
            g2.setStroke(new BasicStroke(1.8f));
            g2.drawOval(cx - diameter / 2, cy - diameter / 2, diameter, diameter);
        }
    }

    /**
     * Card container with solid 2px border and 4px hard offset shadow.
     */
    public static class BrutalCard extends JPanel {
        private Color cardColor;
        private final int arc;
        private final int shadowOffset;

        public BrutalCard(Color cardColor, LayoutManager layout) {
            this(cardColor, layout, 14, Constants.SHADOW_OFFSET);
        }

        public BrutalCard(Color cardColor, LayoutManager layout, int arc, int shadowOffset) {
            super(layout);
            this.cardColor = cardColor;
            this.arc = arc;
            this.shadowOffset = shadowOffset;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(16, 18, 16 + shadowOffset, 18 + shadowOffset));
        }

        public void setCardColor(Color cardColor) {
            this.cardColor = cardColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth() - shadowOffset - 1;
            int h = getHeight() - shadowOffset - 1;
            if (w > 0 && h > 0) {
                // Hard offset drop shadow
                g2.setColor(Constants.COLOR_TEXT_MAIN);
                g2.fill(new RoundRectangle2D.Float(shadowOffset, shadowOffset, w, h, arc, arc));

                // Card surface
                g2.setColor(cardColor);
                g2.fill(new RoundRectangle2D.Float(0, 0, w, h, arc, arc));

                // Bold 2px outline
                g2.setColor(Constants.COLOR_TEXT_MAIN);
                g2.setStroke(new BasicStroke(Constants.BORDER_THICKNESS));
                g2.draw(new RoundRectangle2D.Float(1, 1, w - 1, h - 1, arc, arc));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Neo-Brutalist button with bold dark text, 2px outline, hard 4px shadow,
     * and tactile press shift.
     */
    public static class BrutalButton extends JButton {
        private Color fillColor;
        private boolean hovered = false;
        private boolean pressed = false;
        private final int shadowOffset = Constants.SHADOW_OFFSET;

        public BrutalButton(String text, Color fillColor) {
            super(text);
            this.fillColor = fillColor;
            setFont(FONT_BODY_BOLD);
            setForeground(Constants.COLOR_TEXT_MAIN);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(10, 18, 10 + shadowOffset, 18 + shadowOffset));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    pressed = false;
                    repaint();
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    if (isEnabled()) {
                        pressed = true;
                        repaint();
                    }
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    pressed = false;
                    repaint();
                }
            });
        }

        public void setFillColor(Color fillColor) {
            this.fillColor = fillColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth() - shadowOffset - 1;
            int h = getHeight() - shadowOffset - 1;
            int shift = (pressed && isEnabled()) ? 2 : 0;

            if (w > 0 && h > 0) {
                // Hard drop shadow
                g2.setColor(Constants.COLOR_TEXT_MAIN);
                g2.fill(new RoundRectangle2D.Float(shadowOffset, shadowOffset, w, h, 10, 10));

                // Button face
                Color face = isEnabled()
                        ? (hovered ? lighten(fillColor, 0.08f) : fillColor)
                        : new Color(0xE0, 0xDC, 0xD5);
                g2.setColor(face);
                g2.fill(new RoundRectangle2D.Float(shift, shift, w, h, 10, 10));

                // Bold 2px border
                g2.setColor(Constants.COLOR_TEXT_MAIN);
                g2.setStroke(new BasicStroke(Constants.BORDER_THICKNESS));
                g2.draw(new RoundRectangle2D.Float(shift + 1, shift + 1, w - 1, h - 1, 10, 10));

                // Centered label using near-black high-contrast text
                g2.setFont(getFont());
                g2.setColor(isEnabled() ? Constants.COLOR_TEXT_MAIN : Constants.COLOR_TEXT_SECONDARY);
                FontMetrics fm = g2.getFontMetrics();
                int textX = shift + (w - fm.stringWidth(getText())) / 2;
                int textY = shift + (h - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(getText(), textX, textY);
            }
            g2.dispose();
        }

        private Color lighten(Color color, float factor) {
            int r = Math.min(255, (int) (color.getRed() + (255 - color.getRed()) * factor));
            int g = Math.min(255, (int) (color.getGreen() + (255 - color.getGreen()) * factor));
            int b = Math.min(255, (int) (color.getBlue() + (255 - color.getBlue()) * factor));
            return new Color(r, g, b);
        }
    }

    /**
     * Pill-shaped badge label with solid 2px border and small hard shadow.
     */
    public static class BrutalPill extends JLabel {
        private Color pillColor;
        private final int shadowOffset = 2;

        public BrutalPill(String text, Color pillColor) {
            super(text, SwingConstants.CENTER);
            this.pillColor = pillColor;
            setFont(FONT_PILL);
            setForeground(Constants.COLOR_TEXT_MAIN);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(5, 13, 5 + shadowOffset, 13 + shadowOffset));
        }

        public void setPillColor(Color pillColor) {
            this.pillColor = pillColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth() - shadowOffset - 1;
            int h = getHeight() - shadowOffset - 1;
            if (w > 0 && h > 0) {
                g2.setColor(Constants.COLOR_TEXT_MAIN);
                g2.fill(new RoundRectangle2D.Float(shadowOffset, shadowOffset, w, h, h, h));

                g2.setColor(pillColor);
                g2.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));

                g2.setColor(Constants.COLOR_TEXT_MAIN);
                g2.setStroke(new BasicStroke(Constants.BORDER_THICKNESS));
                g2.draw(new RoundRectangle2D.Float(1, 1, w - 1, h - 1, h, h));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Smooth pill progress bar matching the stacked progress bars in UI.jpg.
     */
    public static class BrutalProgressBar extends JComponent {
        private double progress = 1.0; // 0.0 to 1.0
        private Color fillColor = Constants.COLOR_ACCENT;

        public BrutalProgressBar() {
            setPreferredSize(new Dimension(300, 22));
            setMinimumSize(new Dimension(120, 20));
        }

        public void setProgress(double progress) {
            this.progress = Math.max(0.0, Math.min(1.0, progress));
            repaint();
        }

        public void setFillColor(Color fillColor) {
            this.fillColor = fillColor;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int shadow = 3;
            int w = getWidth() - shadow - 1;
            int h = getHeight() - shadow - 1;
            if (w > 0 && h > 0) {
                g2.setColor(Constants.COLOR_TEXT_MAIN);
                g2.fill(new RoundRectangle2D.Float(shadow, shadow, w, h, h, h));

                g2.setColor(Constants.COLOR_SURFACE);
                g2.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));

                int fillWidth = (int) Math.round(w * progress);
                if (fillWidth > 4) {
                    g2.setClip(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, h, h));
                    g2.setColor(fillColor);
                    g2.fillRect(1, 1, fillWidth, h - 2);
                    g2.setClip(null);
                }

                g2.setColor(Constants.COLOR_TEXT_MAIN);
                g2.setStroke(new BasicStroke(Constants.BORDER_THICKNESS));
                g2.draw(new RoundRectangle2D.Float(1, 1, w - 1, h - 1, h, h));
            }
            g2.dispose();
        }
    }

    /**
     * Styles a {@link JTextField} with crisp Neo-Brutalist 2px border and generous padding.
     */
    public static void styleTextField(JTextField field) {
        field.setBackground(Constants.COLOR_SURFACE);
        field.setForeground(Constants.COLOR_TEXT_MAIN);
        field.setCaretColor(Constants.COLOR_TEXT_MAIN);
        Border line = BorderFactory.createLineBorder(Constants.COLOR_TEXT_MAIN, Constants.BORDER_THICKNESS);
        Border pad = BorderFactory.createEmptyBorder(8, 12, 8, 12);
        field.setBorder(BorderFactory.createCompoundBorder(line, pad));
    }

    /**
     * Creates a single letter tile label for displaying scrambled word letters.
     */
    public static JLabel createLetterTile(char letter, Color tileColor) {
        JLabel tile = new JLabel(String.valueOf(letter), SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int shadow = 3;
                int w = getWidth() - shadow - 1;
                int h = getHeight() - shadow - 1;
                g2.setColor(Constants.COLOR_TEXT_MAIN);
                g2.fill(new RoundRectangle2D.Float(shadow, shadow, w, h, 10, 10));
                g2.setColor(tileColor);
                g2.fill(new RoundRectangle2D.Float(0, 0, w, h, 10, 10));
                g2.setColor(Constants.COLOR_TEXT_MAIN);
                g2.setStroke(new BasicStroke(Constants.BORDER_THICKNESS));
                g2.draw(new RoundRectangle2D.Float(1, 1, w - 1, h - 1, 10, 10));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        tile.setFont(FONT_SCRAMBLED_TILE);
        tile.setForeground(Constants.COLOR_TEXT_MAIN);
        tile.setPreferredSize(new Dimension(54, 58));
        tile.setOpaque(false);
        tile.setBorder(BorderFactory.createEmptyBorder(0, 0, 3, 3));
        return tile;
    }

    /**
     * Convenience helper for building a standard Neo-Brutalist section inset.
     */
    public static Insets standardInsets() {
        return new Insets(8, 8, 8, 8);
    }
}
