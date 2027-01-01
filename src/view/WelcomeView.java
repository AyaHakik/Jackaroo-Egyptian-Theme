package view;

import java.util.ArrayList;

import javafx.animation.ScaleTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Screen;
import javafx.util.Duration;

/**
 * Restored original Welcome / Lockscreen layout enhanced with a 4-portrait Ancient Egyptian
 * avatar chooser and warm Papyrus typography.
 */
public class WelcomeView extends StackPane {
    public static final String[] AVATAR_PATHS = {
            "/playerBlue.png",
            "/playerGreen.png",
            "/playerRed.png",
            "/playeryellow.png"
    };

    public static String getEgyptianNameForAvatar(String avatarPath) {
        if ("/playerBlue.png".equals(avatarPath))   return "Nefertiti";
        if ("/playeryellow.png".equals(avatarPath)) return "Cleopatra";
        if ("/playerGreen.png".equals(avatarPath))  return "Ramses";
        if ("/playerRed.png".equals(avatarPath))    return "Tutankhamun";
        return "Pharaoh";
    }

    private static final String DEFAULT_FIELD_STYLE =
            "-fx-background-color: rgba(255,255,255,0.14);"
            + "-fx-text-fill: white;"
            + "-fx-prompt-text-fill: rgba(255,255,255,0.72);"
            + "-fx-background-radius: 15;"
            + "-fx-padding: 8 16 8 16;"
            + "-fx-border-color: #F4D27A;"
            + "-fx-border-width: 2;"
            + "-fx-border-radius: 15;";

    private static final String ERROR_FIELD_STYLE =
            "-fx-background-color: rgba(255,255,255,0.14);"
            + "-fx-text-fill: white;"
            + "-fx-prompt-text-fill: rgba(255,255,255,0.72);"
            + "-fx-background-radius: 15;"
            + "-fx-padding: 8 16 8 16;"
            + "-fx-border-color: #FF4D4D;"
            + "-fx-border-width: 2.5;"
            + "-fx-border-radius: 15;";

    private final TextField nameField;
    private final Button startButton;
    private final Text errorText;
    private final Button muteButton;
    private final Button exitButton;

    private String selectedAvatar = AVATAR_PATHS[0];
    private final ArrayList<StackPane> avatarCards = new ArrayList<>();
    private final ArrayList<Circle> avatarRings = new ArrayList<>();

    public WelcomeView() {
        Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
        double screenWidth = screenBounds.getWidth();
        double screenHeight = screenBounds.getHeight();
        double ratioW = screenWidth / 1920.0;
        double ratioH = screenHeight / 1080.0;

        Image bgImage = new Image(getClass().getResourceAsStream("/background.png"));
        ImageView bgView = new ImageView(bgImage);
        bgView.setPreserveRatio(false);
        bgView.fitWidthProperty().bind(this.widthProperty());
        bgView.fitHeightProperty().bind(this.heightProperty());

        Image jackrooImage = new Image(getClass().getResourceAsStream("/Jackroo.png"));
        ImageView jackrooView = new ImageView(jackrooImage);
        jackrooView.setFitWidth(1220 * ratioW);
        jackrooView.setPreserveRatio(true);
        jackrooView.setTranslateY(-145 * ratioH);

        Text prompt = new Text("Enter your name:");
        prompt.setFont(Font.font("Papyrus", FontWeight.BOLD, Math.max(24, 38 * ratioH)));
        prompt.setFill(Color.WHITE);
        prompt.setEffect(new DropShadow(8, Color.rgb(0, 0, 0, 0.45)));

        nameField = new TextField();
        nameField.setPromptText("Enter your name");
        nameField.setFont(Font.font("Bookman Old Style", FontWeight.BOLD, Math.max(18, 26 * ratioH)));
        nameField.setMaxWidth(420 * ratioW);
        nameField.setAlignment(Pos.CENTER);
        nameField.setStyle(DEFAULT_FIELD_STYLE);

        errorText = new Text("Please enter a valid name");
        errorText.setFont(Font.font("Bookman Old Style", FontWeight.BOLD, 15));
        errorText.setFill(Color.web("#FFE082"));
        errorText.setVisible(false);

        // Avatar selection row
        Text avatarPrompt = new Text("Choose your avatar:");
        avatarPrompt.setFont(Font.font("Papyrus", FontWeight.BOLD, Math.max(20, 28 * ratioH)));
        avatarPrompt.setFill(Color.web("#FFF3CE"));
        avatarPrompt.setEffect(new DropShadow(6, Color.rgb(0, 0, 0, 0.45)));

        double avatarR = Math.max(36, Math.min(52 * ratioH, 54));
        HBox avatarRow = new HBox(22 * ratioW);
        avatarRow.setAlignment(Pos.CENTER);

        for (int i = 0; i < AVATAR_PATHS.length; i++) {
            final String path = AVATAR_PATHS[i];

            Circle ring = new Circle(avatarR + 5);
            ring.setFill(Color.rgb(16, 28, 40, 0.55));
            ring.setStroke(Color.web("#C89B3C"));
            ring.setStrokeWidth(3.0);

            ImageView iv = new ImageView(new Image(getClass().getResourceAsStream(path)));
            iv.setFitWidth(avatarR * 2);
            iv.setFitHeight(avatarR * 2);
            iv.setClip(new Circle(avatarR, avatarR, avatarR));

            StackPane card = new StackPane(ring, iv);
            card.setCursor(Cursor.HAND);
            card.setOnMouseClicked(e -> {
                selectedAvatar = path;
                SoundManager.playCard();
                refreshAvatarSelection();
            });
            card.setOnMouseEntered(e -> {
                if (!selectedAvatar.equals(path)) {
                    ScaleTransition st = new ScaleTransition(Duration.millis(120), card);
                    st.setToX(1.08);
                    st.setToY(1.08);
                    st.play();
                }
            });
            card.setOnMouseExited(e -> {
                if (!selectedAvatar.equals(path)) {
                    ScaleTransition st = new ScaleTransition(Duration.millis(120), card);
                    st.setToX(1.0);
                    st.setToY(1.0);
                    st.play();
                }
            });

            Text charLabel = new Text(getEgyptianNameForAvatar(path));
            charLabel.setFont(Font.font("Papyrus", FontWeight.BOLD, Math.max(13, 17 * ratioH)));
            charLabel.setFill(Color.web("#FFF3CE"));
            charLabel.setEffect(new DropShadow(4, Color.rgb(0, 0, 0, 0.55)));

            VBox avatarSlot = new VBox(5, card, charLabel);
            avatarSlot.setAlignment(Pos.CENTER);

            avatarRings.add(ring);
            avatarCards.add(card);
            avatarRow.getChildren().add(avatarSlot);
        }
        refreshAvatarSelection();

        startButton = new Button("Start Game");
        startButton.setCursor(Cursor.HAND);
        startButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; "
                + "-fx-font-family: 'Papyrus', 'Bookman Old Style', serif; -fx-font-size: 22px; -fx-font-weight: bold; "
                + "-fx-background-radius: 16; -fx-padding: 8 30 8 30;"
                + "-fx-border-color: #E8F5E9; -fx-border-width: 1.5; -fx-border-radius: 16;");

        startButton.setOnMouseEntered(e -> {
            startButton.setScaleX(1.1);
            startButton.setScaleY(1.1);
        });
        startButton.setOnMouseExited(e -> {
            startButton.setScaleX(1.0);
            startButton.setScaleY(1.0);
        });

        VBox nameBox = new VBox(10 * ratioH, prompt, nameField, errorText, avatarPrompt, avatarRow, startButton);
        nameBox.setAlignment(Pos.CENTER);
        nameBox.setTranslateY(195 * ratioH);
        nameBox.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);

        muteButton = new Button(SoundManager.isMuted() ? "Music: OFF" : "Music: ON");
        muteButton.getStyleClass().add("egypt-btn-secondary");
        muteButton.setOnAction(e -> {
            SoundManager.toggleMute();
            muteButton.setText(SoundManager.isMuted() ? "Music: OFF" : "Music: ON");
        });

        exitButton = new Button("Exit");
        exitButton.getStyleClass().add("egypt-btn-secondary");

        HBox topBar = new HBox(10, muteButton, exitButton);
        topBar.setAlignment(Pos.TOP_RIGHT);
        topBar.setPadding(new Insets(14, 18, 0, 0));
        topBar.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);

        this.getChildren().addAll(bgView, jackrooView, nameBox, topBar);
        StackPane.setAlignment(topBar, Pos.TOP_RIGHT);
    }

    private void refreshAvatarSelection() {
        for (int i = 0; i < AVATAR_PATHS.length; i++) {
            boolean isSel = AVATAR_PATHS[i].equals(selectedAvatar);
            Circle ring = avatarRings.get(i);
            StackPane card = avatarCards.get(i);

            if (isSel) {
                ring.setStroke(Color.web("#FFD966"));
                ring.setStrokeWidth(5.0);
                DropShadow egyptGlow = new DropShadow();
                egyptGlow.setColor(Color.web("#F4C430"));
                egyptGlow.setRadius(22);
                egyptGlow.setSpread(0.55);
                ring.setEffect(egyptGlow);
                card.setScaleX(1.14);
                card.setScaleY(1.14);
                card.setOpacity(1.0);
            } else {
                ring.setStroke(Color.web("#2B9E8B"));
                ring.setStrokeWidth(2.6);
                ring.setEffect(null);
                card.setScaleX(0.95);
                card.setScaleY(0.95);
                card.setOpacity(0.84);
            }
        }
    }

    public String getSelectedAvatar() {
        return selectedAvatar;
    }

    public void showValidationError(boolean show) {
        errorText.setVisible(show);
        nameField.setStyle(show ? ERROR_FIELD_STYLE : DEFAULT_FIELD_STYLE);
    }

    public TextField getNameField() {
        return nameField;
    }

    public Button getStartButton() {
        return startButton;
    }

    public Button getExitButton() {
        return exitButton;
    }
}
