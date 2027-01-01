package view;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import engine.Game;
import engine.board.Cell;
import engine.board.SafeZone;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PathTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.scene.Cursor;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.QuadCurveTo;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;
import model.Colour;
import model.player.Marble;
import model.player.Player;

/**
 * Pure-View marble rendering & animation layer decoupled from model.player.Marble.
 * Handles 3D Egyptian jewel marble rendering, smooth parabolic hop animations,
 * ordered marble selection (for Seven split / Jack swap), and golden playable-marble highlights.
 */
public class MarblesView extends Pane {
    private final Game game;
    private final BoardView boardView;
    private final double marbleRadius;

    private final Map<Marble, StackPane> marbleNodes = new HashMap<>();
    private final Map<Marble, Circle> marbleBodies = new HashMap<>();
    private final Map<Marble, Circle> highlightRings = new HashMap<>();
    private final Map<Marble, Timeline> ringPulses = new HashMap<>();
    private final Map<Marble, Text> orderBadges = new HashMap<>();
    private final Map<Marble, Pair> previousPositions = new HashMap<>();

    private final ArrayList<Marble> selectedMarbles = new ArrayList<>();
    private final Set<Marble> playableMarbles = new HashSet<>();

    private Consumer<Marble> onMarbleClicked;

    public MarblesView(Game game, BoardView boardView) {
        this.game = game;
        this.boardView = boardView;
        this.marbleRadius = boardView.getPitRadius() * 0.94;

        double size = boardView.getBoardSize();
        this.setPrefSize(size, size);
        this.setMinSize(size, size);
        this.setMaxSize(size, size);
        this.setPickOnBounds(false);

        initAllMarbleNodes();
    }

    public void setOnMarbleClicked(Consumer<Marble> handler) {
        this.onMarbleClicked = handler;
    }

    private void initAllMarbleNodes() {
        for (Player p : game.getPlayers()) {
            for (Marble m : p.getMarbles()) {
                createMarbleNode(m);
            }
        }
    }

    private StackPane getOrCreateNode(Marble m) {
        StackPane node = marbleNodes.get(m);
        if (node == null) {
            node = createMarbleNode(m);
        }
        return node;
    }

    private StackPane createMarbleNode(Marble marble) {
        Color baseColor = getMarbleJewelColor(marble.getColour());

        RadialGradient gemGradient = new RadialGradient(
                315, 0.28, 0.34, 0.30, 0.85, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.WHITE),
                new Stop(0.22, baseColor.brighter().brighter()),
                new Stop(0.62, baseColor),
                new Stop(1.0, baseColor.darker().darker())
        );

        Circle body = new Circle(marbleRadius);
        body.setFill(gemGradient);
        body.setStroke(Color.web("#FFF3D0", 0.55));
        body.setStrokeWidth(1.0);

        DropShadow shadow = new DropShadow();
        shadow.setRadius(6);
        shadow.setOffsetY(2);
        shadow.setColor(Color.rgb(0, 0, 0, 0.55));
        body.setEffect(shadow);

        // Egyptian Gold & Turquoise pulsing halo shown when marble is a valid target
        Circle halo = new Circle(marbleRadius * 1.44);
        halo.setFill(Color.TRANSPARENT);
        halo.setStroke(Color.web("#F4C430"));
        halo.setStrokeWidth(2.6);
        halo.setVisible(false);
        halo.setMouseTransparent(true);

        // Selection order number ("1" or "2") useful when splitting Seven
        Text badge = new Text("");
        badge.setFont(Font.font("Papyrus", FontWeight.BOLD, Math.max(10, marbleRadius * 1.08)));
        badge.setFill(Color.WHITE);
        badge.setStroke(Color.web("#1A1206"));
        badge.setStrokeWidth(0.7);
        badge.setVisible(false);
        badge.setMouseTransparent(true);

        StackPane container = new StackPane(halo, body, badge);
        container.setPickOnBounds(false);
        container.setCursor(Cursor.HAND);

        container.setOnMouseEntered(e -> {
            if (isActionable(marble) && !selectedMarbles.contains(marble)) {
                ScaleTransition st = new ScaleTransition(Duration.millis(120), body);
                st.setToX(1.2);
                st.setToY(1.2);
                st.play();
            }
        });

        container.setOnMouseExited(e -> {
            if (!selectedMarbles.contains(marble)) {
                ScaleTransition st = new ScaleTransition(Duration.millis(120), body);
                st.setToX(1.0);
                st.setToY(1.0);
                st.play();
            }
        });

        container.setOnMouseClicked(e -> {
            if (onMarbleClicked != null) {
                onMarbleClicked.accept(marble);
            }
        });

        marbleNodes.put(marble, container);
        marbleBodies.put(marble, body);
        highlightRings.put(marble, halo);
        orderBadges.put(marble, badge);
        return container;
    }

    private boolean isActionable(Marble m) {
        return game.getBoard().getActionableMarbles().contains(m);
    }

    public ArrayList<Marble> getSelectedMarbles() {
        return new ArrayList<>(selectedMarbles);
    }

    public boolean toggleSelection(Marble marble) {
        if (selectedMarbles.contains(marble)) {
            selectedMarbles.remove(marble);
            refreshSelectionVisuals();
            return true;
        }
        if (selectedMarbles.size() >= 2) {
            return false;
        }
        selectedMarbles.add(marble);
        refreshSelectionVisuals();
        return true;
    }

    public void clearSelections() {
        selectedMarbles.clear();
        refreshSelectionVisuals();
    }

    public void setPlayableMarbles(List<Marble> marbles) {
        playableMarbles.clear();
        if (marbles != null) {
            for (Marble m : marbles) {
                if (m != null) playableMarbles.add(m);
            }
        }
        refreshPlayableHalos();
    }

    private void refreshPlayableHalos() {
        for (Map.Entry<Marble, Circle> entry : highlightRings.entrySet()) {
            Marble m = entry.getKey();
            Circle halo = entry.getValue();
            Timeline existing = ringPulses.remove(m);
            if (existing != null) existing.stop();

            if (playableMarbles.contains(m)) {
                halo.setVisible(true);
                halo.setScaleX(1.0);
                halo.setScaleY(1.0);
                Timeline pulse = new Timeline(
                        new KeyFrame(Duration.ZERO,
                                new KeyValue(halo.scaleXProperty(), 0.96, Interpolator.EASE_BOTH),
                                new KeyValue(halo.scaleYProperty(), 0.96, Interpolator.EASE_BOTH),
                                new KeyValue(halo.strokeProperty(), Color.web("#F4C430"), Interpolator.EASE_BOTH),
                                new KeyValue(halo.opacityProperty(), 0.72)),
                        new KeyFrame(Duration.millis(550),
                                new KeyValue(halo.scaleXProperty(), 1.20, Interpolator.EASE_BOTH),
                                new KeyValue(halo.scaleYProperty(), 1.20, Interpolator.EASE_BOTH),
                                new KeyValue(halo.strokeProperty(), Color.web("#3EE5C8"), Interpolator.EASE_BOTH),
                                new KeyValue(halo.opacityProperty(), 1.0))
                );
                pulse.setAutoReverse(true);
                pulse.setCycleCount(Animation.INDEFINITE);
                pulse.play();
                ringPulses.put(m, pulse);
            } else {
                halo.setVisible(false);
            }
        }
    }

    public void refreshSelectionVisuals() {
        for (Map.Entry<Marble, Circle> entry : marbleBodies.entrySet()) {
            Marble m = entry.getKey();
            Circle body = entry.getValue();
            Text badge = orderBadges.get(m);
            int selIdx = selectedMarbles.indexOf(m);

            if (selIdx >= 0) {
                body.setScaleX(1.3);
                body.setScaleY(1.3);
                body.setStroke(Color.web("#FFF2A6"));
                body.setStrokeWidth(2.6);

                DropShadow glow = new DropShadow();
                glow.setColor(Color.web("#F4C430"));
                glow.setRadius(18);
                glow.setSpread(0.55);
                DropShadow turq = new DropShadow();
                turq.setColor(Color.web("#2EC4B6", 0.8));
                turq.setRadius(12);
                turq.setSpread(0.35);
                glow.setInput(turq);
                body.setEffect(glow);

                badge.setText(String.valueOf(selIdx + 1));
                badge.setVisible(selectedMarbles.size() >= 1);
            } else {
                body.setScaleX(1.0);
                body.setScaleY(1.0);
                body.setStroke(Color.web("#FFF3D0", 0.55));
                body.setStrokeWidth(1.0);

                DropShadow shadow = new DropShadow();
                shadow.setRadius(6);
                shadow.setOffsetY(2);
                shadow.setColor(Color.rgb(0, 0, 0, 0.55));
                body.setEffect(shadow);

                badge.setVisible(false);
            }
        }
    }

    public void update() {
        this.getChildren().clear();

        ArrayList<Cell> trackCells = game.getBoard().getTrack();
        ArrayList<SafeZone> safeZones = game.getBoard().getSafeZones();
        ArrayList<Player> players = game.getPlayers();

        // 1) Home zones
        for (int i = 0; i < players.size(); i++) {
            ArrayList<Marble> homeMarbles = players.get(i).getMarbles();
            for (int j = 0; j < homeMarbles.size() && j < 4; j++) {
                Marble m = homeMarbles.get(j);
                if (m == null) continue;
                placeMarble(m, boardView.homeIndexToPoint.get(i).get(j));
            }
        }

        // 2) Main 100-cell track
        for (int i = 0; i < trackCells.size(); i++) {
            Marble m = trackCells.get(i).getMarble();
            if (m == null) continue;
            placeMarble(m, boardView.indexToPoint.get(i));
        }

        // 3) Safe zones
        for (int i = 0; i < safeZones.size(); i++) {
            ArrayList<Cell> cells = safeZones.get(i).getCells();
            for (int j = 0; j < cells.size(); j++) {
                Marble m = cells.get(j).getMarble();
                if (m == null) continue;
                placeMarble(m, boardView.safeZoneIndexToPoint.get(i).get(j));
            }
        }

        // Drop any selected marble that is no longer actionable (e.g. captured)
        ArrayList<Marble> actionable = game.getBoard().getActionableMarbles();
        selectedMarbles.removeIf(m -> !actionable.contains(m));
        refreshSelectionVisuals();
        refreshPlayableHalos();
    }

    private void placeMarble(Marble marble, Pair newPos) {
        StackPane node = getOrCreateNode(marble);
        double half = marbleRadius * 1.45;
        node.setPrefSize(half * 2, half * 2);

        // Stop any running animation before re-positioning
        Object prevAnim = node.getProperties().remove("anim");
        if (prevAnim instanceof Animation) {
            ((Animation) prevAnim).stop();
        }
        node.setTranslateX(0);
        node.setTranslateY(0);

        Pair oldPos = previousPositions.get(marble);
        this.getChildren().add(node);

        if (oldPos != null && (Math.hypot(oldPos.x - newPos.x, oldPos.y - newPos.y) > 1.5)) {
            // Set layout origin to (0,0) during path animation, then snap cleanly on finish
            node.setLayoutX(0);
            node.setLayoutY(0);

            double dist = Math.hypot(newPos.x - oldPos.x, newPos.y - oldPos.y);
            double arcLift = Math.min(75, Math.max(24, dist * 0.35));
            double ctrlX = (oldPos.x + newPos.x) / 2.0;
            double ctrlY = Math.min(oldPos.y, newPos.y) - arcLift;

            Path path = new Path(
                    new MoveTo(oldPos.x, oldPos.y),
                    new QuadCurveTo(ctrlX, ctrlY, newPos.x, newPos.y)
            );

            PathTransition pt = new PathTransition(Duration.millis(480), path, node);
            pt.setInterpolator(Interpolator.EASE_BOTH);

            ScaleTransition hopUp = new ScaleTransition(Duration.millis(240), node);
            hopUp.setFromX(1.0);
            hopUp.setFromY(1.0);
            hopUp.setToX(1.22);
            hopUp.setToY(1.22);
            hopUp.setAutoReverse(true);
            hopUp.setCycleCount(2);

            ParallelTransition anim = new ParallelTransition(pt, hopUp);
            anim.setOnFinished(ev -> {
                node.setTranslateX(0);
                node.setTranslateY(0);
                node.setScaleX(1.0);
                node.setScaleY(1.0);
                node.setLayoutX(newPos.x - half);
                node.setLayoutY(newPos.y - half);
            });
            node.getProperties().put("anim", anim);
            anim.play();
        } else {
            node.setLayoutX(newPos.x - half);
            node.setLayoutY(newPos.y - half);
        }

        previousPositions.put(marble, newPos);
    }

    private Color getMarbleJewelColor(Colour colour) {
        switch (colour) {
            case RED:    return Color.web("#D62828");
            case BLUE:   return Color.web("#1D5FD6");
            case GREEN:  return Color.web("#169C46");
            case YELLOW: return Color.web("#E0A800");
            default:     return Color.GRAY;
        }
    }
}
