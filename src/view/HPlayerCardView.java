package view;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

import engine.Game;
import engine.board.Cell;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Pos;
import javafx.scene.layout.HBox;
import javafx.util.Duration;
import model.Colour;
import model.card.Card;
import model.card.standard.Standard;
import model.card.wild.Burner;
import model.card.wild.Saver;
import model.player.Marble;
import model.player.Player;

/**
 * Displays a player's hand of up to 4 cards (face-up for the human player, face-down for CPUs).
 * Includes accurate playability & valid-marble highlighting across all 15 Jackaroo card types.
 */
public class HPlayerCardView extends HBox {
    private final Game game;
    private final boolean faceUp;
    private final boolean interactive;
    private final int playerIndex;
    private final double cardWidth;
    private final double cardHeight;

    private final ArrayList<CardView> handView = new ArrayList<>();
    private Consumer<Card> onCardClick;
    private Consumer<Card> onCardHoverEnter;
    private Runnable onCardHoverExit;

    public HPlayerCardView(Game game, boolean faceUp, boolean interactive, int playerIndex,
                           double cardWidth, double cardHeight, double spacing) {
        this.game = game;
        this.faceUp = faceUp;
        this.interactive = interactive;
        this.playerIndex = playerIndex;
        this.cardWidth = cardWidth;
        this.cardHeight = cardHeight;

        this.setSpacing(spacing);
        this.setAlignment(Pos.CENTER);
        this.setPickOnBounds(false);
        this.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);

        rebuildHand(false);
    }

    public void setCardCallbacks(Consumer<Card> onClick, Consumer<Card> onHoverEnter, Runnable onHoverExit) {
        this.onCardClick = onClick;
        this.onCardHoverEnter = onHoverEnter;
        this.onCardHoverExit = onHoverExit;
        for (CardView cv : handView) {
            cv.setOnCardClick(onCardClick);
            cv.setOnCardHover(onCardHoverEnter, onCardHoverExit);
        }
    }

    public ArrayList<CardView> getCardViews() {
        return handView;
    }

    public void refresh(boolean animateDeal) {
        rebuildHand(animateDeal);
        if (interactive) {
            updatePlayabilityIndicators();
        }
    }

    public void refreshVisualStatesOnly() {
        if (interactive) {
            updatePlayabilityIndicators();
        }
        for (CardView cv : handView) {
            cv.refreshVisualState();
        }
    }

    private void rebuildHand(boolean animateDeal) {
        ArrayList<Card> currentHand = new ArrayList<>(game.getPlayers().get(playerIndex).getHand());
        handView.clear();
        this.getChildren().clear();

        if (!animateDeal) {
            for (Card c : currentHand) {
                if (c == null) continue;
                CardView cv = createCardView(c);
                handView.add(cv);
                this.getChildren().add(cv);
            }
            return;
        }

        SequentialTransition seq = new SequentialTransition();
        for (Card c : currentHand) {
            if (c == null) continue;
            CardView cv = createCardView(c);
            cv.setScaleX(0.01);
            cv.setScaleY(0.01);
            handView.add(cv);
            this.getChildren().add(cv);

            PauseTransition gap = new PauseTransition(Duration.millis(90));
            gap.setOnFinished(ev -> {
                ScaleTransition pop = new ScaleTransition(Duration.millis(260), cv);
                pop.setToX(1.0);
                pop.setToY(1.0);
                pop.play();
            });
            seq.getChildren().add(gap);
        }
        seq.setOnFinished(ev -> {
            if (interactive) {
                updatePlayabilityIndicators();
            }
        });
        seq.play();
    }

    private CardView createCardView(Card c) {
        CardView cv = new CardView(game, c, faceUp, interactive, cardWidth, cardHeight);
        if (interactive) {
            cv.setOnCardClick(onCardClick);
            cv.setOnCardHover(onCardHoverEnter, onCardHoverExit);
        }
        return cv;
    }

    public void updatePlayabilityIndicators() {
        boolean isHumanTurn = game.getActivePlayerColour() == game.getPlayers().get(0).getColour();
        for (CardView cv : handView) {
            if (!isHumanTurn) {
                cv.setPlayable(true);
            } else {
                cv.setPlayable(isCardPlayableByHuman(cv.getCard()));
            }
        }
    }

    private int getBasePositionForColour(Colour colour) {
        ArrayList<Player> players = game.getPlayers();
        for (int i = 0; i < players.size(); i++) {
            if (players.get(i).getColour() == colour) {
                return i * 25;
            }
        }
        return -1;
    }

    /**
     * Returns true if the given card has at least one legal play for the human player right now.
     */
    public boolean isCardPlayableByHuman(Card c) {
        if (c == null) return false;
        if (!getPlayableMarblesForCard(c).isEmpty()) return true;

        // Check zero-marble actions (Ace/King fielding, Ten/Queen opponent discard)
        if (c instanceof Standard) {
            int rank = ((Standard) c).getRank();
            if (rank == 1 || rank == 13) {
                return game.canField();
            }
            if (rank == 10) {
                return !game.getPlayers().get(1).getHand().isEmpty();
            }
            if (rank == 12) {
                for (int i = 1; i < 4; i++) {
                    if (!game.getPlayers().get(i).getHand().isEmpty()) return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns the list of actionable marbles on the board that can legally participate
     * when the human player plays card `c`. Used to draw golden Egyptian halos on valid targets.
     */
    public ArrayList<Marble> getPlayableMarblesForCard(Card c) {
        Set<Marble> valid = new LinkedHashSet<>();
        if (c == null) return new ArrayList<>();

        Colour myColour = game.getPlayers().get(0).getColour();
        ArrayList<Marble> actionable = game.getBoard().getActionableMarbles();
        ArrayList<Cell> track = game.getBoard().getTrack();

        if (c instanceof Standard) {
            Standard card = (Standard) c;
            int rank = card.getRank();
            int steps = (rank == 4) ? -4 : rank;
            boolean destroy = (rank == 13);

            // Standard movement check (1-marble action for all Standard cards)
            ArrayList<ArrayList<Cell>> paths = new ArrayList<>();
            for (Marble m : actionable) {
                paths.add(game.getBoard().createFullPath(m, steps));
            }
            valid.addAll(card.canPlay(actionable, paths, destroy, game.getBoard().getSafeZones(), track));

            // Jack: also supports swapping one of my track marbles with an opponent's non-base track marble
            if (rank == 11) {
                valid.addAll(getSwappableMarbles(myColour, track));
            }

            // Seven: also supports splitting 7 steps (1..6 and 7-z) across two of my own marbles
            if (rank == 7) {
                ArrayList<Marble> mine = new ArrayList<>();
                for (Marble m : actionable) {
                    if (m.getColour() == myColour) {
                        mine.add(m);
                    }
                }
                if (mine.size() >= 2) {
                    for (int i = 0; i < mine.size(); i++) {
                        for (int j = i + 1; j < mine.size(); j++) {
                            Marble m1 = mine.get(i);
                            Marble m2 = mine.get(j);
                            for (int z = 1; z <= 6; z++) {
                                ArrayList<Cell> p1 = game.getBoard().createFullPath(m1, z);
                                ArrayList<Cell> p2 = game.getBoard().createFullPath(m2, 7 - z);
                                if (!p1.isEmpty() && !p2.isEmpty()
                                        && card.validatePlay(m1, p1, false, game.getBoard().getSafeZones(), track) != null
                                        && card.validatePlay(m2, p2, false, game.getBoard().getSafeZones(), track) != null) {
                                    valid.add(m1);
                                    valid.add(m2);
                                }
                            }
                        }
                    }
                }
            }
        } else if (c instanceof Burner) {
            for (int i = 0; i < track.size(); i++) {
                Marble m = track.get(i).getMarble();
                if (m != null && m.getColour() != myColour && i != getBasePositionForColour(m.getColour())) {
                    valid.add(m);
                }
            }
        } else if (c instanceof Saver) {
            for (int i = 0; i < track.size(); i++) {
                Marble m = track.get(i).getMarble();
                if (m != null && m.getColour() == myColour) {
                    valid.add(m);
                }
            }
        }

        return new ArrayList<>(valid);
    }

    private ArrayList<Marble> getSwappableMarbles(Colour myColour, ArrayList<Cell> track) {
        ArrayList<Marble> myTrack = new ArrayList<>();
        ArrayList<Marble> oppTrack = new ArrayList<>();
        for (int i = 0; i < track.size(); i++) {
            Marble m = track.get(i).getMarble();
            if (m != null) {
                if (m.getColour() == myColour) {
                    myTrack.add(m);
                } else if (i != getBasePositionForColour(m.getColour())) {
                    oppTrack.add(m);
                }
            }
        }
        ArrayList<Marble> result = new ArrayList<>();
        if (!myTrack.isEmpty() && !oppTrack.isEmpty()) {
            result.addAll(myTrack);
            result.addAll(oppTrack);
        }
        return result;
    }
}
