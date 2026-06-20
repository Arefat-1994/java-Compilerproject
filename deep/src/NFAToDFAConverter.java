import java.util.*;

public class NFAToDFAConverter {
    
    public DFA convert(NFA nfa) {
        // Remove epsilon from alphabet
        Set<String> alphabet = new HashSet<>(nfa.getAlphabet());
        alphabet.remove("ε");
        
        // Initial state is epsilon closure of NFA start state
        Set<String> startSet = nfa.epsilonClosure(Collections.singleton(nfa.getStartState()));
        
        // Map from set of NFA states to DFA state name
        Map<Set<String>, String> stateMapping = new HashMap<>();
        Map<String, Set<String>> reverseMapping = new HashMap<>();
        
        // Queue for processing
        Queue<Set<String>> queue = new LinkedList<>();
        Set<Set<String>> processed = new HashSet<>();
        
        // Results
        Set<String> dfaStates = new HashSet<>();
        Set<String> dfaFinalStates = new HashSet<>();
        Map<String, Map<String, String>> dfaTransitions = new HashMap<>();
        
        // Process start state
        String startStateName = setToString(startSet);
        stateMapping.put(startSet, startStateName);
        reverseMapping.put(startStateName, startSet);
        dfaStates.add(startStateName);
        queue.add(startSet);
        
        // Check if start state is final
        if (containsFinalState(startSet, nfa.getFinalStates())) {
            dfaFinalStates.add(startStateName);
        }
        
        while (!queue.isEmpty()) {
            Set<String> currentSet = queue.poll();
            String currentStateName = stateMapping.get(currentSet);
            
            if (processed.contains(currentSet)) {
                continue;
            }
            processed.add(currentSet);
            
            dfaTransitions.put(currentStateName, new HashMap<>());
            
            // For each symbol in alphabet
            for (String symbol : alphabet) {
                Set<String> nextSet = new HashSet<>();
                
                // Get all states reachable from current set with this symbol
                for (String state : currentSet) {
                    Map<String, Set<String>> transitions = nfa.getTransitions().get(state);
                    if (transitions != null && transitions.containsKey(symbol)) {
                        nextSet.addAll(transitions.get(symbol));
                    }
                }
                
                // Apply epsilon closure
                nextSet = nfa.epsilonClosure(nextSet);
                
                if (!nextSet.isEmpty()) {
                    String nextStateName;
                    if (!stateMapping.containsKey(nextSet)) {
                        nextStateName = setToString(nextSet);
                        stateMapping.put(nextSet, nextStateName);
                        reverseMapping.put(nextStateName, nextSet);
                        dfaStates.add(nextStateName);
                        queue.add(nextSet);
                        
                        // Check if this state is final
                        if (containsFinalState(nextSet, nfa.getFinalStates())) {
                            dfaFinalStates.add(nextStateName);
                        }
                    } else {
                        nextStateName = stateMapping.get(nextSet);
                    }
                    
                    dfaTransitions.get(currentStateName).put(symbol, nextStateName);
                } else {
                    // This leads to a dead state - we can optionally create one
                    // For simplicity, we skip dead states in this implementation
                }
            }
        }
        
        // Add dead state if needed (states with missing transitions)
        addDeadState(dfaStates, dfaTransitions, alphabet);
        
        return new DFA(dfaStates, alphabet, dfaTransitions, startStateName, dfaFinalStates);
    }
    
    private String setToString(Set<String> set) {
        if (set.isEmpty()) return "∅";
        List<String> sorted = new ArrayList<>(set);
        Collections.sort(sorted);
        return "{" + String.join(",", sorted) + "}";
    }
    
    private boolean containsFinalState(Set<String> stateSet, Set<String> finalStates) {
        for (String state : stateSet) {
            if (finalStates.contains(state)) {
                return true;
            }
        }
        return false;
    }
    
    private void addDeadState(Set<String> dfaStates, 
                            Map<String, Map<String, String>> dfaTransitions,
                            Set<String> alphabet) {
        boolean needsDeadState = false;
        
        // Check if any state is missing transitions
        for (String state : dfaStates) {
            Map<String, String> transitions = dfaTransitions.get(state);
            if (transitions == null) {
                dfaTransitions.put(state, new HashMap<>());
                transitions = dfaTransitions.get(state);
            }
            
            for (String symbol : alphabet) {
                if (!transitions.containsKey(symbol)) {
                    needsDeadState = true;
                    break;
                }
            }
            if (needsDeadState) break;
        }
        
        if (needsDeadState) {
            String deadState = "∅";
            dfaStates.add(deadState);
            dfaTransitions.put(deadState, new HashMap<>());
            
            // Dead state transitions to itself for all symbols
            for (String symbol : alphabet) {
                dfaTransitions.get(deadState).put(symbol, deadState);
            }
            
            // Fill missing transitions in other states
            for (String state : dfaStates) {
                if (state.equals(deadState)) continue;
                
                Map<String, String> transitions = dfaTransitions.get(state);
                for (String symbol : alphabet) {
                    if (!transitions.containsKey(symbol)) {
                        transitions.put(symbol, deadState);
                    }
                }
            }
        }
    }
}