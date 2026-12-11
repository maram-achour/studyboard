package com.studyboard;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Consumer;

/** Navigation entre les scenes (accueil -> application) et entre les vues de l'application. */
public final class SceneNavigator {
    private static Stage stage;
    private static StackPane contentHost;
    private static Consumer<String> navigationListener;

    private SceneNavigator() {
    }

    public static void init(Stage primaryStage) {
        stage = primaryStage;
        AppState.get().darkProperty().addListener((obs, was, is) -> applyTheme());
    }

    /** Scene 1 : ecran d'accueil. */
    public static void showWelcome() {
        switchScene("/fxml/welcome.fxml", 520, 380);
    }

    /** Scene 2 : application principale (menu + zone centrale). */
    public static void showMain() {
        switchScene("/fxml/main.fxml", 1100, 700);
    }

    public static void setContentHost(StackPane host) {
        contentHost = host;
    }

    /** Remplace le contenu de la zone centrale par la vue demandee (tasks, dashboard, ai, quiz). */
    public static void showView(String name) {
        contentHost.getChildren().setAll(load("/fxml/" + name + ".fxml"));
        if (navigationListener != null) {
            navigationListener.accept(name);
        }
    }

    public static void setNavigationListener(Consumer<String> listener) {
        navigationListener = listener;
    }

    private static void switchScene(String fxml, double width, double height) {
        stage.setScene(new Scene(load(fxml), width, height));
        applyTheme();
        stage.centerOnScreen();
    }

    private static Parent load(String fxml) {
        try {
            return FXMLLoader.load(SceneNavigator.class.getResource(fxml));
        } catch (IOException e) {
            throw new UncheckedIOException("FXML introuvable : " + fxml, e);
        }
    }

    public static void applyTheme() {
        Scene scene = stage.getScene();
        if (scene == null) {
            return;
        }
        String css = AppState.get().darkProperty().get() ? "/css/dark.css" : "/css/light.css";
        scene.getStylesheets().setAll(
                SceneNavigator.class.getResource("/css/base.css").toExternalForm(),
                SceneNavigator.class.getResource(css).toExternalForm());
    }
}
