package view;

import java.util.Random;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.ParallelTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Screen;
import javafx.util.Duration;
import model.Colour;
import model.player.Player;

/**
 * Ancient Egyptian Pharaoh Victory Screen clearly announcing the winner's name & colour,
 * featuring gold/turquoise/lapis confetti, portrait medallion, Play Again, and Exit buttons.
 */
public class WinningView extends StackPane {
    private final Button playAgainButton;
    private final Button exitButton;
    private Timeline confettiTimeline;

    public WinningView(Player winner) {
        this(winner, null, null);
    }

    public WinningView(Player winner, String winnerAvatarPath, String winnerDisplayName) {
        if (winner == null) {
            throw new IllegalArgumentException("Winner cannot be null");
        }

        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        double w = bounds.getWidth();
        double h = bounds.getHeight();

        // Sandstone Egyptian backdrop tinted with royal twilight
        Image bgImg = new Image(getClass().getResourceAsStream("/backrgoundaya.jpeg"));
        ImageView bgView = new ImageView(bgImg);
        bgView.setPreserveRatio(false);
        bgView.fitWidthProperty().bind(this.widthProperty());
        bgView.fitHeightProperty().bind(this.heightProperty());
        bgView.setOpacity(0.32);

        this.setStyle("-fx-background-color: radial-gradient(center 50% 50%, radius 75%, #1A2F3D, #090F17);");

        // Confetti layer spanning full screen
        Pane confettiLayer = new Pane();
        confettiLayer.setMouseTransparent(true);
        confettiLayer.prefWidthProperty().bind(this.widthProperty());
        confettiLayer.prefHeightProperty().bind(this.heightProperty());
        startConfettiAnimation(confettiLayer, w, h);

        // Winner colour emblem + portrait
        Color winnerColor = GameView.toFxColor(winner.getColour());
        double radius = Math.min(w, h) * 0.11;

        Circle outerHalo = new Circle(radius + 14);
        outerHalo.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0, winnerColor.brighter()),
                new Stop(1, Color.web("#F5D882"))));
        outerHalo.setStroke(Color.web("#FFF2BA"));
        outerHalo.setStrokeWidth(4);
        outerHalo.setEffect(new DropShadow(30, Color.web("#FFD966", 0.85)));

        StackPane medallion = new StackPane(outerHalo);
        ImageView portrait = loadWinnerPortrait(winnerAvatarPath != null ? winnerAvatarPath : defaultPathForColour(winner.getColour()), radius);
        if (portrait != null) {
            medallion.getChildren().add(portrait);
        }

        ScaleTransition entrance = new ScaleTransition(Duration.millis(700), medallion);
        entrance.setFromX(0.1);
        entrance.setFromY(0.1);
        entrance.setToX(1.0);
        entrance.setToY(1.0);
        entrance.setInterpolator(Interpolator.EASE_OUT);
        entrance.play();

        Label crownTitle = new Label("VICTORY OF THE PHARAOH!");
        crownTitle.setFont(Font.font("Papyrus", FontWeight.BOLD, Math.max(28, w * 0.030)));
        crownTitle.setTextFill(Color.web("#F9DF8B"));
        crownTitle.setEffect(new DropShadow(16, Color.BLACK));

        String winnerName = (winnerDisplayName != null && !winnerDisplayName.isEmpty())
                ? winnerDisplayName
                : (winner.getName() != null ? winner.getName() : "Player");
        Label nameLabel = new Label(winnerName + " Wins the Game!");
        nameLabel.setFont(Font.font("Papyrus", FontWeight.BOLD, Math.max(22, w * 0.022)));
        nameLabel.setTextFill(Color.WHITE);

        // Explicit Winner Colour Announcement Badge (Milestone 3 requirement)
        Circle badgeDot = new Circle(8, winnerColor);
        badgeDot.setStroke(Color.WHITE);
        badgeDot.setStrokeWidth(1.5);
        Label colourLabel = new Label("Winning Colour: " + winner.getColour().name());
        colourLabel.setFont(Font.font("Papyrus", FontWeight.BOLD, Math.max(17, w * 0.016)));
        colourLabel.setTextFill(Color.web("#74F0D8"));

        HBox colourBadge = new HBox(10, badgeDot, colourLabel);
        colourBadge.setAlignment(Pos.CENTER);
        colourBadge.setPadding(new Insets(8, 22, 8, 22));
        colourBadge.setMaxWidth(USE_PREF_SIZE);
        colourBadge.setStyle("-fx-background-color: rgba(14, 26, 38, 0.85);"
                + "-fx-border-color: #E8C568; -fx-border-width: 1.8; -fx-border-radius: 18; -fx-background-radius: 18;");

        playAgainButton = new Button("Play Again");
        playAgainButton.getStyleClass().add("start-button");

        exitButton = new Button("Exit Game");
        exitButton.getStyleClass().add("egypt-btn-secondary");
        exitButton.setStyle("-fx-font-size: 16px; -fx-padding: 10 26 10 26;");

        HBox actions = new HBox(18, playAgainButton, exitButton);
        actions.setAlignment(Pos.CENTER);

        VBox card = new VBox(18, crownTitle, medallion, nameLabel, colourBadge, actions);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(34, 48, 34, 48));
        card.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        card.getStyleClass().add("egypt-panel");

        this.getChildren().addAll(bgView, confettiLayer, card);
        StackPane.setAlignment(card, Pos.CENTER);

        SoundManager.playWin();
    }

    private String defaultPathForColour(Colour colour) {
        if (colour == null) return WelcomeView.AVATAR_PATHS[0];
        switch (colour) {
            case BLUE:   return "/playerBlue.png";
            case GREEN:  return "/playerGreen.png";
            case RED:    return "/playerRed.png";
            case YELLOW: return "/playeryellow.png";
            default:     return WelcomeView.AVATAR_PATHS[0];
        }
    }

    private ImageView loadWinnerPortrait(String path, double radius) {
        try {
            Image img = new Image(getClass().getResourceAsStream(path));
            ImageView iv = new ImageView(img);
            iv.setFitWidth(radius * 2);
            iv.setFitHeight(radius * 2);
            iv.setClip(new Circle(radius, radius, radius));
            return iv;
        } catch (Exception e) {
            return null;
        }
    }

    private void startConfettiAnimation(Pane layer, double width, double height) {
        Random rand = new Random();
        Color[] palette = {
                Color.web("#FFD966"), Color.web("#5CE0C8"), Color.web("#F5B041"),
                Color.web("#3498DB"), Color.web("#E74C3C"), Color.web("#FAF0D7")
        };

        confettiTimeline = new Timeline(new KeyFrame(Duration.millis(140), e -> {
            if (layer.getChildren().size() > 140) return;
            Polygon diamond = new Polygon(0.0, -7.0, 6.0, 0.0, 0.0, 7.0, -6.0, 0.0);
            diamond.setFill(palette[rand.nextInt(palette.length)]);
            layer.getChildren().add(diamond);

            double startX = rand.nextDouble() * width;
            TranslateTransition fall = new TranslateTransition(Duration.seconds(2.4 + rand.nextDouble() * 1.4), diamond);
            fall.setFromX(startX);
            fall.setFromY(-15);
            fall.setToX(startX + (rand.nextDouble() - 0.5) * 140);
            fall.setToY(height + 20);

            RotateTransition spin = new RotateTransition(Duration.seconds(2.4), diamond);
            spin.setByAngle(rand.nextBoolean() ? 540 : -540);

            FadeTransition fade = new FadeTransition(Duration.seconds(2.8), diamond);
            fade.setFromValue(0.95);
            fade.setToValue(0.1);

            ParallelTransition pt = new ParallelTransition(fall, spin, fade);
            pt.setOnFinished(ev -> layer.getChildren().remove(diamond));
            pt.play();
        }));
        confettiTimeline.setCycleCount(Animation.INDEFINITE);
        confettiTimeline.play();
    }

    public void stopAnimations() {
        if (confettiTimeline != null) {
            confettiTimeline.stop();
        }
    }

    public Button getPlayAgainButton() {
        return playAgainButton;
    }

    public Button getExitButton() {
        return exitButton;
    }
}
