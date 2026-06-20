@echo off
where gradle >nul 2>&1
if %ERRORLEVEL%==0 (
  gradle run
) else (
  echo Gradle is not installed. Please install Gradle or use the IDE to run the project.
  echo Alternatively, run with an installed JavaFX SDK matching your JDK, for example:
  echo javac --module-path path\to\javafx-sdk-21\lib --add-modules javafx.controls,javafx.fxml -d bin src\*.java
)