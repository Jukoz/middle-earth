package net.sevenstars.middleearth.features.cooking.brew;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.ComponentMap;
import net.minecraft.component.ComponentsAccess;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.CookingBlockEntities;
import net.sevenstars.middleearth.features.cooking.cheese.Cheese;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.wheel.HudView;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * A keg's brew. Bases go in while it is empty or still fermenting the same brew; it ferments for the brew's time
 * (only while loaded), then ages by the game clock, so it keeps aging anywhere, even picked up. Drinks are drawn into
 * empty vessels once it ages. Signing gives the brew a name, its artisan and the biome it was signed in.
 */
public class KegBlockEntity extends BlockEntity {
    private static final String LANG = "message." + MiddleEarth.MOD_ID + ".keg.", HUD = "hud." + MiddleEarth.MOD_ID + ".keg.";

    private @Nullable Identifier brew;
    private int servings, fermented;
    private long agingSince = -1;
    private Optional<String> name = Optional.empty(), artisan = Optional.empty(), origin = Optional.empty(), grapes = Optional.empty();
    // the wood its staves were made of, for Dorwinion's mulberry kegs
    private Optional<Identifier> wood = Optional.empty();

    public KegBlockEntity(BlockPos pos, BlockState state) {
        super(CookingBlockEntities.KEG, pos, state);
    }

    public int capacity() {
        return getCachedState().getBlock() instanceof KegBlock keg ? keg.capacity : 12;
    }

    public @Nullable KegContents contents() {
        return brew == null ? null : new KegContents(brew, servings, fermented, agingSince, name, artisan, origin, grapes);
    }

    private void set(@Nullable KegContents contents) {
        brew = contents == null ? null : contents.brew();
        servings = contents == null ? 0 : contents.servings();
        fermented = contents == null ? 0 : contents.fermented();
        agingSince = contents == null ? -1 : contents.agingSince();
        name = contents == null ? Optional.empty() : contents.name();
        artisan = contents == null ? Optional.empty() : contents.artisan();
        origin = contents == null ? Optional.empty() : contents.origin();
        grapes = contents == null ? Optional.empty() : contents.grapes();
    }

    public boolean aging() {
        return brew != null && agingSince >= 0;
    }

    public boolean fermenting() {
        return brew != null && agingSince < 0;
    }

    public @Nullable Identifier brew() {
        return brew;
    }

    /** A click with a base, an empty vessel or nothing useful; true when the keg took it. Server side only. */
    boolean click(PlayerEntity player, ItemStack held) {
        if (world == null) return false;
        BrewContents base = held.get(DataComponentTypesME.BREW);
        if (held.getItem() instanceof BrewBaseItem baseItem && base != null) {
            if (Brew.isHot(world, base.brew())) return message(player, "hot");
            if (aging()) return message(player, "aging");
            Identifier poured = Dorwinion.resolve(held, base.brew(), wood);
            if (brew != null && !brew.equals(poured)) return message(player, "other_brew");
            if (servings + baseItem.servings > capacity()) return message(player, "full");
            // a regional wine keeps its grapes' region while every pouring shares it
            Optional<String> region = Dorwinion.regional(poured) ? Optional.ofNullable(held.get(Dorwinion.GRAPES)) : Optional.empty();
            grapes = brew == null ? region : grapes.isPresent() && region.isPresent()
                ? Optional.ofNullable(GrapeRegions.common(java.util.List.of(grapes.get(), region.get()))) : Optional.empty();
            brew = poured;
            servings += baseItem.servings;
            boolean curd = held.getItem() instanceof net.sevenstars.middleearth.features.cooking.cheese.CheeseCurdItem;
            exchange(player, held, curd ? ItemStack.EMPTY : new ItemStack(baseItem.servings > 1 ? Items.BUCKET : Items.GLASS_BOTTLE));
            changed(SoundEvents.ITEM_BUCKET_EMPTY);
            return true;
        }
        if (held.getItem() instanceof DrinkVesselItem && !DrinkVesselItem.isFull(held)) {
            if (brew == null) return message(player, "empty");
            if (Cheese.isCheese(world, brew)) return message(player, "cheese");
            if (!aging()) return message(player, "fermenting");
            ItemStack drink = DrinkVesselItem.fill(held, world, contents().drink(world.getTime()));
            exchange(player, held, drink);
            if (--servings <= 0) set(null);
            changed(SoundEvents.ITEM_BOTTLE_FILL);
            return true;
        }
        return false;
    }

    private void exchange(PlayerEntity player, ItemStack held, ItemStack into) {
        if (!player.isCreative()) held.decrement(1);
        if (!into.isEmpty() && !player.getInventory().insertStack(into)) player.dropItem(into, false);
    }

    /** True when it holds a cheese, which comes out by the wheel to an empty hand. */
    public boolean holdsCheese() {
        return brew != null && world != null && Cheese.isCheese(world, brew);
    }

    /** An empty-handed click on a cheese keg: a wheel once it ages. Server side only. */
    void takeWheel(PlayerEntity player) {
        if (world == null || brew == null) return;
        if (!aging()) {
            message(player, "fermenting");
            return;
        }
        player.getInventory().offerOrDrop(Cheese.wheel(world, contents().drink(world.getTime())));
        servings -= Cheese.CURD_SERVINGS;
        if (servings <= 0) set(null);
        changed(SoundEvents.BLOCK_WOOL_BREAK);
    }

    private boolean message(PlayerEntity player, String key) {
        player.sendMessage(Text.translatable(LANG + key), true);
        return false;
    }

    /** Signs the brew; false when there is nothing in it to sign. */
    public boolean sign(PlayerEntity player, String brewName) {
        if (brew == null || world == null) return false;
        name = brewName.isBlank() ? Optional.empty() : Optional.of(brewName.strip());
        artisan = Optional.of(player.getName().getString());
        origin = world.getBiome(pos).getKey().map(key -> "biome." + key.getValue().getNamespace() + "." + key.getValue().getPath());
        changed(SoundEvents.ITEM_BOOK_PAGE_TURN);
        return true;
    }

    /** Pours it all out. */
    public void empty() {
        set(null);
        changed(SoundEvents.ITEM_BUCKET_EMPTY);
    }

    private void changed(SoundEvent sound) {
        if (world == null) return;
        world.playSound(null, pos, sound, SoundCategory.BLOCKS, 0.6F, 1.0F);
        sync();
    }

    private void sync() {
        markDirty();
        if (world != null && !world.isClient()) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
    }

    void tick(ServerWorld world) {
        if (!fermenting()) return;
        Brew entry = Brew.get(world, brew).orElse(null);
        if (entry == null) return;
        if (++fermented >= entry.ferment()) {
            agingSince = world.getTime();
            sync();
        } else markDirty();
    }

    /** The hover HUD: the brew and its servings, and fermenting progress or days aged. */
    public HudView hud() {
        if (brew == null || world == null) return new HudView(List.of(), List.of(), null, -1F, Text.translatable(HUD + "empty", capacity()));
        boolean cheese = Cheese.isCheese(world, brew);
        ItemStack shown = cheese ? Cheese.stamp(new ItemStack(Cheese.CURD, Math.max(1, servings / Cheese.CURD_SERVINGS)), world, BrewContents.base(brew))
            : BrewContents.stamp(new ItemStack(BrewItems.BASE_BOTTLE, servings), world, BrewContents.base(brew));
        if (cheese) return cheeseHud(shown);
        Text drink = name.<Text>map(Text::literal).orElseGet(() -> contents().drink(world.getTime()).drinkName());
        if (fermenting()) {
            float progress = Brew.get(world, brew).map(b -> Math.min(1F, fermented / (float) b.ferment())).orElse(-1F);
            return new HudView(List.of(shown), List.of(), null, progress, Text.translatable(HUD + "fermenting", drink, servings, capacity()));
        }
        int days = contents().ageDays(world.getTime());
        Text text = artisan.isPresent() ? Text.translatable(HUD + "aging_signed", drink, days, artisan.get(), servings)
            : Text.translatable(HUD + "aging", drink, days, servings);
        return new HudView(List.of(), List.of(shown), null, -1F, text);
    }

    // the same as a brew's, counted in wheels
    private HudView cheeseHud(ItemStack shown) {
        int wheels = Math.max(1, servings / Cheese.CURD_SERVINGS), room = capacity() / Cheese.CURD_SERVINGS;
        Text cheese = name.<Text>map(Text::literal).orElseGet(() -> Brew.name(brew));
        if (fermenting()) {
            float progress = Brew.get(world, brew).map(b -> Math.min(1F, fermented / (float) b.ferment())).orElse(-1F);
            return new HudView(List.of(shown), List.of(), null, progress, Text.translatable(HUD + "cheese_fermenting", cheese, wheels, room));
        }
        int days = contents().ageDays(world.getTime());
        Text text = artisan.isPresent() ? Text.translatable(HUD + "cheese_aging_signed", cheese, days, artisan.get(), wheels)
            : Text.translatable(HUD + "cheese_aging", cheese, days, wheels);
        return new HudView(List.of(), List.of(shown), null, -1F, text);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        KegContents contents = contents();
        if (contents != null) view.put("keg", KegContents.CODEC, contents);
        wood.ifPresent(w -> view.put("wood", Identifier.CODEC, w));
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        set(view.read("keg", KegContents.CODEC).orElse(null));
        wood = view.read("wood", Identifier.CODEC);
    }

    @Override
    protected void readComponents(ComponentsAccess components) {
        super.readComponents(components);
        KegContents contents = components.get(DataComponentTypesME.KEG_CONTENTS);
        if (contents != null) set(contents);
        wood = Optional.ofNullable(components.get(Dorwinion.KEG_WOOD));
    }

    @Override
    protected void addComponents(ComponentMap.Builder builder) {
        super.addComponents(builder);
        KegContents contents = contents();
        if (contents != null) builder.add(DataComponentTypesME.KEG_CONTENTS, contents);
        wood.ifPresent(w -> builder.add(Dorwinion.KEG_WOOD, w));
    }

    @Override
    public @Nullable Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
