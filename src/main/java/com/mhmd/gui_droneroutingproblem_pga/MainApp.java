package com.mhmd.gui_droneroutingproblem_pga;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        MainView mainView = new MainView();

        Scene scene = new Scene(mainView.getRoot(), 1400, 850);
        scene.getStylesheets().add(
                getClass().getResource("/css/main.css").toExternalForm()
        );

        stage.setTitle("Informatics Study Club - Univeristas Sulawesi Barat");
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();

        mainView.initializeCanvas();
    }

    public static void main(String[] args) {
        launch(args);
    }
}