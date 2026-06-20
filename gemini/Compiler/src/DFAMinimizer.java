import java.util.*;
import java.util.stream.Collectors;

public class DFAMinimizer {

    public DFA minimize(DFA dfa) {
        // 1. Remove Unreachable States
        Set<String> reachable = getReachableStates(dfa);
        Set<String> validStates = dfa.states.stream().filter(reachable::contains).collect(Collectors.toSet());
        Set<String> finalStates = dfa.finalStates.stream().filter(reachable::contains).collect(Collectors.toSet());
        
        if (!validStates.contains(dfa.startState)) {
             // Should not happen if start state is reachable, but for safety:
             throw new IllegalStateException("Start state is unreachable or missing.");
        }

        // 2. Hopcroft's Partitioning
        Set<Set<String>> P = hopcroftsAlgorithm(dfa, validStates, finalStates);
        
        // 3. Rebuild Minimized DFA
        Map<String, String> stateMap = new HashMap<>();
        Set<String> newStates = new HashSet<>();
        Set<String> newFinals = new HashSet<>();
        String newStart = null;
        
        int i = 0;
        for (Set<String> group : P) {
            String name = "M" + i++;
            newStates.add(name);
            for (String s : group) {
                stateMap.put(s, name);
                if (s.equals(dfa.startState)) newStart = name;
                if (finalStates.contains(s)) newFinals.add(name);
            }
        }
        
        Map<String, Map<String, String>> newTrans = new HashMap<>();
        for (Set<String> group : P) {
            String rep = group.iterator().next(); // Representative state
            String src = stateMap.get(rep);
            newTrans.put(src, new HashMap<>());
            
            for (String charSymbol : dfa.alphabet) {
                String tgt = dfa.transitions.getOrDefault(rep, Collections.emptyMap()).get(charSymbol);
                if (tgt != null && reachable.contains(tgt)) {
                    newTrans.get(src).put(charSymbol, stateMap.get(tgt));
                } else if ("DEAD".equals(tgt)) {
                    // Check if DEAD state exists and is reachable (often it is, by convention)
                    if (reachable.contains("DEAD")) {
                        newTrans.get(src).put(charSymbol, stateMap.get("DEAD"));
                    } else {
                        // Dead state was unreachable, transition becomes null/undefined in minimized DFA
                        newTrans.get(src).put(charSymbol, null);
                    }
                }
            }
        }

        // Add back the dead state if it was reachable and involved in transitions
        String deadName = stateMap.get("DEAD");
        if (deadName != null && !newTrans.containsKey(deadName)) {
             newTrans.put(deadName, new HashMap<>());
             for (String charSymbol : dfa.alphabet) {
                 newTrans.get(deadName).put(charSymbol, deadName);
             }
        }
        
        return new DFA(newStates, dfa.alphabet, newTrans, newStart, newFinals);
    }
    
    private Set<String> getReachableStates(DFA dfa) {
        Set<String> reachable = new HashSet<>();
        Deque<String> queue = new ArrayDeque<>();
        
        reachable.add(dfa.startState);
        queue.add(dfa.startState);
        
        while (!queue.isEmpty()) {
            String curr = queue.poll();
            if (dfa.transitions.containsKey(curr)) {
                for (String next : dfa.transitions.get(curr).values()) {
                    if (next != null && !reachable.contains(next)) {
                        reachable.add(next);
                        queue.add(next);
                    }
                }
            }
        }
        return reachable;
    }
    
    private Set<Set<String>> hopcroftsAlgorithm(DFA dfa, Set<String> allStates, Set<String> finalStates) {
        // Initial partition: [Finals, Non-Finals]
        Set<Set<String>> P = new HashSet<>();
        if (!finalStates.isEmpty()) P.add(finalStates);
        Set<String> nonFinals = new HashSet<>(allStates);
        nonFinals.removeAll(finalStates);
        if (!nonFinals.isEmpty()) P.add(nonFinals);
        
        // Use a Set of Sets for partitioning, which is easier to work with
        Set<Set<String>> P_new = new HashSet<>();
        
        while (P_new.size() != P.size()) {
            P_new = new HashSet<>();
            for (Set<String> group : P) {
                if (group.size() <= 1) {
                    P_new.add(group);
                    continue;
                }
                
                // Map: Signature -> Set of States with that signature
                Map<List<Integer>, Set<String>> splitter = new HashMap<>();
                
                for (String state : group) {
                    List<Integer> signature = new ArrayList<>();
                    for (String charSymbol : dfa.alphabet) {
                        String target = dfa.transitions.getOrDefault(state, Collections.emptyMap()).get(charSymbol);
                        int target_idx = -1;
                        if (target != null) {
                            int idx = 0;
                            for (Set<String> p_group : P) {
                                if (p_group.contains(target)) {
                                    target_idx = idx;
                                    break;
                                }
                                idx++;
                            }
                        }
                        signature.add(target_idx);
                    }
                    
                    splitter.computeIfAbsent(signature, k -> new HashSet<>()).add(state);
                }
                P_new.addAll(splitter.values());
            }
            
            if (P_new.size() == P.size()) break;
            P = P_new;
        }
        
        return P;
    }
}