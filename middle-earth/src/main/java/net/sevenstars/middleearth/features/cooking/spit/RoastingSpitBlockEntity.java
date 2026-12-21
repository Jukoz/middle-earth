package net.sevenstars.middleearth.features.cooking.spit;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.CookingBlockEntities;
import net.sevenstars.middleearth.features.cooking.herb.Seasoning;
import net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlock;
import net.sevenstars.middleearth.features.smithing.block.forge.FuelBox;
import net.sevenstars.middleearth.wheel.HudView;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A roasting spit's fuel and its one roast. Fuel goes in as at a coal forge (one, or crouching a stack) and burns only
 * while a roast is on. The fire warms up, then the roast cooks by its data's time while someone holds use at the crank
 * (each repeat of a held use keeps it turning a moment longer); left unturned it cooks at half speed and chars on its
 * underside, which only shows. An empty-handed click on the roast lifts it off while it is unfinished (its roasting is
 * lost); done, it holds warm while fuelled and the same click carves a portion, crouching carves all that is left.
 */
public class RoastingSpitBlockEntity extends BlockEntity {
    // a held use repeats every 4 ticks, so a turn lasts a little longer than that to stay smooth
    public static final int WARM_UP = 100, CRANK_TICKS = 8, CARVE_TICKS = 8;
    private static final String LANG = "message." + MiddleEarth.MOD_ID + ".roasting_spit.", HUD = "hud." + MiddleEarth.MOD_ID + ".roasting_spit.";
    private final FuelBox fuel = new FuelBox(this::changed);
    private ItemStack roast = ItemStack.EMPTY, portion = ItemStack.EMPTY;
    // a herb rubbed on the raw roast, seasoning its portions
    private ItemStack seasoning = ItemStack.EMPTY;
    private int portions, warmth;
    // which 3D roast shows, and how many portions it began with (for how far it is carved)
    private String model = "";
    private int total;
    private float cooked;
    // ticks roasted unturned and turned, for how charred it shows
    private int idle, turned;
    private long lastCarve = Long.MIN_VALUE / 2;
    private long crankedUntil = Long.MIN_VALUE / 2;
    // client only: the spit's turn, carried on frame to frame
    public float angle;
    public double lastFrame = -1;

    public RoastingSpitBlockEntity(BlockPos pos, BlockState state) {
        super(CookingBlockEntities.ROASTING_SPIT, pos, state);
    }

    public ItemStack roast() {
        return roast;
    }

    public String model() {
        return model;
    }

    /** The carving stage shown: 0 whole (and while it roasts), 1 two-thirds, 2 one-third, 3 bones for the last portion. */
    public int stage() {
        if (!done() || total <= 1 || portions >= total) return 0;
        float left = portions / (float) total;
        return left > 0.7F ? 0 : left > 0.5F ? 1 : portions > 1 ? 2 : 3;
    }

    public boolean done() {
        return !portion.isEmpty();
    }

    public boolean cranked() {
        return world != null && world.getTime() < crankedUntil;
    }

    /** How far the roast has cooked, 0..1 (1 once done). */
    public float progress() {
        if (done()) return 1F;
        SpitRoast entry = world == null ? null : SpitRoast.of(world, roast);
        return entry == null ? 0F : Math.min(1F, cooked / entry.time());
    }

    /** How charred the roast shows, 0..1: the share of its roasting it spent unturned. */
    public float charred() {
        return idle + turned == 0 ? 0 : idle / (float) (idle + turned);
    }

    public FuelBox fuel() {
        return fuel;
    }

    /**
     * A click on either half: SUCCESS when it did something (on the client: would do something), CONSUME for a held use
     * that is turning the crank or waiting to carve again (no arm swing each repeat), PASS when it does nothing.
     */
    public ActionResult click(World world, PlayerEntity player, boolean handle) {
        ItemStack main = player.getMainHandStack();
        boolean client = world.isClient();
        if (!main.isEmpty() && FuelBox.isFuel(world, main) && SpitRoast.of(world, main) == null) {
            if (!fuel.fits(world, main)) {
                if (!client) player.sendMessage(Text.translatable(LANG + "fuel_full"), true);
                return ActionResult.PASS;
            }
            if (!client) {
                int added = fuel.add(world, main, player.isSneaking());
                if (!player.isCreative()) main.decrement(added);
                sound(SoundEvents.BLOCK_GRAVEL_PLACE, 1.2F);
                changed();
            }
            return ActionResult.SUCCESS;
        }
        if (Seasoning.isHerb(main) && !roast.isEmpty()) {
            if (done() || !seasoning.isEmpty()) {
                if (!client) player.sendMessage(Text.translatable(LANG + (done() ? "seasoned_late" : "seasoned")), true);
                return ActionResult.PASS;
            }
            if (!client) {
                seasoning = main.copyWithCount(1);
                if (!player.isCreative()) main.decrement(1);
                sound(SoundEvents.BLOCK_AZALEA_LEAVES_PLACE, 1.1F);
                changed();
            }
            return ActionResult.SUCCESS;
        }
        SpitRoast entry = SpitRoast.of(world, main);
        if (entry != null) {
            if (!roast.isEmpty()) {
                if (!client) player.sendMessage(Text.translatable(LANG + "taken"), true);
                return ActionResult.PASS;
            }
            if (!client) {
                roast = main.copyWithCount(1);
                if (!player.isCreative()) main.decrement(1);
                cooked = 0;
                idle = 0;
                turned = 0;
                model = entry.model();
                total = entry.portions();
                sound(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), 0.8F);
                changed();
            }
            return ActionResult.SUCCESS;
        }
        // the crank turns whatever is in hand, roast or not; only fuel, herbs and roasts above are used instead
        if (handle && !player.isSneaking()) {
            boolean starting = !cranked();
            // both sides keep the turn, so the client spins at once and the server's updates only confirm it
            crankedUntil = world.getTime() + CRANK_TICKS;
            if (!client) {
                // a held use repeats every few ticks: the creak plays as the turning starts and once a second after
                if (starting || world.getTime() % 20 < 4) sound(SoundEvents.BLOCK_GRINDSTONE_USE, 1.4F);
                // others watching see it keep turning
                changed();
            }
            return starting ? ActionResult.SUCCESS : ActionResult.CONSUME;
        }
        if (!main.isEmpty() || roast.isEmpty()) return ActionResult.PASS;
        if (done()) {
            // a held use would carve the whole roast at once
            if (world.getTime() - lastCarve < CARVE_TICKS) return ActionResult.CONSUME;
            lastCarve = world.getTime();
            if (client) return ActionResult.SUCCESS;
            int carved = player.isSneaking() ? portions : 1;
            for (int i = 0; i < carved; i++) player.getInventory().offerOrDrop(portion.copy());
            portions -= carved;
            if (portions <= 0) clear();
            sound(SoundEvents.ENTITY_ITEM_PICKUP, 1.0F);
        } else {
            if (client) return ActionResult.SUCCESS;
            player.getInventory().offerOrDrop(roast.copy());
            if (!seasoning.isEmpty()) player.getInventory().offerOrDrop(seasoning);
            clear();
            sound(SoundEvents.ENTITY_ITEM_PICKUP, 0.8F);
        }
        changed();
        return ActionResult.SUCCESS;
    }

    private void clear() {
        roast = ItemStack.EMPTY;
        portion = ItemStack.EMPTY;
        seasoning = ItemStack.EMPTY;
        portions = 0;
        cooked = 0;
        idle = 0;
        turned = 0;
        model = "";
        total = 0;
    }

    private void sound(net.minecraft.sound.SoundEvent sound, float pitch) {
        if (world != null) world.playSound(null, pos, sound, SoundCategory.BLOCKS, 0.5F, pitch);
    }

    void tick(ServerWorld world, BlockState state) {
        boolean light = fuel.tick(world, pos, !roast.isEmpty());
        boolean burning = fuel.burning();
        boolean changed = light;
        if (!burning) warmth = 0;
        else if (warmth < WARM_UP) warmth++;
        else if (!roast.isEmpty() && !done()) {
            SpitRoast entry = SpitRoast.of(world, roast);
            boolean turning = cranked();
            cooked += turning ? 2 : 1;
            if (turning) turned++;
            else idle++;
            // left unturned, the underside smokes and blackens
            if (world.getTime() % (turning ? 10 : 4) == 0) {
                Vec3d at = middle();
                world.spawnParticles(turning ? ParticleTypes.SMOKE : ParticleTypes.LARGE_SMOKE, at.x, at.y - (turning ? 0 : 0.2), at.z, 1, 0.15, 0.05, 0.15, 0.005);
            }
            // the client sees the char deepen now and then
            if (world.getTime() % 40 == 0) changed = true;
            if (entry == null) {
                Block.dropStack(world, pos, roast);
                if (!seasoning.isEmpty()) Block.dropStack(world, pos, seasoning);
                clear();
                changed = true;
            } else if (cooked >= entry.time()) {
                portion = entry.portion().copy();
                if (!seasoning.isEmpty()) Seasoning.season(portion, seasoning.getItem());
                portions = entry.portions();
                // what hangs on the spit while it is carved
                roast = entry.roasted().map(ItemStack::copy).orElseGet(() -> portion.copyWithCount(1));
                changed = true;
                world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, 0.4F, 1.6F);
            } else markDirty();
        }
        if (changed) changed();
        CoalForgeBlock.Fire fire = fuel.hasFuel(world) ? CoalForgeBlock.Fire.LIT : fuel.isEmpty() ? CoalForgeBlock.Fire.EMPTY : CoalForgeBlock.Fire.COAL;
        if (!burning && fire == CoalForgeBlock.Fire.LIT) fire = CoalForgeBlock.Fire.COAL;
        if (state.get(RoastingSpitBlock.FIRE) != fire) world.setBlockState(pos, state.with(RoastingSpitBlock.FIRE, fire), Block.NOTIFY_ALL);
    }

    /** The middle of the spit, where the roast hangs, in world coordinates. */
    public Vec3d middle() {
        BlockPos tail = RoastingSpitBlock.partner(pos, getCachedState());
        return Vec3d.ofCenter(pos).add(Vec3d.ofCenter(tail)).multiply(0.5).add(0, 0.45, 0);
    }

    public HudView hud(boolean lookingAtFire) {
        if (lookingAtFire || roast.isEmpty()) {
            List<ItemStack> items = fuel.getHeldStacks().stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).toList();
            Text text = fuel.burning() ? Text.translatable(HUD + "burning") : items.isEmpty() ? Text.translatable(HUD + "no_fuel")
                : roast.isEmpty() ? Text.translatable(HUD + "set_roast") : Text.empty();
            return new HudView(items, List.of(), null, fuel.burning() ? fuel.burnLeft() : -1F, text);
        }
        List<ItemStack> out = done() ? List.of(portion.copyWithCount(portions)) : List.of();
        boolean burning = fuel.burning();
        Text text;
        float progress = -1F;
        if (!burning) text = Text.translatable(HUD + (done() ? "cold_done" : "cold"), portions);
        else if (warmth < WARM_UP) text = Text.translatable(HUD + "warming");
        else if (done()) text = Text.translatable(HUD + "warm", portions);
        else {
            SpitRoast entry = world == null ? null : SpitRoast.of(world, roast);
            progress = entry == null ? -1F : Math.min(1F, cooked / entry.time());
            text = Text.translatable(HUD + (cranked() ? "turning" : "roasting"));
        }
        return new HudView(new ArrayList<>(List.of(roast.copy())), out, null, progress, text);
    }

    public void changed() {
        markDirty();
        if (world != null && !world.isClient()) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        fuel.write(view);
        if (!roast.isEmpty()) view.put("roast", ItemStack.CODEC, roast);
        if (!portion.isEmpty()) view.put("portion", ItemStack.CODEC, portion);
        if (!seasoning.isEmpty()) view.put("seasoning", ItemStack.CODEC, seasoning);
        view.putInt("portions", portions);
        view.putInt("cooked", (int) cooked);
        view.putLong("cranked_until", crankedUntil);
        view.putInt("idle", idle);
        view.putString("model", model);
        view.putInt("total", total);
        view.putInt("turned", turned);
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        fuel.read(view);
        roast = view.read("roast", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        portion = view.read("portion", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        seasoning = view.read("seasoning", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        portions = view.getInt("portions", 0);
        cooked = view.getInt("cooked", 0);
        crankedUntil = view.getLong("cranked_until", Long.MIN_VALUE / 2);
        idle = view.getInt("idle", 0);
        model = view.getString("model", "");
        total = view.getInt("total", 0);
        turned = view.getInt("turned", 0);
    }

    @Override
    public void onBlockReplaced(BlockPos pos, BlockState oldState) {
        if (world != null) {
            fuel.getHeldStacks().forEach(stack -> Block.dropStack(world, pos, stack));
            if (done()) Block.dropStack(world, pos, portion.copyWithCount(portion.getCount() * portions));
            else if (!roast.isEmpty()) {
                Block.dropStack(world, pos, roast);
                if (!seasoning.isEmpty()) Block.dropStack(world, pos, seasoning);
            }
        }
        super.onBlockReplaced(pos, oldState);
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
