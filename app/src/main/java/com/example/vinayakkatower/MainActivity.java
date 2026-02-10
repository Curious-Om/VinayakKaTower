package com.example.vinayakkatower;

import android.app.AlertDialog;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

/**
 * ============================================================
 * MainActivity.java — Entry point for the Tower of Hanoi app.
 * ============================================================
 *
 * Responsibilities:
 *  1. Set up the layout and wire up buttons.
 *  2. Manage difficulty selection (3 / 4 / 5 disks).
 *  3. Initialize the game state (Rods + Disks).
 *  4. Track move count and display it.
 *  5. Handle the Restart and Auto-Solve buttons.
 *  6. Show the win dialog when the puzzle is solved.
 */
public class MainActivity extends AppCompatActivity
        implements GameView.GameEventListener {

    // ========== UI References ==========
    private GameView gameView;
    private TextView textMoves;
    private TextView textMinMoves;
    private Button btnEasy, btnMedium, btnHard;
    private Button btnRestart, btnAutoSolve;

    // ========== Game State ==========
    private Rod[] rods;              // 3 rods
    private int diskCount = 3;       // current number of disks (default: Easy)
    private int moveCount = 0;       // player's current move count
    private boolean autoSolving = false; // true while auto-solver is running

    // ========== Sound ==========
    private SoundManager soundManager;

    // ========== Handler for delayed auto-solver steps ==========
    private final Handler handler = new Handler(Looper.getMainLooper());

    // ========== Lifecycle ==========

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Handle system bar insets (edge-to-edge support)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Initialize sound manager
        soundManager = new SoundManager();

        // Find all views
        gameView     = findViewById(R.id.game_view);
        textMoves    = findViewById(R.id.text_moves);
        textMinMoves = findViewById(R.id.text_min_moves);
        btnEasy      = findViewById(R.id.btn_easy);
        btnMedium    = findViewById(R.id.btn_medium);
        btnHard      = findViewById(R.id.btn_hard);
        btnRestart   = findViewById(R.id.btn_restart);
        btnAutoSolve = findViewById(R.id.btn_auto_solve);

        // Set up the game event listener
        gameView.setGameEventListener(this);

        // Apply dark-mode colours to the custom view if needed
        applyThemeToGameView();

        // Wire up difficulty buttons
        btnEasy.setOnClickListener(v -> selectDifficulty(3));
        btnMedium.setOnClickListener(v -> selectDifficulty(4));
        btnHard.setOnClickListener(v -> selectDifficulty(5));

        // Wire up action buttons
        btnRestart.setOnClickListener(v -> restartGame());
        btnAutoSolve.setOnClickListener(v -> startAutoSolve());

        // Start in Easy mode
        selectDifficulty(3);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up sound resources
        if (soundManager != null) {
            soundManager.release();
        }
        // Remove any pending auto-solver callbacks
        handler.removeCallbacksAndMessages(null);
    }

    // ========== Difficulty Selection ==========

    /**
     * Change the number of disks and restart the game.
     *
     * @param disks 3, 4, or 5
     */
    private void selectDifficulty(int disks) {
        // Stop auto-solver if running
        stopAutoSolve();

        diskCount = disks;

        // Update button appearance to show which is selected
        highlightDifficultyButton(disks);

        // Restart with the new disk count
        restartGame();
    }

    /** Highlight the currently selected difficulty button. */
    private void highlightDifficultyButton(int disks) {
        int selectedColor = ContextCompat.getColor(this, R.color.diff_btn_selected);
        int normalColor   = ContextCompat.getColor(this, R.color.diff_btn_bg);

        btnEasy.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                disks == 3 ? selectedColor : normalColor));
        btnMedium.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                disks == 4 ? selectedColor : normalColor));
        btnHard.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                disks == 5 ? selectedColor : normalColor));
    }

    // ========== Game Initialization ==========

    /**
     * Reset the game: create fresh rods, stack disks on rod A,
     * reset the move counter, and redraw.
     */
    private void restartGame() {
        stopAutoSolve();

        // Create 3 empty rods
        rods = new Rod[]{new Rod(), new Rod(), new Rod()};

        // Place disks on the first rod (largest at bottom → smallest on top)
        for (int i = diskCount; i >= 1; i--) {
            int colorIndex = i - 1; // size 1 → index 0, etc.
            rods[0].push(new Disk(i, GameView.getDiskColor(colorIndex)));
        }

        // Reset counters
        moveCount = 0;
        updateMoveDisplay();

        // Update the custom view
        gameView.setRods(rods, diskCount);
    }

    /** Update the move counter and minimum moves TextViews. */
    private void updateMoveDisplay() {
        textMoves.setText("Moves: " + moveCount);
        int minMoves = GameLogic.getMinimumMoves(diskCount);
        textMinMoves.setText("Min: " + minMoves);
    }

    // ========== GameView Event Callbacks ==========

    /** Called by GameView when a valid move animation finishes. */
    @Override
    public void onMoveMade() {
        moveCount++;
        updateMoveDisplay();
        soundManager.playValidMove();
    }

    /** Called by GameView when the player tries an illegal move. */
    @Override
    public void onInvalidMove() {
        soundManager.playInvalidMove();
    }

    /** Called by GameView when all disks are on the last rod. */
    @Override
    public void onGameWon() {
        soundManager.playWin();

        // Small delay so the last disk animation finishes visually
        handler.postDelayed(this::showWinDialog, 400);
    }

    // ========== Win Dialog ==========

    /** Show a congratulations dialog with stats and options. */
    private void showWinDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_win, null);

        // Build message
        int minMoves = GameLogic.getMinimumMoves(diskCount);
        TextView winMessage = dialogView.findViewById(R.id.win_message);
        String msg = String.format(getString(R.string.win_message), moveCount, minMoves);
        if (moveCount == minMoves) {
            msg += "\n" + getString(R.string.win_perfect);
        }
        winMessage.setText(msg);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();

        // Play Again → same difficulty
        dialogView.findViewById(R.id.btn_win_restart).setOnClickListener(v -> {
            dialog.dismiss();
            restartGame();
        });

        // Change Difficulty → restart and let user pick
        dialogView.findViewById(R.id.btn_win_change).setOnClickListener(v -> {
            dialog.dismiss();
            // Cycle to the next difficulty level
            int nextDisks = (diskCount % 3) + 3; // 3→4→5→3
            selectDifficulty(nextDisks);
        });

        dialog.show();
    }

    // ========== Auto-Solver ==========

    /**
     * Automatically solve the puzzle step by step with animation.
     * Uses the recursive algorithm from GameLogic.
     */
    private void startAutoSolve() {
        if (autoSolving) return;

        // Restart the game first so we solve from initial state
        restartGame();
        autoSolving = true;
        btnAutoSolve.setEnabled(false);
        btnAutoSolve.setText("Solving…");

        // Generate the full solution
        List<GameLogic.Move> solution = GameLogic.solve(diskCount, 0, 2, 1);

        // Execute moves one by one with delay
        executeMoves(solution, 0);
    }

    /**
     * Execute auto-solver moves sequentially with animation.
     * Each move waits for the previous animation to complete,
     * plus a short delay for readability.
     */
    private void executeMoves(List<GameLogic.Move> moves, int index) {
        if (!autoSolving || index >= moves.size()) {
            // Done solving
            autoSolving = false;
            btnAutoSolve.setEnabled(true);
            btnAutoSolve.setText(getString(R.string.auto_solve));
            return;
        }

        GameLogic.Move move = moves.get(index);

        // Use GameView's animateMove which handles the animation
        gameView.animateMove(move.from, move.to, () -> {
            // Count the move
            moveCount++;
            updateMoveDisplay();
            soundManager.playValidMove();

            // Check for win
            if (GameLogic.hasWon(rods, diskCount)) {
                autoSolving = false;
                btnAutoSolve.setEnabled(true);
                btnAutoSolve.setText(getString(R.string.auto_solve));
                soundManager.playWin();
                handler.postDelayed(() -> showWinDialog(), 500);
                return;
            }

            // Schedule the next move after a short delay
            handler.postDelayed(() -> executeMoves(moves, index + 1), 200);
        });
    }

    /** Stop the auto-solver if it's running. */
    private void stopAutoSolve() {
        autoSolving = false;
        handler.removeCallbacksAndMessages(null);
        btnAutoSolve.setEnabled(true);
        btnAutoSolve.setText(getString(R.string.auto_solve));
    }

    // ========== Theme Helpers ==========

    /** Apply appropriate colors to the custom GameView based on current theme. */
    private void applyThemeToGameView() {
        int currentMode = getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        if (currentMode == Configuration.UI_MODE_NIGHT_YES) {
            // Dark mode
            gameView.setBackgroundColor(0xFF212121, 0xFFB0BEC5);
        } else {
            // Light mode
            gameView.setBackgroundColor(0xFFF5F5F5, 0xFF424242);
        }
    }
}