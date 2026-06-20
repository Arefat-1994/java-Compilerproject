import java.util.*;
import java.util.stream.Collectors;

public class NFA {
    public final Set<String> states;
    public final Set<String> alphabet;
    // Map: State -> Symbol -> Set of Target States
    public final Map<String, Map<String, Set<String>>> transitions;
    public final String startState;
    public final Set<String> finalStates;
    public static final String EPSILON = "ε";
    private final Map<Set<String>, Set<String>> epsilonCache = new HashMap<>();

    public NFA(Set<String> states, Set<String> alphabet, Map<String, Map<String, Set<String>>> transitions,
               String startState, Set<String> finalStates) {
        this.states = new TreeSet<>(states);
        this.alphabet = new TreeSet<>(alphabet);
        this.transitions = transitions;
        this.startState = startState;
        this.finalStates = finalStates;
    }

    /**
     * Computes the epsilon closure of a set of states.
     */
    public Set<String> epsilonClosure(Set<String> currentStates) {
        Set<String> sortedStates = new TreeSet<>(currentStates);
        if (epsilonCache.containsKey(sortedStates)) {
            return epsilonCache.get(sortedStates);
        }

        Set<String> closure = new HashSet<>(currentStates);
        Deque<String> stack = new ArrayDeque<>(currentStates);

        while (!stack.isEmpty()) {
            String state = stack.pop();
            Map<String, Set<String>> stateTrans = transitions.getOrDefault(state, Collections.emptyMap());
            Set<String> epsilonTargets = stateTrans.getOrDefault(EPSILON, Collections.emptySet());

            for (String nextState : epsilonTargets) {
                if (!closure.contains(nextState)) {
                    closure.add(nextState);
                    stack.push(nextState);
                }
            }
        }
        epsilonCache.put(sortedStates, closure);
        return closure;
    }

    /**
     * Tests if the NFA accepts the given string.
     */
    public TestResult testString(String s) {
        Set<String> current = epsilonClosure(Set.of(startState));
        StringBuilder pathLog = new StringBuilder();
        pathLog.append(String.format("Start(%s)", current.stream().sorted().collect(Collectors.toList())));

        for (char symbolChar : s.toCharArray()) {
            String symbol = String.valueOf(symbolChar);
            if (!alphabet.contains(symbol)) {
                return new TestResult(false, "Error: Symbol '" + symbol + "' not in alphabet.");
            }

            Set<String> nextStates = new HashSet<>();
            for (String state : current) {
                Map<String, Set<String>> stateTrans = transitions.getOrDefault(state, Collections.emptyMap());
                nextStates.addAll(stateTrans.getOrDefault(symbol, Collections.emptySet()));
            }

            current = epsilonClosure(nextStates);
            pathLog.append(String.format("\n--%s--> %s", symbol, current.stream().sorted().collect(Collectors.toList())));

            if (current.isEmpty()) {
                return new TestResult(false, pathLog.toString() + "\nDEAD STATE: Trapped at symbol '" + symbol + "'.");
            }
        }

        boolean isAccepted = current.stream().anyMatch(finalStates::contains);
        return new TestResult(isAccepted, pathLog.toString());
    }
    
    // Simple record/class to hold test results
    public static class TestResult {
        public final boolean isAccepted;
        public final String log;

        public TestResult(boolean isAccepted, String log) {
            this.isAccepted = isAccepted;
            this.log = log;
        }
    }
}