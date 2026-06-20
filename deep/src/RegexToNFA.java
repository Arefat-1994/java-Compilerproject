import java.util.*;

public class RegexToNFA {
    private int stateCounter = 0;
    
    public NFA convert(String regex) throws Exception {
        stateCounter = 0;
        String postfix = toPostfix(addConcat(regex));
        Stack<Map<String, Object>> stack = new Stack<>();
        Set<String> alphabet = new HashSet<>();
        
        for (char c : postfix.toCharArray()) {
            if (c == '.') {
                // Concatenation
                Map<String, Object> nfa2 = stack.pop();
                Map<String, Object> nfa1 = stack.pop();
                stack.push(concatenate(nfa1, nfa2));
            } else if (c == '|') {
                // Union
                Map<String, Object> nfa2 = stack.pop();
                Map<String, Object> nfa1 = stack.pop();
                stack.push(union(nfa1, nfa2));
            } else if (c == '*') {
                // Kleene star
                Map<String, Object> nfa = stack.pop();
                stack.push(kleeneStar(nfa));
            } else {
                // Basic symbol
                stack.push(basicNFA(String.valueOf(c)));
                alphabet.add(String.valueOf(c));
            }
        }
        
        Map<String, Object> result = stack.pop();
        return new NFA(
            (Set<String>) result.get("states"),
            alphabet,
            (Map<String, Map<String, Set<String>>>) result.get("transitions"),
            (String) result.get("start"),
            (Set<String>) result.get("finals")
        );
    }
    
    private String addConcat(String regex) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < regex.length(); i++) {
            char c = regex.charAt(i);
            result.append(c);
            if (i + 1 < regex.length()) {
                char next = regex.charAt(i + 1);
                if (shouldAddConcat(c, next)) {
                    result.append('.');
                }
            }
        }
        return result.toString();
    }
    
    private boolean shouldAddConcat(char c1, char c2) {
        if (c1 == '(' || c1 == '|') return false;
        if (c2 == ')' || c2 == '|' || c2 == '*') return false;
        return true;
    }
    
    private String toPostfix(String regex) {
        StringBuilder output = new StringBuilder();
        Stack<Character> stack = new Stack<>();
        Map<Character, Integer> precedence = new HashMap<>();
        precedence.put('|', 1);
        precedence.put('.', 2);
        precedence.put('*', 3);
        
        for (char c : regex.toCharArray()) {
            if (isOperand(c)) {
                output.append(c);
            } else if (c == '(') {
                stack.push(c);
            } else if (c == ')') {
                while (!stack.isEmpty() && stack.peek() != '(') {
                    output.append(stack.pop());
                }
                stack.pop(); // Remove '('
            } else {
                while (!stack.isEmpty() && precedence.getOrDefault(stack.peek(), 0) 
                       >= precedence.getOrDefault(c, 0)) {
                    output.append(stack.pop());
                }
                stack.push(c);
            }
        }
        
        while (!stack.isEmpty()) {
            output.append(stack.pop());
        }
        
        return output.toString();
    }
    
    private boolean isOperand(char c) {
        return c != '(' && c != ')' && c != '|' && c != '.' && c != '*';
    }
    
    private Map<String, Object> basicNFA(String symbol) {
        String start = "q" + stateCounter++;
        String end = "q" + stateCounter++;
        
        Set<String> states = new HashSet<>(Arrays.asList(start, end));
        Set<String> finals = new HashSet<>(Collections.singletonList(end));
        
        Map<String, Map<String, Set<String>>> transitions = new HashMap<>();
        transitions.put(start, new HashMap<>());
        transitions.get(start).put(symbol, new HashSet<>(Collections.singletonList(end)));
        
        Map<String, Object> nfa = new HashMap<>();
        nfa.put("start", start);
        nfa.put("finals", finals);
        nfa.put("states", states);
        nfa.put("transitions", transitions);
        
        return nfa;
    }
    
    private Map<String, Object> concatenate(Map<String, Object> nfa1, Map<String, Object> nfa2) {
        @SuppressWarnings("unchecked")
        Set<String> finals1 = (Set<String>) nfa1.get("finals");
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Set<String>>> trans1 = 
            (Map<String, Map<String, Set<String>>>) nfa1.get("transitions");
        
        String start2 = (String) nfa2.get("start");
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Set<String>>> trans2 = 
            (Map<String, Map<String, Set<String>>>) nfa2.get("transitions");
        
        // Add epsilon transitions from finals of nfa1 to start of nfa2
        for (String finalState : finals1) {
            trans1.putIfAbsent(finalState, new HashMap<>());
            trans1.get(finalState).putIfAbsent("ε", new HashSet<>());
            trans1.get(finalState).get("ε").add(start2);
        }
        
        // Merge transitions
        trans1.putAll(trans2);
        
        @SuppressWarnings("unchecked")
        Set<String> states1 = (Set<String>) nfa1.get("states");
        @SuppressWarnings("unchecked")
        Set<String> states2 = (Set<String>) nfa2.get("states");
        
        Set<String> states = new HashSet<>(states1);
        states.addAll(states2);
        
        Map<String, Object> result = new HashMap<>();
        result.put("start", nfa1.get("start"));
        result.put("finals", nfa2.get("finals"));
        result.put("states", states);
        result.put("transitions", trans1);
        
        return result;
    }
    
    private Map<String, Object> union(Map<String, Object> nfa1, Map<String, Object> nfa2) {
        String newStart = "q" + stateCounter++;
        String newFinal = "q" + stateCounter++;
        
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Set<String>>> trans1 = 
            (Map<String, Map<String, Set<String>>>) nfa1.get("transitions");
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Set<String>>> trans2 = 
            (Map<String, Map<String, Set<String>>>) nfa2.get("transitions");
        
        Map<String, Map<String, Set<String>>> transitions = new HashMap<>();
        transitions.putAll(trans1);
        transitions.putAll(trans2);
        
        // Add new start state
        transitions.put(newStart, new HashMap<>());
        transitions.get(newStart).put("ε", new HashSet<>());
        transitions.get(newStart).get("ε").add((String) nfa1.get("start"));
        transitions.get(newStart).get("ε").add((String) nfa2.get("start"));
        
        // Add epsilon transitions from old finals to new final
        @SuppressWarnings("unchecked")
        Set<String> finals1 = (Set<String>) nfa1.get("finals");
        @SuppressWarnings("unchecked")
        Set<String> finals2 = (Set<String>) nfa2.get("finals");
        
        for (String finalState : finals1) {
            transitions.putIfAbsent(finalState, new HashMap<>());
            transitions.get(finalState).putIfAbsent("ε", new HashSet<>());
            transitions.get(finalState).get("ε").add(newFinal);
        }
        
        for (String finalState : finals2) {
            transitions.putIfAbsent(finalState, new HashMap<>());
            transitions.get(finalState).putIfAbsent("ε", new HashSet<>());
            transitions.get(finalState).get("ε").add(newFinal);
        }
        
        // Collect all states
        @SuppressWarnings("unchecked")
        Set<String> states1 = (Set<String>) nfa1.get("states");
        @SuppressWarnings("unchecked")
        Set<String> states2 = (Set<String>) nfa2.get("states");
        
        Set<String> states = new HashSet<>(states1);
        states.addAll(states2);
        states.add(newStart);
        states.add(newFinal);
        
        Map<String, Object> result = new HashMap<>();
        result.put("start", newStart);
        result.put("finals", Collections.singleton(newFinal));
        result.put("states", states);
        result.put("transitions", transitions);
        
        return result;
    }
    
    private Map<String, Object> kleeneStar(Map<String, Object> nfa) {
        String newStart = "q" + stateCounter++;
        String newFinal = "q" + stateCounter++;
        
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Set<String>>> transitions = 
            (Map<String, Map<String, Set<String>>>) nfa.get("transitions");
        
        // Add epsilon from new start to old start and new final
        transitions.put(newStart, new HashMap<>());
        transitions.get(newStart).put("ε", new HashSet<>());
        transitions.get(newStart).get("ε").add((String) nfa.get("start"));
        transitions.get(newStart).get("ε").add(newFinal);
        
        // Add epsilon from old finals to old start and new final
        @SuppressWarnings("unchecked")
        Set<String> finals = (Set<String>) nfa.get("finals");
        
        for (String finalState : finals) {
            transitions.putIfAbsent(finalState, new HashMap<>());
            transitions.get(finalState).putIfAbsent("ε", new HashSet<>());
            transitions.get(finalState).get("ε").add((String) nfa.get("start"));
            transitions.get(finalState).get("ε").add(newFinal);
        }
        
        // Collect all states
        @SuppressWarnings("unchecked")
        Set<String> oldStates = (Set<String>) nfa.get("states");
        Set<String> states = new HashSet<>(oldStates);
        states.add(newStart);
        states.add(newFinal);
        
        Map<String, Object> result = new HashMap<>();
        result.put("start", newStart);
        result.put("finals", Collections.singleton(newFinal));
        result.put("states", states);
        result.put("transitions", transitions);
        
        return result;
    }
}