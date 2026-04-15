package com.mhmd.gui_droneroutingproblem_pga;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;

public class MainView {

    private final BorderPane root;
    private final Canvas canvas;
    private final StackPane canvasPane;
    private final CanvasManager canvasManager;

    private final Label stateLabel;
    private final Label statusLabel;
    private final Label zoomLabel;

    private HBox floatingPlaybackBar;
    private Button btnFloatingPause;
    private Button btnFloatingReplay;
    private ToggleButton btnSpeed05;
    private ToggleButton btnSpeed1;
    private ToggleButton btnSpeed2;

    private final AnalysisPanel analysisPanel;
    private final HBox workspace;
    private boolean analysisVisible = false;

    private Integer depotId = 0;
    private Integer stationCount = 1;
    private Double areaWidth = 100.0;
    private Double areaHeight = 100.0;
    private Double batteryCapacity = 200.0;

    private Integer populationSize = 100;
    private Integer maxGeneration = 100;

    public MainView() {
        root = new BorderPane();
        root.setStyle("-fx-background-color: #1e1e1e;");

        // ================= SIDEBAR =================
        VBox sidebar = new VBox(2);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(4));
        sidebar.setAlignment(Pos.TOP_CENTER);

        Button btnImport = createTextButton("⤴", "Import Dataset");
        Button btnRandom = createTextButton("✦", "Generate Random");
        Button btnParameter = createTextButton("⚙", "Set Parameters");
        Button btnRun = createTextButton("▶", "Run Algorithm");
        Button btnAnalysis = createTextButton("📊", "Toggle Analysis Panel");
        Button btnZoomIn = createTextButton("+", "Zoom In");
        Button btnZoomOut = createTextButton("−", "Zoom Out");
        Button btnResetView = createTextButton("⌂", "Reset View");
        Button btnSaveDataset = createTextButton("⬒", "Save Dataset");
        Button btnClear = createTextButton("🗑", "Clear Canvas");

        VBox topButtons = new VBox(2,
                btnImport, btnRandom, btnParameter, btnRun,
                btnAnalysis, btnZoomIn, btnZoomOut, btnResetView,
                btnSaveDataset, btnClear
        );
        topButtons.setAlignment(Pos.TOP_CENTER);
        sidebar.getChildren().add(topButtons);

        // ================= CANVAS =================
        canvasPane = new StackPane();
        canvasPane.getStyleClass().add("canvas-pane");

        canvas = new Canvas();

        VBox legendBox = createLegendBox();
        floatingPlaybackBar = createFloatingPlaybackBar();

        HBox overlayTopRight = new HBox(10, floatingPlaybackBar, legendBox);
        overlayTopRight.setAlignment(Pos.TOP_RIGHT);
        overlayTopRight.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        overlayTopRight.setPickOnBounds(false);

        canvasPane.getChildren().addAll(canvas, overlayTopRight);
        StackPane.setAlignment(overlayTopRight, Pos.TOP_RIGHT);
        StackPane.setMargin(overlayTopRight, new Insets(14, 14, 0, 0));

        // ================= STATUS =================
        stateLabel = new Label("STATE: NOT READY   -   ");
        statusLabel = new Label("Parameter belum lengkap.");

        zoomLabel = new Label("ZOOM: 100%");
        zoomLabel.getStyleClass().add("status-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox statusBar = new HBox(12, stateLabel, statusLabel, spacer, zoomLabel);
        statusBar.getStyleClass().add("status-bar");
        statusBar.setPadding(new Insets(5));

        // ================= CENTER =================
        BorderPane centerPane = new BorderPane();
        centerPane.setCenter(canvasPane);
        centerPane.setBottom(statusBar);

        // penting: biarkan center bisa menyusut saat panel analysis muncul
        canvasPane.setMinWidth(0);
        centerPane.setMinWidth(0);

        // ================= ANALYSIS PANEL =================
        analysisPanel = new AnalysisPanel();
        analysisPanel.setPrefWidth(360);
        analysisPanel.setMinWidth(320);
        analysisPanel.setMaxWidth(420);

        // default hidden
        analysisPanel.setVisible(false);
        analysisPanel.setManaged(false);

        // ================= WORKSPACE =================
        workspace = new HBox();
        workspace.setMinWidth(0);
        workspace.getChildren().addAll(centerPane, analysisPanel);

        HBox.setHgrow(centerPane, Priority.ALWAYS);
        HBox.setHgrow(analysisPanel, Priority.NEVER);

        // ================= ROOT =================
        root.setLeft(sidebar);
        root.setCenter(workspace);

        // ================= CANVAS MANAGER =================
        canvasManager = new CanvasManager(canvas, zoomLabel);


        // ================= ACTION =================
        btnImport.setOnAction(e -> handleImportDataset());
        btnZoomIn.setOnAction(e -> canvasManager.zoomIn());
        btnZoomOut.setOnAction(e -> canvasManager.zoomOut());
        btnResetView.setOnAction(e -> canvasManager.resetView());
        btnRandom.setOnAction(e -> showRandomDatasetDialog());
        btnParameter.setOnAction(e -> showParameterDialog());
        btnRun.setOnAction(e -> handleRun());
        btnAnalysis.setOnAction(e -> toggleAnalysisPanel());
        btnSaveDataset.setOnAction(e -> handleSaveDataset());
        btnClear.setOnAction(e -> handleClear());
    }

    private Button createTextButton(String text, String tooltipText) {
        Button button = new Button(text);
        button.getStyleClass().add("icon-button");

        button.setPrefSize(36, 36);
        button.setMinSize(36, 36);
        button.setMaxSize(36, 36);

        button.setOnMouseEntered(e ->
                button.setStyle("-fx-background-color: transparent; -fx-text-fill: #0096FF; -fx-font-size: 18px;"));
        button.setOnMouseExited(e ->
                button.setStyle("-fx-background-color: transparent; -fx-text-fill: lightgray; -fx-font-size: 18px;"));


        button.setTooltip(new Tooltip(tooltipText));

        return button;
    }

    public void initializeCanvas() {
        canvasManager.enableInteraction(canvasPane);
        canvasManager.setGridSize(100, 100);
    }

    public Parent getRoot() {
        return root;
    }

    public CanvasManager getCanvasManager() {
        return canvasManager;
    }

    public Label getStateLabel() {
        return stateLabel;
    }

    public Label getStatusLabel() {
        return statusLabel;
    }

    public Label getZoomLabel() {
        return zoomLabel;
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        styleErrorDialog(alert);
        alert.showAndWait();
    }

    private void handleImportDataset() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import Dataset");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );

        File file = chooser.showOpenDialog(root.getScene().getWindow());

        if (file == null) {
            return;
        }

        try {
            Node[] importedNodes = DatasetUtils.loadFromCsv(file);

            if (importedNodes == null || importedNodes.length == 0) {
                showError("Dataset kosong", "File CSV tidak berisi data node.");
                return;
            }

            canvasManager.setNodes(importedNodes);
            canvasManager.autoFitGrid();

            // kalau parameter sudah pernah diisi, langsung warnai ulang
            if (depotId != null && stationCount != null) {
                canvasManager.applyNodeTypes(depotId, stationCount);
            }

            statusLabel.setText("Dataset loaded: " + file.getName() + " (" + importedNodes.length + " nodes)");
            stateLabel.setText("STATE: DATA LOADED");

        } catch (Exception ex) {
            ex.printStackTrace();
            showError("Error Import", "Gagal membaca file CSV.\n" + ex.getMessage());
        }
    }

    private void showRandomDatasetDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Generate Random Dataset");
        dialog.setHeaderText("✦  Buat dataset acak untuk area drone routing");
        styleDialog(dialog);

        ButtonType generateButtonType = new ButtonType("Generate", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(generateButtonType, ButtonType.CANCEL);

        VBox wrapper = new VBox(12);
        wrapper.setPadding(new Insets(10, 6, 6, 6));

        VBox card = new VBox(12);
        card.getStyleClass().add("param-card");

        Label sectionTitle = new Label("Random Dataset Configuration");
        sectionTitle.getStyleClass().add("param-section-title");

        Label sectionSubtitle = new Label("Masukkan ukuran area dan jumlah titik yang ingin dibuat.");
        sectionSubtitle.getStyleClass().add("param-section-subtitle");

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(12);

        Label widthLabel = new Label("Area Width");
        widthLabel.getStyleClass().add("param-label");
        TextField widthField = new TextField(areaWidth != null ? String.valueOf(areaWidth) : "100");
        widthField.getStyleClass().add("param-field");

        Label heightLabel = new Label("Area Height");
        heightLabel.getStyleClass().add("param-label");
        TextField heightField = new TextField(areaHeight != null ? String.valueOf(areaHeight) : "100");
        heightField.getStyleClass().add("param-field");

        Label vertexLabel = new Label("Jumlah Vertex");
        vertexLabel.getStyleClass().add("param-label");
        TextField vertexField = new TextField("20");
        vertexField.getStyleClass().add("param-field");

        widthField.setPrefColumnCount(12);
        heightField.setPrefColumnCount(12);
        vertexField.setPrefColumnCount(12);

        grid.add(widthLabel, 0, 0);
        grid.add(widthField, 1, 0);

        grid.add(heightLabel, 0, 1);
        grid.add(heightField, 1, 1);

        grid.add(vertexLabel, 0, 2);
        grid.add(vertexField, 1, 2);

        Label note = new Label("Dataset akan langsung ditampilkan pada canvas setelah dibuat.");
        note.getStyleClass().add("param-note");

        card.getChildren().addAll(sectionTitle, sectionSubtitle, grid, note);
        wrapper.getChildren().add(card);

        dialog.getDialogPane().setContent(wrapper);

        Button generateButton = (Button) dialog.getDialogPane().lookupButton(generateButtonType);

        generateButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            try {
                double width = Double.parseDouble(widthField.getText().trim());
                double height = Double.parseDouble(heightField.getText().trim());
                int vertexCount = Integer.parseInt(vertexField.getText().trim());

                if (width <= 0 || height <= 0 || vertexCount <= 0) {
                    showError("Input tidak valid", "Area width, area height, dan jumlah vertex harus lebih besar dari 0.");
                    event.consume();
                    return;
                }

                areaWidth = width;
                areaHeight = height;

                canvasManager.setGridSize(width, height);
                canvasManager.generateRandomNodes(vertexCount);

                statusLabel.setText(
                        "Random dataset generated: " + vertexCount +
                                " vertex pada area " + (int) width + " x " + (int) height
                );

                updateReadyStatus();

            } catch (NumberFormatException ex) {
                showError("Format angka salah", "Masukkan angka yang valid untuk area width, area height, dan jumlah vertex.");
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    private void showParameterDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Set Parameters");
        dialog.setHeaderText("⚙  Konfigurasi Drone Routing dan Parthenogenetic Algorithm");
        styleDialog(dialog);

        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        VBox wrapper = new VBox(12);
        wrapper.setPadding(new Insets(10, 6, 6, 6));

        VBox drpCard = new VBox(12);
        drpCard.getStyleClass().add("param-card");

        Label drpTitle = new Label("Drone Routing Parameters");
        drpTitle.getStyleClass().add("param-section-title");

        Label drpSubtitle = new Label("Atur parameter masalah drone routing yang akan divisualisasikan.");
        drpSubtitle.getStyleClass().add("param-section-subtitle");

        GridPane drpGrid = new GridPane();
        drpGrid.setHgap(14);
        drpGrid.setVgap(12);

        TextField depotField = new TextField(depotId != null ? depotId.toString() : "0");
        depotField.getStyleClass().add("param-field");

        TextField stationField = new TextField(stationCount != null ? stationCount.toString() : "1");
        stationField.getStyleClass().add("param-field");

        TextField areaWidthField = new TextField(areaWidth != null ? areaWidth.toString() : "100");
        areaWidthField.getStyleClass().add("param-field");

        TextField areaHeightField = new TextField(areaHeight != null ? areaHeight.toString() : "100");
        areaHeightField.getStyleClass().add("param-field");

        TextField batteryField = new TextField(batteryCapacity != null ? batteryCapacity.toString() : "100");
        batteryField.getStyleClass().add("param-field");

        Label depotLabel = new Label("Depot ID");
        depotLabel.getStyleClass().add("param-label");
        Label stationLabel = new Label("Station Count");
        stationLabel.getStyleClass().add("param-label");
        Label areaWidthLabel = new Label("Area Width");
        areaWidthLabel.getStyleClass().add("param-label");
        Label areaHeightLabel = new Label("Area Height");
        areaHeightLabel.getStyleClass().add("param-label");
        Label batteryLabel = new Label("Battery Capacity");
        batteryLabel.getStyleClass().add("param-label");

        drpGrid.add(depotLabel, 0, 0);
        drpGrid.add(depotField, 1, 0);

        drpGrid.add(stationLabel, 0, 1);
        drpGrid.add(stationField, 1, 1);

        drpGrid.add(areaWidthLabel, 0, 2);
        drpGrid.add(areaWidthField, 1, 2);

        drpGrid.add(areaHeightLabel, 0, 3);
        drpGrid.add(areaHeightField, 1, 3);

        drpGrid.add(batteryLabel, 0, 4);
        drpGrid.add(batteryField, 1, 4);

        drpCard.getChildren().addAll(drpTitle, drpSubtitle, drpGrid);

        VBox pgaCard = new VBox(12);
        pgaCard.getStyleClass().add("param-card");

        Label pgaTitle = new Label("PGA Parameters");
        pgaTitle.getStyleClass().add("param-section-title");

        Label pgaSubtitle = new Label("Atur parameter algoritma untuk proses optimasi.");
        pgaSubtitle.getStyleClass().add("param-section-subtitle");

        GridPane pgaGrid = new GridPane();
        pgaGrid.setHgap(14);
        pgaGrid.setVgap(12);

        TextField populationField = new TextField(populationSize != null ? populationSize.toString() : "100");
        populationField.getStyleClass().add("param-field");

        TextField generationField = new TextField(maxGeneration != null ? maxGeneration.toString() : "100");
        generationField.getStyleClass().add("param-field");


        Label populationLabel = new Label("Population Size");
        populationLabel.getStyleClass().add("param-label");
        Label generationLabel = new Label("Max Generation");
        generationLabel.getStyleClass().add("param-label");
        Label crossoverLabel = new Label("Crossover Rate");
        crossoverLabel.getStyleClass().add("param-label");
        Label mutationLabel = new Label("Mutation Rate");
        mutationLabel.getStyleClass().add("param-label");

        pgaGrid.add(populationLabel, 0, 0);
        pgaGrid.add(populationField, 1, 0);

        pgaGrid.add(generationLabel, 0, 1);
        pgaGrid.add(generationField, 1, 1);


        pgaCard.getChildren().addAll(pgaTitle, pgaSubtitle, pgaGrid);

        wrapper.getChildren().addAll(drpCard, pgaCard);

        dialog.getDialogPane().setContent(wrapper);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveButtonType);

        saveButton.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            try {
                int depot = Integer.parseInt(depotField.getText().trim());
                int station = Integer.parseInt(stationField.getText().trim());
                double width = Double.parseDouble(areaWidthField.getText().trim());
                double height = Double.parseDouble(areaHeightField.getText().trim());
                double battery = Double.parseDouble(batteryField.getText().trim());

                int population = Integer.parseInt(populationField.getText().trim());
                int generation = Integer.parseInt(generationField.getText().trim());

                if (depot < 0) {
                    showError("Input tidak valid", "Depot ID tidak boleh negatif.");
                    event.consume();
                    return;
                }

                if (station < 0) {
                    showError("Input tidak valid", "Station count tidak boleh negatif.");
                    event.consume();
                    return;
                }

                if (width <= 0 || height <= 0 || battery <= 0) {
                    showError("Input tidak valid", "Area width, area height, dan battery capacity harus lebih besar dari 0.");
                    event.consume();
                    return;
                }

                if (population <= 0 || generation <= 0) {
                    showError("Input tidak valid", "Population size dan max generation harus lebih besar dari 0.");
                    event.consume();
                    return;
                }



                depotId = depot;
                stationCount = station;
                areaWidth = width;
                areaHeight = height;
                batteryCapacity = battery;

                populationSize = population;
                maxGeneration = generation;

                canvasManager.setGridSize(areaWidth, areaHeight);
                canvasManager.applyNodeTypes(depotId, stationCount);
                updateReadyStatus();

            } catch (NumberFormatException ex) {
                showError("Format angka salah", "Pastikan semua input diisi dengan angka yang valid.");
                event.consume();
            }
        });

        dialog.showAndWait();
    }

    private void handleRun() {
        try {
            Node[] nodes = canvasManager.getNodes();

            if (nodes == null || nodes.length < 3) {
                showError("Node tidak Valid","Minimal harus ada 3 node!");
                return;
            }

            // ===============================
            // RUN PGA
            // ===============================
            ParthenoGeneticAlgorithm pga = new ParthenoGeneticAlgorithm(this.populationSize, this.maxGeneration);
            pga.setCoordinate(nodes);
            pga.setParameterDRP(nodes, this.batteryCapacity);
            Individu best = pga.run();

            System.out.println("BEST FITNESS = " + best.getFitness());
            System.out.println("BEST DISTANCE = " + best.getTotalDistance());
            System.out.println("BEST ROUTE = " + best.getDecodedRoute());
            // ===============================
            // UPDATE UI
            // ===============================
            statusLabel.setText("Best Fitness: " + best.getFitness() + " | Distance: " + best.getTotalDistance());
            stateLabel.setText("STATE: SOLVED");

            // ===============================
            // VISUALISASI (optional)
            // ===============================
            canvasManager.setBestRoute(best.getDecodedRoute());
            canvasManager.startRouteAnimation();
            // ===============================
            // UPDATE ANALYSIS PANEL
            // ===============================

            // summary
            analysisPanel.setSummary(
                    best.getFitness(),
                    best.getTotalDistance(),
                    best.getTotalEnergy(),
                    best.getRechargeCount(),
                    best.isFeasible(),
                    best.getDecodedRoute().toString()
            );

            // vertices
            analysisPanel.setVertices(nodes);

            // convergence (sementara dummy kalau belum ada history)
            analysisPanel.setConvergenceData(pga.getFitnessHistory());
            showFloatingPlaybackBar();
            btnSpeed1.setSelected(true);
            canvasManager.setAnimationSpeedMultiplier(1.0);
            canvasManager.render();

        } catch (Exception ex) {
            ex.printStackTrace();
            showError("Eror", ex.getMessage());
        }
    }

    private void handleSaveDataset() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Dataset");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );

        File file = chooser.showSaveDialog(root.getScene().getWindow());

        if (file == null) {
            return;
        }

        // pastikan ekstensi .csv
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getAbsolutePath() + ".csv");
        }

        try {
            DatasetUtils.saveToCsv(file, canvasManager.getNodes());
            statusLabel.setText("Dataset saved: " + file.getName());
        } catch (Exception ex) {
            statusLabel.setText("Failed to save dataset");
            ex.printStackTrace();
            showError("Error","Gagal menyimpan dataset");
        }
    }

    private void handleClear() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Clear Canvas");
        confirm.setHeaderText("Hapus semua data?");
        confirm.setContentText("Semua node, route, dan animasi akan dihapus.");

        styleDialog(confirm);

        confirm.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {

                canvasManager.clearAll();

                statusLabel.setText("Canvas cleared.");
                stateLabel.setText("STATE: EMPTY");

            }
        });
    }

    private void updateReadyStatus() {
        boolean problemReady =
                depotId != null &&
                        stationCount != null &&
                        areaWidth != null &&
                        areaHeight != null &&
                        batteryCapacity != null;

        boolean pgaReady =
                populationSize != null &&
                        maxGeneration != null ;

        if (problemReady && pgaReady) {
            stateLabel.setText("STATE: READY   -   ");
            statusLabel.setText("Semua parameter sudah lengkap.");
        } else {
            stateLabel.setText("STATE: NOT READY   -   ");
            statusLabel.setText("Masih ada parameter yang belum lengkap.");
        }
    }

    private void styleDialog(Dialog<?> dialog) {
        DialogPane pane = dialog.getDialogPane();
        pane.getStylesheets().add(
                getClass().getResource("/css/main.css").toExternalForm()
        );
    }

    private void styleErrorDialog(Dialog<?> dialog) {
        styleDialog(dialog);
        dialog.getDialogPane().getStyleClass().add("error-dialog");
    }

    private VBox createLegendBox() {
        VBox legendBox = new VBox(10);
        legendBox.getStyleClass().add("legend-box");

        legendBox.setPickOnBounds(false);
        legendBox.setMouseTransparent(true);

        // penting: jangan biarkan StackPane me-resize penuh
        legendBox.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        legendBox.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        legendBox.setFillWidth(false);

        Label title = new Label("Legend");
        title.getStyleClass().add("legend-title");

        HBox depotItem = createLegendDotItem("Depot", "#00E676");
        HBox customerItem = createLegendDotItem("Customer", "#00E5FF");
        HBox stationItem = createLegendDotItem("Charging Station", "#FFB300");
        HBox trailItem = createLegendTrailItem("Trail");
        HBox droneItem = createLegendDroneItem("Drone");

        legendBox.getChildren().addAll(
                title,
                depotItem,
                customerItem,
                stationItem,
                trailItem,
                droneItem
        );

        return legendBox;
    }

    private HBox createLegendDotItem(String text, String colorHex) {
        Circle dotGlow = new Circle(7);
        dotGlow.setStyle("-fx-fill: rgba(255,255,255,0.10);");

        Circle dot = new Circle(5);
        dot.setStyle("-fx-fill: " + colorHex + "; -fx-stroke: black; -fx-stroke-width: 0.8;");

        StackPane icon = new StackPane(dotGlow, dot);
        icon.setMinSize(18, 18);
        icon.setPrefSize(18, 18);
        icon.setMaxSize(18, 18);

        Label label = new Label(text);
        label.getStyleClass().add("legend-label");

        HBox row = new HBox(10, icon, label);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox createLegendTrailItem(String text) {
        Pane trailPane = new Pane();
        trailPane.setMinSize(28, 14);
        trailPane.setPrefSize(28, 14);
        trailPane.setMaxSize(28, 14);

        Line base = new Line(2, 7, 26, 7);
        base.setStyle("-fx-stroke: rgba(180,180,180,0.28); -fx-stroke-width: 1.0;");

        Line c1a = new Line(8, 4, 12, 7);
        Line c1b = new Line(8, 10, 12, 7);

        Line c2a = new Line(15, 4, 19, 7);
        Line c2b = new Line(15, 10, 19, 7);

        String chevronStyle = "-fx-stroke: rgba(180,180,180,0.55); -fx-stroke-width: 1.4;";
        c1a.setStyle(chevronStyle);
        c1b.setStyle(chevronStyle);
        c2a.setStyle(chevronStyle);
        c2b.setStyle(chevronStyle);

        trailPane.getChildren().addAll(base, c1a, c1b, c2a, c2b);

        Label label = new Label(text);
        label.getStyleClass().add("legend-label");

        HBox row = new HBox(10, trailPane, label);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox createLegendDroneItem(String text) {
        Pane dronePane = new Pane();
        dronePane.setMinSize(28, 20);
        dronePane.setPrefSize(28, 20);
        dronePane.setMaxSize(28, 20);

        Circle glow = new Circle(14, 10, 7);
        glow.setStyle("-fx-fill: rgba(0,229,255,0.14);");

        Circle body = new Circle(14, 10, 4);
        body.setStyle("-fx-fill: #1f2a33; -fx-stroke: black; -fx-stroke-width: 0.8;");

        Circle core = new Circle(14, 10, 1.6);
        core.setStyle("-fx-fill: #00E5FF;");

        Line arm1 = new Line(11, 7, 7, 3);
        Line arm2 = new Line(17, 7, 21, 3);
        Line arm3 = new Line(11, 13, 7, 17);
        Line arm4 = new Line(17, 13, 21, 17);

        String armStyle = "-fx-stroke: #2d3c48; -fx-stroke-width: 1.5;";
        arm1.setStyle(armStyle);
        arm2.setStyle(armStyle);
        arm3.setStyle(armStyle);
        arm4.setStyle(armStyle);

        Circle r1 = new Circle(7, 3, 2.2);
        Circle r2 = new Circle(21, 3, 2.2);
        Circle r3 = new Circle(7, 17, 2.2);
        Circle r4 = new Circle(21, 17, 2.2);

        String rotorStyle = "-fx-fill: transparent; -fx-stroke: rgba(220,230,240,0.75); -fx-stroke-width: 0.9;";
        r1.setStyle(rotorStyle);
        r2.setStyle(rotorStyle);
        r3.setStyle(rotorStyle);
        r4.setStyle(rotorStyle);

        dronePane.getChildren().addAll(glow, arm1, arm2, arm3, arm4, r1, r2, r3, r4, body, core);

        Label label = new Label(text);
        label.getStyleClass().add("legend-label");

        HBox row = new HBox(10, dronePane, label);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private HBox createFloatingPlaybackBar() {
        btnFloatingPause = new Button("⏯");
        btnFloatingPause.getStyleClass().add("floating-control-button");
        btnFloatingPause.setTooltip(new Tooltip("Pause / Resume"));
        btnFloatingPause.setFocusTraversable(false);

        btnFloatingReplay = new Button("↺");
        btnFloatingReplay.getStyleClass().add("floating-control-button");
        btnFloatingReplay.setTooltip(new Tooltip("Replay"));
        btnFloatingReplay.setFocusTraversable(false);

        btnSpeed05 = new ToggleButton("0.5x");
        btnSpeed1 = new ToggleButton("1x");
        btnSpeed2 = new ToggleButton("2x");

        btnSpeed05.getStyleClass().add("floating-speed-button");
        btnSpeed1.getStyleClass().add("floating-speed-button");
        btnSpeed2.getStyleClass().add("floating-speed-button");

        btnSpeed05.setFocusTraversable(false);
        btnSpeed1.setFocusTraversable(false);
        btnSpeed2.setFocusTraversable(false);

        ToggleGroup speedGroup = new ToggleGroup();
        btnSpeed05.setToggleGroup(speedGroup);
        btnSpeed1.setToggleGroup(speedGroup);
        btnSpeed2.setToggleGroup(speedGroup);
        btnSpeed1.setSelected(true);

        btnFloatingPause.setOnAction(e -> canvasManager.pauseRouteAnimation());
        btnFloatingReplay.setOnAction(e -> canvasManager.replayRouteAnimation());

        btnSpeed05.setOnAction(e -> canvasManager.setAnimationSpeedMultiplier(0.5));
        btnSpeed1.setOnAction(e -> canvasManager.setAnimationSpeedMultiplier(1.0));
        btnSpeed2.setOnAction(e -> canvasManager.setAnimationSpeedMultiplier(2.0));

        HBox bar = new HBox(8, btnFloatingPause, btnFloatingReplay, btnSpeed05, btnSpeed1, btnSpeed2);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 12, 8, 12));
        bar.setSpacing(8);

        // Supaya tingginya compact dan tidak membesar mengikuti legend
        bar.setMaxHeight(Region.USE_PREF_SIZE);
        bar.setPrefHeight(46);
        bar.setMinHeight(46);
        bar.setFillHeight(false);
        HBox.setHgrow(bar, Priority.NEVER);

        bar.getStyleClass().add("floating-playback-bar");

        // Default hidden, muncul saat run
        bar.setVisible(false);
        bar.setManaged(false);

        return bar;
    }

    private void showFloatingPlaybackBar() {
        floatingPlaybackBar.setVisible(true);
        floatingPlaybackBar.setManaged(true);
    }

    private void hideFloatingPlaybackBar() {
        floatingPlaybackBar.setVisible(false);
        floatingPlaybackBar.setManaged(false);
    }

    private void toggleAnalysisPanel() {
        analysisVisible = !analysisVisible;

        analysisPanel.setVisible(analysisVisible);
        analysisPanel.setManaged(analysisVisible);

        workspace.requestLayout();
        root.requestLayout();

        System.out.println("Analysis panel visible = " + analysisVisible);
    }

    private String buildRouteText(java.util.List<Integer> route, Node[] nodes) {
        if (route == null || route.isEmpty() || nodes == null || nodes.length == 0) {
            return "-";
        }

        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < route.size(); i++) {
            int idx = route.get(i);

            if (idx < 0 || idx >= nodes.length) {
                if (i > 0) sb.append(" -> ");
                sb.append("?");
                continue;
            }

            Node node = nodes[idx];
            String label;

            if (node.getType() == null) {
                label = "N" + node.getId();
            } else {
                label = switch (node.getType()) {
                    case DEPOT -> "D" + node.getId();
                    case CUSTOMER -> "C" + node.getId();
                    case STATION -> "CS" + node.getId();
                };
            }

            if (i > 0) sb.append(" -> ");
            sb.append(label);
        }

        return sb.toString();
    }
}