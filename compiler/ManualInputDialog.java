import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.stream.Collectors;

public class ManualInputDialog extends JDialog {
    private String automatonType;
    private JTextField statesField;
    private JTextField alphabetField;
    private JTextField startField;
    private JTextField finalField;
    private JTextArea transitionsArea;
    
    public ManualInputDialog(Frame parent, String type) {
        super(parent, "Manual " + type + " Input", true);
        this.automatonType = type;
        initComponents();
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        setSize(750, 650);
        setLocationRelativeTo(getParent());
        
        // Instructions panel
        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        if (automatonType.equals("DFA")) {
            JLabel warningLabel = new JLabel("⚠ DFA Rules: No epsilon (ε) transitions, Deterministic only");
            warningLabel.setForeground(Color.RED);
            warningLabel.setFont(new Font("Arial", Font.BOLD, 9));
            infoPanel.add(warningLabel);
        } else {
            JLabel infoLabel = new JLabel("✓ Use 'e' for epsilon (ε) transitions");
            infoLabel.setForeground(Color.BLUE);
            infoLabel.setFont(new Font("Arial", Font.PLAIN, 9));
            infoPanel.add(infoLabel);
        }
        add(infoPanel, BorderLayout.NORTH);
        
        // Main content panel
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        // Basic information panel
        JPanel basicPanel = new JPanel(new GridLayout(4, 2, 5, 5));
        basicPanel.setBorder(BorderFactory.createTitledBorder("Basic Information"));
        
        basicPanel.add(new JLabel("States (comma-separated, e.g., q0,q1,q2):"));
        statesField = new JTextField();
        basicPanel.add(statesField);
        
        basicPanel.add(new JLabel("Alphabet (comma-separated, e.g., a,b):"));
        alphabetField = new JTextField();
        basicPanel.add(alphabetField);
        
        basicPanel.add(new JLabel("Start State:"));
        startField = new JTextField();
        basicPanel.add(startField);
        
        basicPanel.add(new JLabel("Final States (comma-separated):"));
        finalField = new JTextField();
        basicPanel.add(finalField);
        
        mainPanel.add(basicPanel);
        mainPanel.add(Box.createVerticalStrut(10));
        
        // Transitions panel
        JPanel transPanel = new JPanel(new BorderLayout());
        transPanel.setBorder(BorderFactory.createTitledBorder("Transitions Input"));
        
        JPanel instructionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        instructionPanel.add(new JLabel("Enter transitions (one per line):"));
        JLabel formatLabel = new JLabel("  Format: from_state, symbol, to_state(s)");
        formatLabel.setForeground(Color.BLUE);
        instructionPanel.add(formatLabel);
        transPanel.add(instructionPanel, BorderLayout.NORTH);
        
        JPanel examplePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        examplePanel.add(new JLabel("Example:"));
        JLabel exampleLabel = new JLabel("  q0, a, q1    or    q1, e, q2,q3");
        exampleLabel.setForeground(Color.GRAY);
        exampleLabel.setFont(new Font("Arial", Font.ITALIC, 8));
        examplePanel.add(exampleLabel);
        transPanel.add(examplePanel, BorderLayout.CENTER);
        
        transitionsArea = new JTextArea(15, 60);
        transitionsArea.setFont(new Font("Consolas", Font.PLAIN, 10));
        JScrollPane transScroll = new JScrollPane(transitionsArea);
        transPanel.add(transScroll, BorderLayout.SOUTH);
        
        mainPanel.add(transPanel);
        
        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton submitButton = new JButton("Submit");
        JButton cancelButton = new JButton("Cancel");
        
        submitButton.addActionListener(e -> submit());
        cancelButton.addActionListener(e -> dispose());
        
        buttonPanel.add(submitButton);
        buttonPanel.add(cancelButton);
        
        add(mainPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    private void submit() {
        try {
            // Parse input
            String statesText = statesField.getText().trim();
            String alphabetText = alphabetField.getText().trim();
            String startText = startField.getText().trim();
            String finalText = finalField.getText().trim();
            String transitionsText = transitionsArea.getText().trim();
            
            // Basic validation
            if (statesText.isEmpty()) {
                throw new Exception("States cannot be empty!");
            }
            if (alphabetText.isEmpty()) {
                throw new Exception("Alphabet cannot be empty!");
            }
            if (startText.isEmpty()) {
                throw new Exception("Start state cannot be empty!");
            }
            
            // Parse states
            Set<String> states = Arrays.stream(statesText.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
            
            // Parse alphabet
            Set<String> alphabet = Arrays.stream(alphabetText.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
            
            // Parse final states
            Set<String> finalStates = Arrays.stream(finalText.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
            
            // Validate start state
            if (!states.contains(startText)) {
                throw new Exception("Start state '" + startText + "' must be in states list!");
            }
            
            // Validate final states
            for (String finalState : finalStates) {
                if (!states.contains(finalState)) {
                    throw new Exception("Final state '" + finalState + "' must be in states list!");
                }
            }
            
            // Parse transitions
            String[] lines = transitionsText.split("\n");
            int transitionCount = 0;
            
            for (String line : lines) {
                line = line.trim();
                if (!line.isEmpty()) {
                    transitionCount++;
                }
            }
            
            // Show success message
            JOptionPane.showMessageDialog(this,
                automatonType + " created successfully!\n" +
                "States: " + states.size() + "\n" +
                "Transitions: " + transitionCount,
                "Success", JOptionPane.INFORMATION_MESSAGE);
            
            dispose();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Error: " + e.getMessage(),
                "Validation Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}