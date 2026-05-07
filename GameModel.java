// GameModel.java
// Responsible for all game state and logic with no Swing dependencies.
// Tracks: player position, alien formation (5x15), one player bullet,
// alien bullets, score, and lives. Drives movement, shooting, and collision.

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class GameModel {

    // -------------------------------------------------------------------------
    // Board
    // -------------------------------------------------------------------------
    public static final int BOARD_WIDTH  = 800;
    public static final int BOARD_HEIGHT = 600;

    // -------------------------------------------------------------------------
    // Player
    // -------------------------------------------------------------------------
    public static final int PLAYER_WIDTH  = 40;
    public static final int PLAYER_HEIGHT = 24;
    public static final int PLAYER_Y      = BOARD_HEIGHT - 60; // fixed vertical position
    public static final int PLAYER_SPEED  = 4;

    private int playerX; // left edge of the player ship

    // -------------------------------------------------------------------------
    // Alien formation
    // -------------------------------------------------------------------------
    public static final int ALIEN_COLS       = 15;
    public static final int ALIEN_ROWS       = 5;
    public static final int ALIEN_WIDTH      = 36;
    public static final int ALIEN_HEIGHT     = 24;
    public static final int ALIEN_H_GAP     = 16; // horizontal gap between aliens
    public static final int ALIEN_V_GAP     = 12; // vertical gap between rows
    public static final int ALIEN_STEP_DOWN = 16; // pixels dropped when hitting an edge
    private static final int ALIEN_START_Y  = 60;

    private final boolean[][] aliensAlive = new boolean[ALIEN_ROWS][ALIEN_COLS];
    private final int[] alienRowX = new int[ALIEN_ROWS];
    private int formationY; // top  edge of the formation bounding box
    private int alienDirX;  // +1 = moving right, -1 = moving left
    private double alienSpeedX = 1.8;
    private double alienStepAccumulatorX = 0.0;
    private int edgeHesitationTicks = 0;
    private boolean pendingDescend = false;
    private boolean pendingDirectionFlip = false;
    private final int[] alienRowYOffset = new int[ALIEN_ROWS];
    private int currentLevel = 1;
    private int levelStartingInvaderCount = ALIEN_ROWS * ALIEN_COLS;
    private int behaviorJukeTicks = 0;
    private int behaviorJukeRow = -1;
    private int behaviorJukeDir = 0;
    private int formationMotionTick = 0;
    private int level2ArchBaseY = ALIEN_START_Y;
    private double level2DownwardDriftAccumulator = 0.0;
    private double level2BounceDescentRemaining = 0.0;
    private double level3DownwardDriftAccumulator = 0.0;
    private double level3TurnaroundDripRemaining = 0.0;
    private double level3CenterOffsetX = 26.0;
    private int level3CenterDirX = 1;
    private int level3SpeedBurstTicks = 0;
    private int level3SpeedBurstCooldownTicks = 180;
    private int level3FeintTicks = 0;
    private int level3FeintReturnDirX = 0;
    private double level3SideSwayPhase = 0.0;
    private final int[] clusterOffsetX = new int[3];

    private static final int MAX_LEVEL = 3;
    private static final int BASE_ALIEN_STEP_DOWN = 16;
    private static final int LEVEL3_LEFT_CLUSTER_OFFSET = 0;
    private static final int LEVEL3_CENTER_CLUSTER_OFFSET = 26;
    private static final int LEVEL3_RIGHT_CLUSTER_OFFSET = 52;
    private static final int LEVEL3_SIDE_SWAY_AMPLITUDE = 6;
    private static final int LEVEL3_SIDE_SWAY_BASE_PERIOD_TICKS = 84;
    private static final boolean[][] LEVEL1_FORMATION_MASK = {
        {false, false, false, false, false, true,  true,  true,  true,  true,  false, false, false, false, false},
        {false, false, false, false, true,  true,  true,  true,  true,  true,  true,  false, false, false, false},
        {false, false, false, true,  true,  true,  false, true,  false, true,  true,  true,  false, false, false},
        {false, false, false, false, true,  true,  true,  true,  true,  true,  true,  false, false, false, false},
        {false, false, true,  false, false, true,  false, true,  false, true,  false, false, true,  false, false}
    };
    private static final boolean[][] LEVEL2_FORMATION_MASK = {
        {false, false, false, true,  true,  true,  true,  true,  true,  true,  true,  true,  false, false, false},
        {false, false, true,  true,  false, false, true,  true,  true,  false, false, true,  true,  false, false},
        {false, true,  true,  true,  true,  true,  true,  true,  true,  true,  true,  true,  true,  true,  false},
        {false, false, false, true,  true,  false, true,  true,  true,  false, true,  true,  false, false, false},
        {false, false, false, false, true,  false, false, false, false, false, true,  false, false, false, false}
    };
    private static final boolean[][] LEVEL3_FORMATION_MASK = {
        {false, true,  false, false, false, true,  true,  true,  true,  false, false, true,  false, false, false},
        {false, true,  true,  false, false, true,  true,  true,  false, false, false, true,  true,  false, false},
        {true,  true,  true,  false, false, false, true,  true,  false, false, true,  true,  true,  false, false},
        {true,  true,  true,  true,  false, false, true,  false, false, false, true,  true,  true,  true,  false},
        {false, false, false, false, false, false, false, false, false, false, false, false, false, false, false}
    };

    private double alienBaseSpeedX = 1.8;
    private double alienMaxSpeedX = 3.2;
    private double alienSpeedPerKillX = 0.06;
    private int alienEdgeHesitationTicks = 10;
    private int alienStepDownPx = BASE_ALIEN_STEP_DOWN;

    // Pixel-rect masks that match the invader silhouettes rendered in GameView.
    // Offsets are relative to each invader's top-left origin (ax, ay).
    private static final int[][] TOP_ALIEN_MASK = {
        {10, 1, 2, 4}, {24, 1, 2, 4}, {13, 2, 10, 2}, {11, 4, 14, 2},
        {8, 6, 20, 3}, {9, 9, 18, 3}, {11, 12, 14, 3}, {13, 15, 10, 2},
        {6, 8, 2, 6}, {28, 8, 2, 6}, {11, 17, 2, 3}, {13, 20, 2, 2},
        {23, 17, 2, 3}, {21, 20, 2, 2}
    };
    private static final int[][] MID_ALIEN_MASK = {
        {17, 1, 2, 2}, {15, 3, 6, 2}, {13, 5, 10, 2}, {10, 7, 16, 2},
        {8, 9, 20, 3}, {6, 12, 24, 3}, {8, 15, 20, 2}, {11, 17, 14, 2},
        {9, 18, 2, 4}, {11, 22, 2, 2}, {14, 18, 2, 3}, {16, 21, 2, 2},
        {19, 18, 2, 4}, {21, 22, 2, 2}, {24, 18, 2, 3}, {26, 21, 2, 2}
    };
    private static final int[][] BOT_ALIEN_MASK = {
        {11, 2, 2, 2}, {23, 2, 2, 2}, {13, 3, 10, 2}, {10, 5, 16, 2},
        {8, 7, 20, 3}, {7, 10, 22, 3}, {10, 13, 16, 2}, {5, 9, 2, 4},
        {29, 9, 2, 4}, {8, 15, 2, 4}, {14, 15, 2, 3}, {20, 15, 2, 3},
        {26, 15, 2, 4}
    };

    // -------------------------------------------------------------------------
    // Player bullet (one at a time)
    // -------------------------------------------------------------------------
    public static final int BULLET_WIDTH        = 4;
    public static final int BULLET_HEIGHT       = 12;
    public static final int PLAYER_BULLET_SPEED = 11; // pixels per tick, upward

    private int     playerBulletX;
    private int     playerBulletY;
    private boolean playerBulletActive = false;

    // -------------------------------------------------------------------------
    // Alien bullets
    // -------------------------------------------------------------------------
    private int alienBulletSpeed = 8; // pixels per tick, downward

    // Each element: int[]{x, y} representing the bullet's top-left corner
    private final List<int[]> alienBullets = new ArrayList<>();
    private long alienShotsFiredCount = 0;

    // 1-in-N chance per column per tick that the bottom-most alien fires
    private int alienFireChance = 280;
    private static final long LEVEL2_FIRE_PULSE_PERIOD_MS = 5200L;
    private static final long LEVEL2_FIRE_PULSE_ACTIVE_MS = 900L;
    private static final int LEVEL2_FIRE_PULSE_CHANCE = 240;
    private final Random random = new Random();

    // -------------------------------------------------------------------------
    // Shields
    // -------------------------------------------------------------------------
    public static final int SHIELD_COUNT      = 5;
    public static final int SHIELD_WIDTH      = 110;
    public static final int SHIELD_HEIGHT     = 20;
    public static final int SHIELD_MAX_HEALTH = 6;

    private final List<Shield> shields = new ArrayList<>();

    // -------------------------------------------------------------------------
    // Score and lives
    // -------------------------------------------------------------------------
    private int score = 0;
    private int lives = 3;
    private long alienKillsCount = 0;
    private int lastDestroyedAlienX = -1;
    private int lastDestroyedAlienY = -1;
    private int lastDestroyedAlienRow = -1;

    // -------------------------------------------------------------------------
    // Game state flags
    // -------------------------------------------------------------------------
    private boolean gameOver  = false;
    private boolean playerWon = false;

    // =========================================================================
    // Constructor / reset
    // =========================================================================

    public GameModel() {
        reset();
    }

    public final void reset() {
        currentLevel = 1;
        applyLevelSettings(currentLevel);
        playerX = (BOARD_WIDTH - PLAYER_WIDTH) / 2;
        resetWaveState();
        alienShotsFiredCount = 0;

        score     = 0;
        lives     = 3;
        alienKillsCount = 0;
        lastDestroyedAlienX = -1;
        lastDestroyedAlienY = -1;
        lastDestroyedAlienRow = -1;
        gameOver  = false;
        playerWon = false;
    }

    /**
     * Prepare the next level while preserving score/lives progression.
     */
    public void startNextLevel(int level) {
        currentLevel = Math.max(1, Math.min(MAX_LEVEL, level));
        applyLevelSettings(currentLevel);
        playerX = (BOARD_WIDTH - PLAYER_WIDTH) / 2;
        resetWaveState();
        lastDestroyedAlienX = -1;
        lastDestroyedAlienY = -1;
        lastDestroyedAlienRow = -1;
        gameOver = false;
        playerWon = false;
    }

    private void applyLevelSettings(int level) {
        switch (level) {
            case 2:
                // Moderate difficulty: faster movement, more aggressive fire, independent row motion adds complexity
                alienBaseSpeedX = 1.62;
                alienMaxSpeedX = 2.85;
                alienSpeedPerKillX = 0.052;
                alienFireChance = 295;
                alienBulletSpeed = 7;
                alienEdgeHesitationTicks = 10;
                alienStepDownPx = BASE_ALIEN_STEP_DOWN;
                break;
            case 3:
                // Hard difficulty: clearly tougher than L2, but with smoother ramp-up
                alienBaseSpeedX = 1.68;
                alienMaxSpeedX = 3.00;
                alienSpeedPerKillX = 0.058;
                alienFireChance = 270;
                alienBulletSpeed = 8;
                alienEdgeHesitationTicks = 8;
                alienStepDownPx = BASE_ALIEN_STEP_DOWN + 1;
                break;
            case 1:
            default:
                // Baseline arcade difficulty: steady, manageable pace
                alienBaseSpeedX = 1.55;
                alienMaxSpeedX = 2.55;
                alienSpeedPerKillX = 0.045;
                alienFireChance = 325;
                alienBulletSpeed = 6;
                alienEdgeHesitationTicks = 12;
                alienStepDownPx = BASE_ALIEN_STEP_DOWN - 1;
                break;
        }
    }

    private void resetWaveState() {
        for (int r = 0; r < ALIEN_ROWS; r++) {
            for (int c = 0; c < ALIEN_COLS; c++) {
                aliensAlive[r][c] = true;
            }
        }

        applyLevelFormationMask();
        levelStartingInvaderCount = countAliveAliens();

        int formationWidth = ALIEN_COLS * (ALIEN_WIDTH + ALIEN_H_GAP) - ALIEN_H_GAP;
        int centeredX = (BOARD_WIDTH - formationWidth) / 2;
        for (int r = 0; r < ALIEN_ROWS; r++) {
            alienRowX[r] = centeredX + getLevelRowStartOffset(r);
        }
        formationY = ALIEN_START_Y;
        alienDirX = 1;
        alienSpeedX = alienBaseSpeedX;
        alienStepAccumulatorX = 0.0;
        edgeHesitationTicks = 0;
        pendingDescend = false;
        pendingDirectionFlip = false;
        behaviorJukeTicks = 0;
        behaviorJukeRow = -1;
        behaviorJukeDir = 0;
        formationMotionTick = 0;
        level2ArchBaseY = formationY;
        level2DownwardDriftAccumulator = 0.0;
        level2BounceDescentRemaining = 0.0;
        level3DownwardDriftAccumulator = 0.0;
        level3TurnaroundDripRemaining = 0.0;
        level3SpeedBurstTicks = 0;
        level3SpeedBurstCooldownTicks = 180;
        level3FeintTicks = 0;
        level3FeintReturnDirX = 0;
        level3SideSwayPhase = 0.0;
        if (currentLevel == 2) {
            initializeLevel2RowMotion();
        } else if (currentLevel == 3) {
            initializeLevel3RowMotion();
        }
        initializeClusterMotion();

        shields.clear();
        initShields();

        playerBulletActive = false;
        alienBullets.clear();
    }

    private void applyLevelFormationMask() {
        switch (currentLevel) {
            case 1 -> applyFormationMask(LEVEL1_FORMATION_MASK);
            case 2 -> applyFormationMask(LEVEL2_FORMATION_MASK);
            case 3 -> applyFormationMask(LEVEL3_FORMATION_MASK);
            default -> {
            }
        }
    }

    private void applyFormationMask(boolean[][] mask) {
        for (int r = 0; r < ALIEN_ROWS; r++) {
            for (int c = 0; c < ALIEN_COLS; c++) {
                aliensAlive[r][c] = aliensAlive[r][c] && mask[r][c];
            }
        }
    }

    private int getLevelRowStartOffset(int row) {
        return switch (currentLevel) {
            case 2 -> {
                int[] offsets = {-8, 3, -5, 3, -7};
                yield offsets[row];
            }
            case 3 -> {
                int[] offsets = {0, 0, 0, 0, 0};
                yield offsets[row];
            }
            default -> 0;
        };
    }

    private void initShields() {
        int invaderBottomY = getLowestAlienBottom();
        int shieldY = invaderBottomY + (PLAYER_Y - invaderBottomY - SHIELD_HEIGHT) / 2;

        int totalShieldWidth = SHIELD_COUNT * SHIELD_WIDTH;
        int gap = (BOARD_WIDTH - totalShieldWidth) / (SHIELD_COUNT + 1);
        for (int i = 0; i < SHIELD_COUNT; i++) {
            int x = gap + i * (SHIELD_WIDTH + gap);
            shields.add(new Shield(x, shieldY, SHIELD_WIDTH, SHIELD_HEIGHT, SHIELD_MAX_HEALTH));
        }
    }

    // =========================================================================
    // Input handlers (called by GameController on key events)
    // =========================================================================

    /** Move the player left, clamped to the board edge. */
    public void moveLeft() {
        playerX = Math.max(0, playerX - PLAYER_SPEED);
    }

    /** Move the player right, clamped to the board edge. */
    public void moveRight() {
        playerX = Math.min(BOARD_WIDTH - PLAYER_WIDTH, playerX + PLAYER_SPEED);
    }

    /** Fire a player bullet from the ship's centre if one isn't already in flight. */
    public void shoot() {
        if (!playerBulletActive) {
            playerBulletX      = playerX + PLAYER_WIDTH / 2 - BULLET_WIDTH / 2;
            playerBulletY      = PLAYER_Y - BULLET_HEIGHT;
            playerBulletActive = true;
        }
    }

    // =========================================================================
    // Game tick — called once per frame by the game loop
    // =========================================================================

    public void update() {
        if (gameOver || playerWon) return;

        advancePlayerBullet();
        moveAlienFormation();
        fireAlienBullets();
        advanceAlienBullets();
        checkCollisions();
        checkWinLose();
    }

    // -------------------------------------------------------------------------
    // Private tick helpers
    // -------------------------------------------------------------------------

    private void advancePlayerBullet() {
        if (!playerBulletActive) return;
        playerBulletY -= PLAYER_BULLET_SPEED;
        if (playerBulletY + BULLET_HEIGHT < 0) {
            playerBulletActive = false; // left the screen
        }
    }

    private void moveAlienFormation() {
        if (currentLevel == 3) {
            moveLevel3CenterClusterShuttle();
            return;
        }

        if (currentLevel == 2) {
            moveLevel2Elliptical();
            return;
        }

        if (edgeHesitationTicks > 0) {
            edgeHesitationTicks--;
            if (edgeHesitationTicks == 0) {
                if (pendingDescend) {
                    pendingDescend = false;
                    formationY += alienStepDownPx;
                    // Speed up slightly on every descent.
                    alienSpeedX = Math.min(alienMaxSpeedX, alienSpeedX + alienSpeedPerKillX);
                    // Pause again after descending, then flip direction.
                    edgeHesitationTicks = alienEdgeHesitationTicks;
                    pendingDirectionFlip = true;
                } else if (pendingDirectionFlip) {
                    alienDirX = -alienDirX;
                    pendingDirectionFlip = false;
                }
            }
            return;
        }

        if (currentLevel == 2) {
            updateHigherLevelBehavior();
        }

        double effectiveAlienSpeedX = alienSpeedX;
        if (currentLevel == 2 && behaviorJukeTicks > 0) {
            effectiveAlienSpeedX *= 1.15;
        }

        alienStepAccumulatorX += alienDirX * effectiveAlienSpeedX;

        int stepX = 0;
        if (alienStepAccumulatorX >= 1.0) {
            stepX = (int) Math.floor(alienStepAccumulatorX);
        } else if (alienStepAccumulatorX <= -1.0) {
            stepX = (int) Math.ceil(alienStepAccumulatorX);
        }
        if (stepX != 0) {
            formationMotionTick++;
        }
        for (int r = 0; r < ALIEN_ROWS; r++) {
            int rowStep = stepX * getRowDirectionMultiplier(r);
            if (currentLevel == 2 && behaviorJukeTicks > 0 && r == behaviorJukeRow) {
                rowStep += behaviorJukeDir;
            }
            rowStep = applyRowPaceVariance(r, rowStep, stepX);
            alienRowX[r] += rowStep;
        }
        alienStepAccumulatorX -= stepX;

        boolean hitRight = false;
        boolean hitLeft = false;

        for (int r = 0; r < ALIEN_ROWS; r++) {
            int[] rowBounds = getRowScreenBounds(r);
            int rowLeft = rowBounds[0];
            int rowRight = rowBounds[1];
            if (rowLeft == Integer.MAX_VALUE || rowRight == Integer.MIN_VALUE) continue;

            hitRight |= (rowRight >= BOARD_WIDTH);
            hitLeft |= (rowLeft <= 0);
        }

        if (hitRight || hitLeft) {
            alienStepAccumulatorX = 0.0;
            for (int r = 0; r < ALIEN_ROWS; r++) {
                int[] rowExtents = getRowHorizontalExtents(r);
                int minExtra = rowExtents[0];
                int maxExtra = rowExtents[1];
                if (minExtra == Integer.MAX_VALUE || maxExtra == Integer.MIN_VALUE) continue;

                int minRowX = -minExtra;
                int maxRowX = BOARD_WIDTH - ALIEN_WIDTH - maxExtra;
                alienRowX[r] = Math.max(minRowX, Math.min(maxRowX, alienRowX[r]));
            }
            // Briefly pause at the edge, then descend.
            edgeHesitationTicks = alienEdgeHesitationTicks;
            pendingDescend = true;
            pendingDirectionFlip = false;
        }
    }

    private void moveLevel3CenterClusterShuttle() {
        // Level 3: center cluster shuttles while side clusters mirror-sway subtly.
        // On each turnaround, formation descends slightly and shuttle speed ramps up.
        updateLevel3BurstState();

        if (edgeHesitationTicks > 0) {
            applyLevel3ContinuousDescent();
            formationMotionTick++;
            updateLevel3SideClusterSway();
            edgeHesitationTicks--;
            if (edgeHesitationTicks == 0) {
                if (pendingDescend) {
                    pendingDescend = false;
                    int turnaroundDrop = Math.max(2, alienStepDownPx / 3);
                    if (random.nextInt(4) == 0) {
                        // Variant turn: defer part of the descent for a softer, less predictable drop profile.
                        level3TurnaroundDripRemaining += turnaroundDrop;
                    } else {
                        formationY += turnaroundDrop;
                    }
                    double speedGainFactor = 0.85 + (random.nextDouble() * 0.30);
                    alienSpeedX = Math.min(alienMaxSpeedX, alienSpeedX + (alienSpeedPerKillX * speedGainFactor));
                    edgeHesitationTicks = alienEdgeHesitationTicks;
                    pendingDirectionFlip = true;
                } else if (pendingDirectionFlip) {
                    int originalDir = level3CenterDirX;
                    level3CenterDirX = -level3CenterDirX;
                    if (isClusterAlive(1) && random.nextInt(100) < 10) {
                        // Feint: briefly reverse, then snap back to original travel direction.
                        level3FeintTicks = 7 + random.nextInt(6);
                        level3FeintReturnDirX = originalDir;
                    }
                    pendingDirectionFlip = false;
                }
            }
            return;
        }

        if (!isClusterAlive(1)) {
            // If the center cluster is gone, keep side clusters alive and threatening.
            applyLevel3ContinuousDescent(1.20);
            formationMotionTick++;
            updateLevel3SideClusterSway();
            return;
        }

        applyLevel3ContinuousDescent();
        formationMotionTick++;
        updateLevel3SideClusterSway();

        double burstMultiplier = (level3SpeedBurstTicks > 0) ? 1.20 : 1.0;
        alienStepAccumulatorX += level3CenterDirX * alienSpeedX * burstMultiplier;

        int stepX = 0;
        if (alienStepAccumulatorX >= 1.0) {
            stepX = (int) Math.floor(alienStepAccumulatorX);
        } else if (alienStepAccumulatorX <= -1.0) {
            stepX = (int) Math.ceil(alienStepAccumulatorX);
        }

        if (stepX == 0) {
            updateLevel3FeintState();
            return;
        }

        alienStepAccumulatorX -= stepX;

        double nextCenterOffset = level3CenterOffsetX + stepX;
        boolean shouldTurn = false;

        int[] leftBounds = getClusterScreenBounds(0, nextCenterOffset);
        int[] centerBounds = getClusterScreenBounds(1, nextCenterOffset);
        int[] rightBounds = getClusterScreenBounds(2, nextCenterOffset);

        if (level3CenterDirX < 0) {
            if (leftBounds[0] != Integer.MAX_VALUE && centerBounds[0] != Integer.MAX_VALUE
                && centerBounds[0] <= leftBounds[1]) {
                nextCenterOffset += (leftBounds[1] - centerBounds[0]);
                shouldTurn = true;
            } else if (centerBounds[0] != Integer.MAX_VALUE && centerBounds[0] <= 0) {
                nextCenterOffset += (0 - centerBounds[0]);
                shouldTurn = true;
            }
        } else {
            if (rightBounds[0] != Integer.MAX_VALUE && centerBounds[0] != Integer.MAX_VALUE
                && centerBounds[1] >= rightBounds[0]) {
                nextCenterOffset += (rightBounds[0] - centerBounds[1]);
                shouldTurn = true;
            } else if (centerBounds[1] != Integer.MIN_VALUE && centerBounds[1] >= BOARD_WIDTH) {
                nextCenterOffset += ((BOARD_WIDTH - 1) - centerBounds[1]);
                shouldTurn = true;
            }
        }

        level3CenterOffsetX = nextCenterOffset;
        clusterOffsetX[1] = (int) Math.round(level3CenterOffsetX);

        if (shouldTurn) {
            alienStepAccumulatorX = 0.0;
            edgeHesitationTicks = alienEdgeHesitationTicks;
            pendingDescend = true;
            pendingDirectionFlip = false;
        }

        updateLevel3FeintState();
    }

    private void applyLevel3ContinuousDescent() {
        applyLevel3ContinuousDescent(1.0);
    }

    private void applyLevel3ContinuousDescent(double rateMultiplier) {
        // Keep all Level 3 clusters (sides + center) descending together over time.
        level3DownwardDriftAccumulator += (0.0065 * rateMultiplier) * alienSpeedX;
        if (level3TurnaroundDripRemaining > 0.0) {
            double dripStep = Math.min(0.18, level3TurnaroundDripRemaining);
            level3DownwardDriftAccumulator += dripStep;
            level3TurnaroundDripRemaining -= dripStep;
        }
        while (level3DownwardDriftAccumulator >= 1.0) {
            formationY++;
            level3DownwardDriftAccumulator -= 1.0;
        }
    }

    private void updateLevel3BurstState() {
        if (level3SpeedBurstTicks > 0) {
            level3SpeedBurstTicks--;
            return;
        }

        if (level3SpeedBurstCooldownTicks > 0) {
            level3SpeedBurstCooldownTicks--;
            return;
        }

        if (random.nextInt(100) < 12) {
            level3SpeedBurstTicks = 30 + random.nextInt(22);
            level3SpeedBurstCooldownTicks = 210 + random.nextInt(160);
        } else {
            level3SpeedBurstCooldownTicks = 42;
        }
    }

    private void updateLevel3FeintState() {
        if (level3FeintTicks <= 0) {
            return;
        }

        level3FeintTicks--;
        if (level3FeintTicks == 0 && level3FeintReturnDirX != 0) {
            level3CenterDirX = level3FeintReturnDirX;
            level3FeintReturnDirX = 0;
        }
    }

    private void moveLevel2Elliptical() {
        // Level 2 uses a cohesive arch swing: left/right sweeps with curved Y path,
        // gradual downward drift, and slight speed-up at each edge touch.
        if (edgeHesitationTicks > 0) {
            edgeHesitationTicks--;
            if (edgeHesitationTicks == 0) {
                if (pendingDescend) {
                    pendingDescend = false;
                    // Spread this bounce descent over the next sweep for smoother motion.
                    level2BounceDescentRemaining += Math.max(4, alienStepDownPx / 2.0);
                    edgeHesitationTicks = alienEdgeHesitationTicks;
                    pendingDirectionFlip = true;
                } else if (pendingDirectionFlip) {
                    alienDirX = -alienDirX;
                    pendingDirectionFlip = false;
                }
            }
            formationY = level2ArchBaseY;
            return;
        }

        alienStepAccumulatorX += alienDirX * alienSpeedX;
        int stepX = 0;
        if (alienStepAccumulatorX >= 1.0) {
            stepX = (int) Math.floor(alienStepAccumulatorX);
        } else if (alienStepAccumulatorX <= -1.0) {
            stepX = (int) Math.ceil(alienStepAccumulatorX);
        }

        if (stepX != 0) {
            formationMotionTick++;
        }

        for (int r = 0; r < ALIEN_ROWS; r++) {
            alienRowX[r] += stepX;
        }
        alienStepAccumulatorX -= stepX;

        // Continuous slow descent even between edge touches.
        level2DownwardDriftAccumulator += 0.004 * alienSpeedX;

        // After each bounce, continue descending smoothly during the next arch.
        if (level2BounceDescentRemaining > 0.0) {
            double smoothStep = Math.min(0.22, level2BounceDescentRemaining);
            level2DownwardDriftAccumulator += smoothStep;
            level2BounceDescentRemaining -= smoothStep;
        }

        while (level2DownwardDriftAccumulator >= 1.0) {
            level2ArchBaseY++;
            level2DownwardDriftAccumulator -= 1.0;
        }

        // Check edge collision
        boolean hitRight = false;
        boolean hitLeft = false;

        for (int r = 0; r < ALIEN_ROWS; r++) {
            int[] rowBounds = getRowScreenBounds(r);
            int rowLeft = rowBounds[0];
            int rowRight = rowBounds[1];
            if (rowLeft == Integer.MAX_VALUE || rowRight == Integer.MIN_VALUE) continue;

            hitRight |= (rowRight >= BOARD_WIDTH);
            hitLeft |= (rowLeft <= 0);
        }

        if (hitRight || hitLeft) {
            alienStepAccumulatorX = 0.0;
            for (int r = 0; r < ALIEN_ROWS; r++) {
                int[] rowExtents = getRowHorizontalExtents(r);
                int minExtra = rowExtents[0];
                int maxExtra = rowExtents[1];
                if (minExtra == Integer.MAX_VALUE || maxExtra == Integer.MIN_VALUE) continue;

                int minRowX = -minExtra;
                int maxRowX = BOARD_WIDTH - ALIEN_WIDTH - maxExtra;
                alienRowX[r] = Math.max(minRowX, Math.min(maxRowX, alienRowX[r]));
            }
            // On every edge bounce, descend immediately and slightly increase speed.
            level2ArchBaseY += Math.max(4, alienStepDownPx / 2);
            alienSpeedX = Math.min(alienMaxSpeedX, alienSpeedX + (alienSpeedPerKillX * 0.30));
            edgeHesitationTicks = alienEdgeHesitationTicks;
            pendingDescend = true;
            pendingDirectionFlip = false;
            formationY = level2ArchBaseY;
            return;
        }

        formationY = level2ArchBaseY + getLevel2ArchYOffset();
    }

    private int getLevel2ArchYOffset() {
        int minLeft = Integer.MAX_VALUE;
        int maxRight = Integer.MIN_VALUE;

        for (int r = 0; r < ALIEN_ROWS; r++) {
            int[] rowBounds = getRowScreenBounds(r);
            int rowLeft = rowBounds[0];
            int rowRight = rowBounds[1];
            if (rowLeft == Integer.MAX_VALUE || rowRight == Integer.MIN_VALUE) {
                continue;
            }
            minLeft = Math.min(minLeft, rowLeft);
            maxRight = Math.max(maxRight, rowRight);
        }

        if (minLeft == Integer.MAX_VALUE || maxRight == Integer.MIN_VALUE) {
            return 0;
        }

        int formationWidth = maxRight - minLeft;
        if (formationWidth <= 0) {
            return 0;
        }

        double centerX = (minLeft + maxRight) / 2.0;
        double minCenter = formationWidth / 2.0;
        double maxCenter = BOARD_WIDTH - (formationWidth / 2.0);
        if (maxCenter <= minCenter) {
            return 0;
        }

        double sweepProgress = (centerX - minCenter) / (maxCenter - minCenter);
        sweepProgress = Math.max(0.0, Math.min(1.0, sweepProgress));

        // Arc peaks in the middle of each sweep, then returns near-zero at edges.
        double archCurve = Math.sin(Math.PI * sweepProgress);
        return (int) Math.round(18.0 * archCurve);
    }

    /** Each tick, each column's bottom-most alive alien has a small chance to fire. */
    private void fireAlienBullets() {
        int effectiveFireChance = alienFireChance;
        if (currentLevel == 2) {
            long phaseMs = System.currentTimeMillis() % LEVEL2_FIRE_PULSE_PERIOD_MS;
            if (phaseMs < LEVEL2_FIRE_PULSE_ACTIVE_MS) {
                effectiveFireChance = LEVEL2_FIRE_PULSE_CHANCE;
            }
        }
        if (currentLevel == 3 && random.nextInt(20) == 0) {
            effectiveFireChance = Math.max(145, effectiveFireChance - 65);
        }

        for (int c = 0; c < ALIEN_COLS; c++) {
            // Find the lowest alive alien in this column
            int bottomRow = -1;
            for (int r = ALIEN_ROWS - 1; r >= 0; r--) {
                if (aliensAlive[r][c]) { bottomRow = r; break; }
            }
            if (bottomRow == -1) continue; // column is empty

            if (random.nextInt(effectiveFireChance) == 0) {
                int bx = getAlienX(bottomRow, c) + ALIEN_WIDTH / 2 - BULLET_WIDTH / 2;
                int by = getAlienY(bottomRow) + ALIEN_HEIGHT;
                alienBullets.add(new int[]{bx, by});
                alienShotsFiredCount++;

                if (currentLevel == 3 && random.nextInt(10) == 0) {
                    int altCol = c + (random.nextBoolean() ? -1 : 1);
                    if (altCol >= 0 && altCol < ALIEN_COLS) {
                        int altBottomRow = -1;
                        for (int r = ALIEN_ROWS - 1; r >= 0; r--) {
                            if (aliensAlive[r][altCol]) {
                                altBottomRow = r;
                                break;
                            }
                        }
                        if (altBottomRow >= 0) {
                            int bx2 = getAlienX(altBottomRow, altCol) + ALIEN_WIDTH / 2 - BULLET_WIDTH / 2;
                            int by2 = getAlienY(altBottomRow) + ALIEN_HEIGHT;
                            alienBullets.add(new int[]{bx2, by2});
                            alienShotsFiredCount++;
                        }
                    }
                }
            }
        }
    }

    private void updateHigherLevelBehavior() {
        if (currentLevel < 2) {
            behaviorJukeTicks = 0;
            behaviorJukeRow = -1;
            behaviorJukeDir = 0;
            return;
        }

        if (behaviorJukeTicks > 0) {
            behaviorJukeTicks--;
            if (behaviorJukeTicks == 0) {
                behaviorJukeRow = -1;
                behaviorJukeDir = 0;
            }
            return;
        }

        int triggerChance = (currentLevel == 3) ? 150 : 260;
        if (random.nextInt(triggerChance) == 0) {
            behaviorJukeTicks = (currentLevel == 3) ? (12 + random.nextInt(8)) : (8 + random.nextInt(6));
            behaviorJukeRow = random.nextInt(ALIEN_ROWS);
            behaviorJukeDir = random.nextBoolean() ? 1 : -1;
        }
    }

    private void advanceAlienBullets() {
        alienBullets.removeIf(b -> {
            b[1] += alienBulletSpeed;
            return b[1] > BOARD_HEIGHT; // remove once off-screen
        });
    }

    private void checkCollisions() {
        // Player bullet vs alien formation
        if (playerBulletActive) {
            if (damageShieldAt(playerBulletX, playerBulletY)) {
                playerBulletActive = false;
            } else {
                outer:
                for (int r = 0; r < ALIEN_ROWS; r++) {
                    for (int c = 0; c < ALIEN_COLS; c++) {
                        if (!aliensAlive[r][c]) continue;
                        int ax = getAlienX(r, c);
                        int ay = getAlienY(r);
                        if (bulletHitsAlienShape(playerBulletX, playerBulletY, r, ax, ay)) {
                            aliensAlive[r][c]  = false;
                            playerBulletActive = false;
                            alienKillsCount++;
                            lastDestroyedAlienX = ax;
                            lastDestroyedAlienY = ay;
                            lastDestroyedAlienRow = r;
                            score += 10 * (ALIEN_ROWS - r); // higher rows are worth more
                            break outer;
                        }
                    }
                }
            }
        }

        // Alien bullets vs player
        alienBullets.removeIf(b -> {
            if (damageShieldAt(b[0], b[1])) {
                return true; // shield absorbs the bullet
            }
            if (rectsOverlap(b[0], b[1], BULLET_WIDTH, BULLET_HEIGHT,
                             playerX, PLAYER_Y, PLAYER_WIDTH, PLAYER_HEIGHT)) {
                lives--;
                return true; // consume the bullet
            }
            return false;
        });
    }

    private boolean damageShieldAt(int bulletX, int bulletY) {
        for (int i = 0; i < shields.size(); i++) {
            Shield shield = shields.get(i);
            if (rectsOverlap(bulletX, bulletY, BULLET_WIDTH, BULLET_HEIGHT,
                             shield.getX(), shield.getY(), shield.getWidth(), shield.getHeight())) {
                shield.damage(1);
                if (shield.getHealth() <= 0) {
                    shields.remove(i);
                }
                return true;
            }
        }
        return false;
    }

    private void checkWinLose() {
        if (lives <= 0) {
            gameOver = true;
            return;
        }

        // Find the bottom-most row that still has at least one alive alien.
        // Using a fixed formationHeight would count dead rows, creating a false
        // gap between the lowest visible alien and the player.
        int lowestAliveRow = -1;
        outer:
        for (int r = ALIEN_ROWS - 1; r >= 0; r--) {
            for (int c = 0; c < ALIEN_COLS; c++) {
                if (aliensAlive[r][c]) { lowestAliveRow = r; break outer; }
            }
        }

        if (lowestAliveRow >= 0) {
            int lowestAlienBottom = getLowestAlienBottom();
            if (lowestAlienBottom >= PLAYER_Y + 8) {
                gameOver = true;
                return;
            }
        }

        // All aliens destroyed
        for (int r = 0; r < ALIEN_ROWS; r++)
            for (int c = 0; c < ALIEN_COLS; c++)
                if (aliensAlive[r][c]) return; // at least one alive, keep playing
        playerWon = true;
    }

    // -------------------------------------------------------------------------
    // AABB collision helper
    // -------------------------------------------------------------------------

    private static boolean rectsOverlap(int x1, int y1, int w1, int h1,
                                        int x2, int y2, int w2, int h2) {
        return x1 < x2 + w2 && x1 + w1 > x2 &&
               y1 < y2 + h2 && y1 + h1 > y2;
    }

    private static boolean bulletHitsAlienShape(int bulletX, int bulletY, int alienRow, int alienX, int alienY) {
        int[][] mask = getAlienMask(alienRow);
        for (int[] segment : mask) {
            if (rectsOverlap(bulletX, bulletY, BULLET_WIDTH, BULLET_HEIGHT,
                             alienX + segment[0], alienY + segment[1], segment[2], segment[3])) {
                return true;
            }
        }
        return false;
    }

    private static int[][] getAlienMask(int alienRow) {
        if (alienRow <= 1) return TOP_ALIEN_MASK;
        if (alienRow <= 3) return MID_ALIEN_MASK;
        return BOT_ALIEN_MASK;
    }

    private int[] getRowScreenBounds(int row) {
        int left = Integer.MAX_VALUE;
        int right = Integer.MIN_VALUE;

        for (int c = 0; c < ALIEN_COLS; c++) {
            if (!aliensAlive[row][c]) {
                continue;
            }
            int ax = getAlienX(row, c);
            left = Math.min(left, ax);
            right = Math.max(right, ax + ALIEN_WIDTH);
        }

        return new int[] { left, right };
    }

    private int[] getRowHorizontalExtents(int row) {
        int minExtra = Integer.MAX_VALUE;
        int maxExtra = Integer.MIN_VALUE;

        for (int c = 0; c < ALIEN_COLS; c++) {
            if (!aliensAlive[row][c]) {
                continue;
            }
            int extra = getAlienX(row, c) - alienRowX[row];
            minExtra = Math.min(minExtra, extra);
            maxExtra = Math.max(maxExtra, extra);
        }

        return new int[] { minExtra, maxExtra };
    }

    private int getRowDirectionMultiplier(int row) {
        return switch (currentLevel) {
            case 1 -> 1;
            case 2 -> {
                // Level 2: rows 0-1 and 4 move right (+1), rows 2-3 move left (-1)
                if (row <= 1 || row == 4) yield 1;
                else yield -1;
            }
            case 3 -> (row % 2 == 0 ? 1 : -1);
            default -> 1;
        };
    }

    private int applyRowPaceVariance(int row, int rowStep, int stepX) {
        if (currentLevel != 2 || stepX == 0) {
            return rowStep;
        }

        int baseDirection = Integer.compare(stepX * getRowDirectionMultiplier(row), 0);
        if (baseDirection == 0) {
            baseDirection = Integer.compare(stepX, 0);
        }

        return switch (row) {
            case 0 -> (formationMotionTick % 4 == 0) ? rowStep + baseDirection : rowStep;
            case 1 -> (formationMotionTick % 3 == 0) ? 0 : rowStep;
            case 2 -> (formationMotionTick % 2 == 0) ? rowStep + baseDirection : rowStep;
            case 3 -> {
                if (formationMotionTick % 4 == 0) {
                    yield 0;
                }
                if (formationMotionTick % 6 == 0) {
                    yield rowStep + baseDirection;
                }
                yield rowStep;
            }
            case 4 -> (formationMotionTick % 5 == 0) ? rowStep - baseDirection : rowStep;
            default -> rowStep;
        };
    }

    private int countAliveAliens() {
        int alive = 0;
        for (int r = 0; r < ALIEN_ROWS; r++) {
            for (int c = 0; c < ALIEN_COLS; c++) {
                if (aliensAlive[r][c]) alive++;
            }
        }
        return alive;
    }

    /**
     * Called after a life is lost and the player chooses to respawn.
     * Keeps current wave progress, but resets the player and clears bullets.
     */
    public void respawnPlayer() {
        playerX = (BOARD_WIDTH - PLAYER_WIDTH) / 2;
        playerBulletActive = false;
        alienBullets.clear();

        // Return the remaining formation to the top without restoring dead aliens.
        int formationWidth = ALIEN_COLS * (ALIEN_WIDTH + ALIEN_H_GAP) - ALIEN_H_GAP;
        int centeredX = (BOARD_WIDTH - formationWidth) / 2;
        for (int r = 0; r < ALIEN_ROWS; r++) {
            alienRowX[r] = centeredX + getLevelRowStartOffset(r);
        }
        formationY = ALIEN_START_Y;
        level2ArchBaseY = formationY;
        level2DownwardDriftAccumulator = 0.0;
        level2BounceDescentRemaining = 0.0;
        level3DownwardDriftAccumulator = 0.0;
        level3TurnaroundDripRemaining = 0.0;
        alienDirX = 1;
        alienSpeedX = alienBaseSpeedX;
        alienStepAccumulatorX = 0.0;
        edgeHesitationTicks = 0;
        pendingDescend = false;
        pendingDirectionFlip = false;
        behaviorJukeTicks = 0;
        behaviorJukeRow = -1;
        behaviorJukeDir = 0;
        formationMotionTick = 0;
        level3SpeedBurstTicks = 0;
        level3SpeedBurstCooldownTicks = 180;
        level3FeintTicks = 0;
        level3FeintReturnDirX = 0;
        level3SideSwayPhase = 0.0;

        if (currentLevel == 2) {
            initializeLevel2RowMotion();
        } else if (currentLevel == 3) {
            initializeLevel3RowMotion();
        }

        initializeClusterMotion();
    }

    private void initializeLevel3RowMotion() {
        for (int r = 0; r < ALIEN_ROWS; r++) {
            alienRowYOffset[r] = 0;
        }
    }

    private void initializeLevel2RowMotion() {
        for (int r = 0; r < ALIEN_ROWS; r++) {
            alienRowYOffset[r] = 0;
        }
    }

    private void initializeClusterMotion() {
        clusterOffsetX[0] = LEVEL3_LEFT_CLUSTER_OFFSET;
        clusterOffsetX[1] = LEVEL3_CENTER_CLUSTER_OFFSET;
        clusterOffsetX[2] = LEVEL3_RIGHT_CLUSTER_OFFSET;
        level3CenterOffsetX = LEVEL3_CENTER_CLUSTER_OFFSET;
        level3CenterDirX = 1;
        level3SideSwayPhase = 0.0;
        updateLevel3SideClusterSway();
    }

    private void updateLevel3SideClusterSway() {
        double periodVariation = 7.0 * Math.sin(formationMotionTick * 0.028);
        double livePeriod = Math.max(64.0, LEVEL3_SIDE_SWAY_BASE_PERIOD_TICKS + periodVariation);
        level3SideSwayPhase += (2.0 * Math.PI) / livePeriod;
        if (level3SideSwayPhase > (2.0 * Math.PI)) {
            level3SideSwayPhase -= (2.0 * Math.PI);
        }

        int sway = (int) Math.round(LEVEL3_SIDE_SWAY_AMPLITUDE * Math.sin(level3SideSwayPhase));

        // Mirror sway: one side shifts opposite to the other.
        clusterOffsetX[0] = LEVEL3_LEFT_CLUSTER_OFFSET + sway;
        clusterOffsetX[2] = LEVEL3_RIGHT_CLUSTER_OFFSET - sway;
    }

    private int getClusterIndexForCol(int col) {
        if (col >= 0 && col <= 4) return 0;
        if (col >= 5 && col <= 9) return 1;
        if (col >= 10 && col <= 14) return 2;
        return -1;
    }

    private boolean isClusterAlive(int cluster) {
        int startCol = switch (cluster) {
            case 0 -> 0;
            case 1 -> 5;
            case 2 -> 10;
            default -> -1;
        };
        if (startCol < 0) {
            return false;
        }

        int endCol = startCol + 4;
        for (int r = 0; r < ALIEN_ROWS; r++) {
            for (int c = startCol; c <= endCol; c++) {
                if (aliensAlive[r][c]) {
                    return true;
                }
            }
        }

        return false;
    }

    private int[] getClusterScreenBounds(int cluster, double centerClusterOffset) {
        int left = Integer.MAX_VALUE;
        int right = Integer.MIN_VALUE;

        int startCol = switch (cluster) {
            case 0 -> 0;
            case 1 -> 5;
            case 2 -> 10;
            default -> -1;
        };
        if (startCol < 0) {
            return new int[] { left, right };
        }

        int endCol = startCol + 4;

        for (int r = 0; r < ALIEN_ROWS; r++) {
            for (int c = startCol; c <= endCol; c++) {
                if (!aliensAlive[r][c]) {
                    continue;
                }

                int baseX = alienRowX[r] + c * (ALIEN_WIDTH + ALIEN_H_GAP);
                int rowOffset = 0;
                if (cluster == 1 && (r == 1 || r == 3)) {
                    rowOffset = (ALIEN_WIDTH + ALIEN_H_GAP) / 2;
                }
                if ((cluster == 0 || cluster == 2) && (r == 0 || r == 2)) {
                    rowOffset = (ALIEN_WIDTH + ALIEN_H_GAP) / 2;
                }

                int clusterOffset = (cluster == 1)
                    ? (int) Math.round(centerClusterOffset)
                    : clusterOffsetX[cluster];

                int ax = baseX + clusterOffset + rowOffset;
                left = Math.min(left, ax);
                right = Math.max(right, ax + ALIEN_WIDTH);
            }
        }

        return new int[] { left, right };
    }

    public int getAlienY(int row) {
        return formationY + row * (ALIEN_HEIGHT + ALIEN_V_GAP) + alienRowYOffset[row];
    }

    private int getLowestAlienBottom() {
        int lowestBottom = formationY;
        for (int r = 0; r < ALIEN_ROWS; r++) {
            for (int c = 0; c < ALIEN_COLS; c++) {
                if (!aliensAlive[r][c]) {
                    continue;
                }
                lowestBottom = Math.max(lowestBottom, getAlienY(r) + ALIEN_HEIGHT);
            }
        }
        return lowestBottom;
    }

    public int getAlienX(int row, int col) {
        int baseX = alienRowX[row] + col * (ALIEN_WIDTH + ALIEN_H_GAP);
        if (currentLevel != 3) {
            return baseX;
        }

        int cluster = getClusterIndexForCol(col);
        if (cluster < 0) {
            return baseX;
        }

        int rowOffset = 0;
        if (cluster == 1 && (row == 1 || row == 3)) {
            // Center the 3-wide and 1-wide reflected center rows on the 4-wide base axis.
            rowOffset = (ALIEN_WIDTH + ALIEN_H_GAP) / 2;
        }
        if ((cluster == 0 || cluster == 2) && (row == 0 || row == 2)) {
            // Center the 1-wide and 3-wide side rows on the same axis as the 2-wide and 4-wide rows.
            rowOffset = (ALIEN_WIDTH + ALIEN_H_GAP) / 2;
        }

        return baseX + clusterOffsetX[cluster] + rowOffset;
    }

    /** Testing helper: force the game-over state immediately. */
    public void debugSetGameOver() {
        gameOver = true;
        playerWon = false;
        lives = 0;
        playerBulletActive = false;
        alienBullets.clear();
    }

    /** Testing helper: force the victory state immediately. */
    public void debugSetPlayerWon() {
        playerWon = true;
        gameOver = false;
        playerBulletActive = false;
        alienBullets.clear();
    }

    // =========================================================================
    // Read-only accessors for GameView
    // =========================================================================

    public int          getPlayerX()            { return playerX; }
    public boolean[][]  getAliensAlive()         { return aliensAlive; }
    public int          getFormationX()          { return alienRowX[0]; }
    public int          getFormationY()          { return formationY; }
    public int          getAlienRowX(int row)    { return alienRowX[row]; }
    public boolean      isPlayerBulletActive()   { return playerBulletActive; }
    public int          getPlayerBulletX()       { return playerBulletX; }
    public int          getPlayerBulletY()       { return playerBulletY; }
    public List<int[]>  getAlienBullets()        { return alienBullets; }
    public long         getAlienShotsFiredCount() { return alienShotsFiredCount; }
    public int          getScore()               { return score; }
    public long         getAlienKillsCount()      { return alienKillsCount; }
    public int          getLastDestroyedAlienX()  { return lastDestroyedAlienX; }
    public int          getLastDestroyedAlienY()  { return lastDestroyedAlienY; }
    public int          getLastDestroyedAlienRow(){ return lastDestroyedAlienRow; }
    public int          getTotalAliens()         { return levelStartingInvaderCount; }
    public int          getDefeatedAliens()      { return getTotalAliens() - countAliveAliens(); }
    public int          getLives()               { return lives; }
    public boolean      isGameOver()             { return gameOver; }
    public boolean      isPlayerWon()            { return playerWon; }
    public List<Shield> getShields()             { return Collections.unmodifiableList(shields); }

    public int getRecommendedTimerIntervalMs() {
        double interval = 22.0 - (alienSpeedX - alienBaseSpeedX) * 2.5;
        return Math.max(10, (int) Math.round(interval));
    }

    public static final class Shield {
        private final int x;
        private final int y;
        private final int width;
        private final int height;
        private final int maxHealth;
        private int health;

        public Shield(int x, int y, int width, int height, int maxHealth) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.maxHealth = maxHealth;
            this.health = maxHealth;
        }

        public int getX() { return x; }
        public int getY() { return y; }
        public int getWidth() { return width; }
        public int getHeight() { return height; }
        public int getHealth() { return health; }
        public int getMaxHealth() { return maxHealth; }

        private void damage(int amount) {
            health = Math.max(0, health - amount);
        }
    }
}
