// Visualize.java
import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;

public class Visualize extends JPanel {
    private Automaton auto; // Generic, but use DFA or NFA
    private boolean isNFA;
    private Map<String, Point> statePositions;

    public Visualize(Automaton auto, boolean isNFA) {
        this.auto = auto;
        this.isNFA = isNFA;
        layoutStates();
    }

    private void layoutStates() {
        statePositions = new HashMap<>();
        java.util.List<String> stateList = new java.util.ArrayList<>(auto.getStates());
        int n = stateList.size();
        int radius = 200;
        int centerX = 400;
        int centerY = 300;
        for (int i = 0; i < n; i++) {
            double angle = 2 * Math.PI * i / n;
            int x = (int) (centerX + radius * Math.cos(angle));
            int y = (int) (centerY + radius * Math.sin(angle));
            statePositions.put(stateList.get(i), new Point(x, y));
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Draw transitions
        drawTransitions(g2d);

        // Draw states
        for (String state : auto.getStates()) {
            Point p = statePositions.get(state);
            if (state.equals(auto.getStart())) {
                g2d.setColor(Color.GREEN);
            } else if (auto.getFinals().contains(state)) {
                g2d.setColor(Color.BLUE);
                // Double circle for final
                g2d.drawOval(p.x - 25, p.y - 25, 50, 50);
                g2d.drawOval(p.x - 20, p.y - 20, 40, 40);
                g2d.setColor(Color.BLACK);
            } else if (state.equals("TRAP")) {
                g2d.setColor(Color.RED);
            } else {
                g2d.setColor(Color.BLACK);
            }
            g2d.drawOval(p.x - 20, p.y - 20, 40, 40);
            g2d.drawString(state, p.x - 10, p.y + 5);
        }

        // Start arrow
        Point startP = statePositions.get(auto.getStart());
        g2d.setColor(Color.GREEN);
        g2d.drawLine(startP.x - 40, startP.y, startP.x - 20, startP.y);
    }

    private void drawTransitions(Graphics2D g2d) {
        // Simplified: draw lines between states
        // Full: for each transition, draw arrow with label
        g2d.setColor(Color.BLACK);
        BasicStroke dashed = new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{9}, 0);
        for (String from : auto.getStates()) {
            Point fromP = statePositions.get(from);
            // Assume transitions map
            // For each sym to toStates
            // Draw curved lines if multiple
        }
    }

    // Automaton interface
    public interface Automaton {
        java.util.Set<String> getStates();
        java.util.Set<Character> getAlphabet();
        String getStart();
        java.util.Set<String> getFinals();
    }
}