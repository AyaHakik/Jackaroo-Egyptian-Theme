package controller;

import java.io.IOException;

import engine.Game;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Screen;
import javafx.stage.Stage;
import model.Colour;
import model.player.Player;
import view.GameView;
import view.SoundManager;
import view.WelcomeView;
import view.WinningView;

/**
 * Main JavaFX Application & MVC Controller for Ancient Egyptian Jackaroo.
 */
public class GameController extends Application {
    private Stage stage;
    private String playerName;
    private String selectedAvatar = WelcomeView.AVATAR_PATHS[0];
    private GameView gameView;
    private WinningView winningView;

    @Override
    public void start(Stage primaryStage) {
        this.stage = primaryStage;
        this.stage.setTitle("Jackaroo");

        try {
            Image icon = new Image(getClass().getResourceAsStream("/icon2.png"));
            stage.getIcons().add(icon);
        } catch (Exception e) {
            System.err.println("Could not load app icon: " + e.getMessage());
        }

        // Clicking 'X' always terminates the game cleanly at any instant
        stage.setOnCloseRequest(ev -> shutdownCleanly());

        // Fit full visual screen bounds without hiding the 'X' close button
        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        stage.setX(bounds.getMinX());
        stage.setY(bounds.getMinY());
        stage.setWidth(bounds.getWidth());
        stage.setHeight(bounds.getHeight());
        stage.setMaximized(true);

        SoundManager.startBackgroundMusic();
        showWelcomeScreen();
        stage.show();
    }

    private void showWelcomeScreen() {
        WelcomeView welcomeView = new WelcomeView();
        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        Scene welcomeScene = new Scene(welcomeView, bounds.getWidth(), bounds.getHeight());
        welcomeScene.getStylesheets().add(getClass().getResource("/view/style.css").toExternalForm());

        Runnable tryStart = () -> {
            String input = welcomeView.getNameField().getText().trim();
            if (input.isEmpty()) {
                welcomeView.showValidationError(true);
            } else {
                welcomeView.showValidationError(false);
                playerName = input;
                selectedAvatar = welcomeView.getSelectedAvatar();
                SoundManager.playCard();
                startNewGame();
            }
        };

        welcomeView.getStartButton().setOnAction(e -> tryStart.run());
        welcomeView.getNameField().setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                tryStart.run();
            }
        });
        welcomeView.getExitButton().setOnAction(e -> shutdownCleanly());

        stage.setScene(welcomeScene);
    }

    private void startNewGame() {
        if (winningView != null) {
            winningView.stopAnimations();
            winningView = null;
        }
        if (gameView != null) {
            gameView.stopTimers();
            gameView = null;
        }

        try {
            Game game = new Game(playerName);
            gameView = new GameView(game, selectedAvatar);
            gameView.setCallbacks(
                    this::showWinningScreen,
                    this::startNewGame,
                    this::shutdownCleanly
            );

            Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
            Scene gameScene = new Scene(gameView, bounds.getWidth(), bounds.getHeight());
            gameScene.getStylesheets().add(getClass().getResource("/view/style.css").toExternalForm());

            gameScene.addEventFilter(KeyEvent.KEY_PRESSED, evt -> {
                KeyCode code = evt.getCode();
                if (code == KeyCode.ENTER) {
                    gameView.handlePlayAction();
                    evt.consume();
                } else if (code == KeyCode.D) {
                    gameView.handleDiscardAction();
                    evt.consume();
                } else if (code == KeyCode.ESCAPE) {
                    gameView.handleDeselectAction();
                    evt.consume();
                } else if (code == KeyCode.DIGIT1 || code == KeyCode.NUMPAD1) {
                    gameView.fieldPlayerShortcut(0);
                    evt.consume();
                } else if (code == KeyCode.DIGIT2 || code == KeyCode.NUMPAD2) {
                    gameView.fieldPlayerShortcut(1);
                    evt.consume();
                } else if (code == KeyCode.DIGIT3 || code == KeyCode.NUMPAD3) {
                    gameView.fieldPlayerShortcut(2);
                    evt.consume();
                } else if (code == KeyCode.DIGIT4 || code == KeyCode.NUMPAD4) {
                    gameView.fieldPlayerShortcut(3);
                    evt.consume();
                } else if (code == KeyCode.M) {
                    gameView.toggleMute();
                    evt.consume();
                }
            });

            stage.setScene(gameScene);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void showWinningScreen() {
        if (gameView == null) return;
        Game game = gameView.getGame();
        Colour winCol = game.checkWin();
        Player winner = null;
        for (Player p : game.getPlayers()) {
            if (p.getColour() == winCol) {
                winner = p;
                break;
            }
        }
        if (winner == null) return;

        winningView = new WinningView(winner, gameView.getAvatarForPlayer(winner), gameView.getDisplayNameForPlayer(winner));
        winningView.getPlayAgainButton().setOnAction(e -> startNewGame());
        winningView.getExitButton().setOnAction(e -> shutdownCleanly());

        Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
        Scene winningScene = new Scene(winningView, bounds.getWidth(), bounds.getHeight());
        winningScene.getStylesheets().add(getClass().getResource("/view/style.css").toExternalForm());
        stage.setScene(winningScene);
    }

    private void shutdownCleanly() {
        if (gameView != null) gameView.stopTimers();
        if (winningView != null) winningView.stopAnimations();
        Platform.exit();
        System.exit(0);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
