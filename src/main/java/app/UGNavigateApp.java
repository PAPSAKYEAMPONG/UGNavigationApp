package app;

import data.CSVLoader;
import data.Location;
import graph.Graph;
import algorithms.Dijkstra;
import algorithms.VogelApproximationMethod;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.util.*;

public class UGNavigateApp extends Application {
    private Graph graph;
    private Map<Integer, Location> locations;

    @Override
    public void start(Stage primaryStage) throws Exception {
        // Load data
        CSVLoader loader = new CSVLoader();
        locations = loader.loadNodes("/data/nodes.csv");
        graph = loader.loadGraph("/data/edges.csv", locations);

        // UI Controls for shortest path
        ComboBox<String> startBox = new ComboBox<>();
        ComboBox<String> endBox = new ComboBox<>();
        for (Location loc : locations.values()) {
            startBox.getItems().add(loc.getLabel());
            endBox.getItems().add(loc.getLabel());
        }
        startBox.setEditable(true);
        endBox.setEditable(true);

        Button findBtn = new Button("Find Shortest Route");

        // --- New UI Controls for VAM input ---

        TextArea supplyInput = new TextArea();
        supplyInput.setPromptText("Enter supply vector (comma separated), e.g. 7,9,18");
        supplyInput.setPrefRowCount(1);

        TextArea demandInput = new TextArea();
        demandInput.setPromptText("Enter demand vector (comma separated), e.g. 5,8,7,14");
        demandInput.setPrefRowCount(1);

        TextArea costMatrixInput = new TextArea();
        costMatrixInput.setPromptText("Enter cost matrix rows, each row comma separated. Example:\n19,30,50,10\n70,30,40,60\n40,8,70,20");
        costMatrixInput.setPrefRowCount(6);

        Button vamBtn = new Button("Run Vogel Approximation Method");

        TextArea output = new TextArea();
        output.setEditable(false);
        output.setPrefHeight(350);

        // Event handler for shortest path button (Dijkstra)
        findBtn.setOnAction(e -> {
            String startLabel = startBox.getValue();
            String endLabel = endBox.getValue();
            if (startLabel == null || endLabel == null) {
                output.setText("Please select both start and end locations.");
                return;
            }

            Optional<Location> startLoc = locations.values().stream()
                    .filter(l -> l.getLabel().equals(startLabel))
                    .findFirst();
            Optional<Location> endLoc = locations.values().stream()
                    .filter(l -> l.getLabel().equals(endLabel))
                    .findFirst();

            if (startLoc.isEmpty() || endLoc.isEmpty()) {
                output.setText("One or both locations not found. Make sure selection matches the list.");
                return;
            }

            // Run Dijkstra
            Dijkstra dijkstra = new Dijkstra();
            dijkstra.computeShortestPaths(graph, startLoc.get());
            double distOrTime = dijkstra.getDistances().getOrDefault(endLoc.get(), Double.POSITIVE_INFINITY);

            if (Double.isInfinite(distOrTime)) {
                output.setText("No path found.");
                return;
            }

            // Build output
            List<Location> path = dijkstra.getShortestPathTo(endLoc.get());
            StringBuilder sb = new StringBuilder();
            sb.append("Shortest Path:\n");
            for (Location loc : path) {
                sb.append(loc.getLabel()).append("\n");
            }

            // Compute total distance separately by summing edges along path
            double totalDistanceMeters = computeDistance(path, graph);
            double distKm = totalDistanceMeters / 1000.0;
            sb.append(String.format("\nTotal distance: %.2f km", distKm));

            // Compute travel time along path
            double totalTime = computeTravelTime(path, graph);
            int roundedTime = (int) Math.ceil(totalTime);
            if (roundedTime <= 1) {
                sb.append("\nEstimated travel time: less than 1 minute");
            } else {
                sb.append("\nEstimated travel time: " + roundedTime + " minutes");
            }

            output.setText(sb.toString());
        });

        // Event handler for VAM button
        vamBtn.setOnAction(e -> {
            try {
                int[] supply = parseVector(supplyInput.getText());
                int[] demand = parseVector(demandInput.getText());
                int[][] cost = parseMatrix(costMatrixInput.getText(), supply.length, demand.length);

                VogelApproximationMethod vam = new VogelApproximationMethod(cost, supply, demand);
                vam.solve();

                int[][] allocation = vam.getAllocation();
                int totalCost = vam.getTotalCost();

                StringBuilder sb = new StringBuilder("Vogel Approximation Method Result:\n");
                for (int i = 0; i < allocation.length; i++) {
                    sb.append("Supplier ").append(i).append(": ");
                    for (int j = 0; j < allocation[0].length; j++) {
                        sb.append(allocation[i][j]).append(" ");
                    }
                    sb.append("\n");
                }
                sb.append("Total transportation cost: ").append(totalCost);

                output.setText(sb.toString());
            } catch (Exception ex) {
                output.setText("Error parsing inputs or running VAM:\n" + ex.getMessage());
            }
        });

        // Layout setup

        HBox inputRow = new HBox(10, new Label("Start:"), startBox, new Label("End:"), endBox, findBtn);
        inputRow.setPadding(new Insets(10));

        VBox vamInputs = new VBox(5,
                new Label("VAM Inputs:"),
                new Label("Supply Vector:"), supplyInput,
                new Label("Demand Vector:"), demandInput,
                new Label("Cost Matrix:"), costMatrixInput,
                vamBtn);
        vamInputs.setPadding(new Insets(10));
        vamInputs.setPrefWidth(350);

        VBox mainLeft = new VBox(10, inputRow, output);
        mainLeft.setPadding(new Insets(10));

        HBox root = new HBox(20, mainLeft, vamInputs);
        root.setPadding(new Insets(10));

        Scene scene = new Scene(root, 1100, 500);
        primaryStage.setTitle("UG Navigate - Routing and VAM");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private int[] parseVector(String input) throws Exception {
        String[] parts = input.trim().split(",");
        int[] vector = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            vector[i] = Integer.parseInt(parts[i].trim());
            if (vector[i] < 0) throw new Exception("Supply/demand values must be non-negative");
        }
        return vector;
    }

    private int[][] parseMatrix(String input, int rows, int cols) throws Exception {
        String[] lines = input.trim().split("\n");
        if (lines.length != rows) {
            throw new Exception("Cost matrix row count does not match supply length");
        }
        int[][] matrix = new int[rows][cols];
        for (int r = 0; r < rows; r++) {
            String[] parts = lines[r].trim().split(",");
            if (parts.length != cols) {
                throw new Exception("Cost matrix column count does not match demand length at row " + r);
            }
            for (int c = 0; c < cols; c++) {
                matrix[r][c] = Integer.parseInt(parts[c].trim());
                if (matrix[r][c] < 0) throw new Exception("Cost matrix values must be non-negative");
            }
        }
        return matrix;
    }

    /** Helper method to compute total travel time along the route */
    private double computeTravelTime(List<Location> path, Graph graph) {
        double totalTime = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            int src = path.get(i).getId();
            int dst = path.get(i + 1).getId();
            List<data.Edge> edges = graph.getEdgesFrom(src);
            for (data.Edge e : edges) {
                if (e.getDst() == dst) {
                    totalTime += e.travelTimeMinutes(e.getDefaultSpeedKmph());
                    break;
                }
            }
        }
        return totalTime;
    }

    /** Helper method to compute total distance (in meters) along the route */
    private double computeDistance(List<Location> path, Graph graph) {
        double totalDistance = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            int src = path.get(i).getId();
            int dst = path.get(i + 1).getId();
            List<data.Edge> edges = graph.getEdgesFrom(src);
            for (data.Edge e : edges) {
                if (e.getDst() == dst) {
                    totalDistance += e.getDistanceMeters();
                    break;
                }
            }
        }
        return totalDistance;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
