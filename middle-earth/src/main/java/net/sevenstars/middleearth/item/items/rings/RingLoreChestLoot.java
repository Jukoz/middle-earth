package net.sevenstars.middleearth.item.items.rings;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.loot.context.LootWorldContext;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Per-player ring lore in structure chests. A chest whose loot table is {@code middle-earth:structures/ruins/<ruin>}
 * also rolls {@code middle-earth:ring_lore/ruins/<ruin>}, and a dwarven, brigand or barrow treasure chest
 * ({@code structures/<longbeards|bandits|barrow_downs>/treasure}) rolls {@code middle-earth:ring_lore/<folder>}, once for every
 * player who opens it, into its free slots, so tomes, pages and scrolls are not used up by the first visitor on a busy
 * server. The rest of the chest stays shared.
 * Runs on the server as the chest is opened, before vanilla fills it, so the ruin table is still readable then.
 */
public final class RingLoreChestLoot {
    private static final String STRUCTURES = "structures/";
    private static final String TREASURE = "/treasure";
    /** Chest table folders under {@code structures/} whose treasure chest also rolls ring lore, and the table it rolls. */
    private static final List<String> SHARED = List.of("longbeards", "bandits", "barrow_downs");

    /** The ring-lore table a ruin chest rolls per player; remembered because vanilla clears the ruin table on first open. */
    public static final AttachmentType<Identifier> TABLE = AttachmentRegistry.<Identifier>builder()
            .persistent(Identifier.CODEC)
            .buildAndRegister(MiddleEarth.id("ring_lore_table"));
    /** Players who have already rolled this chest's ring lore. */
    public static final AttachmentType<List<UUID>> ROLLED = AttachmentRegistry.<List<UUID>>builder()
            .persistent(Uuids.CODEC.listOf())
            .initializer(List::of)
            .buildAndRegister(MiddleEarth.id("ring_lore_rolled"));

    private RingLoreChestLoot() {
    }

    public static void register() {
        InscriptionWordLootFunction.register();
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world instanceof ServerWorld serverWorld && !player.isSpectator()
                    && !(player.shouldCancelInteraction() && !player.getStackInHand(hand).isEmpty())
                    && world.getBlockEntity(hit.getBlockPos()) instanceof LootableContainerBlockEntity chest) {
                roll(serverWorld, hit.getBlockPos(), chest, player);
            }
            return ActionResult.PASS;
        });
    }

    private static Identifier loreTable(Identifier chestTable) {
        String path = chestTable.getPath();
        if (!chestTable.getNamespace().equals(MiddleEarth.MOD_ID) || !path.startsWith(STRUCTURES)) {
            return null;
        }
        String rest = path.substring(STRUCTURES.length());
        if (rest.startsWith("ruins/")) {
            return MiddleEarth.id("ring_lore/" + rest);
        }
        if (!rest.endsWith(TREASURE)) {
            return null;
        }
        String folder = rest.substring(0, rest.length() - TREASURE.length());
        return SHARED.contains(folder) ? MiddleEarth.id("ring_lore/" + folder) : null;
    }

    private static void roll(ServerWorld world, BlockPos pos, LootableContainerBlockEntity chest, PlayerEntity player) {
        RegistryKey<LootTable> ruinTable = chest.getLootTable();
        if (ruinTable != null && !chest.hasAttached(TABLE)) {
            Identifier id = ruinTable.getValue();
            Identifier loreTable = loreTable(id);
            if (loreTable != null) {
                chest.setAttached(TABLE, loreTable);
                chest.markDirty();
            }
        }
        Identifier tableId = chest.getAttached(TABLE);
        List<UUID> rolled = chest.getAttachedOrCreate(ROLLED);
        if (tableId == null || rolled.contains(player.getUuid())) {
            return;
        }
        LootTable table = world.getServer().getReloadableRegistries().getLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, tableId));
        if (table != LootTable.EMPTY) {
            LootWorldContext context = new LootWorldContext.Builder(world)
                    .add(LootContextParameters.ORIGIN, Vec3d.ofCenter(pos))
                    .add(LootContextParameters.THIS_ENTITY, player)
                    .luck(player.getLuck())
                    .build(LootContextTypes.CHEST);
            table.supplyInventory(chest, context, world.getRandom().nextLong());
        }
        List<UUID> updated = new ArrayList<>(rolled);
        updated.add(player.getUuid());
        chest.setAttached(ROLLED, List.copyOf(updated));
        chest.markDirty();
    }
}
