package net.sevenstars.middleearth.client.renderer.handheld;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.item.model.special.SpecialModelRenderer;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.model.hand.shields.ShieldEntityModel;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public enum ShieldType {
    HEATER("heater_shield", ShieldEntityModel::getHeaterTexturedModelData),
    KITE("kite_shield", ShieldEntityModel::getKiteTexturedModelData),
    ROUND("round_shield", ShieldEntityModel::getRoundTexturedModelData);

    private final String name;
    private final EntityModelLayer layer;
    private final Supplier<TexturedModelData> modelData;
    private final MapCodec<Unbaked> codec = MapCodec.unit(new Unbaked(this));

    ShieldType(String name, Supplier<TexturedModelData> modelData) {
        this.name = name;
        this.layer = new EntityModelLayer(MiddleEarth.id(name), "main");
        this.modelData = modelData;
    }

    public Identifier getId() {
        return MiddleEarth.id(this.name);
    }

    public EntityModelLayer getLayer() {
        return this.layer;
    }

    public TexturedModelData getTexturedModelData() {
        return this.modelData.get();
    }

    public MapCodec<Unbaked> getCodec() {
        return this.codec;
    }

    private PatternedModelRenderer.Sprites createSprites() {
        Map<Identifier, SpriteIdentifier> patterns = new HashMap<>();
        return new PatternedModelRenderer.Sprites(
                sprite(MiddleEarth.id("entity/" + this.name + "_base_nopattern")),
                sprite(MiddleEarth.id("entity/" + this.name + "_base")),
                sprite(MiddleEarth.idVanilla("entity", this.name, "base")),
                pattern -> patterns.computeIfAbsent(pattern.value().assetId(), id -> sprite(id.withPrefixedPath("entity/" + this.name + "/"))));
    }

    private static SpriteIdentifier sprite(Identifier texture) {
        return new SpriteIdentifier(TexturedRenderLayers.SHIELD_PATTERNS_ATLAS_TEXTURE, texture);
    }

    public record Unbaked(ShieldType type) implements SpecialModelRenderer.Unbaked {
        @Override
        public MapCodec<Unbaked> getCodec() {
            return this.type.codec;
        }

        @Override
        public SpecialModelRenderer<?> bake(SpecialModelRenderer.BakeContext context) {
            ShieldEntityModel model = new ShieldEntityModel(context.entityModelSet().getModelPart(this.type.layer));
            return new PatternedModelRenderer(context.spriteHolder(), model, model.getHandle(), model.getPlate(), this.type.createSprites());
        }
    }
}
