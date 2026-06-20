import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.*;

public class AutomataVisualizer {
    private static final int NODE_RADIUS = 30;
    private static final int ARROW_SIZE = 10;
    
    public BufferedImage drawAutomaton(Object automaton, String title, int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = image.createGraphics();
        
        // Enable anti-aliasing for smoother graphics
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        
        // Set background
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, width, height);
        
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Arial", Font.BOLD, 14));
        g2d.drawString(title, 10, 20);
        
        // Determine automaton type and get data
        Set<String> states = new HashSet<>();
        Set<String> finalStates = new HashSet<>();
        String startState = "";
        Map<String, Point> nodePositions = new HashMap<>();
        List<TransitionEdge> edges = new ArrayList<>();
        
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
        
        // Calculate node positions in a circle layout
        calculateNodePositions(states, nodePositions, width, height);
        
        // Draw edges first (so they appear behind nodes)
        drawEdges(g2d, edges, nodePositions);
        
        // Draw nodes
        drawNodes(g2d, states, finalStates, startState, nodePositions);
        
        // Draw start arrow
        if (nodePositions.containsKey(startState)) {
            drawStartArrow(g2d, nodePositions.get(startState));
        }
        
        g2d.dispose();
        return image;
    }
    
    private void calculateNodePositions(Set<String> states, Map<String, Point> positions, 
                                      int width, int height) {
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
    }
    
    private List<TransitionEdge> extractTransitionsFromNFA(NFA nfa) {
        List<TransitionEdge> edges = new ArrayList<>();
        Map<String, Map<String, Set<String>>> transitions = nfa.getTransitions();
        
        for (String from : transitions.keySet()) {
            for (String symbol : transitions.get(from).keySet()) {
                for (String to : transitions.get(from).get(symbol)) {
                    edges.add(new TransitionEdge(from, to, symbol));
                }
            }
        }
        
        return edges;
    }
    
    private List<TransitionEdge> extractTransitionsFromDFA(DFA dfa) {
        List<TransitionEdge> edges = new ArrayList<>();
        Map<String, Map<String, String>> transitions = dfa.getTransitions();
        
        for (String from : transitions.keySet()) {
            for (String symbol : transitions.get(from).keySet()) {
                String to = transitions.get(from).get(symbol);
                if (to != null) {
                    edges.add(new TransitionEdge(from, to, symbol));
                }
            }
        }
        
        return edges;
    }
    
    private void drawEdges(Graphics2D g2d, List<TransitionEdge> edges, 
                          Map<String, Point> positions) {
        g2d.setColor(Color.GRAY);
        g2d.setStroke(new BasicStroke(2));
        
        for (TransitionEdge edge : edges) {
            Point from = positions.get(edge.getFrom());
            Point to = positions.get(edge.getTo());
            
            if (from != null && to != null) {
                // Calculate direction vector
                double dx = to.x - from.x;
                double dy = to.y - from.y;
                double distance = Math.sqrt(dx*dx + dy*dy);
                
                // Normalize
                dx /= distance;
                dy /= distance;
                
                // Adjust start and end points to node boundaries
                int startX = from.x + (int)(dx * NODE_RADIUS);
                int startY = from.y + (int)(dy * NODE_RADIUS);
                int endX = to.x - (int)(dx * NODE_RADIUS);
                int endY = to.y - (int)(dy * NODE_RADIUS);
                
                // Draw line
                g2d.drawLine(startX, startY, endX, endY);
                
                // Draw arrow head
                drawArrowHead(g2d, endX, endY, dx, dy);
                
                // Draw label at midpoint
                int midX = (startX + endX) / 2;
                int midY = (startY + endY) / 2;
                
                // Offset label for better visibility
                int labelX = midX - 10;
                int labelY = midY - 10;
                
                g2d.setColor(Color.BLUE);
                g2d.drawString(edge.getLabel(), labelX, labelY);
                g2d.setColor(Color.GRAY);
            }
        }
    }
    
    private void drawNodes(Graphics2D g2d, Set<String> states, Set<String> finalStates,
                          String startState, Map<String, Point> positions) {
        for (String state : states) {
            Point pos = positions.get(state);
            if (pos == null) continue;
            
            // Determine node color and shape
            boolean isStart = state.equals(startState);
            boolean isFinal = finalStates.contains(state);
            
            Color fillColor;
            if (isStart && isFinal) {
                fillColor = new Color(173, 216, 230); // Light blue
            } else if (isStart) {
                fillColor = new Color(144, 238, 144); // Light green
            } else if (isFinal) {
                fillColor = new Color(240, 128, 128); // Light coral
            } else {
                fillColor = Color.WHITE;
            }
            
            // Draw node
            g2d.setColor(fillColor);
            g2d.fillOval(pos.x - NODE_RADIUS, pos.y - NODE_RADIUS, 
                        NODE_RADIUS * 2, NODE_RADIUS * 2);
            
            // Draw border
            g2d.setColor(Color.BLACK);
            g2d.setStroke(new BasicStroke(2));
            g2d.drawOval(pos.x - NODE_RADIUS, pos.y - NODE_RADIUS, 
                        NODE_RADIUS * 2, NODE_RADIUS * 2);
            
            // Draw double circle for final states
            if (isFinal) {
                g2d.drawOval(pos.x - NODE_RADIUS + 5, pos.y - NODE_RADIUS + 5, 
                           (NODE_RADIUS - 5) * 2, (NODE_RADIUS - 5) * 2);
            }
            
            // Draw state label
            g2d.setColor(Color.BLACK);
            g2d.setFont(new Font("Arial", Font.BOLD, 12));
            FontMetrics fm = g2d.getFontMetrics();
            int textWidth = fm.stringWidth(state);
            int textHeight = fm.getHeight();
            g2d.drawString(state, pos.x - textWidth/2, pos.y + textHeight/4);
        }
    }
    
    private void drawStartArrow(Graphics2D g2d, Point startPos) {
        int arrowX = startPos.x - NODE_RADIUS - 40;
        int arrowY = startPos.y;
        
        g2d.setColor(Color.BLACK);
        g2d.setStroke(new BasicStroke(2));
        
        // Draw arrow line
        g2d.drawLine(arrowX, arrowY, startPos.x - NODE_RADIUS, arrowY);
        
        // Draw arrow head
        Polygon arrowHead = new Polygon();
        arrowHead.addPoint(startPos.x - NODE_RADIUS, arrowY);
        arrowHead.addPoint(startPos.x - NODE_RADIUS - ARROW_SIZE, arrowY - ARROW_SIZE/2);
        arrowHead.addPoint(startPos.x - NODE_RADIUS - ARROW_SIZE, arrowY + ARROW_SIZE/2);
        g2d.fillPolygon(arrowHead);
        
        // Draw "start" label
        g2d.drawString("start", arrowX - 30, arrowY - 10);
    }
    
    private void drawArrowHead(Graphics2D g2d, int x, int y, double dx, double dy) {
        // Calculate perpendicular vector for arrow wings
        double perpX = -dy;
        double perpY = dx;
        
        Polygon arrowHead = new Polygon();
        arrowHead.addPoint(x, y);
        arrowHead.addPoint(x - (int)(dx * ARROW_SIZE) + (int)(perpX * ARROW_SIZE/2),
                         y - (int)(dy * ARROW_SIZE) + (int)(perpY * ARROW_SIZE/2));
        arrowHead.addPoint(x - (int)(dx * ARROW_SIZE) - (int)(perpX * ARROW_SIZE/2),
                         y - (int)(dy * ARROW_SIZE) - (int)(perpY * ARROW_SIZE/2));
        
        g2d.setColor(Color.GRAY);
        g2d.fillPolygon(arrowHead);
    }
}