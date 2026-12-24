package net.sevenstars.middleearth.features.wildlife.saddlebags;

import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.AbstractHorseEntityModel;
import net.minecraft.client.render.entity.model.CamelEntityModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.ModelTransformer;
import net.minecraft.client.render.entity.state.LivingHorseEntityRenderState;
import net.minecraft.client.model.Dilation;
import net.sevenstars.middleearth.entity.beasts.broadhoof.BroadhoofGoatModel;
import net.sevenstars.middleearth.entity.beasts.great_horn.GreatHornModel;
import net.sevenstars.middleearth.entity.beasts.warg.WargModel;
import net.sevenstars.middleearth.features.wildlife.animals.ShirePonyRenderer;
import net.sevenstars.middleearth.features.wildlife.animals.StoutsnoutRenderer;


/**
 * Saddlebag models, one per mount body. Each is the mount's own part tree with every cuboid cleared and a bag
 * group hung on its back part, so the mount's own model class poses the bags with the body as it walks or rears.
 * Inside the bag group x runs across the back, y down from the top of the back and z towards the tail.
 */
public final class SaddlebagModels {
    public static final int TEXTURE_WIDTH = 64;
    public static final int TEXTURE_HEIGHT = 32;

    private static final float BAG_WIDTH = 3, BAG_HEIGHT = 6, BAG_LENGTH = 5;

    /**
     * Where the bags hang on one body: the back part's path, the group's origin on that part (top of the back,
     * front edge of the bags), the yaw that turns the part's axes back to the mount's, the body's half width and
     * a size for the bags.
     */
    public record Fit(String[] path, float x, float y, float z, float yaw, float halfWidth, float scale) {
        ModelTransform anchor() {
            return ModelTransform.of(x, y, z, 0, yaw, 0).withScale(scale);
        }
    }

    public enum Mount {
        HORSE(new Fit(new String[]{"body"}, 0, -8.05F, 0.4F, 0, 5.05F, 1.0F), 8.05F, 1.0F),
        DONKEY(HORSE.fit, 8.05F, 0.87F),
        MULE(HORSE.fit, 8.05F, 0.92F),
        PONY(new Fit(new String[]{"body"}, 0, -8.05F, 0.4F, 0, 5.05F, 0.75F), 8.05F, 1.0F),
        CAMEL(new Fit(new String[]{"body"}, 0, -12, -2.6F, 0, 7.55F, 1.2F), 0, 1.0F),
        BROADHOOF_GOAT(new Fit(new String[]{"broadhoof_goat", "body"}, 0, -9, 2.5F, 0, 6.05F, 1.1F), 0, 1.0F),
        GREAT_HORN(new Fit(new String[]{"root", "body", "front_half", "back_body"}, 0, -4.7F, 4.5F, 0, 5.75F, 1.1F), 0, 1.0F),
        WARG(new Fit(new String[]{"root", "body", "upper_body", "body_no_legs"}, -11.5F, -7.5F, 0.5F, -1.5708F, 6.5F, 1.1F), 0, 1.0F),
        STOUTSNOUT(new Fit(new String[]{"root", "body_hair", "body"}, 0, -6.5F, 3.0F, 0, 7.05F, 1.2F), 0, 1.0F);

        public final Fit fit;
        /** Half width used when the mount also carries a chest, so the bags hang over it; 0 where no chest is worn. */
        public final float overChestHalfWidth;
        public final float bodyScale;

        Mount(Fit fit, float overChestHalfWidth, float bodyScale) {
            this.fit = fit;
            this.overChestHalfWidth = overChestHalfWidth;
            this.bodyScale = bodyScale;
        }

        public TexturedModelData bags(boolean overChest) {
            ModelData data = switch (this) {
                case HORSE, DONKEY, MULE -> AbstractHorseEntityModel.getModelData(Dilation.NONE);
                case PONY -> ShirePonyRenderer.Model.getEmptyModelData();
                case CAMEL -> strip(CamelEntityModel.getTexturedModelData());
                case BROADHOOF_GOAT -> strip(BroadhoofGoatModel.getTexturedModelData());
                case GREAT_HORN -> strip(GreatHornModel.getTexturedModelData());
                case WARG -> WargModel.getEmptyModelData();
                case STOUTSNOUT -> strip(StoutsnoutRenderer.Model.getTexturedModelData());
            };
            data.getRoot().resetChildrenParts();
            ModelPartData part = data.getRoot();
            for (String name : fit.path) part = part.getChild(name);
            addBags(part, fit, overChest ? overChestHalfWidth : fit.halfWidth);
            TexturedModelData model = TexturedModelData.of(data, TEXTURE_WIDTH, TEXTURE_HEIGHT);
            return bodyScale == 1.0F ? model : model.transform(ModelTransformer.scaling(bodyScale));
        }

        /** The mount's own model class over the bag parts, so its animation poses them. */
        public EntityModel<?> model(boolean overChest) {
            ModelPart root = bags(overChest).createModel();
            return switch (this) {
                case HORSE, DONKEY, MULE, PONY -> new HorseBags(root);
                case CAMEL -> new CamelEntityModel(root);
                case BROADHOOF_GOAT -> new BroadhoofGoatModel(root);
                case GREAT_HORN -> new GreatHornModel(root);
                case WARG -> new WargModel(root);
                case STOUTSNOUT -> new StoutsnoutRenderer.Model(root);
            };
        }
    }

    private SaddlebagModels() {}

    /** Takes the part tree out of a finished model definition. */
    private static ModelData strip(TexturedModelData model) {
        ModelData[] held = new ModelData[1];
        model.transform(data -> held[0] = data);
        return held[0];
    }

    private static void addBags(ModelPartData parent, Fit fit, float halfWidth) {
        float side = halfWidth / fit.scale;
        ModelPartData group = parent.addChild("saddlebags", ModelPartBuilder.create(), fit.anchor());
        group.addChild("left_bag", ModelPartBuilder.create().uv(0, 0)
                .cuboid(side, 0.5F, 0, BAG_WIDTH, BAG_HEIGHT, BAG_LENGTH), ModelTransform.NONE);
        group.addChild("right_bag", ModelPartBuilder.create().uv(0, 0).mirrored()
                .cuboid(-side - BAG_WIDTH, 0.5F, 0, BAG_WIDTH, BAG_HEIGHT, BAG_LENGTH), ModelTransform.NONE);
        group.addChild("strap", ModelPartBuilder.create().uv(0, 12)
                .cuboid(-side - 0.5F, -0.5F, 2, side * 2 + 1, 1, 1), ModelTransform.NONE);
    }

    /** Horse, donkey, mule and pony share the horse family's part names and poses. */
    public static class HorseBags extends AbstractHorseEntityModel<LivingHorseEntityRenderState> {
        public HorseBags(ModelPart root) {
            super(root);
        }
    }
}
