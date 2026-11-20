package net.sevenstars.middleearth.item.items.rings;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.block.BlockState;
import net.minecraft.inventory.StackReference;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ClickType;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.block.special.ringlore.RingLoreGroundTomeBlock;
import net.sevenstars.middleearth.block.special.ringlore.RingLoreGroundTomeBlockEntity;
import net.sevenstars.middleearth.gui.rings.RingLoreTomeScreenHandler;
import net.sevenstars.middleearth.gui.rings.RingLoreTomeSource;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.registries.content.rings.RingLoreTomeRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingLorePage;
import net.sevenstars.middleearth.resources.datas.rings.RingLoreTome;

import java.util.List;
import java.util.function.Consumer;

/**
 * A Ring Lore Tome; which one (title, author, texture) comes from its {@code ring_lore_tome} component. Lost pages
 * of that tome are bound in by clicking them onto it in the inventory (either way round, like a bundle), by crafting
 * them together, or by using them on it set down, wearing it from ruined to restored. Using it opens it as a book;
 * once every page is bound it also holds 27 inscription scrolls on its back pages. Sneak-using it on the top of a
 * block sets it down as a ground tome that keeps the whole stack.
 */
public class RingLoreTomeItem extends Item {
    public RingLoreTomeItem(Settings settings) {
        super(settings);
    }

    public static ItemStack of(Item item, RegistryKey<RingLoreTome> tome) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponentTypesME.RING_LORE_TOME, tome);
        return stack;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (RingLore.tome(stack) == null) {
            return ActionResult.PASS;
        }
        if (user instanceof ServerPlayerEntity player) {
            int slot = hand == Hand.MAIN_HAND ? player.getInventory().getSelectedSlot() : PlayerInventory.OFF_HAND_SLOT;
            Text title = title(stack, world.getRegistryManager());
            player.openHandledScreen(new ExtendedScreenHandlerFactory<RingLoreTomeSource>() {
                @Override
                public RingLoreTomeSource getScreenOpeningData(ServerPlayerEntity opener) {
                    return RingLoreTomeSource.ofSlot(slot);
                }

                @Override
                public Text getDisplayName() {
                    return title;
                }

                @Override
                public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity opener) {
                    return new RingLoreTomeScreenHandler(syncId, inventory, RingLoreTomeSource.ofSlot(slot));
                }
            });
            world.playSound(null, player.getBlockPos(), SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1.0F, 0.8F);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity player = context.getPlayer();
        if (player == null || !player.isSneaking() || context.getSide() != Direction.UP) {
            return ActionResult.PASS;
        }
        ItemPlacementContext placement = new ItemPlacementContext(context);
        BlockPos pos = placement.getBlockPos();
        World world = context.getWorld();
        RingLoreGroundTomeBlock block = (RingLoreGroundTomeBlock) DecorativeBlockRegistryME.RING_LORE_GROUND_TOME;
        ItemStack stack = context.getStack();
        BlockState state = block.stateFor(stack, world.getRegistryManager(), placement.getHorizontalPlayerFacing().getOpposite());
        if (!placement.canPlace() || !state.canPlaceAt(world, pos)) {
            return ActionResult.PASS;
        }
        if (!world.isClient()) {
            world.setBlockState(pos, state, net.minecraft.block.Block.NOTIFY_ALL);
            if (world.getBlockEntity(pos) instanceof RingLoreGroundTomeBlockEntity ground) {
                ground.setStack(stack.copyWithCount(1));
            }
            world.playSound(null, pos, SoundEvents.ITEM_BOOK_PUT, SoundCategory.BLOCKS, 1.0F, 1.0F);
            stack.decrementUnlessCreative(1, player);
        }
        return ActionResult.SUCCESS;
    }

    /** The tome's title from its data, or the item name for a bare tome. */
    public static Text title(ItemStack stack, RegistryWrapper.WrapperLookup lookup) {
        return RingLoreTomeRegistry.get(lookup, RingLore.tome(stack)).map(RingLoreTome::title).orElse(stack.getName());
    }

    @Override
    public boolean onClicked(ItemStack stack, ItemStack otherStack, Slot slot, ClickType clickType, PlayerEntity player,
                             StackReference cursorStackReference) {
        return clickType == ClickType.LEFT && slot.canTakePartial(player)
                && bind(stack, otherStack, player, () -> otherStack.decrement(1));
    }

    @Override
    public boolean onStackClicked(ItemStack stack, Slot slot, ClickType clickType, PlayerEntity player) {
        return clickType == ClickType.LEFT && slot.canTakeItems(player)
                && bind(stack, slot.getStack(), player, () -> slot.takeStack(1));
    }

    /** Binds one lost page into the tome if it belongs here and is not bound yet; {@code consume} removes the page. */
    private boolean bind(ItemStack tomeStack, ItemStack pageStack, PlayerEntity player, Runnable consume) {
        RegistryKey<RingLorePage> key = RingLore.page(pageStack);
        if (key == null) {
            return false;
        }
        if (!RingLore.canBind(tomeStack, key, player.getEntityWorld().getRegistryManager())) {
            player.playSound(SoundEvents.ITEM_BUNDLE_INSERT_FAIL, 1.0F, 1.0F);
            return true;
        }
        RingLore.bind(tomeStack, List.of(key));
        if (player instanceof ServerPlayerEntity serverPlayer) {
            RingKnowledge.learn(serverPlayer, RingLore.tome(tomeStack), List.of(key));
        }
        consume.run();
        player.playSound(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0F, 0.9F);
        return true;
    }

    /** Teaches the crafting player the pages a binding craft just added. */
    @Override
    public void onCraftByPlayer(ItemStack stack, PlayerEntity player) {
        List<RegistryKey<RingLorePage>> added = stack.remove(DataComponentTypesME.JUST_BOUND_PAGES);
        if (added != null && player instanceof ServerPlayerEntity serverPlayer) {
            RingKnowledge.learn(serverPlayer, RingLore.tome(stack), added);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent displayComponent,
                              Consumer<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, displayComponent, tooltip, type);
        RegistryWrapper.WrapperLookup lookup = context.getRegistryLookup();
        RegistryKey<RingLoreTome> key = RingLore.tome(stack);
        RingLoreTomeRegistry.get(lookup, key).ifPresent(tome -> {
            tooltip.accept(tome.title().copy().formatted(Formatting.GOLD));
            tooltip.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".ring_lore_tome.author", tome.author())
                    .formatted(Formatting.GRAY));
        });
        if (key == null) {
            return;
        }
        int total = RingLore.pageCount(lookup, key);
        int restored = RingLore.restored(stack, lookup, key);
        tooltip.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".ring_lore_tome.wear." + RingLore.wear(restored, total))
                .formatted(Formatting.DARK_AQUA));
        tooltip.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".ring_lore_tome.pages", restored, total)
                .formatted(Formatting.GRAY));
        if (total > 0 && restored >= total) {
            long scrolls = stack.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT).streamNonEmpty().count();
            tooltip.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".ring_lore_tome.scrolls", scrolls,
                    RingLoreTomeScreenHandler.SCROLL_SLOTS).formatted(Formatting.GRAY));
        } else {
            tooltip.accept(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".ring_lore_tome.bind").formatted(Formatting.DARK_GRAY));
        }
    }
}
