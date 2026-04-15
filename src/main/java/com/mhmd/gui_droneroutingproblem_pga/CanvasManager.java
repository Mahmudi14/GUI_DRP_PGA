package com.mhmd.gui_droneroutingproblem_pga;

import javafx.beans.value.ChangeListener;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontSmoothingType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javafx.animation.AnimationTimer;

public class CanvasManager {

    private final Canvas canvas;
    private final GraphicsContext gc;
    private final Label zoomLabel;

    // world config
    private double areaWidth = 100;
    private double areaHeight = 100;
    private double unitSize = 20.0; // pixel per 1 unit world
    private double scaleFactor = 2.0; // default 2x

    // viewport transform
    private double translateX = 0;
    private double translateY = 0;
    private double scale = 1.0;

    // dragging state
    private double mouseAnchorX;
    private double mouseAnchorY;
    private boolean draggingCanvas = false;

    // data
    private Node[] nodes = null;

    // route terbaik
    private List<Integer> bestRoute = new ArrayList<>();

    // animasi drone
    private AnimationTimer routeAnimationTimer;
    private boolean animating = false;
    private boolean paused = false;

    private int currentSegmentIndex = 0;   // segmen route yang sedang dilalui
    private double segmentProgress = 0.0;  // 0..1
    private long lastFrameTime = 0L;

    // kecepatan drone dalam world-unit per detik
    private double droneSpeed = 20.0;
    private double animationSpeedMultiplier = 1.0;

    // posisi drone saat ini (pixel world space, bukan screen)
    private double droneX = 0;
    private double droneY = 0;

    public CanvasManager(Canvas canvas, Label zoomLabel) {
        this.canvas = canvas;
        this.gc = canvas.getGraphicsContext2D();
        this.zoomLabel = zoomLabel;
    }



    public void enableInteraction(Region container) {
        ChangeListener<Number> resizeListener = (obs, oldVal, newVal) -> resizeCanvas(container);

        container.widthProperty().addListener(resizeListener);
        container.heightProperty().addListener(resizeListener);

        canvas.setOnMousePressed(this::handleMousePressed);
        canvas.setOnMouseDragged(this::handleMouseDragged);
        canvas.setOnMouseReleased(this::handleMouseReleased);
        canvas.setOnScroll(this::handleMouseScroll);

        canvas.setCursor(Cursor.OPEN_HAND);

        resizeCanvas(container);
    }

    private void resizeCanvas(Region container) {
        double width = container.getWidth();
        double height = container.getHeight();

        if (width <= 0 || height <= 0) {
            return;
        }

        canvas.setWidth(width);
        canvas.setHeight(height);

        fitWorldToView();
    }

    /**
     * Set ukuran area world/grid.
     * Contoh: setGridSize(100, 100)
     */
    public void setGridSize(double areaWidth, double areaHeight) {
        this.areaWidth = Math.max(1, areaWidth);
        this.areaHeight = Math.max(1, areaHeight);
        fitWorldToView();
    }

    /**
     * Opsional: ubah skala pixel per unit.
     */
    public void setUnitSize(double unitSize) {
        this.unitSize = Math.max(1, unitSize);
        fitWorldToView();
    }

    public double getWorldWidth() {
        return areaWidth * unitSize;
    }

    public double getWorldHeight() {
        return areaHeight * unitSize;
    }

    public double screenToWorldX(double screenX) {
        return (screenX - translateX) / scale / unitSize;
    }

    public double screenToWorldY(double screenY) {
        return (screenY - translateY) / scale / unitSize;
    }

    public void fitWorldToView() {
        double viewW = canvas.getWidth();
        double viewH = canvas.getHeight();
        double worldW = getWorldWidth();
        double worldH = getWorldHeight();

        if (viewW <= 0 || viewH <= 0 || worldW <= 0 || worldH <= 0) {
            return;
        }

        double scaleX = viewW / worldW;
        double scaleY = viewH / worldH;

        scale = Math.min(scaleX, scaleY);

        translateX = (viewW - worldW * scale) / 2.0;
        translateY = (viewH - worldH * scale) / 2.0;

        updateZoomLabel();
        render();
    }

    public void resetView() {
        fitWorldToView();
    }

    public void zoomIn() {
        zoomAt(canvas.getWidth() / 2.0, canvas.getHeight() / 2.0, 1.1);
    }

    public void zoomOut() {
        zoomAt(canvas.getWidth() / 2.0, canvas.getHeight() / 2.0, 0.9);
    }

    private void handleMousePressed(MouseEvent event) {
        draggingCanvas = true;
        mouseAnchorX = event.getX();
        mouseAnchorY = event.getY();
        canvas.setCursor(Cursor.CLOSED_HAND);
    }

    private void handleMouseDragged(MouseEvent event) {
        if (!draggingCanvas) return;

        double deltaX = event.getX() - mouseAnchorX;
        double deltaY = event.getY() - mouseAnchorY;

        translateX += deltaX;
        translateY += deltaY;

        mouseAnchorX = event.getX();
        mouseAnchorY = event.getY();

        render();
    }

    private void handleMouseReleased(MouseEvent event) {
        draggingCanvas = false;
        canvas.setCursor(Cursor.OPEN_HAND);
    }

    private void handleMouseScroll(ScrollEvent event) {
        double factor = event.getDeltaY() > 0 ? 1.05 : 0.95;
        zoomAt(event.getX(), event.getY(), factor);
    }

    private void zoomAt(double pivotX, double pivotY, double factor) {
        double oldScale = scale;
        scale *= factor;

        if (scale < 0.05) scale = 0.05;
        if (scale > 20.0) scale = 20.0;

        double appliedFactor = scale / oldScale;

        translateX = pivotX - (pivotX - translateX) * appliedFactor;
        translateY = pivotY - (pivotY - translateY) * appliedFactor;

        updateZoomLabel();
        render();
    }

    private void updateZoomLabel() {
        if (zoomLabel != null) {
            zoomLabel.setText("ZOOM: " + (int) Math.round(scale * 100) + "%");
        }
    }

    public void setNodes(Node[] nodes) {
        if(nodes.length >3 && nodes != null){
            this.nodes = nodes;
            this.bestRoute = new ArrayList<>();
        }
        stopRouteAnimation();
        render();
    }

    public Node[] getNodes() {
        return nodes;
    }

    public void setBestRoute(List<Integer> route) {
        this.bestRoute = route != null ? new ArrayList<>(route) : new ArrayList<>();
        resetAnimation();
        render();
    }

    public void setAnimationSpeedMultiplier(double multiplier) {
        this.animationSpeedMultiplier = multiplier <= 0 ? 1.0 : multiplier;
    }

    public List<Node> generateRandomNodes(int count) {
        Random random = new Random();
        List<Node> generated = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            double x = random.nextDouble() * areaWidth;
            double y = random.nextDouble() * areaHeight;
            generated.add(new Node(i, x, y));
        }

        Node[] node = new Node[generated.size()];

        for (int i = 0; i < node.length; i++) {
            node[i] = generated.get(i);
        }
        setNodes(node);
        applyNodeTypes(0,1);
        return generated;
    }

    public void render() {
        double viewW = canvas.getWidth();
        double viewH = canvas.getHeight();

        gc.setImageSmoothing(true);
        gc.setFontSmoothingType(FontSmoothingType.LCD);
        gc.clearRect(0, 0, viewW, viewH);

        // background viewport
        gc.setFill(Color.valueOf("#1e323d"));
        gc.fillRect(0, 0, viewW, viewH);

        gc.save();
        gc.translate(translateX, translateY);
        gc.scale(scale, scale);

        drawGrid();
        drawOuterBorder();

        // trail dulu di bawah node
        drawAnimatedTrail();

        // node di atas trail
        drawNodes();

        // drone paling atas
        drawAnimatedDrone();

//        drawHintText();

        gc.restore();
    }

    private void drawGrid() {
        double worldW = getWorldWidth();
        double worldH = getWorldHeight();

        // garis horizontal
        for (int i = 0; i <= (int) areaHeight; i++) {
            gc.setLineWidth(0.2);
            gc.setStroke(Color.valueOf("#32454c"));
            if (i % 10 == 0) {
                gc.setLineWidth(0.8);
                gc.setStroke(Color.valueOf("#41555c"));
            }

            double y = i * unitSize;
            gc.strokeLine(0, y, worldW, y);
        }

        // garis vertikal
        for (int j = 0; j <= (int) areaWidth; j++) {
            gc.setLineWidth(0.2);
            gc.setStroke(Color.valueOf("#32454c"));
            if (j % 10 == 0) {
                gc.setLineWidth(0.8);
                gc.setStroke(Color.valueOf("#41555c"));
            }

            double x = j * unitSize;
            gc.strokeLine(x, 0, x, worldH);
        }
    }

    private void drawOuterBorder() {
        gc.setStroke(Color.BLACK);
        gc.setLineWidth(2.5);
        gc.strokeRect(0, 0, getWorldWidth(), getWorldHeight());
    }

    private void drawNodes() {
        if (nodes == null || nodes.length == 0) return;

        gc.setFont(Font.font("Consolas", 10));

        for (Node node : nodes) {
            double px = node.getX() * unitSize;
            double py = node.getY() * unitSize;

            Color coreColor;
            Color glowColor;
            double r;

            if (node.getType() == null) {
                coreColor = Color.web("#00E5FF");
                glowColor = Color.rgb(0, 229, 255, 0.22);
                r = 6 * scaleFactor;
            } else {
                switch (node.getType()) {
                    case DEPOT:
                        coreColor = Color.web("#00E676");      // hijau terang
                        glowColor = Color.rgb(0, 230, 118, 0.22);
                        r = 8 * scaleFactor;
                        break;

                    case STATION:
                        coreColor = Color.web("#FFB300");      // amber/orange
                        glowColor = Color.rgb(255, 179, 0, 0.22);
                        r = 7 * scaleFactor;
                        break;

                    case CUSTOMER:
                    default:
                        coreColor = Color.web("#00E5FF");      // cyan modern
                        glowColor = Color.rgb(0, 229, 255, 0.20);
                        r = 6 * scaleFactor;
                        break;
                }
            }

            // glow luar
            gc.setFill(glowColor);
            gc.fillOval(px - r * 1.8, py - r * 1.8, r * 3.6, r * 3.6);

            // ring luar lembut
            gc.setFill(Color.rgb(255, 255, 255, 0.08));
            gc.fillOval(px - r * 1.15, py - r * 1.15, r * 2.3, r * 2.3);

            // inti node
            gc.setFill(coreColor);
            gc.fillOval(px - r, py - r, r * 2, r * 2);

            // highlight kecil biar terlihat glossy
            gc.setFill(Color.rgb(255, 255, 255, 0.35));
            gc.fillOval(px - r * 0.45, py - r * 0.65, r * 0.7, r * 0.7);

            // outline utama
            gc.setStroke(Color.rgb(10, 10, 10, 0.95));
            gc.setLineWidth(1.0);
            gc.strokeOval(px - r, py - r, r * 2, r * 2);

            // border tipis luar
            gc.setStroke(Color.rgb(255, 255, 255, 0.12));
            gc.setLineWidth(0.6);
            gc.strokeOval(px - r * 1.12, py - r * 1.12, r * 2.24, r * 2.24);

            // badge huruf type
            String badge = "";
            int idxCS = 1;

            if (node.getType() != null) {
                int id = node.getId();

                switch (node.getType()) {
                    case DEPOT:
                        badge = "D";
                        break;

                    case STATION:
                        badge = "CS" + idxCS++;
                        break;

                    case CUSTOMER:
                        badge = "V" + (id);
                        break;
                }
            }

            if (!badge.isEmpty()) {
                gc.setFont(Font.font("Consolas", 9));
                gc.setFill(Color.rgb(255, 255, 255, 0.90));
                gc.fillText(badge, px + (r * scaleFactor)+ 3, py + 3);
            }

            // label koordinat
//            gc.setFont(Font.font("Consolas", 10));
//            gc.setFill(Color.rgb(230, 240, 255, 0.90));
//            String label = String.format("(%.1f, %.1f)", node.getX(), node.getY());
//            gc.fillText(label, px + r + 10, py - r - 2);
        }
    }

//    private void drawHintText() {
//        gc.setFill(Color.rgb(220, 235, 245, 0.70));
//        gc.setFont(Font.font("Consolas", 12));
//        gc.fillText("Scroll: Zoom | Drag: Pan", 12, 20);
//    }

    private void drawDirectedSegmentChevron(double x1, double y1, double x2, double y2, Color color) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double length = Math.sqrt(dx * dx + dy * dy);

        if (length < 1e-6) return;

        double ux = dx / length;
        double uy = dy / length;

        double px = -uy;
        double py = ux;

        double spacing = 10.0;
        double size = 5.0;

        gc.setStroke(color);
        gc.setLineWidth(1.6);

        for (double dist = 10.0; dist < length - 10.0; dist += spacing) {
            double cx = x1 + ux * dist;
            double cy = y1 + uy * dist;

            double ax = cx - ux * size + px * size * 0.7;
            double ay = cy - uy * size + py * size * 0.7;

            double bx = cx;
            double by = cy;

            double cx2 = cx - ux * size - px * size * 0.7;
            double cy2 = cy - uy * size - py * size * 0.7;

            gc.strokeLine(ax, ay, bx, by);
            gc.strokeLine(cx2, cy2, bx, by);
        }
    }

    public void applyNodeTypes(int depotIndex, int stationCount) {
        if (nodes == null || nodes.length == 0) {
            throw new IllegalStateException("Node belum tersedia.");
        }

        if (depotIndex < 0 || depotIndex >= nodes.length) {
            throw new IllegalArgumentException("Index depot tidak valid.");
        }

        if (stationCount < 0 || stationCount >= nodes.length) {
            throw new IllegalArgumentException("Jumlah station tidak valid.");
        }

        int firstStationIndex = nodes.length - stationCount;

        if (depotIndex >= firstStationIndex && stationCount > 0) {
            throw new IllegalStateException("Depot tidak boleh berada pada indeks yang dialokasikan untuk station.");
        }

        for (int i = 0; i < nodes.length; i++) {
            if (i == depotIndex) {
                nodes[i].setType(NodeType.DEPOT);
            } else if (i >= firstStationIndex) {
                nodes[i].setType(NodeType.STATION);
            } else {
                nodes[i].setType(NodeType.CUSTOMER);
            }
        }

        render();
    }

    public void startRouteAnimation() {
        if (bestRoute == null || bestRoute.size() < 2 || nodes == null || nodes.length == 0) {
            return;
        }

        if (routeAnimationTimer == null) {
            routeAnimationTimer = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    if (paused) {
                        lastFrameTime = now;
                        render();
                        return;
                    }

                    if (lastFrameTime == 0L) {
                        lastFrameTime = now;
                        render();
                        return;
                    }

                    double dt = (now - lastFrameTime) / 1_000_000_000.0;
                    lastFrameTime = now;

                    updateDroneAnimation(dt);
                    render();
                }
            };
        }

        animating = true;
        paused = false;
        routeAnimationTimer.start();
    }

    public void pauseRouteAnimation() {
        if (!animating) return;
        paused = !paused;
    }

    public void replayRouteAnimation() {
        resetAnimation();
        startRouteAnimation();
    }

    public void stopRouteAnimation() {
        animating = false;
        paused = false;
        if (routeAnimationTimer != null) {
            routeAnimationTimer.stop();
        }
        lastFrameTime = 0L;
        render();
    }

    private void resetAnimation() {
        currentSegmentIndex = 0;
        segmentProgress = 0.0;
        lastFrameTime = 0L;

        if (bestRoute != null && bestRoute.size() >= 1 && nodes != null && nodes.length > 0) {
            int firstIdx = bestRoute.get(0);
            if (firstIdx >= 0 && firstIdx < nodes.length) {
                droneX = nodes[firstIdx].getX() * unitSize;
                droneY = nodes[firstIdx].getY() * unitSize;
            }
        }
    }

    private void updateDroneAnimation(double dt) {
        if (bestRoute == null || bestRoute.size() < 2 || nodes == null || nodes.length == 0) {
            return;
        }

        if (currentSegmentIndex >= bestRoute.size() - 1) {
            animating = false;
            if (routeAnimationTimer != null) {
                routeAnimationTimer.stop();
            }
            return;
        }

        int fromIdx = bestRoute.get(currentSegmentIndex);
        int toIdx = bestRoute.get(currentSegmentIndex + 1);

        if (fromIdx < 0 || fromIdx >= nodes.length || toIdx < 0 || toIdx >= nodes.length) {
            animating = false;
            if (routeAnimationTimer != null) {
                routeAnimationTimer.stop();
            }
            return;
        }

        Node a = nodes[fromIdx];
        Node b = nodes[toIdx];

        double x1 = a.getX() * unitSize;
        double y1 = a.getY() * unitSize;
        double x2 = b.getX() * unitSize;
        double y2 = b.getY() * unitSize;

        double dx = x2 - x1;
        double dy = y2 - y1;
        double segmentLength = Math.sqrt(dx * dx + dy * dy);

        if (segmentLength < 1e-6) {
            currentSegmentIndex++;
            segmentProgress = 0.0;
            return;
        }

        double moveDistance = droneSpeed * animationSpeedMultiplier * unitSize * dt;
        double progressDelta = moveDistance / segmentLength;

        segmentProgress += progressDelta;

        while (segmentProgress >= 1.0 && currentSegmentIndex < bestRoute.size() - 1) {
            segmentProgress -= 1.0;
            currentSegmentIndex++;

            if (currentSegmentIndex >= bestRoute.size() - 1) {
                Node lastNode = nodes[bestRoute.get(bestRoute.size() - 1)];
                droneX = lastNode.getX() * unitSize;
                droneY = lastNode.getY() * unitSize;

                animating = false;
                if (routeAnimationTimer != null) {
                    routeAnimationTimer.stop();
                }
                return;
            }

            fromIdx = bestRoute.get(currentSegmentIndex);
            toIdx = bestRoute.get(currentSegmentIndex + 1);

            a = nodes[fromIdx];
            b = nodes[toIdx];

            x1 = a.getX() * unitSize;
            y1 = a.getY() * unitSize;
            x2 = b.getX() * unitSize;
            y2 = b.getY() * unitSize;

            dx = x2 - x1;
            dy = y2 - y1;
            segmentLength = Math.sqrt(dx * dx + dy * dy);

            if (segmentLength < 1e-6) {
                segmentProgress = 0.0;
            }
        }

        droneX = x1 + dx * segmentProgress;
        droneY = y1 + dy * segmentProgress;
    }

    private void drawAnimatedTrail() {
        if (bestRoute == null || bestRoute.size() < 2 || nodes == null || nodes.length == 0) {
            return;
        }

        // segmen yang sudah selesai
        for (int i = 0; i < currentSegmentIndex; i++) {
            int fromIdx = bestRoute.get(i);
            int toIdx = bestRoute.get(i + 1);

            if (fromIdx < 0 || fromIdx >= nodes.length || toIdx < 0 || toIdx >= nodes.length) {
                continue;
            }

            Node a = nodes[fromIdx];
            Node b = nodes[toIdx];

            double x1 = a.getX() * unitSize;
            double y1 = a.getY() * unitSize;
            double x2 = b.getX() * unitSize;
            double y2 = b.getY() * unitSize;

            Color trailColor = Color.rgb(180, 180, 180, 0.35);
            drawDirectedSegmentChevron(x1, y1, x2, y2, trailColor);
        }

        // segmen yang sedang ditempuh (partial)
        if (currentSegmentIndex < bestRoute.size() - 1) {
            int fromIdx = bestRoute.get(currentSegmentIndex);
            int toIdx = bestRoute.get(currentSegmentIndex + 1);

            if (fromIdx >= 0 && fromIdx < nodes.length && toIdx >= 0 && toIdx < nodes.length) {
                Node a = nodes[fromIdx];
                Node b = nodes[toIdx];

                double x1 = a.getX() * unitSize;
                double y1 = a.getY() * unitSize;
                double x2 = b.getX() * unitSize;
                double y2 = b.getY() * unitSize;

                double partialX = x1 + (x2 - x1) * segmentProgress;
                double partialY = y1 + (y2 - y1) * segmentProgress;

                Color trailColor = Color.rgb(180, 180, 180, 0.35);
                drawDirectedSegmentChevron(x1, y1, partialX, partialY, trailColor);
            }
        }
    }

    private void drawAnimatedDrone() {
        if (bestRoute == null || bestRoute.isEmpty() || nodes == null || nodes.length == 0) {
            return;
        }

        gc.save();
        gc.translate(droneX, droneY);

        double s = scaleFactor;

        // glow halus
        gc.setFill(Color.rgb(0, 229, 255, 0.16));
        gc.fillOval(-18 * s, -18 * s, 36 * s, 36 * s);

        // bayangan bawah
        gc.setFill(Color.rgb(0, 0, 0, 0.18));
        gc.fillOval(-10 * s, 10 * s, 20 * s, 6 * s);

        // body utama
        gc.setFill(Color.web("#1f2a33"));
        gc.fillRoundRect(-5 * s, -5 * s, 10 * s, 10 * s, 4 * s, 4 * s);

        // outline body
        gc.setStroke(Color.rgb(0, 0, 0, 0.85));
        gc.setLineWidth(1.0 * s);
        gc.strokeRoundRect(-5 * s, -5 * s, 10 * s, 10 * s, 4 * s, 4 * s);

        // core / lampu tengah
        gc.setFill(Color.web("#00E5FF"));
        gc.fillOval(-2.2 * s, -2.2 * s, 4.4 * s, 4.4 * s);

        // highlight kecil
        gc.setFill(Color.rgb(255, 255, 255, 0.35));
        gc.fillOval(-1.2 * s, -1.8 * s, 2.2 * s, 2.2 * s);

        // lengan drone
        gc.setStroke(Color.web("#2d3c48"));
        gc.setLineWidth(2.0 * s);
        gc.strokeLine(-4 * s, -4 * s, -10 * s, -10 * s);
        gc.strokeLine( 4 * s, -4 * s,  10 * s, -10 * s);
        gc.strokeLine(-4 * s,  4 * s, -10 * s,  10 * s);
        gc.strokeLine( 4 * s,  4 * s,  10 * s,  10 * s);

        // hub rotor kecil
        gc.setFill(Color.web("#24313b"));
        gc.fillOval(-11.5 * s, -11.5 * s, 3 * s, 3 * s);
        gc.fillOval(  8.5 * s, -11.5 * s, 3 * s, 3 * s);
        gc.fillOval(-11.5 * s,   8.5 * s, 3 * s, 3 * s);
        gc.fillOval(  8.5 * s,   8.5 * s, 3 * s, 3 * s);

        // rotor
        gc.setStroke(Color.rgb(220, 230, 240, 0.75));
        gc.setLineWidth(1.1 * s);
        gc.strokeOval(-15 * s, -15 * s, 8 * s, 8 * s);
        gc.strokeOval(  7 * s, -15 * s, 8 * s, 8 * s);
        gc.strokeOval(-15 * s,   7 * s, 8 * s, 8 * s);
        gc.strokeOval(  7 * s,   7 * s, 8 * s, 8 * s);

        // blade samar
        gc.setStroke(Color.rgb(255, 255, 255, 0.25));
        gc.setLineWidth(0.8 * s);

        gc.strokeLine(-14 * s, -11 * s, -8 * s, -11 * s);
        gc.strokeLine(-11 * s, -14 * s, -11 * s, -8 * s);

        gc.strokeLine(8 * s, -11 * s, 14 * s, -11 * s);
        gc.strokeLine(11 * s, -14 * s, 11 * s, -8 * s);

        gc.strokeLine(-14 * s, 11 * s, -8 * s, 11 * s);
        gc.strokeLine(-11 * s, 8 * s, -11 * s, 14 * s);

        gc.strokeLine(8 * s, 11 * s, 14 * s, 11 * s);
        gc.strokeLine(11 * s, 8 * s, 11 * s, 14 * s);

        gc.restore();
    }

    public void clearAll() {
        // hapus node
        nodes = new Node[0];

        // hapus route
        bestRoute = null;

        // reset animasi
        currentSegmentIndex = 0;

        // reset drone position
        droneX = 0;
        droneY = 0;

        // redraw
        render();
    }

    public void autoFitGrid() {
        if (nodes == null || nodes.length == 0) {
            return;
        }

        double maxX = 0;
        double maxY = 0;

        for (Node node : nodes) {
            if (node.getX() > maxX) maxX = node.getX();
            if (node.getY() > maxY) maxY = node.getY();
        }

        setGridSize(maxX + 10, maxY + 10);
    }
}