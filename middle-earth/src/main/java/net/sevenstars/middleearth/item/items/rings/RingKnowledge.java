package net.sevenstars.middleearth.item.items.rings;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.entity.player.PlayerEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.resources.datas.rings.RingLorePage;
import net.sevenstars.middleearth.resources.datas.rings.RingLoreTome;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

/**
 * Per-player ring lore: every lost page the player has bound into its grimoire themself (by clicking, crafting or on a
 * set-down tome); carrying a tome someone else filled teaches nothing. Kept on the player, so losing the tome does not
 * un-learn it, and mirrored as the Ring Lore advancement tab
 * ({@code ring_lore/<tome>/<page>}, plus one criterion per page on {@code ring_lore/<tome>/restored}). Crafting steps
 * check {@link #knows} once they are built.
 */
public final class RingKnowledge {
    public static final AttachmentType<List<Identifier>> PAGES = AttachmentRegistry.<List<Identifier>>builder()
            .persistent(Identifier.CODEC.listOf())
            .copyOnDeath()
            .initializer(List::of)
            .syncWith(Identifier.PACKET_CODEC.collect(PacketCodecs.toList()), AttachmentSyncPredicate.targetOnly())
            .buildAndRegister(MiddleEarth.id("ring_knowledge"));

    private static final String PAGE_CRITERION = "learned";
    /** Recipes under {@code ring_lore/<page>/} can only be crafted, and only show in the recipe book, once that page is known. */
    public static final String RECIPE_FOLDER = "ring_lore/";

    private RingKnowledge() {
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> unlockRecipes(handler.getPlayer()));
    }

    /** The page a recipe is locked behind, or null for an ordinary recipe. */
    public static @Nullable Identifier recipePage(RegistryKey<Recipe<?>> recipe) {
        Identifier id = recipe.getValue();
        if (!id.getNamespace().equals(MiddleEarth.MOD_ID) || !id.getPath().startsWith(RECIPE_FOLDER)) {
            return null;
        }
        String rest = id.getPath().substring(RECIPE_FOLDER.length());
        int slash = rest.indexOf('/');
        return slash < 0 ? null : MiddleEarth.id(rest.substring(0, slash));
    }

    public static boolean isLocked(RegistryKey<Recipe<?>> recipe) {
        return recipePage(recipe) != null;
    }

    public static boolean canMake(@Nullable PlayerEntity player, RegistryKey<Recipe<?>> recipe) {
        Identifier page = recipePage(recipe);
        if (page == null) {
            return true;
        }
        List<Identifier> known = player == null ? null : player.getAttached(PAGES);
        return known != null && known.contains(page);
    }

    /** Puts every page-locked recipe the player may make into their recipe book. */
    private static void unlockRecipes(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) {
            return;
        }
        List<RecipeEntry<?>> recipes = new ArrayList<>();
        for (RecipeEntry<?> entry : server.getRecipeManager().values()) {
            if (isLocked(entry.id()) && canMake(player, entry.id())) {
                recipes.add(entry);
            }
        }
        if (!recipes.isEmpty()) {
            player.unlockRecipes(recipes);
        }
    }

    public static boolean knows(PlayerEntity player, RegistryKey<RingLorePage> page) {
        List<Identifier> known = player.getAttached(PAGES);
        return known != null && known.contains(page.getValue());
    }

    /** Teaches the pages this player just bound into a tome of {@code tome}; already-known pages are skipped. */
    public static void learn(ServerPlayerEntity player, RegistryKey<RingLoreTome> tome, List<RegistryKey<RingLorePage>> pages) {
        if (tome == null) {
            return;
        }
        List<Identifier> known = player.getAttachedOrCreate(PAGES);
        List<Identifier> learned = null;
        for (RegistryKey<RingLorePage> page : pages) {
            if (known.contains(page.getValue()) || (learned != null && learned.contains(page.getValue()))) {
                continue;
            }
            if (learned == null) {
                learned = new ArrayList<>(known);
            }
            learned.add(page.getValue());
            grant(player, advancementId(tome, page.getValue().getPath()), PAGE_CRITERION);
            grant(player, advancementId(tome, "restored"), page.getValue().getPath());
        }
        if (learned != null) {
            player.setAttached(PAGES, List.copyOf(learned));
            unlockRecipes(player);
        }
    }

    private static Identifier advancementId(RegistryKey<RingLoreTome> tome, String node) {
        return MiddleEarth.id("ring_lore/" + tome.getValue().getPath() + "/" + node);
    }

    private static void grant(ServerPlayerEntity player, Identifier id, String criterion) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) {
            return;
        }
        AdvancementEntry advancement = server.getAdvancementLoader().get(id);
        if (advancement != null) {
            player.getAdvancementTracker().grantCriterion(advancement, criterion);
        }
    }
}
