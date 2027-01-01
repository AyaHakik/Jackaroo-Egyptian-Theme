package engine;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

import engine.board.Board;
import engine.board.SafeZone;
import exception.CannotDiscardException;
import exception.CannotFieldException;
import exception.GameException;
import exception.IllegalDestroyException;
import exception.InvalidCardException;
import exception.InvalidMarbleException;
import exception.SplitOutOfRangeException;
import model.Colour;
import model.card.Card;
import model.card.Deck;
import model.player.CPU;
import model.player.Marble;
import model.player.Player;

public class Game implements GameManager {
    private final Board board;
    private final ArrayList<Player> players;
    private int currentPlayerIndex;
    private final ArrayList<Card> firePit;
    private int turn;

    public Game(String playerName) throws IOException {
        turn = 0;
        currentPlayerIndex = 0;
        firePit = new ArrayList<>();

        ArrayList<Colour> colourOrder = new ArrayList<>();
        colourOrder.addAll(Arrays.asList(Colour.values()));
        Collections.shuffle(colourOrder);

        this.board = new Board(colourOrder, this);

        Deck.loadCardPool(this.board, this);

        this.players = new ArrayList<>();
        this.players.add(new Player(playerName, colourOrder.get(0)));

        for (int i = 1; i < 4; i++)
            this.players.add(new CPU("CPU " + i, colourOrder.get(i), this.board));

        for (int i = 0; i < 4; i++)
            this.players.get(i).setHand(Deck.drawCards());
    }

    public void selectCard(Card card) throws InvalidCardException {
        players.get(currentPlayerIndex).selectCard(card);
    }

    public void selectMarble(Marble marble) throws InvalidMarbleException {
        players.get(currentPlayerIndex).selectMarble(marble);
    }

    public void deselectAll() {
        players.get(currentPlayerIndex).deselectAll();
    }

    public void editSplitDistance(int splitDistance) throws SplitOutOfRangeException {
        if (splitDistance > 6 || splitDistance < 1) {
            throw new SplitOutOfRangeException("The split distance must be between 1 and 6.");
        }
        board.setSplitDistance(splitDistance);
    }

    public boolean canPlayTurn() {
        return players.get(currentPlayerIndex).getHand().size() + turn == 4;
    }

    public void playPlayerTurn() throws GameException {
        players.get(currentPlayerIndex).play();
    }

    public void endPlayerTurn() {
        Card c = players.get(currentPlayerIndex).getSelectedCard();
        players.get(currentPlayerIndex).getHand().remove(c);
        firePit.add(c);
        players.get(currentPlayerIndex).deselectAll();
        currentPlayerIndex = (currentPlayerIndex + 1) % 4;
        if (currentPlayerIndex == 0)
            turn++;
        if (turn == 4) {
            for (int i = 0; i < 4; i++) {
                if (Deck.getPoolSize() < 4) {
                    Deck.refillPool(firePit);
                    firePit.clear();
                }
                players.get(i).setHand(Deck.drawCards());
            }
            turn = 0;
        }
    }

    /**
     * Advances a skipped turn cleanly without inserting null into the firePit.
     */
    public void skipPlayerTurn() {
        players.get(currentPlayerIndex).deselectAll();
        currentPlayerIndex = (currentPlayerIndex + 1) % 4;
        if (currentPlayerIndex == 0)
            turn++;
        if (turn == 4) {
            for (int i = 0; i < 4; i++) {
                if (Deck.getPoolSize() < 4) {
                    Deck.refillPool(firePit);
                    firePit.clear();
                }
                players.get(i).setHand(Deck.drawCards());
            }
            turn = 0;
        }
    }

    public Colour checkWin() {
        for (SafeZone s : board.getSafeZones()) {
            if (s.isFull())
                return s.getColour();
        }
        return null;
    }

    public void sendHome(Marble marble) {
        for (Player p : players) {
            if (marble.getColour() == p.getColour()) {
                p.regainMarble(marble);
                break;
            }
        }
    }

    public void fieldMarble() throws CannotFieldException, IllegalDestroyException {
        Player p = players.get(currentPlayerIndex);
        Marble m = p.getOneMarble();
        if (m == null)
            throw new CannotFieldException("No marbles left in the Home Zone!");
        board.sendToBase(m);
        p.getMarbles().remove(m);
    }

    /**
     * Shortcut helper allowing the GUI to field a marble for any player (0..3)
     * while adhering to all engine fielding rules.
     */
    public void fieldMarbleForPlayer(int playerIndex) throws CannotFieldException, IllegalDestroyException {
        if (playerIndex < 0 || playerIndex >= players.size()) {
            throw new CannotFieldException("Invalid player index.");
        }
        int savedIndex = this.currentPlayerIndex;
        try {
            this.currentPlayerIndex = playerIndex;
            fieldMarble();
        } finally {
            this.currentPlayerIndex = savedIndex;
        }
    }

    public void discardCard(Colour colour) throws CannotDiscardException {
        for (Player p : players) {
            if (p.getColour() == colour) {
                ArrayList<Card> temp = p.getHand();
                if (temp.isEmpty())
                    throw new CannotDiscardException("No cards left to discard from this player!");
                int randomIndex = (int) (Math.random() * temp.size());
                Card c = temp.remove(randomIndex);
                firePit.add(c);
                break;
            }
        }
    }

    public void discardCard() throws CannotDiscardException {
        int randomIndex = currentPlayerIndex;
        while (randomIndex == currentPlayerIndex) {
            randomIndex = (int) (Math.random() * 4);
        }
        discardCard(players.get(randomIndex).getColour());
    }

    public Colour getActivePlayerColour() {
        return players.get(currentPlayerIndex).getColour();
    }

    public Colour getNextPlayerColour() {
        return players.get((currentPlayerIndex + 1) % 4).getColour();
    }

    public boolean canField() {
        Player p = players.get(currentPlayerIndex);
        if (p.getOneMarble() == null) {
            return false;
        }
        int baseIdx = currentPlayerIndex * 25;
        return board.canFielding(board.getTrack().get(baseIdx));
    }

    public ArrayList<Card> getFirePit() {
        return firePit;
    }

    public Board getBoard() {
        return board;
    }

    public ArrayList<Player> getPlayers() {
        return players;
    }
}
