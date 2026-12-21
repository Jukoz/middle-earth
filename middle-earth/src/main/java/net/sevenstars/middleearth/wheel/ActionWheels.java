package net.sevenstars.middleearth.wheel;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.network.packets.server2client.PacketOpenActionWheel;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The server side of action wheels. Systems register their hooks here (actions that run, conditions that grey an
 * option out, sources that list options built from the world, like the metals a player can load) and wheel data
 * refers to them by id. A wheel is resolved fresh for the player every time it opens and again when an option is
 * picked, so a stale or forged pick is checked against the current state before anything runs.
 */
public final class ActionWheels {
    @FunctionalInterface
    public interface Action {
        void run(WheelContext context, JsonObject args);
    }

    @FunctionalInterface
    public interface Condition {
        boolean test(WheelContext context, JsonObject args);
    }

    @FunctionalInterface
    public interface Source {
        List<WheelNode> options(WheelContext context, JsonObject args);
    }

    private static final Map<Identifier, Action> ACTIONS = new HashMap<>();
    private static final Map<Identifier, Condition> CONDITIONS = new HashMap<>();
    private static final Map<Identifier, Source> SOURCES = new HashMap<>();
    public static final Text LOCKED = Text.literal("???");
    private static final int REQUEST_TICKS = 4;
    private static final Map<UUID, Integer> LAST_OPEN = new HashMap<>(), LAST_CHOOSE = new HashMap<>();

    private ActionWheels() {
    }

    public static void registerAction(Identifier id, Action action) {
        ACTIONS.put(id, action);
    }

    public static void registerCondition(Identifier id, Condition condition) {
        CONDITIONS.put(id, condition);
    }

    public static void registerSource(Identifier id, Source source) {
        SOURCES.put(id, source);
    }

    public static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            LAST_OPEN.remove(handler.getPlayer().getUuid());
            LAST_CHOOSE.remove(handler.getPlayer().getUuid());
        });
        // {"type": "middle-earth:has_item", "item": "...", "count": n}
        registerCondition(MiddleEarth.id("has_item"), (context, args) -> {
            Item item = Registries.ITEM.get(Identifier.of(args.get("item").getAsString()));
            int count = args.has("count") ? args.get("count").getAsInt() : 1;
            return context.player().getInventory().count(item) >= count;
        });
        if (FabricLoader.getInstance().isDevelopmentEnvironment()) {
            // for trying wheels out from a test data pack: {"type": "middle-earth:debug_message", "text": "..."}
            registerAction(MiddleEarth.id("debug_message"), (context, args) ->
                context.player().sendMessage(Text.literal(args.has("text") ? args.get("text").getAsString() : "picked"), false));
        }
    }

    /** One wheel open and one pick per player every REQUEST_TICKS; the rest are dropped. Server thread only. */
    public static boolean allowRequest(ServerPlayerEntity player, boolean choosing) {
        Map<UUID, Integer> map = choosing ? LAST_CHOOSE : LAST_OPEN;
        int now = player.getEntityWorld().getServer().getTicks();
        Integer last = map.get(player.getUuid());
        if (last != null && now - last < REQUEST_TICKS && now >= last) {
            return false;
        }
        map.put(player.getUuid(), now);
        return true;
    }

    public static boolean open(ServerPlayerEntity player, WheelTarget target) {
        WheelContext context = WheelContext.of(player, target);
        WheelNode root = context == null ? null : resolve(context);
        if (root == null || root.children().isEmpty()) {
            return false;
        }
        ServerPlayNetworking.send(player, new PacketOpenActionWheel(target, root));
        return true;
    }

    /** Runs the option at {@code path}, if the target's wheel still offers it to this player and it is enabled. */
    public static void choose(ServerPlayerEntity player, WheelTarget target, List<String> path) {
        WheelContext context = WheelContext.of(player, target);
        WheelNode node = context == null ? null : resolve(context);
        for (String id : path) {
            if (node == null || !node.enabled()) {
                return;
            }
            node = node.child(id);
        }
        if (node == null || !node.enabled() || node.isBranch() || node.action() == null) {
            return;
        }
        Action action = ACTIONS.get(node.action().type());
        if (action == null) {
            MiddleEarth.LOGGER.logError("Unknown action wheel action " + node.action().type());
            return;
        }
        try {
            action.run(context, node.action().args());
        } catch (RuntimeException e) {
            MiddleEarth.LOGGER.logError("Action wheel action " + node.action().type() + " failed", e);
        }
        if (node.stay()) {
            // the client kept its wheel open: send it again as it now resolves
            WheelContext after = WheelContext.of(player, target);
            WheelNode root = after == null ? null : resolve(after);
            if (root != null) {
                ServerPlayNetworking.send(player, new PacketOpenActionWheel(target, root));
            }
        }
    }

    public static @Nullable WheelNode resolve(WheelContext context) {
        ActionWheel wheel = find(context);
        if (wheel == null) {
            return null;
        }
        int[] budget = {WheelNode.MAX_NODES};
        List<WheelNode> children = new ArrayList<>(resolveAll(context, wheel.options(), 1, budget));
        wheel.source().ifPresent(call -> addMade(context, call, children, budget));
        return WheelNode.branch("", ItemStack.EMPTY, Text.empty(), Text.translatable(wheel.title()), true, children);
    }

    private static @Nullable ActionWheel find(WheelContext context) {
        Registry<ActionWheel> registry = context.world().getRegistryManager()
            .getOptional(DynamicRegistriesME.ACTION_WHEEL).orElse(null);
        if (registry == null) {
            return null;
        }
        ActionWheel best = null;
        for (ActionWheel wheel : registry) {
            if ((best == null || wheel.priority() > best.priority()) && wheel.fits(context) && wheel.condition().map(call -> test(context, call)).orElse(true)) {
                best = wheel;
            }
        }
        return best;
    }

    // budget[0] = options still allowed in the whole wheel, so no data pack can build an oversized packet
    private static List<WheelNode> resolveAll(WheelContext context, List<WheelOption> options, int depth, int[] budget) {
        List<WheelNode> nodes = new ArrayList<>();
        for (WheelOption option : options) {
            if (budget[0] <= 0) {
                MiddleEarth.LOGGER.logError("An action wheel has more than " + WheelNode.MAX_NODES + " options; the rest are left out");
                break;
            }
            budget[0]--;
            nodes.add(resolve(context, option, depth, budget));
        }
        if (nodes.size() > WheelNode.MAX_OPTIONS) {
            MiddleEarth.LOGGER.logError("An action wheel level has " + nodes.size() + " options; only "
                + WheelNode.MAX_OPTIONS + " are shown");
            return nodes.subList(0, WheelNode.MAX_OPTIONS);
        }
        return nodes;
    }

    private static WheelNode resolve(WheelContext context, WheelOption option, int depth, int[] budget) {
        List<ItemStack> icons = option.icon().orElse(List.of()).stream().map(ItemStack::copy).toList();
        ItemStack icon = icons.isEmpty() ? ItemStack.EMPTY : icons.getFirst();
        Identifier sprite = option.sprite().orElse(null);
        Text label = option.label().<Text>map(Text::translatable).orElse(icon.isEmpty() ? Text.literal(option.id()) : icon.getName());
        if (option.requires().isPresent() && !test(context, option.requires().get())) {
            return WheelNode.leaf(option.id(), ItemStack.EMPTY, option.lockedLabel().<Text>map(Text::translatable).orElse(LOCKED), false, null)
                .withIcons(option.lockedIcon().orElse(List.of()).stream().map(ItemStack::copy).toList());
        }
        boolean enabled = option.condition().map(call -> test(context, call)).orElse(true);
        boolean branch = !option.options().isEmpty() || option.source().isPresent();
        if (!branch) {
            return WheelNode.leaf(option.id(), icon, label, enabled && option.action().isPresent(), option.action().orElse(null))
                .withIcons(icons).withSprite(sprite);
        }
        List<WheelNode> children = new ArrayList<>();
        if (depth < WheelNode.MAX_DEPTH) {
            children.addAll(resolveAll(context, option.options(), depth + 1, budget));
            option.source().ifPresent(call -> addMade(context, call, children, budget));
        }
        if (children.size() > WheelNode.MAX_OPTIONS) {
            children.subList(WheelNode.MAX_OPTIONS, children.size()).clear();
        }
        Text title = option.title().<Text>map(Text::translatable).orElse(label);
        return (children.isEmpty() ? WheelNode.leaf(option.id(), icon, label, false, null)
            : WheelNode.branch(option.id(), icon, label, title, enabled, children)).withIcons(icons).withSprite(sprite);
    }

    private static void addMade(WheelContext context, WheelCall call, List<WheelNode> children, int[] budget) {
        for (WheelNode made : source(context, call)) {
            int size = made.size();
            if (children.size() >= WheelNode.MAX_OPTIONS || size > budget[0]) {
                break;
            }
            budget[0] -= size;
            children.add(made);
        }
    }

    private static boolean test(WheelContext context, WheelCall call) {
        Condition condition = CONDITIONS.get(call.type());
        if (condition == null) {
            MiddleEarth.LOGGER.logError("Unknown action wheel condition " + call.type());
            return false;
        }
        try {
            return condition.test(context, call.args());
        } catch (RuntimeException e) {
            MiddleEarth.LOGGER.logError("Action wheel condition " + call.type() + " failed", e);
            return false;
        }
    }

    private static List<WheelNode> source(WheelContext context, WheelCall call) {
        Source source = SOURCES.get(call.type());
        if (source == null) {
            MiddleEarth.LOGGER.logError("Unknown action wheel source " + call.type());
            return List.of();
        }
        try {
            return source.options(context, call.args());
        } catch (RuntimeException e) {
            MiddleEarth.LOGGER.logError("Action wheel source " + call.type() + " failed", e);
            return List.of();
        }
    }
}
