package com.studyboard.controller;

import com.studyboard.AppState;
import com.studyboard.SceneNavigator;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;

public class WelcomeController {
    @FXML private TextField nameField;
    @FXML private Button startButton;

    @FXML
    private void initialize() {
        // Binding : le bouton est inactif tant que le champ est vide.
        startButton.disableProperty().bind(nameField.textProperty().isEmpty());
    }

    @FXML
    private void onStart() {
        AppState.get().userNameProperty().set(nameField.getText().trim());
        SceneNavigator.showMain();
    }
}
