import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.awt.image.BufferedImage;
import java.awt.*;
import javax.swing.*;
import java.io.File;
import javax.imageio.ImageIO;

public class AutomataVisualizer {
    private static final int STATE_RADIUS = 30;
    private static final int ARROW_SIZE = 10;
    
    public ImageIcon drawAutomaton(Object automaton, String title, int width, int height) {
        // Create image
        Image image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = (Graphics2D) image.getGraphics();
        
        // Setup graphics
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        
        // Fill background
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, width, height);
        
        // Draw title
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Arial", Font.BOLD, 16));
        FontMetrics fm = g2d.getFontMetrics();
        int titleWidth = fm.stringWidth(title);
        g2d.drawString(title, (width - titleWidth) / 2, 30);
        
        // Get automaton data
        Set<String> states = new HashSet<>();
        Set<String> finalStates = new HashSet<>();
        String startState = "";
        java.util.List<TransitionEdge> edges = new ArrayList<>();
        
        if (automaton instanceof NFA) {
            NFA nfa = (NFA) automaton;
            states = nfa.getStates();
            finalStates = nfa.getFinalStates();
            startState = nfa.getStartState();
            edges = extractTransitionsFromNFA(nfa);
        } else if (automaton instanceof DFA) {
            DFA dfa = (DFA) automaton;
            states = dfa.getStates();
            finalStates = dfa.getFinalStates();
            startState = dfa.getStartState();
            edges = extractTransitionsFromDFA(dfa);
        }
        
        // Calculate positions
        Map<String, Point> positions = calculatePositions(states, width, height);
        
        // Draw edges first (so they appear behind states)
        drawEdges(g2d, edges, positions);
        
        // Draw states
        drawStates(g2d, states, finalStates, startState, positions);
        
        // Draw start arrow
        if (positions.containsKey(startState)) {
            drawStartArrow(g2d, positions.get(startState));
        }
        
        g2d.dispose();
        return new ImageIcon(image);
    }
    
    private Map<String, Point> calculatePositions(Set<String> states, int width, int height) {
        Map<String, Point> positions = new HashMap<>();
        int centerX = width / 2;
        int centerY = height / 2;
        int radius = Math.min(width, height) / 3;
        
        double angleStep = 2 * Math.PI / states.size();
        int i = 0;
        
        for (String state : states) {
            double angle = i * angleStep;
            int x = (int)(centerX + radius * Math.cos(angle));
            int y = (int)(centerY + radius * Math.sin(angle));
            positions.put(state, new Point(x, y));
            i++;
        }
        
        return positions;
    }
    
    private java.util.List<TransitionEdge> extractTransitionsFromNFA(NFA nfa) {
        java.util.List<TransitionEdge> edges = new ArrayList<>();
        Map<String, Map<String, Set<String>>> transitions = nfa.getTransitions();
        
        for (Map.Entry<String, Map<String, Set<String>>> fromEntry : transitions.entrySet()) {
            String from = fromEntry.getKey();
            for (Map.Entry<String, Set<String>> symbolEntry : fromEntry.getValue().entrySet()) {
                String symbol = symbolEntry.getKey();
                for (String to : symbolEntry.getValue()) {
                    edges.add(new TransitionEdge(from, to, symbol));
                }
            }
        }
        
        return edges;
    }
    
    private java.util.List<TransitionEdge> extractTransitionsFromDFA(DFA dfa) {
        java.util.List<TransitionEdge> edges = new ArrayList<>();
        Map<String, Map<String, String>> transitions = dfa.getTransitions();
        
        for (Map.Entry<String, Map<String, String>> fromEntry : transitions.entrySet()) {
            String from = fromEntry.getKey();
            for (Map.Entry<String, String> symbolEntry : fromEntry.getValue().entrySet()) {
                String symbol = symbolEntry.getKey();
                String to = symbolEntry.getValue();
                edges.add(new TransitionEdge(from, to, symbol));
            }
        }
        
        return edges;
    }
    
    private void drawEdges(Graphics2D g2d, java.util.List<TransitionEdge> edges, 
                          Map<String, Point> positions) {
        g2d.setStroke(new BasicStroke(2));
        
        for (TransitionEdge edge : edges) {
            Point from = positions.get(edge.getFrom());
            Point to = positions.get(edge.getTo());
            
            if (from != null && to != null) {
                // Self-loop
                if (from.equals(to)) {
                    drawSelfLoop(g2d, from, edge.getLabel());
                } else {
                    drawRegularEdge(g2d, from, to, edge.getLabel());
                }
            }
        }
    }
    
    private void drawRegularEdge(Graphics2D g2d, Point from, Point to, String label) {
        // Calculate vector
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double distance = Math.sqrt(dx * dx + dy * dy);
        
        // Normalize
        dx /= distance;
        dy /= distance;
        
        // Adjust endpoints to state boundaries
        int startX = from.x + (int)(dx * STATE_RADIUS);
        int startY = from.y + (int)(dy * STATE_RADIUS);
        int endX = to.x - (int)(dx * STATE_RADIUS);
        int endY = to.y - (int)(dy * STATE_RADIUS);
        
        // Draw line
        g2d.setColor(Color.BLACK);
        g2d.drawLine(startX, startY, endX, endY);
        
        // Draw arrowhead
        drawArrowHead(g2d, endX, endY, dx, dy);
        
        // Draw label
        int midX = (startX + endX) / 2;
        int midY = (startY + endY) / 2;
        
        // Offset label perpendicular to line
        int offsetX = (int)(-dy * 20);
        int offsetY = (int)(dx * 20);
        
        g2d.setColor(Color.BLUE);
        g2d.setFont(new Font("Arial", Font.PLAIN, 12));
        g2d.drawString(label, midX + offsetX - 10, midY + offsetY - 10);
    }
    
    private void drawSelfLoop(Graphics2D g2d, Point point, String label) {
        int x = point.x - STATE_RADIUS;
        int y = point.y - STATE_RADIUS * 2;
        int width = STATE_RADIUS * 2;
        int height = STATE_RADIUS * 2;
        
        g2d.setColor(Color.BLACK);
        g2d.drawArc(x, y, width, height, 0, 360);
        
        // Draw arrow
        int arrowX = point.x;
        int arrowY = point.y - STATE_RADIUS * 2;
        Polygon arrow = new Polygon();
        arrow.addPoint(arrowX, arrowY);
        arrow.addPoint(arrowX - ARROW_SIZE, arrowY + ARROW_SIZE);
        arrow.addPoint(arrowX + ARROW_SIZE, arrowY + ARROW_SIZE);
        g2d.fillPolygon(arrow);
        
        // Draw label
        g2d.setColor(Color.BLUE);
        g2d.setFont(new Font("Arial", Font.PLAIN, 12));
        g2d.drawString(label, point.x - 10, point.y - STATE_RADIUS * 2 - 10);
    }
    
    private void drawArrowHead(Graphics2D g2d, int x, int y, double dx, double dy) {
        double perpX = -dy;
        double perpY = dx;
        
        Polygon arrow = new Polygon();
        arrow.addPoint(x, y);
        arrow.addPoint(x - (int)(dx * ARROW_SIZE) + (int)(perpX * ARROW_SIZE / 2),
                      y - (int)(dy * ARROW_SIZE) + (int)(perpY * ARROW_SIZE / 2));
        arrow.addPoint(x - (int)(dx * ARROW_SIZE) - (int)(perpX * ARROW_SIZE / 2),
                      y - (int)(dy * ARROW_SIZE) - (int)(perpY * ARROW_SIZE / 2));
        
        g2d.fillPolygon(arrow);
    }
    
    private void drawStates(Graphics2D g2d, Set<String> states, 
                           Set<String> finalStates, String startState,
                           Map<String, Point> positions) {
        for (String state : states) {
            Point pos = positions.get(state);
            if (pos == null) continue;
            
            // Determine state color
            Color fillColor;
            if (state.equals(startState) && finalStates.contains(state)) {
                fillColor = new Color(200, 255, 200); // Light green for start & final
            } else if (state.equals(startState)) {
                fillColor = Color.GREEN; // Green for start state
            } else if (finalStates.contains(state)) {
                fillColor = new Color(200, 200, 255); // Light blue for final states
            } else if (state.equals("∅")) {
                fillColor = Color.RED; // Red for dead state
            } else {
                fillColor = Color.WHITE; // White for normal states
            }
            
            // Draw state circle
            g2d.setColor(fillColor);
            g2d.fillOval(pos.x - STATE_RADIUS, pos.y - STATE_RADIUS,
                        STATE_RADIUS * 2, STATE_RADIUS * 2);
            
            // Draw border
            g2d.setColor(Color.BLACK);
            g2d.setStroke(new BasicStroke(2));
            g2d.drawOval(pos.x - STATE_RADIUS, pos.y - STATE_RADIUS,
                        STATE_RADIUS * 2, STATE_RADIUS * 2);
            
            // Draw double circle for final states
            if (finalStates.contains(state)) {
                g2d.drawOval(pos.x - STATE_RADIUS + 5, pos.y - STATE_RADIUS + 5,
                           (STATE_RADIUS - 5) * 2, (STATE_RADIUS - 5) * 2);
            }
            
            // Draw state label
            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("Arial", Font.BOLD, 14));
            FontMetrics fm = g2d.getFontMetrics();
            int textWidth = fm.stringWidth(state);
            int textHeight = fm.getHeight();
            g2d.drawString(state, pos.x - textWidth / 2, pos.y + textHeight / 4);
        }
    }
    
    private void drawStartArrow(Graphics2D g2d, Point startPos) {
        int arrowX = startPos.x - STATE_RADIUS - 50;
        int arrowY = startPos.y;
        
        g2d.setColor(Color.BLACK);
        g2d.setStroke(new BasicStroke(2));
        
        // Draw arrow line
        g2d.drawLine(arrowX, arrowY, startPos.x - STATE_RADIUS, arrowY);
        
        // Draw arrow head
        Polygon arrowHead = new Polygon();
        arrowHead.addPoint(startPos.x - STATE_RADIUS, arrowY);
        arrowHead.addPoint(startPos.x - STATE_RADIUS - ARROW_SIZE, arrowY - ARROW_SIZE / 2);
        arrowHead.addPoint(startPos.x - STATE_RADIUS - ARROW_SIZE, arrowY + ARROW_SIZE / 2);
        g2d.fillPolygon(arrowHead);
        
        // Draw "start" label
        g2d.drawString("start", arrowX - 30, arrowY - 10);
    }
}