package view;

import java.util.ArrayList;

import engine.BoardListener;
import engine.Game;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;
import model.Colour;
import model.card.Card;
import model.card.standard.Seven;
import model.card.standard.Standard;
import model.player.Marble;
import model.player.Player;

/**
 * Main Ancient Egyptian Jackaroo gameplay screen.
 * Responsively fits all game elements on screen with zero scrolling or resizing,
 * manages turn flow cleanly between Human and 3 CPUs, and reflects every engine state change.
 */
public class GameView extends StackPane implements BoardListener {
    private final Game game;
    private final String humanAvatarPath;
    private final double viewWidth;
    private final double viewHeight;
    private final double boardSize;

    private BoardView boardView;
    private MarblesView marblesView;
    private FirePitView firePitView;
    private DeckView deckView;
    private DetailsView detailsView;
    private PlayerViews playerViews;

    private HPlayerCardView handPlayer0;
    private HPlayerCardView handPlayer1;
    private HPlayerCardView handPlayer2;
    private HPlayerCardView handPlayer3;

    private ImageView playButton;
    private Button discardButton;
    private Button deselectButton;
    private Button muteButton;

    private boolean cpuRunning = false;
    private boolean gameOver = false;
    private PauseTransition activeCpuPause;

    private Runnable onWinCallback;
    private Runnable onRestartCallback;
    private Runnable onExitCallback;

    public GameView(Game game) {
        this(game, WelcomeView.AVATAR_PATHS[0]);
    }

    public GameView(Game game, String humanAvatarPath) {
        this.game = game;
        this.humanAvatarPath = humanAvatarPath;
        this.game.getBoard().addListener(this);

        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        this.viewWidth = bounds.getWidth();
        this.viewHeight = bounds.getHeight();
        this.boardSize = Math.min(viewHeight * 0.71, viewWidth * 0.50);

        buildLayout();
        refreshAll(false);
    }

    public void setCallbacks(Runnable onWin, Runnable onRestart, Runnable onExit) {
        this.onWinCallback = onWin;
        this.onRestartCallback = onRestart;
        this.onExitCallback = onExit;
    }

    public Game getGame() {
        return game;
    }

    public String getAvatarForPlayer(Player player) {
        if (playerViews == null || player == null) return WelcomeView.AVATAR_PATHS[0];
        int idx = game.getPlayers().indexOf(player);
        return playerViews.getAvatarForPlayerIndex(idx >= 0 ? idx : 0);
    }

    public String getDisplayNameForPlayer(Player player) {
        if (playerViews == null || player == null) return player != null ? player.getName() : "Player";
        int idx = game.getPlayers().indexOf(player);
        return idx >= 0 ? playerViews.getDisplayNameForPlayerIndex(idx) : player.getName();
    }

    public void stopTimers() {
        gameOver = true;
        if (activeCpuPause != null) {
            activeCpuPause.stop();
        }
    }

    private void buildLayout() {
        this.getChildren().clear();

        // 1) Fullscreen Ancient Egyptian golden sandstone table backdrop + rich twilight vignette
        Image tableImg = new Image(getClass().getResourceAsStream("/backrgoundaya.jpeg"));
        ImageView tableView = new ImageView(tableImg);
        tableView.setPreserveRatio(false);
        tableView.fitWidthProperty().bind(this.widthProperty());
        tableView.fitHeightProperty().bind(this.heightProperty());

        Rectangle vignette = new Rectangle();
        vignette.setFill(Color.rgb(12, 16, 22, 0.48));
        vignette.widthProperty().bind(this.widthProperty());
        vignette.heightProperty().bind(this.heightProperty());
        vignette.setMouseTransparent(true);

        // 2) Core board stack (Turquoise Faience Board + Sunken FirePit + Animated Jewel Marbles)
        boardView = new BoardView(game, boardSize);
        firePitView = new FirePitView(game, boardSize);
        marblesView = new MarblesView(game, boardView);
        marblesView.setOnMarbleClicked(this::handleMarbleClicked);

        StackPane boardStack = new StackPane(boardView, firePitView, marblesView);
        boardStack.setPrefSize(boardSize, boardSize);
        boardStack.setMinSize(boardSize, boardSize);
        boardStack.setMaxSize(boardSize, boardSize);
        StackPane.setAlignment(firePitView, Pos.CENTER);

        // 3) Maximize card & avatar sizes while keeping zero overlap at any resolution
        double topBottomSpace = (viewHeight - boardSize) / 2.0;
        double humanCardH = Math.max(92, Math.min(topBottomSpace * 0.90, 152));
        double humanCardW = humanCardH * 0.69;
        double cpuCardH = Math.max(82, Math.min(topBottomSpace * 0.82, 134));
        double cpuCardW = cpuCardH * 0.69;
        double avatarRadius = Math.max(42, Math.min(viewHeight * 0.068, 72));

        playerViews = new PlayerViews(game, avatarRadius, humanAvatarPath);

        handPlayer0 = new HPlayerCardView(game, true, true, 0, humanCardW, humanCardH, 16);
        handPlayer0.setCardCallbacks(this::handleCardClicked, this::handleCardHoverEnter, this::handleCardHoverExit);

        handPlayer1 = new HPlayerCardView(game, false, false, 1, cpuCardW, cpuCardH, 10);
        handPlayer1.setRotate(90);

        handPlayer2 = new HPlayerCardView(game, false, false, 2, cpuCardW, cpuCardH, 10);
        handPlayer2.setRotate(180);

        handPlayer3 = new HPlayerCardView(game, false, false, 3, cpuCardW, cpuCardH, 10);
        handPlayer3.setRotate(270);

        // 4) Restored original golden Play button + Deselect button
        initPlayControls(humanCardH);

        // 5) Center Board + Top/Bottom/Left/Right Cards cleanly hugging the board
        BorderPane mainLayout = new BorderPane();
        mainLayout.setPickOnBounds(false);
        mainLayout.setPadding(new Insets(4, 12, 4, 12));

        StackPane centerWrap = new StackPane(boardStack);
        centerWrap.setAlignment(Pos.CENTER);
        mainLayout.setCenter(centerWrap);

        HBox topArea = new HBox(handPlayer2);
        topArea.setAlignment(Pos.CENTER);
        topArea.setPadding(new Insets(4, 0, 2, 0));
        mainLayout.setTop(topArea);

        HBox bottomArea = new HBox(handPlayer0);
        bottomArea.setAlignment(Pos.CENTER);
        bottomArea.setPadding(new Insets(2, 0, 4, 0));
        mainLayout.setBottom(bottomArea);

        double sideCardGap = Math.max(12, (viewWidth - boardSize) * 0.04);
        StackPane leftCardsWrap = new StackPane(new Group(handPlayer1));
        leftCardsWrap.setAlignment(Pos.CENTER_RIGHT);
        leftCardsWrap.setPadding(new Insets(0, sideCardGap, 0, 0));
        leftCardsWrap.setPrefWidth((viewWidth - boardSize) / 2.0 - 12);
        mainLayout.setLeft(leftCardsWrap);

        StackPane rightCardsWrap = new StackPane(new Group(handPlayer3));
        rightCardsWrap.setAlignment(Pos.CENTER_LEFT);
        rightCardsWrap.setPadding(new Insets(0, 0, 0, sideCardGap));
        rightCardsWrap.setPrefWidth((viewWidth - boardSize) / 2.0 - 12);
        mainLayout.setRight(rightCardsWrap);

        // 6) Huge Egyptian portraits positioned in the 4 open spaces beside the board corners
        double boardLeft = (viewWidth - boardSize) / 2.0;
        double portraitInsetX = Math.max(14, boardLeft - avatarRadius * 2.55 - cpuCardH - sideCardGap);
        double cornerPortraitX = Math.max(16, boardLeft - avatarRadius * 2.35);

        PlayerView p0 = playerViews.get(0); // Human -> Bottom-Left next to human hand
        PlayerView p1 = playerViews.get(1); // CPU 1 -> Middle-Left beside CPU 1's cards
        PlayerView p2 = playerViews.get(2); // CPU 2 -> Top-Right beside CPU 2's cards
        PlayerView p3 = playerViews.get(3); // CPU 3 -> Middle-Right beside CPU 3's cards

        HBox subActionRow = new HBox(8, discardButton, deselectButton);
        subActionRow.setAlignment(Pos.CENTER);

        VBox actionButtons = new VBox(6, playButton, subActionRow);
        actionButtons.setAlignment(Pos.CENTER);
        actionButtons.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);

        // 7) Overlay HUD: Top-Left Royal Chronicle, Bottom-Left Deck, Top-Right Utility Bar
        double panelWidth = Math.min(Math.max(220, viewWidth * 0.165), 285);
        detailsView = new DetailsView(game, playerViews, panelWidth);

        deckView = new DeckView(game, cpuCardW * 0.92, cpuCardH * 0.92);

        HBox topRightBar = buildUtilityToolbar();

        this.getChildren().addAll(
                tableView, vignette, mainLayout,
                p0, p1, p2, p3,
                actionButtons, detailsView, deckView, topRightBar
        );

        // Position huge portraits with clean separation from the wooden board frame
        double cornerShiftX = Math.max(20, cornerPortraitX - 44);
        StackPane.setAlignment(p0, Pos.BOTTOM_LEFT);
        StackPane.setMargin(p0, new Insets(0, 0, 10, Math.max(170, cornerShiftX)));

        StackPane.setAlignment(p1, Pos.CENTER_LEFT);
        StackPane.setMargin(p1, new Insets(0, 0, 0, Math.max(24, portraitInsetX)));

        StackPane.setAlignment(p2, Pos.TOP_RIGHT);
        StackPane.setMargin(p2, new Insets(52, Math.max(30, cornerShiftX), 0, 0));

        StackPane.setAlignment(p3, Pos.CENTER_RIGHT);
        StackPane.setMargin(p3, new Insets(0, Math.max(24, portraitInsetX), 0, 0));

        StackPane.setAlignment(actionButtons, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(actionButtons, new Insets(0, Math.max(34, cornerShiftX + 10), 14, 0));

        StackPane.setAlignment(detailsView, Pos.TOP_LEFT);
        StackPane.setMargin(detailsView, new Insets(12, 0, 0, 14));

        StackPane.setAlignment(deckView, Pos.BOTTOM_LEFT);
        StackPane.setMargin(deckView, new Insets(0, 0, 22, 28));

        StackPane.setAlignment(topRightBar, Pos.TOP_RIGHT);
        StackPane.setMargin(topRightBar, new Insets(12, 14, 0, 0));
    }

    private void initPlayControls(double humanCardH) {
        Image playImg = new Image(getClass().getResourceAsStream("/play.png"));
        playButton = new ImageView(playImg);
        double btnSize = Math.max(96, Math.min(humanCardH * 0.98, 150));
        playButton.setFitWidth(btnSize);
        playButton.setFitHeight(btnSize);
        playButton.setPreserveRatio(true);
        playButton.setCursor(Cursor.HAND);

        DropShadow glow = new DropShadow(16, Color.web("#FFD966", 0.7));
        playButton.setEffect(glow);

        playButton.setOnMouseEntered(e -> {
            if (!playButton.isDisable()) {
                ScaleTransition st = new ScaleTransition(Duration.millis(120), playButton);
                st.setToX(1.12);
                st.setToY(1.12);
                st.play();
            }
        });
        playButton.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(120), playButton);
            st.setToX(1.0);
            st.setToY(1.0);
            st.play();
        });
        playButton.setOnMouseClicked(e -> handlePlayAction());

        discardButton = new Button("Discard Card");
        discardButton.getStyleClass().add("egypt-btn-discard");
        discardButton.setOnAction(e -> handleDiscardAction());

        deselectButton = new Button("Deselect");
        deselectButton.getStyleClass().add("egypt-btn-secondary");
        deselectButton.setOnAction(e -> handleDeselectAction());
    }

    private HBox buildUtilityToolbar() {
        muteButton = new Button(SoundManager.isMuted() ? "Music: OFF" : "Music: ON");
        muteButton.getStyleClass().add("egypt-btn-secondary");
        muteButton.setOnAction(e -> toggleMute());

        Button helpBtn = new Button("Rules (?)");
        helpBtn.getStyleClass().add("egypt-btn-secondary");
        helpBtn.setOnAction(e -> showRulesDialog());

        Button restartBtn = new Button("Restart");
        restartBtn.getStyleClass().add("egypt-btn-secondary");
        restartBtn.setOnAction(e -> {
            stopTimers();
            if (onRestartCallback != null) onRestartCallback.run();
        });

        Button exitBtn = new Button("Exit");
        exitBtn.getStyleClass().add("egypt-btn-secondary");
        exitBtn.setOnAction(e -> {
            stopTimers();
            if (onExitCallback != null) onExitCallback.run();
        });

        HBox bar = new HBox(8, muteButton, helpBtn, restartBtn, exitBtn);
        bar.setAlignment(Pos.CENTER_RIGHT);
        bar.setMaxSize(USE_PREF_SIZE, USE_PREF_SIZE);
        return bar;
    }

    public void toggleMute() {
        SoundManager.toggleMute();
        if (muteButton != null) {
            muteButton.setText(SoundManager.isMuted() ? "Music: OFF" : "Music: ON");
        }
    }

    // ==================== HUMAN INTERACTION ====================

    private boolean isHumanTurnInteractive() {
        return !gameOver && !cpuRunning
                && game.getActivePlayerColour() == game.getPlayers().get(0).getColour();
    }

    private void handleCardClicked(Card card) {
        if (!isHumanTurnInteractive()) return;
        SoundManager.playCard();
        try {
            Player human = game.getPlayers().get(0);
            if (human.getSelectedCard() == card) {
                game.deselectAll();
                marblesView.clearSelections();
                marblesView.setPlayableMarbles(null);
                detailsView.showCardDetails(null);
            } else {
                game.deselectAll();
                marblesView.clearSelections();
                game.selectCard(card);
                detailsView.showCardDetails(card);
                ArrayList<Marble> targets = handPlayer0.getPlayableMarblesForCard(card);
                marblesView.setPlayableMarbles(targets);
            }
            handPlayer0.refreshVisualStatesOnly();
        } catch (Exception ex) {
            showExceptionDialog(ex.getMessage());
        }
    }

    private void handleCardHoverEnter(Card card) {
        detailsView.showCardDetails(card);
    }

    private void handleCardHoverExit() {
        Card selected = game.getPlayers().get(0).getSelectedCard();
        detailsView.showCardDetails(selected);
    }

    private void handleMarbleClicked(Marble marble) {
        if (!isHumanTurnInteractive()) return;
        if (!game.getBoard().getActionableMarbles().contains(marble)) {
            showExceptionDialog("Marbles in the Home Zone cannot be selected directly. Play an Ace or King with no marbles selected to field one!");
            return;
        }
        boolean toggled = marblesView.toggleSelection(marble);
        if (!toggled) {
            showExceptionDialog("You cannot select more than two marbles at once.");
        } else {
            SoundManager.playCard();
        }
    }

    public void handleDeselectAction() {
        if (!isHumanTurnInteractive()) return;
        game.deselectAll();
        marblesView.clearSelections();
        marblesView.setPlayableMarbles(null);
        detailsView.showCardDetails(null);
        handPlayer0.refreshVisualStatesOnly();
    }

    /**
     * Dedicated Discard Card action (button or 'D' shortcut): discards the currently selected
     * card into the Fire Pit, ends the human turn cleanly, and hands control to the CPUs.
     */
    public void handleDiscardAction() {
        if (!isHumanTurnInteractive()) return;

        Player human = game.getPlayers().get(0);
        Card selectedCard = human.getSelectedCard();
        if (selectedCard == null) {
            showExceptionDialog("Please select a card from your hand to discard first.");
            return;
        }

        ArrayList<Card> prevHandRef = human.getHand();
        try {
            game.deselectAll();
            game.selectCard(selectedCard);
            SoundManager.playCard();
            detailsView.setActionMessage(human.getName() + " discarded " + formatCardShort(selectedCard) + " to the Fire Pit.");

            marblesView.clearSelections();
            marblesView.setPlayableMarbles(null);
            detailsView.showCardDetails(null);

            game.endPlayerTurn();
            boolean newRound = (human.getHand() != prevHandRef);
            refreshAll(newRound);
            if (newRound) {
                showDimmedMessage("New Round - 4 Cards Dealt!", 1100);
            }
            if (checkAndHandleWin()) return;
            runCpuTurns();
        } catch (Exception ex) {
            showExceptionDialog(ex.getMessage());
            refreshAll(false);
        }
    }

    public void handlePlayAction() {
        if (!isHumanTurnInteractive()) return;

        Player human = game.getPlayers().get(0);
        Card selectedCard = human.getSelectedCard();
        ArrayList<Marble> pickedMarbles = marblesView.getSelectedMarbles();

        if (selectedCard == null) {
            showExceptionDialog("Please select a card from your hand first.");
            return;
        }

        // If playing a Seven split with 2 marbles, prompt for split distance (1..6)
        if (selectedCard instanceof Seven && pickedMarbles.size() == 2) {
            Integer split = showSplitDistanceDialog();
            if (split == null) {
                return;
            }
            try {
                game.editSplitDistance(split);
            } catch (Exception ex) {
                showExceptionDialog(ex.getMessage());
                return;
            }
        }

        ArrayList<Card> prevHandRef = human.getHand();
        try {
            // Sync exact card and ordered marble selection to engine
            game.deselectAll();
            game.selectCard(selectedCard);
            for (Marble m : pickedMarbles) {
                game.selectMarble(m);
            }

            game.playPlayerTurn();
            SoundManager.playMove();

            String actionDesc = buildActionSummary(human.getName(), selectedCard, pickedMarbles.size());
            detailsView.setActionMessage(actionDesc);

            marblesView.clearSelections();
            marblesView.setPlayableMarbles(null);
            detailsView.showCardDetails(null);

            game.endPlayerTurn();
            boolean newRound = (human.getHand() != prevHandRef);
            refreshAll(newRound);
            if (newRound) {
                showDimmedMessage("New Round - 4 Cards Dealt!", 1100);
            }

            if (checkAndHandleWin()) return;
            runCpuTurns();
        } catch (Exception ex) {
            game.deselectAll();
            marblesView.clearSelections();
            marblesView.setPlayableMarbles(null);

            boolean shouldDiscard = showExceptionOrDiscardDialog(ex.getMessage(), selectedCard);
            if (shouldDiscard) {
                try {
                    game.selectCard(selectedCard);
                    SoundManager.playCard();
                    detailsView.setActionMessage(human.getName() + " discarded " + formatCardShort(selectedCard) + " to the Fire Pit.");
                    game.endPlayerTurn();
                    boolean newRound = (human.getHand() != prevHandRef);
                    refreshAll(newRound);
                    if (newRound) {
                        showDimmedMessage("New Round - 4 Cards Dealt!", 1100);
                    }
                    if (checkAndHandleWin()) return;
                    runCpuTurns();
                } catch (Exception discardEx) {
                    showExceptionDialog(discardEx.getMessage());
                    refreshAll(false);
                }
            } else {
                detailsView.showCardDetails(null);
                handPlayer0.refreshVisualStatesOnly();
            }
        }
    }

    /**
     * Keyboard shortcut (keys 1-4) to field a marble for any of the 4 players (Milestone 3 requirement).
     */
    public void fieldPlayerShortcut(int playerIndex) {
        if (gameOver || cpuRunning) return;
        try {
            game.fieldMarbleForPlayer(playerIndex);
            SoundManager.playMove();
            Player p = game.getPlayers().get(playerIndex);
            String pName = getDisplayNameForPlayer(p);
            detailsView.setActionMessage("Shortcut [" + (playerIndex + 1) + "]: Fielded a marble for " + pName + " (" + p.getColour() + ")!");
            refreshAll(false);
        } catch (Exception ex) {
            showExceptionDialog(ex.getMessage());
        }
    }

    // ==================== CPU TURN LOOP ====================

    private void setHumanControlsEnabled(boolean enabled) {
        playButton.setDisable(!enabled);
        playButton.setOpacity(enabled ? 1.0 : 0.45);
        discardButton.setDisable(!enabled);
        deselectButton.setDisable(!enabled);
    }

    private void runCpuTurns() {
        if (gameOver) return;
        cpuRunning = true;
        setHumanControlsEnabled(false);
        scheduleNextCpuStep();
    }

    private void scheduleNextCpuStep() {
        if (gameOver) return;
        activeCpuPause = new PauseTransition(Duration.millis(1150));
        activeCpuPause.setOnFinished(ev -> executeSingleCpuStep());
        activeCpuPause.play();
    }

    private void executeSingleCpuStep() {
        if (gameOver) return;

        if (game.getActivePlayerColour() == game.getPlayers().get(0).getColour()) {
            cpuRunning = false;
            prepareHumanTurn();
            return;
        }

        Player activePlayer = getActivePlayer();
        String activeName = getDisplayNameForPlayer(activePlayer);
        ArrayList<Card> prevHumanHand = game.getPlayers().get(0).getHand();

        if (!game.canPlayTurn()) {
            detailsView.setActionMessage(activeName + "'s turn was skipped!");
            game.skipPlayerTurn();
        } else {
            Card played = null;
            try {
                game.playPlayerTurn();
                played = activePlayer.getSelectedCard();
                SoundManager.playMove();
            } catch (Exception ex) {
                showExceptionDialog(ex.getMessage());
            }
            if (played != null) {
                detailsView.setActionMessage(activeName + " played " + formatCardShort(played) + ".");
            } else {
                detailsView.setActionMessage(activeName + " ended turn.");
            }
            game.endPlayerTurn();
        }

        boolean newRound = (game.getPlayers().get(0).getHand() != prevHumanHand);
        refreshAll(newRound);
        if (newRound) {
            showDimmedMessage("New Round - 4 Cards Dealt!", 1100);
        }

        if (checkAndHandleWin()) return;

        if (game.getActivePlayerColour() == game.getPlayers().get(0).getColour()) {
            cpuRunning = false;
            prepareHumanTurn();
        } else {
            scheduleNextCpuStep();
        }
    }

    private void prepareHumanTurn() {
        if (gameOver) return;
        if (checkAndHandleWin()) return;

        if (!game.canPlayTurn()) {
            setHumanControlsEnabled(false);
            detailsView.setActionMessage("Your turn was skipped by an opponent's card!");
            showDimmedMessage("Your Turn Was Skipped!", 1000);

            ArrayList<Card> prevHand = game.getPlayers().get(0).getHand();
            activeCpuPause = new PauseTransition(Duration.millis(1050));
            activeCpuPause.setOnFinished(ev -> {
                if (gameOver) return;
                game.skipPlayerTurn();
                boolean newRound = (game.getPlayers().get(0).getHand() != prevHand);
                refreshAll(newRound);
                if (!checkAndHandleWin()) {
                    runCpuTurns();
                }
            });
            activeCpuPause.play();
            return;
        }

        setHumanControlsEnabled(true);
        handPlayer0.refreshVisualStatesOnly();
        detailsView.refresh();
    }

    private boolean checkAndHandleWin() {
        if (game.checkWin() != null) {
            stopTimers();
            if (onWinCallback != null) {
                Platform.runLater(onWinCallback);
            }
            return true;
        }
        return false;
    }

    private Player getActivePlayer() {
        Colour activeCol = game.getActivePlayerColour();
        for (Player p : game.getPlayers()) {
            if (p.getColour() == activeCol) return p;
        }
        return game.getPlayers().get(0);
    }

    // ==================== REFRESH & NOTIFICATIONS ====================

    public void refreshAll(boolean animateDeal) {
        handPlayer0.refresh(animateDeal);
        handPlayer1.refresh(animateDeal);
        handPlayer2.refresh(animateDeal);
        handPlayer3.refresh(animateDeal);
        playerViews.refresh();
        firePitView.refresh();
        deckView.refresh();
        detailsView.refresh();
        marblesView.update();
    }

    @Override
    public void onTrap(Colour marbleColour) {
        Platform.runLater(() -> {
            SoundManager.playTrap();
            String msg = "MUMMY'S TRAP! A " + marbleColour.name() + " marble was sent back Home!";
            detailsView.setActionMessage(msg);
            showDimmedMessage(msg, 1500);
        });
    }

    public void showDimmedMessage(String message, long visibleMillis) {
        Pane overlayPane = new Pane();
        overlayPane.setPickOnBounds(false);
        overlayPane.setMouseTransparent(true);
        overlayPane.prefWidthProperty().bind(widthProperty());
        overlayPane.prefHeightProperty().bind(heightProperty());

        Rectangle mask = new Rectangle();
        mask.setFill(Color.rgb(8, 12, 18, 0.52));
        mask.widthProperty().bind(widthProperty());
        mask.heightProperty().bind(heightProperty());

        Label lbl = new Label(message);
        lbl.setTextFill(Color.web("#FCE398"));
        lbl.setFont(Font.font("Papyrus", FontWeight.BOLD, 26));
        lbl.setPadding(new Insets(14, 28, 14, 28));
        lbl.setStyle("-fx-background-color: rgba(16, 28, 40, 0.92);"
                + "-fx-border-color: #E8C362; -fx-border-width: 2.2;"
                + "-fx-border-radius: 14; -fx-background-radius: 14;");
        lbl.setEffect(new DropShadow(20, Color.BLACK));

        StackPane centerHolder = new StackPane(lbl);
        centerHolder.prefWidthProperty().bind(widthProperty());
        centerHolder.prefHeightProperty().bind(heightProperty());
        centerHolder.setAlignment(Pos.CENTER);

        overlayPane.getChildren().addAll(mask, centerHolder);
        this.getChildren().add(overlayPane);

        FadeTransition in = new FadeTransition(Duration.millis(220), overlayPane);
        in.setFromValue(0);
        in.setToValue(1);

        PauseTransition hold = new PauseTransition(Duration.millis(visibleMillis));

        FadeTransition out = new FadeTransition(Duration.millis(280), overlayPane);
        out.setFromValue(1);
        out.setToValue(0);

        SequentialTransition seq = new SequentialTransition(in, hold, out);
        seq.setOnFinished(e -> this.getChildren().remove(overlayPane));
        seq.play();
    }

    // ==================== EGYPTIAN DIALOGS ====================

    public void showExceptionDialog(String message) {
        Stage dialog = createModalStage();

        Label title = new Label("THE PHARAOH FORBIDS THIS MOVE");
        title.setFont(Font.font("Papyrus", FontWeight.BOLD, 18));
        title.setTextFill(Color.web("#F7D986"));

        Label body = new Label(message != null ? message : "Invalid action.");
        body.setWrapText(true);
        body.setMaxWidth(360);
        body.setFont(Font.font("Bookman Old Style", 14));
        body.setTextFill(Color.web("#F5EEDB"));
        body.setAlignment(Pos.CENTER);

        Button okBtn = new Button("Continue");
        okBtn.getStyleClass().add("egypt-btn");
        okBtn.setOnAction(e -> dialog.close());

        HBox btnBox = new HBox(okBtn);
        btnBox.setAlignment(Pos.CENTER);

        VBox root = buildDialogRoot(title, body, btnBox);
        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        scene.getStylesheets().add(getClass().getResource("/view/style.css").toExternalForm());
        scene.setOnKeyPressed(evt -> {
            if (evt.getCode() == KeyCode.ENTER || evt.getCode() == KeyCode.ESCAPE) {
                dialog.close();
            }
        });

        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.showAndWait();
    }

    private boolean showExceptionOrDiscardDialog(String message, Card selectedCard) {
        final boolean[] discard = { false };
        Stage dialog = createModalStage();

        Label title = new Label("INVALID ACTION");
        title.setFont(Font.font("Papyrus", FontWeight.BOLD, 18));
        title.setTextFill(Color.web("#FF8D7A"));

        Label body = new Label(message != null ? message : "That move is not allowed.");
        body.setWrapText(true);
        body.setMaxWidth(380);
        body.setFont(Font.font("Bookman Old Style", 14));
        body.setTextFill(Color.web("#F5EEDB"));
        body.setAlignment(Pos.CENTER);

        Label hint = new Label("Retry another move, or discard " + formatCardShort(selectedCard) + " into the Fire Pit to end your turn.");
        hint.setWrapText(true);
        hint.setMaxWidth(380);
        hint.setFont(Font.font("Bookman Old Style", 12));
        hint.setTextFill(Color.web("#CBBF9F"));
        hint.setAlignment(Pos.CENTER);

        Button retryBtn = new Button("Try Again");
        retryBtn.getStyleClass().add("egypt-btn");
        retryBtn.setOnAction(e -> {
            discard[0] = false;
            dialog.close();
        });

        Button discardBtn = new Button("Discard Card & End Turn");
        discardBtn.getStyleClass().add("egypt-btn-secondary");
        discardBtn.setOnAction(e -> {
            discard[0] = true;
            dialog.close();
        });

        HBox buttons = new HBox(12, retryBtn, discardBtn);
        buttons.setAlignment(Pos.CENTER);

        VBox root = buildDialogRoot(title, body, hint, buttons);
        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        scene.getStylesheets().add(getClass().getResource("/view/style.css").toExternalForm());
        scene.setOnKeyPressed(evt -> {
            if (evt.getCode() == KeyCode.ESCAPE || evt.getCode() == KeyCode.ENTER) {
                discard[0] = false;
                dialog.close();
            } else if (evt.getCode() == KeyCode.D) {
                discard[0] = true;
                dialog.close();
            }
        });

        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.showAndWait();
        return discard[0];
    }

    private Integer showSplitDistanceDialog() {
        final Integer[] result = { null };
        Stage dialog = createModalStage();

        Label title = new Label("SEVEN - CHOOSE SPLIT DISTANCE");
        title.setFont(Font.font("Papyrus", FontWeight.BOLD, 18));
        title.setTextFill(Color.web("#F7D986"));

        ComboBox<Integer> combo = new ComboBox<>(FXCollections.observableArrayList(1, 2, 3, 4, 5, 6));
        combo.setValue(3);
        combo.setStyle("-fx-font-family: 'Bookman Old Style'; -fx-font-size: 16px; -fx-font-weight: bold;");

        Label preview = new Label("Marble #1 moves 3 steps  |  Marble #2 moves 4 steps");
        preview.setFont(Font.font("Bookman Old Style", FontWeight.BOLD, 13));
        preview.setTextFill(Color.web("#6BE6CE"));

        combo.setOnAction(e -> {
            int v = combo.getValue();
            preview.setText("Marble #1 moves " + v + " step" + (v == 1 ? "" : "s")
                    + "  |  Marble #2 moves " + (7 - v) + " step" + ((7 - v) == 1 ? "" : "s"));
        });

        Button confirmBtn = new Button("Confirm Split");
        confirmBtn.getStyleClass().add("egypt-btn");
        confirmBtn.setOnAction(e -> {
            result[0] = combo.getValue();
            dialog.close();
        });

        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("egypt-btn-secondary");
        cancelBtn.setOnAction(e -> dialog.close());

        HBox buttons = new HBox(12, confirmBtn, cancelBtn);
        buttons.setAlignment(Pos.CENTER);

        VBox root = buildDialogRoot(title, preview, combo, buttons);
        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        scene.getStylesheets().add(getClass().getResource("/view/style.css").toExternalForm());
        scene.setOnKeyPressed(evt -> {
            if (evt.getCode() == KeyCode.ENTER) {
                result[0] = combo.getValue();
                dialog.close();
            } else if (evt.getCode() == KeyCode.ESCAPE) {
                dialog.close();
            }
        });

        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.showAndWait();
        return result[0];
    }

    private void showRulesDialog() {
        Stage dialog = createModalStage();

        Label title = new Label("SCROLL OF JACKAROO RULES & SHORTCUTS");
        title.setFont(Font.font("Papyrus", FontWeight.BOLD, 18));
        title.setTextFill(Color.web("#F7D986"));

        String rules =
                "OBJECTIVE: Move all 4 of your marbles from Home into your Safe Zone first.\n\n"
                + "SPECIAL CARDS:\n"
                + "  - Ace (1): Field a marble (select 0 marbles) OR move 1 step forward.\n"
                + "  - King (13): Field a marble (0 marbles) OR move 13 steps destroying all marbles in path.\n"
                + "  - Queen (12): Discard 1 card from a random opponent & skip them (0 marbles) OR move 12.\n"
                + "  - Ten (10): Discard 1 card from the NEXT player & skip them (0 marbles) OR move 10.\n"
                + "  - Jack (11): Swap 1 of yours with 1 opponent marble on track (2 marbles) OR move 11.\n"
                + "  - Seven (7): Split 7 forward steps (1-6) between 2 of your marbles OR move 7.\n"
                + "  - Five (5): Move ANY player's marble on track 5 steps forward.\n"
                + "  - Four (4): Move 1 of your own marbles 4 steps BACKWARDS.\n"
                + "  - Burner Wild: Destroy an opponent's marble on track (not on their Base).\n"
                + "  - Saver Wild: Teleport 1 of your marbles from track/Base to a random empty Safe cell.\n\n"
                + "KEYBOARD SHORTCUTS:\n"
                + "  - ENTER : Play selected card & marble(s)      - D : Discard selected card\n"
                + "  - ESC : Deselect all                          - M : Mute / Unmute music\n"
                + "  - 1 / 2 / 3 / 4 : Field a marble for Human / CPU 1 / CPU 2 / CPU 3";

        Label body = new Label(rules);
        body.setFont(Font.font("Bookman Old Style", 12.5));
        body.setTextFill(Color.web("#EFE6D1"));
        body.setWrapText(true);
        body.setMaxWidth(540);

        Button closeBtn = new Button("Close Scroll");
        closeBtn.getStyleClass().add("egypt-btn");
        closeBtn.setOnAction(e -> dialog.close());

        HBox btnBox = new HBox(closeBtn);
        btnBox.setAlignment(Pos.CENTER);

        VBox root = buildDialogRoot(title, body, btnBox);
        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        scene.getStylesheets().add(getClass().getResource("/view/style.css").toExternalForm());
        scene.setOnKeyPressed(evt -> {
            if (evt.getCode() == KeyCode.ESCAPE || evt.getCode() == KeyCode.ENTER) {
                dialog.close();
            }
        });

        dialog.setScene(scene);
        dialog.centerOnScreen();
        dialog.showAndWait();
    }

    private Stage createModalStage() {
        Stage dialog = new Stage(StageStyle.TRANSPARENT);
        dialog.initModality(Modality.WINDOW_MODAL);
        if (this.getScene() != null && this.getScene().getWindow() != null) {
            dialog.initOwner(this.getScene().getWindow());
        }
        dialog.setResizable(false);
        return dialog;
    }

    private VBox buildDialogRoot(javafx.scene.Node... children) {
        VBox root = new VBox(14, children);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(22, 28, 22, 28));
        root.getStyleClass().add("egypt-panel");
        return root;
    }

    private String formatCardShort(Card card) {
        if (card instanceof Standard) {
            Standard sc = (Standard) card;
            return sc.getName() + " of " + sc.getSuit().name();
        }
        return card.getName();
    }

    private String buildActionSummary(String playerName, Card card, int marbleCount) {
        if (card instanceof Standard) {
            int rank = ((Standard) card).getRank();
            if ((rank == 1 || rank == 13) && marbleCount == 0) {
                return playerName + " fielded a marble using " + formatCardShort(card) + "!";
            }
            if ((rank == 10 || rank == 12) && marbleCount == 0) {
                return playerName + " used " + formatCardShort(card) + " to discard an opponent's card!";
            }
            if (rank == 11 && marbleCount == 2) {
                return playerName + " swapped two marbles with " + formatCardShort(card) + "!";
            }
            if (rank == 7 && marbleCount == 2) {
                int s = game.getBoard().getSplitDistance();
                return playerName + " split Seven (" + s + " + " + (7 - s) + ") across two marbles!";
            }
        }
        return playerName + " played " + formatCardShort(card) + ".";
    }

    public static Color toFxColor(Colour c) {
        if (c == null) return Color.GRAY;
        switch (c) {
            case GREEN:  return Color.web("#19A34A");
            case RED:    return Color.web("#D62828");
            case YELLOW: return Color.web("#E6B422");
            case BLUE:   return Color.web("#2667E8");
            default:     return Color.GRAY;
        }
    }
}
