package com.example.vinayakkatower;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;

import java.util.List;

/**
 * ============================================================
 * GameView.java — Custom Canvas View for the Tower of Hanoi.
 * ============================================================
 *
 * This is the heart of the visual game. It:
 *  1. Draws three rods on a base platform.
 *  2. Draws colourful disks stacked on each rod.
 *  3. Handles touch input (tap to select / place).
 *  4. Animates disk movement between rods smoothly.
 *
 * Touch model:
 *   • First tap on a rod → selects ("picks up") its top disk.
 *   • Second tap on a rod → attempts to place the disk there.
 *     – If legal  → disk animates to the new rod.
 *     – If illegal → error feedback, disk returns.
 *   • Tapping the same rod again → deselects the disk.
 */
public class GameView extends View {

    // ========== Constants ==========

    /** Colours assigned to disks (index 0 = largest disk of each level) */
    private static final int[] DISK_COLORS = {
            0xFFE53935, // Red
            0xFFFB8C00, // Orange
            0xFFFFD600, // Yellow
            0xFF43A047, // Green
            0xFF1E88E5, // Blue
    };

    private static final int COLOR_ROD        = 0xFF8D6E63; // Brown
    private static final int COLOR_BASE       = 0xFF5D4037; // Dark brown
    private static final int COLOR_BACKGROUND = 0xFFF5F5F5; // Light grey
    private static final int COLOR_HIGHLIGHT  = 0x44FFEB3B; // Semi-transparent yellow
    private static final int COLOR_LABEL      = 0xFF424242; // Dark grey for labels

    private static final float ROD_WIDTH_DP   = 10f;
    private static final float DISK_HEIGHT_DP = 28f;
    private static final float BASE_HEIGHT_DP = 12f;
    private static final float DISK_CORNER_DP = 10f;
    private static final float ROD_TOP_MARGIN_RATIO = 0.12f; // top 12% reserved

    // ========== Game State ==========

    private Rod[] rods;           // the 3 rods (set externally via setRods)
    private int diskCount;        // number of disks in current game
    private int selectedRod = -1; // index of rod whose top disk is selected (-1 = none)

    // ========== Animation State ==========

    private boolean isAnimating = false;
    private Disk animatingDisk = null;
    private float animX, animY;          // current animated disk position (centre)
    private float animStartX, animStartY;
    private float animEndX, animEndY;
    private int animTargetRod = -1;
    private float animProgress = 0f;     // 0..1

    // ========== Drawing helpers ==========

    private final Paint paintDisk  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintRod   = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBase  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintBg    = new Paint();
    private final Paint paintHigh  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintLabel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paintShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rectF = new RectF();

    private float density; // screen density for dp→px conversion

    // ========== Listener ==========

    /** Callback interface so MainActivity can react to game events. */
    public interface GameEventListener {
        void onMoveMade();            // a valid move was completed
        void onInvalidMove();         // player tried an illegal move
        void onGameWon();             // all disks moved to rod 3
    }

    private GameEventListener listener;

    // ========== Constructors ==========

    public GameView(Context context) {
        super(context);
        init();
    }

    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public GameView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        density = getResources().getDisplayMetrics().density;

        paintRod.setColor(COLOR_ROD);
        paintBase.setColor(COLOR_BASE);
        paintBg.setColor(COLOR_BACKGROUND);
        paintHigh.setColor(COLOR_HIGHLIGHT);
        paintHigh.setStyle(Paint.Style.FILL);

        paintLabel.setColor(COLOR_LABEL);
        paintLabel.setTextSize(14 * density);
        paintLabel.setTextAlign(Paint.Align.CENTER);
        paintLabel.setFakeBoldText(true);

        paintShadow.setColor(0x22000000);
        paintShadow.setStyle(Paint.Style.FILL);
    }

    // ========== Public API (called by MainActivity) ==========

    /** Set the rod data and disk count, then redraw. */
    public void setRods(Rod[] rods, int diskCount) {
        this.rods = rods;
        this.diskCount = diskCount;
        this.selectedRod = -1;
        this.isAnimating = false;
        this.animatingDisk = null;
        invalidate();
    }

    /** Register a listener for game events. */
    public void setGameEventListener(GameEventListener listener) {
        this.listener = listener;
    }

    /** Deselect any selected disk (used when restarting). */
    public void clearSelection() {
        selectedRod = -1;
        isAnimating = false;
        animatingDisk = null;
        invalidate();
    }

    /** @return true while an animation is playing */
    public boolean isAnimating() {
        return isAnimating;
    }

    /**
     * Programmatically execute a move (used by auto-solver).
     * Animates the disk from one rod to another.
     */
    public void animateMove(int from, int to, Runnable onComplete) {
        if (rods == null || isAnimating) return;
        if (!GameLogic.isValidMove(rods[from], rods[to])) return;

        selectedRod = -1; // clear any manual selection

        // Compute coordinates
        float rodXFrom = getRodCenterX(from);
        float rodXTo   = getRodCenterX(to);
        int diskIndexOnSource = rods[from].getDiskCount() - 1; // top disk
        float startY = getDiskCenterY(from, diskIndexOnSource);
        float endY   = getDiskCenterY(to, rods[to].getDiskCount()); // new position after placement

        // Remove disk from source rod (will be drawn as animated disk instead)
        animatingDisk = rods[from].pop();
        animTargetRod = to;

        // Animate!
        runAnimation(rodXFrom, startY, rodXTo, endY, () -> {
            // Place disk on target rod when animation finishes
            rods[to].push(animatingDisk);
            animatingDisk = null;
            isAnimating = false;
            invalidate();

            if (onComplete != null) onComplete.run();
        });
    }

    // ========== Measurement helpers ==========

    /** X-coordinate of the centre of rod at index (0, 1, 2). */
    private float getRodCenterX(int rodIndex) {
        float w = getWidth();
        // Divide canvas into 3 equal columns; rod is in the centre of each
        return w / 6f + rodIndex * (w / 3f);
    }

    /** Y-coordinate of the base line (top of the base platform). */
    private float getBaseTop() {
        return getHeight() - dp(BASE_HEIGHT_DP) - dp(16);
    }

    /** Y-coordinate of the centre of a disk at 'diskIndex' on 'rodIndex'. */
    private float getDiskCenterY(int rodIndex, int diskIndex) {
        float baseTop = getBaseTop();
        float diskH = dp(DISK_HEIGHT_DP);
        // Disks are stacked upward from the base
        return baseTop - diskH / 2f - diskIndex * (diskH + dp(2));
    }

    /** Top of the rod (visual top). */
    private float getRodTop() {
        return getHeight() * ROD_TOP_MARGIN_RATIO;
    }

    /** Maximum disk width (the widest disk). */
    private float getMaxDiskWidth() {
        float columnWidth = getWidth() / 3f;
        return columnWidth * 0.85f; // 85% of the column width
    }

    /** Width for a particular disk size (1..diskCount). */
    private float getDiskWidth(int diskSize) {
        float maxW = getMaxDiskWidth();
        float minW = maxW * 0.35f; // smallest disk is 35% of the largest
        // Linear interpolation based on disk size
        float fraction = (float) (diskSize - 1) / Math.max(diskCount - 1, 1);
        return minW + fraction * (maxW - minW);
    }

    /** Convert dp to pixels. */
    private float dp(float dpVal) {
        return dpVal * density;
    }

    // ========== Drawing ==========

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (rods == null) return;

        int w = getWidth();
        int h = getHeight();

        // 1. Background
        canvas.drawColor(COLOR_BACKGROUND);

        float baseTop = getBaseTop();
        float baseBottom = baseTop + dp(BASE_HEIGHT_DP);
        float rodW = dp(ROD_WIDTH_DP);
        float rodTop = getRodTop();
        float diskH = dp(DISK_HEIGHT_DP);
        float corner = dp(DISK_CORNER_DP);

        // 2. Draw base platform (a wide rounded rectangle)
        rectF.set(dp(16), baseTop, w - dp(16), baseBottom);
        canvas.drawRoundRect(rectF, dp(6), dp(6), paintBase);

        // 3. Draw each rod and its disks
        for (int r = 0; r < 3; r++) {
            float cx = getRodCenterX(r);

            // Highlight selected rod
            if (r == selectedRod && !isAnimating) {
                rectF.set(cx - getMaxDiskWidth() / 2f - dp(4), rodTop - dp(8),
                          cx + getMaxDiskWidth() / 2f + dp(4), baseTop + dp(2));
                canvas.drawRoundRect(rectF, dp(12), dp(12), paintHigh);
            }

            // Draw rod (vertical bar)
            rectF.set(cx - rodW / 2f, rodTop, cx + rodW / 2f, baseTop);
            canvas.drawRoundRect(rectF, rodW / 2f, rodW / 2f, paintRod);

            // Draw rod labels (A, B, C)
            canvas.drawText(rodLabel(r), cx, baseBottom + dp(18), paintLabel);

            // Draw disks on this rod
            List<Disk> disks = rods[r].getDisks();
            for (int d = 0; d < disks.size(); d++) {
                // Skip the top disk on selected rod (it will be drawn lifted)
                if (r == selectedRod && d == disks.size() - 1 && !isAnimating) {
                    drawDiskAt(canvas, disks.get(d), cx,
                            rodTop - diskH / 2f - dp(8), diskH, corner);
                    continue;
                }
                float dy = getDiskCenterY(r, d);
                drawDiskAt(canvas, disks.get(d), cx, dy, diskH, corner);
            }
        }

        // 4. Draw the animating disk (if any)
        if (isAnimating && animatingDisk != null) {
            drawDiskAt(canvas, animatingDisk, animX, animY, diskH, corner);
        }
    }

    /** Draw a single disk centred at (cx, cy). */
    private void drawDiskAt(Canvas canvas, Disk disk, float cx, float cy,
                            float diskH, float corner) {
        float dw = getDiskWidth(disk.getSize());

        // Shadow
        rectF.set(cx - dw / 2f + dp(2), cy - diskH / 2f + dp(2),
                  cx + dw / 2f + dp(2), cy + diskH / 2f + dp(2));
        canvas.drawRoundRect(rectF, corner, corner, paintShadow);

        // Disk body with gradient
        rectF.set(cx - dw / 2f, cy - diskH / 2f,
                  cx + dw / 2f, cy + diskH / 2f);
        int baseColor = disk.getColor();
        int lighterColor = lightenColor(baseColor, 0.3f);
        paintDisk.setShader(new LinearGradient(
                rectF.left, rectF.top, rectF.left, rectF.bottom,
                lighterColor, baseColor, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rectF, corner, corner, paintDisk);
        paintDisk.setShader(null);

        // Thin highlight line on top
        Paint highlightLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        highlightLine.setColor(0x33FFFFFF);
        highlightLine.setStrokeWidth(dp(1.5f));
        canvas.drawLine(cx - dw / 2f + corner, cy - diskH / 2f + dp(2),
                        cx + dw / 2f - corner, cy - diskH / 2f + dp(2),
                        highlightLine);
    }

    /** Make a colour lighter by the given factor (0..1). */
    private int lightenColor(int color, float factor) {
        int r = Math.min(255, (int) (Color.red(color) + (255 - Color.red(color)) * factor));
        int g = Math.min(255, (int) (Color.green(color) + (255 - Color.green(color)) * factor));
        int b = Math.min(255, (int) (Color.blue(color) + (255 - Color.blue(color)) * factor));
        return Color.argb(Color.alpha(color), r, g, b);
    }

    /** Return the label for each rod. */
    private String rodLabel(int index) {
        switch (index) {
            case 0: return "A";
            case 1: return "B";
            case 2: return "C";
            default: return "";
        }
    }

    // ========== Touch Handling ==========

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // Ignore touches while animating
        if (isAnimating || rods == null) return true;

        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            // Determine which rod was tapped based on X coordinate
            int tappedRod = getTappedRod(event.getX());
            if (tappedRod < 0) return true;

            if (selectedRod == -1) {
                // --- No disk selected yet → try to select the top disk ---
                if (!rods[tappedRod].isEmpty()) {
                    selectedRod = tappedRod;
                    invalidate();
                }
            } else if (selectedRod == tappedRod) {
                // --- Tapped the same rod → deselect ---
                selectedRod = -1;
                invalidate();
            } else {
                // --- A different rod was tapped → attempt to move ---
                attemptMove(selectedRod, tappedRod);
            }
        }
        return true;
    }

    /** Determine which of the 3 rods the player tapped (0, 1, 2) or -1. */
    private int getTappedRod(float x) {
        float columnWidth = getWidth() / 3f;
        int rod = (int) (x / columnWidth);
        if (rod < 0) rod = 0;
        if (rod > 2) rod = 2;
        return rod;
    }

    /** Try to move the selected disk to the target rod. */
    private void attemptMove(int from, int to) {
        if (GameLogic.isValidMove(rods[from], rods[to])) {
            // ---- VALID MOVE → animate disk ----
            float rodXFrom = getRodCenterX(from);
            float rodXTo   = getRodCenterX(to);

            // The disk is currently "lifted" above the source rod
            float diskH = dp(DISK_HEIGHT_DP);
            float startY = getRodTop() - diskH / 2f - dp(8);
            float endY   = getDiskCenterY(to, rods[to].getDiskCount());

            // Remove from source
            animatingDisk = rods[from].pop();
            animTargetRod = to;
            selectedRod = -1;

            runAnimation(rodXFrom, startY, rodXTo, endY, () -> {
                // Place on target
                rods[to].push(animatingDisk);
                animatingDisk = null;
                isAnimating = false;
                invalidate();

                // Notify activity
                if (listener != null) {
                    listener.onMoveMade();
                    if (GameLogic.hasWon(rods, diskCount)) {
                        listener.onGameWon();
                    }
                }
            });
        } else {
            // ---- INVALID MOVE → bounce back ----
            selectedRod = -1;
            invalidate();
            if (listener != null) {
                listener.onInvalidMove();
            }
        }
    }

    // ========== Animation ==========

    /**
     * Animate the disk along a 3-phase path:
     *   Phase 1 (0.0–0.25): Rise up above the rods
     *   Phase 2 (0.25–0.75): Slide horizontally
     *   Phase 3 (0.75–1.0): Drop down to the target position
     */
    private void runAnimation(float fromX, float fromY, float toX, float toY,
                              Runnable onComplete) {
        isAnimating = true;

        float topY = getRodTop() - dp(DISK_HEIGHT_DP) - dp(20); // above all rods

        animStartX = fromX;
        animStartY = fromY;
        animEndX = toX;
        animEndY = toY;

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(500); // half a second total
        animator.setInterpolator(new AccelerateDecelerateInterpolator());

        animator.addUpdateListener(animation -> {
            float t = (float) animation.getAnimatedValue();

            if (t <= 0.25f) {
                // Phase 1: rise straight up
                float p = t / 0.25f;
                animX = fromX;
                animY = fromY + (topY - fromY) * p;
            } else if (t <= 0.75f) {
                // Phase 2: slide horizontally at the top
                float p = (t - 0.25f) / 0.5f;
                animX = fromX + (toX - fromX) * p;
                animY = topY;
            } else {
                // Phase 3: drop down to target
                float p = (t - 0.75f) / 0.25f;
                animX = toX;
                animY = topY + (toY - topY) * p;
            }

            invalidate();
        });

        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (onComplete != null) onComplete.run();
            }
        });

        animator.start();
    }

    // ========== Colour helpers for dark mode ==========

    /** Update background colour (called by Activity when theme changes). */
    public void setBackgroundColor(int bgColor, int labelColor) {
        paintBg.setColor(bgColor);
        paintLabel.setColor(labelColor);
        invalidate();
    }

    /** Get the colour for a disk by index (0 = first/largest disk). */
    public static int getDiskColor(int index) {
        return DISK_COLORS[index % DISK_COLORS.length];
    }
}
