import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.*;
import java.io.*;
import java.util.*;
import java.text.SimpleDateFormat;

public class AutomataApp extends JFrame {
    private NFA nfa;
    private DFA dfa;
    private DFA minDfa;
    private NFA originalNfa;
    
    private JTabbedPane tabbedPane;
    private JTextArea nfaTextArea;
    private JTextArea dfaTextArea;
    private JTextArea minDfaTextArea;
    private JLabel nfaImageLabel;
    private JLabel dfaImageLabel;
    private JLabel minDfaImageLabel;
    private JTextField regexTextField;
    private JTextField testTextField;
    private JTextArea historyTextArea;
    private JLabel statusLabel;
    
    private List<String> testHistory = new ArrayList<>();
    
    public AutomataApp() {
        setTitle("Compiler Project Group-1");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 750);
        setLocationRelativeTo(null);
        
        initComponents();
        setupMenuBar();
    }
    
    private void initComponents() {
        // Main container
        Container container = getContentPane();
        container.setLayout(new BorderLayout());
        
        // Control panel at top
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        controlPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        
        // Regex input group
        JPanel regexPanel = createLabeledPanel("Regex Input");
        regexTextField = new JTextField(25);
        regexPanel.add(regexTextField);
        
        JPanel regexButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 2, 2));
        JButton submitBtn = new JButton("Submit");
        JButton cancelBtn = new JButton("Cancel");
        regexButtonPanel.add(submitBtn);
        regexButtonPanel.add(cancelBtn);
        regexPanel.add(regexButtonPanel);
        
        JButton loadImageBtn = new JButton("Load Image");
        regexPanel.add(loadImageBtn);
        
        statusLabel = new JLabel("", SwingConstants.CENTER);
        statusLabel.setForeground(Color.BLUE);
        regexPanel.add(statusLabel);
        
        // File operations group
        JPanel filePanel = createLabeledPanel("File Operations");
        JButton loadJsonBtn = new JButton("Load JSON");
        JButton saveJsonBtn = new JButton("Save JSON");
        filePanel.add(loadJsonBtn);
        filePanel.add(saveJsonBtn);
        
        // Convert group
        JPanel convertPanel = createLabeledPanel("Convert");
        JButton manualInputBtn = new JButton("Manual Input");
        JButton nfaToDfaBtn = new JButton("NFA → DFA");
        JButton minimizeDfaBtn = new JButton("Minimize DFA");
        convertPanel.add(manualInputBtn);
        convertPanel.add(nfaToDfaBtn);
        convertPanel.add(minimizeDfaBtn);
        
        // Test string group
        JPanel testPanel = createLabeledPanel("Test String");
        testTextField = new JTextField(20);
        JButton testBtn = new JButton("TEST");
        JButton testMultipleBtn = new JButton("Test Multiple");
        testPanel.add(testTextField);
        testPanel.add(testBtn);
        testPanel.add(testMultipleBtn);
        
        // Add all control panels
        controlPanel.add(regexPanel);
        controlPanel.add(filePanel);
        controlPanel.add(convertPanel);
        controlPanel.add(testPanel);
        
        container.add(controlPanel, BorderLayout.NORTH);
        
        // Main content area - Tabbed pane
        tabbedPane = new JTabbedPane();
        
        // NFA Tab
        JPanel nfaTab = createAutomatonTab("NFA");
        nfaTextArea = new JTextArea();
        nfaImageLabel = new JLabel();
        setupTabComponents(nfaTab, nfaTextArea, nfaImageLabel);
        tabbedPane.addTab("NFA", nfaTab);
        
        // DFA Tab
        JPanel dfaTab = createAutomatonTab("DFA");
        dfaTextArea = new JTextArea();
        dfaImageLabel = new JLabel();
        setupTabComponents(dfaTab, dfaTextArea, dfaImageLabel);
        tabbedPane.addTab("DFA", dfaTab);
        
        // Minimized DFA Tab
        JPanel minDfaTab = createAutomatonTab("Minimized DFA");
        minDfaTextArea = new JTextArea();
        minDfaImageLabel = new JLabel();
        setupTabComponents(minDfaTab, minDfaTextArea, minDfaImageLabel);
        tabbedPane.addTab("Minimized DFA", minDfaTab);
        
        container.add(tabbedPane, BorderLayout.CENTER);
        
        // History panel at bottom
        JPanel historyPanel = new JPanel(new BorderLayout());
        historyPanel.setBorder(BorderFactory.createTitledBorder("Test History"));
        
        JPanel historyToolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton clearHistoryBtn = new JButton("Clear History");
        JButton saveLogBtn = new JButton("Save Log");
        historyToolbar.add(clearHistoryBtn);
        historyToolbar.add(saveLogBtn);
        historyPanel.add(historyToolbar, BorderLayout.NORTH);
        
        historyTextArea = new JTextArea(8, 60);
        historyTextArea.setFont(new Font("Consolas", Font.PLAIN, 9));
        JScrollPane historyScroll = new JScrollPane(historyTextArea);
        historyPanel.add(historyScroll, BorderLayout.CENTER);
        
        container.add(historyPanel, BorderLayout.SOUTH);
        
        // Event listeners
        submitBtn.addActionListener(e -> processRegex());
        cancelBtn.addActionListener(e -> regexTextField.setText(""));
        loadImageBtn.addActionListener(e -> loadImageFromFile());
        loadJsonBtn.addActionListener(e -> loadJson());
        saveJsonBtn.addActionListener(e -> saveCurrentJson());
        manualInputBtn.addActionListener(e -> showManualInputDialog());
        nfaToDfaBtn.addActionListener(e -> convertToDFA());
        minimizeDfaBtn.addActionListener(e -> minimizeDFA());
        testBtn.addActionListener(e -> runTest());
        testMultipleBtn.addActionListener(e -> showTestMultipleDialog());
        clearHistoryBtn.addActionListener(e -> clearHistory());
        saveLogBtn.addActionListener(e -> saveHistoryLog());
    }
    
    private JPanel createLabeledPanel(String title) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createTitledBorder(title));
        panel.setPreferredSize(new Dimension(200, 120));
        return panel;
    }
    
    private JPanel createAutomatonTab(String title) {
        return new JPanel(new BorderLayout());
    }
    
    private void setupTabComponents(JPanel tab, JTextArea textArea, JLabel imageLabel) {
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.3);
        
        // Text area on left
        textArea.setFont(new Font("Consolas", Font.PLAIN, 9));
        textArea.setEditable(false);
        JScrollPane textScroll = new JScrollPane(textArea);
        textScroll.setPreferredSize(new Dimension(300, 400));
        splitPane.setLeftComponent(textScroll);
        
        // Image label on right
        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
        imageLabel.setVerticalAlignment(SwingConstants.CENTER);
        JScrollPane imageScroll = new JScrollPane(imageLabel);
        splitPane.setRightComponent(imageScroll);
        
        tab.add(splitPane, BorderLayout.CENTER);
    }
    
    private void setupMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        
        // File menu
        JMenu fileMenu = new JMenu("File");
        JMenuItem newNfaItem = new JMenuItem("New NFA Input (Manual)");
        JMenuItem newDfaItem = new JMenuItem("New DFA Input");
        JMenuItem loadJsonItem = new JMenuItem("Load JSON");
        JMenuItem saveGraphItem = new JMenuItem("Save Graph");
        JMenuItem saveJsonItem = new JMenuItem("Save JSON");
        JMenuItem exitItem = new JMenuItem("Exit");
        
        fileMenu.add(newNfaItem);
        fileMenu.add(newDfaItem);
        fileMenu.addSeparator();
        fileMenu.add(loadJsonItem);
        fileMenu.add(saveGraphItem);
        fileMenu.add(saveJsonItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);
        
        // Edit menu
        JMenu editMenu = new JMenu("Edit");
        JMenuItem addStateItem = new JMenuItem("Add State");
        JMenuItem addTransitionItem = new JMenuItem("Add Transition");
        JMenuItem clearAllItem = new JMenuItem("Clear All");
        
        editMenu.add(addStateItem);
        editMenu.add(addTransitionItem);
        editMenu.addSeparator();
        editMenu.add(clearAllItem);
        
        // Convert menu
        JMenu convertMenu = new JMenu("Convert");
        JMenuItem nfaToDfaItem = new JMenuItem("NFA to DFA");
        JMenuItem dfaToNfaItem = new JMenuItem("DFA to NFA");
        JMenuItem minimizeDfaItem = new JMenuItem("Minimize DFA");
        
        convertMenu.add(nfaToDfaItem);
        convertMenu.add(dfaToNfaItem);
        convertMenu.add(minimizeDfaItem);
        
        // View menu
        JMenu viewMenu = new JMenu("View");
        JMenuItem viewNfaItem = new JMenuItem("NFA Graph");
        JMenuItem viewDfaItem = new JMenuItem("DFA Graph");
        JMenuItem viewMinDfaItem = new JMenuItem("Minimized DFA");
        JMenuItem viewDetailsItem = new JMenuItem("View Details");
        
        viewMenu.add(viewNfaItem);
        viewMenu.add(viewDfaItem);
        viewMenu.add(viewMinDfaItem);
        viewMenu.addSeparator();
        viewMenu.add(viewDetailsItem);
        
        // Test menu
        JMenu testMenu = new JMenu("Test");
        JMenuItem testStringItem = new JMenuItem("Test String");
        JMenuItem testMultipleItem = new JMenuItem("Test Multiple Strings");
        JMenuItem generateTestsItem = new JMenuItem("Generate Test Cases");
        
        testMenu.add(testStringItem);
        testMenu.add(testMultipleItem);
        testMenu.add(generateTestsItem);
        
        // Help menu
        JMenu helpMenu = new JMenu("Help");
        JMenuItem aboutItem = new JMenuItem("About");
        JMenuItem docsItem = new JMenuItem("Documentation");
        
        helpMenu.add(aboutItem);
        helpMenu.add(docsItem);
        
        // Add menus to menu bar
        menuBar.add(fileMenu);
        menuBar.add(editMenu);
        menuBar.add(convertMenu);
        menuBar.add(viewMenu);
        menuBar.add(testMenu);
        menuBar.add(helpMenu);
        
        setJMenuBar(menuBar);
        
        // Add action listeners for menu items
        newNfaItem.addActionListener(e -> showManualInputDialog());
        newDfaItem.addActionListener(e -> showManualInputDialog("DFA"));
        loadJsonItem.addActionListener(e -> loadJson());
        saveGraphItem.addActionListener(e -> saveCurrentGraph());
        saveJsonItem.addActionListener(e -> saveCurrentJson());
        exitItem.addActionListener(e -> exitApp());
        
        addStateItem.addActionListener(e -> addStateDialog());
        addTransitionItem.addActionListener(e -> addTransitionDialog());
        clearAllItem.addActionListener(e -> clearAll());
        
        nfaToDfaItem.addActionListener(e -> convertToDFA());
        dfaToNfaItem.addActionListener(e -> convertDfaToNfa());
        minimizeDfaItem.addActionListener(e -> minimizeDFA());
        
        viewNfaItem.addActionListener(e -> tabbedPane.setSelectedIndex(0));
        viewDfaItem.addActionListener(e -> tabbedPane.setSelectedIndex(1));
        viewMinDfaItem.addActionListener(e -> tabbedPane.setSelectedIndex(2));
        viewDetailsItem.addActionListener(e -> viewDetails());
        
        testStringItem.addActionListener(e -> runTest());
        testMultipleItem.addActionListener(e -> showTestMultipleDialog());
        generateTestsItem.addActionListener(e -> generateTestCases());
        
        aboutItem.addActionListener(e -> showAbout());
        docsItem.addActionListener(e -> showDocumentation());
    }
    
    private void processRegex() {
        String regex = regexTextField.getText().trim();
        if (regex.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter a regex first.", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        try {
            RegexToNFA converter = new RegexToNFA();
            nfa = converter.convert(regex);
            originalNfa = null;
            updateTab("NFA", nfa);
            clearDownstream();
            tabbedPane.setSelectedIndex(0);
            JOptionPane.showMessageDialog(this, "NFA generated from Regex.", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), 
                "Regex Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void updateTab(String tabName, Object automaton) {
        JTextArea textArea;
        JLabel imageLabel;
        
        switch (tabName) {
            case "NFA":
                textArea = nfaTextArea;
                imageLabel = nfaImageLabel;
                break;
            case "DFA":
                textArea = dfaTextArea;
                imageLabel = dfaImageLabel;
                break;
            case "Minimized DFA":
                textArea = minDfaTextArea;
                imageLabel = minDfaImageLabel;
                break;
            default:
                return;
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append("=== ").append(tabName).append(" STRUCTURE ===\n\n");
        
        if (automaton instanceof NFA) {
            NFA nfa = (NFA) automaton;
            appendAutomatonDetails(sb, nfa.getStates(), nfa.getAlphabet(), 
                nfa.getTransitions(), nfa.getStartState(), nfa.getFinalStates());
        } else if (automaton instanceof DFA) {
            DFA dfa = (DFA) automaton;
            appendAutomatonDetails(sb, dfa.getStates(), dfa.getAlphabet(), 
                dfa.getTransitions(), dfa.getStartState(), dfa.getFinalStates());
        }
        
        textArea.setText(sb.toString());
        
        // Generate and display graph image
        int width = 600;
        int height = 400;
        
        BufferedImage image = drawAutomaton(automaton, tabName, width, height);
        ImageIcon icon = new ImageIcon(image);
        imageLabel.setIcon(icon);
    }
    
    private void appendAutomatonDetails(StringBuilder sb, Set<String> states, 
                                      Set<String> alphabet, 
                                      Map<?, ?> transitions, 
                                      String startState, 
                                      Set<String> finalStates) {
        sb.append("STATES (").append(states.size()).append("):\n");
        for (String state : states) {
            sb.append("  • ").append(state);
            if (state.equals(startState) && finalStates.contains(state)) {
                sb.append(" [START & FINAL]");
            } else if (state.equals(startState)) {
                sb.append(" [START]");
            } else if (finalStates.contains(state)) {
                sb.append(" [FINAL]");
            }
            sb.append("\n");
        }
        
        sb.append("\nALPHABET (").append(alphabet.size()).append("): ")
          .append(String.join(", ", alphabet)).append("\n");
        
        sb.append("\n=================\nTRANSITIONS:\n=================\n");
        
        int transitionCount = 0;
        for (Object fromObj : transitions.keySet()) {
            String from = fromObj.toString();
            Map<?, ?> fromTransitions = (Map<?, ?>) transitions.get(fromObj);
            for (Object symbolObj : fromTransitions.keySet()) {
                String symbol = symbolObj.toString();
                Object target = fromTransitions.get(symbolObj);
                
                if (target instanceof Set) {
                    for (Object t : (Set<?>) target) {
                        sb.append("  ").append(from).append(" --[")
                          .append(symbol).append("]--> ").append(t).append("\n");
                        transitionCount++;
                    }
                } else if (target instanceof String) {
                    sb.append("  ").append(from).append(" --[")
                      .append(symbol).append("]--> ").append(target).append("\n");
                    transitionCount++;
                }
            }
        }
        
        sb.append("\nTotal Transitions: ").append(transitionCount).append("\n");
        sb.append("\n=================\nSUMMARY:\n=================\n");
        sb.append("Start State: ").append(startState).append("\n");
        sb.append("Final States: ").append(finalStates).append("\n");
        sb.append("Total States: ").append(states.size()).append("\n");
        sb.append("Total Symbols: ").append(alphabet.size()).append("\n");
    }
    
    private BufferedImage drawAutomaton(Object automaton, String title, int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2d = image.createGraphics();
        
        // Enable anti-aliasing
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        
        // Set background
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, width, height);
        
        g2d.setColor(Color.BLACK);
        g2d.setFont(new Font("Arial", Font.BOLD, 14));
        g2d.drawString(title, 10, 20);
        
        // Get automaton data
        Set<String> states = new HashSet<>();
        Set<String> finalStates = new HashSet<>();
        String startState = "";
        
        if (automaton instanceof NFA) {
            NFA nfa = (NFA) automaton;
            states = nfa.getStates();
            finalStates = nfa.getFinalStates();
            startState = nfa.getStartState();
        } else if (automaton instanceof DFA) {
            DFA dfa = (DFA) automaton;
            states = dfa.getStates();
            finalStates = dfa.getFinalStates();
            startState = dfa.getStartState();
        }
        
        // Draw a simple representation
        int x = 50;
        int y = 100;
        int radius = 30;
        
        for (String state : states) {
            boolean isStart = state.equals(startState);
            boolean isFinal = finalStates.contains(state);
            
            // Draw state circle
            if (isFinal) {
                g2d.setColor(Color.RED);
                g2d.fillOval(x, y, radius * 2, radius * 2);
                g2d.setColor(Color.BLACK);
                g2d.drawOval(x, y, radius * 2, radius * 2);
                g2d.drawOval(x + 5, y + 5, (radius - 5) * 2, (radius - 5) * 2);
            } else if (isStart) {
                g2d.setColor(Color.GREEN);
                g2d.fillOval(x, y, radius * 2, radius * 2);
                g2d.setColor(Color.BLACK);
                g2d.drawOval(x, y, radius * 2, radius * 2);
            } else {
                g2d.setColor(Color.WHITE);
                g2d.fillOval(x, y, radius * 2, radius * 2);
                g2d.setColor(Color.BLACK);
                g2d.drawOval(x, y, radius * 2, radius * 2);
            }
            
            // Draw state label
            g2d.drawString(state, x + radius - 5, y + radius + 5);
            
            // Draw start arrow
            if (isStart) {
                g2d.drawLine(x - 20, y + radius, x, y + radius);
                Polygon arrow = new Polygon();
                arrow.addPoint(x, y + radius);
                arrow.addPoint(x - 10, y + radius - 5);
                arrow.addPoint(x - 10, y + radius + 5);
                g2d.fillPolygon(arrow);
            }
            
            x += 150;
            if (x > width - 100) {
                x = 50;
                y += 150;
            }
        }
        
        g2d.dispose();
        return image;
    }
    
    private void convertToDFA() {
        if (nfa == null) {
            JOptionPane.showMessageDialog(this, "No NFA exists to convert!", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        try {
            if (originalNfa == null) {
                originalNfa = nfa;
            }
            // For now, create a simple DFA conversion
            dfa = simpleNFAtoDFA(nfa);
            updateTab("DFA", dfa);
            tabbedPane.setSelectedIndex(1);
            JOptionPane.showMessageDialog(this, "NFA converted to DFA", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), 
                "Conversion Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private DFA simpleNFAtoDFA(NFA nfa) {
        // Simple conversion for demonstration
        Set<String> states = nfa.getStates();
        Set<String> alphabet = nfa.getAlphabet();
        String startState = nfa.getStartState();
        Set<String> finalStates = nfa.getFinalStates();
        
        Map<String, Map<String, String>> transitions = new HashMap<>();
        
        // Copy transitions (simplified)
        for (String state : states) {
            transitions.put(state, new HashMap<>());
            for (String symbol : alphabet) {
                if (!symbol.equals("ε")) {
                    transitions.get(state).put(symbol, state); // Self-loop for demo
                }
            }
        }
        
        return new DFA(states, alphabet, transitions, startState, finalStates);
    }
    
    private void minimizeDFA() {
        if (dfa == null) {
            JOptionPane.showMessageDialog(this, "No DFA exists to minimize!", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        try {
            // Simple minimization for demonstration
            minDfa = simpleMinimizeDFA(dfa);
            updateTab("Minimized DFA", minDfa);
            tabbedPane.setSelectedIndex(2);
            JOptionPane.showMessageDialog(this, "DFA minimized", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(), 
                "Minimization Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private DFA simpleMinimizeDFA(DFA dfa) {
        // Return same DFA for demonstration
        return new DFA(
            dfa.getStates(),
            dfa.getAlphabet(),
            dfa.getTransitions(),
            dfa.getStartState(),
            dfa.getFinalStates()
        );
    }
    
    private void clearDownstream() {
        dfa = null;
        minDfa = null;
        dfaTextArea.setText("");
        minDfaTextArea.setText("");
        dfaImageLabel.setIcon(null);
        minDfaImageLabel.setIcon(null);
    }
    
    private void runTest() {
        int selectedTab = tabbedPane.getSelectedIndex();
        Object automaton = null;
        String automatonType = "";
        
        switch (selectedTab) {
            case 0:
                automaton = nfa;
                automatonType = "NFA";
                break;
            case 1:
                automaton = dfa;
                automatonType = "DFA";
                break;
            case 2:
                automaton = minDfa;
                automatonType = "Minimized DFA";
                break;
        }
        
        if (automaton == null) {
            JOptionPane.showMessageDialog(this, "No automaton generated yet.", 
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        String testString = testTextField.getText().trim();
        TestResult result;
        
        if (automaton instanceof NFA) {
            result = ((NFA) automaton).testString(testString);
        } else {
            result = ((DFA) automaton).testString(testString);
        }
        
        String status = result.isAccepted() ? "✓ ACCEPTED" : "✗ REJECTED";
        
        // Log to history
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
        String timestamp = sdf.format(new Date());
        String logEntry = String.format("[%s] %s\nString: '%s'\nStatus: %s\nPath: %s\n%s\n",
            timestamp, automatonType, testString, status, result.getMessage(),
            "----------------------------------------");
        
        historyTextArea.append(logEntry);
        testHistory.add(logEntry);
        
        JOptionPane.showMessageDialog(this, 
            String.format("String: '%s'\nResult: %s", testString, status),
            "Test Result", JOptionPane.INFORMATION_MESSAGE);
    }
    
    // Other methods remain the same as before...
    private void loadJson() {
        JOptionPane.showMessageDialog(this, "Load JSON functionality would be implemented here");
    }
    
    private void saveCurrentJson() {
        JOptionPane.showMessageDialog(this, "Save JSON functionality would be implemented here");
    }
    
    private void saveCurrentGraph() {
        int selectedTab = tabbedPane.getSelectedIndex();
        JLabel imageLabel = null;
        String type = "";
        
        switch (selectedTab) {
            case 0:
                imageLabel = nfaImageLabel;
                type = "NFA";
                break;
            case 1:
                imageLabel = dfaImageLabel;
                type = "DFA";
                break;
            case 2:
                imageLabel = minDfaImageLabel;
                type = "Minimized_DFA";
                break;
        }
        
        if (imageLabel == null || imageLabel.getIcon() == null) {
            JOptionPane.showMessageDialog(this, "No graph generated.", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        JOptionPane.showMessageDialog(this, "Save graph functionality would be implemented here");
    }
    
    private void loadImageFromFile() {
        JOptionPane.showMessageDialog(this, "Load image functionality would be implemented here");
    }
    
    private void showManualInputDialog() {
        JOptionPane.showMessageDialog(this, "Manual input dialog would open here");
    }
    
    private void showManualInputDialog(String type) {
        JOptionPane.showMessageDialog(this, "Manual input dialog for " + type + " would open here");
    }
    
    private void showTestMultipleDialog() {
        int selectedTab = tabbedPane.getSelectedIndex();
        Object automaton = null;
        String type = "";
        
        switch (selectedTab) {
            case 0:
                automaton = nfa;
                type = "NFA";
                break;
            case 1:
                automaton = dfa;
                type = "DFA";
                break;
            case 2:
                automaton = minDfa;
                type = "Minimized DFA";
                break;
        }
        
        if (automaton == null) {
            JOptionPane.showMessageDialog(this, "No automaton loaded!", 
                "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        JOptionPane.showMessageDialog(this, "Test multiple strings dialog would open here");
    }
    
    private void addStateDialog() {
        JOptionPane.showMessageDialog(this, "Add state dialog would open here");
    }
    
    private void addTransitionDialog() {
        JOptionPane.showMessageDialog(this, "Add transition dialog would open here");
    }
    
    private void clearAll() {
        int result = JOptionPane.showConfirmDialog(this, 
            "Clear all automata and history?", "Confirm", 
            JOptionPane.YES_NO_OPTION);
        
        if (result == JOptionPane.YES_OPTION) {
            nfa = null;
            dfa = null;
            minDfa = null;
            originalNfa = null;
            testHistory.clear();
            historyTextArea.setText("");
            nfaTextArea.setText("");
            dfaTextArea.setText("");
            minDfaTextArea.setText("");
            nfaImageLabel.setIcon(null);
            dfaImageLabel.setIcon(null);
            minDfaImageLabel.setIcon(null);
            regexTextField.setText("");
            testTextField.setText("");
            
            JOptionPane.showMessageDialog(this, "All data cleared!", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    private void convertDfaToNfa() {
        if (dfa == null) {
            JOptionPane.showMessageDialog(this, "No DFA exists to convert!", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        if (originalNfa != null) {
            nfa = originalNfa;
            updateTab("NFA", nfa);
            tabbedPane.setSelectedIndex(0);
            JOptionPane.showMessageDialog(this, "Original NFA restored!", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
        } else {
            // Convert DFA to NFA format
            Map<String, Map<String, Set<String>>> nfaTransitions = new HashMap<>();
            
            for (String state : dfa.getTransitions().keySet()) {
                nfaTransitions.put(state, new HashMap<>());
                for (String symbol : dfa.getTransitions().get(state).keySet()) {
                    String target = dfa.getTransitions().get(state).get(symbol);
                    if (target != null) {
                        Set<String> targets = new HashSet<>();
                        targets.add(target);
                        nfaTransitions.get(state).put(symbol, targets);
                    }
                }
            }
            
            nfa = new NFA(dfa.getStates(), dfa.getAlphabet(), nfaTransitions,
                         dfa.getStartState(), dfa.getFinalStates());
            
            updateTab("NFA", nfa);
            tabbedPane.setSelectedIndex(0);
            JOptionPane.showMessageDialog(this, "DFA converted to NFA format!", 
                "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    private void viewDetails() {
        int selectedTab = tabbedPane.getSelectedIndex();
        Object automaton = null;
        String type = "";
        
        switch (selectedTab) {
            case 0:
                automaton = nfa;
                type = "NFA";
                break;
            case 1:
                automaton = dfa;
                type = "DFA";
                break;
            case 2:
                automaton = minDfa;
                type = "Minimized DFA";
                break;
        }
        
        if (automaton == null) {
            JOptionPane.showMessageDialog(this, "No automaton loaded!", 
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String details;
        if (automaton instanceof NFA) {
            NFA n = (NFA) automaton;
            details = String.format(
                "=== %s Details ===\n\n" +
                "States: %d\n" +
                "Alphabet Size: %d\n" +
                "Alphabet: %s\n" +
                "Start State: %s\n" +
                "Final States: %s\n\n",
                type, n.getStates().size(), n.getAlphabet().size(),
                String.join(", ", n.getAlphabet()), n.getStartState(),
                String.join(", ", n.getFinalStates()));
        } else {
            DFA d = (DFA) automaton;
            details = String.format(
                "=== %s Details ===\n\n" +
                "States: %d\n" +
                "Alphabet Size: %d\n" +
                "Alphabet: %s\n" +
                "Start State: %s\n" +
                "Final States: %s\n\n",
                type, d.getStates().size(), d.getAlphabet().size(),
                String.join(", ", d.getAlphabet()), d.getStartState(),
                String.join(", ", d.getFinalStates()));
        }
        
        JOptionPane.showMessageDialog(this, details, type + " Details", 
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void generateTestCases() {
        JOptionPane.showMessageDialog(this, "Generate test cases functionality would be implemented here");
    }
    
    private void clearHistory() {
        int result = JOptionPane.showConfirmDialog(this, 
            "Clear all test history?", "Confirm", 
            JOptionPane.YES_NO_OPTION);
        
        if (result == JOptionPane.YES_OPTION) {
            historyTextArea.setText("");
            testHistory.clear();
        }
    }
    
    private void saveHistoryLog() {
        if (testHistory.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No history to save!", 
                "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        
        JOptionPane.showMessageDialog(this, "Save history log functionality would be implemented here");
    }
    
    private void exitApp() {
        int result = JOptionPane.showConfirmDialog(this, 
            "Are you sure you want to exit?", "Exit", 
            JOptionPane.YES_NO_OPTION);
        
        if (result == JOptionPane.YES_OPTION) {
            System.exit(0);
        }
    }
    
    private void showAbout() {
        String aboutText = 
            "Automata Master\n" +
            "Version 2.0\n\n" +
            "A comprehensive tool for:\n" +
            "• Creating and visualizing NFAs and DFAs\n" +
            "• Converting between automata types\n" +
            "• Minimizing DFAs\n" +
            "• Testing strings against automata\n" +
            "• Generating automata from regular expressions\n\n" +
            "Developed for educational purposes.";
        
        JOptionPane.showMessageDialog(this, aboutText, "About Automata Master", 
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void showDocumentation() {
        String docText = 
            "=== AUTOMATA MASTER DOCUMENTATION ===\n\n" +
            "1. CREATING AUTOMATA:\n" +
            "   - Regex Input: Enter regular expression and click Submit\n" +
            "   - Manual Input: Use File → New NFA Input (Manual)\n" +
            "   - Load JSON: File → Load JSON\n" +
            "   - Load Image: Use image processing to detect automata\n\n" +
            "2. MANUAL INPUT:\n" +
            "   - States: Comma-separated (e.g., q0,q1,q2)\n" +
            "   - Alphabet: Comma-separated symbols (e.g., a,b)\n" +
            "   - Epsilon: Use 'e' for epsilon transitions\n" +
            "   - Transitions: Use the table to add transitions\n\n" +
            "3. OPERATIONS:\n" +
            "   - NFA → DFA: Convert → NFA to DFA\n" +
            "   - Minimize: Convert → Minimize DFA\n" +
            "   - DFA → NFA: Convert → DFA to NFA\n\n" +
            "4. TESTING:\n" +
            "   - Single String: Enter in test box and press TEST\n" +
            "   - Multiple Strings: Test → Test Multiple Strings\n" +
            "   - Auto Generate: Test → Generate Test Cases\n\n" +
            "5. HISTORY:\n" +
            "   - All test results logged automatically\n" +
            "   - Clear History: Remove all logs\n" +
            "   - Save Log: Export history to text file\n\n" +
            "For more information, visit the Help menu.";
        
        JOptionPane.showMessageDialog(this, docText, "Documentation", 
            JOptionPane.INFORMATION_MESSAGE);
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }
            
            AutomataApp app = new AutomataApp();
            app.setVisible(true);
        });
    }
}