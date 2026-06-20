import java.util.*;


public class DFA {
    public final Set<String> states;
    public final Set<String> alphabet;
    // Map: State -> Symbol -> Target State (String)
    public final Map<String, Map<String, String>> transitions;
    public final String startState;
    public final Set<String> finalStates;

    public DFA(Set<String> states, Set<String> alphabet, Map<String, Map<String, String>> transitions,
               String startState, Set<String> finalStates) {
        this.states = new TreeSet<>(states);
        this.alphabet = new TreeSet<>(alphabet);
        this.transitions = transitions;
        this.startState = startState;
        this.finalStates = finalStates;
    }

    /**
     * Tests if the DFA accepts the given string.
     */
    public NFA.TestResult testString(String s) {
        String current = startState;
        StringBuilder pathLog = new StringBuilder(current);

        for (char symbolChar : s.toCharArray()) {
            String symbol = String.valueOf(symbolChar);
            if (!alphabet.contains(symbol)) {
                return new NFA.TestResult(false, "Error: Symbol '" + symbol + "' not in alphabet");
            }

            Map<String, String> stateTrans = transitions.getOrDefault(current, Collections.emptyMap());
            String next = stateTrans.getOrDefault(symbol, null);

            if (next == null || "DEAD".equals(next)) {
                pathLog.append(" -> DEAD");
                return new NFA.TestResult(false, pathLog.toString() + "\nDEAD STATE: No transition defined from " + current + " with '" + symbol + "'");
            }
            
            current = next;
            pathLog.append(" -> ").append(current);
        }

        boolean isAccepted = finalStates.contains(current);
        String finalLog = pathLog.toString();
        if (!isAccepted) {
            finalLog += " (Ended in Non-Final State)";
        }
        return new NFA.TestResult(isAccepted, finalLog);
    }
}