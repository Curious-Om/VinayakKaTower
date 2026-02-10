package com.example.vinayakkatower;

import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================
 * GameLogic.java — Core game rules and auto-solver algorithm.
 * ============================================================
 *
 * Responsibilities:
 *  1. Validate whether a move is legal.
 *  2. Detect the win condition.
 *  3. Compute the minimum moves formula:  2^n − 1
 *  4. Generate the full list of optimal moves (auto-solver).
 *
 * ---------------------------------------------------------------
 * TOWER OF HANOI ALGORITHM EXPLANATION (for grading / learning):
 * ---------------------------------------------------------------
 *
 *  The puzzle has 3 rods (A, B, C) and n disks of decreasing size
 *  stacked on rod A. Goal: move all disks to rod C.
 *
 *  Rules:
 *   • Only one disk may be moved at a time.
 *   • A larger disk can never sit on top of a smaller one.
 *
 *  Recursive solution to move n disks from A → C using B as helper:
 *   1. Move the top (n-1) disks from A → B  (using C as helper).
 *   2. Move the remaining largest disk from A → C.
 *   3. Move the (n-1) disks from B → C  (using A as helper).
 *
 *  Minimum moves needed:
 *   T(n) = 2·T(n−1) + 1   with  T(0) = 0
 *   Closed form:  T(n) = 2^n − 1
 *
 *   Examples:
 *     3 disks →  2³ − 1 =  7 moves
 *     4 disks →  2⁴ − 1 = 15 moves
 *     5 disks →  2⁵ − 1 = 31 moves
 * ---------------------------------------------------------------
 */
public class GameLogic {

    // ==================== Move Validation ====================

    /**
     * Check whether moving the top disk from 'source' to 'target' is legal.
     *
     * Legal when:
     *   - Source rod has at least one disk.
     *   - Target rod is empty  OR  target's top disk is LARGER than source's top disk.
     *
     * @return true if the move is allowed
     */
    public static boolean isValidMove(Rod source, Rod target) {
        // Can't move from an empty rod
        if (source.isEmpty()) return false;
        // Can always place on an empty rod
        if (target.isEmpty()) return true;
        // A smaller disk can go on a larger one, but NOT vice-versa
        return source.peek().getSize() < target.peek().getSize();
    }

    // ==================== Win Detection ====================

    /**
     * The player wins when ALL disks are on the third rod (index 2).
     *
     * @param rods       array of 3 Rods
     * @param totalDisks total number of disks in the game
     * @return true if the player has won
     */
    public static boolean hasWon(Rod[] rods, int totalDisks) {
        return rods[2].getDiskCount() == totalDisks;
    }

    // ==================== Minimum Moves ====================

    /**
     * Compute the minimum number of moves for n disks.
     * Uses bit-shifting for efficiency:  (1 << n) == 2^n.
     *
     * @param diskCount number of disks (n)
     * @return 2^n − 1
     */
    public static int getMinimumMoves(int diskCount) {
        return (1 << diskCount) - 1;
    }

    // ==================== Auto-Solver ====================

    /**
     * A simple data class representing one move: from rod → to rod.
     * Rod indices are 0, 1, 2 (left, middle, right).
     */
    public static class Move {
        public final int from; // source rod index
        public final int to;   // target rod index

        public Move(int from, int to) {
            this.from = from;
            this.to = to;
        }
    }

    /**
     * Generate the optimal sequence of moves to solve the puzzle.
     *
     * @param n      number of disks
     * @param from   source rod index      (usually 0)
     * @param to     destination rod index  (usually 2)
     * @param helper auxiliary rod index    (usually 1)
     * @return ordered list of Moves
     */
    public static List<Move> solve(int n, int from, int to, int helper) {
        List<Move> moves = new ArrayList<>();
        solveRecursive(n, from, to, helper, moves);
        return moves;
    }

    /**
     * Recursive implementation of the Tower of Hanoi algorithm.
     *
     * Base case:  n == 0  → nothing to move.
     * Recursive:
     *   1. Move top n-1 disks   source → helper  (using target as temp)
     *   2. Move disk n          source → target
     *   3. Move top n-1 disks   helper → target  (using source as temp)
     */
    private static void solveRecursive(int n, int from, int to, int helper,
                                       List<Move> moves) {
        if (n == 0) return;

        // Step 1: move n-1 smaller disks out of the way
        solveRecursive(n - 1, from, helper, to, moves);

        // Step 2: move the nth (current largest) disk directly
        moves.add(new Move(from, to));

        // Step 3: move the n-1 disks from helper onto the target
        solveRecursive(n - 1, helper, to, from, moves);
    }
}
