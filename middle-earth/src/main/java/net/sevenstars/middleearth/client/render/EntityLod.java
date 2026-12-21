package net.sevenstars.middleearth.client.render;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.sevenstars.middleearth.client.settings.MeOptions;

/**
 * Entity LOD. An entity's detail tier comes from how tall it stands on screen in pixels, so
 * field of view and window size count, not just blocks. Full: everything. Mid: passes too small to see are skipped
 * (glint, translucent add-ons). Far: dye trim and armour add-ons go too; the base armour always stays, so an armoured
 * NPC never turns into a bare skin. Each boundary is a band (15% either side) remembered per entity, so nothing
 * flickers at an edge. NPC Detail (Low / Medium / High) moves the boundaries.
 */
@Environment(EnvType.CLIENT)
public final class EntityLod {
    public static final int FULL = 0, MID = 1, FAR = 2;
    private static final float[] MID_PX = {96, 64, 32};
    private static final float[] FAR_PX = {40, 24, 12};
    private static final float IN = 0.87f, OUT = 1.15f;

    private EntityLod() {
    }

    public static int tier(EntityRenderState state) {
        return state instanceof EntityLodHolder holder ? holder.middleearth$lod() : FULL;
    }

    public static boolean atLeast(Object state, int tier) {
        return state instanceof EntityLodHolder holder && holder.middleearth$lod() >= tier;
    }

    /** Tier for an entity of this height at this squared distance, given its tier last frame. */
    public static int tier(int previous, float height, double squaredDistance) {
        MinecraftClient client = MinecraftClient.getInstance();
        double fov = Math.toRadians(client.options.getFov().getValue());
        double pxPerBlock = client.getWindow().getFramebufferHeight() / (2 * Math.tan(fov / 2));
        float px = (float) (Math.max(height, 0.25f) * pxPerBlock / Math.sqrt(Math.max(squaredDistance, 0.01)));
        int d = Math.max(0, Math.min(2, MeOptions.NPC_DETAIL.effective()));
        float mid = MID_PX[d], far = FAR_PX[d];
        int t = previous;
        if (t == FULL && px < mid * IN) t = MID;
        if (t == MID && px > mid * OUT) t = FULL;
        if (t == MID && px < far * IN) t = FAR;
        if (t == FAR && px > far * OUT) t = px > mid * OUT ? FULL : MID;
        return t;
    }
}
