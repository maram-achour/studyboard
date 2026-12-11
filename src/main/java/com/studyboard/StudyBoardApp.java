package com.studyboard;

import com.studyboard.dao.Database;
import javafx.application.Application;
import javafx.stage.Stage;

public class StudyBoardApp extends Application {

    @Override
    public void start(Stage stage) {
        Database.init();
        AppState.get().load();
        SceneNavigator.init(stage);
        stage.setTitle("StudyBoard");
        SceneNavigator.showWelcome();
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
