package net.sevenstars.middleearth.client.renderer.remains;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.impl.client.rendering.ArmorRendererRegistryImpl;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.equipment.EquipmentModel;
import net.minecraft.client.render.entity.equipment.EquipmentRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.LoadedEntityModels;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.World;
import net.sevenstars.middleearth.block.special.remains.RemainsBlockEntity;
import net.sevenstars.middleearth.block.special.remains.RemainsLayout;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Draws remains gear at anchors the caller has already moved to: helms and chest pieces through ME's armour
 * renderers (or vanilla's equipment renderer for vanilla armour), anything else worn on the head and every prop from
 * its item model. No entity is involved.
 */
@Environment(EnvType.CLIENT)
public final class RemainsGearRenderer {
    private static @Nullable EquipmentRenderer equipment;

    private final ItemModelManager items;
    private final RemainsPoseModel context;
    private final RemainsPoseModel vanillaHead;
    private final RemainsPoseModel vanillaChest;

    public RemainsGearRenderer(BlockEntityRendererFactory.Context ctx) {
        this.items = ctx.itemModelManager();
        LoadedEntityModels models = ctx.loadedEntityModels();
        this.context = new RemainsPoseModel(models.getModelPart(EntityModelLayers.PLAYER_EQUIPMENT.chest()));
        this.vanillaHead = new RemainsPoseModel(models.getModelPart(EntityModelLayers.PLAYER_EQUIPMENT.head()));
        this.vanillaChest = new RemainsPoseModel(models.getModelPart(EntityModelLayers.PLAYER_EQUIPMENT.chest()));
    }

    /** Keeps vanilla's equipment renderer from the entity renderers' reload, as block entity renderers get none. */
    public static void register() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> equipment = context.getEquipmentRenderer());
    }

    /** What one block's gear looks like this frame; one per block entity render state. */
    public static final class Gear {
        final ItemStack[] stacks = new ItemStack[RemainsBlockEntity.SLOTS];
        final ItemRenderState[] models = new ItemRenderState[RemainsBlockEntity.SLOTS];
        final boolean[] shield = new boolean[RemainsBlockEntity.SLOTS];
        final RemainsPoseModel.State[] poses = new RemainsPoseModel.State[RemainsBlockEntity.FIRST_PROP];

        public Gear() {
            for (int i = 0; i < RemainsBlockEntity.SLOTS; i++) {
                stacks[i] = ItemStack.EMPTY;
                models[i] = new ItemRenderState();
            }
            for (int i = 0; i < poses.length; i++) poses[i] = new RemainsPoseModel.State();
        }

        public boolean has(int slot) {
            return !stacks[slot].isEmpty();
        }
    }

    public void update(RemainsBlockEntity entity, Gear gear, @Nullable World world, int seed) {
        for (int slot = 0; slot < RemainsBlockEntity.SLOTS; slot++) {
            ItemStack stack = entity.get(slot);
            gear.stacks[slot] = stack;
            gear.shield[slot] = RemainsLayout.isShield(stack);
            boolean prop = slot >= RemainsBlockEntity.FIRST_PROP;
            if (stack.isEmpty() || (!prop && armour(stack))) {
                gear.models[slot].clear();
            } else {
                items.clearAndUpdate(gear.models[slot], stack, prop ? ItemDisplayContext.FIXED : ItemDisplayContext.HEAD, world, null, seed + slot);
            }
        }
    }

    /** At a skull's head anchor (bottom centre, front to -z, y up). */
    public void helm(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, Gear gear, int slot) {
        if (!gear.has(slot)) return;
        matrices.push();
        matrices.scale(-1F, -1F, 1F);
        if (gear.models[slot].isEmpty()) {
            RemainsPoseModel.State pose = gear.poses[slot];
            pose.helm();
            armour(matrices, queue, light, gear.stacks[slot], pose, EquipmentSlot.HEAD);
        } else {
            // as vanilla wears a pumpkin or a mob head
            matrices.translate(0F, -0.25F, 0F);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180F));
            matrices.scale(0.625F, -0.625F, -0.625F);
            gear.models[slot].render(matrices, queue, light, OverlayTexture.DEFAULT_UV, 0);
        }
        matrices.pop();
    }

    /** At a ribcage's chest anchor (top centre, front to -z, y up). */
    public void chest(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, Gear gear, RemainsAnchors.Chest anchor) {
        if (!gear.has(RemainsBlockEntity.CHEST)) return;
        matrices.push();
        matrices.scale(-1F, -1F, 1F);
        RemainsPoseModel.State pose = gear.poses[RemainsBlockEntity.CHEST];
        pose.chest(anchor);
        armour(matrices, queue, light, gear.stacks[RemainsBlockEntity.CHEST], pose, EquipmentSlot.CHEST);
        matrices.pop();
    }

    /**
     * A prop on the ground at its spot (block pixels). Item sprites lie in the XY plane with the blade's tip toward +x+y,
     * so turning them -135 degrees about Z points the tip down. Models differ in size and display offsets (a shield's
     * item-frame model sits far off centre), so the posed model's bounds are measured and set on the ground, centred.
     */
    public void prop(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, Gear gear, int slot, RemainsAnchors.Prop spot) {
        ItemRenderState model = gear.models[slot];
        if (!gear.has(slot) || model.isEmpty()) return;
        String style = gear.shield[slot] ? spot.shield() : spot.blade();
        Box box = model.getModelBoundingBox();
        // no prop wider than a block, whatever its display scale
        float size = Math.min(1F, 1F / (float) Math.max(box.getLengthX(), Math.max(box.getLengthY(), box.getLengthZ())));
        MatrixStack posed = new MatrixStack();
        posed.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spot.yaw()));
        pose(posed, style, spot, size);
        Matrix4f m = posed.peek().getPositionMatrix();
        float minY = Float.MAX_VALUE, minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minZ = Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;
        Vector3f corner = new Vector3f();
        for (int i = 0; i < 8; i++) {
            corner.set((float) ((i & 1) == 0 ? box.minX : box.maxX), (float) ((i & 2) == 0 ? box.minY : box.maxY), (float) ((i & 4) == 0 ? box.minZ : box.maxZ)).mulPosition(m);
            minY = Math.min(minY, corner.y);
            minX = Math.min(minX, corner.x);
            maxX = Math.max(maxX, corner.x);
            minZ = Math.min(minZ, corner.z);
            maxZ = Math.max(maxZ, corner.z);
        }
        // blades sink a little into the ground; everything else just rests on it
        float sink = switch (style) {
            case "stuck" -> 0.08F * spot.scale();
            case "upright" -> 0.02F;
            default -> 0F;
        };
        // the block below only holds the prop up inside this block, so its footprint is kept there
        float x = inside(spot.at().x / 16F, (maxX - minX) / 2F);
        float z = inside(spot.at().z / 16F, (maxZ - minZ) / 2F);
        matrices.push();
        matrices.translate(x - (minX + maxX) / 2F, spot.at().y / 16F - minY - sink + 0.002F, z - (minZ + maxZ) / 2F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spot.yaw()));
        pose(matrices, style, spot, size);
        model.render(matrices, queue, light, OverlayTexture.DEFAULT_UV, 0);
        matrices.pop();
    }

    private static float inside(float centre, float half) {
        return half >= 0.5F ? 0.5F : MathHelper.clamp(centre, half, 1F - half);
    }

    private static void pose(MatrixStack matrices, String style, RemainsAnchors.Prop spot, float size) {
        switch (style) {
            case "stuck" -> {
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(8F));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-135F));
            }
            case "leaning" -> {
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(30F));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-135F));
            }
            case "upright" -> matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-10F));
            // flat on the ground, face up
            default -> matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90F));
        }
        RemainsAnchors.turn(matrices, spot.rotation());
        float s = spot.scale() * size;
        matrices.scale(s, s, s);
    }

    // drawn as worn armour rather than as an item model
    private static boolean armour(ItemStack stack) {
        if (ArmorRendererRegistryImpl.get(stack.getItem()) != null) return true;
        EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        return equippable != null && equippable.assetId().isPresent();
    }

    private void armour(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, ItemStack stack, RemainsPoseModel.State pose, EquipmentSlot slot) {
        ArmorRenderer custom = ArmorRendererRegistryImpl.get(stack.getItem());
        if (custom != null) {
            custom.render(matrices, queue, stack, pose, slot, light, context);
            return;
        }
        EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
        if (equippable == null || equippable.assetId().isEmpty() || equipment == null) return;
        equipment.render(EquipmentModel.LayerType.HUMANOID, equippable.assetId().get(), slot == EquipmentSlot.HEAD ? vanillaHead : vanillaChest,
            pose, stack, matrices, queue, light, 0);
    }
}
