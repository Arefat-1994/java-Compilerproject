// NFA.java
import java.util.*;

public class NFA {
    private Set<String> states;
    private Set<Character> alphabet;
    private String startState;
    private Set<String> finalStates;
    private Map<String, Map<Character, Set<String>>> transitions;
    private Map<String, Set<String>> epsilonTransitions;

    public NFA() {
        states = new HashSet<>();
        alphabet = new HashSet<>();
        finalStates = new HashSet<>();
        transitions = new HashMap<>();
        epsilonTransitions = new HashMap<>();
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
        if (on == null) { // epsilon
            epsilonTransitions.computeIfAbsent(from, k -> new HashSet<>()).add(to);
        } else {
            alphabet.add(on);
            transitions.computeIfAbsent(from, k -> new HashMap<>()).computeIfAbsent(on, k -> new HashSet<>()).add(to);
        }
    }

    public Set<String> epsilonClosure(Set<String> states) {
        Set<String> closure = new HashSet<>(states);
        Stack<String> stack = new Stack<>();
        stack.addAll(states);
        while (!stack.isEmpty()) {
            String s = stack.pop();
            if (epsilonTransitions.containsKey(s)) {
                for (String t : epsilonTransitions.get(s)) {
                    if (closure.add(t)) {
                        stack.push(t);
                    }
                }
            }
        }
        return closure;
    }

    public Set<String> move(Set<String> states, Character sym) {
        Set<String> next = new HashSet<>();
        for (String s : states) {
            if (transitions.containsKey(s) && transitions.get(s).containsKey(sym)) {
                next.addAll(transitions.get(s).get(sym));
            }
        }
        return next;
    }

    public Set<String> getStates() { return states; }
    public Set<Character> getAlphabet() { return alphabet; }
    public String getStart() { return startState; }
    public Set<String> getFinals() { return finalStates; }
    public Map<String, Map<Character, Set<String>>> getTransitions() { return transitions; }
    public Map<String, Set<String>> getEpsilon() { return epsilonTransitions; }
}