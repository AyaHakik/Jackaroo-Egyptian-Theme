package view;

import engine.Game;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import model.Colour;
import model.card.Card;
import model.card.standard.Standard;

/**
 * Ancient Egyptian Papyrus & Gold Scroll HUD showing:
 * - Current active player & next player in turn order
 * - Live action feed (what is currently happening in the game)
 * - Detailed inspector for hovered or selected card (name, rank, suit, action)
 */
public class DetailsView extends VBox {
    private final Game game;
    private final PlayerViews playerViews;
    private final Circle activeDot;
    private final Label activeLabel;
    private final Circle nextDot;
    private final Label nextLabel;
    private final Label actionLogLabel;
    private final Label cardTitleLabel;
    private final Label cardDescLabel;

    public DetailsView(Game game, PlayerViews playerViews, double panelWidth) {
        this.game = game;
        this.playerViews = playerViews;
        this.getStyleClass().add("egypt-panel");
        this.setPadding(new Insets(12, 14, 12, 14));
        this.setSpacing(7);
        this.setPrefWidth(panelWidth);
        this.setMaxWidth(panelWidth);
        this.setMaxHeight(USE_PREF_SIZE);

        Label header = new Label("ROYAL CHRONICLE");
        header.getStyleClass().add("egypt-title");

        activeDot = new Circle(6);
        activeLabel = new Label();
        activeLabel.getStyleClass().add("egypt-body");
        activeLabel.setWrapText(true);
        HBox activeRow = new HBox(7, activeDot, activeLabel);
        activeRow.setAlignment(Pos.CENTER_LEFT);

        nextDot = new Circle(5);
        nextLabel = new Label();
        nextLabel.setStyle("-fx-text-fill: #CBBF9F; -fx-font-size: 12px;");
        nextLabel.setWrapText(true);
        HBox nextRow = new HBox(7, nextDot, nextLabel);
        nextRow.setAlignment(Pos.CENTER_LEFT);

        Separator sep1 = new Separator();
        sep1.setOpacity(0.35);

        actionLogLabel = new Label("Your turn! Pick a card & marble(s), then press Play.");
        actionLogLabel.getStyleClass().add("egypt-accent");
        actionLogLabel.setWrapText(true);

        Separator sep2 = new Separator();
        sep2.setOpacity(0.35);

        cardTitleLabel = new Label("Card Scroll");
        cardTitleLabel.getStyleClass().add("egypt-title");
        cardTitleLabel.setStyle("-fx-font-family: 'Papyrus', 'Bookman Old Style', serif; -fx-font-size: 15px; -fx-text-fill: #F6D87E;");

        cardDescLabel = new Label("Hover or click any card in your hand to inspect its power.");
        cardDescLabel.setStyle("-fx-font-family: 'Bookman Old Style', serif; -fx-text-fill: #EFE5CE; -fx-font-size: 12.5px;");
        cardDescLabel.setWrapText(true);

        this.getChildren().addAll(header, activeRow, nextRow, sep1, actionLogLabel, sep2, cardTitleLabel, cardDescLabel);
        refresh();
    }

    private String findDisplayNameByColour(Colour colour) {
        for (int i = 0; i < game.getPlayers().size(); i++) {
            if (game.getPlayers().get(i).getColour() == colour) {
                return playerViews != null
                        ? playerViews.getDisplayNameForPlayerIndex(i)
                        : game.getPlayers().get(i).getName();
            }
        }
        return game.getPlayers().get(0).getName();
    }

    public void refresh() {
        Colour activeCol = game.getActivePlayerColour();
        Colour nextCol = game.getNextPlayerColour();
        String activeName = findDisplayNameByColour(activeCol);
        String nextName = findDisplayNameByColour(nextCol);

        activeDot.setFill(GameView.toFxColor(activeCol));
        activeDot.setStroke(Color.web("#F5D98E"));
        activeLabel.setText("Turn: " + activeName + " (" + activeCol.name() + ")");

        nextDot.setFill(GameView.toFxColor(nextCol));
        nextLabel.setText("Next: " + nextName + " (" + nextCol.name() + ")");
    }

    public void setActionMessage(String text) {
        if (text != null && !text.trim().isEmpty()) {
            actionLogLabel.setText(text);
        }
    }

    public void showCardDetails(Card card) {
        if (card == null) {
            cardTitleLabel.setText("Card Scroll");
            cardDescLabel.setText("Hover or click any card in your hand to inspect its power.");
            return;
        }
        if (card instanceof Standard) {
            Standard sc = (Standard) card;
            cardTitleLabel.setText(sc.getName() + " of " + formatSuit(sc.getSuit().name()) + " (Rank " + sc.getRank() + ")");
        } else {
            cardTitleLabel.setText(card.getName() + " (Wild Card)");
        }
        cardDescLabel.setText(card.getDescription());
    }

    private String formatSuit(String suit) {
        if (suit == null || suit.isEmpty()) return "";
        return suit.charAt(0) + suit.substring(1).toLowerCase() + "s";
    }
}
