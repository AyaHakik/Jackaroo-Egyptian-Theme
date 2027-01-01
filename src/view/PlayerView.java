package view;

import engine.Game;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import model.player.Player;

/**
 * Displays an Ancient Egyptian circular player portrait framed with their marble colour,
 * shimmering Pharaoh Gold & Turquoise Faience active-turn glow, NEXT badge, name, and card count.
 */
public class PlayerView extends VBox {
    private final Game game;
    private final Player player;
    private final Circle outerEgyptianHalo;
    private final Circle coloredRing;
    private final Label statusBadge;
    private final Label infoLabel;

    private Timeline pulseTimeline;
    private DropShadow goldGlow;
    private DropShadow turqGlow;

    public PlayerView(Player player, Game game, double avatarRadius, String avatarResourcePath, String displayName) {
        this.game = game;
        this.player = player;

        this.setAlignment(Pos.CENTER);
        this.setSpacing(4);
        this.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);

        Color playerColor = GameView.toFxColor(player.getColour());

        // Outer Egyptian gold & turquoise aura ring
        outerEgyptianHalo = new Circle(avatarRadius + 9);
        outerEgyptianHalo.setFill(Color.rgb(16, 26, 38, 0.85));
        outerEgyptianHalo.setStroke(Color.web("#D4A13E"));
        outerEgyptianHalo.setStrokeWidth(2.4);

        coloredRing = new Circle(avatarRadius + 4);
        coloredRing.setFill(Color.TRANSPARENT);
        coloredRing.setStroke(playerColor);
        coloredRing.setStrokeWidth(3.8);

        StackPane avatarPane = new StackPane(outerEgyptianHalo, coloredRing);
        avatarPane.setAlignment(Pos.CENTER);

        ImageView portrait = loadPortrait(avatarResourcePath, avatarRadius);
        if (portrait != null) {
            avatarPane.getChildren().add(portrait);
        } else {
            Circle fallback = new Circle(avatarRadius, playerColor);
            avatarPane.getChildren().add(fallback);
        }

        Label nameLabel = new Label(displayName != null ? displayName : player.getName());
        nameLabel.getStyleClass().add("player-name");

        Circle colorDot = new Circle(4.8, playerColor);
        colorDot.setStroke(Color.web("#F7E3AA"));
        colorDot.setStrokeWidth(1.0);

        infoLabel = new Label();
        infoLabel.setStyle("-fx-font-family: 'Bookman Old Style', serif; -fx-text-fill: #F5E7C6; -fx-font-size: 11.5px; -fx-font-weight: bold;");

        HBox subRow = new HBox(5, colorDot, infoLabel);
        subRow.setAlignment(Pos.CENTER);
        subRow.setStyle("-fx-background-color: rgba(14, 24, 36, 0.82); -fx-background-radius: 7; -fx-padding: 2 8 2 8;");

        statusBadge = new Label("NEXT");
        statusBadge.getStyleClass().add("next-badge");

        this.getChildren().addAll(avatarPane, nameLabel, subRow, statusBadge);
        refresh();
    }

    private ImageView loadPortrait(String resource, double radius) {
        if (resource == null) return null;
        try {
            Image img = new Image(getClass().getResourceAsStream(resource));
            ImageView iv = new ImageView(img);
            iv.setFitWidth(radius * 2);
            iv.setFitHeight(radius * 2);
            iv.setPreserveRatio(false);
            iv.setClip(new Circle(radius, radius, radius));
            return iv;
        } catch (Exception e) {
            return null;
        }
    }

    public boolean isActive() {
        return game.getActivePlayerColour() == player.getColour();
    }

    public boolean isNext() {
        return game.getNextPlayerColour() == player.getColour();
    }

    public void refresh() {
        int cardsLeft = player.getHand().size();
        infoLabel.setText(player.getColour().name() + " | " + cardsLeft + (cardsLeft == 1 ? " card" : " cards"));

        statusBadge.getStyleClass().removeAll("next-badge", "active-badge");
        if (isActive()) {
            statusBadge.setText("ACTIVE TURN");
            statusBadge.getStyleClass().add("active-badge");
            statusBadge.setOpacity(1.0);
            startEgyptianPulseEffect();
        } else if (isNext()) {
            statusBadge.setText("NEXT");
            statusBadge.getStyleClass().add("next-badge");
            statusBadge.setOpacity(1.0);
            stopEgyptianPulseEffect();
        } else {
            statusBadge.setOpacity(0.0);
            stopEgyptianPulseEffect();
        }
    }

    /**
     * Active player glow using a cohesive Ancient Egyptian palette:
     * shimmering Pharaoh Gold (#F4C430) layered with Egyptian Turquoise Faience (#2EC4B6) & Amber (#D4881E).
     */
    private void startEgyptianPulseEffect() {
        if (pulseTimeline != null && pulseTimeline.getStatus() == Animation.Status.RUNNING) {
            return;
        }
        goldGlow = new DropShadow();
        goldGlow.setColor(Color.web("#F4C430", 0.92));
        goldGlow.setRadius(24);
        goldGlow.setSpread(0.50);

        turqGlow = new DropShadow();
        turqGlow.setColor(Color.web("#2EC4B6", 0.78));
        turqGlow.setRadius(18);
        turqGlow.setSpread(0.38);
        goldGlow.setInput(turqGlow);

        outerEgyptianHalo.setStroke(Color.web("#FFE27A"));
        outerEgyptianHalo.setEffect(goldGlow);

        pulseTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(outerEgyptianHalo.strokeWidthProperty(), 3.2, Interpolator.EASE_BOTH),
                        new KeyValue(outerEgyptianHalo.strokeProperty(), Color.web("#F4C430"), Interpolator.EASE_BOTH),
                        new KeyValue(goldGlow.radiusProperty(), 18, Interpolator.EASE_BOTH),
                        new KeyValue(turqGlow.radiusProperty(), 12, Interpolator.EASE_BOTH)),
                new KeyFrame(Duration.millis(800),
                        new KeyValue(outerEgyptianHalo.strokeWidthProperty(), 6.2, Interpolator.EASE_BOTH),
                        new KeyValue(outerEgyptianHalo.strokeProperty(), Color.web("#4EEAD0"), Interpolator.EASE_BOTH),
                        new KeyValue(goldGlow.radiusProperty(), 32, Interpolator.EASE_BOTH),
                        new KeyValue(turqGlow.radiusProperty(), 24, Interpolator.EASE_BOTH))
        );
        pulseTimeline.setAutoReverse(true);
        pulseTimeline.setCycleCount(Animation.INDEFINITE);
        pulseTimeline.play();
    }

    private void stopEgyptianPulseEffect() {
        if (pulseTimeline != null) {
            pulseTimeline.stop();
        }
        outerEgyptianHalo.setStroke(Color.web("#D4A13E"));
        outerEgyptianHalo.setStrokeWidth(2.4);
        outerEgyptianHalo.setEffect(null);
    }
}
