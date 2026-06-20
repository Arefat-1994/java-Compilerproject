import javax.swing.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class TestMultipleDialog extends JDialog {
    private Object automaton;
    private String automatonType;
    private JTextArea inputArea;
    private JTextArea resultArea;
    
    public TestMultipleDialog(Frame parent, Object automaton, String type) {
        super(parent, "Test Multiple Strings - " + type, true);
        this.automaton = automaton;
        this.automatonType = type;
        initComponents();
    }
    
    private void initComponents() {
        setLayout(new BorderLayout());
        setSize(900, 600);
        setLocationRelativeTo(getParent());
        
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.4);
        
        // Left panel - Input
        JPanel leftPanel = new JPanel(new BorderLayout());
        leftPanel.setBorder(BorderFactory.createTitledBorder("Input Strings (one per line)"));
        
        inputArea = new JTextArea();
        inputArea.setFont(new Font("Consolas", Font.PLAIN, 10));
        JScrollPane inputScroll = new JScrollPane(inputArea);
        leftPanel.add(inputScroll, BorderLayout.CENTER);
        
        // Right panel - Results
        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.setBorder(BorderFactory.createTitledBorder("Test Results"));
        
        resultArea = new JTextArea();
        resultArea.setFont(new Font("Consolas", Font.PLAIN, 9));
        resultArea.setEditable(false);
        JScrollPane resultScroll = new JScrollPane(resultArea);
        rightPanel.add(resultScroll, BorderLayout.CENTER);
        
        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(rightPanel);
        
        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton testAllButton = new JButton("Test All");
        JButton clearInputButton = new JButton("Clear Input");
        JButton clearResultsButton = new JButton("Clear Results");
        JButton closeButton = new JButton("Close");
        
        testAllButton.addActionListener(e -> testAll());
        clearInputButton.addActionListener(e -> inputArea.setText(""));
        clearResultsButton.addActionListener(e -> resultArea.setText(""));
        closeButton.addActionListener(e -> dispose());
        
        buttonPanel.add(testAllButton);
        buttonPanel.add(clearInputButton);
        buttonPanel.add(clearResultsButton);
        buttonPanel.add(Box.createHorizontalGlue());
        buttonPanel.add(closeButton);
        
        add(splitPane, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
    }
    
    private void testAll() {
        String inputText = inputArea.getText().trim();
        if (inputText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter at least one string to test!",
                "Warning", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        String[] testStrings = inputText.split("\n");
        resultArea.setText("");
        
        int acceptedCount = 0;
        int rejectedCount = 0;
        
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
        String timestamp = sdf.format(new Date());
        
        for (int i = 0; i < testStrings.length; i++) {
            String testString = testStrings[i].trim();
            if (testString.isEmpty()) continue;
            
            TestResult result;
            if (automaton instanceof NFA) {
                result = ((NFA) automaton).testString(testString);
            } else {
                result = ((DFA) automaton).testString(testString);
            }
            
            String status = result.isAccepted() ? "✓ ACCEPTED" : "✗ REJECTED";
            
            if (result.isAccepted()) {
                acceptedCount++;
            } else {
                rejectedCount++;
            }
            
            resultArea.append("[" + (i + 1) + "] String: '" + testString + "'\n");
            resultArea.append("    Status: " + status + "\n");
            resultArea.append("    Path: " + result.getMessage() + "\n");
            resultArea.append("-".repeat(60) + "\n\n");
        }
        
        // Add summary
        String summary = "\n" + "=".repeat(60) + "\nSUMMARY:\n";
        summary += "Total Tested: " + testStrings.length + "\n";
        summary += "✓ Accepted: " + acceptedCount + "\n";
        summary += "✗ Rejected: " + rejectedCount + "\n";
        summary += "=".repeat(60) + "\n";
        
        resultArea.append(summary);
        resultArea.setCaretPosition(0); // Scroll to top
    }
}