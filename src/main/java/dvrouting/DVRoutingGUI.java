package dvrouting;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class DVRoutingGUI extends Application {

    private static final int INFINITY = 16;

    private DistanceVectorSimulator simulator;

    private Stage primaryStage;
    private TextField filePathField;
    private Button stepButton;
    private Button autoRunButton;
    private Button resetButton;
    private TextField nodeAField;
    private TextField nodeBField;
    private TextField costField;
    private Button applyLinkButton;
    private Label cycleLabel;
    private Label statusLabel;
    private Label timeLabel;
    private VBox centerContainer;

    private boolean isStable = false;
    private volatile boolean autoRunning = false;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        primaryStage.setTitle("Distance Vector Routing Simulator");

        BorderPane root = new BorderPane();
        root.setTop(buildTopPanel());

        centerContainer = new VBox(16);
        centerContainer.setPadding(new Insets(16));
        ScrollPane scroll = new ScrollPane(centerContainer);
        scroll.setFitToWidth(true);
        root.setCenter(scroll);

        root.setBottom(buildStatusBar());

        Scene scene = new Scene(root, 1020, 800);
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(720);
        primaryStage.setMinHeight(500);
        primaryStage.show();
    }

    private VBox buildTopPanel() {
        filePathField = new TextField();
        filePathField.setPromptText("Select or type path to topology file...");
        HBox.setHgrow(filePathField, Priority.ALWAYS);

        Button browseBtn = new Button("Browse...");
        browseBtn.setOnAction(event -> browseFile());

        Button loadBtn = new Button("Load");
        loadBtn.setOnAction(event -> loadFile());

        HBox fileRow = new HBox(8, new Label("Topology File:"), filePathField, browseBtn, loadBtn);
        fileRow.setPadding(new Insets(12, 12, 6, 12));
        fileRow.setAlignment(Pos.CENTER_LEFT);

        stepButton = new Button("Step (1 Cycle)");
        stepButton.setDisable(true);
        stepButton.setOnAction(event -> doStep());

        autoRunButton = new Button("Run Until Stable");
        autoRunButton.setDisable(true);
        autoRunButton.setOnAction(event -> doAutoRun());

        resetButton = new Button("Reset");
        resetButton.setDisable(true);
        resetButton.setOnAction(event -> loadFile());

        HBox ctrlRow = new HBox(10,
                stepButton,
                autoRunButton,
                new Separator(Orientation.VERTICAL),
                resetButton);
        ctrlRow.setPadding(new Insets(6, 12, 6, 12));
        ctrlRow.setAlignment(Pos.CENTER_LEFT);

        nodeAField = new TextField();
        nodeAField.setPromptText("Node A");
        nodeAField.setPrefWidth(70);

        nodeBField = new TextField();
        nodeBField.setPromptText("Node B");
        nodeBField.setPrefWidth(70);

        costField = new TextField();
        costField.setPromptText("Cost (16=fail)");
        costField.setPrefWidth(120);

        applyLinkButton = new Button("Apply Link Cost");
        applyLinkButton.setDisable(true);
        applyLinkButton.setOnAction(event -> applyLinkUpdate());

        HBox linkRow = new HBox(8,
                new Label("Adjust Link:"),
                nodeAField,
                nodeBField,
                costField,
                applyLinkButton);
        linkRow.setPadding(new Insets(6, 12, 12, 12));
        linkRow.setAlignment(Pos.CENTER_LEFT);

        VBox panel = new VBox(fileRow, new Separator(), ctrlRow, linkRow);
        panel.setStyle("-fx-background-color: #f0f4f8;"
                + "-fx-border-color: #b0bec8; -fx-border-width: 0 0 1 0;");
        return panel;
    }

    private HBox buildStatusBar() {
        cycleLabel = new Label("Cycle: 0");
        cycleLabel.setFont(Font.font("System", FontWeight.BOLD, 13));

        statusLabel = new Label("Load a topology file to begin");
        statusLabel.setFont(Font.font("System", 13));

        timeLabel = new Label("");
        timeLabel.setFont(Font.font("System", FontWeight.BOLD, 13));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(14,
                cycleLabel,
                new Separator(Orientation.VERTICAL),
                statusLabel,
                spacer,
                timeLabel);
        bar.setPadding(new Insets(8, 15, 8, 15));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle("-fx-background-color: #dde4ec;"
                + "-fx-border-color: #aab4c0; -fx-border-width: 1 0 0 0;");
        return bar;
    }

    private void browseFile() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Open Topology File");
        fc.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Text Files", "*.txt"),
            new FileChooser.ExtensionFilter("All Files", "*.*"));
        File file = fc.showOpenDialog(primaryStage);
        if (file != null) {
            filePathField.setText(file.getAbsolutePath());
            loadFile();
        }
    }

    private void loadFile() {
        String path = filePathField.getText().trim();
        if (path.isEmpty()) {
            showAlert("Please specify a topology file path.");
            return;
        }

        try {
            List<ReadFile.LinkRecord> links = ReadFile.read(path);
            simulator = new DistanceVectorSimulator(links, INFINITY);
            isStable = false;
            autoRunning = false;

            stepButton.setDisable(false);
            autoRunButton.setDisable(false);
            resetButton.setDisable(false);
            applyLinkButton.setDisable(false);

            cycleLabel.setText("Cycle: 0");
            statusLabel.setText("Loaded - press Step or Run Until Stable");
            statusLabel.setTextFill(Color.web("#333333"));
            timeLabel.setText("");
            nodeAField.clear();
            nodeBField.clear();
            costField.clear();

            renderTables();
        } catch (Exception ex) {
            showAlert("Error loading file:\n" + ex.getMessage());
        }
    }

    private void doStep() {
        if (simulator == null || isStable || autoRunning) {
            return;
        }

        boolean changed = simulator.step();
        cycleLabel.setText("Cycle: " + simulator.getCycles());
        renderTables();
        if (!changed) {
            markStable();
        } else {
            statusLabel.setText("Cycle " + simulator.getCycles() + " complete - tables updated");
            statusLabel.setTextFill(Color.web("#333333"));
        }
    }

    private void doAutoRun() {
        if (simulator == null || isStable || autoRunning) {
            return;
        }

        autoRunning = true;
        stepButton.setDisable(true);
        autoRunButton.setDisable(true);
        applyLinkButton.setDisable(true);
        statusLabel.setText("Auto-running...");
        statusLabel.setTextFill(Color.web("#0055cc"));

        Thread worker = new Thread(() -> {
            long wallStart = System.nanoTime();
            boolean stableReached = false;
            int stepsTaken = 0;

            while (stepsTaken < DistanceVectorSimulator.MAX_STEPS) {
                boolean changed = simulator.step();
                stepsTaken++;

                Platform.runLater(() -> {
                    cycleLabel.setText("Cycle: " + simulator.getCycles());
                    renderTables();
                });

                if (!changed) {
                    stableReached = true;
                    break;
                }

                try {
                    Thread.sleep(300);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

            double totalMs = (System.nanoTime() - wallStart) / 1_000_000.0;
            boolean hitStepLimit = !stableReached && stepsTaken >= DistanceVectorSimulator.MAX_STEPS;
            boolean stableReachedFinal = stableReached;
            boolean hitStepLimitFinal = hitStepLimit;
            Platform.runLater(() -> finishAutoRun(stableReachedFinal, hitStepLimitFinal, totalMs));
        });
        worker.setDaemon(true);
        worker.start();
    }

    private void finishAutoRun(boolean stableReached, boolean hitStepLimit, double totalMs) {
        autoRunning = false;
        timeLabel.setText(String.format("Total Time: %.4f ms", totalMs));

        if (stableReached) {
            markStable();
            return;
        }

        isStable = false;
        stepButton.setDisable(false);
        autoRunButton.setDisable(false);
        applyLinkButton.setDisable(false);

        if (hitStepLimit) {
            statusLabel.setText("Stopped at max steps without reaching stable state");
            statusLabel.setTextFill(Color.web("#9c3a00"));
        } else {
            statusLabel.setText("Auto-run stopped before convergence");
            statusLabel.setTextFill(Color.web("#9c3a00"));
        }
    }

    private void markStable() {
        isStable = true;
        autoRunning = false;
        stepButton.setDisable(true);
        autoRunButton.setDisable(true);
        applyLinkButton.setDisable(false);

        statusLabel.setText("STABLE STATE REACHED - Total Cycles: " + simulator.getCycles());
        statusLabel.setTextFill(Color.web("#006600"));
        renderTables();
    }

    private void applyLinkUpdate() {
        if (simulator == null || autoRunning) {
            return;
        }

        try {
            int nodeA = Integer.parseInt(nodeAField.getText().trim());
            int nodeB = Integer.parseInt(nodeBField.getText().trim());
            int cost = Integer.parseInt(costField.getText().trim());

            simulator.updateLinkCost(nodeA, nodeB, cost);
            isStable = false;
            stepButton.setDisable(false);
            autoRunButton.setDisable(false);
            timeLabel.setText("");
            statusLabel.setText("Link updated - continue with Step or Run Until Stable");
            statusLabel.setTextFill(Color.web("#333333"));
            renderTables();
        } catch (NumberFormatException numberFormatException) {
            showAlert("Node A, Node B, and Cost must be integers.");
        } catch (IllegalArgumentException illegalArgumentException) {
            showAlert(illegalArgumentException.getMessage());
        }
    }

    private void renderTables() {
        if (simulator == null) {
            return;
        }

        centerContainer.getChildren().clear();

        List<Integer> ids = new ArrayList<>(simulator.getAllNodeIds());

        centerContainer.getChildren().add(sectionLabel("Distance Vector Tables"));
        centerContainer.getChildren().add(buildDvGrid(ids));

        Separator sep = new Separator();
        sep.setPadding(new Insets(6, 0, 2, 0));
        centerContainer.getChildren().add(sep);

        centerContainer.getChildren().add(sectionLabel("Routing Tables"));
        centerContainer.getChildren().add(buildRoutingGrid(ids));
    }

    private Label sectionLabel(String text) {
        Label lbl = new Label(text);
        lbl.setFont(Font.font("System", FontWeight.BOLD, 14));
        lbl.setTextFill(Color.web("#1a4f8a"));
        lbl.setPadding(new Insets(4, 0, 4, 0));
        return lbl;
    }

    private GridPane buildDvGrid(List<Integer> ids) {
        GridPane grid = makeGrid();

        grid.add(headerCell("Dest \\ Src", 110), 0, 0);
        for (int col = 0; col < ids.size(); col++) {
            grid.add(headerCell("Node " + ids.get(col), 90), col + 1, 0);
        }

        for (int row = 0; row < ids.size(); row++) {
            int destination = ids.get(row);
            grid.add(headerCell("-> " + destination, 110), 0, row + 1);
            for (int col = 0; col < ids.size(); col++) {
                int source = ids.get(col);
                int cost = simulator.getNode(source).getDistanceVector().getOrDefault(destination, INFINITY);
                String value = cost >= INFINITY ? "INF" : String.valueOf(cost);
                grid.add(dataCell(value, source == destination), col + 1, row + 1);
            }
        }

        return grid;
    }

    private GridPane buildRoutingGrid(List<Integer> ids) {
        GridPane grid = makeGrid();

        grid.add(headerCell("Dest \\ Src", 110), 0, 0, 1, 2);
        for (int col = 0; col < ids.size(); col++) {
            grid.add(headerCell("Node " + ids.get(col), 140), col * 2 + 1, 0, 2, 1);
        }

        for (int col = 0; col < ids.size(); col++) {
            grid.add(subHeaderCell("Next Hop"), col * 2 + 1, 1);
            grid.add(subHeaderCell("Cost"), col * 2 + 2, 1);
        }

        for (int row = 0; row < ids.size(); row++) {
            int destination = ids.get(row);
            grid.add(headerCell("-> " + destination, 110), 0, row + 2);
            for (int col = 0; col < ids.size(); col++) {
                int source = ids.get(col);
                Node node = simulator.getNode(source);
                int hop = node.getNextHop().getOrDefault(destination, -1);
                int cost = node.getDistanceVector().getOrDefault(destination, INFINITY);
                boolean highlight = source == destination;

                grid.add(dataCell(hop == -1 ? "-" : String.valueOf(hop), highlight), col * 2 + 1, row + 2);
                grid.add(dataCell(cost >= INFINITY ? "INF" : String.valueOf(cost), highlight), col * 2 + 2, row + 2);
            }
        }

        return grid;
    }

    private GridPane makeGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(1);
        grid.setVgap(1);
        return grid;
    }

    private Label headerCell(String text, double minWidth) {
        Label label = new Label(text);
        label.setMinWidth(minWidth);
        label.setPrefWidth(minWidth);
        label.setAlignment(Pos.CENTER);
        label.setPadding(new Insets(5, 12, 5, 12));
        label.setFont(Font.font("System", FontWeight.BOLD, 12));
        label.setStyle("-fx-background-color: #2c6fad;"
                + "-fx-text-fill: white;"
                + "-fx-border-color: #1e5080; -fx-border-width: 0.5;");
        return label;
    }

    private Label subHeaderCell(String text) {
        Label label = new Label(text);
        label.setMinWidth(70);
        label.setPrefWidth(70);
        label.setAlignment(Pos.CENTER);
        label.setPadding(new Insets(4, 8, 4, 8));
        label.setFont(Font.font("System", FontWeight.BOLD, 11));
        label.setStyle("-fx-background-color: #4a8ecb;"
                + "-fx-text-fill: white;"
                + "-fx-border-color: #2c6fad; -fx-border-width: 0.5;");
        return label;
    }

    private Label dataCell(String text, boolean highlight) {
        Label label = new Label(text);
        label.setMinWidth(70);
        label.setPrefWidth(70);
        label.setAlignment(Pos.CENTER);
        label.setPadding(new Insets(4, 10, 4, 10));
        label.setFont(Font.font("System", 12));
        if (highlight) {
            label.setStyle("-fx-background-color: #c5dcf5;"
                    + "-fx-border-color: #9abcd8; -fx-border-width: 0.5;"
                    + "-fx-font-weight: bold;");
        } else {
            label.setStyle("-fx-background-color: #ffffff;"
                    + "-fx-border-color: #ced5dc; -fx-border-width: 0.5;");
        }
        return label;
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(primaryStage);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}