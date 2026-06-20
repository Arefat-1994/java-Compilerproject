import java.util.*;

public class NFAToDFAConverter {
    public DFA convert(NFA nfa) {
        Set<String> nfaAlphabet = new HashSet<>(nfa.getAlphabet());
        nfaAlphabet.remove("ε");

        Set<String> startClosureSet = nfa.epsilonClosure(Collections.singleton(nfa.getStartState()));

        Set<Set<String>> dfaStatesSet = new HashSet<>();
        Map<String, Map<String, String>> dfaTransitions = new HashMap<>();
        Set<String> dfaFinalStates = new HashSet<>();
        Queue<Set<String>> queue = new LinkedList<>();
        Set<Set<String>> processed = new HashSet<>();

        queue.add(startClosureSet);
        processed.add(startClosureSet);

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

        Set<String> dfaStates = new HashSet<>();
        for (Set<String> stateSet : stateMapping.keySet()) {
            dfaStates.add(stateMapping.get(stateSet));
        }
        
        boolean hasDeadState = false;
        for (Map<String, String> trans : dfaTransitions.values()) {
            for (String target : trans.values()) {
                if ("DEAD".equals(target)) {
                    hasDeadState = true;
                    break;
                }
            }
            if (hasDeadState) break;
        }

        if (hasDeadState) {
            dfaStates.add("DEAD");
            dfaTransitions.put("DEAD", new HashMap<>());
            for (String symbol : nfaAlphabet) {
                dfaTransitions.get("DEAD").put(symbol, "DEAD");
            }
        }

        String dfaStartState = getStateName(startClosureSet);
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