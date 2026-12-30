package net.sevenstars.middleearth.features.smithing.gui.forge;

import com.google.common.collect.Lists;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ButtonTextures;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.TexturedButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeOutput;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ForgeAlloyingScreen extends HandledScreen<ForgeAlloyingScreenHandler> {
    private static final Identifier TEXTURE = MiddleEarth.idFilePath( "textures", "gui", "forge.png");

    private static final Identifier EXTRACT_BUTTON = MiddleEarth.id("extract");
    private static final Identifier EXTRACT_BUTTON_DISABLED = MiddleEarth.id("extract_disabled");
    private static final Identifier EXTRACT_BUTTON_FOCUSED = MiddleEarth.id("extract_focused");
    private static final ButtonTextures EXTRACT_BUTTON_TEXTURES = new ButtonTextures(EXTRACT_BUTTON, EXTRACT_BUTTON_DISABLED, EXTRACT_BUTTON_FOCUSED);

    private static final Identifier LEFT_CYCLE_EXTRACT_BUTTON = MiddleEarth.id("left_cycle_arrow");
    private static final Identifier LEFT_CYCLE_EXTRACT_BUTTON_FOCUSED = MiddleEarth.id("left_cycle_arrow_focused");
    private static final ButtonTextures LEFT_CYCLE_EXTRACT_BUTTON_TEXTURES = new ButtonTextures(LEFT_CYCLE_EXTRACT_BUTTON, LEFT_CYCLE_EXTRACT_BUTTON_FOCUSED);

    private static final Identifier RIGHT_CYCLE_EXTRACT_BUTTON = MiddleEarth.id("right_cycle_arrow");
    private static final Identifier RIGHT_CYCLE_EXTRACT_BUTTON_FOCUSED = MiddleEarth.id("right_cycle_arrow_focused");
    private static final ButtonTextures RIGHT_CYCLE_EXTRACT_BUTTON_TEXTURES = new ButtonTextures(RIGHT_CYCLE_EXTRACT_BUTTON, RIGHT_CYCLE_EXTRACT_BUTTON_FOCUSED);

    private static final Identifier ALLOYING_SWITCH_BUTTON = MiddleEarth.id("alloying_mode");
    private static final Identifier ALLOYING_SWITCH_BUTTON_FOCUSED = MiddleEarth.id("alloying_mode_highlighted");
    private static final ButtonTextures ALLOYING_SWITCH_BUTTON_TEXTURES = new ButtonTextures(ALLOYING_SWITCH_BUTTON, ALLOYING_SWITCH_BUTTON_FOCUSED);
    private static final Identifier HEATING_SWITCH_BUTTON = MiddleEarth.id("heating_mode");
    private static final Identifier HEATING_SWITCH_BUTTON_FOCUSED = MiddleEarth.id("heating_mode_highlighted");
    private static final ButtonTextures HEATING_SWITCH_BUTTON_TEXTURES = new ButtonTextures(HEATING_SWITCH_BUTTON, HEATING_SWITCH_BUTTON_FOCUSED);

    private static final int PROGRESS_ARROW_SIZE = 27;
    private static final int COOKING_FIRE_SIZE = 14;
    public static final int LIQUID_HEIGHT = 26;

    private static final int EXTRACT_BUTTON_ITEM_X = 136;
    private static final int EXTRACT_BUTTON_ITEM_Y = 18;
    private static final int EXTRACT_BUTTON_ITEM_U = 235;

    private static final int TEXTURE_SIZE = 256;

    public TexturedButtonWidget extractButton;
    public TexturedButtonWidget leftExtractCycleButton;
    public TexturedButtonWidget rightExtractCycleButton;

    public TexturedButtonWidget modeSwitchToAlloyButton;
    public TexturedButtonWidget modeSwitchToHeatingButton;

    @Nullable
    private ForgeOutput output;
    private boolean heatingMode = true;

    public ForgeAlloyingScreen(ForgeAlloyingScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        titleX = (backgroundWidth - textRenderer.getWidth(title)) / 2;
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        this.heatingMode = handler.heatingMode();

        this.leftExtractCycleButton = new TexturedButtonWidget(x + 121, y + 24, 7 ,11, LEFT_CYCLE_EXTRACT_BUTTON_TEXTURES, (button) -> {
            if(output == ForgeOutput.NUGGET){
                output = handler.getMaxOutput();
            } else if(output != null){
                output = ForgeOutput.byId(output.getId() - 1);
            }
            setExtractButtonTooltip();
        }, Text.translatable("screen." + MiddleEarth.MOD_ID + ".button.previous_cast"));
        this.leftExtractCycleButton.visible = false;

        this.rightExtractCycleButton = new TexturedButtonWidget(x + 162, y + 24, 7,11, RIGHT_CYCLE_EXTRACT_BUTTON_TEXTURES, (button -> {
            if(output == null || output == handler.getMaxOutput()){
                output = ForgeOutput.NUGGET;
            } else {
                output = ForgeOutput.byId(output.getId() + 1);
            }
            setExtractButtonTooltip();
        }), Text.translatable("screen." + MiddleEarth.MOD_ID + ".button.next_cast"));
        this.rightExtractCycleButton.visible = false;

        this.extractButton = new TexturedButtonWidget(x + 131, y + 12, 28 ,36, EXTRACT_BUTTON_TEXTURES, (button)-> {
            if (output != null) clickButton(output.getId());
            }, Text.translatable("screen." + MiddleEarth.MOD_ID + ".button.extract_metal")
        );

        if(output == null && handler.getMaxOutput() != null) {
            this.extractButton.setTooltip(Tooltip.of(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".forge_output_mode_await")));
        } else {
            setExtractButtonTooltip();
        }

        this.modeSwitchToAlloyButton = new TexturedButtonWidget(x + 23, y + 68, 10 ,10, HEATING_SWITCH_BUTTON_TEXTURES, (button)-> {
            clickButton(ForgeAlloyingScreenHandler.SWITCH_MODE_BUTTON);
            this.modeSwitchToAlloyButton.visible = false;
            this.modeSwitchToAlloyButton.active = false;
            this.modeSwitchToHeatingButton.visible = true;
            this.modeSwitchToHeatingButton.active = true;
        }, Text.translatable("screen." + MiddleEarth.MOD_ID + ".button.switch_mode"));
        this.modeSwitchToHeatingButton = new TexturedButtonWidget(x + 23, y + 60, 10 ,10, ALLOYING_SWITCH_BUTTON_TEXTURES, (button)-> {
            clickButton(ForgeAlloyingScreenHandler.SWITCH_MODE_BUTTON);
            this.modeSwitchToHeatingButton.visible = false;
            this.modeSwitchToHeatingButton.active = false;
            this.modeSwitchToAlloyButton.visible = true;
            this.modeSwitchToAlloyButton.active = true;
        }, Text.translatable("screen." + MiddleEarth.MOD_ID + ".button.switch_mode"));

        this.modeSwitchToHeatingButton.setTooltip(Tooltip.of(Text.translatable("tooltip." + MiddleEarth.MOD_ID +".forge_mode_switch_heating")));
        this.modeSwitchToAlloyButton.setTooltip(Tooltip.of(Text.translatable("tooltip." + MiddleEarth.MOD_ID +".forge_mode_switch_alloying")));

        addDrawableChild(leftExtractCycleButton);
        addDrawableChild(extractButton);
        addDrawableChild(rightExtractCycleButton);

        addDrawableChild(modeSwitchToHeatingButton);
        addDrawableChild(modeSwitchToAlloyButton);
    }

    private void clickButton(int id) {
        this.client.interactionManager.clickButton(handler.syncId, id);
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        heatingMode = handler.heatingMode();
        updateSwitchState();

        this.extractButton.visible = true;

        ForgeOutput maxOutput = handler.getMaxOutput();
        if(maxOutput == null || output != null && output.compareTo(maxOutput) > 0) output = maxOutput;

        extractButton.active = output != null;

        boolean canCycle = maxOutput != null && maxOutput != ForgeOutput.NUGGET;
        this.leftExtractCycleButton.visible = canCycle;
        this.rightExtractCycleButton.visible = canCycle;

        if(output == null && handler.getMaxOutput() != null) {
            this.extractButton.setTooltip(Tooltip.of(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".forge_output_mode_await")));
        } else {
            setExtractButtonTooltip();
        }
    }

    protected void setExtractButtonTooltip() {
        int id = switch (output) {
            case null -> 0;
            // Costs the same as a rod
            case ARMOR_PLATE -> ForgeOutput.ROD.getId();
            default -> output.getId();
        };
        this.extractButton.setTooltip(Tooltip.of(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".forge_output_mode" + id)));
    }

    protected void updateSwitchState() {
        if(!handler.heatingMode()) {
            this.modeSwitchToHeatingButton.visible = false;
            this.modeSwitchToHeatingButton.active = false;
            this.modeSwitchToAlloyButton.visible = true;
            this.modeSwitchToAlloyButton.active = true;
        } else {
            this.modeSwitchToHeatingButton.visible = true;
            this.modeSwitchToHeatingButton.active = true;
            this.modeSwitchToAlloyButton.visible = false;
            this.modeSwitchToAlloyButton.active = false;
        }
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;

        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, this.x, this.y, 0, 0, this.backgroundWidth, this.backgroundHeight + 6, TEXTURE_SIZE, TEXTURE_SIZE);

        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, this.x + 26, this.y + 61, 209, 116, 4, 16, TEXTURE_SIZE, TEXTURE_SIZE);

        renderProgressArrow(context, x, y);
        renderLiquidStorage(context, x, y);
    }

    private void renderProgressArrow(DrawContext context, int x, int y) {
        if(heatingMode) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 36, y + 45, 202, 0, COOKING_FIRE_SIZE, COOKING_FIRE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE);
            if(handler.isCooking()) {
                int cookingTime = (int) (handler.getScaledCooking() * COOKING_FIRE_SIZE);
                context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 36, y + COOKING_FIRE_SIZE + 46 - cookingTime, 202, 15 + COOKING_FIRE_SIZE - cookingTime, COOKING_FIRE_SIZE, cookingTime, TEXTURE_SIZE, TEXTURE_SIZE);
            }
        } else {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 33, y + 45, 218, 0, 20, 13, TEXTURE_SIZE, TEXTURE_SIZE);
            if(handler.isCooking()) {
                int cookingTime = (int) (handler.getScaledCooking() * 15);
                context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 33, y + 59 - cookingTime, 218, 15 + 14 - cookingTime, 20, cookingTime, TEXTURE_SIZE, TEXTURE_SIZE);
            }
        }

        if(handler.isCrafting()) {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 90, y + 16, 212, 83, 7, (int) (handler.getScaledProgress() * PROGRESS_ARROW_SIZE), TEXTURE_SIZE, TEXTURE_SIZE);
        }
    }

    private void renderLiquidStorage(DrawContext context, int x, int y) {
        int storedLiquid = (int) (handler.getScaledStoredLiquid() * LIQUID_HEIGHT);
        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 73, y + 77 - storedLiquid, 211, 76 - storedLiquid, 20, storedLiquid, TEXTURE_SIZE ,TEXTURE_SIZE);
    }

    private void renderLiquidStorageTooltip(DrawContext context, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;

        if (mouseX >= x + 73 && mouseX <= x + 93 && mouseY >= y + 52 && mouseY <= y + 77){
            MetalTypes metal = MetalTypes.getValue(handler.getCurrentMetal());
            if(metal != MetalTypes.EMPTY){
                context.drawOrderedTooltip(this.client.textRenderer, Lists.transform(
                        List.of(Text.translatable("tooltip." + MiddleEarth.MOD_ID +".liquid_" + metal.asString().toLowerCase()).withColor(metal.getColor()),
                                Text.literal(handler.getStoredLiquid() / 144  + " ").append(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".ingots_number")),
                                Text.literal(handler.getStoredLiquid() % 144 / 16  + " ").append(Text.translatable("tooltip." + MiddleEarth.MOD_ID + ".nuggets_number"))
                        ), Text::asOrderedText), mouseX, mouseY);
            }
        }
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(this.textRenderer, this.title, this.titleX, this.titleY, -12566464, false);
        context.drawText(this.textRenderer, this.playerInventoryTitle, this.playerInventoryTitleX, this.playerInventoryTitleY + 7, -12566464, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        drawMouseoverTooltip(context, mouseX, mouseY);
        renderLiquidStorageTooltip(context, mouseX, mouseY);

        int v = switch (output) {
            case NUGGET -> 111;
            case INGOT -> 32;
            case ROD -> 85;
            case ARMOR_PLATE -> 137;
            case LARGE_ROD -> 59;
            case null -> -1;
        };
        if(v >= 0) context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x + EXTRACT_BUTTON_ITEM_X, y + EXTRACT_BUTTON_ITEM_Y,
                EXTRACT_BUTTON_ITEM_U, v,18, 24, TEXTURE_SIZE ,TEXTURE_SIZE);
        else {
            int u = 0;
            if (handler.getMaxOutput() != null) {
                u = 16;
            }
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x + EXTRACT_BUTTON_ITEM_X + 2, y + EXTRACT_BUTTON_ITEM_Y + 4,
                    204 + u, 30,14, 16, TEXTURE_SIZE ,TEXTURE_SIZE);
            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 102, y + 57,
                    178, 21,22, 15, TEXTURE_SIZE ,TEXTURE_SIZE);
        }
    }
}
