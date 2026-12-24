package net.sevenstars.middleearth.features.boardgames.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.boardgames.BoardGames;
import net.sevenstars.middleearth.features.boardgames.rules.KnucklebonesGame;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.random.RandomGenerator;

/**
 * A knucklebones game for up to four players around one mat. Using the mat before the first throw takes a seat, in
 * seat order; the first seat's first throw locks the seats. After that each use by the player whose turn it is throws
 * the bones. A player who leaves mid-game drops out. Resetting works as on the boards: sneak-use with an empty hand,
 * twice within three seconds while a game runs.
 */
public class KnucklebonesBlockEntity extends BlockEntity {
    private static final int RESET_CONFIRM_TICKS = 60;

    private final KnucklebonesGame game = new KnucklebonesGame();
    private final Seats seats = new Seats(KnucklebonesGame.MAX_SEATS);
    private @Nullable UUID resetArmedBy;
    private long resetArmedAt;

    public KnucklebonesBlockEntity(BlockPos pos, BlockState state) {
        super(BoardGames.KNUCKLEBONES_ENTITY, pos, state);
    }

    public KnucklebonesGame game() {
        return game;
    }

    public Seats seats() {
        return seats;
    }

    void use(PlayerEntity player) {
        if (!(player instanceof ServerPlayerEntity serverPlayer) || !(world instanceof ServerWorld serverWorld)) return;
        if (player.isSneaking()) {
            tryReset(serverPlayer, serverWorld);
            return;
        }
        if (game.over()) {
            tell(serverPlayer, Text.translatable("boardgame.middle-earth.reset_hint"));
            return;
        }
        int seat = seats.seatOf(player.getUuid());
        if (!game.started()) {
            if (seat < 0) {
                int joined = game.join();
                if (joined < 0) {
                    tell(serverPlayer, Text.translatable("boardgame.middle-earth.knucklebones.full"));
                    return;
                }
                seats.take(joined, serverPlayer);
                announce(serverWorld, Text.translatable("boardgame.middle-earth.knucklebones.joined", player.getName(), joined + 1));
                changed();
                return;
            }
            int first = firstSeat();
            if (seat != first) {
                tell(serverPlayer, Text.translatable("boardgame.middle-earth.knucklebones.wait_first", seats.name(first)));
                return;
            }
        } else if (seat < 0) {
            tell(serverPlayer, Text.translatable("boardgame.middle-earth.knucklebones.begun"));
            return;
        } else if (seat != game.current()) {
            tell(serverPlayer, Text.translatable("boardgame.middle-earth.knucklebones.not_your_throw", seats.name(game.current())));
            return;
        }
        resetArmedBy = null;
        game.throwBones(random(serverWorld));
        serverWorld.playSound(null, pos, SoundEvents.BLOCK_BONE_BLOCK_HIT, SoundCategory.BLOCKS, 0.8f, 1.4f);
        announceThrow(serverWorld, serverPlayer);
        changed();
    }

    private static RandomGenerator random(ServerWorld world) {
        net.minecraft.util.math.random.Random r = world.getRandom();
        return new RandomGenerator() {
            @Override
            public long nextLong() {
                return r.nextLong();
            }

            @Override
            public int nextInt(int bound) {
                return r.nextInt(bound);
            }
        };
    }

    private int firstSeat() {
        for (int s = 0; s < KnucklebonesGame.MAX_SEATS; s++) if (game.seated(s)) return s;
        return 0;
    }

    private void announceThrow(ServerWorld world, ServerPlayerEntity player) {
        KnucklebonesGame.Throw named = game.lastThrow();
        String sides = game.face(0) + "-" + game.face(1) + "-" + game.face(2) + "-" + game.face(3);
        Text line = named == KnucklebonesGame.Throw.PLAIN
            ? Text.translatable("boardgame.middle-earth.knucklebones.threw", player.getName(), sides, game.lastScore())
            : Text.translatable("boardgame.middle-earth.knucklebones.threw_named", player.getName(),
                Text.translatable("boardgame.middle-earth.knucklebones.throw." + named.name().toLowerCase()), sides, game.lastScore());
        announce(world, line);
        if (named == KnucklebonesGame.Throw.VENUS) {
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.BLOCKS, 0.6f, 1.5f);
        }
        if (game.over()) {
            Text won = Text.translatable("boardgame.middle-earth.knucklebones.won", seats.name(game.winner()), game.score(game.winner()));
            announceChat(world, won);
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.BLOCKS, 0.7f, 1.0f);
        } else if (game.throwingOff() && game.current() != KnucklebonesGame.NONE && game.lastSeat() != game.current()) {
            announceChat(world, Text.translatable("boardgame.middle-earth.knucklebones.throw_off"));
        }
    }

    private void tryReset(ServerPlayerEntity player, ServerWorld world) {
        boolean seated = seats.seatOf(player.getUuid()) >= 0;
        if (game.over() || !game.started() || seats.abandoned()) {
            if (!game.started() && !game.over() && seated) {
                // before the first throw a sneak-use simply gives the seat back
                int seat = seats.seatOf(player.getUuid());
                game.leave(seat);
                seats.free(seat);
                tell(player, Text.translatable("boardgame.middle-earth.knucklebones.left"));
                changed();
                return;
            }
            reset(world, player);
            return;
        }
        if (!seated) {
            tell(player, Text.translatable("boardgame.middle-earth.reset_seated_only"));
            return;
        }
        long now = world.getTime();
        if (player.getUuid().equals(resetArmedBy) && now - resetArmedAt <= RESET_CONFIRM_TICKS) {
            reset(world, player);
            return;
        }
        resetArmedBy = player.getUuid();
        resetArmedAt = now;
        tell(player, Text.translatable("boardgame.middle-earth.reset_confirm"));
    }

    private void reset(ServerWorld world, ServerPlayerEntity by) {
        game.reset();
        seats.clear();
        resetArmedBy = null;
        world.playSound(null, pos, SoundEvents.BLOCK_BONE_BLOCK_PLACE, SoundCategory.BLOCKS, 0.6f, 1.2f);
        announce(world, Text.translatable("boardgame.middle-earth.reset", by.getName()));
        changed();
    }

    private void tell(ServerPlayerEntity player, Text text) {
        player.sendMessage(text, true);
    }

    private void announce(ServerWorld world, Text text) {
        forNearby(world, p -> p.sendMessage(text, true));
    }

    private void announceChat(ServerWorld world, Text text) {
        forNearby(world, p -> {
            p.sendMessage(text, true);
            p.sendMessage(text, false);
        });
    }

    private void forNearby(ServerWorld world, java.util.function.Consumer<ServerPlayerEntity> action) {
        Vec3d centre = pos.toCenterPos();
        double range = BoardGameBlockEntity.ANNOUNCE_RANGE;
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (p.squaredDistanceTo(centre) <= range * range) action.accept(p);
        }
    }

    public static void serverTick(World world, BlockPos pos, BlockState state, KnucklebonesBlockEntity mat) {
        if (world.getTime() % 20 != 0 || !(world instanceof ServerWorld serverWorld)) return;
        int freed = mat.seats.tickSecond(serverWorld, pos);
        if (freed != 0) {
            for (int s = 0; s < KnucklebonesGame.MAX_SEATS; s++) {
                if ((freed & (1 << s)) != 0) mat.game.leave(s);
            }
            mat.changed();
        } else if (mat.seats.anyHeld()) {
            mat.markDirty();
        }
    }

    private void changed() {
        markDirty();
        if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        view.putIntArray("game", game.save());
        seats.write(view.get("seats"));
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        game.load(view.getOptionalIntArray("game").orElse(null));
        seats.read(view.getReadView("seats"));
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
