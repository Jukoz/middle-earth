package net.sevenstars.middleearth.wheel;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.util.Identifier;

/**
 * A reference from wheel data to a Java hook (action, condition or option source): either just the hook's id, or an
 * object with a "type" id and any further fields, which reach the hook as its arguments.
 */
public record WheelCall(Identifier type, JsonObject args) {
    public static final Codec<WheelCall> CODEC = Codec.PASSTHROUGH.comapFlatMap(WheelCall::decode,
        call -> new Dynamic<>(JsonOps.INSTANCE, call.encode()));

    public static WheelCall of(Identifier type) {
        return new WheelCall(type, new JsonObject());
    }

    private static DataResult<WheelCall> decode(Dynamic<?> dynamic) {
        JsonElement json = dynamic.convert(JsonOps.INSTANCE).getValue();
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            return parseId(json.getAsString()).map(WheelCall::of);
        }
        if (!json.isJsonObject() || !json.getAsJsonObject().has("type")) {
            return DataResult.error(() -> "A wheel call needs an id or an object with \"type\": " + json);
        }
        JsonObject args = json.getAsJsonObject().deepCopy();
        String type = args.remove("type").getAsString();
        return parseId(type).map(id -> new WheelCall(id, args));
    }

    private static DataResult<Identifier> parseId(String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed == null ? DataResult.error(() -> "Bad wheel hook id: " + id) : DataResult.success(parsed);
    }

    private JsonElement encode() {
        if (args.isEmpty()) {
            return new JsonPrimitive(type.toString());
        }
        JsonObject json = args.deepCopy();
        json.addProperty("type", type.toString());
        return json;
    }
}
