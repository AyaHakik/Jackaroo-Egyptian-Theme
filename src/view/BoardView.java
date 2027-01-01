package view;

import java.util.ArrayList;

import engine.Game;
import javafx.scene.effect.DropShadow;
import javafx.scene.effect.InnerShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;

/**
 * Large Ancient Egyptian Turquoise Faience & Cedar-Framed Jackaroo Board
 * matching the exact 100-cell star-tooth cross geometry of the reference board photo.
 */
public class BoardView extends Pane {
    private final Game game;
    private final double boardSize;
    private final double step;
    private final double pitRadius;

    public final ArrayList<Pair> indexToPoint = new ArrayList<>();
    public final ArrayList<ArrayList<Pair>> safeZoneIndexToPoint = new ArrayList<>();
    public final ArrayList<ArrayList<Pair>> homeIndexToPoint = new ArrayList<>();

    // Exact symmetric 25-cell top-right quarter (Base 50 at (2,-10) -> Entry 73 at (10,0))
    // featuring the iconic double-tooth star corners and wide open central arena from the photo.
    private static final double[][] QUARTER_TOP_RIGHT = {
            { 2.00, -10.00 }, // 0: Base
            { 2.00,  -9.00 }, // 1
            { 2.00,  -8.00 }, // 2
            { 2.00,  -7.00 }, // 3
            { 2.00,  -6.00 }, // 4
            { 2.00,  -5.00 }, // 5: Bottom of top arm
            { 3.04,  -5.38 }, // 6: Stepping out to star peak 1
            { 3.60,  -6.34 }, // 7: Star peak 1 tip
            { 4.68,  -6.38 }, // 8: Star peak 1 outer flank
            { 4.56,  -5.30 }, // 9: Descending into diagonal valley
            { 3.74,  -4.48 }, // 10: Valley point (above diagonal)
            { 4.48,  -3.74 }, // 11: Valley point (below diagonal, mirror of 10)
            { 5.30,  -4.56 }, // 12: Rising to star peak 2 (mirror of 9)
            { 6.38,  -4.68 }, // 13: Star peak 2 outer flank (mirror of 8)
            { 6.34,  -3.60 }, // 14: Star peak 2 tip (mirror of 7)
            { 5.38,  -3.04 }, // 15: Stepping into right arm (mirror of 6)
            { 5.00,  -2.00 }, // 16: Inner start of right arm (mirror of 5)
            { 6.00,  -2.00 }, // 17
            { 7.00,  -2.00 }, // 18
            { 8.00,  -2.00 }, // 19
            { 9.00,  -2.00 }, // 20
            { 10.00, -2.00 }, // 21: Outer corner of right arm
            { 10.00, -1.00 }, // 22
            { 10.00,  0.00 }, // 23: Safe Zone Entry for next player
            { 10.00,  1.00 }  // 24
    };

    public BoardView(Game game, double boardSize) {
        this.game = game;
        this.boardSize = boardSize;

        // Track spans [-10u, +10u] = 20u inside the ~81% turquoise interior -> big, chunky pits!
        double usableDiameter = boardSize * 0.785;
        this.step = usableDiameter / 21.1;
        this.pitRadius = step * 0.425;

        this.setPrefSize(boardSize, boardSize);
        this.setMinSize(boardSize, boardSize);
        this.setMaxSize(boardSize, boardSize);

        drawSurface();
        initTrackCells();
        initSafeZones();
        initHomeZones();
    }

    public double getBoardSize() {
        return boardSize;
    }

    public double getPitRadius() {
        return pitRadius;
    }

    public double getStep() {
        return step;
    }

    private void drawSurface() {
        Image surfaceImg = new Image(getClass().getResourceAsStream("/board_surface.png"));
        ImageView bg = new ImageView(surfaceImg);
        bg.setFitWidth(boardSize);
        bg.setFitHeight(boardSize);
        bg.setPreserveRatio(false);

        DropShadow boardShadow = new DropShadow();
        boardShadow.setRadius(26);
        boardShadow.setSpread(0.14);
        boardShadow.setColor(Color.rgb(0, 0, 0, 0.7));
        bg.setEffect(boardShadow);

        this.getChildren().add(bg);
    }

    private Circle createCarvedPit(double x, double y, double r, Color accentRing, boolean isBase, boolean isEntry) {
        RadialGradient pitFill = new RadialGradient(
                315, 0.25, 0.62, 0.62, 0.75, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#2B9480")),
                new Stop(0.55, Color.web("#196D5E")),
                new Stop(1.0, Color.web("#0D463D"))
        );

        Circle pit = new Circle(x, y, r);
        pit.setFill(pitFill);

        InnerShadow inner = new InnerShadow();
        inner.setOffsetX(r * 0.24);
        inner.setOffsetY(r * 0.24);
        inner.setRadius(r * 0.68);
        inner.setColor(Color.rgb(5, 34, 30, 0.8));
        pit.setEffect(inner);

        if (accentRing != null) {
            pit.setStroke(accentRing);
            pit.setStrokeWidth(isBase ? Math.max(2.8, r * 0.28) : Math.max(2.2, r * 0.22));
        } else if (isEntry) {
            pit.setStroke(Color.web("#F3D27A"));
            pit.setStrokeWidth(Math.max(2.0, r * 0.21));
        } else {
            pit.setStroke(Color.web("#86EBD6", 0.82));
            pit.setStrokeWidth(Math.max(1.2, r * 0.12));
        }
        return pit;
    }

    private double[] rotateCW(double x, double y, int quarterTurns) {
        double rx = x, ry = y;
        for (int i = 0; i < (quarterTurns % 4); i++) {
            double nx = -ry;
            double ny = rx;
            rx = nx;
            ry = ny;
        }
        return new double[] { rx, ry };
    }

    private void initTrackCells() {
        double cx = boardSize / 2.0;
        double cy = boardSize / 2.0;

        // Quarter order starting at P0 Base = (-2, +10) clockwise:
        // Q0 (rot 2): Bottom arm -> Bottom-Left star corner -> Left tip (23 = Entry P1)
        // Q1 (rot 3): Left arm   -> Top-Left star corner    -> Top tip (48 = Entry P2)
        // Q2 (rot 0): Top arm    -> Top-Right star corner   -> Right tip (73 = Entry P3)
        // Q3 (rot 1): Right arm  -> Bottom-Right star corner -> Bottom tip (98 = Entry P0)
        int[] rotations = { 2, 3, 0, 1 };

        for (int q = 0; q < 4; q++) {
            for (double[] pt : QUARTER_TOP_RIGHT) {
                double[] r = rotateCW(pt[0], pt[1], rotations[q]);
                double x = cx + r[0] * step;
                double y = cy + r[1] * step;

                int idx = indexToPoint.size();
                indexToPoint.add(new Pair(x, y));

                boolean isBase = (idx % 25 == 0);
                boolean isEntry = ((idx + 2) % 25 == 0);

                Color ring = null;
                if (isBase) {
                    int playerIdx = idx / 25;
                    ring = GameView.toFxColor(game.getPlayers().get(playerIdx).getColour());
                }

                Circle pit = createCarvedPit(x, y, pitRadius, ring, isBase, isEntry);
                this.getChildren().add(pit);

                if (isBase) {
                    Circle goldHalo = new Circle(x, y, pitRadius + 2.8);
                    goldHalo.setFill(Color.TRANSPARENT);
                    goldHalo.setStroke(Color.web("#F5D882", 0.92));
                    goldHalo.setStrokeWidth(1.5);
                    goldHalo.setMouseTransparent(true);
                    this.getChildren().add(goldHalo);
                }
            }
        }
    }

    private void initSafeZones() {
        for (int i = 0; i < 4; i++) {
            safeZoneIndexToPoint.add(new ArrayList<>());
        }

        int[] entryIndices = { 98, 23, 48, 73 };
        double[][] dirs = {
                { 0, -step },
                { step, 0 },
                { 0, step },
                { -step, 0 }
        };

        for (int i = 0; i < 4; i++) {
            Pair entry = indexToPoint.get(entryIndices[i]);
            Color playerColor = GameView.toFxColor(game.getPlayers().get(i).getColour());

            drawEntryArrow(entry.x + dirs[i][0] * 0.5, entry.y + dirs[i][1] * 0.5, dirs[i][0], dirs[i][1]);

            double x = entry.x;
            double y = entry.y;
            for (int j = 0; j < 4; j++) {
                x += dirs[i][0];
                y += dirs[i][1];
                safeZoneIndexToPoint.get(i).add(new Pair(x, y));

                Circle safePit = createCarvedPit(x, y, pitRadius, playerColor, false, false);
                this.getChildren().add(safePit);
            }
        }
    }

    private void drawEntryArrow(double x, double y, double dx, double dy) {
        double len = Math.hypot(dx, dy);
        double ux = dx / len;
        double uy = dy / len;
        double px = -uy;
        double py = ux;
        double s = pitRadius * 0.34;

        Polygon arrow = new Polygon(
                x + ux * s, y + uy * s,
                x - ux * s * 0.7 + px * s * 0.8, y - uy * s * 0.7 + py * s * 0.8,
                x - ux * s * 0.7 - px * s * 0.8, y - uy * s * 0.7 - py * s * 0.8
        );
        arrow.setFill(Color.web("#F5D882", 0.92));
        arrow.setMouseTransparent(true);
        this.getChildren().add(arrow);
    }

    private void initHomeZones() {
        for (int i = 0; i < 4; i++) {
            homeIndexToPoint.add(new ArrayList<>());
        }

        double cx = boardSize / 2.0;
        double cy = boardSize / 2.0;
        double cornerOffset = step * 7.65;

        // Neatly tucked in the 4 open outer corners (clear of the star peaks and corner lotus motifs)
        double[][] centers = {
                { cx - cornerOffset, cy + cornerOffset }, // P0: Bottom-Left
                { cx - cornerOffset, cy - cornerOffset }, // P1: Top-Left
                { cx + cornerOffset, cy - cornerOffset }, // P2: Top-Right
                { cx + cornerOffset, cy + cornerOffset }  // P3: Bottom-Right
        };

        double d = step * 0.92;
        double[][] diamond = {
                { 0, -d },
                { d, 0 },
                { 0, d },
                { -d, 0 }
        };

        for (int i = 0; i < 4; i++) {
            Color playerColor = GameView.toFxColor(game.getPlayers().get(i).getColour());

            Circle alcove = new Circle(centers[i][0], centers[i][1], d + pitRadius * 1.38);
            alcove.setFill(Color.rgb(10, 50, 44, 0.25));
            alcove.setStroke(playerColor.deriveColor(0, 1.0, 1.15, 0.82));
            alcove.setStrokeWidth(2.2);
            alcove.setMouseTransparent(true);
            this.getChildren().add(alcove);

            for (double[] off : diamond) {
                double hx = centers[i][0] + off[0];
                double hy = centers[i][1] + off[1];
                homeIndexToPoint.get(i).add(new Pair(hx, hy));

                Circle pit = createCarvedPit(hx, hy, pitRadius, playerColor, false, false);
                this.getChildren().add(pit);
            }
        }
    }
}
