import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class Main extends JFrame {
    private NFA nfa;
    private DFA dfa;
    private DFA minimizedDfa;
    
    // GUI Components
    private JTabbedPane tabbedPane;
    private JTextArea nfaTextArea, dfaTextArea, minimizedTextArea;
    private JLabel nfaImageLabel, dfaImageLabel, minimizedImageLabel;
    private JTextField regexField, testStringField;
    private JTextArea historyArea;
    private JLabel statusLabel;
    
    // Visualizer
    private AutomataVisualizer visualizer = new AutomataVisualizer();
    
    // History - Use java.util.List explicitly
    private java.util.List<String> testHistory = new ArrayList<>();
    
    public Main() {
        setTitle("Automata Theory Project - NFA to DFA Converter");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        
        initComponents();
        setupMenuBar();
        setupEventListeners();
    }
    
    private void initComponents() {
        // Main container
        Container container = getContentPane();
        container.setLayout(new BorderLayout(5, 5));
        
        // Top control panel
        JPanel topPanel = new JPanel(new BorderLayout());
        
        // Regex input panel
        JPanel regexPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        regexPanel.setBorder(BorderFactory.createTitledBorder("Regular Expression Input"));
        
        JLabel regexLabel = new JLabel("Enter Regex:");
        regexField = new JTextField(30);
        JButton regexSubmitBtn = new JButton("Convert to NFA");
        JButton regexCancelBtn = new JButton("Clear");
        JButton loadImageBtn = new JButton("Load Image");
        
        regexPanel.add(regexLabel);
        regexPanel.add(regexField);
        regexPanel.add(regexSubmitBtn);
        regexPanel.add(regexCancelBtn);
        regexPanel.add(loadImageBtn);
        
        // Status label
        statusLabel = new JLabel("Ready");
        statusLabel.setForeground(Color.BLUE);
        regexPanel.add(statusLabel);
        
        topPanel.add(regexPanel, BorderLayout.NORTH);
        
        // Quick action panel
        JPanel quickPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        quickPanel.setBorder(BorderFactory.createTitledBorder("Quick Actions"));
        
        JButton manualNfaBtn = new JButton("Manual NFA Input");
        JButton manualDfaBtn = new JButton("Manual DFA Input");
        JButton loadJsonBtn = new JButton("Load JSON");
        JButton saveJsonBtn = new JButton("Save JSON");
        JButton convertBtn = new JButton("NFA → DFA");
        JButton minimizeBtn = new JButton("Minimize DFA");
        
        quickPanel.add(manualNfaBtn);
        quickPanel.add(manualDfaBtn);
        quickPanel.add(loadJsonBtn);
        quickPanel.add(saveJsonBtn);
        quickPanel.add(convertBtn);
        quickPanel.add(minimizeBtn);
        
        topPanel.add(quickPanel, BorderLayout.CENTER);
        
        // Test panel
        JPanel testPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 5));
        testPanel.setBorder(BorderFactory.createTitledBorder("Test Strings"));
        
        JLabel testLabel = new JLabel("Test String:");
        testStringField = new JTextField(20);
        JButton testBtn = new JButton("Test");
        JButton testMultipleBtn = new JButton("Test Multiple");
        JButton genTestBtn = new JButton("Generate Tests");
        
        testPanel.add(testLabel);
        testPanel.add(testStringField);
        testPanel.add(testBtn);
        testPanel.add(testMultipleBtn);
        testPanel.add(genTestBtn);
        
        topPanel.add(testPanel, BorderLayout.SOUTH);
        
        container.add(topPanel, BorderLayout.NORTH);
        
        // Center tabbed pane
        tabbedPane = new JTabbedPane();
        tabbedPane.setTabPlacement(JTabbedPane.TOP);
        
        // NFA Tab
        JPanel nfaTab = createTab("NFA");
        nfaTextArea = new JTextArea();
        nfaImageLabel = new JLabel();
        setupTabPanel(nfaTab, nfaTextArea, nfaImageLabel);
        tabbedPane.addTab("NFA", nfaTab);
        
        // DFA Tab
        JPanel dfaTab = createTab("DFA");
        dfaTextArea = new JTextArea();
        dfaImageLabel = new JLabel();
        setupTabPanel(dfaTab, dfaTextArea, dfaImageLabel);
        tabbedPane.addTab("DFA", dfaTab);
        
        // Minimized DFA Tab
        JPanel minimizedTab = createTab("Minimized DFA");
        minimizedTextArea = new JTextArea();
        minimizedImageLabel = new JLabel();
        setupTabPanel(minimizedTab, minimizedTextArea, minimizedImageLabel);
        tabbedPane.addTab("Minimized DFA", minimizedTab);
        
        container.add(tabbedPane, BorderLayout.CENTER);
        
        // Bottom history panel
        JPanel historyPanel = new JPanel(new BorderLayout());
        historyPanel.setBorder(BorderFactory.createTitledBorder("Test History"));
        historyPanel.setPreferredSize(new Dimension(300, 150));
        
        JPanel historyButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton clearHistoryBtn = new JButton("Clear History");
        JButton saveHistoryBtn = new JButton("Save History");
        historyButtons.add(clearHistoryBtn);
        historyButtons.add(saveHistoryBtn);
        
        historyArea = new JTextArea(6, 50);
        historyArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        JScrollPane historyScroll = new JScrollPane(historyArea);
        
        historyPanel.add(historyButtons, BorderLayout.NORTH);
        historyPanel.add(historyScroll, BorderLayout.CENTER);
        
        container.add(historyPanel, BorderLayout.SOUTH);
        
        // Event listeners for quick buttons
        regexSubmitBtn.addActionListener(e -> convertRegexToNFA());
        regexCancelBtn.addActionListener(e -> regexField.setText(""));
        loadImageBtn.addActionListener(e -> loadImage());
        manualNfaBtn.addActionListener(e -> showManualInputDialog("NFA"));
        manualDfaBtn.addActionListener(e -> showManualInputDialog("DFA"));
        loadJsonBtn.addActionListener(e -> loadJSON());
        saveJsonBtn.addActionListener(e -> saveJSON());
        convertBtn.addActionListener(e -> convertNFAToDFA());
        minimizeBtn.addActionListener(e -> minimizeDFA());
        testBtn.addActionListener(e -> testString());
        testMultipleBtn.addActionListener(e -> showMultipleTestDialog());
        genTestBtn.addActionListener(e -> generateTestCases());
        clearHistoryBtn.addActionListener(e -> clearHistory());
        saveHistoryBtn.addActionListener(e -> saveHistory());
    }
    
    private JPanel createTab(String title) {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        return panel;
    }
    
    private void setupTabPanel(JPanel tab, JTextArea textArea, JLabel imageLabel) {
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.4);
        splitPane.setDividerLocation(400);
        
        // Text panel on left
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        textArea.setEditable(false);
        JScrollPane textScroll = new JScrollPane(textArea);
        textScroll.setBorder(BorderFactory.createTitledBorder("Details"));
        
        // Image panel on right
        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imageLabel.setVerticalAlignment(SwingConstants.CENTER);
        imageLabel.setBorder(BorderFactory.createTitledBorder("Visualization"));
        JScrollPane imageScroll = new JScrollPane(imageLabel);
        
        splitPane.setLeftComponent(textScroll);
        splitPane.setRightComponent(imageScroll);
        
        tab.add(splitPane, BorderLayout.CENTER);
    }
    
    private void setupMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        
        // File Menu
        JMenu fileMenu = new JMenu("File");
        JMenuItem newNfaItem = new JMenuItem("New NFA Input");
        JMenuItem newDfaItem = new JMenuItem("New DFA Input");
        JMenuItem loadJsonItem = new JMenuItem("Load JSON");
        JMenuItem saveJsonItem = new JMenuItem("Save JSON");
        JMenuItem saveGraphItem = new JMenuItem("Save Graph");
        JMenuItem exitItem = new JMenuItem("Exit");
        
        fileMenu.add(newNfaItem);
        fileMenu.add(newDfaItem);
        fileMenu.addSeparator();
        fileMenu.add(loadJsonItem);
        fileMenu.add(saveJsonItem);
        fileMenu.add(saveGraphItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);
        
        // Edit Menu
        JMenu editMenu = new JMenu("Edit");
        JMenuItem addStateItem = new JMenuItem("Add State");
        JMenuItem addTransitionItem = new JMenuItem("Add Transition");
        JMenuItem clearAllItem = new JMenuItem("Clear All");
        
        editMenu.add(addStateItem);
        editMenu.add(addTransitionItem);
        editMenu.addSeparator();
        editMenu.add(clearAllItem);
        
        // Convert Menu
        JMenu convertMenu = new JMenu("Convert");
        JMenuItem nfaToDfaItem = new JMenuItem("NFA to DFA");
        JMenuItem dfaToNfaItem = new JMenuItem("DFA to NFA");
        JMenuItem minimizeDfaItem = new JMenuItem("Minimize DFA");
        
        convertMenu.add(nfaToDfaItem);
        convertMenu.add(dfaToNfaItem);
        convertMenu.add(minimizeDfaItem);
        
        // View Menu
        JMenu viewMenu = new JMenu("View");
        JMenuItem viewNfaItem = new JMenuItem("NFA Graph");
        JMenuItem viewDfaItem = new JMenuItem("DFA Graph");
        JMenuItem viewMinimizedItem = new JMenuItem("Minimized DFA Graph");
        JMenuItem viewDetailsItem = new JMenuItem("View Details");
        
        viewMenu.add(viewNfaItem);
        viewMenu.add(viewDfaItem);
        viewMenu.add(viewMinimizedItem);
        viewMenu.addSeparator();
        viewMenu.add(viewDetailsItem);
        
        // Test Menu
        JMenu testMenu = new JMenu("Test");
        JMenuItem testStringItem = new JMenuItem("Test String");
        JMenuItem testMultipleItem = new JMenuItem("Test Multiple Strings");
        JMenuItem generateTestsItem = new JMenuItem("Generate Test Cases");
        
        testMenu.add(testStringItem);
        testMenu.add(testMultipleItem);
        testMenu.add(generateTestsItem);
        
        // Help Menu
        JMenu helpMenu = new JMenu("Help");
        JMenuItem aboutItem = new JMenuItem("About");
        JMenuItem docsItem = new JMenuItem("Documentation");
        
        helpMenu.add(aboutItem);
        helpMenu.add(docsItem);
        
        menuBar.add(fileMenu);
        menuBar.add(editMenu);
        menuBar.add(convertMenu);
        menuBar.add(viewMenu);
        menuBar.add(testMenu);
        menuBar.add(helpMenu);
        
        setJMenuBar(menuBar);
        
        // Menu Actions
        newNfaItem.addActionListener(e -> showManualInputDialog("NFA"));
        newDfaItem.addActionListener(e -> showManualInputDialog("DFA"));
        loadJsonItem.addActionListener(e -> loadJSON());
        saveJsonItem.addActionListener(e -> saveJSON());
        saveGraphItem.addActionListener(e -> saveGraph());
        exitItem.addActionListener(e -> exitApp());
        
        addStateItem.addActionListener(e -> addStateDialog());
        addTransitionItem.addActionListener(e -> addTransitionDialog());
        clearAllItem.addActionListener(e -> clearAll());
        
        nfaToDfaItem.addActionListener(e -> convertNFAToDFA());
        dfaToNfaItem.addActionListener(e -> convertDFAToNFA());
        minimizeDfaItem.addActionListener(e -> minimizeDFA());
        
        viewNfaItem.addActionListener(e -> tabbedPane.setSelectedIndex(0));
        viewDfaItem.addActionListener(e -> tabbedPane.setSelectedIndex(1));
        viewMinimizedItem.addActionListener(e -> tabbedPane.setSelectedIndex(2));
        viewDetailsItem.addActionListener(e -> showDetails());
        
        testStringItem.addActionListener(e -> testString());
        testMultipleItem.addActionListener(e -> showMultipleTestDialog());
        generateTestsItem.addActionListener(e -> generateTestCases());
        
        aboutItem.addActionListener(e -> showAbout());
        docsItem.addActionListener(e -> showDocumentation());
    }
    
    private void setupEventListeners() {
        // Additional event listeners if needed
    }
    
    // Core functionality methods
    
    private void convertRegexToNFA() {
        String regex = regexField.getText().trim();
        if (regex.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a regular expression", 
                "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        try {
            RegexToNFA converter = new RegexToNFA();
            nfa = converter.convert(regex);
            displayAutomaton("NFA", nfa, nfaTextArea, nfaImageLabel);
            statusLabel.setText("NFA created from regex");
            statusLabel.setForeground(Color.GREEN);
        } catch (Exception e) {
            statusLabel.setText("Error: " + e.getMessage());
            statusLabel.setForeground(Color.RED);
            JOptionPane.showMessageDialog(this, 
                "Error converting regex: " + e.getMessage(),
                "Conversion Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void convertNFAToDFA() {
        if (nfa == null) {
            JOptionPane.showMessageDialog(this, "No NFA available for conversion", 
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        try {
            NFAToDFAConverter converter = new NFAToDFAConverter();
            dfa = converter.convert(nfa);
            displayAutomaton("DFA", dfa, dfaTextArea, dfaImageLabel);
            statusLabel.setText("DFA created from NFA");
            statusLabel.setForeground(Color.GREEN);
        } catch (Exception e) {
            statusLabel.setText("Error: " + e.getMessage());
            statusLabel.setForeground(Color.RED);
            JOptionPane.showMessageDialog(this, 
                "Error converting NFA to DFA: " + e.getMessage(),
                "Conversion Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void minimizeDFA() {
        if (dfa == null) {
            JOptionPane.showMessageDialog(this, "No DFA available for minimization", 
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        try {
            DFAMinimizer minimizer = new DFAMinimizer();
            minimizedDfa = minimizer.minimize(dfa);
            displayAutomaton("Minimized DFA", minimizedDfa, minimizedTextArea, minimizedImageLabel);
            statusLabel.setText("DFA minimized successfully");
            statusLabel.setForeground(Color.GREEN);
        } catch (Exception e) {
            statusLabel.setText("Error: " + e.getMessage());
            statusLabel.setForeground(Color.RED);
            JOptionPane.showMessageDialog(this, 
                "Error minimizing DFA: " + e.getMessage(),
                "Minimization Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void displayAutomaton(String type, Object automaton, JTextArea textArea, JLabel imageLabel) {
        StringBuilder details = new StringBuilder();
        details.append("=== ").append(type).append(" Details ===\n\n");
        
        if (automaton instanceof NFA) {
            NFA n = (NFA) automaton;
            details.append("States: ").append(n.getStates()).append("\n");
            details.append("Alphabet: ").append(n.getAlphabet()).append("\n");
            details.append("Start State: ").append(n.getStartState()).append("\n");
            details.append("Final States: ").append(n.getFinalStates()).append("\n\n");
            details.append("Transitions:\n");
            for (Map.Entry<String, Map<String, Set<String>>> entry : n.getTransitions().entrySet()) {
                for (Map.Entry<String, Set<String>> trans : entry.getValue().entrySet()) {
                    details.append(entry.getKey()).append(" --")
                           .append(trans.getKey()).append("--> ")
                           .append(trans.getValue()).append("\n");
                }
            }
        } else if (automaton instanceof DFA) {
            DFA d = (DFA) automaton;
            details.append("States: ").append(d.getStates()).append("\n");
            details.append("Alphabet: ").append(d.getAlphabet()).append("\n");
            details.append("Start State: ").append(d.getStartState()).append("\n");
            details.append("Final States: ").append(d.getFinalStates()).append("\n\n");
            details.append("Transitions:\n");
            for (Map.Entry<String, Map<String, String>> entry : d.getTransitions().entrySet()) {
                for (Map.Entry<String, String> trans : entry.getValue().entrySet()) {
                    details.append(entry.getKey()).append(" --")
                           .append(trans.getKey()).append("--> ")
                           .append(trans.getValue()).append("\n");
                }
            }
        }
        
        textArea.setText(details.toString());
        
        // Display visualization
        ImageIcon image = visualizer.drawAutomaton(automaton, type, 600, 400);
        imageLabel.setIcon(image);
        imageLabel.revalidate();
        imageLabel.repaint();
    }
    
    private void testString() {
        int tabIndex = tabbedPane.getSelectedIndex();
        Object automaton = null;
        String type = "";
        
        switch (tabIndex) {
            case 0:
                automaton = nfa;
                type = "NFA";
                break;
            case 1:
                automaton = dfa;
                type = "DFA";
                break;
            case 2:
                automaton = minimizedDfa;
                type = "Minimized DFA";
                break;
        }
        
        if (automaton == null) {
            JOptionPane.showMessageDialog(this, "No automaton available for testing", 
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        String testString = testStringField.getText().trim();
        TestResult result;
        
        if (automaton instanceof NFA) {
            result = ((NFA) automaton).testString(testString);
        } else {
            result = ((DFA) automaton).testString(testString);
        }
        
        String status = result.isAccepted() ? "ACCEPTED" : "REJECTED";
        
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
        String timestamp = sdf.format(new Date());
        String logEntry = String.format("[%s] %s: '%s' -> %s\nPath: %s\n%s\n",
            timestamp, type, testString, status, result.getMessage(), "-".repeat(50));
        
        historyArea.append(logEntry);
        testHistory.add(logEntry);
        
        JOptionPane.showMessageDialog(this,
            String.format("Test Result:\nString: '%s'\nResult: %s\n\nPath:\n%s",
                testString, status, result.getMessage()),
            "Test Result", result.isAccepted() ? 
                JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
    }
    
    // Dialog methods
    
    private void showManualInputDialog(String type) {
        ManualInputDialog dialog = new ManualInputDialog(this, type);
        dialog.setVisible(true);
    }
    
    private void showMultipleTestDialog() {
        if (nfa == null && dfa == null && minimizedDfa == null) {
            JOptionPane.showMessageDialog(this, "No automaton available for testing", 
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        MultipleTestDialog dialog = new MultipleTestDialog(this, 
            nfa != null ? nfa : (dfa != null ? dfa : minimizedDfa));
        dialog.setVisible(true);
    }
    
    private void addStateDialog() {
        String state = JOptionPane.showInputDialog(this, "Enter state name:", 
            "Add State", JOptionPane.QUESTION_MESSAGE);
        
        if (state != null && !state.trim().isEmpty()) {
            // Implementation for adding state
            JOptionPane.showMessageDialog(this, 
                "State '" + state + "' would be added", 
                "Add State", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    private void addTransitionDialog() {
        JDialog dialog = new JDialog(this, "Add Transition", true);
        dialog.setLayout(new GridLayout(4, 2, 10, 10));
        dialog.setSize(400, 200);
        
        dialog.add(new JLabel("From State:"));
        JTextField fromField = new JTextField();
        dialog.add(fromField);
        
        dialog.add(new JLabel("Symbol:"));
        JTextField symbolField = new JTextField();
        dialog.add(symbolField);
        
        dialog.add(new JLabel("To State(s):"));
        JTextField toField = new JTextField();
        dialog.add(toField);
        
        JButton addBtn = new JButton("Add");
        JButton cancelBtn = new JButton("Cancel");
        
        JPanel buttonPanel = new JPanel(new FlowLayout());
        buttonPanel.add(addBtn);
        buttonPanel.add(cancelBtn);
        
        dialog.add(new JLabel()); // placeholder
        dialog.add(buttonPanel);
        
        addBtn.addActionListener(e -> {
            // Implementation for adding transition
            dialog.dispose();
        });
        
        cancelBtn.addActionListener(e -> dialog.dispose());
        
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }
    
    private void showDetails() {
        int tabIndex = tabbedPane.getSelectedIndex();
        Object automaton = null;
        String type = "";
        
        switch (tabIndex) {
            case 0:
                automaton = nfa;
                type = "NFA";
                break;
            case 1:
                automaton = dfa;
                type = "DFA";
                break;
            case 2:
                automaton = minimizedDfa;
                type = "Minimized DFA";
                break;
        }
        
        if (automaton == null) {
            JOptionPane.showMessageDialog(this, "No automaton available", 
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        String details;
        if (automaton instanceof NFA) {
            NFA n = (NFA) automaton;
            details = String.format(
                "NFA Details:\n" +
                "============\n" +
                "States: %d\n" +
                "Alphabet Size: %d\n" +
                "Start State: %s\n" +
                "Final States: %d\n" +
                "Transitions: %d",
                n.getStates().size(), n.getAlphabet().size(),
                n.getStartState(), n.getFinalStates().size(),
                countTransitions(n.getTransitions()));
        } else {
            DFA d = (DFA) automaton;
            details = String.format(
                "DFA Details:\n" +
                "============\n" +
                "States: %d\n" +
                "Alphabet Size: %d\n" +
                "Start State: %s\n" +
                "Final States: %d\n" +
                "Transitions: %d",
                d.getStates().size(), d.getAlphabet().size(),
                d.getStartState(), d.getFinalStates().size(),
                countTransitions(d.getTransitions()));
        }
        
        JOptionPane.showMessageDialog(this, details, type + " Details", 
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    private int countTransitions(Map<String, ?> transitions) {
        int count = 0;
        for (Map.Entry<String, ?> entry : transitions.entrySet()) {
            if (entry.getValue() instanceof Map) {
                count += ((Map<?, ?>) entry.getValue()).size();
            }
        }
        return count;
    }
    
    // File operations
    
    private void loadJSON() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "JSON files", "json"));
        
        int result = fileChooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try {
                // Implementation for loading JSON
                JOptionPane.showMessageDialog(this, 
                    "Would load from: " + file.getPath(),
                    "Load JSON", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, 
                    "Error loading JSON: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void saveJSON() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "JSON files", "json"));
        
        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try {
                // Implementation for saving JSON
                JOptionPane.showMessageDialog(this, 
                    "Would save to: " + file.getPath(),
                    "Save JSON", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, 
                    "Error saving JSON: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void saveGraph() {
        int tabIndex = tabbedPane.getSelectedIndex();
        String type = "";
        
        switch (tabIndex) {
            case 0: type = "NFA"; break;
            case 1: type = "DFA"; break;
            case 2: type = "Minimized_DFA"; break;
        }
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File(type + "_graph.png"));
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "PNG files", "png"));
        
        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            // Implementation for saving graph
            JOptionPane.showMessageDialog(this, 
                "Graph would be saved as: " + fileChooser.getSelectedFile().getName(),
                "Save Graph", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    private void loadImage() {
        JOptionPane.showMessageDialog(this, 
            "Image loading functionality would be implemented here",
            "Load Image", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void generateTestCases() {
        Set<String> alphabet = new HashSet<>();
        
        if (nfa != null) {
            alphabet = nfa.getAlphabet();
        } else if (dfa != null) {
            alphabet = dfa.getAlphabet();
        } else if (minimizedDfa != null) {
            alphabet = minimizedDfa.getAlphabet();
        } else {
            JOptionPane.showMessageDialog(this, 
                "No automaton available for generating test cases",
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // Remove epsilon
        alphabet.remove("ε");
        
        if (alphabet.isEmpty()) {
            JOptionPane.showMessageDialog(this, 
                "No valid alphabet symbols found",
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        java.util.List<String> testCases = new ArrayList<>();
        testCases.add(""); // Empty string
        
        // Single symbols
        for (String symbol : alphabet) {
            testCases.add(symbol);
        }
        
        // Pairs
        for (String a : alphabet) {
            for (String b : alphabet) {
                testCases.add(a + b);
            }
        }
        
        // Random longer strings
        Random random = new Random();
        for (int i = 0; i < 5; i++) {
            int length = random.nextInt(5) + 3;
            StringBuilder sb = new StringBuilder();
            java.util.List<String> alphaList = new ArrayList<>(alphabet);
            for (int j = 0; j < length; j++) {
                sb.append(alphaList.get(random.nextInt(alphaList.size())));
            }
            testCases.add(sb.toString());
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("Generated Test Cases:\n");
        sb.append("====================\n");
        for (int i = 0; i < testCases.size(); i++) {
            sb.append(i + 1).append(". \"").append(testCases.get(i)).append("\"\n");
        }
        
        JTextArea textArea = new JTextArea(sb.toString(), 20, 40);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(textArea);
        
        JOptionPane.showMessageDialog(this, scrollPane, 
            "Generated Test Cases", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void clearAll() {
        int result = JOptionPane.showConfirmDialog(this,
            "Clear all automata and history? This cannot be undone.",
            "Confirm Clear", JOptionPane.YES_NO_OPTION);
        
        if (result == JOptionPane.YES_OPTION) {
            nfa = null;
            dfa = null;
            minimizedDfa = null;
            
            nfaTextArea.setText("");
            dfaTextArea.setText("");
            minimizedTextArea.setText("");
            
            nfaImageLabel.setIcon(null);
            dfaImageLabel.setIcon(null);
            minimizedImageLabel.setIcon(null);
            
            historyArea.setText("");
            testHistory.clear();
            
            regexField.setText("");
            testStringField.setText("");
            
            statusLabel.setText("All cleared");
            statusLabel.setForeground(Color.BLUE);
        }
    }
    
    private void clearHistory() {
        historyArea.setText("");
        testHistory.clear();
    }
    
    private void saveHistory() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setSelectedFile(new File("automata_history.txt"));
        fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Text files", "txt"));
        
        int result = fileChooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            try (PrintWriter writer = new PrintWriter(fileChooser.getSelectedFile())) {
                for (String entry : testHistory) {
                    writer.print(entry);
                }
                JOptionPane.showMessageDialog(this, 
                    "History saved successfully",
                    "Save History", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, 
                    "Error saving history: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    private void convertDFAToNFA() {
        if (dfa == null) {
            JOptionPane.showMessageDialog(this, "No DFA available for conversion", 
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        // DFA is already a special case of NFA
        nfa = convertDFAToNFAInternal(dfa);
        displayAutomaton("NFA", nfa, nfaTextArea, nfaImageLabel);
        statusLabel.setText("DFA converted to NFA");
        statusLabel.setForeground(Color.GREEN);
    }
    
    private NFA convertDFAToNFAInternal(DFA dfa) {
        Map<String, Map<String, Set<String>>> nfaTransitions = new HashMap<>();
        
        for (Map.Entry<String, Map<String, String>> entry : dfa.getTransitions().entrySet()) {
            Map<String, Set<String>> transMap = new HashMap<>();
            for (Map.Entry<String, String> trans : entry.getValue().entrySet()) {
                Set<String> targets = new HashSet<>();
                targets.add(trans.getValue());
                transMap.put(trans.getKey(), targets);
            }
            nfaTransitions.put(entry.getKey(), transMap);
        }
        
        return new NFA(dfa.getStates(), dfa.getAlphabet(), nfaTransitions,
                      dfa.getStartState(), dfa.getFinalStates());
    }
    
    private void showAbout() {
        String aboutText = 
            "Automata Theory Project\n" +
            "Version 1.0\n\n" +
            "A comprehensive tool for:\n" +
            "• Converting NFA to DFA\n" +
            "• Minimizing DFA\n" +
            "• Testing strings against automata\n" +
            "• Visualizing automata\n\n" +
            "Developed for educational purposes\n" +
            "© 2024 Computer Science Department";
        
        JOptionPane.showMessageDialog(this, aboutText, 
            "About", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void showDocumentation() {
        JDialog dialog = new JDialog(this, "Documentation", true);
        dialog.setSize(800, 600);
        dialog.setLocationRelativeTo(this);
        
        JTextArea textArea = new JTextArea();
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        textArea.setEditable(false);
        
        String docs = 
            "AUTOMATA THEORY PROJECT - DOCUMENTATION\n" +
            "========================================\n\n" +
            "1. OVERVIEW\n" +
            "   This tool converts Non-Deterministic Finite Automata (NFA) to\n" +
            "   Deterministic Finite Automata (DFA) and minimizes the resulting DFA.\n\n" +
            "2. FEATURES\n" +
            "   • NFA to DFA conversion using subset construction\n" +
            "   • DFA minimization using Hopcroft's algorithm\n" +
            "   • Graphical visualization of automata\n" +
            "   • String testing against automata\n" +
            "   • Support for epsilon transitions\n\n" +
            "3. HOW TO USE\n" +
            "   a. Input Methods:\n" +
            "      - Enter regular expression\n" +
            "      - Manual NFA/DFA input\n" +
            "      - Load from JSON file\n\n" +
            "   b. Conversion:\n" +
            "      - Click 'Convert to NFA' for regex\n" +
            "      - Click 'NFA → DFA' for conversion\n" +
            "      - Click 'Minimize DFA' for optimization\n\n" +
            "   c. Testing:\n" +
            "      - Enter test string in test field\n" +
            "      - Click 'Test' to check acceptance\n" +
            "      - View results in history panel\n\n" +
            "4. COLOR CODING\n" +
            "   • Start State: Green circle\n" +
            "   • Final States: Double blue circle\n" +
            "   • Normal States: White circle\n" +
            "   • Trap States: Red circle (if implemented)\n\n" +
            "5. FILE FORMAT\n" +
            "   JSON format for saving/loading automata:\n" +
            "   {\n" +
            "     \"states\": [\"q0\", \"q1\", ...],\n" +
            "     \"alphabet\": [\"a\", \"b\", ...],\n" +
            "     \"transitions\": {...},\n" +
            "     \"start_state\": \"q0\",\n" +
            "     \"final_states\": [\"q2\", ...]\n" +
            "   }";
        
        textArea.setText(docs);
        JScrollPane scrollPane = new JScrollPane(textArea);
        dialog.add(scrollPane);
        
        JButton closeBtn = new JButton("Close");
        closeBtn.addActionListener(e -> dialog.dispose());
        
        JPanel buttonPanel = new JPanel();
        buttonPanel.add(closeBtn);
        
        dialog.add(buttonPanel, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }
    
    private void exitApp() {
        int result = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to exit?",
            "Exit", JOptionPane.YES_NO_OPTION);
        
        if (result == JOptionPane.YES_OPTION) {
            System.exit(0);
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Set system look and feel
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                
                // Create and display the form
                Main app = new Main();
                app.setVisible(true);
                
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null,
                    "Error starting application: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
    
    // Inner classes for dialogs
    
    class ManualInputDialog extends JDialog {
        private String type;
        
        public ManualInputDialog(Frame parent, String type) {
            super(parent, "Manual " + type + " Input", true);
            this.type = type;
            initComponents();
        }
        
        private void initComponents() {
            setLayout(new BorderLayout());
            setSize(600, 500);
            setLocationRelativeTo(getParent());
            
            JPanel mainPanel = new JPanel(new GridLayout(5, 2, 10, 10));
            mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            
            mainPanel.add(new JLabel("States (comma separated):"));
            JTextField statesField = new JTextField();
            mainPanel.add(statesField);
            
            mainPanel.add(new JLabel("Alphabet (comma separated):"));
            JTextField alphabetField = new JTextField();
            mainPanel.add(alphabetField);
            
            mainPanel.add(new JLabel("Start State:"));
            JTextField startField = new JTextField();
            mainPanel.add(startField);
            
            mainPanel.add(new JLabel("Final States (comma separated):"));
            JTextField finalField = new JTextField();
            mainPanel.add(finalField);
            
            mainPanel.add(new JLabel("Transitions (one per line):"));
            JTextArea transitionsArea = new JTextArea(10, 40);
            JScrollPane scrollPane = new JScrollPane(transitionsArea);
            mainPanel.add(scrollPane);
            
            add(mainPanel, BorderLayout.CENTER);
            
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton createBtn = new JButton("Create");
            JButton cancelBtn = new JButton("Cancel");
            
            createBtn.addActionListener(e -> createAutomaton(statesField, alphabetField, 
                startField, finalField, transitionsArea));
            cancelBtn.addActionListener(e -> dispose());
            
            buttonPanel.add(createBtn);
            buttonPanel.add(cancelBtn);
            
            add(buttonPanel, BorderLayout.SOUTH);
        }
        
        private void createAutomaton(JTextField statesField, JTextField alphabetField,
                                   JTextField startField, JTextField finalField,
                                   JTextArea transitionsArea) {
            // Implementation for creating automaton from manual input
            dispose();
        }
    }
    
    class MultipleTestDialog extends JDialog {
        private Object automaton;
        
        public MultipleTestDialog(Frame parent, Object automaton) {
            super(parent, "Test Multiple Strings", true);
            this.automaton = automaton;
            initComponents();
        }
        
        private void initComponents() {
            setLayout(new BorderLayout());
            setSize(700, 500);
            setLocationRelativeTo(getParent());
            
            JTextArea inputArea = new JTextArea(10, 50);
            inputArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
            JScrollPane inputScroll = new JScrollPane(inputArea);
            
            JTextArea resultArea = new JTextArea(15, 50);
            resultArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
            resultArea.setEditable(false);
            JScrollPane resultScroll = new JScrollPane(resultArea);
            
            JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, 
                inputScroll, resultScroll);
            splitPane.setResizeWeight(0.5);
            
            JButton testBtn = new JButton("Test All");
            testBtn.addActionListener(e -> testAllStrings(inputArea, resultArea));
            
            add(splitPane, BorderLayout.CENTER);
            add(testBtn, BorderLayout.SOUTH);
        }
        
        private void testAllStrings(JTextArea inputArea, JTextArea resultArea) {
            String input = inputArea.getText();
            String[] strings = input.split("\n");
            
            StringBuilder results = new StringBuilder();
            int accepted = 0;
            int rejected = 0;
            
            for (String str : strings) {
                str = str.trim();
                if (str.isEmpty()) continue;
                
                TestResult result;
                if (automaton instanceof NFA) {
                    result = ((NFA) automaton).testString(str);
                } else {
                    result = ((DFA) automaton).testString(str);
                }
                
                results.append(str).append(" -> ")
                       .append(result.isAccepted() ? "ACCEPTED" : "REJECTED")
                       .append("\n");
                
                if (result.isAccepted()) accepted++;
                else rejected++;
            }
            
            results.append("\n").append("=".repeat(40)).append("\n");
            results.append("SUMMARY:\n");
            results.append("Total: ").append(strings.length).append("\n");
            results.append("Accepted: ").append(accepted).append("\n");
            results.append("Rejected: ").append(rejected).append("\n");
            
            resultArea.setText(results.toString());
        }
    }
}