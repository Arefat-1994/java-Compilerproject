// MinimizedDFA.java
import java.util.*;

public class MinimizedDFA {
    private DFA dfa;
    private Map<String, String> stateMapping;

    public MinimizedDFA(DFA inputDfa) {
        this.dfa = inputDfa;
        this.stateMapping = new HashMap<>();
        minimize();
    }

    private void minimize() {
        // Implement a simple table-filling method for Moore's algorithm (easier for small DFAs)
        Set<String> states = new HashSet<>(dfa.getStates());
        String trap = dfa.getTrap();
        states.add(trap);  // Include trap if not already

        // Create distinguishable table: Map<String, Map<String, Boolean>>
        Map<String, Map<String, Boolean>> distinguishable = new HashMap<>();
        for (String p : states) {
            Map<String, Boolean> row = new HashMap<>();
            for (String q : states) {
                row.put(q, false);  // Initially assume equivalent
            }
            distinguishable.put(p, row);
        }

        // Mark finals vs non-finals
        Set<String> finals = dfa.getFinals();
        for (String p : states) {
            boolean pFinal = finals.contains(p);
            for (String q : states) {
                boolean qFinal = finals.contains(q);
                if (pFinal != qFinal) {
                    distinguishable.get(p).put(q, true);
                }
            }
        }

        // Iteratively mark based on transitions
        Set<Character> alphabet = dfa.getAlphabet();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (String p : states) {
                for (String q : states) {
                    if (p.equals(q)) continue;
                    if (!distinguishable.get(p).get(q)) {
                        for (char a : alphabet) {
                            String pNext = dfa.getTransition(p, a);
                            String qNext = dfa.getTransition(q, a);
                            if (distinguishable.get(pNext).get(qNext)) {
                                distinguishable.get(p).put(q, true);
                                changed = true;
                                break;
                            }
                        }
                    }
                }
            }
        }

        // Find equivalence classes: group states where !distinguishable[p][q] for all pairs
        Map<String, Set<String>> classes = new HashMap<>();
        List<String> unmarked = new ArrayList<>(states);
        while (!unmarked.isEmpty()) {
            String start = unmarked.remove(0);
            Set<String> equivClass = new HashSet<>();
            equivClass.add(start);
            for (Iterator<String> it = unmarked.iterator(); it.hasNext(); ) {
                String s = it.next();
                boolean equiv = true;
                for (String e : equivClass) {
                    if (distinguishable.get(s).get(e)) {
                        equiv = false;
                        break;
                    }
                }
                if (equiv) {
                    equivClass.add(s);
                    it.remove();
                }
            }
            // Use first as key for class
            String rep = start;
            classes.put(rep, equivClass);
        }

        // Assign new names to equivalence classes
        int id = 0;
        for (Set<String> cls : classes.values()) {
            String newName = "q" + id++;
            for (String old : cls) {
                stateMapping.put(old, newName);
            }
        }
    }

    public DFA getMinimized() {
        Set<String> minStates = new HashSet<>(stateMapping.values());
        DFA minDfa = new DFA();
        for (char a : dfa.getAlphabet()) {
            minDfa.addAlphabet(a);
        }
        for (String newS : minStates) {
            minDfa.addState(newS);
        }
        String minStart = stateMapping.get(dfa.getStart());
        if (minStart != null) {
            minDfa.setStart(minStart);
        }
        for (String oldF : dfa.getFinals()) {
            String newF = stateMapping.get(oldF);
            if (newF != null) {
                minDfa.addFinal(newF);
            }
        }

        // Build transitions: for each new state, pick a representative old state and copy its transitions
        Map<String, String> repMap = new HashMap<>();  // new -> old rep
        for (Map.Entry<String, String> entry : stateMapping.entrySet()) {
            String old = entry.getKey();
            String newS = entry.getValue();
            if (!repMap.containsKey(newS)) {
                repMap.put(newS, old);
            }
        }

        String trap = dfa.getTrap();
        for (String newFrom : minStates) {
            String oldFrom = repMap.get(newFrom);
            if (oldFrom == null) continue;
            Map<Character, String> oldTrans = dfa.getTransitions().getOrDefault(oldFrom, new HashMap<>());
            for (char a : dfa.getAlphabet()) {
                String oldTo = oldTrans.getOrDefault(a, trap);
                String newTo = stateMapping.getOrDefault(oldTo, trap);
                minDfa.addTransition(newFrom, a, newTo);
            }
        }

        minDfa.addState(trap);
        return minDfa;
    }
}