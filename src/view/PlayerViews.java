package view;

import java.util.ArrayList;

import engine.Game;
import model.player.Player;

/**
 * Holds and refreshes the 4 PlayerView portrait widgets, assigning the human player's
 * chosen Egyptian avatar to Player 0 and the remaining 3 distinct Egyptian portraits &
 * matching boy/girl Egyptian names (Nefertiti, Cleopatra, Ramses, Tutankhamun) to CPU 1..3.
 */
public class PlayerViews {
    private final ArrayList<PlayerView> views = new ArrayList<>();
    private final ArrayList<String> assignedAvatars = new ArrayList<>();
    private final ArrayList<String> displayNames = new ArrayList<>();

    public PlayerViews(Game game, double avatarRadius, String humanAvatarPath) {
        String chosen = (humanAvatarPath != null && !humanAvatarPath.isEmpty())
                ? humanAvatarPath : WelcomeView.AVATAR_PATHS[0];

        assignedAvatars.add(chosen);
        for (String path : WelcomeView.AVATAR_PATHS) {
            if (!path.equals(chosen) && assignedAvatars.size() < 4) {
                assignedAvatars.add(path);
            }
        }
        while (assignedAvatars.size() < 4) {
            assignedAvatars.add(WelcomeView.AVATAR_PATHS[assignedAvatars.size() % WelcomeView.AVATAR_PATHS.length]);
        }

        ArrayList<Player> players = game.getPlayers();
        for (int i = 0; i < players.size(); i++) {
            String avatar = assignedAvatars.get(i);
            String label = (i == 0) ? players.get(i).getName() : WelcomeView.getEgyptianNameForAvatar(avatar);
            displayNames.add(label);
            views.add(new PlayerView(players.get(i), game, avatarRadius, avatar, label));
        }
    }

    public String getAvatarForPlayerIndex(int index) {
        if (index >= 0 && index < assignedAvatars.size()) {
            return assignedAvatars.get(index);
        }
        return WelcomeView.AVATAR_PATHS[0];
    }

    public String getDisplayNameForPlayerIndex(int index) {
        if (index >= 0 && index < displayNames.size()) {
            return displayNames.get(index);
        }
        return "Player";
    }

    public PlayerView get(int index) {
        return views.get(index);
    }

    public ArrayList<PlayerView> getPlayerViews() {
        return views;
    }

    public void refresh() {
        for (PlayerView pv : views) {
            pv.refresh();
        }
    }
}
