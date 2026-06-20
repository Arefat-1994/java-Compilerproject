import java.util.*;

public class NFA {
    private Set<String> states;
    private Set<String> alphabet;
    private Map<String, Map<String, Set<String>>> transitions;
    private String startState;
    private Set<String> finalStates;
    private final String EPSILON = "ε";
    
    public NFA(Set<String> states, Set<String> alphabet,
               Map<String, Map<String, Set<String>>> transitions,
               String startState, Set<String> finalStates) {
        this.states = new TreeSet<>(states);
        this.alphabet = new TreeSet<>(alphabet);
        this.transitions = transitions;
        this.startState = startState;
        this.finalStates = new HashSet<>(finalStates);
    }
    
    // Get epsilon closure of a set of states
    public Set<String> epsilonClosure(Set<String> states) {
        Set<String> closure = new HashSet<>(states);
        Stack<String> stack = new Stack<>();
        stack.addAll(states);
        
        while (!stack.isEmpty()) {
            String state = stack.pop();
            if (transitions.containsKey(state) && 
                transitions.get(state).containsKey(EPSILON)) {
                for (String nextState : transitions.get(state).get(EPSILON)) {
                    if (!closure.contains(nextState)) {
                        closure.add(nextState);
                        stack.push(nextState);
                    }
                }
            }
        }
        return closure;
    }
    
    // Test a string against the NFA
    public TestResult testString(String input) {
        Set<String> currentStates = epsilonClosure(Collections.singleton(startState));
        StringBuilder path = new StringBuilder();
        path.append("Start: ").append(currentStates).append("\n");
        
        for (char c : input.toCharArray()) {
            String symbol = String.valueOf(c);
            if (!alphabet.contains(symbol)) {
                return new TestResult(false, 
                    "Symbol '" + symbol + "' not in alphabet");
            }
            
            Set<String> nextStates = new HashSet<>();
            for (String state : currentStates) {
                if (transitions.containsKey(state) && 
                    transitions.get(state).containsKey(symbol)) {
                    nextStates.addAll(transitions.get(state).get(symbol));
                }
            }
            
            currentStates = epsilonClosure(nextStates);
            path.append("After '").append(symbol).append("': ").append(currentStates).append("\n");
            
            if (currentStates.isEmpty()) {
                return new TestResult(false, 
                    "Dead state reached at symbol '" + symbol + "'\n" + path.toString());
            }
        }
        
        // Check if any current state is final
        boolean accepted = false;
        for (String state : currentStates) {
            if (finalStates.contains(state)) {
                accepted = true;
                break;
            }
        }
        
        return new TestResult(accepted, path.toString());
    }
    
    // Getters
    public Set<String> getStates() { return new TreeSet<>(states); }
    public Set<String> getAlphabet() { return new TreeSet<>(alphabet); }
    public Map<String, Map<String, Set<String>>> getTransitions() { 
        Map<String, Map<String, Set<String>>> copy = new HashMap<>();
        for (Map.Entry<String, Map<String, Set<String>>> entry : transitions.entrySet()) {
            copy.put(entry.getKey(), new HashMap<>(entry.getValue()));
        }
        return copy;
    }
    public String getStartState() { return startState; }
    public Set<String> getFinalStates() { return new HashSet<>(finalStates); }
    public String getEpsilon() { return EPSILON; }
}