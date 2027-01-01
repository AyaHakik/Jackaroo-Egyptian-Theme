package view;

import java.net.URL;

import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

/**
 * Centralized soundtrack (original music.mp3) & SFX controller with mute toggle.
 */
public class SoundManager {
    private static MediaPlayer bgmPlayer;
    private static AudioClip cardClip;
    private static AudioClip moveClip;
    private static AudioClip trapClip;
    private static AudioClip winClip;
    private static boolean muted = false;

    public static void startBackgroundMusic() {
        if (bgmPlayer != null) {
            if (!muted && bgmPlayer.getStatus() != MediaPlayer.Status.PLAYING) {
                bgmPlayer.play();
            }
            return;
        }
        try {
            URL url = SoundManager.class.getResource("/music.mp3");
            if (url != null) {
                Media sound = new Media(url.toExternalForm());
                bgmPlayer = new MediaPlayer(sound);
                bgmPlayer.setCycleCount(MediaPlayer.INDEFINITE);
                bgmPlayer.setMute(muted);
                bgmPlayer.play();
            }
        } catch (Exception e) {
            System.err.println("Could not start background music: " + e.getMessage());
        }
        loadClips();
    }

    private static void loadClips() {
        if (cardClip == null) cardClip = loadClip("/sfx_card.wav", 0.45);
        if (moveClip == null) moveClip = loadClip("/sfx_move.wav", 0.50);
        if (trapClip == null) trapClip = loadClip("/sfx_trap.wav", 0.65);
        if (winClip == null)  winClip  = loadClip("/sfx_win.wav", 0.70);
    }

    private static AudioClip loadClip(String path, double volume) {
        try {
            URL url = SoundManager.class.getResource(path);
            if (url != null) {
                AudioClip clip = new AudioClip(url.toExternalForm());
                clip.setVolume(volume);
                return clip;
            }
        } catch (Exception e) {
            System.err.println("Could not load SFX " + path + ": " + e.getMessage());
        }
        return null;
    }

    public static boolean isMuted() {
        return muted;
    }

    public static void toggleMute() {
        muted = !muted;
        if (bgmPlayer != null) {
            bgmPlayer.setMute(muted);
        }
    }

    public static void playCard() {
        if (!muted && cardClip != null) cardClip.play();
    }

    public static void playMove() {
        if (!muted && moveClip != null) moveClip.play();
    }

    public static void playTrap() {
        if (!muted && trapClip != null) trapClip.play();
    }

    public static void playWin() {
        if (!muted && winClip != null) winClip.play();
    }
}
