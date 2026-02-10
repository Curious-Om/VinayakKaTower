package com.example.vinayakkatower;

import java.util.ArrayList;
import java.util.List;

/**
 * ============================================================
 * Rod.java — Represents one of the three rods (pegs / towers).
 * ============================================================
 *
 * Internally the rod stores its disks in a List where:
 *   index 0        = BOTTOM disk  (largest)
 *   index size()-1 = TOP disk     (smallest currently on this rod)
 *
 * Provides stack-like operations: push, pop, peek.
 */
public class Rod {

    // List of disks on this rod (bottom → top)
    private final List<Disk> disks;

    /** Create an empty rod. */
    public Rod() {
        this.disks = new ArrayList<>();
    }

    /**
     * Push (place) a disk onto the top of this rod.
     * The caller should validate the move BEFORE calling this.
     */
    public void push(Disk disk) {
        disks.add(disk);
    }

    /**
     * Pop (remove) the top disk from this rod.
     *
     * @return the removed disk, or null if the rod is empty
     */
    public Disk pop() {
        if (disks.isEmpty()) return null;
        return disks.remove(disks.size() - 1);
    }

    /**
     * Peek at the top disk WITHOUT removing it.
     *
     * @return the top disk, or null if the rod is empty
     */
    public Disk peek() {
        if (disks.isEmpty()) return null;
        return disks.get(disks.size() - 1);
    }

    /** @return how many disks are currently on this rod */
    public int getDiskCount() {
        return disks.size();
    }

    /** @return true if the rod has no disks */
    public boolean isEmpty() {
        return disks.isEmpty();
    }

    /**
     * Get the full list of disks (bottom-to-top order).
     * Used by the GameView for drawing every disk.
     */
    public List<Disk> getDisks() {
        return disks;
    }

    /** Remove all disks (used when restarting the game). */
    public void clear() {
        disks.clear();
    }
}
