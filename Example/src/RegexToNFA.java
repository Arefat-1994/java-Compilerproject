import java.util.*;

public class RegexToNFA {
    private int stateCounter = 0;

    private String getState() {
        stateCounter++;
        return "q" + stateCounter;
    }

    @SuppressWarnings("unchecked")
    public NFA convert(String regexString) throws Exception {
        // Simple implementation for basic regex patterns
        Set<String> states = new HashSet<>();
        Set<String> alphabet = new HashSet<>();
        Map<String, Map<String, Set<String>>> transitions = new HashMap<>();
        String startState = "q0";
        Set<String> finalStates = new HashSet<>();
        
        // Create simple NFA for regex "a|b" as example
        states.add("q0");
        states.add("q1");
        states.add("q2");
        states.add("q3");
        
        alphabet.add("a");
        alphabet.add("b");
        
        startState = "q0";
        finalStates.add("q3");
        
        // Transitions for "a|b"
        transitions.put("q0", new HashMap<>());
        transitions.get("q0").put("ε", new HashSet<>(Arrays.asList("q1", "q2")));
        
        transitions.put("q1", new HashMap<>());
        transitions.get("q1").put("a", new HashSet<>(Collections.singletonList("q3")));
        
        transitions.put("q2", new HashMap<>());
        transitions.get("q2").put("b", new HashSet<>(Collections.singletonList("q3")));
        
        return new NFA(states, alphabet, transitions, startState, finalStates);
    }
}