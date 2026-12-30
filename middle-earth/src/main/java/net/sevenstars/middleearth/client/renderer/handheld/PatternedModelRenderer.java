package net.sevenstars.middleearth.client.renderer.handheld;

import net.minecraft.block.entity.BannerPattern;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.texture.MissingSprite;
import net.minecraft.client.texture.SpriteHolder;
import net.minecraft.client.render.item.model.special.SpecialModelRenderer;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.ComponentMap;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BannerPatternsComponent;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3fc;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

// An item with a part that takes a base colour and banner patterns, and a part that does not
public class PatternedModelRenderer implements SpecialModelRenderer<ComponentMap> {

    private final SpriteHolder spriteHolder;
    private final Model<?> model;
    private final ModelPart plainPart;
    private final ModelPart canvas;
    private final Sprites sprites;

    public PatternedModelRenderer(SpriteHolder spriteHolder, Model<?> model, ModelPart plainPart, ModelPart canvas, Sprites sprites) {
        this.spriteHolder = spriteHolder;
        this.model = model;
        this.plainPart = plainPart;
        this.canvas = canvas;
        this.sprites = sprites;
    }

    // plain is used when the item has no colour or patterns, base when it does. canvasBase is what the base colour tints
    public record Sprites(SpriteIdentifier plain, SpriteIdentifier base, SpriteIdentifier canvasBase, Function<RegistryEntry<BannerPattern>, SpriteIdentifier> patterns) {}

    @Override
    public void render(@Nullable ComponentMap data, ItemDisplayContext displayContext, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int overlay, boolean glint, int outlineColor) {
        BannerPatternsComponent bannerPatternsComponent = data != null ? data.getOrDefault(DataComponentTypes.BANNER_PATTERNS, BannerPatternsComponent.DEFAULT) : BannerPatternsComponent.DEFAULT;
        DyeColor dyeColor = data != null ? data.get(DataComponentTypes.BASE_COLOR) : null;
        boolean patterned = !bannerPatternsComponent.layers().isEmpty() || dyeColor != null;
        matrices.push();
        matrices.scale(1.0F, -1.0F, -1.0F);
        SpriteIdentifier spriteIdentifier = patterned ? this.sprites.base() : this.sprites.plain();
        queue.submitModelPart(this.plainPart, matrices, this.model.getLayer(spriteIdentifier.getAtlasId()), light, overlay, this.spriteHolder.getSprite(spriteIdentifier), false, false, -1, null, outlineColor);
        if (patterned) {
            renderCanvas(matrices, queue, light, overlay, spriteIdentifier, (DyeColor)Objects.requireNonNullElse(dyeColor, DyeColor.WHITE), bannerPatternsComponent, glint, outlineColor);
        } else {
            queue.submitModelPart(this.canvas, matrices, this.model.getLayer(spriteIdentifier.getAtlasId()), light, overlay, this.spriteHolder.getSprite(spriteIdentifier), false, glint, -1, null, outlineColor);
        }

        matrices.pop();
    }

    @Override
    public void collectVertices(Consumer<Vector3fc> consumer) {
        MatrixStack matrixStack = new MatrixStack();
        matrixStack.scale(1.0F, -1.0F, -1.0F);
        this.model.getRootPart().collectVertices(matrixStack, consumer);
    }

    private void renderCanvas(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int overlay, SpriteIdentifier baseSprite, DyeColor color, BannerPatternsComponent patterns, boolean glint, int outlineColor) {
        queue.submitModelPart(this.canvas, matrices, baseSprite.getRenderLayer(RenderLayers::entitySolid), light, overlay, this.spriteHolder.getSprite(baseSprite), false, glint, -1, null, outlineColor);
        renderLayer(matrices, queue, light, overlay, this.sprites.canvasBase(), color);
        for(int i = 0; i < 16 && i < patterns.layers().size(); ++i) {
            BannerPatternsComponent.Layer layer = patterns.layers().get(i);
            SpriteIdentifier patternSprite = this.sprites.patterns().apply(layer.pattern());
            // Vanilla's flow and guster, six of ours and patterns from other mods have no texture for these shields
            if (!this.spriteHolder.getSprite(patternSprite).getContents().getId().equals(MissingSprite.getMissingSpriteId())) {
                renderLayer(matrices, queue, light, overlay, patternSprite, layer.color());
            }
        }
    }

    private void renderLayer(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int overlay, SpriteIdentifier textureId, DyeColor color) {
        int i = color.getEntityColor();
        // Render layers in one batch draw in no fixed order, so the colours go in a later batch than the base
        queue.getBatchingQueue(1).submitModelPart(this.canvas, matrices, textureId.getRenderLayer(RenderLayers::entityNoOutline), light, overlay, this.spriteHolder.getSprite(textureId), i, null);
    }

    @Nullable
    @Override
    public ComponentMap getData(ItemStack stack) {
        return stack.getImmutableComponents();
    }
}
