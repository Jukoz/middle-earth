package net.sevenstars.middleearth.mixin.perf;

import net.fabricmc.loader.api.FabricLoader;
import net.sevenstars.middleearth.client.light.LightMods;
import net.sevenstars.middleearth.client.settings.OptionsFile;
import net.sevenstars.middleearth.compat.ModCompat;
import net.sevenstars.middleearth.perf.PerfSettings;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/**
 * Decides which performance mixins apply. Server switches come from PerfSettings (performance.properties or
 * -Dmiddleearth.<key>), client engine switches from options.txt. Work another installed mod already does stands down
 * (see ModCompat): the memory savings beside FerriteCore, the chunk-system work beside Moonrise and C2ME, the client
 * render work beside Sodium. Visual and gameplay mixins don't depend on the perf switch; they have their own levers.
 */
public class PerfMixinPlugin implements IMixinConfigPlugin {
    private boolean perf;
    private boolean memory;
    private boolean chunkSystem;

    @Override
    public void onLoad(String mixinPackage) {
        perf = PerfSettings.flag("perf", true);
        memory = perf && !ModCompat.FERRITECORE;
        chunkSystem = perf && !ModCompat.CHUNK_SYSTEM_REPLACED;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    private static boolean modLoaded(String id) {
        return FabricLoader.getInstance().isModLoaded(id);
    }

    private static boolean engine(String property, String name) {
        Path gameDir = FabricLoader.getInstance().getGameDir();
        return OptionsFile.engineSwitch(gameDir, property, name);
    }

    private static boolean is(String mixinClassName, String... names) {
        for (String n : names) if (mixinClassName.endsWith("." + n)) return true;
        return false;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        // the video settings themselves are always on
        if (mixinClassName.contains(".settings.")) return true;
        // accessors and added fields are inert, and code outside the gated mixins casts to them
        if (is(mixinClassName, "WorldRendererChunksAccessor", "BuiltChunkStorageInvoker", "ShadowChunkStorageAccessor",
                "PalettedContainerDataAccessor", "BiomeAccessAccessor", "StateFlagsMixin", "BrickSamplerUnitsMixin", "EntityRendererInvoker"))
            return true;
        // the memory savings FerriteCore makes in its own way
        if (is(mixinClassName, "StateMixin", "PalettedContainerMixin", "ShapeCacheMixin", "AbstractBlockStateMixin",
                "BlockShapeFunctionMixin", "PaletteStateCodecMixin", "WrapperSectionsMixin"))
            return memory;
        // our entity culling stands down beside Entity Culling, and beside Sodium, which culls against its own graph
        if (is(mixinClassName, "EntityCullingMixin")) return !ModCompat.SODIUM && !ModCompat.ENTITY_CULLING;
        // the edge band is drawn by our terrain shader, which Sodium never runs, and would leave a hole beside another far view
        if (is(mixinClassName, "ChunkEdgeFadeMixin")) return !ModCompat.SODIUM && !ModCompat.DISTANT_LOD;
        // faster client section building; the pools stand down under Sodium, which builds sections itself
        boolean fastChunkRender = Boolean.parseBoolean(System.getProperty("middleearth.fastChunkRender", "true"));
        if (is(mixinClassName, "SectionBuildPoolMixin", "SectionGraphPoolMixin")) return fastChunkRender && !ModCompat.SODIUM;
        if (is(mixinClassName, "ChunkUpdateDrainMixin", "BuildBufferPoolMixin")) return fastChunkRender;
        // client chunk-render work; stands down under Sodium, which replaces these vanilla paths
        if (is(mixinClassName, "TintBiomeCacheMixin", "SectionSnapshotMixin", "FaceCullCacheMixin",
                "SectionWrapSkipMixin", "SectionDrawListMixin"))
            return engine("meshCache", "mesh") && !ModCompat.SODIUM;
        // pooled section GPU buffers
        if (is(mixinClassName, "SectionBufferPoolMixin", "SectionBuffersReleaseMixin", "SectionBufferPoolClearMixin"))
            return engine("bufferPool", "pool") && !ModCompat.SODIUM;
        // section arenas and paced mesh uploads
        if (is(mixinClassName, "ArenaBufferMixin", "UploadPacingMixin", "BudgetViewDistanceMixin", "BudgetStorageMixin",
                "BudgetGraphMixin", "GlGpuBufferAccessor", "RenderPassVertexBuffersAccessor"))
            return engine("sectionArena", "arena") && engine("bufferPool", "pool") && !ModCompat.SODIUM;
        // batched terrain draws (region-relative meshes); the holders are inert fields the shadow pass reads either way
        if (is(mixinClassName, "MeshGroupsBuiltBufferMixin", "MeshGroupsBuffersMixin", "CompactBufferSizeMixin")) return true;
        if (is(mixinClassName, "RenderPassPipelineAccessor", "SectionMultiDrawMixin", "SectionRegionMeshMixin",
                "SectionUploadGroupsMixin", "SectionBatchListMixin", "SectionBatchRenderMixin"))
            return engine("sectionMultiDraw", "multidraw") && engine("sectionArena", "arena") && engine("bufferPool", "pool")
                    && !ModCompat.SODIUM && !ModCompat.TERRAIN_DRAWS_REPLACED;
        // Hi-Z occlusion culling; Sodium culls with its own graph, and the switch itself is read every frame
        if (is(mixinClassName, "HiZFrameMixin", "HiZSectionMixin", "HiZBlockEntityMixin")) return !ModCompat.SODIUM;
        // section rebuilds: copies let go once built, a limited nearest-first queue, and builds that fail hand back their buffers;
        // Sodium replaces this pipeline
        if (is(mixinClassName, "RebuildTaskAccessor", "RebuildSchedulerAccessor", "RebuildRegionAccessor", "RebuildSeenMixin",
                "RebuildTaskReleaseMixin", "RebuildQueueMixin", "RebuildDispatchMixin"))
            return !ModCompat.SODIUM;
        if (is(mixinClassName, "LeafDepthFaceMixin", "LeafDepthSectionMixin", "LeafDepthUpdateMixin")) return !"false".equals(System.getProperty("middleearth.leafDepth")) && !ModCompat.SODIUM;
        // fast meshing of plain blocks inside Indigo; Sodium meshes sections itself
        if (is(mixinClassName, "FastMesherContextMixin", "FastMesherSimpleModelMixin", "FastMesherWeightedModelMixin"))
            return engine("fastMesher", "mesher") && modLoaded("fabric-renderer-indigo") && !ModCompat.SODIUM;
        // chunk tickets, loading, saving and IO; Moonrise and C2ME replace these paths, so all of it stands down together
        if (is(mixinClassName, "ChunkLevelManagerMixin", "ChunkPosDistanceLevelPropagatorMixin",
                "DistanceFromNearestPlayerTrackerMixin", "NearbyChunkTicketUpdaterMixin", "ServerChunkLoadingManagerMixin",
                "ChunkLoaderMixin", "RegionStorageWriteMixin", "SaveHandoffMixin", "DeathPreloadMixin"))
            return chunkSystem;
        if (is(mixinClassName, "ServerChunkLoadingManagerAccessor", "ChunkTaskSchedulerAccessor", "BoundedRegionArrayAccessor",
                "RegionFileAccessor", "VersionedChunkStorageAccessor"))
            return perf;
        // parallel world generation stands down for mods that thread chunk generation themselves; the template cache
        // fix stays on whenever generation might be threaded
        if (is(mixinClassName, "ParallelGenerationMixin"))
            return perf && PerfSettings.flag("parallelGen", true) && !modLoaded("c2me") && !ModCompat.CHUNK_SYSTEM_REPLACED;
        if (is(mixinClassName, "TemplateBlockCacheMixin")) return true;
        if (is(mixinClassName, "ChunkReadOffThreadMixin")) return chunkSystem && PerfSettings.flag("readOffThread", true);
        // server tick-time work; each also has its own switch inside. Moonrise and C2ME rewrite random ticks, spawn
        // chunks and entity collisions as well
        boolean tickPerf = perf && PerfSettings.flag("tickPerf", true);
        if (is(mixinClassName, "ChunkSectionTickablesMixin", "RandomTickMapMixin", "SpawnChunkPlayerGridMixin",
                "CollidableTrackingMixin", "EntityCollisionSkipMixin"))
            return tickPerf && !ModCompat.CHUNK_SYSTEM_REPLACED;
        if (is(mixinClassName, "EntityTrackerRangeMixin", "ActivationRangeMixin", "WaypointUpdateMixin", "IceSnowSkipMixin"))
            return tickPerf;
        if (is(mixinClassName, "GenLeafTickMixin", "LeafDecayRecheckMixin")) return !Boolean.getBoolean("middleearth.genLeafTicks");
        // block entities and doors at the edge of fresh terrain don't wait for unfinished chunks
        if (is(mixinClassName, "BlockEntityNeighboursReadyMixin", "DoorFrontierMixin"))
            return perf && PerfSettings.flag("frontierWait", true);
        // crowd network and advancement savings
        if (is(mixinClassName, "EntityPushVelocityMixin", "NpcTrackerEntryMixin", "PositionalWaypointTrackerMixin",
                "WaypointThrottleMixin", "ScreenHandlerWearMixin", "ServerPlayerSlotListenerMixin"))
            return perf && PerfSettings.flag("netPerf", true);
        if (is(mixinClassName, "LightPathReloadMixin")) return true;
        // light work stands down for mods that replace the light engine or the chunk system around it
        boolean vanillaLight = LightMods.noneReplaceEngine() && !ModCompat.CHUNK_SYSTEM_REPLACED;
        if (is(mixinClassName, "ClientLightThreadMixin"))
            return perf && Boolean.parseBoolean(System.getProperty("middleearth.asyncClientLight", "true")) && vanillaLight;
        if (is(mixinClassName, "ChunkToNibbleArrayMapMixin", "LightDataCopyMixin"))
            return perf && vanillaLight && PerfSettings.flag("lightSnapshot", true);
        if (is(mixinClassName, "ChunkNibbleArrayMixin", "SkyLightStorageMixin"))
            return perf && vanillaLight && engine("lightShare", "light");
        // features with their own levers (clouds, night sky, far view, rain, thunder, entity detail, shadows) and the
        // rule that keeps snow off dry heights
        if (is(mixinClassName, "LodFogMixin", "MeCloudsMixin", "LightningThunderMixin", "NightSkyStarsMixin",
                "WorldRenderMatricesMixin", "RainScatterMixin", "EntityLodHolderMixin", "EntityRenderStateLodMixin",
                "EntityLodTierMixin", "ArmorLodMixin", "NpcArmorDistanceMixin", "NpcOutfitStateMixin", "NpcSpriteMixin",
                "ShadowSectionChangeMixin", "NoSnowWithoutPrecipitationMixin"))
            return true;
        return perf;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
