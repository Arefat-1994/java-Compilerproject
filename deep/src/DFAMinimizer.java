import java.util.*;

public class DFAMinimizer {
    
    public DFA minimize(DFA dfa) {
        // Step 1: Remove unreachable states
        Set<String> reachable = findReachableStates(dfa);
        
        // Filter states, transitions, and final states
        Set<String> states = new HashSet<>();
        Set<String> finalStates = new HashSet<>();
        Map<String, Map<String, String>> transitions = new HashMap<>();
        
        for (String state : dfa.getStates()) {
            if (reachable.contains(state)) {
                states.add(state);
                if (dfa.getFinalStates().contains(state)) {
                    finalStates.add(state);
                }
                if (dfa.getTransitions().containsKey(state)) {
                    transitions.put(state, new HashMap<>(dfa.getTransitions().get(state)));
                }
            }
        }
        
        // Step 2: Initial partition - finals and non-finals
        List<Set<String>> partition = new ArrayList<>();
        Set<String> nonFinals = new HashSet<>(states);
        nonFinals.removeAll(finalStates);
        
        if (!finalStates.isEmpty()) partition.add(new HashSet<>(finalStates));
        if (!nonFinals.isEmpty()) partition.add(new HashSet<>(nonFinals));
        
        // Step 3: Refine partition using Hopcroft's algorithm
        boolean changed;
        do {
            changed = false;
            List<Set<String>> newPartition = new ArrayList<>();
            
            for (Set<String> group : partition) {
                if (group.size() == 1) {
                    newPartition.add(group);
                    continue;
                }
                
                // Split the group based on transitions
                Map<String, Set<String>> signatures = new HashMap<>();
                
                for (String state : group) {
                    StringBuilder signature = new StringBuilder();
                    
                    for (String symbol : dfa.getAlphabet()) {
                        String target = transitions.getOrDefault(state, new HashMap<>()).get(symbol);
                        // Find which group contains the target
                        int groupIndex = -1;
                        for (int i = 0; i < partition.size(); i++) {
                            if (partition.get(i).contains(target)) {
                                groupIndex = i;
                                break;
                            }
                        }
                        signature.append(groupIndex).append(",");
                    }
                    
                    String sig = signature.toString();
                    signatures.putIfAbsent(sig, new HashSet<>());
                    signatures.get(sig).add(state);
                }
                
                // Add all new groups to new partition
                newPartition.addAll(signatures.values());
                
                // Check if we split this group
                if (signatures.size() > 1) {
                    changed = true;
                }
            }
            
            partition = newPartition;
        } while (changed);
        
        // Step 4: Create new DFA from partition
        Map<String, String> stateMapping = new HashMap<>();
        Set<String> newStates = new HashSet<>();
        Set<String> newFinalStates = new HashSet<>();
        Map<String, Map<String, String>> newTransitions = new HashMap<>();
        String newStartState = "";
        
        // Create mapping from old states to new states
        for (int i = 0; i < partition.size(); i++) {
            String newState = "S" + i;
            newStates.add(newState);
            
            for (String oldState : partition.get(i)) {
                stateMapping.put(oldState, newState);
                
                // Check if this is the start state
                if (oldState.equals(dfa.getStartState())) {
                    newStartState = newState;
                }
                
                // Check if this contains a final state
                if (dfa.getFinalStates().contains(oldState)) {
                    newFinalStates.add(newState);
                }
            }
        }
        
        // Create new transitions
        for (String oldState : states) {
            String newState = stateMapping.get(oldState);
            
            if (!newTransitions.containsKey(newState)) {
                newTransitions.put(newState, new HashMap<>());
            }
            
            Map<String, String> oldTrans = transitions.get(oldState);
            if (oldTrans != null) {
                for (Map.Entry<String, String> entry : oldTrans.entrySet()) {
                    String symbol = entry.getKey();
                    String oldTarget = entry.getValue();
                    String newTarget = stateMapping.get(oldTarget);
                    newTransitions.get(newState).put(symbol, newTarget);
                }
            }
        }
        
        return new DFA(newStates, dfa.getAlphabet(), newTransitions, 
                      newStartState, newFinalStates);
    }
    
    private Set<String> findReachableStates(DFA dfa) {
        Set<String> reachable = new HashSet<>();
        Queue<String> queue = new LinkedList<>();
        
        reachable.add(dfa.getStartState());
        queue.add(dfa.getStartState());
        
        while (!queue.isEmpty()) {
            String current = queue.poll();
            Map<String, String> transitions = dfa.getTransitions().get(current);
            
            if (transitions != null) {
                for (String nextState : transitions.values()) {
                    if (!reachable.contains(nextState)) {
                        reachable.add(nextState);
                        queue.add(nextState);
                    }
                }
            }
        }
        
        return reachable;
    }
}