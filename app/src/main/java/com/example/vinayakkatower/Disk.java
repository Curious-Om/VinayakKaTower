package com.example.vinayakkatower;

/**
 * ============================================================
 * Disk.java — Represents a single disk in the Tower of Hanoi.
 * ============================================================
 *
 * Each disk has:
 *  - A unique SIZE (1 = smallest, larger numbers = bigger disks)
 *  - A COLOR used when drawing the disk on the Canvas
 *
 * The Tower of Hanoi rule is:
 *   A disk can only be placed on top of a LARGER disk (or on an empty rod).
 *   We compare disks by their 'size' field.
 */
public class Disk {

    // ---- Fields ----
    private final int size;   // 1 = smallest disk, n = largest
    private final int color;  // Android Color int (0xAARRGGBB)

    /**
     * Create a new Disk.
     *
     * @param size  Unique integer size (1 = smallest)
     * @param color Color integer for drawing (use Color.parseColor or resource color)
     */
    public Disk(int size, int color) {
        this.size = size;
        this.color = color;
    }

    /** @return the size of this disk (larger number = physically wider disk) */
    public int getSize() {
        return size;
    }

    /** @return the color to paint this disk */
    public int getColor() {
        return color;
    }
}
