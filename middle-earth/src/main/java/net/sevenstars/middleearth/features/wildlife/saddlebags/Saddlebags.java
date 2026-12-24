package net.sevenstars.middleearth.features.wildlife.saddlebags;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ShearsItem;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.EntityType;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import net.sevenstars.middleearth.mixin.wildlife.MountScreenHandlerAccessor;

/**
 * Saddlebags: a pair of leather bags buckled behind the saddle of a horse-like mount, holding fifteen stacks.
 * Fitted by using the bags on a saddled mount listed in the can_wear_saddlebags tag, opened from a button on the
 * mount's own screen, and taken off with shears, which act before the shears' own saddle removal. Losing the
 * saddle or the mount drops them. The contents always live on the bag item itself, so the bags come away full,
 * and bags never go inside bags or other nested storage.
 */
public final class Saddlebags {
    public static final int SLOTS = 15;
    public static final TagKey<EntityType<?>> CAN_WEAR = TagKey.of(RegistryKeys.ENTITY_TYPE, MiddleEarth.id("can_wear_saddlebags"));

    /** The fitted bags, contents included; kept on the server only. */
    public static final AttachmentType<ItemStack> BAGS = AttachmentRegistry.create(MiddleEarth.id("saddlebags"),
            builder -> builder.persistent(ItemStack.CODEC));
    /** Whether bags are fitted, shared with clients so they can be drawn and the right hand actions predicted. */
    public static final AttachmentType<Boolean> WORN = AttachmentRegistry.create(MiddleEarth.id("saddlebags_worn"),
            builder -> builder.persistent(Codec.BOOL).syncWith(PacketCodecs.BOOLEAN, AttachmentSyncPredicate.all()));

    public static final Item SADDLEBAGS = ItemRegistrar.register("saddlebags", SaddlebagsItem::new,
            new Item.Settings().maxCount(1).component(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT),
            ItemGroupsME.TOOLS_CONTENTS);

    public static final ScreenHandlerType<SaddlebagScreenHandler> SCREEN_HANDLER =
            new ExtendedScreenHandlerType<>(SaddlebagScreenHandler::new, PacketCodecs.VAR_INT.cast());

    private Saddlebags() {}

    public static void register() {
        Registry.register(Registries.SCREEN_HANDLER, MiddleEarth.id("saddlebags"), SCREEN_HANDLER);

        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (hit != null || player.isSpectator() || !(entity instanceof AbstractHorseEntity mount)) return ActionResult.PASS;
            ItemStack held = player.getStackInHand(hand);
            if (held.isOf(SADDLEBAGS)) {
                if (!canFit(mount)) return ActionResult.PASS;
                if (world instanceof ServerWorld) fit(mount, player.isCreative() ? held.copyWithCount(1) : held.split(1));
                return ActionResult.SUCCESS;
            }
            if (!isWorn(mount)) return ActionResult.PASS;
            if (held.getItem() instanceof ShearsItem) {
                if (world instanceof ServerWorld serverWorld) {
                    takeOff(serverWorld, mount);
                    held.damage(1, player, hand.getEquipmentSlot());
                }
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        });

        PayloadTypeRegistry.playC2S().register(OpenSaddlebagsPayload.ID, OpenSaddlebagsPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(OpenSaddlebagsPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            if (player.getEntityWorld().getEntityById(payload.mountId()) instanceof AbstractHorseEntity mount
                    && player.currentScreenHandler instanceof MountScreenHandlerAccessor screen && screen.middleEarth$getMount() == mount
                    && isWorn(mount) && mount.isAlive() && mount.isTame()
                    && (!mount.hasPassengers() || mount.hasPassenger(player))
                    && player.squaredDistanceTo(mount) <= 16.0) open(player, mount);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> SaddlebagScreenHandler.forgetAll());
        // a mount removed without dying, by command or despawn, still leaves its bags behind
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof AbstractHorseEntity mount && entity.getRemovalReason() == Entity.RemovalReason.DISCARDED) takeOff(world, mount);
        });

        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, previous, current) -> {
            if (slot == EquipmentSlot.SADDLE && current.isEmpty() && entity instanceof AbstractHorseEntity mount
                    && entity.getEntityWorld() instanceof ServerWorld world) takeOff(world, mount);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof AbstractHorseEntity mount && entity.getEntityWorld() instanceof ServerWorld world) takeOff(world, mount);
        });
    }

    public static boolean isWorn(AbstractHorseEntity mount) {
        return mount.getAttachedOrElse(WORN, false);
    }

    /** A grown mount of a listed kind with a saddle on and no bags yet. */
    public static boolean canFit(AbstractHorseEntity mount) {
        return mount.getType().isIn(CAN_WEAR) && mount.isAlive() && !mount.isBaby()
                && !mount.getEquippedStack(EquipmentSlot.SADDLE).isEmpty() && !isWorn(mount);
    }

    public static boolean fit(AbstractHorseEntity mount, ItemStack bags) {
        if (!canFit(mount) || !bags.isOf(SADDLEBAGS)) return false;
        mount.setAttached(BAGS, bags);
        mount.setAttached(WORN, true);
        mount.getEntityWorld().playSound(null, mount.getX(), mount.getY(), mount.getZ(),
                SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), SoundCategory.NEUTRAL, 1.0F, 1.0F);
        return true;
    }

    /**
     * Takes the bags off and hands back the one stack, contents and all. Any bag screen still open on them is
     * closed first so its last changes are on the stack; every way of removing bags goes through here.
     */
    public static ItemStack detach(ServerWorld world, AbstractHorseEntity mount) {
        ItemStack bags = mount.getAttached(BAGS);
        if (bags == null && !isWorn(mount)) return ItemStack.EMPTY;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.currentScreenHandler instanceof SaddlebagScreenHandler open && open.isFor(mount)) player.closeHandledScreen();
        }
        mount.removeAttached(BAGS);
        mount.removeAttached(WORN);
        if (bags == null) return ItemStack.EMPTY;
        SaddlebagScreenHandler.forget(bags);
        return bags;
    }

    /** Drops the bags at the mount's feet. */
    public static void takeOff(ServerWorld world, AbstractHorseEntity mount) {
        ItemStack bags = detach(world, mount);
        if (bags.isEmpty()) return;
        mount.dropStack(world, bags);
        world.playSound(null, mount.getX(), mount.getY(), mount.getZ(), SoundEvents.ENTITY_SHEEP_SHEAR, SoundCategory.NEUTRAL, 1.0F, 1.0F);
    }

    private static void open(ServerPlayerEntity player, AbstractHorseEntity mount) {
        ItemStack bags = mount.getAttached(BAGS);
        if (bags == null) return;
        player.openHandledScreen(new ExtendedScreenHandlerFactory<Integer>() {
            @Override
            public Integer getScreenOpeningData(ServerPlayerEntity opener) {
                return mount.getId();
            }

            @Override
            public Text getDisplayName() {
                return bags.getName();
            }

            @Override
            public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity opener) {
                return new SaddlebagScreenHandler(syncId, inventory, mount, bags);
            }
        });
        mount.getEntityWorld().playSound(null, mount.getX(), mount.getY(), mount.getZ(),
                SoundEvents.ITEM_BUNDLE_DROP_CONTENTS, SoundCategory.NEUTRAL, 0.6F, 1.0F);
    }
}
