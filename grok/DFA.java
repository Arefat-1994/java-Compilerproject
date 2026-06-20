// DFA.java
import java.util.*;

public class DFA {
    private Set<String> states;
    private Set<Character> alphabet;
    private String startState;
    private Set<String> finalStates;
    private Map<String, Map<Character, String>> transitions;
    private String trapState;

    public DFA() {
        states = new HashSet<>();
        alphabet = new HashSet<>();
        finalStates = new HashSet<>();
        transitions = new HashMap<>();
        trapState = "TRAP";
    }

    public void addState(String state) {
        states.add(state);
    }

    public void addAlphabet(Character sym) {
        alphabet.add(sym);
    }

    public void setStart(String start) {
        startState = start;
    }

    public void addFinal(String finalState) {
        finalStates.add(finalState);
    }

    public void addTransition(String from, Character on, String to) {
        states.add(from);
        states.add(to);
        alphabet.add(on);
        transitions.computeIfAbsent(from, k -> new HashMap<>()).put(on, to);
    }

    public String getTransition(String state, Character sym) {
        if (!transitions.containsKey(state) || !transitions.get(state).containsKey(sym)) {
            return trapState;
        }
        return transitions.get(state).get(sym);
    }

    public Set<String> getStates() { return states; }
    public Set<Character> getAlphabet() { return alphabet; }
    public String getStart() { return startState; }
    public Set<String> getFinals() { return finalStates; }
    public Map<String, Map<Character, String>> getTransitions() { return transitions; }
    public String getTrap() { return trapState; }

    public boolean accepts(String input) {
        String current = startState;
        for (char c : input.toCharArray()) {
            current = getTransition(current, c);
            if (current.equals(trapState)) return false;
        }
        return finalStates.contains(current);
    }
}