## Getting Started

Welcome to the VS Code Java world. Here is a guideline to help you get started to write Java code in Visual Studio Code.

## Folder Structure

The workspace contains two folders by default, where:

- `src`: the folder to maintain sources
- `lib`: the folder to maintain dependencies

Meanwhile, the compiled output files will be generated in the `bin` folder by default.

> If you want to customize the folder structure, open `.vscode/settings.json` and update the related settings there.

## Dependency Management

The `JAVA PROJECTS` view allows you to manage your dependencies. More details can be found [here](https://github.com/microsoft/vscode-java-dependency#manage-dependencies).

## Building and Running

This project uses Gradle to fetch a JavaFX distribution compatible with your local JDK.

 - To build and run (preferred):

```bash
./gradlew run          # Linux/macOS
gradlew.bat run        # Windows
```

If your system lacks network or common download/extraction tools, the included wrapper scripts will tell you how to manually download and extract the Gradle distribution into the `.gradle` directory.

- If you prefer to run without Gradle, make sure to install a JavaFX SDK that matches your JDK (for example, JavaFX 21 for JDK 21) and launch the app with the appropriate `--module-path` and `--add-modules` VM args.

If JavaFX is not available, the project will still compile and `AutomataLauncher` falls back to a simple headless run calling `App.main()` so core logic can be exercised.
