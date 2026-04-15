package com.mhmd.gui_droneroutingproblem_pga;

import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

public class AnalysisPanel extends VBox {

    private final Label fitnessValue;
    private final Label distanceValue;
    private final Label energyValue;
    private final Label rechargeValue;
    private final Label feasibleValue;
    private final TextArea routeArea;

    private final LineChart<Number, Number> convergenceChart;
    private final XYChart.Series<Number, Number> convergenceSeries;

    private final TableView<Node> vertexTable;

    public AnalysisPanel() {
        getStyleClass().add("analysis-panel");
        setPrefWidth(360);
        setMinWidth(320);
        setMaxWidth(420);
        setPadding(new Insets(10));

        TabPane tabPane = new TabPane();
        tabPane.getStyleClass().add("analysis-tabpane");
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        // SUMMARY TAB
        VBox summaryBox = new VBox(10);
        summaryBox.setPadding(new Insets(10));

        Label summaryTitle = new Label("Best Solution Summary");
        summaryTitle.getStyleClass().add("analysis-title");

        fitnessValue = createValueLabel("-");
        distanceValue = createValueLabel("-");
        energyValue = createValueLabel("-");
        rechargeValue = createValueLabel("-");
        feasibleValue = createValueLabel("-");

        GridPaneEx summaryGrid = new GridPaneEx();
        summaryGrid.addRow("Best Fitness", fitnessValue);
        summaryGrid.addRow("Total Distance", distanceValue);
        summaryGrid.addRow("Total Energy", energyValue);
        summaryGrid.addRow("Recharge Count", rechargeValue);
        summaryGrid.addRow("Feasible", feasibleValue);

        Label routeTitle = new Label("Best Route");
        routeTitle.getStyleClass().add("analysis-subtitle");

        routeArea = new TextArea();
        routeArea.setEditable(false);
        routeArea.setWrapText(true);
        routeArea.setPrefRowCount(8);
        routeArea.getStyleClass().add("analysis-textarea");

        VBox.setVgrow(routeArea, Priority.ALWAYS);
        summaryBox.getChildren().addAll(summaryTitle, summaryGrid, routeTitle, routeArea);

        Tab summaryTab = new Tab("Summary", summaryBox);

        // CONVERGENCE TAB
        VBox convergenceBox = new VBox(10);
        convergenceBox.setPadding(new Insets(10));

        Label convergenceTitle = new Label("Convergence");
        convergenceTitle.getStyleClass().add("analysis-title");

        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Generation");

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Fitness");

        convergenceChart = new LineChart<>(xAxis, yAxis);
        convergenceChart.setAnimated(false);
        convergenceChart.setCreateSymbols(false);
        convergenceChart.setLegendVisible(false);
        convergenceChart.getStyleClass().add("analysis-chart");

        convergenceSeries = new XYChart.Series<>();
        convergenceChart.getData().add(convergenceSeries);

        VBox.setVgrow(convergenceChart, Priority.ALWAYS);
        convergenceBox.getChildren().addAll(convergenceTitle, convergenceChart);

        Tab convergenceTab = new Tab("Convergence", convergenceBox);

        // VERTICES TAB
        VBox verticesBox = new VBox(10);
        verticesBox.setPadding(new Insets(10));

        Label verticesTitle = new Label("Vertices");
        verticesTitle.getStyleClass().add("analysis-title");

        vertexTable = new TableView<>();
        vertexTable.getStyleClass().add("analysis-table");

        TableColumn<Node, String> labelCol = new TableColumn<>("Label");
        labelCol.setCellValueFactory(cell -> javafx.beans.binding.Bindings.createStringBinding(() -> {
            Node node = cell.getValue();
            if (node == null) return "";
            if (node.getType() == null) return "N" + node.getId();

            return switch (node.getType()) {
                case DEPOT -> "D" + node.getId();
                case CUSTOMER -> "C" + node.getId();
                case STATION -> "CS" + node.getId();
            };
        }));
        labelCol.setPrefWidth(80);

        TableColumn<Node, String> xCol = new TableColumn<>("X");
        xCol.setCellValueFactory(cell ->
                javafx.beans.binding.Bindings.createStringBinding(
                        () -> String.format("%.2f", cell.getValue().getX())
                )
        );
        xCol.setPrefWidth(90);

        TableColumn<Node, String> yCol = new TableColumn<>("Y");
        yCol.setCellValueFactory(cell ->
                javafx.beans.binding.Bindings.createStringBinding(
                        () -> String.format("%.2f", cell.getValue().getY())
                )
        );
        yCol.setPrefWidth(90);

        TableColumn<Node, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(cell ->
                javafx.beans.binding.Bindings.createStringBinding(() -> {
                    Node node = cell.getValue();
                    return node.getType() == null ? "-" : node.getType().name();
                })
        );
        typeCol.setPrefWidth(100);

        vertexTable.getColumns().addAll(labelCol, xCol, yCol, typeCol);
        VBox.setVgrow(vertexTable, Priority.ALWAYS);

        verticesBox.getChildren().addAll(verticesTitle, vertexTable);

        Tab verticesTab = new Tab("Vertices", verticesBox);

        tabPane.getTabs().addAll(summaryTab, convergenceTab, verticesTab);

        VBox.setVgrow(tabPane, Priority.ALWAYS);
        getChildren().add(tabPane);
    }

    private Label createValueLabel(String value) {
        Label label = new Label(value);
        label.getStyleClass().add("analysis-value");
        return label;
    }

    public void setSummary(double fitness, double distance, double energy, int rechargeCount, boolean feasible, String routeText) {
        fitnessValue.setText(String.format("%.8f", fitness));
        distanceValue.setText(String.format("%.4f", distance));
        energyValue.setText(String.format("%.4f", energy));
        rechargeValue.setText(String.valueOf(rechargeCount));
        feasibleValue.setText(feasible ? "YES" : "NO");
        routeArea.setText(routeText);
    }

    public void setVertices(Node[] nodes) {
        if (nodes == null) {
            vertexTable.setItems(FXCollections.observableArrayList());
            return;
        }
        vertexTable.setItems(FXCollections.observableArrayList(nodes));
    }

    public void setConvergenceData(List<Double> fitnessHistory) {
        convergenceSeries.getData().clear();

        if (fitnessHistory == null || fitnessHistory.isEmpty()) {
            return;
        }

        for (int i = 0; i < fitnessHistory.size(); i++) {
            convergenceSeries.getData().add(new XYChart.Data<>(i + 1, fitnessHistory.get(i)));
        }

        NumberAxis xAxis = (NumberAxis) convergenceChart.getXAxis();
        xAxis.setAutoRanging(false);
        xAxis.setLowerBound(1);
        xAxis.setUpperBound(fitnessHistory.size());
        xAxis.setTickUnit(Math.max(1, Math.ceil(fitnessHistory.size() / 10.0)));

        NumberAxis yAxis = (NumberAxis) convergenceChart.getYAxis();
        yAxis.setAutoRanging(true);
    }

    // helper grid sederhana
    private static class GridPaneEx extends GridPane {
        private int row = 0;

        GridPaneEx() {
            setHgap(12);
            setVgap(10);
        }

        void addRow(String labelText, Label valueLabel) {
            Label label = new Label(labelText);
            label.getStyleClass().add("analysis-label");

            add(label, 0, row);
            add(valueLabel, 1, row);
            row++;
        }
    }
}