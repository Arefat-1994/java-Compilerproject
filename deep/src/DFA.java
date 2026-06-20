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
    
    // Test a string against the DFA
    public TestResult testString(String input) {
        String currentState = startState;
        StringBuilder path = new StringBuilder();
        path.append(currentState);
        
        for (char c : input.toCharArray()) {
            String symbol = String.valueOf(c);
            
            if (!alphabet.contains(symbol)) {
                return new TestResult(false, 
                    "Symbol '" + symbol + "' not in alphabet");
            }
            
            if (!transitions.containsKey(currentState) || 
                !transitions.get(currentState).containsKey(symbol)) {
                return new TestResult(false, 
                    "No transition from state '" + currentState + 
                    "' with symbol '" + symbol + "'\nPath: " + path.toString());
            }
            
            currentState = transitions.get(currentState).get(symbol);
            path.append(" -> ").append(currentState);
        }
        
        boolean accepted = finalStates.contains(currentState);
        return new TestResult(accepted, path.toString());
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