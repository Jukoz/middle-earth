package net.sevenstars.middleearth.features.smithing.block;

import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;

/**
 * Whose make a 2-tall forge or a Foundry is. Each racial one heats, melts and burns its fuel {@link #speed} times as well
 * as the standard. The rest is the 2-tall forge's own: where its four set-down pieces lie in its opening (pixels,
 * facing north, from the bottom half's corner) and where held tongs rest.
 */
public enum SmithingStyle implements StringIdentifiable {
    STANDARD(1F, 0.3F, new Vec3d(8, 16.8, 3.5), 16.15,
        new double[][]{{5.5, 6.5}, {10.5, 6.5}, {5.5, 10.5}, {10.5, 10.5}}, new float[]{20, -35, 60, -10}),
    // a tunnel 6 wide between two pillars
    DWARVEN(1.15F, 0.25F, new Vec3d(8, 17.5, 3), 16.15,
        new double[][]{{6.6, 4.5}, {9.4, 6.8}, {6.6, 9.2}, {9.4, 11.5}}, new float[]{15, -25, 40, -5}),
    ELVEN(1.15F, 0.28F, new Vec3d(8, 17.2, 2.5), 16.15,
        new double[][]{{6, 6}, {10, 6}, {6, 10}, {10, 10}}, new float[]{25, -30, 50, -15}),
    // a railed fire pit in front of the hood, its coals running on under it: a 2x2 grid over both
    ORCISH(1.15F, 0.34F, new Vec3d(8, 17.4, 3.5), 16.15,
        new double[][]{{5, 4.5}, {11, 4.5}, {5, 10.5}, {11, 10.5}}, new float[]{25, -30, 55, -10});

    public final float speed, pieceScale;
    public final Vec3d holdAnchor;
    public final double pieceY;
    private final double[][] places;
    private final float[] yaws;
    private final String name = name().toLowerCase(Locale.ROOT);

    SmithingStyle(float speed, float pieceScale, Vec3d holdAnchor, double pieceY, double[][] places, float[] yaws) {
        this.speed = speed;
        this.pieceScale = pieceScale;
        this.holdAnchor = holdAnchor;
        this.pieceY = pieceY;
        this.places = places;
        this.yaws = yaws;
    }

    public double placeX(int slot) {
        return places[slot][0];
    }

    public double placeZ(int slot) {
        return places[slot][1];
    }

    public float yaw(int slot) {
        return yaws[slot];
    }

    @Override
    public String asString() {
        return name;
    }
}
