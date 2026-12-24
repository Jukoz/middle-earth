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
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.boardgames.BoardGames;
import net.sevenstars.middleearth.features.boardgames.rules.CellGame;
import net.sevenstars.middleearth.features.boardgames.rules.Click;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The game on a cell board, held by its near-left part. The server owns the position: each click is checked against
 * the seat whose turn it is and the rules, refused clicks explain themselves on the action bar, and every change is
 * sent to watching clients through the normal block entity update.
 * <p>The first move made for a seat claims it; one player may hold both seats to practise. Sneak-using with an empty
 * hand resets the board: anyone may once the game is over or abandoned, a seated player during play by doing it twice
 * within three seconds.</p>
 */
public class BoardGameBlockEntity extends BlockEntity {
    /** Players within this many blocks hear the moves and see the result announced. */
    public static final double ANNOUNCE_RANGE = 16;
    private static final int RESET_CONFIRM_TICKS = 60;

    private final BoardKind kind;
    private final CellGame game;
    private final Seats seats = new Seats(2);
    private int moves;
    private @Nullable UUID resetArmedBy;
    private long resetArmedAt;

    public BoardGameBlockEntity(BlockPos pos, BlockState state) {
        super(BoardGames.BOARD_ENTITY, pos, state);
        this.kind = state.getBlock() instanceof BoardGameBlock board ? board.kind() : BoardKind.HUNT;
        this.game = kind.newGame();
    }

    public BoardKind kind() {
        return kind;
    }

    public CellGame game() {
        return game;
    }

    public Seats seats() {
        return seats;
    }

    public Direction facing() {
        BlockState state = getCachedState();
        return state.contains(BoardGameBlock.FACING) ? state.get(BoardGameBlock.FACING) : Direction.SOUTH;
    }

    /** The board cell under a world point, or {@link CellGame#NONE}. */
    public int cellAt(Vec3d point) {
        double[] uv = BoardGameBlock.boardPoint(pos, facing(), point);
        return kind.cellAt(uv[0], uv[1]);
    }

    public Vec3d centre() {
        BlockPos far = BoardGameBlock.partPos(pos, facing(), (kind.width - 1) + 2 * (kind.depth - 1));
        return pos.toCenterPos().add(far.toCenterPos()).multiply(0.5);
    }

    void use(PlayerEntity player, Vec3d hit) {
        if (!(player instanceof ServerPlayerEntity serverPlayer) || !(world instanceof ServerWorld serverWorld)) return;
        if (player.isSneaking()) {
            tryReset(serverPlayer, serverWorld);
            return;
        }
        if (game.over()) {
            tell(serverPlayer, Text.translatable("boardgame.middle-earth.reset_hint"));
            return;
        }
        int cell = cellAt(hit);
        if (cell == CellGame.NONE) {
            tell(serverPlayer, Text.translatable("boardgame.middle-earth.refused.off_board"));
            return;
        }
        int seat = game.toMove();
        UUID holder = seats.id(seat);
        if (holder != null && !holder.equals(player.getUuid())) {
            tell(serverPlayer, Text.translatable("boardgame.middle-earth.not_your_turn", seats.name(seat)));
            return;
        }
        Click click = game.click(cell);
        if (!click.changed()) {
            tell(serverPlayer, Text.translatable("boardgame.middle-earth.refused." + click.reason()));
            return;
        }
        if (holder == null) seats.take(seat, serverPlayer);
        resetArmedBy = null;
        boolean move = click.kind() != Click.Kind.SELECT && click.kind() != Click.Kind.DESELECT;
        if (move) moves++;
        sound(serverWorld, click);
        if (click.captured() > 0) {
            announce(serverWorld, Text.translatable("boardgame.middle-earth." + kind.key + ".captured",
                seats.name(seat), click.captured()), false);
        }
        if (game.over()) announceResult(serverWorld);
        changed();
    }

    private void tryReset(ServerPlayerEntity player, ServerWorld world) {
        boolean seated = seats.seatOf(player.getUuid()) >= 0;
        if (game.over() || moves == 0 || seats.abandoned()) {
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
        moves = 0;
        resetArmedBy = null;
        world.playSound(null, pos, SoundEvents.BLOCK_WOOD_HIT, SoundCategory.BLOCKS, 0.6f, 1.2f);
        announce(world, Text.translatable("boardgame.middle-earth.reset", by.getName()), true);
        changed();
    }

    private void announceResult(ServerWorld world) {
        int winner = game.winner();
        Text result = winner == CellGame.DRAW
            ? Text.translatable("boardgame.middle-earth." + kind.key + ".draw")
            : Text.translatable("boardgame.middle-earth." + kind.key + ".won." + winner, who(winner));
        announce(world, result, false);
        world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.BLOCKS, 0.7f, 1.0f);
    }

    /** A seat's player name, or a stand-in when nobody holds it. */
    public Text who(int seat) {
        return seats.held(seat) ? Text.literal(seats.name(seat))
            : Text.translatable("boardgame.middle-earth.unseated");
    }

    private void sound(ServerWorld world, Click click) {
        SoundEvent sound = switch (kind) {
            case HUNT -> SoundEvents.BLOCK_WOOD_PLACE;
            case SOLDIERS -> SoundEvents.BLOCK_STONE_PLACE;
            case SOWING -> SoundEvents.BLOCK_AMETHYST_BLOCK_HIT;
            case MERELS -> SoundEvents.BLOCK_GRAVEL_HIT;
        };
        float pitch = click.kind() == Click.Kind.SELECT || click.kind() == Click.Kind.DESELECT ? 1.6f : 1.1f;
        world.playSound(null, pos, sound, SoundCategory.BLOCKS, 0.5f, pitch);
        if (click.captured() > 0) {
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.BLOCKS, 0.4f, 0.8f);
        }
    }

    private void tell(ServerPlayerEntity player, Text text) {
        player.sendMessage(text, true);
    }

    /** Sends a line to everyone near the board: on the action bar, and in chat too unless {@code barOnly}. */
    private void announce(ServerWorld world, Text text, boolean barOnly) {
        Vec3d centre = centre();
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (p.squaredDistanceTo(centre) > ANNOUNCE_RANGE * ANNOUNCE_RANGE) continue;
            p.sendMessage(text, true);
            if (!barOnly) p.sendMessage(text, false);
        }
    }

    public static void serverTick(World world, BlockPos pos, BlockState state, BoardGameBlockEntity board) {
        if (world.getTime() % 20 != 0 || !(world instanceof ServerWorld serverWorld)) return;
        boolean wasAbandoned = board.seats.abandoned();
        int freed = board.seats.tickSecond(serverWorld, BlockPos.ofFloored(board.centre()));
        if (freed != 0) {
            board.changed();
        } else if (wasAbandoned != board.seats.abandoned() || board.seats.anyHeld()) {
            board.markDirty();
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
        view.putInt("moves", moves);
        seats.write(view.get("seats"));
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        game.load(view.getOptionalIntArray("game").orElse(null));
        moves = view.getInt("moves", 0);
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
