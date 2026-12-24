package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.sevenstars.middleearth.MiddleEarth;

/**
 * Mushrooms growing out of the fungus dead: small caps on stems and bracket shelves in the deep mushrooms' own colours
 * (firecap, cave amanita, brown bolete, ghostshroom), drawn from fungus_growth.png and carried on the body part they grow
 * from. Each mob keeps the always-there spots and about three in four of the rest, picked by its seed. Ghostshroom caps
 * (not their stems) are drawn a second time full-bright, so they glow faintly in the dark.
 */
public final class FungusGrowth {
    static final Identifier TEXTURE = MiddleEarth.id("textures/entities/fungus_stricken/fungus_growth.png");

    /** The shapes, laid out on fungus_growth.png (see the texture's nets). */
    public enum Template {
        FIRECAP(0, 0, 6, 3, 24, 0, 2, 4),
        FIRECAP_SMALL(32, 0, 4, 2, 48, 0, 1, 3),
        AMANITA(0, 10, 5, 3, 20, 10, 2, 4),
        BOLETE(28, 10, 5, 2, 48, 10, 2, 3),
        GHOST(0, 20, 3, 2, 12, 20, 1, 2),
        BRACKET(16, 20, 6, 1, -1, -1, 0, 0);

        final int capU, capV, cap, capH, stemU, stemV, stem, stemH;

        Template(int capU, int capV, int cap, int capH, int stemU, int stemV, int stem, int stemH) {
            this.capU = capU;
            this.capV = capV;
            this.cap = cap;
            this.capH = capH;
            this.stemU = stemU;
            this.stemV = stemV;
            this.stem = stem;
            this.stemH = stemH;
        }
    }

    /**
     * One mushroom: which part of the body's anchor list it grows from, where on that part (model pixels, y down), its
     * tilt in degrees and its size. A bracket stands out along +z from where it is set.
     */
    public record Spot(int anchor, float x, float y, float z, float pitch, float yaw, float roll, Template template, float scale, boolean always) {
        static Spot of(int anchor, float x, float y, float z, float pitch, float yaw, float roll, Template template, float scale) {
            return new Spot(anchor, x, y, z, pitch, yaw, roll, template, scale, false);
        }

        static Spot always(int anchor, float x, float y, float z, float pitch, float yaw, float roll, Template template, float scale) {
            return new Spot(anchor, x, y, z, pitch, yaw, roll, template, scale, true);
        }
    }

    private final ModelPart[] caps, stems;

    public FungusGrowth() {
        ModelData data = new ModelData();
        for (Template t : Template.values()) {
            String name = t.name().toLowerCase();
            if (t == Template.BRACKET) {
                data.getRoot().addChild(name + "_cap", ModelPartBuilder.create().uv(t.capU, t.capV)
                        .cuboid(-t.cap / 2F, -t.capH / 2F, 0, t.cap, t.capH, 4, Dilation.NONE), ModelTransform.NONE);
                continue;
            }
            data.getRoot().addChild(name + "_stem", ModelPartBuilder.create().uv(t.stemU, t.stemV)
                    .cuboid(-t.stem / 2F, -t.stemH, -t.stem / 2F, t.stem, t.stemH, t.stem, Dilation.NONE), ModelTransform.NONE);
            data.getRoot().addChild(name + "_cap", ModelPartBuilder.create().uv(t.capU, t.capV)
                    .cuboid(-t.cap / 2F, -t.stemH - t.capH, -t.cap / 2F, t.cap, t.capH, t.cap, Dilation.NONE), ModelTransform.NONE);
        }
        ModelPart root = TexturedModelData.of(data, 64, 64).createModel();
        caps = new ModelPart[Template.values().length];
        stems = new ModelPart[Template.values().length];
        for (Template t : Template.values()) {
            String name = t.name().toLowerCase();
            caps[t.ordinal()] = root.getChild(name + "_cap");
            if (t != Template.BRACKET) stems[t.ordinal()] = root.getChild(name + "_stem");
        }
    }

    // about three in four of the optional spots, each from its own bits of the seed
    private static boolean shows(Spot s, int i, int seed) {
        if (s.always()) return true;
        int h = seed * 0x9E3779B9 + i * 0x85EBCA6B;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 13;
        return (h & 3) != 0;
    }

    /**
     * Draws a mob's spots. Each anchor is the chain of parts from the model root down to the part a spot grows from,
     * applied in order, so the mushrooms follow that part's pose.
     */
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int overlay, ModelPart[][] anchors, Spot[] spots, int seed) {
        for (int i = 0; i < spots.length; i++) {
            Spot s = spots[i];
            if (!shows(s, i, seed)) continue;
            matrices.push();
            for (ModelPart part : anchors[s.anchor()]) part.applyTransform(matrices);
            matrices.translate(s.x() / 16F, s.y() / 16F, s.z() / 16F);
            if (s.yaw() != 0) matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(s.yaw()));
            if (s.pitch() != 0) matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(s.pitch()));
            if (s.roll() != 0) matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(s.roll()));
            matrices.scale(s.scale(), s.scale(), s.scale());
            int k = s.template().ordinal();
            RenderLayer layer = RenderLayers.entityCutoutNoCull(TEXTURE);
            if (stems[k] != null) queue.submitModelPart(stems[k], matrices, layer, light, overlay, null);
            queue.submitModelPart(caps[k], matrices, layer, light, overlay, null);
            if (s.template() == Template.GHOST) {
                queue.submitModelPart(caps[k], matrices, RenderLayers.entityTranslucentEmissive(TEXTURE), light, overlay, null);
            }
            matrices.pop();
        }
    }
}
