import java.io.*;
import java.util.*;

public class AutomataVisualizer {

    /**
     * Draws the automaton using Graphviz (dot tool).
     * Requires Graphviz to be installed and in system PATH.
     */
    public void draw(Object automaton, String title, String outputFilename) throws IOException {
        String dotCode = generateDotCode(automaton, title);

        // 1. Write DOT code to a temporary file
        File dotFile = File.createTempFile("automata_viz_", ".dot");
        dotFile.deleteOnExit();
        try (PrintWriter out = new PrintWriter(dotFile)) {
            out.println(dotCode);
        }

        // 2. Prepare ProcessBuilder command
        List<String> command = Arrays.asList(
                "dot", "-Tpng",
                dotFile.getAbsolutePath(),
                "-o", outputFilename
        );

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectErrorStream(true); // merge stdout and stderr

        Process process = builder.start();

        // Capture process output (for debugging)
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println("[Graphviz] " + line);
            }
        } catch (IOException e) {
            System.err.println("Error reading Graphviz output: " + e.getMessage());
        }

        try {
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IOException("Graphviz 'dot' command failed with exit code " + exitCode +
                        ". Ensure Graphviz is installed and in your PATH.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Graphviz process was interrupted.", e);
        }
    }

    private String generateDotCode(Object automaton, String title) {
        StringBuilder dot = new StringBuilder();
        dot.append("digraph ").append(title.replaceAll("\\s", "")).append(" {\n");
        dot.append("    rankdir=LR;\n");
        dot.append("    graph [ranksep=0.3, nodesep=0.3, margin=\"0.1\"];\n");
        dot.append("    node [fontsize=10, height=0.25, width=0.25, shape=circle];\n");
        dot.append("    edge [fontsize=8, arrowsize=0.6];\n");

        Set<String> states;
        Set<String> finalStates;
        String startState;

        if (automaton instanceof NFA) {
            NFA nfa = (NFA) automaton;
            states = nfa.states;
            finalStates = nfa.finalStates;
            startState = nfa.startState;
        } else if (automaton instanceof DFA) {
            DFA dfa = (DFA) automaton;
            states = dfa.states;
            finalStates = dfa.finalStates;
            startState = dfa.startState;
        } else {
            return "digraph Error { label=\"Invalid Automaton Type\"; }";
        }

        // 1. Define Nodes (States)
        for (String state : states) {
            String shape = finalStates.contains(state) ? "doublecircle" : "circle";
            String color = "white"; // default
            if (state.equals(startState) && finalStates.contains(state)) {
                color = "lightblue";
            } else if (state.equals(startState)) {
                color = "lightgreen";
            } else if (finalStates.contains(state)) {
                color = "lightcoral";
            }

            dot.append(String.format("    %s [label=\"%s\", shape=%s, style=filled, fillcolor=%s];\n",
                    escape(state), state, shape, color));
        }

        // 2. Define Start Arrow
        dot.append("    start [label=\"\", shape=none, width=0, height=0];\n");
        dot.append(String.format("    start -> %s;\n", escape(startState)));

        // 3. Define Transitions
        Map<String, Map<String, List<String>>> groupedTrans = new HashMap<>();

        if (automaton instanceof NFA) {
            NFA nfa = (NFA) automaton;
            for (String src : nfa.transitions.keySet()) {
                for (Map.Entry<String, Set<String>> entry : nfa.transitions.get(src).entrySet()) {
                    String symbol = entry.getKey();
                    for (String tgt : entry.getValue()) {
                        groupedTrans.computeIfAbsent(src, k -> new HashMap<>())
                                .computeIfAbsent(tgt, k -> new ArrayList<>())
                                .add(symbol);
                    }
                }
            }
        } else if (automaton instanceof DFA) {
            DFA dfa = (DFA) automaton;
            for (String src : dfa.transitions.keySet()) {
                for (Map.Entry<String, String> entry : dfa.transitions.get(src).entrySet()) {
                    String symbol = entry.getKey();
                    String tgt = entry.getValue();
                    if (tgt != null) {
                        groupedTrans.computeIfAbsent(src, k -> new HashMap<>())
                                .computeIfAbsent(tgt, k -> new ArrayList<>())
                                .add(symbol);
                    }
                }
            }
        }

        // 4. Append transitions to DOT
        for (String src : groupedTrans.keySet()) {
            for (String tgt : groupedTrans.get(src).keySet()) {
                String label = String.join(",", groupedTrans.get(src).get(tgt));
                dot.append(String.format("    %s -> %s [label=\"%s\"];\n",
                        escape(src), escape(tgt), label));
            }
        }

        dot.append("}\n");
        return dot.toString();
    }

    // Escapes special characters for Graphviz DOT
    private String escape(String s) {
        if (s == null) return "null";
        return "\"" + s.replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
