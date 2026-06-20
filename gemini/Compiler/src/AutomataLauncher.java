public class AutomataLauncher {
    public static void main(String[] args) {
        try {
            // Try to detect JavaFX on the classpath
            Class.forName("javafx.application.Application");
            // Launch the JavaFX application reflectively so this class
            // does not require JavaFX to be present at compile time.
            try {
                Class<?> appClass = Class.forName("AutomataApp");
                appClass.getMethod("main", String[].class).invoke(null, (Object) args);
            } catch (ClassNotFoundException cnfe) {
                System.err.println("AutomataApp class not found: " + cnfe.getMessage());
            } catch (ReflectiveOperationException roe) {
                System.err.println("Failed to invoke AutomataApp.main(): " + roe.getMessage());
            }
        } catch (ClassNotFoundException e) {
            System.out.println("JavaFX not detected. To run the GUI, install a compatible JavaFX (21) or use the Gradle wrapper: './gradlew run'.\n");
            System.out.println("Running in headless mode (console). Use App.main() for a quick smoke test.");
            try {
                App.main(args);
            } catch (Exception ex) {
                System.err.println("Headless run failed: " + ex.getMessage());
            }
        }
    }
}
