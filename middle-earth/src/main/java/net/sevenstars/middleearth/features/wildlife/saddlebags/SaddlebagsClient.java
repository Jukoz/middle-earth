package net.sevenstars.middleearth.features.wildlife.saddlebags;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.gui.screen.ingame.MountScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.DonkeyEntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.RenderUtil;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.features.wildlife.animals.ShirePonies;
import net.sevenstars.middleearth.features.wildlife.animals.Stoutsnouts;
import net.sevenstars.middleearth.features.wildlife.saddlebags.SaddlebagModels.Mount;
import net.sevenstars.middleearth.mixin.wildlife.MountScreenAccessor;

import java.util.Map;

/** Draws fitted saddlebags on each mount body and opens the bag screen. */
public final class SaddlebagsClient {
    /** Filled from the mount's synced flag when its render state is built. */
    public static final RenderStateDataKey<Boolean> WORN = RenderStateDataKey.create(() -> "middle-earth:saddlebags");
    private static final Identifier TEXTURE = MiddleEarth.id("textures/entity/saddlebags.png");
    public static final String BUTTON = "screen.middle-earth.saddlebags.open";

    private SaddlebagsClient() {}

    public static void register() {
        HandledScreens.register(Saddlebags.SCREEN_HANDLER, SaddlebagScreen::new);

        // the mount's own screen keeps its gesture; worn bags add a button above it
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof MountScreen<?> mountScreen)) return;
            if (!(((MountScreenAccessor) mountScreen).middleEarth$getMount() instanceof AbstractHorseEntity mount) || !Saddlebags.isWorn(mount)) return;
            int left = (width - 176) / 2, top = (height - 166) / 2;
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.translatable(BUTTON),
                    button -> ClientPlayNetworking.send(new OpenSaddlebagsPayload(mount.getId())))
                    .dimensions(left + 176 - 72, top - 20, 72, 18).build());
        });

        Map<EntityType<?>, Mount> mounts = Map.of(
                EntityType.HORSE, Mount.HORSE, EntityType.DONKEY, Mount.DONKEY, EntityType.MULE, Mount.MULE,
                ShirePonies.SHIRE_PONY, Mount.PONY, EntityType.CAMEL, Mount.CAMEL,
                EntitiesME.BROADHOOF_GOAT, Mount.BROADHOOF_GOAT, EntitiesME.GREAT_HORN, Mount.GREAT_HORN, EntitiesME.WARG, Mount.WARG,
                Stoutsnouts.STOUTSNOUT_BOAR, Mount.STOUTSNOUT);

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            Mount mount = mounts.get(type);
            if (mount != null) helper.register(new BagFeature(renderer, mount));
        });
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static class BagFeature extends FeatureRenderer {
        private final EntityModel model;
        private final EntityModel overChestModel;

        BagFeature(FeatureRendererContext context, Mount mount) {
            super(context);
            this.model = mount.model(false);
            this.overChestModel = mount.overChestHalfWidth > 0 ? mount.model(true) : model;
        }

        @Override
        public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, net.minecraft.client.render.entity.state.EntityRenderState entityState, float limbAngle, float limbDistance) {
            LivingEntityRenderState state = (LivingEntityRenderState) entityState;
            if (state.baby || !state.getDataOrDefault(WORN, false)) return;
            EntityModel bags = state instanceof DonkeyEntityRenderState donkey && donkey.hasChest ? overChestModel : model;
            RenderUtil.renderArmorTexture(bags, state, matrices, queue, TEXTURE, false, light);
        }
    }
}
