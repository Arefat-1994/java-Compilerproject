import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import java.io.File;

import java.util.Set;
import java.util.Map;
import java.util.HashMap;

// Note: This class depends on JavaFX (javafx.controls, javafx.fxml, javafx.graphics).
// Use the Gradle wrapper (`./gradlew run` on Unix or `gradlew.bat run` on Windows)
// or add JavaFX to the module path when compiling with `javac`/`java`.

public class AutomataApp extends Application {

    private TabPane tabPane;
    private TextArea detailsArea;
    private TextField testInputField;
    private Button runTestButton;

    // Automata instances
    private NFA currentNfa;
    private DFA currentDfa;
    private DFA minimizedDfa;
    private final AutomataVisualizer visualizer = new AutomataVisualizer();

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Compiler Project Automata Simulator");
        
        BorderPane root = new BorderPane();
        root.setTop(createMenuBar(primaryStage));
        root.setCenter(createMainContent());
        root.setBottom(createTestPane());

        Scene scene = new Scene(root, 1100, 750);
        primaryStage.setScene(scene);
        
        // Keyboard shortcuts
        scene.getAccelerators().put(new javafx.scene.input.KeyCharacterCombination("n", javafx.scene.input.KeyCombination.CONTROL_DOWN), this::inputManual);
        scene.getAccelerators().put(new javafx.scene.input.KeyCharacterCombination("l", javafx.scene.input.KeyCombination.CONTROL_DOWN), () -> loadJson(primaryStage));
        scene.getAccelerators().put(new javafx.scene.input.KeyCharacterCombination("m", javafx.scene.input.KeyCombination.CONTROL_DOWN), this::minimizeDfa);
        scene.getAccelerators().put(new javafx.scene.input.KeyCodeCombination(javafx.scene.input.KeyCode.F5), this::runTest);
        
        primaryStage.show();
    }

    private MenuBar createMenuBar(Stage stage) {
        // --- File Menu ---
        Menu fileMenu = new Menu("File");
        MenuItem inputManual = new MenuItem("New NFA Input (Manual)");
        inputManual.setOnAction(e -> inputManual());
        
        MenuItem loadJson = new MenuItem("Load JSON");
        loadJson.setOnAction(e -> loadJson(stage));
        
        MenuItem saveGraph = new MenuItem("Save Graph");
        saveGraph.setOnAction(e -> saveCurrentGraph(stage));
        
        fileMenu.getItems().addAll(inputManual, new MenuItem("New DFA Input"), new SeparatorMenuItem(), 
            loadJson, saveGraph, new MenuItem("Save JSON"), new SeparatorMenuItem(), new MenuItem("Exit"));

        // --- Convert Menu ---
        Menu convertMenu = new Menu("Convert");
        MenuItem nfaToDfa = new MenuItem("NFA to DFA");
        nfaToDfa.setOnAction(e -> convertToDfa());
        
        MenuItem minimizeDfa = new MenuItem("Minimize DFA");
        minimizeDfa.setOnAction(e -> minimizeDfa());
        
        convertMenu.getItems().addAll(nfaToDfa, new MenuItem("DFA to NFA (Not Implemented)"), minimizeDfa);

        // --- Test Menu ---
        Menu testMenu = new Menu("Test");
        testMenu.getItems().addAll(new MenuItem("Test String (F5)"), new MenuItem("Test Multiple Strings (Not Implemented)"));

        return new MenuBar(fileMenu, convertMenu, testMenu, new Menu("Help"));
    }

    private SplitPane createMainContent() {
        tabPane = new TabPane();
        tabPane.getTabs().addAll(
            createAutomataTab("NFA Graph", 0),
            createAutomataTab("DFA Graph", 1),
            createAutomataTab("Minimized DFA", 2)
        );
        
        detailsArea = new TextArea("Welcome to the Automata Simulator. Use File -> New Input or Load JSON to begin.");
        detailsArea.setEditable(false);
        detailsArea.setPrefHeight(200);

        SplitPane splitPane = new SplitPane();
        splitPane.setOrientation(Orientation.VERTICAL);
        splitPane.getItems().addAll(tabPane, detailsArea);
        splitPane.setDividerPositions(0.7);
        return splitPane;
    }
    
    private Tab createAutomataTab(String title, int index) {
        Tab tab = new Tab(title);
        StackPane graphPane = new StackPane(new Label(title + " visualization will appear here."));
        graphPane.getStyleClass().add("graph-pane");
        tab.setContent(graphPane);
        tab.setClosable(false);
        return tab;
    }
    
    private HBox createTestPane() {
        testInputField = new TextField();
        testInputField.setPromptText("Enter string to test (e.g., aab)");
        HBox.setHgrow(testInputField, Priority.ALWAYS);

        runTestButton = new Button("Run Test");
        runTestButton.setOnAction(e -> runTest());

        HBox testPane = new HBox(10, new Label("Test String:"), testInputField, runTestButton);
        testPane.setPadding(new Insets(10));
        return testPane;
    }
    
    // ==========================================
    // ACTION HANDLERS
    // ==========================================

    private void inputManual() {
        // Simple manual creation for demonstration (a*b)
        Set<String> states = Set.of("q0", "q1");
        Set<String> alphabet = Set.of("a", "b", NFA.EPSILON);
        String start = "q0";
        Set<String> finalStates = Set.of("q1");

        Map<String, Map<String, Set<String>>> transitions = new HashMap<>();
        transitions.put("q0", new HashMap<>());
        transitions.get("q0").put("a", Set.of("q0"));
        transitions.get("q0").put("b", Set.of("q1"));
        
        currentNfa = new NFA(states, alphabet, transitions, start, finalStates);
        detailsArea.appendText("\n[INFO] Manual NFA loaded: L = a*b.");
        updateVisualization(currentNfa, 0);
        currentDfa = null; minimizedDfa = null;
    }
    
    private void loadJson(Stage stage) {
        // Implementation requires a separate JSON parsing library (e.g., Jackson or Gson)
        // and a custom parser to convert JSON structure into NFA/DFA objects.
        
        // Placeholder for FileChooser
        javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
        fileChooser.setTitle("Load Automata JSON File");
        File file = fileChooser.showOpenDialog(stage);
        if (file != null) {
            detailsArea.appendText("\n[WARNING] JSON Parsing not fully implemented. File selected: " + file.getName());
            // TODO: Implement JSON parsing logic here
        }
    }

    private void saveCurrentGraph(Stage stage) {
        // Determine which automaton is currently being viewed
        int index = tabPane.getSelectionModel().getSelectedIndex();
        Object currentAutomaton = index == 0 ? currentNfa : (index == 1 ? currentDfa : minimizedDfa);
        String type = index == 0 ? "NFA" : (index == 1 ? "DFA" : "MinDFA");
        
        if (currentAutomaton == null) {
            detailsArea.appendText("\n[ERROR] No " + type + " to save.");
            return;
        }

        javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
        fileChooser.setTitle("Save " + type + " Graph");
        fileChooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("PNG Image", "*.png"));
        File file = fileChooser.showSaveDialog(stage);
        
        if (file != null) {
            try {
                visualizer.draw(currentAutomaton, type, file.getAbsolutePath());
                detailsArea.appendText("\n[SUCCESS] Saved " + type + " graph to: " + file.getAbsolutePath());
            } catch (Exception e) {
                detailsArea.appendText("\n[ERROR] Failed to save graph: " + e.getMessage());
            }
        }
    }

    private void convertToDfa() {
        if (currentNfa == null) {
            detailsArea.appendText("\n[ERROR] Load or input an NFA first.");
            return;
        }
        NFAToDFAConverter converter = new NFAToDFAConverter();
        currentDfa = converter.convert(currentNfa);
        detailsArea.appendText("\n[SUCCESS] Successfully converted NFA to DFA. DFA has " + currentDfa.states.size() + " states.");
        updateVisualization(currentDfa, 1);
        minimizedDfa = null; // Reset minimized DFA
    }
    
    private void minimizeDfa() {
        if (currentDfa == null) {
            detailsArea.appendText("\n[ERROR] Convert to DFA first.");
            return;
        }
        DFAMinimizer minimizer = new DFAMinimizer();
        minimizedDfa = minimizer.minimize(currentDfa);
        detailsArea.appendText("\n[SUCCESS] Successfully minimized DFA. MinDFA has " + minimizedDfa.states.size() + " states.");
        updateVisualization(minimizedDfa, 2);
    }

    private void runTest() {
        String input = testInputField.getText();
        
        int index = tabPane.getSelectionModel().getSelectedIndex();
        Object currentAutomaton = index == 0 ? currentNfa : (index == 1 ? currentDfa : minimizedDfa);
        
        if (currentAutomaton == null) {
            detailsArea.appendText("\n[ERROR] No automaton is ready for testing.");
            return;
        }
        
        NFA.TestResult result;
        if (currentAutomaton instanceof NFA) {
            result = ((NFA) currentAutomaton).testString(input);
        } else {
            result = ((DFA) currentAutomaton).testString(input);
        }

        String type = currentAutomaton.getClass().getSimpleName();
        String status = result.isAccepted ? "ACCEPTED" : "REJECTED";
        
        detailsArea.appendText(String.format("\n--- Test on %s ---\nInput: '%s' -> %s", type, input, status));
        detailsArea.appendText("\nPath Log:\n" + result.log);
        detailsArea.appendText("\n--------------------");
    }
    
    private void updateVisualization(Object automaton, int tabIndex) {
        String title = tabPane.getTabs().get(tabIndex).getText();
        StackPane graphPane = (StackPane) tabPane.getTabs().get(tabIndex).getContent();
        
        File tempFile = new File("temp_" + title.replaceAll(" ", "") + ".png");
        try {
            // This renders the graph to a temporary file using the external Graphviz tool.
            visualizer.draw(automaton, title, tempFile.getAbsolutePath());
            
            // Load the image into JavaFX (requires PIL/AWT replacement)
            javafx.scene.image.Image image = new javafx.scene.image.Image(tempFile.toURI().toString());
            javafx.scene.image.ImageView imageView = new javafx.scene.image.ImageView(image);
            imageView.setPreserveRatio(true);
            
            graphPane.getChildren().clear();
            graphPane.getChildren().add(imageView);
            
            // Clean up the temporary file (important!)
            tempFile.deleteOnExit();

        } catch (Exception e) {
            graphPane.getChildren().clear();
            Label errorLabel = new Label("Visualization Failed: Graphviz Error.\n" + e.getMessage());
            errorLabel.setTextFill(Color.RED);
            graphPane.getChildren().add(errorLabel);
            detailsArea.appendText("\n[VISUALIZATION ERROR] Failed to draw graph. Check Graphviz installation.");
        }
        
        tabPane.getSelectionModel().select(tabIndex);
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}