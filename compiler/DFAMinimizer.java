import java.util.*;
import java.util.stream.Collectors;

public class DFAMinimizer {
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
                    newP.add(new HashSet<>(group));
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