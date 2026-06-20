// Main.java
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;

public class Main extends JFrame implements ActionListener {
    private NFA currentNFA;
    private DFA currentDFA;
    private DFA minimizedDFA;
    private RegEx currentRegEx;
    private JTextArea detailsArea;
    private Visualize nfaViz, dfaViz, minViz;
    private JTabbedPane tabbedPane;

    public Main() {
        setTitle("Automata Converter");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Menu Bar
        JMenuBar menuBar = new JMenuBar();
        setJMenuBar(menuBar);

        // File Menu
        JMenu fileMenu = new JMenu("File");
        menuBar.add(fileMenu);
        JMenuItem newNFA = new JMenuItem("New NFA Input");
        newNFA.addActionListener(this);
        fileMenu.add(newNFA);
        JMenuItem newDFA = new JMenuItem("New DFA Input");
        newDFA.addActionListener(this);
        fileMenu.add(newDFA);
        JMenuItem saveGraph = new JMenuItem("Save Graph");
        saveGraph.addActionListener(this);
        fileMenu.add(saveGraph);
        JMenuItem saveJSON = new JMenuItem("Save JSON");
        saveJSON.addActionListener(this);
        fileMenu.add(saveJSON);
        JMenuItem loadJSON = new JMenuItem("Load JSON File");
        loadJSON.addActionListener(this);
        fileMenu.add(loadJSON);

        // Edit Menu
        JMenu editMenu = new JMenu("Edit");
        menuBar.add(editMenu);
        JMenuItem addState = new JMenuItem("Add State");
        addState.addActionListener(this);
        editMenu.add(addState);
        JMenuItem addTrans = new JMenuItem("Add Transition");
        addTrans.addActionListener(this);
        editMenu.add(addTrans);
        JMenuItem clearAll = new JMenuItem("Clear All");
        clearAll.addActionListener(this);
        editMenu.add(clearAll);

        // Convert Menu
        JMenu convertMenu = new JMenu("Convert");
        menuBar.add(convertMenu);
        JMenuItem nfaToDfa = new JMenuItem("NFA to DFA");
        nfaToDfa.addActionListener(this);
        convertMenu.add(nfaToDfa);
        JMenuItem dfaToNfa = new JMenuItem("DFA to NFA");
        dfaToNfa.addActionListener(this);
        convertMenu.add(dfaToNfa);
        JMenuItem minimize = new JMenuItem("Minimize DFA");
        minimize.addActionListener(this);
        convertMenu.add(minimize);

        // View Menu
        JMenu viewMenu = new JMenu("View");
        menuBar.add(viewMenu);
        JMenuItem viewNFA = new JMenuItem("NFA Graph");
        viewNFA.addActionListener(this);
        viewMenu.add(viewNFA);
        JMenuItem viewDFA = new JMenuItem("DFA Graph");
        viewDFA.addActionListener(this);
        viewMenu.add(viewDFA);
        JMenuItem viewMin = new JMenuItem("Minimized Graph");
        viewMin.addActionListener(this);
        viewMenu.add(viewMin);
        JMenuItem viewDetails = new JMenuItem("View Details");
        viewDetails.addActionListener(this);
        viewMenu.add(viewDetails);

        // Test Menu
        JMenu testMenu = new JMenu("Test");
        menuBar.add(testMenu);
        JMenuItem testString = new JMenuItem("Test String");
        testString.addActionListener(this);
        testMenu.add(testString);
        JMenuItem testMultiple = new JMenuItem("Test Multiple Strings");
        testMultiple.addActionListener(this);
        testMenu.add(testMultiple);
        JMenuItem genTest = new JMenuItem("Generate Test Case");
        genTest.addActionListener(this);
        testMenu.add(genTest);

        // RegularExpr Menu
        JMenu regMenu = new JMenu("RegularExpr");
        menuBar.add(regMenu);
        JMenuItem regToNFA = new JMenuItem("Regex to NFA");
        regToNFA.addActionListener(this);
        regMenu.add(regToNFA);
        // Uses subset construction for DFA from that NFA

        // Help Menu
        JMenu helpMenu = new JMenu("Help");
        menuBar.add(helpMenu);
        JMenuItem about = new JMenuItem("About");
        about.addActionListener(this);
        helpMenu.add(about);
        JMenuItem doc = new JMenuItem("Documentation");
        doc.addActionListener(this);
        helpMenu.add(doc);

        // Content
        tabbedPane = new JTabbedPane();
        detailsArea = new JTextArea();
        detailsArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(detailsArea);
        tabbedPane.add("Details", scroll);

        JPanel vizPanel = new JPanel(new CardLayout());
        add(tabbedPane, BorderLayout.CENTER);
        setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        String cmd = e.getActionCommand();
        switch (cmd) {
            case "New NFA Input":
                currentNFA = inputNFA();
                detailsArea.setText(describeNFA(currentNFA));
                break;
            case "New DFA Input":
                currentDFA = inputDFA();
                detailsArea.setText(describeDFA(currentDFA));
                break;
            case "NFA to DFA":
                if (currentNFA != null) {
                    currentDFA = nfaToDFA(currentNFA);
                    detailsArea.setText("Converted to DFA:\n" + describeDFA(currentDFA));
                }
                break;
            case "Minimize DFA":
                if (currentDFA != null) {
                    MinimizedDFA min = new MinimizedDFA(currentDFA);
                    minimizedDFA = min.getMinimized();
                    detailsArea.setText("Minimized DFA:\n" + describeDFA(minimizedDFA));
                }
                break;
            case "Test String":
                if (currentDFA != null) {
                    String input = JOptionPane.showInputDialog("Enter string:");
                    boolean acc = currentDFA.accepts(input);
                    detailsArea.append("\n" + input + " accepts: " + acc);
                }
                break;
            case "Regex to NFA":
                String regex = JOptionPane.showInputDialog("Enter regex:");
                currentRegEx = new RegEx(regex);
                currentNFA = currentRegEx.toNFA();
                detailsArea.setText("NFA from regex: " + regex);
                break;
            // Add other cases: save/load as text files, add state/trans via dialogs, view graphs by adding tabs with Visualize panels
            case "View Details":
                // Already in details tab
                break;
            case "About":
                JOptionPane.showMessageDialog(this, "Automata Converter v1.0");
                break;
            case "Documentation":
                // Show doc in details
                detailsArea.setText(getDocumentation());
                break;
            default:
                // Handle others
        }
    }

    private NFA inputNFA() {
        // Dialog for input, simplified: use text input
        String input = JOptionPane.showInputDialog("Enter NFA desc (simple text):");
        NFA nfa = new NFA();
        // Parse input, placeholder
        nfa.addState("q0");
        nfa.setStart("q0");
        nfa.addFinal("q1");
        return nfa;
    }

    private DFA inputDFA() {
        DFA dfa = new DFA();
        // Similar
        dfa.addState("q0");
        dfa.setStart("q0");
        dfa.addFinal("q1");
        return dfa;
    }

    private DFA nfaToDFA(NFA nfa) {
        // Subset construction
        Map<String, Set<String>> powerSet = new HashMap<>();
        Queue<String> queue = new LinkedList<>();
        Set<String> initial = nfa.epsilonClosure(Collections.singleton(nfa.getStart()));
        String initStr = setToString(initial);
        powerSet.put(initStr, initial);
        queue.add(initStr);

        DFA dfa = new DFA();
        dfa.setStart(initStr);

        while (!queue.isEmpty()) {
            String currStr = queue.poll();
            Set<String> currSet = powerSet.get(currStr);
            dfa.addState(currStr);

            if (intersection(currSet, nfa.getFinals()).size() > 0) {
                dfa.addFinal(currStr);
            }

            for (char a : nfa.getAlphabet()) {
                Set<String> moveSet = nfa.move(currSet, a);
                Set<String> closure = nfa.epsilonClosure(moveSet);
                if (!closure.isEmpty()) {
                    String nextStr = setToString(closure);
                    if (!powerSet.containsKey(nextStr)) {
                        powerSet.put(nextStr, closure);
                        queue.add(nextStr);
                    }
                    dfa.addTransition(currStr, a, nextStr);
                } else {
                    dfa.addTransition(currStr, a, dfa.getTrap());
                }
            }
        }
        dfa.addState(dfa.getTrap());
        return dfa;
    }

    private String setToString(Set<String> s) {
        List<String> list = new ArrayList<>(s);
        Collections.sort(list);
        return String.join(",", list);
    }

    private Set<String> intersection(Set<String> a, Set<String> b) {
        Set<String> res = new HashSet<>(a);
        res.retainAll(b);
        return res;
    }

    private String describeNFA(NFA nfa) {
        return "States: " + nfa.getStates() + "\nAlphabet: " + nfa.getAlphabet() + "\nStart: " + nfa.getStart() + "\nFinals: " + nfa.getFinals();
    }

    private String describeDFA(DFA dfa) {
        return "States: " + dfa.getStates() + "\nAlphabet: " + dfa.getAlphabet() + "\nStart: " + dfa.getStart() + "\nFinals: " + dfa.getFinals();
    }

    private String getDocumentation() {
        return "Documentation:\nThis tool converts NFA to DFA using subset construction, minimizes DFA, visualizes graphs, tests strings, and handles regex to NFA.\nUse File to load/save, Convert for transformations, View for graphs, Test for acceptance.";
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::new);
    }
}

// Note: Automaton interface in Visualize needs to be implemented by NFA/DFA.
// Add implements Automaton to NFA and DFA.
// For DFA to NFA: trivial, DFA is NFA without nondet.
// For save/load: use PrintWriter/Scanner for text.
// For graphs: add JComponent to tabbedPane when viewed.
// For multiple test: dialog with list.
// Generate test: random strings.
// Add state/trans: dialogs with fields.
// Save graph: use Robot or external, but placeholder.
// This is a runnable skeleton; extend for full features.
// Alignment: use layout managers in full impl.