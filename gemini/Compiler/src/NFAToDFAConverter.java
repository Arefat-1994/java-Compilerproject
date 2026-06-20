import java.util.*;
import java.util.stream.Collectors;

public class NFAToDFAConverter {

    public DFA convert(NFA nfa) {
        Set<String> dfaStates = new HashSet<>();
        Map<Set<String>, String> stateMapping = new HashMap<>();
        Map<String, Map<String, String>> dfaTransitions = new HashMap<>();
        Set<String> dfaFinalStates = new HashSet<>();

        // 1. Initial State
        Set<String> startClosure = nfa.epsilonClosure(Set.of(nfa.startState));
        Deque<Set<String>> queue = new ArrayDeque<>();
        Set<Set<String>> processed = new HashSet<>();
        
        queue.add(startClosure);
        processed.add(startClosure);
        
        String dfaStartStateName = getName(startClosure);
        stateMapping.put(startClosure, dfaStartStateName);
        dfaStates.add(dfaStartStateName);
        
        // Symbols without epsilon
        Set<String> dfaAlphabet = nfa.alphabet.stream()
            .filter(s -> !NFA.EPSILON.equals(s))
            .collect(Collectors.toSet());
        
        boolean deadStateReferenced = false;

        // 2. Subset Construction
        while (!queue.isEmpty()) {
            Set<String> currentNfaSet = queue.poll();
            String currentDfaName = stateMapping.get(currentNfaSet);
            dfaTransitions.put(currentDfaName, new HashMap<>());

            if (currentNfaSet.stream().anyMatch(nfa.finalStates::contains)) {
                dfaFinalStates.add(currentDfaName);
            }

            for (String symbol : dfaAlphabet) {
                Set<String> nextNfaStates = new HashSet<>();
                for (String nfaState : currentNfaSet) {
                    Map<String, Set<String>> transitionsForState = nfa.transitions.getOrDefault(nfaState, Collections.emptyMap());
                    nextNfaStates.addAll(transitionsForState.getOrDefault(symbol, Collections.emptySet()));
                }

                Set<String> nextClosure = nfa.epsilonClosure(nextNfaStates);
                String nextDfaName;

                if (!nextClosure.isEmpty()) {
                    nextDfaName = stateMapping.get(nextClosure);
                    if (nextDfaName == null) {
                        nextDfaName = getName(nextClosure);
                        stateMapping.put(nextClosure, nextDfaName);
                        dfaStates.add(nextDfaName);
                        processed.add(nextClosure);
                        queue.add(nextClosure);
                    }
                } else {
                    nextDfaName = "DEAD";
                    deadStateReferenced = true;
                }
                dfaTransitions.get(currentDfaName).put(symbol, nextDfaName);
            }
        }
        
        // 3. Define the DEAD state if referenced
        if (deadStateReferenced) {
            String deadStateName = "DEAD";
            dfaStates.add(deadStateName);
            dfaTransitions.put(deadStateName, new HashMap<>());
            for (String symbol : dfaAlphabet) {
                dfaTransitions.get(deadStateName).put(symbol, deadStateName);
            }
        }
        
        return new DFA(dfaStates, dfaAlphabet, dfaTransitions, dfaStartStateName, dfaFinalStates);
    }
    
    private String getName(Set<String> stateSet) {
        if (stateSet.isEmpty()) return "DEAD";
        return "{" + stateSet.stream().sorted().collect(Collectors.joining(",")) + "}";
    }
}