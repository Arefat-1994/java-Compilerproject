import java.util.*;

public class DFA {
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
        this.transitions = new HashMap<>();
        for (Map.Entry<String, Map<String, String>> entry : transitions.entrySet()) {
            this.transitions.put(entry.getKey(), new HashMap<>(entry.getValue()));
        }
        this.startState = startState;
        this.finalStates = new HashSet<>(finalStates);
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

    // Getters
    public Set<String> getStates() { return new TreeSet<>(states); }
    public Set<String> getAlphabet() { return new TreeSet<>(alphabet); }
    public Map<String, Map<String, String>> getTransitions() { 
        Map<String, Map<String, String>> copy = new HashMap<>();
        for (Map.Entry<String, Map<String, String>> entry : transitions.entrySet()) {
            copy.put(entry.getKey(), new HashMap<>(entry.getValue()));
        }
        return copy;
    }
    public String getStartState() { return startState; }
    public Set<String> getFinalStates() { return new HashSet<>(finalStates); }
}