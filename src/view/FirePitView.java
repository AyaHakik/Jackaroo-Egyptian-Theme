package view;

import engine.Game;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import model.card.Card;

/**
 * Centered Ancient Egyptian Sunken Fire Pit displaying the top played/discarded card.
 * Non-interactive so clicking it never triggers card selection errors.
 */
public class FirePitView extends StackPane {
    private final Game game;
    private final Rectangle pitFrame;
    private final Label emptyLabel;
    private final double cardWidth;
    private final double cardHeight;
    private CardView topCardView;

    public FirePitView(Game game, double boardSize) {
        this.game = game;
        this.cardWidth = boardSize * 0.125;
        this.cardHeight = cardWidth * 1.44;

        double frameW = cardWidth + 18;
        double frameH = cardHeight + 18;

        pitFrame = new Rectangle(frameW, frameH);
        pitFrame.setArcWidth(14);
        pitFrame.setArcHeight(14);
        pitFrame.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#192938", 0.85)),
                new Stop(1, Color.web("#0D1822", 0.92))));
        pitFrame.setStroke(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#F5D882")),
                new Stop(0.5, Color.web("#B37C24")),
                new Stop(1, Color.web("#F5D882"))));
        pitFrame.setStrokeWidth(2.6);

        DropShadow shadow = new DropShadow(14, Color.rgb(0, 0, 0, 0.55));
        pitFrame.setEffect(shadow);

        emptyLabel = new Label("FIRE PIT");
        emptyLabel.setFont(Font.font("Papyrus", FontWeight.BOLD, Math.max(12, boardSize * 0.02)));
        emptyLabel.setTextFill(Color.web("#F0CE74", 0.85));

        this.setPrefSize(frameW, frameH);
        this.setMinSize(frameW, frameH);
        this.setMaxSize(frameW, frameH);
        this.setAlignment(Pos.CENTER);
        this.setMouseTransparent(true);

        this.getChildren().addAll(pitFrame, emptyLabel);
        refresh();
    }

    public Card getTopCard() {
        Card top = null;
        for (Card c : game.getFirePit()) {
            if (c != null) {
                top = c;
            }
        }
        return top;
    }

    public void refresh() {
        Card topCard = getTopCard();
        if (topCard != null) {
            emptyLabel.setVisible(false);
            if (topCardView == null) {
                topCardView = new CardView(game, topCard, true, false, cardWidth, cardHeight);
                this.getChildren().add(topCardView);
                StackPane.setAlignment(topCardView, Pos.CENTER);
            } else {
                topCardView.setCard(topCard);
            }
        } else {
            if (topCardView != null) {
                this.getChildren().remove(topCardView);
                topCardView = null;
            }
            emptyLabel.setVisible(true);
        }
    }
}
