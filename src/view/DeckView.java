package view;

import engine.Game;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import model.card.Deck;

/**
 * Displays the remaining face-down Bastet deck stack using Deck.getPoolSize()
 * (keeping Deck.cardsPool properly private and hiding all deck card faces).
 */
public class DeckView extends VBox {
    private static final int MAX_VISIBLE_STACK = 6;
    private static final double X_OFFSET = 2.0;
    private static final double Y_OFFSET = 2.2;

    private final StackPane stackPane;
    private final Label countLabel;
    private final Image cardBack;
    private final double cardWidth;
    private final double cardHeight;

    public DeckView(Game game, double cardWidth, double cardHeight) {
        this.cardWidth = cardWidth;
        this.cardHeight = cardHeight;
        this.cardBack = new Image(getClass().getResourceAsStream("/deckone.png"));

        this.stackPane = new StackPane();
        this.stackPane.setAlignment(Pos.CENTER);
        this.stackPane.setPrefSize(cardWidth + 18, cardHeight + 18);

        this.countLabel = new Label();
        this.countLabel.getStyleClass().add("deck-count-badge");

        this.setAlignment(Pos.CENTER);
        this.setSpacing(6);
        this.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        this.setMouseTransparent(true);
        this.getChildren().addAll(stackPane, countLabel);
        refresh();
    }

    public void refresh() {
        int remaining = Deck.getPoolSize();
        int layers = Math.min(MAX_VISIBLE_STACK, remaining);

        stackPane.getChildren().clear();
        for (int i = layers - 1; i >= 0; i--) {
            ImageView iv = new ImageView(cardBack);
            iv.setFitWidth(cardWidth);
            iv.setFitHeight(cardHeight);
            iv.setPreserveRatio(true);
            iv.setTranslateX(i * X_OFFSET);
            iv.setTranslateY(-i * Y_OFFSET);
            if (i == 0) {
                iv.setEffect(new DropShadow(10, Color.rgb(0, 0, 0, 0.55)));
            }
            stackPane.getChildren().add(iv);
        }
        countLabel.setText("Deck: " + remaining);
    }
}
