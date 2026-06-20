import java.util.*;

public class NFA {
    private Set<String> states;
    private Set<String> alphabet;
    private Map<String, Map<String, Set<String>>> transitions;
    private String startState;
    private Set<String> finalStates;
    private final String epsilon = "ε";
    private Map<Set<String>, Set<String>> epsilonCache = new HashMap<>();

    public NFA(Set<String> states, Set<String> alphabet,
               Map<String, Map<String, Set<String>>> transitions,
               String startState, Set<String> finalStates) {
        this.states = new TreeSet<>(states);
        this.alphabet = new TreeSet<>(alphabet);
        this.transitions = transitions;
        this.startState = startState;
        this.finalStates = finalStates;
    }

    public Set<String> epsilonClosure(Set<String> states) {
        Set<String> cacheKey = new HashSet<>(states);
        if (epsilonCache.containsKey(cacheKey)) {
            return new HashSet<>(epsilonCache.get(cacheKey));
        }

        Set<String> closure = new HashSet<>(states);
        Stack<String> stack = new Stack<>();
        stack.addAll(states);

        while (!stack.isEmpty()) {
            String state = stack.pop();
            if (transitions.containsKey(state) && transitions.get(state).containsKey(epsilon)) {
                Set<String> epsilonTransitions = transitions.get(state).get(epsilon);
                for (String nextState : epsilonTransitions) {
                    if (!closure.contains(nextState)) {
                        closure.add(nextState);
                        stack.push(nextState);
                    }
                }
            }
        }

        epsilonCache.put(cacheKey, new HashSet<>(closure));
        return closure;
    }

    public TestResult testString(String s) {
        Set<String> current = epsilonClosure(Collections.singleton(startState));
        List<String> pathLog = new ArrayList<>();
        pathLog.add("Start(" + current + ")");

        for (char c : s.toCharArray()) {
            String symbol = String.valueOf(c);
            if (!alphabet.contains(symbol)) {
                return new TestResult(false, "Error: Symbol '" + symbol + "' not in alphabet");
            }

            Set<String> nextStates = new HashSet<>();
            for (String state : current) {
                if (transitions.containsKey(state) && transitions.get(state).containsKey(symbol)) {
                    nextStates.addAll(transitions.get(state).get(symbol));
                }
            }

            current = epsilonClosure(nextStates);
            pathLog.add("--" + symbol + "--> " + current);

            if (current.isEmpty()) {
                return new TestResult(false, "DEAD STATE: Trapped at symbol '" + symbol + "'. No valid transitions.");
            }
        }

        Set<String> intersection = new HashSet<>(current);
        intersection.retainAll(finalStates);
        boolean isAccepted = !intersection.isEmpty();
        return new TestResult(isAccepted, String.join(" \n", pathLog));
    }

    // Getters
    public Set<String> getStates() { return new TreeSet<>(states); }
    public Set<String> getAlphabet() { return new TreeSet<>(alphabet); }
    public Map<String, Map<String, Set<String>>> getTransitions() { 
        return new HashMap<>(transitions); 
    }
    public String getStartState() { return startState; }
    public Set<String> getFinalStates() { return new HashSet<>(finalStates); }
    public String getEpsilon() { return epsilon; }
}