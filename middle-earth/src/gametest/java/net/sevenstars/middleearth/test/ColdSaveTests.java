package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.storage.RegionFile;
import net.minecraft.world.storage.StorageIoWorker;
import net.sevenstars.middleearth.mixin.coldsave.RegionBasedStorageAccessor;
import net.sevenstars.middleearth.mixin.coldsave.StorageIoWorkerAccessor;
import net.sevenstars.middleearth.perf.coldsave.ColdCompactor;
import net.sevenstars.middleearth.perf.coldsave.ColdSaves;

import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Cold-chunk packing on the test world, each test in a region of its own:
 *  - packed chunks read back identical apart from the light and heightmaps packing strips, load into the world relit
 *    (sky and block light), take an edit that survives unloading, and expand back into a region file;
 *  - the rule for leaving unfinished chunks out of a pack, at the region's edges and the write reach;
 *  - a read or save of the region while it is being packed calls the packing off;
 *  - a save that fails leaves the packed copy in place;
 *  - a world that stopped with a chunk in both the region file and the pack, and a half-written pack, starts cleanly
 *    with the region file's copy winning;
 *  - a region that already has a pack is packed again with its newer region-file chunks.
 */
public class ColdSaveTests {
    private static final int RZ = -173;

    @GameTest(maxTicks = 8000)
    public void packedChunksLoadEditAndReload(TestContext context) {
        Region r = new Region(context, 211);
        int x0 = r.rx * 32 + 13, z0 = RZ * 32 + 13;
        r.generate(x0, z0, 6);
        ChunkPos edited = new ChunkPos(x0 + 2, z0 + 2);
        ChunkPos lit = new ChunkPos(x0 + 3, z0 + 3);
        BlockPos glow = r.surface(lit).up(3);
        r.world.setBlockState(glow, Blocks.GLOWSTONE.getDefaultState());
        r.afterUnload(() -> {
            Map<ChunkPos, NbtCompound> before = r.saveAndRead(x0, z0, 6);
            r.pack(result -> {
                context.assertTrue(result.contains("packed"), "region packed: " + result);
                context.assertFalse(Files.exists(r.mca()), "region file removed once packed");
                for (Map.Entry<ChunkPos, NbtCompound> e : before.entrySet()) {
                    ChunkPos pos = e.getKey();
                    context.assertTrue(ColdSaves.has(r.dir, pos), "chunk " + pos + " is in the pack");
                    NbtCompound after = r.read(pos);
                    context.assertTrue(after != null, "chunk " + pos + " reads back");
                    context.assertFalse(after.getBoolean("isLightOn", true), "chunk " + pos + " is saved to be relit");
                    context.assertEquals(withoutStripped(e.getValue()), withoutStripped(after), "everything but light and heightmaps of " + pos);
                }

                // load packed chunks into the world: relit as they load, then one edited and saved
                r.world.getChunk(edited.x, edited.z);
                r.world.getChunk(lit.x, lit.z);
                BlockPos top = r.surface(edited);
                context.waitAndRun(20, () -> {
                    context.assertEquals(15, r.world.getLightLevel(LightType.SKY, top.up(2)), "open sky over a packed chunk is relit");
                    context.assertEquals(14, r.world.getLightLevel(LightType.BLOCK, glow.up()), "glowstone in a packed chunk lights again");
                    r.world.setBlockState(top, Blocks.GOLD_BLOCK.getDefaultState());
                    r.world.getChunkManager().save(true);
                    r.worker.completeAll(true).join();
                    context.assertFalse(ColdSaves.has(r.dir, edited), "an edited chunk leaves the pack once saved");

                    // after it unloads, it loads again from the region file with the edit
                    r.afterUnload(() -> {
                        r.world.getChunk(edited.x, edited.z);
                        context.waitAndRun(20, () -> {
                            context.assertTrue(r.world.getBlockState(top).isOf(Blocks.GOLD_BLOCK), "the edit survives unloading and reloading");
                            context.assertEquals(15, r.world.getLightLevel(LightType.SKY, top.up(2)), "sky light after reloading");

                            // expanding writes the rest back into the region file and removes the pack
                            r.afterUnload(() -> {
                                ColdCompactor.expandAll(r.world).join();
                                r.worker.completeAll(true).join();
                                context.assertFalse(Files.exists(r.mcz()), "pack removed once expanded");
                                for (Map.Entry<ChunkPos, NbtCompound> e : before.entrySet()) {
                                    if (e.getKey().equals(edited)) continue;
                                    context.assertEquals(withoutStripped(e.getValue()), withoutStripped(r.read(e.getKey())),
                                            "chunk " + e.getKey() + " after expanding");
                                }
                                context.complete();
                            });
                        });
                    });
                });
            });
        });
    }

    @GameTest
    public void unfinishedChunkDropRule(TestContext context) {
        int reach = ColdCompactor.writeReach();
        ChunkStatus first = ColdCompactor.firstWritingStatus();
        ChunkStatus before = ChunkStatus.BIOMES.isEarlierThan(first) ? ChunkStatus.BIOMES : ChunkStatus.EMPTY;
        context.assertTrue(reach >= 1, "write reach is at least one chunk");
        context.assertTrue(before.isEarlierThan(first), "some status comes before the first block-writing step");
        int mid = 16 + 16 * 32;

        ChunkStatus[] stage = new ChunkStatus[1024];
        boolean[] starts = new boolean[1024];
        stage[mid] = before;
        context.assertTrue(ColdCompactor.droppable(mid, stage, starts), "a lone unwritten chunk in the middle of a region goes");
        context.assertFalse(ColdCompactor.droppable(mid + 1, stage, starts), "an empty slot is never dropped");
        starts[mid] = true;
        context.assertFalse(ColdCompactor.droppable(mid, stage, starts), "a chunk holding a structure start stays");
        starts[mid] = false;
        stage[mid] = first;
        context.assertFalse(ColdCompactor.droppable(mid, stage, starts), "a chunk with blocks stays");
        stage[mid] = before;

        stage[mid + reach] = first;
        context.assertFalse(ColdCompactor.droppable(mid, stage, starts), "a chunk with blocks within the write reach keeps it");
        stage[mid + reach] = null;
        stage[mid + reach * 32] = ChunkStatus.FULL;
        context.assertFalse(ColdCompactor.droppable(mid, stage, starts), "so does a finished (or earlier packed) one");
        stage[mid + reach * 32] = null;
        stage[mid + reach + 1] = ChunkStatus.FULL;
        context.assertTrue(ColdCompactor.droppable(mid, stage, starts), "one just past the write reach doesn't");
        stage[mid + reach + 1] = before;
        stage[mid - 1] = before;
        context.assertTrue(ColdCompactor.droppable(mid, stage, starts), "unwritten neighbours don't");

        ChunkStatus[] edge = new ChunkStatus[1024];
        int nearWest = (reach - 1) + 16 * 32, clearWest = reach + 16 * 32;
        edge[nearWest] = before;
        edge[clearWest] = before;
        context.assertFalse(ColdCompactor.droppable(nearWest, edge, new boolean[1024]), "within the reach of the west edge stays");
        context.assertTrue(ColdCompactor.droppable(clearWest, edge, new boolean[1024]), "just clear of it goes");
        int east = (31 - reach + 1) + 16 * 32, south = 16 + (31 - reach + 1) * 32, north = 16 + (reach - 1) * 32;
        edge[east] = before;
        edge[south] = before;
        edge[north] = before;
        context.assertFalse(ColdCompactor.droppable(east, edge, new boolean[1024]), "within the reach of the east edge stays");
        context.assertFalse(ColdCompactor.droppable(south, edge, new boolean[1024]), "within the reach of the south edge stays");
        context.assertFalse(ColdCompactor.droppable(north, edge, new boolean[1024]), "within the reach of the north edge stays");
        context.complete();
    }

    @GameTest(maxTicks = 8000)
    public void touchingARegionCallsOffItsPacking(TestContext context) {
        Region r = new Region(context, 212);
        int x0 = r.rx * 32 + 13, z0 = RZ * 32 + 13;
        ChunkPos probe = new ChunkPos(x0 + 1, z0 + 1);
        r.generate(x0, z0, 3);
        r.afterUnload(() -> {
            Map<ChunkPos, NbtCompound> before = r.saveAndRead(x0, z0, 3);
            long key = ChunkPos.toLong(r.rx, RZ);
            // a read of the region from the disk thread while the pack waits to be committed
            ColdCompactor.beforeCommit = k -> {
                if (k == key) quietly(() -> r.storage.middleearth$coldRegionFile(probe));
            };
            r.pack(read -> {
                context.assertTrue(read.contains("left as it was"), "a read calls packing off: " + read);
                r.assertUnpacked(before);
                // a save into the region at the same moment
                ColdCompactor.beforeCommit = k -> {
                    if (k == key) quietly(() -> r.storage.middleearth$coldWrite(probe, before.get(probe)));
                };
                r.pack(saved -> {
                    context.assertTrue(saved.contains("left as it was"), "a save calls packing off: " + saved);
                    r.assertUnpacked(before);
                    ColdCompactor.beforeCommit = null;
                    r.pack(clean -> {
                        context.assertTrue(clean.contains("packed"), "left alone, the same region packs: " + clean);
                        context.complete();
                    });
                });
            });
        });
    }

    @GameTest(maxTicks = 8000)
    public void failedSaveKeepsThePackedCopy(TestContext context) {
        Region r = new Region(context, 213);
        int x0 = r.rx * 32 + 13, z0 = RZ * 32 + 13;
        ChunkPos pos = new ChunkPos(x0 + 1, z0 + 1);
        r.generate(x0, z0, 3);
        r.afterUnload(() -> {
            Map<ChunkPos, NbtCompound> before = r.saveAndRead(x0, z0, 3);
            r.pack(result -> {
                context.assertTrue(result.contains("packed"), "region packed: " + result);
                NbtCompound marked = r.read(pos).copy();
                marked.putBoolean("middleearth_test", true);
                // a save whose write throws: its region file is closed under it
                boolean threw = r.onDisk(() -> {
                    try {
                        RegionFile file = r.storage.middleearth$coldRegionFile(pos);
                        r.storage.middleearth$coldOpenFiles().remove(ChunkPos.toLong(r.rx, RZ));
                        file.close();
                        try (DataOutputStream out = file.getChunkOutputStream(pos)) {
                            NbtIo.writeCompound(marked, out);
                        }
                        return false;
                    } catch (IOException e) {
                        return true;
                    }
                });
                context.assertTrue(threw, "the save failed");
                context.assertTrue(ColdSaves.has(r.dir, pos), "the packed copy is still there after a failed save");
                NbtCompound after = r.read(pos);
                context.assertFalse(after.contains("middleearth_test"), "the failed save left nothing behind");
                context.assertEquals(withoutStripped(before.get(pos)), withoutStripped(after), "the chunk reads as packed");
                context.complete();
            });
        });
    }

    @GameTest(maxTicks = 8000)
    public void startsCleanWithBothCopiesAndALeftoverPack(TestContext context) {
        Region r = new Region(context, 214);
        int x0 = r.rx * 32 + 13, z0 = RZ * 32 + 13;
        ChunkPos saved = new ChunkPos(x0 + 1, z0 + 1), other = new ChunkPos(x0, z0);
        r.generate(x0, z0, 3);
        r.afterUnload(() -> {
            Map<ChunkPos, NbtCompound> before = r.saveAndRead(x0, z0, 3);
            r.pack(result -> {
                context.assertTrue(result.contains("packed"), "region packed: " + result);
                NbtCompound marked = r.read(saved).copy();
                marked.putBoolean("middleearth_test", true);
                Path leftover = r.dir.resolve("r." + r.rx + "." + RZ + ".mcz.tmp");
                boolean ok = r.onDisk(() -> {
                    try {
                        byte[] pack = Files.readAllBytes(r.mcz());
                        r.storage.middleearth$coldWrite(saved, marked);
                        if (ColdSaves.has(r.dir, saved)) return false;
                        // as if the game stopped right after the region file write, before the packed copy was cleared,
                        // and while another pack was half written
                        RegionFile open = r.storage.middleearth$coldOpenFiles().remove(ChunkPos.toLong(r.rx, RZ));
                        if (open != null) open.close();
                        Files.write(r.mcz(), pack);
                        Files.write(leftover, new byte[]{1, 2, 3});
                        ColdSaves.reload(r.dir);
                        ColdCompactor.cleanLeftovers(r.dir);
                        return true;
                    } catch (IOException e) {
                        return false;
                    }
                });
                context.assertTrue(ok, "set up a world with both copies");
                context.assertFalse(Files.exists(leftover), "a half-written pack is cleared at start");
                context.assertTrue(Files.exists(r.mca()) && ColdSaves.has(r.dir, saved), "both copies of the chunk are on disk");
                context.assertTrue(r.read(saved).getBoolean("middleearth_test", false), "the region file's copy wins");
                context.assertEquals(withoutStripped(before.get(other)), withoutStripped(r.read(other)), "the rest still read from the pack");
                context.complete();
            });
        });
    }

    @GameTest(maxTicks = 8000)
    public void repackingKeepsNewerRegionFileChunks(TestContext context) {
        Region r = new Region(context, 215);
        int x0 = r.rx * 32 + 13, z0 = RZ * 32 + 13;
        ChunkPos saved = new ChunkPos(x0 + 1, z0 + 1), other = new ChunkPos(x0 + 2, z0 + 2);
        r.generate(x0, z0, 3);
        r.afterUnload(() -> {
            Map<ChunkPos, NbtCompound> before = r.saveAndRead(x0, z0, 3);
            r.pack(first -> {
                context.assertTrue(first.contains("packed"), "region packed: " + first);
                NbtCompound marked = r.read(saved).copy();
                marked.putBoolean("middleearth_test", true);
                r.onDisk(() -> {
                    quietly(() -> r.storage.middleearth$coldWrite(saved, marked));
                    return true;
                });
                context.assertTrue(Files.exists(r.mca()) && !ColdSaves.has(r.dir, saved), "the saved chunk lives in a region file again");
                r.pack(second -> {
                    context.assertTrue(second.contains("packed"), "region packed again: " + second);
                    context.assertFalse(Files.exists(r.mca()), "region file removed once packed again");
                    context.assertTrue(ColdSaves.has(r.dir, saved), "the newer chunk is in the new pack");
                    context.assertTrue(r.read(saved).getBoolean("middleearth_test", false), "with its newer contents");
                    context.assertEquals(withoutStripped(before.get(other)), withoutStripped(r.read(other)), "the others carried over unchanged");
                    context.complete();
                });
            });
        });
    }

    /** One test's region of the test world and the storage behind it. */
    private static final class Region {
        final TestContext context;
        final ServerWorld world;
        final int rx;
        final StorageIoWorker worker;
        final StorageIoWorkerAccessor io;
        final RegionBasedStorageAccessor storage;
        final Path dir;
        final java.util.List<ChunkPos> generated = new java.util.ArrayList<>();

        Region(TestContext context, int rx) {
            this.context = context;
            this.world = context.getWorld();
            this.rx = rx;
            this.worker = (StorageIoWorker) world.getChunkManager().chunkLoadingManager.getWorker();
            this.io = (StorageIoWorkerAccessor) worker;
            this.storage = (RegionBasedStorageAccessor) (Object) io.middleearth$coldStorage();
            this.dir = storage.middleearth$coldDirectory();
        }

        Path mca() {
            return dir.resolve("r." + rx + "." + RZ + ".mca");
        }

        Path mcz() {
            return dir.resolve("r." + rx + "." + RZ + ".mcz");
        }

        void generate(int x0, int z0, int size) {
            for (int dz = 0; dz < size; dz++) {
                for (int dx = 0; dx < size; dx++) {
                    world.getChunk(x0 + dx, z0 + dz, ChunkStatus.FULL, true);
                    generated.add(new ChunkPos(x0 + dx, z0 + dz));
                }
            }
        }

        BlockPos surface(ChunkPos chunk) {
            int x = chunk.getStartX() + 8, z = chunk.getStartZ() + 8;
            return new BlockPos(x, world.getTopY(Heightmap.Type.MOTION_BLOCKING, x, z), z);
        }

        Map<ChunkPos, NbtCompound> saveAndRead(int x0, int z0, int size) {
            world.getChunkManager().save(true);
            worker.completeAll(true).join();
            Map<ChunkPos, NbtCompound> out = new HashMap<>();
            for (int dz = 0; dz < size; dz++) {
                for (int dx = 0; dx < size; dx++) {
                    ChunkPos pos = new ChunkPos(x0 + dx, z0 + dz);
                    NbtCompound nbt = read(pos);
                    context.assertTrue(nbt != null, "chunk " + pos + " saved before packing");
                    out.put(pos, nbt);
                }
            }
            return out;
        }

        NbtCompound read(ChunkPos pos) {
            Optional<NbtCompound> nbt = worker.readChunkData(pos).join();
            return nbt.orElse(null);
        }

        <T> T onDisk(Supplier<T> task) {
            return io.<T>middleearth$coldRun(task).join();
        }

        // packing runs one region at a time, so a test waits its turn behind the others
        void pack(Consumer<String> next) {
            String result = ColdCompactor.pack(world, rx, RZ).join();
            if (result.startsWith("another region")) context.waitAndRun(10, () -> pack(next));
            else next.accept(result);
        }

        void assertUnpacked(Map<ChunkPos, NbtCompound> before) {
            context.assertTrue(Files.exists(mca()), "the region file is still there");
            context.assertFalse(Files.exists(mcz()), "no pack was put in place");
            context.assertFalse(Files.exists(dir.resolve("r." + rx + "." + RZ + ".mcz.tmp")), "no half-written pack is left");
            for (Map.Entry<ChunkPos, NbtCompound> e : before.entrySet()) {
                context.assertFalse(ColdSaves.has(dir, e.getKey()), "chunk " + e.getKey() + " isn't packed");
                context.assertTrue(read(e.getKey()) != null, "chunk " + e.getKey() + " still reads");
            }
        }

        // waits (in steps of 20 ticks) until nothing of this region is in memory, then runs the next step
        void afterUnload(Runnable next) {
            afterUnload(0, next);
        }

        private void afterUnload(int waited, Runnable next) {
            context.waitAndRun(20, () -> {
                boolean loaded = false;
                for (int z = 0; z < 32 && !loaded; z++) {
                    for (int x = 0; x < 32 && !loaded; x++) loaded = world.getChunkManager().isChunkLoaded(rx * 32 + x, RZ * 32 + z);
                }
                // a chunk stops counting as loaded before its unload save is written (that waits for its earlier save),
                // so the region is only unloaded once every chunk the test generated can be read back from disk
                for (int i = 0; i < generated.size() && !loaded; i++) loaded = read(generated.get(i)) == null;
                if (!loaded) next.run();
                else if (waited > 2400) context.assertTrue(false, "test region never unloaded");
                else afterUnload(waited + 20, next);
            });
        }
    }

    private interface DiskStep {
        void run() throws IOException;
    }

    private static void quietly(DiskStep step) {
        try {
            step.run();
        } catch (IOException ignored) {
            // the test's own assertions report what didn't happen
        }
    }

    // the chunk without what packing strips (light, heightmaps, the lit flag) and the two clocks a reload moves on
    // (LastUpdate, InhabitedTime): everything else must be unchanged
    private static NbtCompound withoutStripped(NbtCompound chunk) {
        NbtCompound out = chunk.copy();
        out.remove("LastUpdate");
        out.remove("InhabitedTime");
        out.remove("Heightmaps");
        out.remove("isLightOn");
        NbtList sections = out.getListOrEmpty("sections");
        for (int i = 0; i < sections.size(); i++) {
            NbtElement e = sections.get(i);
            if (e instanceof NbtCompound section) {
                section.remove("BlockLight");
                section.remove("SkyLight");
            }
        }
        return out;
    }
}
