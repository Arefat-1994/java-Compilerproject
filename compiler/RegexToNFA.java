import java.util.*;

public class RegexToNFA {
    private int stateCounter = 0;

    private String getState() {
        stateCounter++;
        return "q" + stateCounter;
    }

    private String addConcatSymbols(String regex) {
        StringBuilder output = new StringBuilder();
        Set<Character> operators = new HashSet<>(Arrays.asList('|', '*', '(', ')'));
        
        for (int i = 0; i < regex.length(); i++) {
            char c1 = regex.charAt(i);
            output.append(c1);
            if (i + 1 < regex.length()) {
                char c2 = regex.charAt(i + 1);
                if ((!operators.contains(c1) || c1 == ')' || c1 == '*') &&
                    (!operators.contains(c2) || c2 == '(')) {
                    output.append('.');
                }
            }
        }
        return output.toString();
    }

    private String toPostfix(String regex) {
        Map<Character, Integer> precedence = new HashMap<>();
        precedence.put('*', 3);
        precedence.put('.', 2);
        precedence.put('|', 1);
        precedence.put('(', 0);

        StringBuilder output = new StringBuilder();
        Stack<Character> stack = new Stack<>();

        for (char c : regex.toCharArray()) {
            if (!"|*().".contains(String.valueOf(c))) {
                output.append(c);
            } else if (c == '(') {
                stack.push(c);
            } else if (c == ')') {
                while (!stack.isEmpty() && stack.peek() != '(') {
                    output.append(stack.pop());
                }
                stack.pop(); // Remove '('
            } else {
                while (!stack.isEmpty() && precedence.getOrDefault(stack.peek(), 0) >= precedence.get(c)) {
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

    @SuppressWarnings("unchecked")
    public NFA convert(String regexString) throws Exception {
        stateCounter = 0;
        String cleanRegex = addConcatSymbols(regexString);
        String postfix = toPostfix(cleanRegex);
        Stack<Map<String, Object>> stack = new Stack<>();
        Set<String> alphabet = new HashSet<>();

        for (char c : postfix.toCharArray()) {
            if (c == '.') {
                if (stack.size() < 2) throw new Exception("Invalid regex");
                Map<String, Object> n2 = stack.pop();
                Map<String, Object> n1 = stack.pop();

                Set<String> n1Finals = (Set<String>) n1.get("finals");
                Map<String, Map<String, Set<String>>> n1Transitions = 
                    (Map<String, Map<String, Set<String>>>) n1.get("transitions");

                for (String finalState : n1Finals) {
                    n1Transitions.putIfAbsent(finalState, new HashMap<>());
                    n1Transitions.get(finalState).putIfAbsent("ε", new HashSet<>());
                    n1Transitions.get(finalState).get("ε").add(n2.get("start"));
                }

                Set<String> n1States = (Set<String>) n1.get("states");
                Set<String> n2States = (Set<String>) n2.get("states");
                Map<String, Map<String, Set<String>>> n2Transitions = 
                    (Map<String, Map<String, Set<String>>>) n2.get("transitions");

                Map<String, Map<String, Set<String>>> mergedTransitions = new HashMap<>(n1Transitions);
                mergedTransitions.putAll(n2Transitions);

                Set<String> mergedStates = new HashSet<>(n1States);
                mergedStates.addAll(n2States);

                Map<String, Object> result = new HashMap<>();
                result.put("start", n1.get("start"));
                result.put("finals", n2.get("finals"));
                result.put("transitions", mergedTransitions);
                result.put("states", mergedStates);
                stack.push(result);
            } else if (c == '|') {
                if (stack.size() < 2) throw new Exception("Invalid regex");
                Map<String, Object> n2 = stack.pop();
                Map<String, Object> n1 = stack.pop();

                String start = getState();
                String end = getState();

                Map<String, Map<String, Set<String>>> n1Transitions = 
                    (Map<String, Map<String, Set<String>>>) n1.get("transitions");
                Map<String, Map<String, Set<String>>> n2Transitions = 
                    (Map<String, Map<String, Set<String>>>) n2.get("transitions");

                Map<String, Map<String, Set<String>>> mergedTransitions = new HashMap<>();
                mergedTransitions.putAll(n1Transitions);
                mergedTransitions.putAll(n2Transitions);

                mergedTransitions.put(start, new HashMap<>());
                Set<String> epsilonTransitions = new HashSet<>();
                epsilonTransitions.add(n1.get("start").toString());
                epsilonTransitions.add(n2.get("start").toString());
                mergedTransitions.get(start).put("ε", epsilonTransitions);

                Set<String> n1Finals = (Set<String>) n1.get("finals");
                Set<String> n2Finals = (Set<String>) n2.get("finals");
                Set<String> allFinals = new HashSet<>(n1Finals);
                allFinals.addAll(n2Finals);

                for (String finalState : allFinals) {
                    mergedTransitions.putIfAbsent(finalState, new HashMap<>());
                    mergedTransitions.get(finalState).putIfAbsent("ε", new HashSet<>());
                    mergedTransitions.get(finalState).get("ε").add(end);
                }

                Set<String> n1States = (Set<String>) n1.get("states");
                Set<String> n2States = (Set<String>) n2.get("states");
                Set<String> mergedStates = new HashSet<>(n1States);
                mergedStates.addAll(n2States);
                mergedStates.add(start);
                mergedStates.add(end);

                Map<String, Object> result = new HashMap<>();
                result.put("start", start);
                result.put("finals", Collections.singleton(end));
                result.put("transitions", mergedTransitions);
                result.put("states", mergedStates);
                stack.push(result);
            } else if (c == '*') {
                if (stack.isEmpty()) throw new Exception("Invalid regex");
                Map<String, Object> n1 = stack.pop();

                String start = getState();
                String end = getState();

                Map<String, Map<String, Set<String>>> transitions = 
                    (Map<String, Map<String, Set<String>>>) n1.get("transitions");

                transitions.put(start, new HashMap<>());
                Set<String> startTransitions = new HashSet<>();
                startTransitions.add(n1.get("start").toString());
                startTransitions.add(end);
                transitions.get(start).put("ε", startTransitions);

                Set<String> finals = (Set<String>) n1.get("finals");
                for (String finalState : finals) {
                    transitions.putIfAbsent(finalState, new HashMap<>());
                    transitions.get(finalState).putIfAbsent("ε", new HashSet<>());
                    Set<String> finalTransitions = transitions.get(finalState).get("ε");
                    finalTransitions.add(n1.get("start").toString());
                    finalTransitions.add(end);
                }

                Set<String> states = (Set<String>) n1.get("states");
                Set<String> newStates = new HashSet<>(states);
                newStates.add(start);
                newStates.add(end);

                Map<String, Object> result = new HashMap<>();
                result.put("start", start);
                result.put("finals", Collections.singleton(end));
                result.put("transitions", transitions);
                result.put("states", newStates);
                stack.push(result);
            } else {
                String start = getState();
                String end = getState();
                alphabet.add(String.valueOf(c));

                Map<String, Map<String, Set<String>>> transitions = new HashMap<>();
                transitions.put(start, new HashMap<>());
                transitions.get(start).put(String.valueOf(c), new HashSet<>(Collections.singletonList(end)));

                Map<String, Object> result = new HashMap<>();
                result.put("start", start);
                result.put("finals", Collections.singleton(end));
                result.put("transitions", transitions);
                result.put("states", new HashSet<>(Arrays.asList(start, end)));
                stack.push(result);
            }
        }

        if (stack.isEmpty()) throw new Exception("Invalid regex");
        Map<String, Object> res = stack.pop();

        Set<String> states = (Set<String>) res.get("states");
        Map<String, Map<String, Set<String>>> transitions = 
            (Map<String, Map<String, Set<String>>>) res.get("transitions");

        return new NFA(states, alphabet, transitions, 
                      res.get("start").toString(), 
                      (Set<String>) res.get("finals"));
    }
}