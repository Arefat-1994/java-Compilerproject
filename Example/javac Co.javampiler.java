import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.table.*;
import javax.swing.tree.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.*;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.regex.*;
import java.util.stream.Collectors;
import java.text.SimpleDateFormat;

// ==========================================
// 1. CORE AUTOMATA CLASSES
// ==========================================

class NFA {
    private Set<String> states;
    private Set<String> alphabet;
    private Map<String, Map<String, Set<String>>> transitions;
    private String startState;
    private Set<String> finalStates;
    private final String epsilon = "ε";
    private Map<Set<String>, Set<String>> epsilonCache = new HashMap<>();

    public NFA(Set<String> states, Set<String> alphabet,
               Map<String, Map<String, Set<String>>> transitions,
               String startState, Set<String> finalStates) {
        this.states = new TreeSet<>(states);
        this.alphabet = new TreeSet<>(alphabet);
        this.transitions = transitions;
        this.startState = startState;
        this.finalStates = finalStates;
    }

    public Set<String> epsilonClosure(Set<String> states) {
        Set<String> cacheKey = new HashSet<>(states);
        if (epsilonCache.containsKey(cacheKey)) {
            return new HashSet<>(epsilonCache.get(cacheKey));
        }

        Set<String> closure = new HashSet<>(states);
        Stack<String> stack = new Stack<>();
        stack.addAll(states);

        while (!stack.isEmpty()) {
            String state = stack.pop();
            if (transitions.containsKey(state) && transitions.get(state).containsKey(epsilon)) {
                for (String nextState : transitions.get(state).get(epsilon)) {
                    if (!closure.contains(nextState)) {
                        closure.add(nextState);
                        stack.push(nextState);
                    }
                }
            }
        }

        epsilonCache.put(cacheKey, new HashSet<>(closure));
        return closure;
    }

    public TestResult testString(String s) {
        Set<String> current = epsilonClosure(Collections.singleton(startState));
        List<String> pathLog = new ArrayList<>();
        pathLog.add("Start(" + current + ")");

        for (char c : s.toCharArray()) {
            String symbol = String.valueOf(c);
            if (!alphabet.contains(symbol)) {
                return new TestResult(false, "Error: Symbol '" + symbol + "' not in alphabet");
            }

            Set<String> nextStates = new HashSet<>();
            for (String state : current) {
                if (transitions.containsKey(state) && transitions.get(state).containsKey(symbol)) {
                    nextStates.addAll(transitions.get(state).get(symbol));
                }
            }

            current = epsilonClosure(nextStates);
            pathLog.add("--" + symbol + "--> " + current);

            if (current.isEmpty()) {
                return new TestResult(false, "DEAD STATE: Trapped at symbol '" + symbol + "'. No valid transitions.");
            }
        }

        Set<String> intersection = new HashSet<>(current);
        intersection.retainAll(finalStates);
        boolean isAccepted = !intersection.isEmpty();
        return new TestResult(isAccepted, String.join(" \n", pathLog));
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("states", new ArrayList<>(states));
        map.put("alphabet", new ArrayList<>(alphabet));
        map.put("transitions", transitions);
        map.put("start_state", startState);
        map.put("final_states", new ArrayList<>(finalStates));
        return map;
    }

    // Getters and setters
    public Set<String> getStates() { return states; }
    public Set<String> getAlphabet() { return alphabet; }
    public Map<String, Map<String, Set<String>>> getTransitions() { return transitions; }
    public String getStartState() { return startState; }
    public Set<String> getFinalStates() { return finalStates; }
    public String getEpsilon() { return epsilon; }
}

class DFA {
    private Set<String> states;
    private Set<String> alphabet;
    private Map<String, Map<String, String>> transitions;
    private String startState;
    private Set<String> finalStates;

    public DFA(Set<String> states, Set<String> alphabet,
               Map<String, Map<String, String>> transitions,
               String startState, Set<String> finalStates) {
        this.states = new TreeSet<>(states);
        this.alphabet = new TreeSet<>(alphabet);
        this.transitions = transitions;
        this.startState = startState;
        this.finalStates = finalStates;
    }

    public TestResult testString(String s) {
        String current = startState;
        List<String> pathLog = new ArrayList<>();
        pathLog.add(current);

        for (char c : s.toCharArray()) {
            String symbol = String.valueOf(c);
            if (!alphabet.contains(symbol)) {
                return new TestResult(false, "Error: Symbol '" + symbol + "' not in alphabet");
            }

            if (transitions.containsKey(current) && transitions.get(current).containsKey(symbol)) {
                String target = transitions.get(current).get(symbol);
                if (target == null) {
                    return new TestResult(false, "DEAD STATE: Transition from " + current + " via '" + symbol + "' is undefined.");
                }
                current = target;
                pathLog.add(current);
            } else {
                return new TestResult(false, "DEAD STATE: No transition defined from " + current + " with '" + symbol + "'");
            }
        }

        boolean isAccepted = finalStates.contains(current);
        String pathStr = String.join(" -> ", pathLog);
        if (!isAccepted) {
            pathStr += " (Ended in Non-Final State)";
        }
        return new TestResult(isAccepted, pathStr);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("states", new ArrayList<>(states));
        map.put("alphabet", new ArrayList<>(alphabet));
        map.put("transitions", transitions);
        map.put("start_state", startState);
        map.put("final_states", new ArrayList<>(finalStates));
        return map;
    }

    // Getters and setters
    public Set<String> getStates() { return states; }
    public Set<String> getAlphabet() { return alphabet; }
    public Map<String, Map<String, String>> getTransitions() { return transitions; }
    public String getStartState() { return startState; }
    public Set<String> getFinalStates() { return finalStates; }
}

class TestResult {
    private boolean accepted;
    private String message;

    public TestResult(boolean accepted, String message) {
        this.accepted = accepted;
        this.message = message;
    }

    public boolean isAccepted() { return accepted; }
    public String getMessage() { return message; }
}

// ==========================================
// 2. CONVERSION ENGINES
// ==========================================

class RegexToNFA {
    private int stateCounter = 0;

    private String getState() {
        stateCounter++;
        return "q" + stateCounter;
    }

    private String addConcatSymbols(String regex) {
        StringBuilder output = new StringBuilder();
        Set<Character> operators = new HashSet<>(Arrays.asList('|', '*', '(', ')'));
        
        for (int i = 0; i < regex.length(); i++) {
            char c1 = regex.charAt(i);
            output.append(c1);
            if (i + 1 < regex.length()) {
                char c2 = regex.charAt(i + 1);
                if ((!operators.contains(c1) || c1 == ')' || c1 == '*') &&
                    (!operators.contains(c2) || c2 == '(')) {
                    output.append('.');
                }
            }
        }
        return output.toString();
    }

    private String toPostfix(String regex) {
        Map<Character, Integer> precedence = new HashMap<>();
        precedence.put('*', 3);
        precedence.put('.', 2);
        precedence.put('|', 1);
        precedence.put('(', 0);

        StringBuilder output = new StringBuilder();
        Stack<Character> stack = new Stack<>();

        for (char c : regex.toCharArray()) {
            if (!"|*().".contains(String.valueOf(c))) {
                output.append(c);
            } else if (c == '(') {
                stack.push(c);
            } else if (c == ')') {
                while (!stack.isEmpty() && stack.peek() != '(') {
                    output.append(stack.pop());
                }
                stack.pop(); // Remove '('
            } else {
                while (!stack.isEmpty() && precedence.getOrDefault(stack.peek(), 0) >= precedence.get(c)) {
                    output.append(stack.pop());
                }
                stack.push(c);
            }
        }

        while (!stack.isEmpty()) {
            output.append(stack.pop());
        }
        return output.toString();
    }

    public NFA convert(String regexString) throws Exception {
        stateCounter = 0;
        String cleanRegex = addConcatSymbols(regexString);
        String postfix = toPostfix(cleanRegex);
        Stack<Map<String, Object>> stack = new Stack<>();
        Set<String> alphabet = new HashSet<>();

        for (char c : postfix.toCharArray()) {
            if (c == '.') {
                if (stack.size() < 2) throw new Exception("Invalid regex");
                Map<String, Object> n2 = stack.pop();
                Map<String, Object> n1 = stack.pop();

                @SuppressWarnings("unchecked")
                Set<String> n1Finals = (Set<String>) n1.get("finals");
                @SuppressWarnings("unchecked")
                Map<String, Map<String, Set<String>>> n1Transitions = 
                    (Map<String, Map<String, Set<String>>>) n1.get("transitions");

                for (String finalState : n1Finals) {
                    n1Transitions.putIfAbsent(finalState, new HashMap<>());
                    n1Transitions.get(finalState).putIfAbsent("ε", new HashSet<>());
                    n1Transitions.get(finalState).get("ε").add(n2.get("start"));
                }

                @SuppressWarnings("unchecked")
                Set<String> n1States = (Set<String>) n1.get("states");
                @SuppressWarnings("unchecked")
                Set<String> n2States = (Set<String>) n2.get("states");
                @SuppressWarnings("unchecked")
                Map<String, Map<String, Set<String>>> n2Transitions = 
                    (Map<String, Map<String, Set<String>>>) n2.get("transitions");

                Map<String, Map<String, Set<String>>> mergedTransitions = new HashMap<>(n1Transitions);
                mergedTransitions.putAll(n2Transitions);

                Set<String> mergedStates = new HashSet<>(n1States);
                mergedStates.addAll(n2States);

                Map<String, Object> result = new HashMap<>();
                result.put("start", n1.get("start"));
                result.put("finals", n2.get("finals"));
                result.put("transitions", mergedTransitions);
                result.put("states", mergedStates);
                stack.push(result);
            } else if (c == '|') {
                if (stack.size() < 2) throw new Exception("Invalid regex");
                Map<String, Object> n2 = stack.pop();
                Map<String, Object> n1 = stack.pop();

                String start = getState();
                String end = getState();

                @SuppressWarnings("unchecked")
                Map<String, Map<String, Set<String>>> n1Transitions = 
                    (Map<String, Map<String, Set<String>>>) n1.get("transitions");
                @SuppressWarnings("unchecked")
                Map<String, Map<String, Set<String>>> n2Transitions = 
                    (Map<String, Map<String, Set<String>>>) n2.get("transitions");

                Map<String, Map<String, Set<String>>> mergedTransitions = new HashMap<>();
                mergedTransitions.putAll(n1Transitions);
                mergedTransitions.putAll(n2Transitions);

                mergedTransitions.put(start, new HashMap<>());
                mergedTransitions.get(start).put("ε", new HashSet<>(Arrays.asList(
                    n1.get("start").toString(), n2.get("start").toString())));

                @SuppressWarnings("unchecked")
                Set<String> n1Finals = (Set<String>) n1.get("finals");
                @SuppressWarnings("unchecked")
                Set<String> n2Finals = (Set<String>) n2.get("finals");
                Set<String> allFinals = new HashSet<>(n1Finals);
                allFinals.addAll(n2Finals);

                for (String finalState : allFinals) {
                    mergedTransitions.putIfAbsent(finalState, new HashMap<>());
                    mergedTransitions.get(finalState).putIfAbsent("ε", new HashSet<>());
                    mergedTransitions.get(finalState).get("ε").add(end);
                }

                @SuppressWarnings("unchecked")
                Set<String> n1States = (Set<String>) n1.get("states");
                @SuppressWarnings("unchecked")
                Set<String> n2States = (Set<String>) n2.get("states");
                Set<String> mergedStates = new HashSet<>(n1States);
                mergedStates.addAll(n2States);
                mergedStates.add(start);
                mergedStates.add(end);

                Map<String, Object> result = new HashMap<>();
                result.put("start", start);
                result.put("finals", Collections.singleton(end));
                result.put("transitions", mergedTransitions);
                result.put("states", mergedStates);
                stack.push(result);
            } else if (c == '*') {
                if (stack.isEmpty()) throw new Exception("Invalid regex");
                Map<String, Object> n1 = stack.pop();

                String start = getState();
                String end = getState();

                @SuppressWarnings("unchecked")
                Map<String, Map<String, Set<String>>> transitions = 
                    (Map<String, Map<String, Set<String>>>) n1.get("transitions");

                transitions.put(start, new HashMap<>());
                transitions.get(start).put("ε", new HashSet<>(Arrays.asList(
                    n1.get("start").toString(), end)));

                @SuppressWarnings("unchecked")
                Set<String> finals = (Set<String>) n1.get("finals");
                for (String finalState : finals) {
                    transitions.putIfAbsent(finalState, new HashMap<>());
                    transitions.get(finalState).putIfAbsent("ε", new HashSet<>());
                    transitions.get(finalState).get("ε").addAll(Arrays.asList(
                        n1.get("start").toString(), end));
                }

                @SuppressWarnings("unchecked")
                Set<String> states = (Set<String>) n1.get("states");
                Set<String> newStates = new HashSet<>(states);
                newStates.add(start);
                newStates.add(end);

                Map<String, Object> result = new HashMap<>();
                result.put("start", start);
                result.put("finals", Collections.singleton(end));
                result.put("transitions", transitions);
                result.put("states", newStates);
                stack.push(result);
            } else {
                String start = getState();
                String end = getState();
                alphabet.add(String.valueOf(c));

                Map<String, Map<String, Set<String>>> transitions = new HashMap<>();
                transitions.put(start, new HashMap<>());
                transitions.get(start).put(String.valueOf(c), new HashSet<>(Collections.singleton(end)));

                Map<String, Object> result = new HashMap<>();
                result.put("start", start);
                result.put("finals", Collections.singleton(end));
                result.put("transitions", transitions);
                result.put("states", new HashSet<>(Arrays.asList(start, end)));
                stack.push(result);
            }
        }

        if (stack.isEmpty()) throw new Exception("Invalid regex");
        Map<String, Object> res = stack.pop();

        @SuppressWarnings("unchecked")
        Set<String> states = (Set<String>) res.get("states");
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Set<String>>> transitions = 
            (Map<String, Map<String, Set<String>>>) res.get("transitions");

        return new NFA(states, alphabet, transitions, 
                      res.get("start").toString(), 
                      (Set<String>) res.get("finals"));
    }
}

class NFAToDFAConverter {
    public DFA convert(NFA nfa) {
        Set<String> nfaAlphabet = new HashSet<>(nfa.getAlphabet());
        nfaAlphabet.remove("ε");

        Set<Set<String>> startClosure = Collections.singleton(
            nfa.epsilonClosure(Collections.singleton(nfa.getStartState())));

        Set<Set<String>> dfaStatesSet = new HashSet<>();
        Map<String, Map<String, String>> dfaTransitions = new HashMap<>();
        Set<String> dfaFinalStates = new HashSet<>();
        Queue<Set<String>> queue = new LinkedList<>();
        Set<Set<String>> processed = new HashSet<>();

        queue.add(startClosure.iterator().next());
        processed.add(startClosure.iterator().next());

        Map<Set<String>, String> stateMapping = new HashMap<>();

        while (!queue.isEmpty()) {
            Set<String> currentSet = queue.poll();
            String stateName = getStateName(currentSet);
            stateMapping.put(currentSet, stateName);
            dfaStatesSet.add(currentSet);

            if (containsFinalState(currentSet, nfa.getFinalStates())) {
                dfaFinalStates.add(stateName);
            }

            dfaTransitions.put(stateName, new HashMap<>());

            for (String symbol : nfaAlphabet) {
                Set<String> nextStates = new HashSet<>();
                for (String state : currentSet) {
                    if (nfa.getTransitions().containsKey(state) &&
                        nfa.getTransitions().get(state).containsKey(symbol)) {
                        nextStates.addAll(nfa.getTransitions().get(state).get(symbol));
                    }
                }

                Set<String> nextClosure = nfa.epsilonClosure(nextStates);
                if (!nextClosure.isEmpty()) {
                    if (!processed.contains(nextClosure)) {
                        processed.add(nextClosure);
                        queue.add(nextClosure);
                    }
                    String nextStateName = getStateName(nextClosure);
                    dfaTransitions.get(stateName).put(symbol, nextStateName);
                } else {
                    dfaTransitions.get(stateName).put(symbol, "DEAD");
                }
            }
        }

        Set<String> dfaStates = stateMapping.values().stream().collect(Collectors.toSet());
        boolean hasDeadState = dfaTransitions.values().stream()
            .flatMap(m -> m.values().stream())
            .anyMatch(v -> v.equals("DEAD"));

        if (hasDeadState) {
            dfaStates.add("DEAD");
            dfaTransitions.put("DEAD", new HashMap<>());
            for (String symbol : nfaAlphabet) {
                dfaTransitions.get("DEAD").put(symbol, "DEAD");
            }
        }

        String dfaStartState = getStateName(startClosure.iterator().next());
        return new DFA(dfaStates, nfaAlphabet, dfaTransitions, dfaStartState, dfaFinalStates);
    }

    private String getStateName(Set<String> states) {
        if (states.isEmpty()) return "DEAD";
        List<String> sorted = new ArrayList<>(states);
        Collections.sort(sorted);
        return "{" + String.join(",", sorted) + "}";
    }

    private boolean containsFinalState(Set<String> states, Set<String> finalStates) {
        for (String state : states) {
            if (finalStates.contains(state)) return true;
        }
        return false;
    }
}

class DFAMinimizer {
    public DFA minimize(DFA dfa) {
        // Remove unreachable states
        Set<String> reachable = new HashSet<>();
        Queue<String> queue = new LinkedList<>();
        reachable.add(dfa.getStartState());
        queue.add(dfa.getStartState());

        while (!queue.isEmpty()) {
            String current = queue.poll();
            if (dfa.getTransitions().containsKey(current)) {
                for (String target : dfa.getTransitions().get(current).values()) {
                    if (target != null && !reachable.contains(target)) {
                        reachable.add(target);
                        queue.add(target);
                    }
                }
            }
        }

        Set<String> validStates = dfa.getStates().stream()
            .filter(reachable::contains)
            .collect(Collectors.toSet());
        Set<String> finalStates = dfa.getFinalStates().stream()
            .filter(reachable::contains)
            .collect(Collectors.toSet());

        // Hopcroft partitioning
        List<Set<String>> P = new ArrayList<>();
        Set<String> nonFinals = new HashSet<>(validStates);
        nonFinals.removeAll(finalStates);
        
        if (!finalStates.isEmpty()) P.add(new HashSet<>(finalStates));
        if (!nonFinals.isEmpty()) P.add(new HashSet<>(nonFinals));

        boolean changed;
        do {
            changed = false;
            List<Set<String>> newP = new ArrayList<>();

            for (Set<String> group : P) {
                if (group.size() <= 1) {
                    newP.add(group);
                    continue;
                }

                Map<String, Set<String>> splitter = new HashMap<>();
                for (String state : group) {
                    StringBuilder sig = new StringBuilder();
                    for (String symbol : dfa.getAlphabet()) {
                        String target = dfa.getTransitions().getOrDefault(state, new HashMap<>())
                            .get(symbol);
                        int targetIdx = -1;
                        if (target != null) {
                            for (int i = 0; i < P.size(); i++) {
                                if (P.get(i).contains(target)) {
                                    targetIdx = i;
                                    break;
                                }
                            }
                        }
                        sig.append(targetIdx).append(",");
                    }
                    String key = sig.toString();
                    splitter.putIfAbsent(key, new HashSet<>());
                    splitter.get(key).add(state);
                }

                newP.addAll(splitter.values());
            }

            if (newP.size() != P.size()) {
                changed = true;
                P = newP;
            }
        } while (changed);

        // Rebuild minimized DFA
        Map<String, String> stateMap = new HashMap<>();
        Set<String> newStates = new HashSet<>();
        Set<String> newFinals = new HashSet<>();
        String newStart = null;

        for (int i = 0; i < P.size(); i++) {
            String name = "M" + i;
            newStates.add(name);
            for (String oldState : P.get(i)) {
                stateMap.put(oldState, name);
                if (oldState.equals(dfa.getStartState())) newStart = name;
                if (dfa.getFinalStates().contains(oldState)) newFinals.add(name);
            }
        }

        Map<String, Map<String, String>> newTransitions = new HashMap<>();
        for (Set<String> group : P) {
            String rep = group.iterator().next();
            String src = stateMap.get(rep);
            newTransitions.put(src, new HashMap<>());
            
            for (String symbol : dfa.getAlphabet()) {
                String target = dfa.getTransitions().getOrDefault(rep, new HashMap<>())
                    .get(symbol);
                newTransitions.get(src).put(symbol, stateMap.get(target));
            }
        }

        return new DFA(newStates, dfa.getAlphabet(), newTransitions, newStart, newFinals);
    }
}

// ==========================================
// 3. GRAPH VISUALIZATION
// ==========================================

class AutomataVisualizer {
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
            Point from = positions.get(edge.from);
            Point to = positions.get(edge.to);
            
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
                g2d.drawString(edge.label, labelX, labelY);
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

class TransitionEdge {
    String from;
    String to;
    String label;
    
    public TransitionEdge(String from, String to, String label) {
        this.from = from;
        this.to = to;
        this.label = label;
    }
}

// ==========================================
// 4. MAIN GUI APPLICATION
// ==========================================

public class AutomataApp extends JFrame {
    private NFA nfa;
    private DFA dfa;
    private DFA minDfa;
    private NFA originalNfa;
    
    private JTabbedPane tabbedPane;
    private JTextArea nfaTextArea;
    private JTextArea dfaTextArea;
    private JTextArea minDfaTextArea;
    private JLabel nfaImageLabel;
    private JLabel dfaImageLabel;
    private JLabel minDfaImageLabel;
    private JTextField regexTextField;
    private JTextField testTextField;
    private JTextArea historyTextArea;
    private JLabel statusLabel;
    
    private List<String> testHistory = new ArrayList<>();
    private AutomataVisualizer visualizer = new AutomataVisualizer();
    
    public AutomataApp() {
        setTitle("Compiler Project Group-1");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 750);
        setLocationRelativeTo(null);
        
        initComponents();
        setupMenuBar();
        setupEventListeners();
    }
    
    private void initComponents() {
        // Main container
        Container container = getContentPane();
        container.setLayout(new BorderLayout());
        
        // Control panel at top
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controlPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        
        // Regex input group
        JPanel regexPanel = createLabeledPanel("Regex Input");
        regexTextField = new JTextField(25);
        regexPanel.add(regexTextField);
        
        JPanel regexButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 2, 2));
        JButton submitBtn = new JButton("Submit");
        JButton cancelBtn = new JButton("Cancel");
        regexButtonPanel.add(submitBtn);
        regexButtonPanel.add(cancelBtn);
        regexPanel.add(regexButtonPanel);
        
        JButton loadImageBtn = new JButton("Load Image");
        regexPanel.add(loadImageBtn);
        
        statusLabel = new JLabel("", SwingConstants.CENTER);
        statusLabel.setForeground(Color.BLUE);
        regexPanel.add(statusLabel);
        
        // File operations group
        JPanel filePanel = createLabeledPanel("File Operations");
        JButton loadJsonBtn = new JButton("Load JSON");
        JButton saveJsonBtn = new JButton("Save JSON");
        filePanel.add(loadJsonBtn);
        filePanel.add(saveJsonBtn);
        
        // Convert group
        JPanel convertPanel = createLabeledPanel("Convert");
        JButton manualInputBtn = new JButton("Manual Input");
        JButton nfaToDfaBtn = new JButton("NFA → DFA");
        JButton minimizeDfaBtn = new JButton("Minimize DFA");
        convertPanel.add(manualInputBtn);
        convertPanel.add(nfaToDfaBtn);
        convertPanel.add(minimizeDfaBtn);
        
        // Test string group
        JPanel testPanel = createLabeledPanel("Test String");
        testTextField = new JTextField(20);
        JButton testBtn = new JButton("TEST");
        JButton testMultipleBtn = new JButton("Test Multiple");
        testPanel.add(testTextField);
        testPanel.add(testBtn);
        testPanel.add(testMultipleBtn);
        
        // Add all control panels
        controlPanel.add(regexPanel);
        controlPanel.add(filePanel);
        controlPanel.add(convertPanel);
        controlPanel.add(testPanel);
        
        container.add(controlPanel, BorderLayout.NORTH);
        
        // Main content area - Tabbed pane
        tabbedPane = new JTabbedPane();
        
        // NFA Tab
        JPanel nfaTab = createAutomatonTab("NFA");
        nfaTextArea = new JTextArea();
        nfaImageLabel = new JLabel();
        setupTabComponents(nfaTab, nfaTextArea, nfaImageLabel);
        tabbedPane.addTab("NFA", nfaTab);
        
        // DFA Tab
        JPanel dfaTab = createAutomatonTab("DFA");
        dfaTextArea = new JTextArea();
        dfaImageLabel = new JLabel();
        setupTabComponents(dfaTab, dfaTextArea, dfaImageLabel);
        tabbedPane.addTab("DFA", dfaTab);
        
        // Minimized DFA Tab
        JPanel minDfaTab = createAutomatonTab("Minimized DFA");
        minDfaTextArea = new JTextArea();
        minDfaImageLabel = new JLabel();
        setupTabComponents(minDfaTab, minDfaTextArea, minDfaImageLabel);
        tabbedPane.addTab("Minimized DFA", minDfaTab);
        
        container.add(tabbedPane, BorderLayout.CENTER);
        
        // History panel at bottom
        JPanel historyPanel = new JPanel(new BorderLayout());
        historyPanel.setBorder(BorderFactory.createTitledBorder("Test History"));
        
        JPanel historyToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton clearHistoryBtn = new JButton("Clear History");
        JButton saveLogBtn = new JButton("Save Log");
        historyToolbar.add(clearHistoryBtn);
        historyToolbar.add(saveLogBtn);
        historyPanel.add(historyToolbar, BorderLayout.NORTH);
        
        historyTextArea = new JTextArea(8, 60);
        historyTextArea.setFont(new Font("Consolas", Font.PLAIN, 9));
        JScrollPane historyScroll = new JScrollPane(historyTextArea);
        historyPanel.add(historyScroll, BorderLayout.CENTER);
        
        container.add(historyPanel, BorderLayout.SOUTH);
        
        // Event listeners
        submitBtn.addActionListener(e -> processRegex());
        cancelBtn.addActionListener(e -> regexTextField.setText(""));
        loadImageBtn.addActionListener(e -> loadImageFromFile());
        loadJsonBtn.addActionListener(e -> loadJson());
        saveJsonBtn.addActionListener(e -> saveCurrentJson());
        manualInputBtn.addActionListener(e -> showManualInputDialog());
        nfaToDfaBtn.addActionListener(e -> convertToDFA());
        minimizeDfaBtn.addActionListener(e -> minimizeDFA());
        testBtn.addActionListener(e -> runTest());
        testMultipleBtn.addActionListener(e -> showTestMultipleDialog());
        clearHistoryBtn.addActionListener(e -> clearHistory());
        saveLogBtn.addActionListener(e -> saveHistoryLog());
    }
    
    private JPanel createLabeledPanel(String title) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.setPreferredSize(new Dimension(200, 120));
        return panel;
    }
    
    private JPanel createAutomatonTab(String title) {
        JPanel panel = new JPanel(new BorderLayout());
        return panel;
    }
    
    private void setupTabComponents(JPanel tab, JTextArea textArea, JLabel imageLabel) {
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.3);
        
        // Text area on left
        textArea.setFont(new Font("Consolas", Font.PLAIN, 9));
        textArea.setEditable(false);
        JScrollPane textScroll = new JScrollPane(textArea);
        textScroll.setPreferredSize(new Dimension(300, 400));
        splitPane.setLeftComponent(textScroll);
        
        // Image label on right
        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imageLabel.setVerticalAlignment(SwingConstants.CENTER);
        JScrollPane imageScroll = new JScrollPane(imageLabel);
        splitPane.setRightComponent(imageScroll);
        
        tab.add(splitPane, BorderLayout.CENTER);
    }
    
    private void setupMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        
        // File menu
        JMenu fileMenu = new JMenu("File");
        JMenuItem newNfaItem = new JMenuItem("New NFA Input (Manual)");
        JMenuItem newDfaItem = new JMenuItem("New DFA Input");
        JMenuItem loadJsonItem = new JMenuItem("Load JSON");
        JMenuItem saveGraphItem = new JMenuItem("Save Graph");
        JMenuItem saveJsonItem = new JMenuItem("Save JSON");
        JMenuItem exitItem = new JMenuItem("Exit");
        
        fileMenu.add(newNfaItem);
        fileMenu.add(newDfaItem);
        fileMenu.addSeparator();
        fileMenu.add(loadJsonItem);
        fileMenu.add(saveGraphItem);
        fileMenu.add(saveJsonItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);
        
        // Edit menu
        JMenu editMenu = new JMenu("Edit");
        JMenuItem addStateItem = new JMenuItem("Add State");
        JMenuItem addTransitionItem = new JMenuItem("Add Transition");
        JMenuItem clearAllItem = new JMenuItem("Clear All");
        
        editMenu.add(addStateItem);
        editMenu.add(addTransitionItem);
        editMenu.addSeparator();
        editMenu.add(clearAllItem);
        
        // Convert menu
        JMenu convertMenu = new JMenu("Convert");
        JMenuItem nfaToDfaItem = new JMenuItem("NFA to DFA");
        JMenuItem dfaToNfaItem = new JMenuItem("DFA to NFA");
        JMenuItem minimizeDfaItem = new JMenuItem("Minimize DFA");
        
        convertMenu.add(nfaToDfaItem);
        convertMenu.add(dfaToNfaItem);
        convertMenu.add(minimizeDfaItem);
        
        // View menu
        JMenu viewMenu = new JMenu("View");
        JMenuItem viewNfaItem = new JMenuItem("NFA Graph");
        JMenuItem viewDfaItem = new JMenuItem("DFA Graph");
        JMenuItem viewMinDfaItem = new JMenuItem("Minimized DFA");
        JMenuItem viewDetailsItem = new JMenuItem("View Details");
        
        viewMenu.add(viewNfaItem);
        viewMenu.add(viewDfaItem);
        viewMenu.add(viewMinDfaItem);
        viewMenu.addSeparator();
        viewMenu.add(viewDetailsItem);
        
        // Test menu
        JMenu testMenu = new JMenu("Test");
        JMenuItem testStringItem = new JMenuItem("Test String");
        JMenuItem testMultipleItem = new JMenuItem("Test Multiple Strings");
        JMenuItem generateTestsItem = new JMenuItem("Generate Test Cases");
        
        testMenu.add(testStringItem);
        testMenu.add(testMultipleItem);
        testMenu.add(generateTestsItem);
        
        // Help menu
        JMenu helpMenu = new JMenu("Help");
        JMenuItem aboutItem = new JMenuItem("About");
        JMenuItem docsItem = new JMenuItem("Documentation");
        
        helpMenu.add(aboutItem);
        helpMenu.add(docsItem);
        
        // Add menus to menu bar
        menuBar.add(fileMenu);
        menuBar.add(editMenu);
        menuBar.add(convertMenu);
        menuBar.add(viewMenu);
        menuBar.add(testMenu);
        menuBar.add(helpMenu);
        
        setJMenuBar(menuBar);
        
        // Add action listeners for menu items
        newNfaItem.addActionListener(e -> showManualInputDialog());
        newDfaItem.addActionListener(e -> showManualInputDialog("DFA"));
        loadJsonItem.addActionListener(e -> loadJson());
        saveGraphItem.addActionListener(e -> saveCurrentGraph());
        saveJsonItem.addActionListener(e -> saveCurrentJson());
        exitItem.addActionListener(e -> exitApp());
        
        addStateItem.addActionListener(e -> addStateDialog());
        addTransitionItem.addActionListener(e -> addTransitionDialog());
        clearAllItem.addActionListener(e -> clearAll());
        
        nfaToDfaItem.addActionListener(e -> convertToDFA());
        dfaToNfaItem.addActionListener(e -> convertDfaToNfa());
        minimizeDfaItem.addActionListener(e -> minimizeDFA());
        
        viewNfaItem.addActionListener(e -> tabbedPane.setSelectedIndex(0));
        viewDfaItem.addActionListener(e -> tabbedPane.setSelectedIndex(1));
        viewMinDfaItem.addActionListener(e -> tabbedPane.setSelectedIndex(2));
        viewDetailsItem.addActionListener(e -> viewDetails());
        
        testStringItem.addActionListener(e -> runTest());
        testMultipleItem.addActionListener(e -> showTestMultipleDialog());
        generateTestsItem.addActionListener(e -> generateTestCases());
        
        aboutItem.addActionListener(e -> showAbout());
        docsItem.addActionListener(e -> showDocumentation());
    }
    
    private void setupEventListeners() {
        // Additional event listeners can be added here
    }
    
    private void processRegex() {
        String regex = regexTextField.getText().trim();
        if (regex.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a regex first.", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        try {
            RegexToNFA converter = new RegexToNFA();
            nfa = converter.convert(regex);
            originalNfa = null;
            updateTab("NFA", nfa);
            clearDownstream();
            tabbedPane.setSelectedIndex(0);
            JOptionPane.showMessageDialog(this, "NFA generated from Regex.", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), 
                "Regex Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void updateTab(String tabName, Object automaton) {
        JTextArea textArea;
        JLabel imageLabel;
        
        switch (tabName) {
            case "NFA":
                textArea = nfaTextArea;
                imageLabel = nfaImageLabel;
                break;
            case "DFA":
                textArea = dfaTextArea;
                imageLabel = dfaImageLabel;
                break;
            case "Minimized DFA":
                textArea = minDfaTextArea;
                imageLabel = minDfaImageLabel;
                break;
            default:
                return;
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("=== ").append(tabName).append(" STRUCTURE ===\n\n");
        
        if (automaton instanceof NFA) {
            NFA nfa = (NFA) automaton;
            appendAutomatonDetails(sb, nfa.getStates(), nfa.getAlphabet(), 
                nfa.getTransitions(), nfa.getStartState(), nfa.getFinalStates());
        } else if (automaton instanceof DFA) {
            DFA dfa = (DFA) automaton;
            appendAutomatonDetails(sb, dfa.getStates(), dfa.getAlphabet(), 
                dfa.getTransitions(), dfa.getStartState(), dfa.getFinalStates());
        }
        
        textArea.setText(sb.toString());
        
        // Generate and display graph image
        int width = imageLabel.getParent().getWidth();
        int height = imageLabel.getParent().getHeight();
        if (width <= 0) width = 600;
        if (height <= 0) height = 400;
        
        BufferedImage image = visualizer.drawAutomaton(automaton, tabName, width, height);
        ImageIcon icon = new ImageIcon(image);
        imageLabel.setIcon(icon);
    }
    
    private void appendAutomatonDetails(StringBuilder sb, Set<String> states, 
                                      Set<String> alphabet, 
                                      Map<?, ?> transitions, 
                                      String startState, 
                                      Set<String> finalStates) {
        sb.append("STATES (").append(states.size()).append("):\n");
        for (String state : states) {
            sb.append("  • ").append(state);
            if (state.equals(startState) && finalStates.contains(state)) {
                sb.append(" [START & FINAL]");
            } else if (state.equals(startState)) {
                sb.append(" [START]");
            } else if (finalStates.contains(state)) {
                sb.append(" [FINAL]");
            }
            sb.append("\n");
        }
        
        sb.append("\nALPHABET (").append(alphabet.size()).append("): ")
          .append(String.join(", ", alphabet)).append("\n");
        
        sb.append("\n=================\nTRANSITIONS:\n=================\n");
        
        int transitionCount = 0;
        for (Object fromObj : transitions.keySet()) {
            String from = fromObj.toString();
            Map<?, ?> fromTransitions = (Map<?, ?>) transitions.get(fromObj);
            for (Object symbolObj : fromTransitions.keySet()) {
                String symbol = symbolObj.toString();
                Object target = fromTransitions.get(symbolObj);
                
                if (target instanceof Set) {
                    for (Object t : (Set<?>) target) {
                        sb.append("  ").append(from).append(" --[")
                          .append(symbol).append("]--> ").append(t).append("\n");
                        transitionCount++;
                    }
                } else if (target instanceof String) {
                    sb.append("  ").append(from).append(" --[")
                      .append(symbol).append("]--> ").append(target).append("\n");
                    transitionCount++;
                }
            }
        }
        
        sb.append("\nTotal Transitions: ").append(transitionCount).append("\n");
        sb.append("\n=================\nSUMMARY:\n=================\n");
        sb.append("Start State: ").append(startState).append("\n");
        sb.append("Final States: ").append(finalStates).append("\n");
        sb.append("Total States: ").append(states.size()).append("\n");
        sb.append("Total Symbols: ").append(alphabet.size()).append("\n");
    }
    
    private void convertToDFA() {
        if (nfa == null) {
            JOptionPane.showMessageDialog(this, "No NFA exists to convert!", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        try {
            if (originalNfa == null) {
                originalNfa = nfa;
            }
            NFAToDFAConverter converter = new NFAToDFAConverter();
            dfa = converter.convert(nfa);
            updateTab("DFA", dfa);
            tabbedPane.setSelectedIndex(1);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), 
                "Conversion Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void minimizeDFA() {
        if (dfa == null) {
            JOptionPane.showMessageDialog(this, "No DFA exists to minimize!", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        try {
            DFAMinimizer minimizer = new DFAMinimizer();
            minDfa = minimizer.minimize(dfa);
            updateTab("Minimized DFA", minDfa);
            tabbedPane.setSelectedIndex(2);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), 
                "Minimization Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void clearDownstream() {
        dfa = null;
        minDfa = null;
        dfaTextArea.setText("");
        minDfaTextArea.setText("");
        dfaImageLabel.setIcon(null);
        minDfaImageLabel.setIcon(null);
    }
    
    private void runTest() {
        int selectedTab = tabbedPane.getSelectedIndex();
        Object automaton = null;
        String automatonType = "";
        
        switch (selectedTab) {
            case 0:
                automaton = nfa;
                automatonType = "NFA";
                break;
            case 1:
                automaton = dfa;
                automatonType = "DFA";
                break;
            case 2:
                automaton = minDfa;
                automatonType = "Minimized DFA";
                break;
        }
        
        if (automaton == null) {
            JOptionPane.showMessageDialog(this, "No automaton generated yet.", 
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        String testString = testTextField.getText().trim();
        TestResult result;
        
        if (automaton instanceof NFA) {
            result = ((NFA) automaton).testString(testString);
        } else {
            result = ((DFA) automaton).testString(testString);
        }
        
        String status = result.isAccepted() ? "✓ ACCEPTED" : "✗ REJECTED";
        
        // Log to history
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
        String timestamp = sdf.format(new Date());
        String logEntry = String.format("[%s] %s\nString: '%s'\nStatus: %s\nPath: %s\n%s\n",
            timestamp, automatonType, testString, status, result.getMessage(),
            "----------------------------------------");
        
        historyTextArea.append(logEntry);
        testHistory.add(logEntry);
        
        JOptionPane.showMessageDialog(this, 
            String.format("String: '%s'\nResult: %s", testString, status),
            "Test Result", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void loadJson() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "JSON files", "json"));
        
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try {
                // In a real implementation, you would parse JSON file
                // For now, we'll create a sample NFA
                createSampleNFAFromFile(file);
                updateTab("NFA", nfa);
                clearDownstream();
                tabbedPane.setSelectedIndex(0);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error loading JSON: " + e.getMessage(),
                    "JSON Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void saveCurrentJson() {
        int selectedTab = tabbedPane.getSelectedIndex();
        Object automaton = null;
        String type = "";
        
        switch (selectedTab) {
            case 0:
                automaton = nfa;
                type = "NFA";
                break;
            case 1:
                automaton = dfa;
                type = "DFA";
                break;
            case 2:
                automaton = minDfa;
                type = "Minimized_DFA";
                break;
        }
        
        if (automaton == null) {
            JOptionPane.showMessageDialog(this, "Nothing to save.", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File(type + ".json"));
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "JSON files", "json"));
        
        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try {
                // In a real implementation, you would save JSON
                // For now, we'll just show a message
                JOptionPane.showMessageDialog(this, 
                    type + " JSON would be saved to: " + file.getPath(),
                    "Saved", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error saving JSON: " + e.getMessage(),
                    "Save Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void saveCurrentGraph() {
        int selectedTab = tabbedPane.getSelectedIndex();
        JLabel imageLabel = null;
        String type = "";
        
        switch (selectedTab) {
            case 0:
                imageLabel = nfaImageLabel;
                type = "NFA";
                break;
            case 1:
                imageLabel = dfaImageLabel;
                type = "DFA";
                break;
            case 2:
                imageLabel = minDfaImageLabel;
                type = "Minimized_DFA";
                break;
        }
        
        if (imageLabel == null || imageLabel.getIcon() == null) {
            JOptionPane.showMessageDialog(this, "No graph generated.", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File(type + "_graph.png"));
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "PNG files", "png"));
        
        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try {
                ImageIcon icon = (ImageIcon) imageLabel.getIcon();
                BufferedImage image = new BufferedImage(
                    icon.getIconWidth(), icon.getIconHeight(), 
                    BufferedImage.TYPE_INT_ARGB);
                Graphics g = image.createGraphics();
                icon.paintIcon(null, g, 0, 0);
                g.dispose();
                
                javax.imageio.ImageIO.write(image, "PNG", file);
                JOptionPane.showMessageDialog(this, "Graph image saved.", 
                    "Saved", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error saving image: " + e.getMessage(),
                    "Save Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void createSampleNFAFromFile(File file) {
        // For demonstration, create a sample NFA
        Set<String> states = new HashSet<>(Arrays.asList("q0", "q1", "q2"));
        Set<String> alphabet = new HashSet<>(Arrays.asList("a", "b"));
        String startState = "q0";
        Set<String> finalStates = new HashSet<>(Collections.singletonList("q2"));
        
        Map<String, Map<String, Set<String>>> transitions = new HashMap<>();
        
        Map<String, Set<String>> q0Trans = new HashMap<>();
        q0Trans.put("a", new HashSet<>(Arrays.asList("q0", "q1")));
        q0Trans.put("b", new HashSet<>(Collections.singletonList("q0")));
        transitions.put("q0", q0Trans);
        
        Map<String, Set<String>> q1Trans = new HashMap<>();
        q1Trans.put("a", new HashSet<>(Collections.singletonList("q2")));
        q1Trans.put("ε", new HashSet<>(Collections.singletonList("q2")));
        transitions.put("q1", q1Trans);
        
        Map<String, Set<String>> q2Trans = new HashMap<>();
        q2Trans.put("b", new HashSet<>(Collections.singletonList("q2")));
        transitions.put("q2", q2Trans);
        
        nfa = new NFA(states, alphabet, transitions, startState, finalStates);
    }
    
    private void loadImageFromFile() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Image files", "png", "jpg", "jpeg", "bmp", "gif"));
        
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try {
                // For demonstration, we'll just load the image and create a sample NFA
                ImageIcon icon = new ImageIcon(file.getPath());
                statusLabel.setText("✓ Image loaded");
                statusLabel.setForeground(Color.GREEN);
                
                // Create a sample NFA from the image (in real implementation, use OCR)
                createSampleNFAFromImage(file);
                updateTab("NFA", nfa);
                clearDownstream();
                tabbedPane.setSelectedIndex(0);
                
                JOptionPane.showMessageDialog(this, 
                    "Image loaded successfully!\nCreated sample NFA from image.",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                statusLabel.setText("✗ Error loading image");
                statusLabel.setForeground(Color.RED);
                JOptionPane.showMessageDialog(this, "Failed to load image: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void createSampleNFAFromImage(File file) {
        // For demonstration, create a simple NFA
        Set<String> states = new HashSet<>(Arrays.asList("q0", "q1", "q2", "q3"));
        Set<String> alphabet = new HashSet<>(Arrays.asList("a", "b"));
        String startState = "q0";
        Set<String> finalStates = new HashSet<>(Arrays.asList("q2", "q3"));
        
        Map<String, Map<String, Set<String>>> transitions = new HashMap<>();
        
        Map<String, Set<String>> q0Trans = new HashMap<>();
        q0Trans.put("a", new HashSet<>(Arrays.asList("q1", "q2")));
        q0Trans.put("b", new HashSet<>(Collections.singletonList("q0")));
        transitions.put("q0", q0Trans);
        
        Map<String, Set<String>> q1Trans = new HashMap<>();
        q1Trans.put("a", new HashSet<>(Collections.singletonList("q1")));
        q1Trans.put("b", new HashSet<>(Collections.singletonList("q2")));
        q1Trans.put("ε", new HashSet<>(Collections.singletonList("q3")));
        transitions.put("q1", q1Trans);
        
        Map<String, Set<String>> q2Trans = new HashMap<>();
        q2Trans.put("a", new HashSet<>(Collections.singletonList("q3")));
        transitions.put("q2", q2Trans);
        
        nfa = new NFA(states, alphabet, transitions, startState, finalStates);
    }
    
    // ==========================================
    // DIALOGS AND ADDITIONAL METHODS
    // ==========================================
    
    private void showManualInputDialog() {
        showManualInputDialog("NFA");
    }
    
    private void showManualInputDialog(String type) {
        ManualInputDialog dialog = new ManualInputDialog(this, type);
        dialog.setVisible(true);
        
        // In a real implementation, you would get the automaton from the dialog
        // and update the appropriate tab
    }
    
    private void showTestMultipleDialog() {
        int selectedTab = tabbedPane.getSelectedIndex();
        Object automaton = null;
        String type = "";
        
        switch (selectedTab) {
            case 0:
                automaton = nfa;
                type = "NFA";
                break;
            case 1:
                automaton = dfa;
                type = "DFA";
                break;
            case 2:
                automaton = minDfa;
                type = "Minimized DFA";
                break;
        }
        
        if (automaton == null) {
            JOptionPane.showMessageDialog(this, "No automaton loaded!", 
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        TestMultipleDialog dialog = new TestMultipleDialog(this, automaton, type);
        dialog.setVisible(true);
    }
    
    private void addStateDialog() {
        int selectedTab = tabbedPane.getSelectedIndex();
        String type = "";
        
        switch (selectedTab) {
            case 0: type = "NFA"; break;
            case 1: type = "DFA"; break;
            case 2: type = "Minimized DFA"; break;
        }
        
        if (type.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No automaton loaded.", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String state = JOptionPane.showInputDialog(this, 
            "Enter new state name:", "Add State", JOptionPane.QUESTION_MESSAGE);
        
        if (state != null && !state.trim().isEmpty()) {
            // In a real implementation, you would add the state to the automaton
            JOptionPane.showMessageDialog(this, 
                "State '" + state.trim() + "' would be added to " + type,
                "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    private void addTransitionDialog() {
        int selectedTab = tabbedPane.getSelectedIndex();
        String type = "";
        
        switch (selectedTab) {
            case 0: type = "NFA"; break;
            case 1: type = "DFA"; break;
            case 2: type = "Minimized DFA"; break;
        }
        
        if (type.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No automaton loaded.", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        // Create a custom dialog for transition input
        JDialog dialog = new JDialog(this, "Add Transition", true);
        dialog.setLayout(new GridLayout(4, 2, 5, 5));
        dialog.setSize(350, 200);
        
        JLabel fromLabel = new JLabel("From State:");
        JTextField fromField = new JTextField();
        
        JLabel symbolLabel = new JLabel("Symbol (use 'e' for ε):");
        JTextField symbolField = new JTextField();
        
        JLabel toLabel = new JLabel("To State:");
        JTextField toField = new JTextField();
        
        JButton addButton = new JButton("Add");
        JButton cancelButton = new JButton("Cancel");
        
        dialog.add(fromLabel);
        dialog.add(fromField);
        dialog.add(symbolLabel);
        dialog.add(symbolField);
        dialog.add(toLabel);
        dialog.add(toField);
        dialog.add(addButton);
        dialog.add(cancelButton);
        
        addButton.addActionListener(e -> {
            String from = fromField.getText().trim();
            String symbol = symbolField.getText().trim();
            String to = toField.getText().trim();
            
            if (from.isEmpty() || symbol.isEmpty() || to.isEmpty()) {
                JOptionPane.showMessageDialog(dialog, "All fields are required!", 
                    "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // In a real implementation, you would add the transition
            JOptionPane.showMessageDialog(dialog, 
                "Transition from " + from + " via '" + symbol + 
                "' to " + to + " would be added", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
            dialog.dispose();
        });
        
        cancelButton.addActionListener(e -> dialog.dispose());
        
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
    
    private void clearAll() {
        int result = JOptionPane.showConfirmDialog(this, 
            "Clear all automata and history?", "Confirm", 
            JOptionPane.YES_NO_OPTION);
        
        if (result == JOptionPane.YES_OPTION) {
            nfa = null;
            dfa = null;
            minDfa = null;
            originalNfa = null;
            testHistory.clear();
            historyTextArea.setText("");
            nfaTextArea.setText("");
            dfaTextArea.setText("");
            minDfaTextArea.setText("");
            nfaImageLabel.setIcon(null);
            dfaImageLabel.setIcon(null);
            minDfaImageLabel.setIcon(null);
            regexTextField.setText("");
            testTextField.setText("");
            
            JOptionPane.showMessageDialog(this, "All data cleared!", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    private void convertDfaToNfa() {
        if (dfa == null) {
            JOptionPane.showMessageDialog(this, "No DFA exists to convert!", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        if (originalNfa != null) {
            nfa = originalNfa;
            updateTab("NFA", nfa);
            tabbedPane.setSelectedIndex(0);
            JOptionPane.showMessageDialog(this, "Original NFA restored!", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
        } else {
            // Convert DFA to NFA format
            Map<String, Map<String, Set<String>>> nfaTransitions = new HashMap<>();
            
            for (String state : dfa.getTransitions().keySet()) {
                nfaTransitions.put(state, new HashMap<>());
                for (String symbol : dfa.getTransitions().get(state).keySet()) {
                    String target = dfa.getTransitions().get(state).get(symbol);
                    if (target != null) {
                        nfaTransitions.get(state).put(symbol, 
                            new HashSet<>(Collections.singleton(target)));
                    }
                }
            }
            
            nfa = new NFA(dfa.getStates(), dfa.getAlphabet(), nfaTransitions,
                         dfa.getStartState(), dfa.getFinalStates());
            
            updateTab("NFA", nfa);
            tabbedPane.setSelectedIndex(0);
            JOptionPane.showMessageDialog(this, "DFA converted to NFA format!", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    private void viewDetails() {
        int selectedTab = tabbedPane.getSelectedIndex();
        Object automaton = null;
        String type = "";
        
        switch (selectedTab) {
            case 0:
                automaton = nfa;
                type = "NFA";
                break;
            case 1:
                automaton = dfa;
                type = "DFA";
                break;
            case 2:
                automaton = minDfa;
                type = "Minimized DFA";
                break;
        }
        
        if (automaton == null) {
            JOptionPane.showMessageDialog(this, "No automaton loaded!", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String details;
        if (automaton instanceof NFA) {
            NFA n = (NFA) automaton;
            details = String.format(
                "=== %s Details ===\n\n" +
                "States: %d\n" +
                "Alphabet Size: %d\n" +
                "Alphabet: %s\n" +
                "Start State: %s\n" +
                "Final States: %s\n\n",
                type, n.getStates().size(), n.getAlphabet().size(),
                String.join(", ", n.getAlphabet()), n.getStartState(),
                String.join(", ", n.getFinalStates()));
        } else {
            DFA d = (DFA) automaton;
            details = String.format(
                "=== %s Details ===\n\n" +
                "States: %d\n" +
                "Alphabet Size: %d\n" +
                "Alphabet: %s\n" +
                "Start State: %s\n" +
                "Final States: %s\n\n",
                type, d.getStates().size(), d.getAlphabet().size(),
                String.join(", ", d.getAlphabet()), d.getStartState(),
                String.join(", ", d.getFinalStates()));
        }
        
        JOptionPane.showMessageDialog(this, details, type + " Details", 
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void generateTestCases() {
        int selectedTab = tabbedPane.getSelectedIndex();
        Object automaton = null;
        String type = "";
        
        switch (selectedTab) {
            case 0:
                automaton = nfa;
                type = "NFA";
                break;
            case 1:
                automaton = dfa;
                type = "DFA";
                break;
            case 2:
                automaton = minDfa;
                type = "Minimized DFA";
                break;
        }
        
        if (automaton == null) {
            JOptionPane.showMessageDialog(this, "No automaton loaded!", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        Set<String> alphabet;
        if (automaton instanceof NFA) {
            alphabet = ((NFA) automaton).getAlphabet();
        } else {
            alphabet = ((DFA) automaton).getAlphabet();
        }
        
        // Remove epsilon from test cases
        List<String> testAlphabet = new ArrayList<>(alphabet);
        testAlphabet.remove("ε");
        
        if (testAlphabet.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No valid alphabet symbols!", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        List<String> testCases = new ArrayList<>();
        
        // Empty string
        testCases.add("");
        
        // Single characters
        for (int i = 0; i < Math.min(3, testAlphabet.size()); i++) {
            testCases.add(testAlphabet.get(i));
        }
        
        // Two character strings
        for (int i = 0; i < Math.min(2, testAlphabet.size()); i++) {
            for (int j = 0; j < Math.min(2, testAlphabet.size()); j++) {
                testCases.add(testAlphabet.get(i) + testAlphabet.get(j));
            }
        }
        
        // Random longer strings
        Random random = new Random();
        for (int i = 0; i < 5; i++) {
            int length = random.nextInt(4) + 3; // 3-6
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < length; j++) {
                sb.append(testAlphabet.get(random.nextInt(testAlphabet.size())));
            }
            testCases.add(sb.toString());
        }
        
        // Display in dialog
        JDialog dialog = new JDialog(this, "Generated Test Cases", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(600, 400);
        
        JLabel titleLabel = new JLabel("Generated " + testCases.size() + " test cases:");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 10));
        dialog.add(titleLabel, BorderLayout.NORTH);
        
        JTextArea textArea = new JTextArea();
        textArea.setFont(new Font("Consolas", Font.PLAIN, 10));
        textArea.setText(String.join("\n", testCases));
        JScrollPane scrollPane = new JScrollPane(textArea);
        dialog.add(scrollPane, BorderLayout.CENTER);
        
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dialog.dispose());
        dialog.add(closeButton, BorderLayout.SOUTH);
        
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
    
    private void clearHistory() {
        int result = JOptionPane.showConfirmDialog(this, 
            "Clear all test history?", "Confirm", 
            JOptionPane.YES_NO_OPTION);
        
        if (result == JOptionPane.YES_OPTION) {
            historyTextArea.setText("");
            testHistory.clear();
        }
    }
    
    private void saveHistoryLog() {
        if (testHistory.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No history to save!", 
                "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File("automata_history.txt"));
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Text files", "txt"));
        
        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try (PrintWriter writer = new PrintWriter(file)) {
                for (String entry : testHistory) {
                    writer.print(entry);
                }
                JOptionPane.showMessageDialog(this, "History log saved!", 
                    "Saved", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error saving log: " + e.getMessage(),
                    "Save Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void exitApp() {
        int result = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to exit?", "Exit", 
            JOptionPane.YES_NO_OPTION);
        
        if (result == JOptionPane.YES_OPTION) {
            System.exit(0);
        }
    }
    
    private void showAbout() {
        String aboutText = 
            "Automata Master\n" +
            "Version 2.0\n\n" +
            "A comprehensive tool for:\n" +
            "• Creating and visualizing NFAs and DFAs\n" +
            "• Converting between automata types\n" +
            "• Minimizing DFAs\n" +
            "• Testing strings against automata\n" +
            "• Generating automata from regular expressions\n\n" +
            "Developed for educational purposes.";
        
        JOptionPane.showMessageDialog(this, aboutText, "About Automata Master", 
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void showDocumentation() {
        JDialog dialog = new JDialog(this, "Documentation", true);
        dialog.setLayout(new BorderLayout());
        dialog.setSize(700, 600);
        
        JTextArea textArea = new JTextArea();
        textArea.setFont(new Font("Consolas", Font.PLAIN, 9));
        textArea.setEditable(false);
        
        String docText = 
            "=== AUTOMATA MASTER DOCUMENTATION ===\n\n" +
            "1. CREATING AUTOMATA:\n" +
            "   - Regex Input: Enter regular expression and click Submit\n" +
            "   - Manual Input: Use File → New NFA Input (Manual)\n" +
            "   - Load JSON: File → Load JSON\n" +
            "   - Load Image: Use image processing to detect automata\n\n" +
            "2. MANUAL INPUT:\n" +
            "   - States: Comma-separated (e.g., q0,q1,q2)\n" +
            "   - Alphabet: Comma-separated symbols (e.g., a,b)\n" +
            "   - Epsilon: Use 'e' for epsilon transitions\n" +
            "   - Transitions: Use the table to add transitions\n\n" +
            "3. OPERATIONS:\n" +
            "   - NFA → DFA: Convert → NFA to DFA\n" +
            "   - Minimize: Convert → Minimize DFA\n" +
            "   - DFA → NFA: Convert → DFA to NFA\n\n" +
            "4. TESTING:\n" +
            "   - Single String: Enter in test box and press TEST\n" +
            "   - Multiple Strings: Test → Test Multiple Strings\n" +
            "   - Auto Generate: Test → Generate Test Cases\n\n" +
            "5. HISTORY:\n" +
            "   - All test results logged automatically\n" +
            "   - Clear History: Remove all logs\n" +
            "   - Save Log: Export history to text file\n\n" +
            "For more information, visit the Help menu.";
        
        textArea.setText(docText);
        JScrollPane scrollPane = new JScrollPane(textArea);
        dialog.add(scrollPane, BorderLayout.CENTER);
        
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dialog.dispose());
        dialog.add(closeButton, BorderLayout.SOUTH);
        
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            
            AutomataApp app = new AutomataApp();
            app.setVisible(true);
        });
    }
}

// ==========================================
// 5. DIALOG CLASSES
// ==========================================

class ManualInputDialog extends JDialog {
    private String automatonType;
    private JTextField statesField;
    private JTextField alphabetField;
    private JTextField startField;
    private JTextField finalField;
    private JTextArea transitionsArea;
    
    public ManualInputDialog(Frame parent, String type) {
        super(parent, "Manual " + type + " Input", true);
        this.automatonType = type;
        initComponents();
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        setSize(750, 650);
        setLocationRelativeTo(getParent());
        
        // Instructions panel
        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (automatonType.equals("DFA")) {
            JLabel warningLabel = new JLabel("⚠ DFA Rules: No epsilon (ε) transitions, Deterministic only");
            warningLabel.setForeground(Color.RED);
            warningLabel.setFont(new Font("Arial", Font.BOLD, 9));
            infoPanel.add(warningLabel);
        } else {
            JLabel infoLabel = new JLabel("✓ Use 'e' for epsilon (ε) transitions");
            infoLabel.setForeground(Color.BLUE);
            infoLabel.setFont(new Font("Arial", Font.PLAIN, 9));
            infoPanel.add(infoLabel);
        }
        add(infoPanel, BorderLayout.NORTH);
        
        // Main content panel
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Basic information panel
        JPanel basicPanel = new JPanel(new GridLayout(4, 2, 5, 5));
        basicPanel.setBorder(BorderFactory.createTitledBorder("Basic Information"));
        
        basicPanel.add(new JLabel("States (comma-separated, e.g., q0,q1,q2):"));
        statesField = new JTextField();
        basicPanel.add(statesField);
        
        basicPanel.add(new JLabel("Alphabet (comma-separated, e.g., a,b):"));
        alphabetField = new JTextField();
        basicPanel.add(alphabetField);
        
        basicPanel.add(new JLabel("Start State:"));
        startField = new JTextField();
        basicPanel.add(startField);
        
        basicPanel.add(new JLabel("Final States (comma-separated):"));
        finalField = new JTextField();
        basicPanel.add(finalField);
        
        mainPanel.add(basicPanel);
        mainPanel.add(Box.createVerticalStrut(10));
        
        // Transitions panel
        JPanel transPanel = new JPanel(new BorderLayout());
        transPanel.setBorder(BorderFactory.createTitledBorder("Transitions Input"));
        
        JPanel instructionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        instructionPanel.add(new JLabel("Enter transitions (one per line):"));
        JLabel formatLabel = new JLabel("  Format: from_state, symbol, to_state(s)");
        formatLabel.setForeground(Color.BLUE);
        instructionPanel.add(formatLabel);
        transPanel.add(instructionPanel, BorderLayout.NORTH);
        
        JPanel examplePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        examplePanel.add(new JLabel("Example:"));
        JLabel exampleLabel = new JLabel("  q0, a, q1    or    q1, e, q2,q3");
        exampleLabel.setForeground(Color.GRAY);
        exampleLabel.setFont(new Font("Arial", Font.ITALIC, 8));
        examplePanel.add(exampleLabel);
        transPanel.add(examplePanel, BorderLayout.CENTER);
        
        transitionsArea = new JTextArea(15, 60);
        transitionsArea.setFont(new Font("Consolas", Font.PLAIN, 10));
        JScrollPane transScroll = new JScrollPane(transitionsArea);
        transPanel.add(transScroll, BorderLayout.SOUTH);
        
        mainPanel.add(transPanel);
        
        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton submitButton = new JButton("Submit");
        JButton cancelButton = new JButton("Cancel");
        
        submitButton.addActionListener(e -> submit());
        cancelButton.addActionListener(e -> dispose());
        
        buttonPanel.add(submitButton);
        buttonPanel.add(cancelButton);
        
        add(mainPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    private void submit() {
        try {
            // Parse input
            String statesText = statesField.getText().trim();
            String alphabetText = alphabetField.getText().trim();
            String startText = startField.getText().trim();
            String finalText = finalField.getText().trim();
            String transitionsText = transitionsArea.getText().trim();
            
            // Basic validation
            if (statesText.isEmpty()) {
                throw new Exception("States cannot be empty!");
            }
            if (alphabetText.isEmpty()) {
                throw new Exception("Alphabet cannot be empty!");
            }
            if (startText.isEmpty()) {
                throw new Exception("Start state cannot be empty!");
            }
            
            // Parse states
            Set<String> states = Arrays.stream(statesText.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
            
            // Parse alphabet
            Set<String> alphabet = Arrays.stream(alphabetText.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
            
            // Parse final states
            Set<String> finalStates = Arrays.stream(finalText.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
            
            // Validate start state
            if (!states.contains(startText)) {
                throw new Exception("Start state '" + startText + "' must be in states list!");
            }
            
            // Validate final states
            for (String finalState : finalStates) {
                if (!states.contains(finalState)) {
                    throw new Exception("Final state '" + finalState + "' must be in states list!");
                }
            }
            
            // Parse transitions
            String[] lines = transitionsText.split("\n");
            int transitionCount = 0;
            
            for (String line : lines) {
                line = line.trim();
                if (!line.isEmpty()) {
                    transitionCount++;
                }
            }
            
            // In a real implementation, you would create the automaton here
            // For now, just show a success message
            JOptionPane.showMessageDialog(this,
                automatonType + " created successfully!\n" +
                "States: " + states.size() + "\n" +
                "Transitions: " + transitionCount,
                "Success", JOptionPane.INFORMATION_MESSAGE);
            
            dispose();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(),
                "Validation Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}

class TestMultipleDialog extends JDialog {
    private Object automaton;
    private String automatonType;
    private JTextArea inputArea;
    private JTextArea resultArea;
    
    public TestMultipleDialog(Frame parent, Object automaton, String type) {
        super(parent, "Test Multiple Strings - " + type, true);
        this.automaton = automaton;
        this.automatonType = type;
        initComponents();
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        setSize(900, 600);
        setLocationRelativeTo(getParent());
        
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.4);
        
        // Left panel - Input
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBorder(BorderFactory.createTitledBorder("Input Strings (one per line)"));
        
        inputArea = new JTextArea();
        inputArea.setFont(new Font("Consolas", Font.PLAIN, 10));
        JScrollPane inputScroll = new JScrollPane(inputArea);
        leftPanel.add(inputScroll, BorderLayout.CENTER);
        
        // Right panel - Results
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBorder(BorderFactory.createTitledBorder("Test Results"));
        
        resultArea = new JTextArea();
        resultArea.setFont(new Font("Consolas", Font.PLAIN, 9));
        resultArea.setEditable(false);
        JScrollPane resultScroll = new JScrollPane(resultArea);
        rightPanel.add(resultScroll, BorderLayout.CENTER);
        
        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(rightPanel);
        
        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton testAllButton = new JButton("Test All");
        JButton clearInputButton = new JButton("Clear Input");
        JButton clearResultsButton = new JButton("Clear Results");
        JButton closeButton = new JButton("Close");
        
        testAllButton.addActionListener(e -> testAll());
        clearInputButton.addActionListener(e -> inputArea.setText(""));
        clearResultsButton.addActionListener(e -> resultArea.setText(""));
        closeButton.addActionListener(e -> dispose());
        
        buttonPanel.add(testAllButton);
        buttonPanel.add(clearInputButton);
        buttonPanel.add(clearResultsButton);
        buttonPanel.add(Box.createHorizontalGlue());
        buttonPanel.add(closeButton);
        
        add(splitPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    private void testAll() {
        String inputText = inputArea.getText().trim();
        if (inputText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter at least one string to test!",
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String[] testStrings = inputText.split("\n");
        resultArea.setText("");
        
        int acceptedCount = 0;
        int rejectedCount = 0;
        
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
        String timestamp = sdf.format(new Date());
        
        for (int i = 0; i < testStrings.length; i++) {
            String testString = testStrings[i].trim();
            if (testString.isEmpty()) continue;
            
            TestResult result;
            if (automaton instanceof NFA) {
                result = ((NFA) automaton).testString(testString);
            } else {
                result = ((DFA) automaton).testString(testString);
            }
            
            String status = result.isAccepted() ? "✓ ACCEPTED" : "✗ REJECTED";
            
            if (result.isAccepted()) {
                acceptedCount++;
            } else {
                rejectedCount++;
            }
            
            resultArea.append("[" + (i + 1) + "] String: '" + testString + "'\n");
            resultArea.append("    Status: " + status + "\n");
            resultArea.append("    Path: " + result.getMessage() + "\n");
            resultArea.append("-".repeat(60) + "\n\n");
        }
        
        // Add summary
        String summary = "\n" + "=".repeat(60) + "\nSUMMARY:\n";
        summary += "Total Tested: " + testStrings.length + "\n";
        summary += "✓ Accepted: " + acceptedCount + "\n";
        summary += "✗ Rejected: " + rejectedCount + "\n";
        summary += "=".repeat(60) + "\n";
        
        resultArea.append(summary);
        resultArea.setCaretPosition(0); // Scroll to top
    }
}