package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.block.SmithingStyle;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The Foundry's parts as the smith sees them, found by casting the look against the model's own elements
 * ({@link CrucibleShapes}) rather than the block it falls in: the hearth (its fuelbox), the crucible (the pot wherever
 * it is, and the lid while it sits on the pot), the winch (arms, drum and its wound chain, the lift chain, gears,
 * crank and drive chains), the flue and the casting bench. Moving parts are tested in their own frame, raised and
 * turned as the renderer draws them. Pixels from the hearth block's corner; the nearest wins, ties to the earlier part.
 */
public enum CrucibleSection {
    CRUCIBLE, WINCH, BENCH, FLUE, HEARTH;

    /** How far the lid and the pot rise, in pixels, and where things hang and turn (shared with the renderer). */
    public static final float LIFT = 15, POTY = 3, PIVY = 4, END = -85, TOP = 44, CRANK_Y = 22, LID = POTY + 13;
    private static final double TIE = 0.01;

    /** A part's boxes, raised by {@code dy} and turned {@code angle} degrees about z through the pivot. */
    private record Part(CrucibleSection section, float[][] boxes, float dy, float angle, float px, float py, float pz) {
        static Part fixed(CrucibleSection section, float[][] boxes) {
            return new Part(section, boxes, 0, 0, 0, 0, 0);
        }
    }

    private static List<Part> parts(CrucibleBlockEntity foundry, float t) {
        float lid = foundry.lidUp(t), pot = foundry.potUp(t), d = LIFT * lid, r = d < LIFT / 2 ? 2 : 3;
        float turn = -d / LIFT * 1080, wd = 3 + Math.round(3 * d / LIFT), z0 = 8 - (int) wd / 2;
        CrucibleShapes.Set shapes = CrucibleShapes.of(foundry.getCachedState().getBlock() instanceof CrucibleBlock block ? block.style
            : SmithingStyle.STANDARD);
        List<Part> parts = new ArrayList<>();
        parts.add(new Part(CRUCIBLE, shapes.pot(), LIFT * pot, END * foundry.tip(t), 8, POTY + PIVY, 8));
        if (Math.abs(lid - pot) < 0.02F) parts.add(new Part(CRUCIBLE, shapes.lid(), d, 0, 0, 0, 0));
        parts.add(Part.fixed(WINCH, shapes.hoist()));
        parts.add(new Part(WINCH, shapes.crank(), CRANK_Y - 8, turn, 8, 8, 17.5F));
        parts.add(new Part(WINCH, shapes.gear(), TOP + 2 - 8, turn, 8, 8, 17.5F));
        // what the renderer draws without a model: the wound chain, the lift chain and the two drive chains
        parts.add(Part.fixed(WINCH, new float[][]{{8 - r, TOP + 2 - r, z0, 8 + r, TOP + 2 + r, z0 + wd},
            {7, LID + 9 + d, 7, 9, TOP + 2 - r, 9}, {3, CRANK_Y, 16.5F, 5, TOP + 2, 18.5F}, {11, CRANK_Y, 16.5F, 13, TOP + 2, 18.5F}}));
        parts.add(Part.fixed(BENCH, shapes.bench()));
        parts.add(Part.fixed(FLUE, shapes.flue()));
        parts.add(Part.fixed(HEARTH, shapes.hearth()));
        return parts;
    }

    /** The part {@code viewer}'s look meets first, or null if it misses them all. */
    public static @Nullable CrucibleSection at(CrucibleBlockEntity foundry, Entity viewer, float t, float tickDelta) {
        Direction facing = foundry.getCachedState().get(CrucibleBlock.FACING);
        Vec3d eye = viewer.getCameraPosVec(tickDelta);
        Vec3d from = CrucibleBlock.toModel(eye, foundry.getPos(), facing);
        Vec3d dir = CrucibleBlock.toModel(eye.add(viewer.getRotationVec(tickDelta)), foundry.getPos(), facing).subtract(from);
        CrucibleSection best = null;
        double bestAt = Double.MAX_VALUE;
        for (Part part : parts(foundry, t)) {
            // the ray in the part's own frame: lowered back, then turned back about its pivot
            Vec3d o = turn(from.subtract(0, part.dy, 0), -part.angle, part.px, part.py), v = turn(dir, -part.angle, 0, 0);
            for (float[] box : part.boxes) {
                Vec3d bo = o, bv = v;
                if (box.length > 6) {
                    bo = turn(o, -box[6], box[7], box[8]);
                    bv = turn(v, -box[6], 0, 0);
                }
                double at = enter(bo, bv, box);
                if (at < bestAt - TIE) {
                    best = part.section;
                    bestAt = at;
                }
            }
        }
        return best;
    }

    /** The part the player is looking at, if it is part of this Foundry. */
    public static @Nullable CrucibleSection looked(PlayerEntity player, CrucibleBlockEntity foundry) {
        HitResult hit = player.raycast(player.getBlockInteractionRange(), 0, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) return null;
        World world = player.getEntityWorld();
        if (CrucibleBlock.hearthOf(world, block.getBlockPos(), world.getBlockState(block.getBlockPos())) != foundry) return null;
        return at(foundry, player, foundry.phaseTick(), 0);
    }

    /** This part's outline around the block at {@code at}: each element's box where it is drawn, squared to the world. */
    public VoxelShape outline(CrucibleBlockEntity foundry, BlockPos at, float t) {
        Direction facing = foundry.getCachedState().get(CrucibleBlock.FACING);
        VoxelShape out = VoxelShapes.empty();
        for (Part part : parts(foundry, t)) {
            if (part.section != this) continue;
            for (float[] box : part.boxes) {
                float spin = (box.length > 6 ? box[6] : 0) + part.angle;
                if (spin % 90 != 0) continue; // drawn as lines by CrucibleOutline, see turned()
                double x0 = Double.MAX_VALUE, y0 = x0, z0 = x0, x1 = -x0, y1 = -x0, z1 = -x0;
                for (int c = 0; c < 8; c++) {
                    Vec3d p = new Vec3d(box[(c & 1) == 0 ? 0 : 3], box[(c & 2) == 0 ? 1 : 4], box[(c & 4) == 0 ? 2 : 5]);
                    if (box.length > 6) p = turn(p, box[6], box[7], box[8]);
                    p = turn(p, part.angle, part.px, part.py).add(0, part.dy, 0);
                    Vec3d w = CrucibleBlock.toWorld(p.x, p.y, p.z, foundry.getPos(), facing);
                    x0 = Math.min(x0, w.x); y0 = Math.min(y0, w.y); z0 = Math.min(z0, w.z);
                    x1 = Math.max(x1, w.x); y1 = Math.max(y1, w.y); z1 = Math.max(z1, w.z);
                }
                out = VoxelShapes.union(out, VoxelShapes.cuboid(x0 - at.getX(), y0 - at.getY(), z0 - at.getZ(), x1 - at.getX(), y1 - at.getY(), z1 - at.getZ()));
            }
        }
        return out;
    }

    /** This part's boxes turned off the grid (the gears, the crank's hub), each as its eight corners in the world, corner k
     *  at x bit 1, y bit 2, z bit 4. A voxel outline can't follow a turned edge, so CrucibleOutline draws these as lines. */
    public List<Vec3d[]> turned(CrucibleBlockEntity foundry, float t) {
        Direction facing = foundry.getCachedState().get(CrucibleBlock.FACING);
        List<Vec3d[]> out = new ArrayList<>();
        for (Part part : parts(foundry, t)) {
            if (part.section != this) continue;
            for (float[] box : part.boxes) {
                if (((box.length > 6 ? box[6] : 0) + part.angle) % 90 == 0) continue;
                Vec3d[] corners = new Vec3d[8];
                for (int c = 0; c < 8; c++) {
                    Vec3d p = new Vec3d(box[(c & 1) == 0 ? 0 : 3], box[(c & 2) == 0 ? 1 : 4], box[(c & 4) == 0 ? 2 : 5]);
                    if (box.length > 6) p = turn(p, box[6], box[7], box[8]);
                    p = turn(p, part.angle, part.px, part.py).add(0, part.dy, 0);
                    corners[c] = CrucibleBlock.toWorld(p.x, p.y, p.z, foundry.getPos(), facing);
                }
                out.add(corners);
            }
        }
        return out;
    }

    /** {@code p} turned {@code degrees} about the z axis through (px, py). */
    private static Vec3d turn(Vec3d p, float degrees, float px, float py) {
        if (degrees == 0) return p;
        double a = Math.toRadians(degrees), c = Math.cos(a), s = Math.sin(a), x = p.x - px, y = p.y - py;
        return new Vec3d(px + x * c - y * s, py + x * s + y * c, p.z);
    }

    /** Where along the ray (in its direction's lengths) it enters the box, or MAX_VALUE if it never does. */
    private static double enter(Vec3d from, Vec3d dir, float[] b) {
        double near = 0, far = Double.MAX_VALUE;
        double[] o = {from.x, from.y, from.z}, d = {dir.x, dir.y, dir.z};
        for (int k = 0; k < 3; k++) {
            if (Math.abs(d[k]) < 1e-9) {
                if (o[k] < b[k] || o[k] > b[k + 3]) return Double.MAX_VALUE;
                continue;
            }
            double t0 = (b[k] - o[k]) / d[k], t1 = (b[k + 3] - o[k]) / d[k];
            near = Math.max(near, Math.min(t0, t1));
            far = Math.min(far, Math.max(t0, t1));
            if (near > far) return Double.MAX_VALUE;
        }
        return near;
    }
}
