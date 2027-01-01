package view;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import engine.Game;
import javafx.animation.ScaleTransition;
import javafx.scene.Cursor;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import model.card.Card;
import model.card.standard.Standard;
import model.card.standard.Suit;
import model.card.wild.Burner;
import model.card.wild.Saver;

/**
 * Renders a single card (face-up or Bastet face-down) with cached images,
 * Egyptian golden selection glow, hover lift, and optional click interaction.
 */
public class CardView extends ImageView {
    private static final Map<String, Image> IMAGE_CACHE = new HashMap<>();

    private final Game game;
    private Card card;
    private final boolean faceUp;
    private final boolean interactive;
    private boolean playable = true;

    private Consumer<Card> onClick;
    private Consumer<Card> onHoverEnter;
    private Runnable onHoverExit;

    public CardView(Game game, Card card, boolean faceUp, boolean interactive, double width, double height) {
        this.game = game;
        this.card = card;
        this.faceUp = faceUp;
        this.interactive = interactive;

        this.setPreserveRatio(true);
        this.setFitWidth(width);
        this.setFitHeight(height);
        this.setSmooth(true);

        if (interactive) {
            this.setCursor(Cursor.HAND);
            setupInteractions();
        }
        refresh();
    }

    public void setOnCardClick(Consumer<Card> handler) {
        this.onClick = handler;
    }

    public void setOnCardHover(Consumer<Card> enterHandler, Runnable exitHandler) {
        this.onHoverEnter = enterHandler;
        this.onHoverExit = exitHandler;
    }

    private void setupInteractions() {
        this.setOnMouseClicked(e -> {
            if (onClick != null) {
                onClick.accept(this.card);
            }
        });

        this.setOnMouseEntered(e -> {
            if (onHoverEnter != null) {
                onHoverEnter.accept(this.card);
            }
            if (!isSelected()) {
                animateScale(playable ? 1.15 : 0.96, playable ? -10 : -4);
            }
        });

        this.setOnMouseExited(e -> {
            if (onHoverExit != null) {
                onHoverExit.run();
            }
            if (!isSelected()) {
                animateScale(playable ? 1.0 : 0.88, 0);
            }
        });
    }

    private boolean isSelected() {
        return interactive && game.getPlayers().get(0).getSelectedCard() == this.card && this.card != null;
    }

    public void setPlayable(boolean playable) {
        this.playable = playable;
        refreshVisualState();
    }

    public boolean isPlayable() {
        return playable;
    }

    public Card getCard() {
        return card;
    }

    public void setCard(Card card) {
        this.card = card;
        refresh();
    }

    public void refresh() {
        String resourcePath = faceUp ? getCardImagePath(card) : "/deckone.png";
        this.setImage(loadImage(resourcePath));
        refreshVisualState();
    }

    public void refreshVisualState() {
        if (!interactive) {
            this.setEffect(new DropShadow(8, Color.rgb(0, 0, 0, 0.5)));
            this.setOpacity(1.0);
            return;
        }

        if (isSelected()) {
            DropShadow goldGlow = new DropShadow();
            goldGlow.setColor(Color.web("#F4C430", 0.95));
            goldGlow.setRadius(22);
            goldGlow.setSpread(0.55);
            DropShadow turqShimmer = new DropShadow();
            turqShimmer.setColor(Color.web("#2EC4B6", 0.72));
            turqShimmer.setRadius(14);
            turqShimmer.setSpread(0.35);
            goldGlow.setInput(turqShimmer);
            this.setEffect(goldGlow);
            this.setOpacity(1.0);
            animateScale(1.18, -14);
        } else if (playable) {
            DropShadow shadow = new DropShadow(10, Color.rgb(0, 0, 0, 0.5));
            this.setEffect(shadow);
            this.setOpacity(1.0);
            animateScale(1.0, 0);
        } else {
            ColorAdjust dim = new ColorAdjust();
            dim.setBrightness(-0.32);
            dim.setSaturation(-0.25);
            this.setEffect(dim);
            this.setOpacity(0.82);
            animateScale(0.88, 0);
        }
    }

    private void animateScale(double targetScale, double targetTranslateY) {
        ScaleTransition st = new ScaleTransition(Duration.millis(140), this);
        st.setToX(targetScale);
        st.setToY(targetScale);
        st.play();
        this.setTranslateY(targetTranslateY);
    }

    private static Image loadImage(String path) {
        Image img = IMAGE_CACHE.get(path);
        if (img == null) {
            img = new Image(CardView.class.getResourceAsStream(path));
            IMAGE_CACHE.put(path, img);
        }
        return img;
    }

    public static String getCardImagePath(Card card) {
        if (card == null) {
            return "/deckone.png";
        }
        StringBuilder path = new StringBuilder("/cardss/");
        if (card instanceof Standard) {
            Standard c = (Standard) card;
            int rank = c.getRank();
            if (rank >= 2 && rank <= 10) {
                path.append(rank);
            } else if (rank == 1) {
                path.append("A");
            } else if (rank == 11) {
                path.append("J");
            } else if (rank == 12) {
                path.append("Q");
            } else if (rank == 13) {
                path.append("K");
            }

            Suit suit = c.getSuit();
            if (suit == Suit.CLUB) path.append("1");
            else if (suit == Suit.SPADE) path.append("2");
            else if (suit == Suit.HEART) path.append("3");
            else if (suit == Suit.DIAMOND) path.append("4");
            path.append(".png");
        } else if (card instanceof Burner) {
            path.append("Burner.png");
        } else if (card instanceof Saver) {
            path.append("saver.png");
        } else {
            return "/deckone.png";
        }
        return path.toString();
    }
}
