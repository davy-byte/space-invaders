// GameView.java
// Responsible for all rendering. Extends JPanel and is hosted inside a JFrame
// created by GameController. Reads from GameModel only — never mutates state.

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.swing.JPanel;

public class GameView extends JPanel {

    private final GameModel model;
    private boolean startScreenVisible = true;
    private boolean pauseVisible = false;
    private boolean winPreviewVisible = false;
    private boolean debugMenuVisible = false;
    private int debugMenuSelectedIndex = 0;
    private boolean victoryOverlayDeferred = false;
    private boolean playerShipVisible = true;
    private boolean startCountdownVisible = false;
    private int startCountdownNumber = 3;
    private int currentLevel = 1;
    private boolean respawnOverlayVisible = false;
    private int respawnLivesLeft = 0;
    private int explosionX = 0;
    private int explosionY = 0;
    private long explosionStartMs = 0L;
    private boolean saucerExplosionVisible = false;
    private int saucerExplosionCenterX = 0;
    private int saucerExplosionCenterY = 0;
    private long saucerExplosionStartMs = 0L;
    private final List<InvaderExplosion> invaderExplosions = new ArrayList<>();

    // Colours
    private static final Color COLOR_BG           = Color.BLACK;
    private static final Color COLOR_SHIP_PRIMARY  = new Color(235, 240, 248);
    private static final Color COLOR_SHIP_SECONDARY = new Color(150, 165, 185);
    private static final Color COLOR_SHIP_CANOPY   = new Color(110, 185, 255);
    private static final Color COLOR_SHIP_ACCENT_PINK = new Color(255, 92, 154);
    private static final Color COLOR_SHIP_ACCENT_GOLD = new Color(255, 198, 62);
    private static final Color COLOR_ALIEN_TOP     = new Color(255, 58,  88);  // rows 0-1 (worth 30)
    private static final Color COLOR_ALIEN_MID     = new Color(255, 205, 38);  // rows 2-3 (worth 20)
    private static final Color COLOR_ALIEN_BOT     = new Color(48,  200, 255); // row  4   (worth 10)
    private static final Color COLOR_PLAYER_BULLET = Color.WHITE;
    private static final Color COLOR_ALIEN_BULLET  = Color.RED;
    private static final Color COLOR_HUD           = Color.WHITE;
    private static final Color COLOR_OVERLAY_BG    = new Color(0, 0, 0, 180);
    private static final Color COLOR_NEON_GREEN    = new Color(57, 255, 20);
    private static final Color COLOR_SHIP_HIGHLIGHT = new Color(248, 250, 255);
    private static final Color COLOR_ENGINE_METAL  = new Color(105, 120, 145);
    private static final Color COLOR_ENGINE_GLOW   = new Color(115, 220, 255);
    private static final Color COLOR_ALIEN_EYE     = new Color(25, 25, 25);
    private static final Color COLOR_ALIEN_MOUTH   = new Color(35, 20, 20);
    private static final Color COLOR_SAUCER_HULL_LIGHT = new Color(205, 220, 235);
    private static final Color COLOR_SAUCER_HULL_DARK  = new Color(120, 138, 162);
    private static final Color COLOR_SAUCER_DOME       = new Color(115, 220, 255);
    private static final Color COLOR_SAUCER_LIGHT      = new Color(255, 90, 120);
    private static final long START_SAUCER_CYCLE_MS    = 5200L;
    private static final long GAMEPLAY_SAUCER_CYCLE_MS = 7000L;
    private static final int GAMEPLAY_SAUCER_SCALE     = 1;
    private static final int GAMEPLAY_SAUCER_MARGIN_X  = 24;
    private static final int GAMEPLAY_SAUCER_Y         = 42;
    private static final int START_INVADER_BOB_PX      = 6;
    private static final long START_INVADER_BOB_STEP_MS = 850L;
    private static final long EXPLOSION_DURATION_MS = 850L;
    private static final long INVADER_EXPLOSION_DURATION_MS = 180L;
    private static final long SAUCER_EXPLOSION_DURATION_MS = 950L;
    private static final long SHIELD_MATERIALIZE_DURATION_MS = 1000L;
    private static final double SHIELD_MATERIALIZE_STAGGER = 0.08;
    private static final double SHIELD_MATERIALIZE_WINDOW = 0.64;
    private boolean shieldMaterializeActive = false;
    private long shieldMaterializeStartMs = 0L;

    // Fonts
    private static final Font FONT_HUD     = createRetroFont(Font.BOLD, 20);
    private static final Font FONT_START_PROMPT = createRetroFont(Font.BOLD, 28);
    private static final String[] DEBUG_MENU_OPTIONS = {
        "RETURN TO START MENU",
        "START LEVEL 1",
        "START LEVEL 2",
        "START LEVEL 3",
        "SHOW VICTORY MENU",
        "SHOW GAME OVER MENU"
    };

    // Space background: stars and planets seeded once at class load
    private static final int[][] DIM_STARS;     // [x, baseY]
    private static final int[][] BRIGHT_STARS;  // [x, baseY]
    // Planets: [x, phaseOffset, radius, r, g, b]
    private static final int[][] PLANETS;       // [x, phaseOffset, radius, r, g, b]
    private static final float BG_SCROLL_SPEED     = 0.85f;
    private static final float PLANET_SCROLL_SPEED = 0.28f;
    // Vibrant color palette for planets
    private static final int[][] PLANET_COLORS = {
        { 255, 50,  70  },  // vibrant red
        { 255, 150, 30  },  // vibrant orange
        { 50,  255, 100 },  // vibrant green
        { 100, 200, 255 },  // vibrant blue
        { 200, 100, 255 },  // vibrant purple
    };
    static {
        java.util.Random rng = new java.util.Random(0xCAFEBABEL);
        int W = GameModel.BOARD_WIDTH;
        int H = GameModel.BOARD_HEIGHT;
        DIM_STARS = new int[130][2];
        for (int[] star : DIM_STARS) {
            star[0] = rng.nextInt(W);
            star[1] = rng.nextInt(H);
        }
        BRIGHT_STARS = new int[35][2];
        for (int[] star : BRIGHT_STARS) {
            star[0] = rng.nextInt(W);
            star[1] = rng.nextInt(H);
        }
        // Generate planets with random horizontal positions, sizes, and colors
        // Ensure no two planets overlap by checking their collision areas
        PLANETS = new int[5][6];
        for (int i = 0; i < PLANETS.length; i++) {
            int radius = 6 + rng.nextInt(10);  // radius between 6 and 15
            int x = -1;
            int phaseOffset = -1;
            boolean foundValidPosition = false;
            
            // Try up to 180 times to find a comfortably separated position.
            for (int attempts = 0; attempts < 180; attempts++) {
                int candidateX = radius + rng.nextInt(Math.max(1, W - 2 * radius));
                int candidatePhaseOffset = -200 - rng.nextInt(400);  // varied vertical start positions
                
                // Check if this position is too close to any existing planet.
                boolean overlaps = false;
                for (int j = 0; j < i; j++) {
                    int otherX = PLANETS[j][0];
                    int otherRadius = PLANETS[j][2];
                    int otherPhaseOffset = PLANETS[j][1];
                    
                    int horizontalDistance = Math.abs(candidateX - otherX);
                    int phaseDistance = Math.abs(candidatePhaseOffset - otherPhaseOffset);
                    int minHorizontalSeparation = radius + otherRadius + 70;
                    int minPhaseSeparation = radius + otherRadius + 70;
                    
                    // Keep planets separated both across the screen and along their scroll phase.
                    if (horizontalDistance < minHorizontalSeparation
                        && phaseDistance < minPhaseSeparation) {
                        overlaps = true;
                        break;
                    }
                }
                
                if (!overlaps) {
                    x = candidateX;
                    phaseOffset = candidatePhaseOffset;
                    foundValidPosition = true;
                    break;
                }
            }
            
            // Fallback: use a random position if no valid one found
            if (!foundValidPosition) {
                x = radius + rng.nextInt(Math.max(1, W - 2 * radius));
                phaseOffset = -200 - rng.nextInt(400);
            }

            int[] color = PLANET_COLORS[rng.nextInt(PLANET_COLORS.length)];
            PLANETS[i][0] = x;
            PLANETS[i][1] = phaseOffset;
            PLANETS[i][2] = radius;
            PLANETS[i][3] = color[0];
            PLANETS[i][4] = color[1];
            PLANETS[i][5] = color[2];
        }
    }

    // Scrolling offset for the space background (advances each paint call)
    // Kept unwrapped to avoid periodic jump discontinuities in parallax layers.
    private double bgScrollY = 0.0;

    public GameView(GameModel model) {
        this.model = model;
        setPreferredSize(new Dimension(GameModel.BOARD_WIDTH, GameModel.BOARD_HEIGHT));
        setBackground(COLOR_BG);
        setFocusable(true);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        drawSpaceBackground((Graphics2D) g);
        bgScrollY += BG_SCROLL_SPEED;

        if (winPreviewVisible) {
            drawOverlay(g, "INVADERS DEFEATED!", getDefeatedRatioText(), true);
            if (debugMenuVisible) {
                drawDebugMenuOverlay(g);
            }
            return;
        }

        if (startScreenVisible) {
            drawStartScreen(g);
            if (debugMenuVisible) {
                drawDebugMenuOverlay(g);
            }
            return;
        }

        drawAliens(g);
        drawInvaderExplosions((Graphics2D) g);
        drawGameplaySaucer(g);
        if (saucerExplosionVisible) {
            drawSaucerExplosionEffect((Graphics2D) g);
        }
        drawShields((Graphics2D) g);
        if (playerShipVisible) {
            drawPlayer(g);
        }
        drawPlayerBullet(g);
        drawAlienBullets(g);
        drawHUD(g);

        if (startCountdownVisible) {
            drawStartCountdownOverlay(g);
            return;
        }

        if (respawnOverlayVisible) {
            drawRespawnOverlay(g);
            return;
        }

        if (model.isGameOver()) {
            drawOverlay(g, "GAME OVER", getDefeatedRatioText());
        } else if (model.isPlayerWon()) {
            if (victoryOverlayDeferred) {
                if (isSaucerExplosionFinished()) {
                    saucerExplosionVisible = false;
                    victoryOverlayDeferred = false;
                } else {
                    return;
                }
            }
            drawOverlay(g, "INVADERS DEFEATED!", getDefeatedRatioText(), true);
        } else if (pauseVisible) {
            drawPauseOverlay(g);
        }

        if (debugMenuVisible) {
            drawDebugMenuOverlay(g);
        }
    }

    // -------------------------------------------------------------------------
    // Drawing helpers — all read-only access to model
    // -------------------------------------------------------------------------

    private void drawSpaceBackground(Graphics2D g2) {
        int W = GameModel.BOARD_WIDTH;
        int H = GameModel.BOARD_HEIGHT;

        // Gradient: deep navy at top → dark purple at bottom
        g2.setPaint(new java.awt.GradientPaint(
            0, 0,   new Color(6,  8, 28),
            0, H,   new Color(20, 8, 42)
        ));
        g2.fillRect(0, 0, W, H);

        // Dim stars — small single pixels, grey-blue tint
        g2.setColor(new Color(140, 150, 180));
        for (int[] s : DIM_STARS) {
            int sy = (int) positiveMod(s[1] + bgScrollY, H);
            g2.fillRect(s[0], sy, 1, 1);
        }

        // Bright stars — pure white, slightly larger 1px dots
        g2.setColor(new Color(230, 235, 255));
        for (int[] s : BRIGHT_STARS) {
            int sy = (int) positiveMod(s[1] + bgScrollY, H);
            g2.fillRect(s[0], sy, 1, 1);
        }

        // Planets — each one enters from above the screen and exits below.
        // They spawn at random horizontal positions, sizes, and colors.
        if (PLANETS != null) {
            for (int[] p : PLANETS) {
                int px = p[0];
                int r  = p[2];
                double travel = H + (r * 2.0);
                double y = -r + positiveMod(p[1] + (bgScrollY * (PLANET_SCROLL_SPEED / BG_SCROLL_SPEED)), travel);
                int py = (int) Math.round(y);
                drawSphericalPlanet(g2, px, py, r, p[3], p[4], p[5]);
            }
        }
    }

    private void drawSphericalPlanet(Graphics2D g2, int centerX, int centerY, int radius, int r, int gval, int b) {
        // Draw main sphere with radial gradient for 3D appearance
        java.awt.RadialGradientPaint gradient = new java.awt.RadialGradientPaint(
            centerX - radius / 3, centerY - radius / 3,  // bright highlight point (top-left)
            radius * 1.2f,                                // gradient radius
            new float[]{0.0f, 0.6f, 1.0f},
            new Color[]{
                new Color(
                    Math.min(255, r + 100),
                    Math.min(255, gval + 100),
                    Math.min(255, b + 100)
                ),  // bright highlight
                new Color(r, gval, b),  // mid-tone
                new Color(
                    Math.max(0, r - 40),
                    Math.max(0, gval - 40),
                    Math.max(0, b - 40)
                )   // dark edge shadow
            }
        );
        g2.setPaint(gradient);
        g2.fillOval(centerX - radius, centerY - radius, radius * 2, radius * 2);

        // Add a subtle bright rim highlight on the top-left
        g2.setColor(new Color(
            Math.min(255, r + 120),
            Math.min(255, gval + 120),
            Math.min(255, b + 120),
            200
        ));
        g2.fillOval(centerX - radius + 2, centerY - radius + 2, radius / 2, radius / 2);
    }

    private static double positiveMod(double value, double modulus) {
        double result = value % modulus;
        return result < 0 ? result + modulus : result;
    }

    private void drawPlayer(Graphics g) {
        int x = model.getPlayerX();
        int y = GameModel.PLAYER_Y;
        int px = x;

        g.setColor(COLOR_SHIP_PRIMARY);
        g.fillRect(px + 18, y + 0, 4, 2);
        g.fillRect(px + 16, y + 2, 8, 2);
        g.fillRect(px + 14, y + 4, 12, 2);
        g.fillRect(px + 12, y + 6, 16, 2);
        g.fillRect(px + 10, y + 8, 20, 2);
        g.fillRect(px + 8, y + 10, 24, 2);
        g.fillRect(px + 6, y + 12, 28, 2);
        g.fillRect(px + 4, y + 14, 32, 2);
        g.fillRect(px + 6, y + 16, 8, 2);
        g.fillRect(px + 16, y + 16, 8, 2);
        g.fillRect(px + 26, y + 16, 8, 2);
        g.fillRect(px + 8, y + 18, 6, 2);
        g.fillRect(px + 16, y + 18, 8, 2);
        g.fillRect(px + 26, y + 18, 6, 2);

        g.setColor(COLOR_SHIP_SECONDARY);
        g.fillRect(px + 18, y + 2, 4, 14);
        g.fillRect(px + 14, y + 8, 2, 8);
        g.fillRect(px + 24, y + 8, 2, 8);
        g.fillRect(px + 10, y + 12, 2, 4);
        g.fillRect(px + 28, y + 12, 2, 4);

        g.setColor(COLOR_SHIP_ACCENT_PINK);
        g.fillRect(px + 12, y + 10, 2, 6);
        g.fillRect(px + 26, y + 10, 2, 6);
        g.fillRect(px + 8, y + 16, 4, 2);
        g.fillRect(px + 28, y + 16, 4, 2);

        g.setColor(COLOR_SHIP_CANOPY);
        g.fillRect(px + 18, y + 6, 4, 6);
        g.fillRect(px + 16, y + 8, 2, 2);
        g.fillRect(px + 22, y + 8, 2, 2);

        g.setColor(COLOR_SHIP_HIGHLIGHT);
        g.fillRect(px + 18, y + 4, 2, 2);
        g.fillRect(px + 16, y + 6, 2, 2);
        g.fillRect(px + 22, y + 6, 2, 2);
        g.fillRect(px + 14, y + 10, 2, 2);
        g.fillRect(px + 24, y + 10, 2, 2);

        g.setColor(COLOR_ENGINE_METAL);
        g.fillRect(px + 6, y + 20, 6, 2);
        g.fillRect(px + 16, y + 20, 8, 2);
        g.fillRect(px + 28, y + 20, 6, 2);

        g.setColor(COLOR_SHIP_ACCENT_GOLD);
        g.fillRect(px + 8, y + 22, 2, 2);
        g.fillRect(px + 18, y + 22, 4, 2);
        g.fillRect(px + 30, y + 22, 2, 2);

        g.setColor(COLOR_ENGINE_GLOW);
        g.fillRect(px + 8, y + 24, 2, 1);
        g.fillRect(px + 19, y + 24, 2, 1);
        g.fillRect(px + 30, y + 24, 2, 1);
    }

    private void drawAliens(Graphics g) {
        boolean[][] alive = model.getAliensAlive();

        for (int r = 0; r < GameModel.ALIEN_ROWS; r++) {
            for (int c = 0; c < GameModel.ALIEN_COLS; c++) {
                if (!alive[r][c]) continue;
                g.setColor(getAlienColorForAlien(r, c));
                int ax = model.getAlienX(r, c);
                int ay = model.getAlienY(r);
                drawAlienShape(g, ax, ay, r);
            }
        }
    }

    private Color getAlienColorForAlien(int row, int col) {
        if (currentLevel == 3) {
            int cluster = getLevel3ClusterIndex(col);
            if (cluster == 1) {
                if (row == 0) return COLOR_ALIEN_MID;
                if (row == 1) return COLOR_ALIEN_BOT;
                return COLOR_ALIEN_TOP;
            }

            if (row <= 1) return COLOR_ALIEN_TOP;
            if (row == 2) return COLOR_ALIEN_MID;
            return COLOR_ALIEN_BOT;
        }

        // Level 2: custom row colors (0-1 blue, 2-3 red, 4 yellow)
        if (currentLevel == 2) {
            if (row <= 1) return COLOR_ALIEN_BOT;   // blue
            if (row <= 3) return COLOR_ALIEN_TOP;   // red
            return COLOR_ALIEN_MID;                 // yellow
        }

        // Levels 1 and others: default row-based coloring
        if (row <= 1) return COLOR_ALIEN_TOP;
        if (row <= 3) return COLOR_ALIEN_MID;
        return COLOR_ALIEN_BOT;
    }

    private int getLevel3ClusterIndex(int col) {
        if (col >= 0 && col <= 4) return 0;
        if (col >= 5 && col <= 9) return 1;
        if (col >= 10 && col <= 14) return 2;
        return -1;
    }

    /** Draws a simple alien silhouette that differs slightly by row tier. */
    private void drawAlienShape(Graphics g, int x, int y, int row) {
        Color bodyColor = g.getColor();

        if (row <= 1) {
            // Top tier: upright horned fiend with hooves, distinct from the broodling.
            g.fillRect(x + 10, y + 1, 2, 4);
            g.fillRect(x + 24, y + 1, 2, 4);
            g.fillRect(x + 13, y + 2, 10, 2);
            g.fillRect(x + 11, y + 4, 14, 2);
            g.fillRect(x + 8,  y + 6, 20, 3);
            g.fillRect(x + 9,  y + 9, 18, 3);
            g.fillRect(x + 11, y + 12, 14, 3);
            g.fillRect(x + 13, y + 15, 10, 2);

            g.fillRect(x + 6,  y + 8, 2, 6);
            g.fillRect(x + 28, y + 8, 2, 6);
            g.fillRect(x + 11, y + 17, 2, 3);
            g.fillRect(x + 13, y + 20, 2, 2);
            g.fillRect(x + 23, y + 17, 2, 3);
            g.fillRect(x + 21, y + 20, 2, 2);

            g.setColor(COLOR_ALIEN_EYE);
            g.fillRect(x + 12, y + 8, 3, 3);
            g.fillRect(x + 21, y + 8, 3, 3);

            g.setColor(COLOR_ALIEN_MOUTH);
            g.fillRect(x + 14, y + 13, 8, 2);
        } else if (row <= 3) {
            // Mid tier: triangular-headed fiend with wavy tentacles.
            g.fillRect(x + 17, y + 1, 2, 2);
            g.fillRect(x + 15, y + 3, 6, 2);
            g.fillRect(x + 13, y + 5, 10, 2);
            g.fillRect(x + 10, y + 7, 16, 2);
            g.fillRect(x + 8,  y + 9, 20, 3);
            g.fillRect(x + 6,  y + 12, 24, 3);
            g.fillRect(x + 8,  y + 15, 20, 2);
            g.fillRect(x + 11, y + 17, 14, 2);

            g.fillRect(x + 9,  y + 18, 2, 4);
            g.fillRect(x + 11, y + 22, 2, 2);
            g.fillRect(x + 14, y + 18, 2, 3);
            g.fillRect(x + 16, y + 21, 2, 2);
            g.fillRect(x + 19, y + 18, 2, 4);
            g.fillRect(x + 21, y + 22, 2, 2);
            g.fillRect(x + 24, y + 18, 2, 3);
            g.fillRect(x + 26, y + 21, 2, 2);

            g.setColor(COLOR_ALIEN_EYE);
            g.fillRect(x + 11, y + 9, 4, 3);
            g.fillRect(x + 21, y + 9, 4, 3);

            g.setColor(COLOR_ALIEN_MOUTH);
            g.fillRect(x + 14, y + 13, 8, 2);
            g.fillRect(x + 13, y + 15, 2, 2);
            g.fillRect(x + 21, y + 15, 2, 2);
        } else {
            // Bottom tier: smaller crab-like broodling with matching face.
            g.fillRect(x + 11, y + 2, 2, 2);
            g.fillRect(x + 23, y + 2, 2, 2);
            g.fillRect(x + 13, y + 3, 10, 2);
            g.fillRect(x + 10, y + 5, 16, 2);
            g.fillRect(x + 8,  y + 7, 20, 3);
            g.fillRect(x + 7,  y + 10, 22, 3);
            g.fillRect(x + 10, y + 13, 16, 2);

            g.fillRect(x + 5,  y + 9, 2, 4);
            g.fillRect(x + 29, y + 9, 2, 4);
            g.fillRect(x + 8,  y + 15, 2, 4);
            g.fillRect(x + 14, y + 15, 2, 3);
            g.fillRect(x + 20, y + 15, 2, 3);
            g.fillRect(x + 26, y + 15, 2, 4);

            g.setColor(COLOR_ALIEN_EYE);
            g.fillRect(x + 12, y + 8, 3, 3);
            g.fillRect(x + 21, y + 8, 3, 3);

            g.setColor(COLOR_ALIEN_MOUTH);
            g.fillRect(x + 15, y + 11, 6, 2);
        }

        g.setColor(bodyColor);
    }

    private void drawPlayerBullet(Graphics g) {
        if (!model.isPlayerBulletActive()) return;
        g.setColor(COLOR_PLAYER_BULLET);
        g.fillRect(model.getPlayerBulletX(), model.getPlayerBulletY(),
                   GameModel.BULLET_WIDTH, GameModel.BULLET_HEIGHT);
    }

    private void drawAlienBullets(Graphics g) {
        g.setColor(COLOR_ALIEN_BULLET);
        List<int[]> bullets = model.getAlienBullets();
        for (int[] b : bullets) {
            g.fillRect(b[0], b[1], GameModel.BULLET_WIDTH, GameModel.BULLET_HEIGHT);
        }
    }

    private void drawHUD(Graphics g) {
        g.setFont(FONT_HUD);
        g.setColor(COLOR_HUD);
        g.drawString("DEFEATED: " + model.getDefeatedAliens() + "/" + model.getTotalAliens(), 10, 20);

        String levelStr = "LEVEL " + currentLevel;
        FontMetrics fm = g.getFontMetrics();
        int levelX = (GameModel.BOARD_WIDTH - fm.stringWidth(levelStr)) / 2;
        g.drawString(levelStr, levelX, 20);

        String livesStr = "LIVES: " + model.getLives();
        g.drawString(livesStr, GameModel.BOARD_WIDTH - fm.stringWidth(livesStr) - 10, 20);

        // Divider line
        g.setColor(Color.DARK_GRAY);
        g.drawLine(0, 26, GameModel.BOARD_WIDTH, 26);
    }

    private String getDefeatedRatioText() {
        return "DEFEATED: " + model.getDefeatedAliens() + "/" + model.getTotalAliens();
    }

    private void drawGameplaySaucer(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        if (saucerExplosionVisible) {
            g2.dispose();
            return;
        }

        long nowMs = System.currentTimeMillis();
        int saucerScale = GAMEPLAY_SAUCER_SCALE;
        int saucerX = getGameplaySaucerX(nowMs);

        int saucerY = GAMEPLAY_SAUCER_Y;

        int ringFrame = (int) ((nowMs / 110L) % 8L);
        drawPixelSaucer(g2, saucerX, saucerY, saucerScale, ringFrame);
        g2.dispose();
    }

    private int getGameplaySaucerX(long nowMs) {
        int saucerScale = GAMEPLAY_SAUCER_SCALE;
        int saucerPatternWidth = 44;
        int saucerWidth = saucerPatternWidth * saucerScale;
        int minX = GAMEPLAY_SAUCER_MARGIN_X;
        int maxX = GameModel.BOARD_WIDTH - GAMEPLAY_SAUCER_MARGIN_X - saucerWidth;
        int saucerX = minX;

        if (maxX > minX) {
            long elapsed = nowMs % GAMEPLAY_SAUCER_CYCLE_MS;
            double phase = (double) elapsed / (double) GAMEPLAY_SAUCER_CYCLE_MS;
            double eased = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * phase);
            saucerX = minX + (int) Math.round((maxX - minX) * eased);
        }
        return saucerX;
    }

    private void drawSaucerExplosionEffect(Graphics2D g2) {
        long elapsed = System.currentTimeMillis() - saucerExplosionStartMs;
        if (elapsed < 0) elapsed = 0;
        if (elapsed > SAUCER_EXPLOSION_DURATION_MS) return;

        double progress = elapsed / (double) SAUCER_EXPLOSION_DURATION_MS;
        double fade = 1.0 - progress;

        int outerRadius = 16 + (int) Math.round(26.0 * progress);
        int innerRadius = 8 + (int) Math.round(13.0 * progress);
        int sparkOffset = 12 + (int) Math.round(24.0 * progress);

        int outerAlpha = (int) Math.round(200.0 * fade);
        int innerAlpha = (int) Math.round(230.0 * fade);
        int sparkAlpha = (int) Math.round(240.0 * fade);

        g2.setColor(new Color(255, 120, 35, Math.max(0, Math.min(255, outerAlpha))));
        g2.fillOval(saucerExplosionCenterX - outerRadius, saucerExplosionCenterY - outerRadius,
                    outerRadius * 2, outerRadius * 2);

        g2.setColor(new Color(255, 225, 120, Math.max(0, Math.min(255, innerAlpha))));
        g2.fillOval(saucerExplosionCenterX - innerRadius, saucerExplosionCenterY - innerRadius,
                    innerRadius * 2, innerRadius * 2);

        g2.setColor(new Color(255, 170, 70, Math.max(0, Math.min(255, sparkAlpha))));
        g2.fillRect(saucerExplosionCenterX - sparkOffset, saucerExplosionCenterY - 2, 6, 4);
        g2.fillRect(saucerExplosionCenterX + sparkOffset - 6, saucerExplosionCenterY - 2, 6, 4);
        g2.fillRect(saucerExplosionCenterX - 2, saucerExplosionCenterY - sparkOffset, 4, 6);
        g2.fillRect(saucerExplosionCenterX - 2, saucerExplosionCenterY + sparkOffset - 6, 4, 6);
    }

    private boolean isSaucerExplosionFinished() {
        if (!saucerExplosionVisible) return true;
        long elapsed = System.currentTimeMillis() - saucerExplosionStartMs;
        return elapsed >= SAUCER_EXPLOSION_DURATION_MS;
    }

    private void drawOverlay(Graphics g, String headline, String subline) {
        drawOverlay(g, headline, subline, false);
    }

    private void drawOverlay(Graphics g, String headline, String subline, boolean showDefeatedInvaders) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);

        // Semi-transparent backdrop — dark navy tint so the scrolling space
        // background remains visible beneath the overlay text.
        g2.setColor(new Color(4, 6, 24, 200));
        g2.fillRect(0, 0, GameModel.BOARD_WIDTH, GameModel.BOARD_HEIGHT);

        // Headline
        Font headlineFont = fitHeadlineFont(g2, headline, Font.BOLD, 180, GameModel.BOARD_WIDTH - 40);
        g2.setFont(headlineFont);
        g2.setColor(COLOR_NEON_GREEN);
        FontMetrics fm = g2.getFontMetrics();
        int hx = (GameModel.BOARD_WIDTH  - fm.stringWidth(headline)) / 2;
        int hy = getStartTitleTopMargin(g2) + fm.getAscent();
        g2.drawString(headline, hx, hy);

        // Sub-headline (game over flavour text) + damaged skull graphic
        int scoreY = hy + 120; // default for victory screen
        if (!showDefeatedInvaders) {
            String subHeadline = "YOU WERE INVADED!";
            g2.setFont(FONT_START_PROMPT);
            fm = g2.getFontMetrics();
            int shx = (GameModel.BOARD_WIDTH - fm.stringWidth(subHeadline)) / 2;
            int shy = hy + fm.getHeight() + 10;
            g2.setColor(COLOR_NEON_GREEN);
            g2.drawString(subHeadline, shx, shy);

            // Damaged skull at the same vertical position as the invaders
            // on the start screen, centred horizontally.
            int skullScale = 5;
            int skullBaseWidth = 18;
            int skullX = (GameModel.BOARD_WIDTH - skullBaseWidth * skullScale) / 2;
            int skullY = getTitleScreenInvaderShowcaseY();
            drawDamagedSkull(g2, skullX, skullY, skullScale);
        }

        // Match the start screen rhythm: same font size and same 120px drop
        // from the large headline to the first secondary line.
        g2.setFont(FONT_START_PROMPT);
        g2.setColor(COLOR_NEON_GREEN);
        fm = g2.getFontMetrics();
        int sx = (GameModel.BOARD_WIDTH - fm.stringWidth(subline)) / 2;
        g2.drawString(subline, sx, scoreY);

        // Prompt
        String prompt = "PRESS \"R\" TO RESTART";
        fm = g2.getFontMetrics();
        int px = (GameModel.BOARD_WIDTH - fm.stringWidth(prompt)) / 2;
        int promptY = scoreY + fm.getHeight() + 10;
        g2.drawString(prompt, px, promptY);

        String menuPrompt = "PRESS \"M\" TO RETURN TO MAIN MENU";
        int mx = (GameModel.BOARD_WIDTH - fm.stringWidth(menuPrompt)) / 2;
        int menuY = promptY + fm.getHeight() + 8;
        g2.drawString(menuPrompt, mx, menuY);

        if (showDefeatedInvaders) {
            drawDefeatedInvaderShowcase(g2);
        }

        g2.dispose();
    }

    private void drawDamagedSkull(Graphics2D g2, int ox, int oy, int s) {
        Color boneMain   = new Color(228, 216, 194);
        Color boneShadow = new Color(176, 158, 132);
        Color crackLight = new Color(238, 230, 214);
        Color charred    = new Color(52, 44, 36);
        Color deepChar   = new Color(24, 20, 18);
        Color ember      = new Color(255, 128, 40);
        Color emberHot   = new Color(255, 198, 84);
        Color smoke      = new Color(92, 98, 108, 170);
        Color cutout     = new Color(10, 8, 18);

        // Clear skull silhouette: round cranium + cheekbones + jaw.
        g2.setColor(boneMain);
        g2.fillRect(ox + 6*s, oy + 0*s, 6*s, 1*s);
        g2.fillRect(ox + 4*s, oy + 1*s, 10*s, 1*s);
        g2.fillRect(ox + 3*s, oy + 2*s, 12*s, 2*s);
        g2.fillRect(ox + 2*s, oy + 4*s, 14*s, 2*s);
        g2.fillRect(ox + 1*s, oy + 6*s, 16*s, 4*s);
        g2.fillRect(ox + 2*s, oy + 10*s, 14*s, 2*s);
        g2.fillRect(ox + 3*s, oy + 12*s, 12*s, 2*s);
        g2.fillRect(ox + 4*s, oy + 14*s, 10*s, 2*s);
        g2.fillRect(ox + 5*s, oy + 16*s, 8*s, 2*s);

        // Jaw line and teeth zone.
        g2.fillRect(ox + 5*s, oy + 18*s, 8*s, 1*s);
        g2.fillRect(ox + 4*s, oy + 19*s, 10*s, 2*s);
        g2.fillRect(ox + 5*s, oy + 21*s, 8*s, 1*s);

        // Bone shadows to shape cranium and jaw depth.
        g2.setColor(boneShadow);
        g2.fillRect(ox + 11*s, oy + 3*s, 4*s, 3*s);
        g2.fillRect(ox + 10*s, oy + 7*s, 5*s, 3*s);
        g2.fillRect(ox + 9*s, oy + 11*s, 5*s, 3*s);
        g2.fillRect(ox + 8*s, oy + 16*s, 4*s, 2*s);
        g2.fillRect(ox + 9*s, oy + 19*s, 4*s, 2*s);

        // Eye sockets, nose cavity, and cheek hollows.
        g2.setColor(deepChar);
        g2.fillRect(ox + 4*s, oy + 7*s, 4*s, 4*s);
        g2.fillRect(ox + 10*s, oy + 7*s, 4*s, 4*s);
        g2.fillRect(ox + 8*s, oy + 10*s, 2*s, 3*s);
        g2.fillRect(ox + 3*s, oy + 12*s, 2*s, 2*s);
        g2.fillRect(ox + 13*s, oy + 12*s, 2*s, 2*s);

        // Teeth separators so it reads as a skull jaw.
        g2.setColor(cutout);
        g2.fillRect(ox + 6*s, oy + 19*s, 1*s, 3*s);
        g2.fillRect(ox + 8*s, oy + 19*s, 1*s, 3*s);
        g2.fillRect(ox + 10*s, oy + 19*s, 1*s, 3*s);
        g2.fillRect(ox + 12*s, oy + 19*s, 1*s, 2*s);

        // Damage: chipped crown/jaw and side blast notch.
        g2.fillRect(ox + 3*s, oy + 2*s, 2*s, 1*s);
        g2.fillRect(ox + 13*s, oy + 1*s, 2*s, 1*s);
        g2.fillRect(ox + 4*s, oy + 20*s, 1*s, 1*s);
        g2.fillRect(ox + 12*s, oy + 21*s, 1*s, 1*s);
        g2.fillRect(ox + 15*s, oy + 8*s, 2*s, 2*s);

        // Charred patches.
        g2.setColor(charred);
        g2.fillRect(ox + 11*s, oy + 4*s, 4*s, 2*s);
        g2.fillRect(ox + 12*s, oy + 10*s, 3*s, 2*s);
        g2.fillRect(ox + 3*s, oy + 13*s, 3*s, 2*s);
        g2.fillRect(ox + 7*s, oy + 18*s, 3*s, 1*s);

        // Cracks across forehead and cheek.
        g2.setColor(crackLight);
        g2.fillRect(ox + 8*s, oy + 2*s, 1*s, 4*s);
        g2.fillRect(ox + 9*s, oy + 5*s, 1*s, 1*s);
        g2.fillRect(ox + 7*s, oy + 6*s, 1*s, 1*s);
        g2.fillRect(ox + 10*s, oy + 6*s, 1*s, 2*s);
        g2.fillRect(ox + 5*s, oy + 12*s, 1*s, 2*s);

        // Ember glow in one socket and cracked jaw.
        g2.setColor(ember);
        g2.fillRect(ox + 11*s, oy + 8*s, 2*s, 1*s);
        g2.fillRect(ox + 10*s, oy + 20*s, 2*s, 1*s);
        g2.setColor(emberHot);
        g2.fillRect(ox + 12*s, oy + 8*s, 1*s, 1*s);
        g2.fillRect(ox + 11*s, oy + 20*s, 1*s, 1*s);

        // Smoke wisps and ash flecks.
        g2.setColor(smoke);
        g2.fillRect(ox + 8*s, oy - 3*s, 2*s, 2*s);
        g2.fillRect(ox + 7*s, oy - 5*s, 2*s, 2*s);
        g2.fillRect(ox + 11*s, oy - 4*s, 2*s, 3*s);
        g2.fillRect(ox + 12*s, oy - 7*s, 1*s, 2*s);
        g2.fillRect(ox + 4*s, oy + 23*s, 1*s, 1*s);
        g2.fillRect(ox + 14*s, oy + 23*s, 1*s, 1*s);
    }

    private void drawDefeatedInvaderShowcase(Graphics2D g2) {
        int[] rows = {0, 2, 4};
        int scale = 4;
        int topY = getTitleScreenInvaderShowcaseY();
        int invaderWidth = GameModel.ALIEN_WIDTH * scale;
        int spacing = 30;
        int totalWidth = rows.length * invaderWidth + (rows.length - 1) * spacing;
        int startX = (GameModel.BOARD_WIDTH - totalWidth) / 2;

        for (int i = 0; i < rows.length; i++) {
            int x = startX + i * (invaderWidth + spacing);
            drawDefeatedAlienShowcase(g2, x, topY, rows[i], scale);
        }
    }

    private int getTitleScreenInvaderShowcaseY() {
        int titlePromptY = 140 + 120;
        int saucerTopY = titlePromptY + 62;
        return saucerTopY + (16 * 4) + 44;
    }

    private void drawDefeatedAlienShowcase(Graphics2D g2, int x, int y, int row, int scale) {
        Graphics2D scaled = (Graphics2D) g2.create();
        scaled.translate(x, y);
        scaled.scale(scale, scale);
        scaled.setColor(getAlienColorByRow(row));
        drawAlienShape(scaled, 0, 0, row);
        maskAlienEyesForDefeatedLook(scaled, row);
        drawDeadEyes(scaled, row);
        scaled.dispose();
    }

    private void maskAlienEyesForDefeatedLook(Graphics2D g2, int row) {
        if (row <= 1) {
            g2.fillRect(12, 8, 3, 3);
            g2.fillRect(21, 8, 3, 3);
        } else if (row <= 3) {
            g2.fillRect(11, 9, 4, 3);
            g2.fillRect(21, 9, 4, 3);
        } else {
            g2.fillRect(12, 8, 3, 3);
            g2.fillRect(21, 8, 3, 3);
        }
    }

    private void drawDeadEyes(Graphics2D g2, int row) {
        g2.setColor(Color.BLACK);
        if (row <= 1) {
            drawDeadEyeXThin(g2, 11, 7, 5);
            drawDeadEyeXThin(g2, 20, 7, 5);
        } else if (row <= 3) {
            drawDeadEyeXThin(g2, 11, 8, 5);
            drawDeadEyeXThin(g2, 20, 8, 5);
        } else {
            drawDeadEyeXThin(g2, 11, 7, 5);
            drawDeadEyeXThin(g2, 20, 7, 5);
        }
    }

    /** Single-pixel-wide diagonal X for dense-background sprites (e.g. yellow tier). */
    private void drawDeadEyeXThin(Graphics2D g2, int x, int y, int size) {
        for (int i = 0; i < size; i++) {
            g2.fillRect(x + i,             y + i,           1, 1);
            g2.fillRect(x + size - 1 - i,  y + i,           1, 1);
        }
    }

    private void drawStartScreen(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);

        String title = "SPACE INVADERS";
        g2.setFont(fitHeadlineFont(g2, title, Font.BOLD, 180, GameModel.BOARD_WIDTH - 40));
        FontMetrics fm = g2.getFontMetrics();
        int titleWidth = fm.stringWidth(title);
        int tx = (GameModel.BOARD_WIDTH - titleWidth) / 2;
        int ty = 140;

        g2.setColor(COLOR_NEON_GREEN);
        g2.drawString(title, tx, ty);

        String prompt = "PRESS \"R\" TO START";
        g2.setFont(FONT_START_PROMPT);
        fm = g2.getFontMetrics();
        int px = (GameModel.BOARD_WIDTH - fm.stringWidth(prompt)) / 2;
        int py = ty + 120;
        g2.setColor(COLOR_NEON_GREEN);
        g2.drawString(prompt, px, py);

        drawStartScreenShowcase(g2, py + 62, tx, titleWidth);

        g2.dispose();
    }

    private void drawStartScreenShowcase(Graphics2D g2, int topY, int titleX, int titleWidth) {
        long nowMs = System.currentTimeMillis();
        int saucerScale = 4;
        int saucerPatternWidth = 44;
        int saucerWidth = saucerPatternWidth * saucerScale;
        int minX = titleX;
        int maxX = titleX + titleWidth - saucerWidth;
        int saucerX = minX;

        if (maxX > minX) {
            long elapsed = nowMs % START_SAUCER_CYCLE_MS;
            double phase = (double) elapsed / (double) START_SAUCER_CYCLE_MS;
            // Cosine easing: zero velocity at both edges, max velocity near center.
            double eased = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * phase);
            saucerX = minX + (int) Math.round((maxX - minX) * eased);
        }

        int ringFrame = (int) ((nowMs / 110L) % 8L);
        drawPixelSaucer(g2, saucerX, topY, saucerScale, ringFrame);

        int alienY = topY + (16 * saucerScale) + 44;
        int[] rows = {0, 2, 4};
        int invaderScale = 4;
        int invaderWidth = GameModel.ALIEN_WIDTH * invaderScale;
        int spacing = 30;
        int totalWidth = rows.length * invaderWidth + (rows.length - 1) * spacing;
        int startX = (GameModel.BOARD_WIDTH - totalWidth) / 2;
        int bobDir = ((nowMs / START_INVADER_BOB_STEP_MS) % 2L == 0L) ? -1 : 1;

        for (int i = 0; i < rows.length; i++) {
            int x = startX + i * (invaderWidth + spacing);
            int dir = (i == 1) ? -bobDir : bobDir; // middle invader moves opposite to outer pair
            int y = alienY + dir * START_INVADER_BOB_PX;
            drawAlienShowcase(g2, x, y, rows[i], invaderScale);
        }
    }

    private void drawAlienShowcase(Graphics2D g2, int x, int y, int row, int scale) {
        Graphics2D scaled = (Graphics2D) g2.create();
        scaled.translate(x, y);
        scaled.scale(scale, scale);
        scaled.setColor(getAlienColorByRow(row));
        drawAlienShape(scaled, 0, 0, row);
        scaled.dispose();
    }

    private Color getAlienColorByRow(int row) {
        if (row <= 1) return COLOR_ALIEN_TOP;
        if (row <= 3) return COLOR_ALIEN_MID;
        return COLOR_ALIEN_BOT;
    }

    private void drawPixelSaucer(Graphics2D g2, int x, int y, int s, int ringFrame) {
        // Downward glow beam: widens with distance and fades out.
        // Draw first so the saucer renders in front of it.
        int beamTopY = y + 12 * s;
        int beamCenterX = x + 22 * s;
        int segments = 10;
        int segmentH = 2 * s;
        int baseRBeam = 95;
        int baseGBeam = 210;
        int baseBBeam = 255;

        for (int i = 0; i < segments; i++) {
            double t = i / (double) (segments - 1);
            int halfWidth = (int) Math.round((4 + t * 20) * s);
            int alpha = (int) Math.round(120.0 * (1.0 - t) * (1.0 - t));
            if (alpha <= 0) continue;

            int bandY = beamTopY + i * segmentH;
            int width = halfWidth * 2;
            g2.setColor(new Color(baseRBeam, baseGBeam, baseBBeam, Math.max(0, Math.min(255, alpha))));
            g2.fillRect(beamCenterX - halfWidth, bandY, width, segmentH);
        }

        // Outer silhouette (44 x 16)
        g2.setColor(COLOR_SAUCER_HULL_DARK);
        g2.fillRect(x + 6 * s,  y + 2 * s, 32 * s, 1 * s);
        g2.fillRect(x + 4 * s,  y + 3 * s, 36 * s, 1 * s);
        g2.fillRect(x + 2 * s,  y + 4 * s, 40 * s, 2 * s);
        g2.fillRect(x + 1 * s,  y + 6 * s, 42 * s, 2 * s);
        g2.fillRect(x + 0 * s,  y + 8 * s, 44 * s, 4 * s);
        g2.fillRect(x + 2 * s,  y + 12 * s, 40 * s, 2 * s);
        g2.fillRect(x + 6 * s,  y + 14 * s, 32 * s, 1 * s);

        // Upper hull highlight
        g2.setColor(COLOR_SAUCER_HULL_LIGHT);
        g2.fillRect(x + 8 * s,  y + 4 * s, 28 * s, 1 * s);
        g2.fillRect(x + 5 * s,  y + 5 * s, 34 * s, 1 * s);
        g2.fillRect(x + 3 * s,  y + 6 * s, 38 * s, 1 * s);
        g2.fillRect(x + 2 * s,  y + 7 * s, 40 * s, 1 * s);

        // Dome (taller, more bubbled top profile)
        g2.setColor(COLOR_SAUCER_DOME);
        g2.fillRect(x + 20 * s, y - 3 * s, 4 * s, 1 * s);
        g2.fillRect(x + 17 * s, y - 2 * s, 10 * s, 1 * s);
        g2.fillRect(x + 14 * s, y - 1 * s, 16 * s, 1 * s);
        g2.fillRect(x + 12 * s, y + 0 * s, 20 * s, 1 * s);
        g2.fillRect(x + 10 * s, y + 1 * s, 24 * s, 1 * s);
        g2.fillRect(x + 9 * s,  y + 2 * s, 26 * s, 1 * s);
        g2.fillRect(x + 10 * s, y + 3 * s, 24 * s, 1 * s);

        // Rotating underside light ring: keeps the saucer shape stable while
        // a brightness sweep gives the impression of in-place rotation.
        int[] lightXs = {8, 16, 24, 32};
        int baseR = COLOR_SAUCER_LIGHT.getRed();
        int baseG = COLOR_SAUCER_LIGHT.getGreen();
        int baseB = COLOR_SAUCER_LIGHT.getBlue();
        double phase = ringFrame / 2.0; // 0, 0.5, 1.0 ... 3.5
        for (int i = 0; i < lightXs.length; i++) {
            double delta = Math.abs(i - phase);
            double wrapDelta = 4.0 - delta;
            double d = Math.min(delta, wrapDelta);
            int intensity = (int) Math.round(255.0 - 110.0 * d);
            intensity = Math.max(80, Math.min(255, intensity));
            double t = intensity / 255.0;
            int red = (int) Math.round(baseR * (0.45 + 0.55 * t));
            int green = (int) Math.round(baseG * (0.45 + 0.55 * t));
            int blue = (int) Math.round(baseB * (0.45 + 0.55 * t));
            g2.setColor(new Color(red, green, blue));
            g2.fillRect(x + lightXs[i] * s, y + 10 * s, 3 * s, 2 * s);
        }
    }

    private void drawPauseOverlay(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);

        g2.setColor(COLOR_OVERLAY_BG);
        g2.fillRect(0, 0, GameModel.BOARD_WIDTH, GameModel.BOARD_HEIGHT);

        String headline = "PAUSED";
        g2.setFont(fitHeadlineFont(g2, headline, Font.BOLD, 180, GameModel.BOARD_WIDTH - 40));
        g2.setColor(COLOR_NEON_GREEN);
        FontMetrics fm = g2.getFontMetrics();
        int hx = (GameModel.BOARD_WIDTH - fm.stringWidth(headline)) / 2;
        int hy = getStartTitleTopMargin(g2) + fm.getAscent();
        g2.drawString(headline, hx, hy);

        String prompt = " PRESS \"ALT\" TO UNPAUSE ";
        g2.setFont(FONT_START_PROMPT);
        fm = g2.getFontMetrics();
        int px = (GameModel.BOARD_WIDTH - fm.stringWidth(prompt)) / 2;
        int py = hy + 120;
        g2.drawString(prompt, px, py);

        String menuPrompt = "PRESS \"M\" TO RETURN TO MAIN MENU";
        int mx = (GameModel.BOARD_WIDTH - fm.stringWidth(menuPrompt)) / 2;
        int my = py + fm.getHeight() + 8;
        g2.drawString(menuPrompt, mx, my);

        g2.dispose();
    }

    private void drawShields(Graphics2D g2) {
        long nowMs = System.currentTimeMillis();
        double globalProgress = 1.0;
        if (shieldMaterializeActive) {
            long elapsed = Math.max(0L, nowMs - shieldMaterializeStartMs);
            globalProgress = Math.min(1.0, elapsed / (double) SHIELD_MATERIALIZE_DURATION_MS);
            if (globalProgress >= 1.0) {
                shieldMaterializeActive = false;
            }
        }

        List<GameModel.Shield> shields = model.getShields();
        for (int i = 0; i < shields.size(); i++) {
            GameModel.Shield shield = shields.get(i);

            float ratio = (float) shield.getHealth() / (float) shield.getMaxHealth();
            ratio = Math.max(0.0f, Math.min(1.0f, ratio));
            int baseRed = (int) (255 - (255 - 57) * ratio);
            int baseGreen = (int) (49 + (255 - 49) * ratio);
            int baseBlue = (int) (49 - (49 - 20) * ratio);

            if (!shieldMaterializeActive) {
                g2.setColor(new Color(baseRed, baseGreen, baseBlue));
                g2.fillRect(shield.getX(), shield.getY(), shield.getWidth(), shield.getHeight());
                continue;
            }

            double start = i * SHIELD_MATERIALIZE_STAGGER;
            double localProgress = (globalProgress - start) / SHIELD_MATERIALIZE_WINDOW;
            localProgress = Math.max(0.0, Math.min(1.0, localProgress));
            if (localProgress <= 0.0) {
                continue;
            }

            int drawHeight = Math.max(1, (int) Math.round(shield.getHeight() * localProgress));
            int drawY = shield.getY() + (shield.getHeight() - drawHeight);
            int alpha = Math.max(80, Math.min(255, (int) Math.round(255.0 * localProgress)));

            g2.setColor(new Color(baseRed, baseGreen, baseBlue, alpha));
            g2.fillRect(shield.getX(), drawY, shield.getWidth(), drawHeight);

            int glowAlpha = Math.max(0, Math.min(200, (int) Math.round(130.0 * (1.0 - localProgress))));
            if (glowAlpha > 0) {
                g2.setColor(new Color(140, 255, 210, glowAlpha));
                g2.drawRect(shield.getX() - 1, drawY - 1, shield.getWidth() + 1, drawHeight + 1);
            }
        }
    }

    private void drawStartCountdownOverlay(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);

        g2.setColor(new Color(4, 6, 24, 170));
        g2.fillRect(0, 0, GameModel.BOARD_WIDTH, GameModel.BOARD_HEIGHT);

        String headline = "LEVEL " + currentLevel + " STARTS IN";
        g2.setFont(fitHeadlineFont(g2, headline, Font.BOLD, 150, GameModel.BOARD_WIDTH - 60));
        g2.setColor(COLOR_NEON_GREEN);
        FontMetrics headlineFm = g2.getFontMetrics();
        int hx = (GameModel.BOARD_WIDTH - headlineFm.stringWidth(headline)) / 2;
        int hy = getStartTitleTopMargin(g2) + headlineFm.getAscent();
        g2.drawString(headline, hx, hy);

        String count = Integer.toString(startCountdownNumber);
        g2.setFont(fitHeadlineFont(g2, count, Font.BOLD, 220, GameModel.BOARD_WIDTH - 40));
        FontMetrics countFm = g2.getFontMetrics();
        int cx = (GameModel.BOARD_WIDTH - countFm.stringWidth(count)) / 2;
        int cy = hy + headlineFm.getDescent() + countFm.getAscent() + 36;
        g2.drawString(count, cx, cy);

        g2.dispose();
    }

    private void drawRespawnOverlay(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);

        g2.setColor(new Color(4, 6, 24, 210));
        g2.fillRect(0, 0, GameModel.BOARD_WIDTH, GameModel.BOARD_HEIGHT);

        drawPlayerExplosionEffect(g2);

        String livesText = "LIVES LEFT: " + respawnLivesLeft;
        g2.setFont(fitHeadlineFont(g2, livesText, Font.BOLD, 120, GameModel.BOARD_WIDTH - 40));
        g2.setColor(COLOR_NEON_GREEN);
        FontMetrics fm = g2.getFontMetrics();
        int lx = (GameModel.BOARD_WIDTH - fm.stringWidth(livesText)) / 2;
        int ly = getStartTitleTopMargin(g2) + fm.getAscent() + 45;
        g2.drawString(livesText, lx, ly);

        String prompt = "PRESS \"R\" TO RESPAWN";
        g2.setFont(fitHeadlineFont(g2, prompt, Font.BOLD, 96, GameModel.BOARD_WIDTH - 50));
        fm = g2.getFontMetrics();
        int px = (GameModel.BOARD_WIDTH - fm.stringWidth(prompt)) / 2;
        int py = ly + fm.getHeight() + 24;
        g2.drawString(prompt, px, py);

        g2.dispose();
    }

    private void drawDebugMenuOverlay(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);

        g2.setColor(new Color(4, 6, 24, 220));
        g2.fillRect(0, 0, GameModel.BOARD_WIDTH, GameModel.BOARD_HEIGHT);

        String title = "TEST MENU";
        g2.setFont(fitHeadlineFont(g2, title, Font.BOLD, 92, GameModel.BOARD_WIDTH - 80));
        g2.setColor(COLOR_NEON_GREEN);
        FontMetrics titleFm = g2.getFontMetrics();
        int tx = (GameModel.BOARD_WIDTH - titleFm.stringWidth(title)) / 2;
        int ty = getStartTitleTopMargin(g2) + titleFm.getAscent() - 24;
        g2.drawString(title, tx, ty);

        g2.setFont(fitHeadlineFont(g2, "A", Font.BOLD, 40, GameModel.BOARD_WIDTH - 140));
        FontMetrics optionFm = g2.getFontMetrics();
        int optionY = ty + optionFm.getHeight() + 18;

        for (int i = 0; i < DEBUG_MENU_OPTIONS.length; i++) {
            String option = DEBUG_MENU_OPTIONS[i];
            String line = (i == debugMenuSelectedIndex ? "> " : "  ") + option;
            int lx = (GameModel.BOARD_WIDTH - optionFm.stringWidth(line)) / 2;
            g2.setColor(i == debugMenuSelectedIndex ? COLOR_NEON_GREEN : COLOR_HUD);
            g2.drawString(line, lx, optionY + i * (optionFm.getHeight() + 8));
        }

        String hint = "UP/DOWN: SELECT   ENTER: OPEN   P OR ESC: CLOSE";
        g2.setFont(fitHeadlineFont(g2, hint, Font.BOLD, 24, GameModel.BOARD_WIDTH - 80));
        FontMetrics hintFm = g2.getFontMetrics();
        int hx = (GameModel.BOARD_WIDTH - hintFm.stringWidth(hint)) / 2;
        int hy = GameModel.BOARD_HEIGHT - 28;
        g2.setColor(COLOR_HUD);
        g2.drawString(hint, hx, hy);

        g2.dispose();
    }

    private void drawPlayerExplosionEffect(Graphics2D g2) {
        long elapsed = System.currentTimeMillis() - explosionStartMs;
        if (elapsed < 0) elapsed = 0;
        if (elapsed > EXPLOSION_DURATION_MS) return;

        double progress = elapsed / (double) EXPLOSION_DURATION_MS;
        double fade = 1.0 - progress;

        int cx = explosionX + GameModel.PLAYER_WIDTH / 2;
        int cy = explosionY + GameModel.PLAYER_HEIGHT / 2;
        int growth = 18 + (int) Math.round(24.0 * progress);

        int outerAlpha = (int) Math.round(180.0 * fade);
        int innerAlpha = (int) Math.round(210.0 * fade);
        int debrisAlpha = (int) Math.round(230.0 * fade);
        if (outerAlpha <= 0 && innerAlpha <= 0 && debrisAlpha <= 0) return;

        g2.setColor(new Color(255, 130, 35, Math.max(0, Math.min(255, outerAlpha))));
        g2.fillOval(cx - growth, cy - growth, growth * 2, growth * 2);
        g2.setColor(new Color(255, 210, 90, Math.max(0, Math.min(255, innerAlpha))));
        g2.fillOval(cx - growth / 2, cy - growth / 2, growth, growth);

        g2.setColor(new Color(
            COLOR_SHIP_PRIMARY.getRed(),
            COLOR_SHIP_PRIMARY.getGreen(),
            COLOR_SHIP_PRIMARY.getBlue(),
            Math.max(0, Math.min(255, debrisAlpha))
        ));
        g2.fillRect(explosionX + 8, explosionY + 10, 8, 3);
        g2.fillRect(explosionX + 24, explosionY + 12, 10, 3);
        g2.fillRect(explosionX + 15, explosionY + 18, 6, 2);
    }

    private void drawInvaderExplosions(Graphics2D g2) {
        if (invaderExplosions.isEmpty()) return;

        long nowMs = System.currentTimeMillis();
        Iterator<InvaderExplosion> it = invaderExplosions.iterator();
        while (it.hasNext()) {
            InvaderExplosion explosion = it.next();
            long elapsed = nowMs - explosion.startMs;
            if (elapsed < 0) elapsed = 0;
            if (elapsed >= INVADER_EXPLOSION_DURATION_MS) {
                it.remove();
                continue;
            }

            double progress = elapsed / (double) INVADER_EXPLOSION_DURATION_MS;
            double fade = 1.0 - progress;

            int outerRadius = 8 + (int) Math.round(9.0 * progress);
            int innerRadius = 3 + (int) Math.round(4.0 * progress);
            int sparkOffset = 7 + (int) Math.round(8.0 * progress);

            int outerAlpha = (int) Math.round(190.0 * fade);
            int innerAlpha = (int) Math.round(225.0 * fade);
            int sparkAlpha = (int) Math.round(240.0 * fade);

            g2.setColor(new Color(255, 130, 35, Math.max(0, Math.min(255, outerAlpha))));
            g2.fillOval(explosion.centerX - outerRadius, explosion.centerY - outerRadius,
                        outerRadius * 2, outerRadius * 2);

            g2.setColor(new Color(255, 210, 90, Math.max(0, Math.min(255, innerAlpha))));
            g2.fillOval(explosion.centerX - innerRadius, explosion.centerY - innerRadius,
                        innerRadius * 2, innerRadius * 2);

            g2.setColor(new Color(255, 120, 50, Math.max(0, Math.min(255, sparkAlpha))));
            g2.fillRect(explosion.centerX - sparkOffset, explosion.centerY - 1, 3, 2);
            g2.fillRect(explosion.centerX + sparkOffset - 3, explosion.centerY - 1, 3, 2);
            g2.fillRect(explosion.centerX - 1, explosion.centerY - sparkOffset, 2, 3);
            g2.fillRect(explosion.centerX - 1, explosion.centerY + sparkOffset - 3, 2, 3);
        }
    }

    public void setStartScreenVisible(boolean visible) {
        startScreenVisible = visible;
    }

    public void setPauseVisible(boolean visible) {
        pauseVisible = visible;
    }

    public void setWinPreviewVisible(boolean visible) {
        winPreviewVisible = visible;
    }

    public void setVictoryOverlayDeferred(boolean deferred) {
        victoryOverlayDeferred = deferred;
    }

    public void triggerSaucerExplosion() {
        long nowMs = System.currentTimeMillis();
        int saucerX = getGameplaySaucerX(nowMs);
        int saucerY = GAMEPLAY_SAUCER_Y;
        saucerExplosionCenterX = saucerX + (44 * GAMEPLAY_SAUCER_SCALE) / 2;
        saucerExplosionCenterY = saucerY + (16 * GAMEPLAY_SAUCER_SCALE) / 2;
        saucerExplosionStartMs = nowMs;
        saucerExplosionVisible = true;
    }

    public void resetVictorySequenceVisuals() {
        victoryOverlayDeferred = false;
        saucerExplosionVisible = false;
        invaderExplosions.clear();
    }

    public void setPlayerShipVisible(boolean visible) {
        playerShipVisible = visible;
    }

    public void setStartCountdownVisible(boolean visible) {
        startCountdownVisible = visible;
    }

    public void setCurrentLevel(int level) {
        currentLevel = Math.max(1, level);
    }

    public void triggerShieldMaterialization() {
        shieldMaterializeActive = true;
        shieldMaterializeStartMs = System.currentTimeMillis();
    }

    public void setStartCountdownNumber(int number) {
        startCountdownNumber = Math.max(0, number);
    }

    public void setRespawnOverlayVisible(boolean visible, int livesLeft) {
        respawnOverlayVisible = visible;
        respawnLivesLeft = livesLeft;
    }

    public void triggerPlayerExplosion(int x, int y) {
        explosionX = x;
        explosionY = y;
        explosionStartMs = System.currentTimeMillis();
    }

    public void triggerInvaderExplosion(int x, int y, int row) {
        int centerX = x + GameModel.ALIEN_WIDTH / 2;
        int centerY = y + GameModel.ALIEN_HEIGHT / 2;
        invaderExplosions.add(new InvaderExplosion(centerX, centerY, System.currentTimeMillis()));
    }

    private static final class InvaderExplosion {
        final int centerX;
        final int centerY;
        final long startMs;

        InvaderExplosion(int centerX, int centerY, long startMs) {
            this.centerX = centerX;
            this.centerY = centerY;
            this.startMs = startMs;
        }
    }

    public boolean isWinPreviewVisible() {
        return winPreviewVisible;
    }

    public void setDebugMenuVisible(boolean visible) {
        debugMenuVisible = visible;
    }

    public boolean isDebugMenuVisible() {
        return debugMenuVisible;
    }

    public void moveDebugMenuSelection(int delta) {
        int len = DEBUG_MENU_OPTIONS.length;
        debugMenuSelectedIndex = (debugMenuSelectedIndex + delta) % len;
        if (debugMenuSelectedIndex < 0) {
            debugMenuSelectedIndex += len;
        }
    }

    public int getDebugMenuSelectedIndex() {
        return debugMenuSelectedIndex;
    }

    private static Font createRetroFont(int style, int size) {
        String[] preferred = {"Agency FB", "OCR A Extended", "Public Pixel", "Press Start 2P"};
        String[] installed = GraphicsEnvironment
            .getLocalGraphicsEnvironment()
            .getAvailableFontFamilyNames();

        for (String pref : preferred) {
            for (String family : installed) {
                if (family.equalsIgnoreCase(pref)) {
                    return new Font(family, style, size);
                }
            }
        }

        return new Font("Monospaced", style, size);
    }

    private Font fitHeadlineFont(Graphics2D g2, String text, int style, int maxSize, int maxWidth) {
        for (int size = maxSize; size >= 24; size--) {
            Font candidate = createRetroFont(style, size);
            FontMetrics fm = g2.getFontMetrics(candidate);
            if (fm.stringWidth(text) <= maxWidth) {
                return candidate;
            }
        }
        return createRetroFont(style, 24);
    }

    private int getStartTitleTopMargin(Graphics2D g2) {
        Font startTitleFont = fitHeadlineFont(g2, "SPACE INVADERS", Font.BOLD, 180, GameModel.BOARD_WIDTH - 40);
        FontMetrics fm = g2.getFontMetrics(startTitleFont);
        return 140 - fm.getAscent();
    }
}
