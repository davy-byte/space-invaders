// GameController.java
// Entry point and coordinator. Owns the JFrame, wires GameModel and GameView
// together, and drives the game loop.

import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Random;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.swing.AbstractAction;
import javax.swing.JFrame;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class GameController {

    private static final int TICK_MS = 16; // ~62 fps
    private static final int ROUND_START_COUNTDOWN_MS = 4000;
    private static final int MAX_LEVELS = 3;

    private final GameModel model;
    private final GameView  view;
    private final Timer     gameLoop;
    private final Clip      laserClip;
    private final Clip      alienFireClip;
    private final Clip      invaderHitClip;
    private final Clip      explosionClip;
    private final Clip      victoryThemeClip;
    private final Clip      defeatThemeClip;
    private long            lastAlienShotsFiredCount;
    private long            lastAlienKillsCount;
    private int             lastLives;
    private boolean         lastPlayerWon;
    private boolean gameStarted = false;
    private boolean paused = false;
    private boolean countdownActive = false;
    private long    countdownEndMs = 0L;
    private boolean countdownZeroShown = false;
    private boolean awaitingRespawn = false;
    private boolean victoryThemePlayed = false;
    private boolean defeatThemePlayed = false;
    private int currentLevel = 1;

    // Tracks which movement keys are currently held down
    private boolean leftHeld  = false;
    private boolean rightHeld = false;

    public GameController() {
        model = new GameModel();
        view  = new GameView(model);
        laserClip = createLaserClip();
        alienFireClip = createAlienFireClip();
        invaderHitClip = createInvaderHitClip();
        explosionClip = createExplosionClip();
        victoryThemeClip = createVictoryThemeClip();
        defeatThemeClip = createDefeatThemeClip();
        lastAlienShotsFiredCount = model.getAlienShotsFiredCount();
        lastAlienKillsCount = model.getAlienKillsCount();
        lastLives = model.getLives();
        lastPlayerWon = model.isPlayerWon();
        view.setStartScreenVisible(true);
        view.setPauseVisible(false);
        view.setCurrentLevel(currentLevel);
        view.setPlayerShipVisible(true);
        view.resetVictorySequenceVisuals();

        // ---- JFrame setup ------------------------------------------------
        JFrame frame = new JFrame("Space Invaders");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(view);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        // ---- Key bindings (work even without focus issues of KeyListener) --
        bindKey("LEFT_PRESSED",  KeyStroke.getKeyStroke(KeyEvent.VK_LEFT,  0, false), e -> { if (canAcceptGameplayInput()) leftHeld  = true; });
        bindKey("LEFT_RELEASED", KeyStroke.getKeyStroke(KeyEvent.VK_LEFT,  0, true),  e -> leftHeld  = false);
        bindKey("A_PRESSED",     KeyStroke.getKeyStroke(KeyEvent.VK_A,     0, false), e -> { if (canAcceptGameplayInput()) leftHeld  = true; });
        bindKey("A_RELEASED",    KeyStroke.getKeyStroke(KeyEvent.VK_A,     0, true),  e -> leftHeld  = false);
        bindKey("RIGHT_PRESSED", KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0, false), e -> { if (canAcceptGameplayInput()) rightHeld = true; });
        bindKey("RIGHT_RELEASED",KeyStroke.getKeyStroke(KeyEvent.VK_RIGHT, 0, true),  e -> rightHeld = false);
        bindKey("D_PRESSED",     KeyStroke.getKeyStroke(KeyEvent.VK_D,     0, false), e -> { if (canAcceptGameplayInput()) rightHeld = true; });
        bindKey("D_RELEASED",    KeyStroke.getKeyStroke(KeyEvent.VK_D,     0, true),  e -> rightHeld = false);
        bindKey("FIRE",          KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0, false), e -> {
            if (canAcceptGameplayInput() && !model.isGameOver() && !model.isPlayerWon()) {
                boolean wasBulletActive = model.isPlayerBulletActive();
                model.shoot();
                if (!wasBulletActive && model.isPlayerBulletActive()) {
                    playLaserShot();
                }
            }
        });
        bindKey("RESTART",       KeyStroke.getKeyStroke(KeyEvent.VK_R,     0, false), e -> handleStartOrRestart());
        bindKey("MAIN_MENU",     KeyStroke.getKeyStroke(KeyEvent.VK_M,     0, false), e -> handleReturnToMainMenu());
        bindKey("MAIN_MENU_SHIFT", KeyStroke.getKeyStroke(KeyEvent.VK_M, KeyEvent.SHIFT_DOWN_MASK, false), e -> handleReturnToMainMenu());
        bindKey("DEBUG_MENU_TOGGLE", KeyStroke.getKeyStroke(KeyEvent.VK_P, 0, false), e -> toggleDebugMenu());
        bindKey("DEBUG_MENU_UP", KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0, false), e -> moveDebugMenuSelection(-1));
        bindKey("DEBUG_MENU_UP_W", KeyStroke.getKeyStroke(KeyEvent.VK_W, 0, false), e -> moveDebugMenuSelection(-1));
        bindKey("DEBUG_MENU_DOWN", KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0, false), e -> moveDebugMenuSelection(1));
        bindKey("DEBUG_MENU_DOWN_S", KeyStroke.getKeyStroke(KeyEvent.VK_S, 0, false), e -> moveDebugMenuSelection(1));
        bindKey("DEBUG_MENU_SELECT_ENTER", KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0, false), e -> runDebugMenuSelection());
        bindKey("DEBUG_MENU_CLOSE", KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0, false), e -> closeDebugMenu());
        bindKey("PAUSE_TOGGLE_ALT",       KeyStroke.getKeyStroke("pressed ALT"), e -> togglePause());
        bindKey("PAUSE_TOGGLE_ALT_GRAPH", KeyStroke.getKeyStroke("pressed ALT_GRAPH"), e -> togglePause());

        // Some platforms do not reliably deliver modifier-only key bindings.
        // This dispatcher ensures Alt/AltGr can always toggle pause.
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if (e.getID() == KeyEvent.KEY_PRESSED
                && (e.getKeyCode() == KeyEvent.VK_ALT || e.getKeyCode() == KeyEvent.VK_ALT_GRAPH)) {
                togglePause();
                return true;
            }
            return false;
        });

        // ---- Game loop ---------------------------------------------------
        gameLoop = new Timer(TICK_MS, e -> tick());
        gameLoop.setCoalesce(true);
        gameLoop.start();

        view.requestFocusInWindow();
        view.repaint();
    }

    // -------------------------------------------------------------------------
    // Game loop tick
    // -------------------------------------------------------------------------

    private void tick() {
        if (view.isWinPreviewVisible()) {
            view.repaint();
            return;
        }

        if (!gameStarted) {
            view.repaint();
            return;
        }

        if (view.isDebugMenuVisible()) {
            view.repaint();
            return;
        }

        updateEndMenuThemes();

        if (countdownActive) {
            updateRoundStartCountdown();
            view.repaint();
            return;
        }

        if (awaitingRespawn) {
            view.repaint();
            return;
        }

        if (paused) return;

        if (model.isGameOver() || model.isPlayerWon()) {
            leftHeld = false;
            rightHeld = false;
            view.repaint();
            return;
        }

        // Apply held movement keys before updating physics
        if (leftHeld)  model.moveLeft();
        if (rightHeld) model.moveRight();

        model.update();
        detectAlienKillsAndTriggerEffects();
        detectWinAndTriggerVictorySequence();
        detectLifeLossAndHandleRespawn();

        if (awaitingRespawn) {
            lastAlienShotsFiredCount = model.getAlienShotsFiredCount();
            view.repaint();
            return;
        }

        long currentAlienShotsFiredCount = model.getAlienShotsFiredCount();
        long newAlienShots = currentAlienShotsFiredCount - lastAlienShotsFiredCount;
        if (newAlienShots > 0) {
            for (long i = 0; i < newAlienShots; i++) {
                playAlienFireShot();
            }
        }
        lastAlienShotsFiredCount = currentAlienShotsFiredCount;
        view.repaint();
    }

    // -------------------------------------------------------------------------
    // Restart
    // -------------------------------------------------------------------------

    private void restart() {
        hideWinPreview();
        currentLevel = 1;
        model.reset();
        lastAlienShotsFiredCount = model.getAlienShotsFiredCount();
        lastAlienKillsCount = model.getAlienKillsCount();
        lastLives = model.getLives();
        lastPlayerWon = model.isPlayerWon();
        gameStarted = true;
        paused = false;
        awaitingRespawn = false;
        victoryThemePlayed = false;
        defeatThemePlayed = false;
        view.setStartScreenVisible(false);
        view.setPauseVisible(false);
        view.setCurrentLevel(currentLevel);
        view.setPlayerShipVisible(true);
        view.resetVictorySequenceVisuals();
        view.setRespawnOverlayVisible(false, model.getLives());
        leftHeld = false;
        rightHeld = false;
        beginRoundStartCountdown();
        if (!gameLoop.isRunning()) {
            gameLoop.start();
        }
        view.repaint();
    }

    private void handleStartOrRestart() {
        if (view.isWinPreviewVisible()) {
            hideWinPreview();
            if (gameStarted) {
                restart();
            } else {
                gameStarted = true;
                paused = false;
                awaitingRespawn = false;
                currentLevel = 1;
                view.setStartScreenVisible(false);
                view.setPauseVisible(false);
                view.setCurrentLevel(currentLevel);
                view.setPlayerShipVisible(true);
                view.resetVictorySequenceVisuals();
                view.setRespawnOverlayVisible(false, model.getLives());
                leftHeld = false;
                rightHeld = false;
                beginRoundStartCountdown();
                gameLoop.start();
                view.repaint();
            }
            return;
        }

        hideWinPreview();

        if (awaitingRespawn) {
            handleRespawn();
            return;
        }

        if (!gameStarted) {
            gameStarted = true;
            paused = false;
            awaitingRespawn = false;
            currentLevel = 1;
            victoryThemePlayed = false;
            defeatThemePlayed = false;
            view.setStartScreenVisible(false);
            view.setPauseVisible(false);
            view.setCurrentLevel(currentLevel);
            view.setPlayerShipVisible(true);
            view.resetVictorySequenceVisuals();
            view.setRespawnOverlayVisible(false, model.getLives());
            leftHeld = false;
            rightHeld = false;
            beginRoundStartCountdown();
            gameLoop.start();
            view.repaint();
            return;
        }

        if (model.isGameOver() || model.isPlayerWon()) {
            restart();
        }
    }

    private void togglePause() {
        if (view.isWinPreviewVisible()) {
            return;
        }

        if (!gameStarted || model.isGameOver() || model.isPlayerWon() || countdownActive || awaitingRespawn) {
            return;
        }

        paused = !paused;
        leftHeld = false;
        rightHeld = false;
        view.setPauseVisible(paused);

        if (paused) {
            gameLoop.stop();
        } else if (!gameLoop.isRunning()) {
            gameLoop.start();
        }
        view.repaint();
    }

    private void handleReturnToMainMenu() {
        // Allowed while paused, game over, victory screen, or win preview.
        if (!(view.isWinPreviewVisible() || paused || model.isGameOver() || model.isPlayerWon())) {
            return;
        }

        returnToStartMenu();
    }

    private void returnToStartMenu() {

        view.setWinPreviewVisible(false);

        model.reset();
        currentLevel = 1;
        gameStarted = false;
        paused = false;
        countdownActive = false;
        countdownZeroShown = false;
        awaitingRespawn = false;
        victoryThemePlayed = false;
        defeatThemePlayed = false;
        leftHeld = false;
        rightHeld = false;

        lastAlienShotsFiredCount = model.getAlienShotsFiredCount();
        lastAlienKillsCount = model.getAlienKillsCount();
        lastLives = model.getLives();
        lastPlayerWon = model.isPlayerWon();

        view.setPauseVisible(false);
        view.setStartScreenVisible(true);
        view.setCurrentLevel(currentLevel);
        view.setStartCountdownVisible(false);
        view.setRespawnOverlayVisible(false, model.getLives());
        view.setPlayerShipVisible(true);
        view.resetVictorySequenceVisuals();

        if (!gameLoop.isRunning()) {
            gameLoop.start();
        }
        view.repaint();
    }

    private void hideWinPreview() {
        if (!view.isWinPreviewVisible()) {
            return;
        }

        view.setWinPreviewVisible(false);
        if (!gameStarted) {
            view.setStartScreenVisible(true);
        }

        if (gameStarted && !paused && !model.isGameOver() && !model.isPlayerWon() && !gameLoop.isRunning()) {
            gameLoop.start();
        }
        view.repaint();
    }

    // -------------------------------------------------------------------------
    // Helper: register a key binding on the view's input map
    // -------------------------------------------------------------------------

    private void bindKey(String name, KeyStroke ks, ActionListener listener) {
        view.getInputMap(GameView.WHEN_IN_FOCUSED_WINDOW).put(ks, name);
        view.getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { listener.actionPerformed(e); }
        });
    }

    private boolean canAcceptGameplayInput() {
        return gameStarted
            && !paused
            && !countdownActive
            && !awaitingRespawn
            && !view.isDebugMenuVisible()
            && !model.isGameOver()
            && !model.isPlayerWon();
    }

    private void toggleDebugMenu() {
        if (view.isDebugMenuVisible()) {
            closeDebugMenu();
            return;
        }

        leftHeld = false;
        rightHeld = false;
        paused = false;
        view.setPauseVisible(false);
        view.setDebugMenuVisible(true);
        view.repaint();
    }

    private void closeDebugMenu() {
        if (!view.isDebugMenuVisible()) return;
        view.setDebugMenuVisible(false);
        view.repaint();
    }

    private void moveDebugMenuSelection(int delta) {
        if (!view.isDebugMenuVisible()) return;
        view.moveDebugMenuSelection(delta);
        view.repaint();
    }

    private void runDebugMenuSelection() {
        if (!view.isDebugMenuVisible()) return;

        int selection = view.getDebugMenuSelectedIndex();
        switch (selection) {
            case 0 -> returnToStartMenu();
            case 1 -> startLevelFromDebugMenu(1);
            case 2 -> startLevelFromDebugMenu(2);
            case 3 -> startLevelFromDebugMenu(3);
            case 4 -> showForcedEndMenu(true);
            case 5 -> showForcedEndMenu(false);
            default -> closeDebugMenu();
        }
    }

    private void startLevelFromDebugMenu(int level) {
        hideWinPreview();
        view.setDebugMenuVisible(false);

        currentLevel = Math.max(1, Math.min(MAX_LEVELS, level));

        model.reset();
        if (currentLevel > 1) {
            model.startNextLevel(currentLevel);
        }

        gameStarted = true;
        paused = false;
        countdownActive = false;
        countdownZeroShown = false;
        awaitingRespawn = false;
        victoryThemePlayed = false;
        defeatThemePlayed = false;
        leftHeld = false;
        rightHeld = false;

        lastAlienShotsFiredCount = model.getAlienShotsFiredCount();
        lastAlienKillsCount = model.getAlienKillsCount();
        lastLives = model.getLives();
        lastPlayerWon = model.isPlayerWon();

        view.setStartScreenVisible(false);
        view.setPauseVisible(false);
        view.setCurrentLevel(currentLevel);
        view.setPlayerShipVisible(true);
        view.resetVictorySequenceVisuals();
        view.setRespawnOverlayVisible(false, model.getLives());

        beginRoundStartCountdown();
        if (!gameLoop.isRunning()) {
            gameLoop.start();
        }
        view.repaint();
    }

    private void showForcedEndMenu(boolean victory) {
        hideWinPreview();
        view.setDebugMenuVisible(false);

        model.reset();
        if (victory) {
            currentLevel = MAX_LEVELS;
            model.startNextLevel(currentLevel);
            model.debugSetPlayerWon();
        } else {
            currentLevel = 1;
            model.debugSetGameOver();
        }

        gameStarted = true;
        paused = false;
        countdownActive = false;
        countdownZeroShown = false;
        awaitingRespawn = false;
        victoryThemePlayed = false;
        defeatThemePlayed = false;
        leftHeld = false;
        rightHeld = false;

        lastAlienShotsFiredCount = model.getAlienShotsFiredCount();
        lastAlienKillsCount = model.getAlienKillsCount();
        lastLives = model.getLives();
        lastPlayerWon = model.isPlayerWon();

        view.setStartScreenVisible(false);
        view.setPauseVisible(false);
        view.setCurrentLevel(currentLevel);
        view.setPlayerShipVisible(true);
        view.resetVictorySequenceVisuals();
        view.setVictoryOverlayDeferred(false);
        view.setRespawnOverlayVisible(false, model.getLives());
        view.repaint();
    }

    private void beginRoundStartCountdown() {
        countdownActive = true;
        countdownZeroShown = false;
        countdownEndMs = System.currentTimeMillis() + ROUND_START_COUNTDOWN_MS;
        view.setCurrentLevel(currentLevel);
        view.triggerShieldMaterialization();
        view.setStartCountdownVisible(true);
        view.setStartCountdownNumber(3);
    }

    private void updateRoundStartCountdown() {
        long remainingMs = countdownEndMs - System.currentTimeMillis();
        if (remainingMs <= 0) {
            if (!countdownZeroShown) {
                countdownZeroShown = true;
                view.setStartCountdownNumber(0);
            } else {
                countdownActive = false;
                view.setStartCountdownVisible(false);
            }
            return;
        }

        int seconds = (int) Math.ceil(remainingMs / 1000.0);
        seconds = Math.max(0, Math.min(3, seconds));
        view.setStartCountdownNumber(seconds);
    }

    private void detectLifeLossAndHandleRespawn() {
        int currentLives = model.getLives();
        if (currentLives < lastLives) {
            // Always play life-loss explosion, including the final life.
            playExplosionShot();
            view.setPlayerShipVisible(false);
            view.triggerPlayerExplosion(model.getPlayerX(), GameModel.PLAYER_Y);

            if (currentLives > 0 && !model.isGameOver()) {
                awaitingRespawn = true;
                leftHeld = false;
                rightHeld = false;
                view.setRespawnOverlayVisible(true, currentLives);
            }
        }
        lastLives = currentLives;
    }

    private void detectAlienKillsAndTriggerEffects() {
        long currentAlienKillsCount = model.getAlienKillsCount();
        long newKills = currentAlienKillsCount - lastAlienKillsCount;
        if (newKills <= 0) {
            return;
        }

        view.triggerInvaderExplosion(
            model.getLastDestroyedAlienX(),
            model.getLastDestroyedAlienY(),
            model.getLastDestroyedAlienRow()
        );

        for (long i = 0; i < newKills; i++) {
            playInvaderHitShot();
        }

        lastAlienKillsCount = currentAlienKillsCount;
    }

    private void detectWinAndTriggerVictorySequence() {
        boolean playerWonNow = model.isPlayerWon();
        if (playerWonNow && !lastPlayerWon) {
            if (currentLevel < MAX_LEVELS) {
                currentLevel++;
                model.startNextLevel(currentLevel);
                leftHeld = false;
                rightHeld = false;
                paused = false;
                awaitingRespawn = false;
                view.setRespawnOverlayVisible(false, model.getLives());
                view.setPlayerShipVisible(true);
                lastAlienShotsFiredCount = model.getAlienShotsFiredCount();
                lastAlienKillsCount = model.getAlienKillsCount();
                lastLives = model.getLives();
                beginRoundStartCountdown();
            } else {
                leftHeld = false;
                rightHeld = false;
                view.setVictoryOverlayDeferred(true);
                view.triggerSaucerExplosion();
                playExplosionShot();
            }
        }
        lastPlayerWon = model.isPlayerWon();
    }

    private void handleRespawn() {
        if (!awaitingRespawn) return;

        model.respawnPlayer();
        awaitingRespawn = false;
        paused = false;
        leftHeld = false;
        rightHeld = false;
        lastAlienShotsFiredCount = model.getAlienShotsFiredCount();
        lastLives = model.getLives();
        view.setRespawnOverlayVisible(false, model.getLives());
        view.setPlayerShipVisible(true);
        view.repaint();
    }

    private void updateEndMenuThemes() {
        if (view.isWinPreviewVisible()) return;

        if (model.isPlayerWon()) {
            if (!victoryThemePlayed) {
                playVictoryTheme();
                victoryThemePlayed = true;
            }
            return;
        }

        if (model.isGameOver()) {
            if (!defeatThemePlayed) {
                playDefeatTheme();
                defeatThemePlayed = true;
            }
        }
    }

    private Clip createLaserClip() {
        try {
            int sampleRate = 22050;
            int durationMs = 110;
            int samples = sampleRate * durationMs / 1000;
            byte[] pcm = new byte[samples];

            for (int i = 0; i < samples; i++) {
                double t = (double) i / sampleRate;
                // Frequency sweeps downward for a retro laser blip.
                double freq = 1800.0 - 1100.0 * (i / (double) samples);
                double env = Math.exp(-18.0 * t);
                double value = Math.sin(2.0 * Math.PI * freq * t) * env;
                pcm[i] = (byte) (value * 100.0);
            }

            AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
            Clip clip = AudioSystem.getClip();
            AudioInputStream stream = new AudioInputStream(
                new ByteArrayInputStream(pcm),
                format,
                pcm.length
            );
            clip.open(stream);
            return clip;
        } catch (LineUnavailableException | IOException | IllegalArgumentException ignored) {
            return null;
        }
    }

    private void playLaserShot() {
        if (laserClip == null) return;
        if (laserClip.isRunning()) {
            laserClip.stop();
        }
        laserClip.setFramePosition(0);
        laserClip.start();
    }

    private Clip createAlienFireClip() {
        try {
            int sampleRate = 22050;
            int durationMs = 85;
            int samples = sampleRate * durationMs / 1000;
            byte[] pcm = new byte[samples];

            for (int i = 0; i < samples; i++) {
                double t = (double) i / sampleRate;
                double freq = 560.0 - 180.0 * (i / (double) samples);
                double env = Math.exp(-24.0 * t);
                double value = Math.sin(2.0 * Math.PI * freq * t) * env;
                // Very subtle alien fire.
                pcm[i] = (byte) (value * 22.0);
            }

            AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
            Clip clip = AudioSystem.getClip();
            AudioInputStream stream = new AudioInputStream(
                new ByteArrayInputStream(pcm),
                format,
                pcm.length
            );
            clip.open(stream);
            return clip;
        } catch (LineUnavailableException | IOException | IllegalArgumentException ignored) {
            return null;
        }
    }

    private Clip createInvaderHitClip() {
        try {
            int sampleRate = 22050;
            int durationMs = 70;
            int samples = sampleRate * durationMs / 1000;
            byte[] pcm = new byte[samples];
            Random random = new Random(4242L);

            for (int i = 0; i < samples; i++) {
                double t = (double) i / sampleRate;
                double progress = i / (double) samples;

                double freq = 900.0 - 260.0 * progress;
                double tone = Math.sin(2.0 * Math.PI * freq * t);
                double noise = (random.nextDouble() * 2.0) - 1.0;

                // Fast, soft decay and low amplitude to avoid repetitive harshness.
                double env = Math.exp(-34.0 * t);
                double value = ((0.72 * tone) + (0.28 * noise)) * env;
                pcm[i] = (byte) (value * 16.0);
            }

            AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
            Clip clip = AudioSystem.getClip();
            AudioInputStream stream = new AudioInputStream(
                new ByteArrayInputStream(pcm),
                format,
                pcm.length
            );
            clip.open(stream);
            return clip;
        } catch (LineUnavailableException | IOException | IllegalArgumentException ignored) {
            return null;
        }
    }

    private void playInvaderHitShot() {
        if (invaderHitClip == null) return;
        if (invaderHitClip.isRunning()) {
            invaderHitClip.stop();
        }
        invaderHitClip.setFramePosition(0);
        invaderHitClip.start();
    }

    private void playAlienFireShot() {
        if (alienFireClip == null) return;
        if (alienFireClip.isRunning()) {
            alienFireClip.stop();
        }
        alienFireClip.setFramePosition(0);
        alienFireClip.start();
    }

    private Clip createExplosionClip() {
        try {
            int sampleRate = 22050;
            int durationMs = 420;
            int samples = sampleRate * durationMs / 1000;
            byte[] pcm = new byte[samples];
            Random random = new Random(1337L);

            for (int i = 0; i < samples; i++) {
                double t = (double) i / sampleRate;
                double progress = i / (double) samples;

                // Fast attack with slower tail for a heavier blast body.
                double attack = Math.min(1.0, t * 40.0);
                double decay = Math.exp(-5.6 * t);
                double env = attack * decay;

                // Layered low-end oscillators with downward pitch bend.
                double f1 = 96.0 - 48.0 * progress;
                double f2 = 62.0 - 30.0 * progress;
                double boom = 0.75 * Math.sin(2.0 * Math.PI * f1 * t)
                            + 0.45 * Math.sin(2.0 * Math.PI * f2 * t + 0.5);

                // Early noisy crack to sell the destructive hit.
                double noise = (random.nextDouble() * 2.0) - 1.0;
                double crackEnv = Math.exp(-28.0 * t);

                double value = (0.68 * boom * env) + (0.38 * noise * crackEnv);

                // Soft saturation for punch without harsh clipping.
                value = Math.tanh(1.8 * value);
                pcm[i] = (byte) (value * 122.0);
            }

            AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
            Clip clip = AudioSystem.getClip();
            AudioInputStream stream = new AudioInputStream(
                new ByteArrayInputStream(pcm),
                format,
                pcm.length
            );
            clip.open(stream);
            return clip;
        } catch (LineUnavailableException | IOException | IllegalArgumentException ignored) {
            return null;
        }
    }

    private Clip createVictoryThemeClip() {
        // New default: crisp retro win arpeggio with bright resolve.
        double[] notes = {
            523.25, 659.25, 830.61, 1046.50, 1318.51
        };
        int[] durationsMs = {
            90, 90, 110, 130, 180
        };
        return createThemeClip(notes, durationsMs, 87.0, 4.2);
    }

    private Clip createDefeatThemeClip() {
        // First half of the descending minor phrase.
        double[] notes = {
            392.00, 349.23, 329.63, 293.66,
            261.63
        };
        int[] durationsMs = {
            280, 280, 300, 300,
            320
        };
        return createThemeClip(notes, durationsMs, 86.0, 3.8);
    }

    private Clip createThemeClip(double[] freqs, int[] durationsMs, double amplitude, double decayStrength) {
        if (freqs.length != durationsMs.length || freqs.length == 0) return null;
        try {
            int sampleRate = 22050;
            int totalMs = 0;
            for (int ms : durationsMs) totalMs += ms;
            int totalSamples = sampleRate * totalMs / 1000;
            byte[] pcm = new byte[totalSamples];

            int cursor = 0;
            for (int n = 0; n < freqs.length; n++) {
                int noteSamples = sampleRate * durationsMs[n] / 1000;
                if (noteSamples <= 0) continue;

                double freq = freqs[n];
                for (int i = 0; i < noteSamples && cursor < pcm.length; i++, cursor++) {
                    double t = i / (double) sampleRate;
                    double x = i / (double) noteSamples;
                    double env = Math.exp(-decayStrength * x);
                    double fundamental = Math.sin(2.0 * Math.PI * freq * t);
                    double harmonic = 0.32 * Math.sin(2.0 * Math.PI * (freq * 2.0) * t);
                    double value = (fundamental + harmonic) * env;
                    pcm[cursor] = (byte) (Math.tanh(value * 1.4) * amplitude);
                }

                // Tiny silence gap between notes for articulation.
                int gap = Math.min(sampleRate / 120, pcm.length - cursor);
                cursor += Math.max(0, gap);
            }

            AudioFormat format = new AudioFormat(sampleRate, 8, 1, true, false);
            Clip clip = AudioSystem.getClip();
            AudioInputStream stream = new AudioInputStream(
                new ByteArrayInputStream(pcm),
                format,
                pcm.length
            );
            clip.open(stream);
            return clip;
        } catch (LineUnavailableException | IOException | IllegalArgumentException ignored) {
            return null;
        }
    }

    private void playExplosionShot() {
        if (explosionClip == null) return;
        if (explosionClip.isRunning()) {
            explosionClip.stop();
        }
        explosionClip.setFramePosition(0);
        explosionClip.start();
    }

    private void playVictoryTheme() {
        if (victoryThemeClip == null) return;
        if (defeatThemeClip != null && defeatThemeClip.isRunning()) {
            defeatThemeClip.stop();
        }
        if (victoryThemeClip.isRunning()) {
            victoryThemeClip.stop();
        }
        victoryThemeClip.setFramePosition(0);
        victoryThemeClip.start();
    }

    private void playDefeatTheme() {
        if (defeatThemeClip == null) return;
        if (victoryThemeClip != null && victoryThemeClip.isRunning()) {
            victoryThemeClip.stop();
        }
        if (defeatThemeClip.isRunning()) {
            defeatThemeClip.stop();
        }
        defeatThemeClip.setFramePosition(0);
        defeatThemeClip.start();
    }

    // -------------------------------------------------------------------------
    // Entry point
    // -------------------------------------------------------------------------

    public static void main(String[] args) {
        SwingUtilities.invokeLater(GameController::new);
    }
}
