package engine;

import model.Colour;

public interface BoardListener {
    /** Called whenever a marble falls into a trap cell. */
    void onTrap(Colour marbleColour);
}
