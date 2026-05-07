// ModelTester.java
// Plain-Java unit tests for GameModel. No test libraries, no Swing imports.
// Run: javac ModelTester.java GameModel.java && java ModelTester

public class ModelTester {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        test_playerCannotMovePastLeftEdge();
        test_playerCannotMovePastRightEdge();
        test_firingWhileBulletInFlightDoesNothing();
        test_bulletThatReachesTopIsRemoved();
        test_destroyingAlienIncreasesScore();
        test_losingAllLivesTriggersGameOver();

        System.out.println("\nResults: " + passed + " passed, " + failed + " failed.");
    }

    // -------------------------------------------------------------------------
    // Test 1 — player cannot move past the left edge
    // -------------------------------------------------------------------------
    private static void test_playerCannotMovePastLeftEdge() {
        GameModel model = new GameModel();
        for (int i = 0; i < 200; i++) model.moveLeft(); // far more than enough
        check("Player cannot move past left edge", model.getPlayerX() == 0);
    }

    // -------------------------------------------------------------------------
    // Test 2 — player cannot move past the right edge
    // -------------------------------------------------------------------------
    private static void test_playerCannotMovePastRightEdge() {
        GameModel model = new GameModel();
        for (int i = 0; i < 200; i++) model.moveRight();
        int expected = GameModel.BOARD_WIDTH - GameModel.PLAYER_WIDTH;
        check("Player cannot move past right edge", model.getPlayerX() == expected);
    }

    // -------------------------------------------------------------------------
    // Test 3 — firing while a bullet is already in flight does nothing
    //
    // shoot() + update() moves the bullet up one tick. A second shoot() must
    // not reset the bullet to its starting Y — the position must remain as
    // it was after the first tick.
    // -------------------------------------------------------------------------
    private static void test_firingWhileBulletInFlightDoesNothing() {
        GameModel model = new GameModel();

        model.shoot();          // first shot — bullet is now active
        model.update();         // bullet advances one tick upward
        int yAfterOneTick = model.getPlayerBulletY();

        model.shoot();          // second shot — must be silently ignored

        boolean stillActive      = model.isPlayerBulletActive();
        boolean positionUnchanged = model.getPlayerBulletY() == yAfterOneTick;
        check("Firing while bullet in flight does nothing", stillActive && positionUnchanged);
    }

    // -------------------------------------------------------------------------
    // Test 4 — a bullet that reaches the top of the board is removed
    //
    // With the player clamped to x=0, bulletX ≈ 18.  The leftmost alien
    // starts at formationX=60 and only moves further right, so bulletX=18
    // never overlaps any alien.  The bullet must travel off the top and be
    // deactivated without hitting anything.
    //
    // Exit condition: bulletY + BULLET_HEIGHT < 0
    //   bulletY starts at PLAYER_Y – BULLET_HEIGHT = 528.
    //   Exits when 528 – t×8 < –12  →  t > 67.5  →  t = 68.
    //   100 ticks gives a comfortable margin.
    // -------------------------------------------------------------------------
    private static void test_bulletThatReachesTopIsRemoved() {
        GameModel model = new GameModel();

        for (int i = 0; i < 200; i++) model.moveLeft(); // playerX = 0, bulletX = 18
        model.shoot();
        for (int i = 0; i < 100; i++) model.update();

        check("Bullet that reaches the top is removed", !model.isPlayerBulletActive());
    }

    // -------------------------------------------------------------------------
    // Test 5 — destroying an alien increases the score
    //
    // After 48 × moveLeft(), playerX = 380 – 240 = 140, bulletX = 158.
    // The bullet travels upward while the formation drifts right (+2 px/tick).
    //
    // At tick t during checkCollisions:
    //   bulletY    = 528 – 8t
    //   col-0 ax   = 60  + 2t      (formationX after this tick's move)
    //   col-0 row-4 ay = 204
    //
    // x-overlap: 158 < (60+2t)+36  AND  162 > (60+2t)  →  31 < t < 51
    // y-overlap: 528–8t < 228      AND  540–8t > 204   →  37.5 < t < 42
    // Combined:  first collision at t = 38.
    //
    // Score awarded: 10 × (ALIEN_ROWS – row) = 10 × (5 – 4) = 10.
    // -------------------------------------------------------------------------
    private static void test_destroyingAlienIncreasesScore() {
        GameModel model = new GameModel();

        for (int i = 0; i < 48; i++) model.moveLeft(); // playerX = 140
        model.shoot();
        for (int i = 0; i < 50; i++) model.update();   // collision at tick 38

        check("Destroying an alien increases the score", model.getScore() > 0);
    }

    // -------------------------------------------------------------------------
    // Test 6 — losing all lives (or alien invasion) triggers the game-over state
    //
    // With no player input the alien formation marches steadily downward.
    // It hits its first edge at tick 92, then bounces every ~122 ticks,
    // dropping 16 px each time.  After 20 drops (tick ≈ 2 410), formationY
    // reaches the player's row and checkWinLose() sets gameOver = true.
    //
    // This is fully deterministic (no player bullets are fired so no aliens
    // die and no random alien-bullet paths matter).  3 000 ticks provides a
    // comfortable margin beyond the invasion point.
    // -------------------------------------------------------------------------
    private static void test_losingAllLivesTriggersGameOver() {
        GameModel model = new GameModel();

        // No moveLeft/moveRight/shoot calls — alien formation invades
        for (int i = 0; i < 3000; i++) model.update();

        check("Losing all lives / alien invasion triggers game-over", model.isGameOver());
    }

    // -------------------------------------------------------------------------
    // Helper
    // -------------------------------------------------------------------------
    private static void check(String description, boolean condition) {
        if (condition) {
            System.out.println("PASS: " + description);
            passed++;
        } else {
            System.out.println("FAIL: " + description);
            failed++;
        }
    }
}
