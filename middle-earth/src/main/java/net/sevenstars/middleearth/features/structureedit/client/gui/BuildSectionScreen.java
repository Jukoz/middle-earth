package net.sevenstars.middleearth.features.structureedit.client.gui;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.DirectionalLayoutWidget;
import net.minecraft.client.gui.widget.LayoutWidgets;
import net.minecraft.client.gui.widget.Positioner;
import net.minecraft.client.gui.widget.SimplePositioningWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.TextWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Colors;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.net.PacketBuilderEdit;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

// Opens after two corners are clicked, to resize what they started in or name a new section. On a section's structure block, rename or remove
public class BuildSectionScreen extends Screen {
    private static final int WIDTH = 270;
    private static final int FIELD_HEIGHT = 18;
    private static final int BUTTON_WIDTH = 84;
    private static final int GAP = 6;

    private final DirectionalLayoutWidget layout = DirectionalLayoutWidget.vertical().spacing(GAP);
    private final BlockPos near;
    private final BlockBox box;
    // The section or piece the box started in, or the section being renamed
    private final @Nullable Identifier current;
    private final boolean renaming;
    // What to ask for with a name. Without one it resizes or removes the current one
    private final Function<String, PacketBuilderEdit.Edit> edit;
    private TextFieldWidget name;
    private TextWidget status;
    private ButtonWidget confirm;

    public BuildSectionScreen(BlockPos anchor, BlockPos first, BlockPos second, @Nullable Identifier current) {
        this("title", anchor, BlockBox.create(first, second), current, false, name -> new PacketBuilderEdit.Bounds(anchor, first, second, name));
    }

    public BuildSectionScreen(BuildSections.Section section) {
        this("title_edit", section.block(), section.box(), section.template(), true, name -> new PacketBuilderEdit.EditSection(section.block(), name));
    }

    private BuildSectionScreen(String title, BlockPos near, BlockBox box, @Nullable Identifier current, boolean renaming, Function<String, PacketBuilderEdit.Edit> edit) {
        super(say(title));
        this.near = near;
        this.box = box;
        this.current = current;
        this.renaming = renaming;
        this.edit = edit;
    }

    private static MutableText say(String key, Object... args) {
        return StructureEditing.text("build_section." + key, args);
    }

    @Override
    protected void init() {
        layout.add(new TextWidget(title, textRenderer), Positioner::alignHorizontalCenter);
        layout.add(new TextWidget(say("size", box.getBlockCountX(), box.getBlockCountY(), box.getBlockCountZ()).withColor(Colors.LIGHT_GRAY), textRenderer), Positioner::alignHorizontalCenter);
        name = new TextFieldWidget(textRenderer, WIDTH, FIELD_HEIGHT, say("name"));
        name.setMaxLength(BuildSections.MAXIMUM_NAME_LENGTH);
        if(current != null)
            name.setText(BuildSections.shortName(current));
        name.setChangedListener(typed -> update());
        layout.add(LayoutWidgets.createLabeledWidget(textRenderer, name, say("name")));
        status = layout.add(new TextWidget(Text.empty(), textRenderer).setMaxWidth(WIDTH, TextWidget.TextOverflow.SCROLLING));
        DirectionalLayoutWidget buttons = layout.add(DirectionalLayoutWidget.horizontal().spacing(GAP), Positioner::alignRight);
        if(renaming)
            buttons.add(button(say("remove"), say("remove_tip"), ""));
        else if(current != null)
            buttons.add(button(say("resize"), say("resize_tip", BuildSections.shortName(current)), ""));
        buttons.add(ButtonWidget.builder(ScreenTexts.CANCEL, button -> close()).width(BUTTON_WIDTH).build());
        confirm = buttons.add(ButtonWidget.builder(say(renaming ? "rename" : "create"), button -> send(name.getText()))
                .tooltip(Tooltip.of(say(renaming ? "rename_tip" : "create_tip"))).width(BUTTON_WIDTH).build());
        layout.forEachChild(widget -> addDrawableChild(widget));
        update();
    }

    private ButtonWidget button(Text text, Text tip, String sent) {
        return ButtonWidget.builder(text, button -> send(sent)).tooltip(Tooltip.of(tip)).width(BUTTON_WIDTH).build();
    }

    // Moves the widgets there are, so a new window size keeps what was typed
    @Override
    protected void refreshWidgetPositions() {
        layout.refreshPositions();
        SimplePositioningWidget.setPos(layout, getNavigationFocus());
    }

    @Override
    protected void setInitialFocus() {
        setInitialFocus(name);
    }

    // A new section needs a valid name no other section uses, different from the one the box started in
    private void update() {
        Identifier id = BuildSections.named(name.getText());
        boolean empty = BuildSections.normalised(name.getText()).isEmpty();
        boolean same = id != null && id.equals(current);
        boolean taken = !same && id != null && BuildSections.near(client.world, near).stream().anyMatch(section -> section.template().equals(id));
        // Empty or still pre-filled isn't an error, they just haven't typed yet
        boolean wrong = !empty && id == null || taken;
        MutableText says;
        if(empty)
            says = say("say_empty");
        else if(id == null)
            says = say("bad_name");
        else if(same)
            says = say(renaming ? "say_unchanged" : "say_same", BuildSections.shortName(id));
        else
            says = say(taken ? "say_taken" : "say_saved_as", id);
        status.setMessage(says.withColor(wrong ? Colors.LIGHT_RED : Colors.LIGHT_GRAY));
        confirm.active = !empty && !wrong && !same;
        name.setEditableColor(wrong ? Colors.LIGHT_RED : Colors.WHITE);
        // The status has another width now
        refreshWidgetPositions();
    }

    private void send(String typed) {
        ClientPlayNetworking.send(new PacketBuilderEdit(edit.apply(typed)));
        close();
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if(input.isEnter() && getFocused() == name && confirm.active) {
            send(name.getText());
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        renderInGameBackground(context);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
