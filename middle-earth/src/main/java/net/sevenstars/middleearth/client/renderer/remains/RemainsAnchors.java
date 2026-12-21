package net.sevenstars.middleearth.client.renderer.remains;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.block.Block;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.registry.Registries;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.SynchronousResourceReloader;
import net.minecraft.util.Identifier;
import net.minecraft.util.JsonHelper;
import net.minecraft.util.math.RotationAxis;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Where gear sits on each skeleton pose, from resource packs: assets/&lt;namespace&gt;/remains_anchors/&lt;block path&gt;.json.
 * <pre>
 * { "poses": { "1": {
 *     "heads": [ { "at": [x, y, z], "rotation": [x, y, z], "scale": 1 } ],
 *     "chest": { "at": [...], "rotation": [...], "right_arm": [pitch, yaw, roll], "left_arm": [...], "right_leg": [...], "left_leg": [...] },
 *     "props": [ { "at": [...], "yaw": 0, "blade": "stuck|flat|leaning", "shield": "upright|flat", "scale": 0.8, "rotation": [...] } ] } } }
 * </pre>
 * Positions are in block pixels of the north-facing model. A head anchor is the bottom centre of its skull, a chest
 * anchor the top centre of the ribcage (the shoulders); "rotation" turns about Y, then X, then Z, in degrees, and
 * leaves the part upright with its front to -z. Limb angles are the biped model's own (degrees); a limb left out is
 * not drawn.
 */
@Environment(EnvType.CLIENT)
public final class RemainsAnchors {
    private static final String FOLDER = "remains_anchors";
    private static final Map<Block, Map<Integer, Pose>> POSES = new HashMap<>();

    private RemainsAnchors() {}

    public record Anchor(Vector3f at, Vector3f rotation, float scale) {
        public void apply(MatrixStack matrices) {
            matrices.translate(at.x / 16F, at.y / 16F, at.z / 16F);
            turn(matrices, rotation);
            matrices.scale(scale, scale, scale);
        }
    }

    public record Chest(Anchor anchor, float @Nullable [] rightArm, float @Nullable [] leftArm, float @Nullable [] rightLeg, float @Nullable [] leftLeg) {}

    public record Prop(Vector3f at, float yaw, String blade, String shield, float scale, Vector3f rotation) {}

    public record Pose(List<Anchor> heads, @Nullable Chest chest, List<Prop> props) {}

    public static @Nullable Pose get(Block block, int pose) {
        Map<Integer, Pose> poses = POSES.get(block);
        return poses == null ? null : poses.get(pose);
    }

    static void turn(MatrixStack matrices, Vector3f degrees) {
        if (degrees.y != 0) matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(degrees.y));
        if (degrees.x != 0) matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(degrees.x));
        if (degrees.z != 0) matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(degrees.z));
    }

    public static void register() {
        ResourceLoader.get(ResourceType.CLIENT_RESOURCES).registerReloader(MiddleEarth.id(FOLDER),
            (SynchronousResourceReloader) RemainsAnchors::load);
    }

    private static void load(ResourceManager manager) {
        POSES.clear();
        for (Map.Entry<Identifier, Resource> file : manager.findResources(FOLDER, id -> id.getPath().endsWith(".json")).entrySet()) {
            Identifier at = file.getKey();
            String path = at.getPath().substring(FOLDER.length() + 1, at.getPath().length() - ".json".length());
            Identifier blockId = Identifier.of(at.getNamespace(), path);
            if (!Registries.BLOCK.containsId(blockId)) {
                MiddleEarth.LOGGER.logError("Remains anchors " + at + " name no block");
                continue;
            }
            try (Reader reader = file.getValue().getReader()) {
                Map<Integer, Pose> poses = new HashMap<>();
                for (Map.Entry<String, JsonElement> pose : JsonHelper.getObject(JsonHelper.deserialize(reader), "poses").entrySet()) {
                    poses.put(Integer.parseInt(pose.getKey()), pose(pose.getValue().getAsJsonObject()));
                }
                POSES.put(Registries.BLOCK.get(blockId), poses);
            } catch (Exception e) {
                MiddleEarth.LOGGER.logError("Could not read remains anchors " + at, e);
            }
        }
    }

    private static Pose pose(JsonObject json) {
        List<Anchor> heads = new ArrayList<>();
        for (JsonElement head : JsonHelper.getArray(json, "heads", new JsonArray())) heads.add(anchor(head.getAsJsonObject(), 1F));
        Chest chest = null;
        if (json.has("chest")) {
            JsonObject c = JsonHelper.getObject(json, "chest");
            chest = new Chest(anchor(c, 1F), angles(c, "right_arm"), angles(c, "left_arm"), angles(c, "right_leg"), angles(c, "left_leg"));
        }
        List<Prop> props = new ArrayList<>();
        for (JsonElement element : JsonHelper.getArray(json, "props", new JsonArray())) {
            JsonObject p = element.getAsJsonObject();
            props.add(new Prop(vector(p, "at"), JsonHelper.getFloat(p, "yaw", 0F), JsonHelper.getString(p, "blade", "flat"),
                JsonHelper.getString(p, "shield", "flat"), JsonHelper.getFloat(p, "scale", 0.8F), vector(p, "rotation")));
        }
        return new Pose(heads, chest, props);
    }

    private static Anchor anchor(JsonObject json, float scale) {
        return new Anchor(vector(json, "at"), vector(json, "rotation"), JsonHelper.getFloat(json, "scale", scale));
    }

    private static Vector3f vector(JsonObject json, String key) {
        JsonArray array = JsonHelper.getArray(json, key, null);
        return array == null ? new Vector3f() : new Vector3f(array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat());
    }

    private static float @Nullable [] angles(JsonObject json, String key) {
        if (!json.has(key)) return null;
        Vector3f v = vector(json, key);
        return new float[] {v.x, v.y, v.z};
    }
}
