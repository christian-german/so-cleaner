package fr.chris.socleaner;

import fr.chris.socleaner.scanner.Scanner;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

public class SOCleaner extends Application {

    @Override
    public void start(Stage stage) {

        TextField folderField = new TextField();
        folderField.setPromptText("Select a folder or type its path...");

        Button browseButton = new Button("Browse...");
        DirectoryChooser directoryChooser = new DirectoryChooser();
        directoryChooser.setTitle("Select Folder");
        browseButton.setOnAction(e -> {
            File dir = directoryChooser.showDialog(stage);
            if (dir != null) {
                folderField.setText(dir.getAbsolutePath());
            }
        });

        Button startButton = new Button("Start");
        startButton.setOnAction(e -> {
            String selectedFolder = folderField.getText();
            System.out.println("Selected folder: " + selectedFolder);
            Scanner scanner = new Scanner();
            try {
                scanner.scan(Path.of(folderField.getText()));
            } catch (IOException ex) {
                throw new RuntimeException(ex);
            }
        });

        HBox inputRow = new HBox(8, folderField, browseButton);
        HBox.setHgrow(folderField, Priority.ALWAYS);

        VBox root = new VBox(12, inputRow, startButton);
        root.setPadding(new Insets(12));

        Scene scene = new Scene(root, 500, 120);
        stage.setScene(scene);
        stage.setTitle("SO Cleaner");
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
