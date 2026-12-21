package net.sevenstars.middleearth.datageneration.content;

import net.minecraft.client.data.Model;
import net.minecraft.client.data.TextureKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.minecraft.util.Identifier;

import java.util.Optional;

public class ModelsME {
    public static final Model VERTICAL_SLAB;
    public static final Model VERTICAL_SLAB_INNER;
    public static final Model VERTICAL_SLAB_OUTER;
    public static final Model VERTICAL_COLUMN_SLAB;
    public static final Model VERTICAL_COLUMN_SLAB_INNER;
    public static final Model VERTICAL_COLUMN_SLAB_OUTER;

    public static final Model COLUMN_WALL_POST;
    public static final Model COLUMN_WALL_SIDE;
    public static final Model COLUMN_WALL_SIDE_TALL;
    public static final Model COLUMN_WALL_INVENTORY;

    public static final Model WOOD_STOOL;
    public static final Model WOOD_BENCH;
    public static final Model WOOD_TABLE;
    public static final Model WOOD_CHAIR;

    public static final Model STONE_STOOL;
    public static final Model STONE_TABLE;
    public static final Model STONE_CHAIR;

    public static final Model ROCKS_STAGE_0;
    public static final Model ROCKS_STAGE_1;
    public static final Model ROCKS_STAGE_2;
    public static final Model ROCKS_STAGE_3;

    public static final Model LARGE_DOOR_LEFT;
    public static final Model LARGE_DOOR_LEFT_OPEN;
    public static final Model LARGE_DOOR_RIGHT;
    public static final Model LARGE_DOOR_RIGHT_OPEN;

    public static final Model LARGE_THICK_DOOR_LEFT;
    public static final Model LARGE_THICK_DOOR_LEFT_OPEN;
    public static final Model LARGE_THICK_DOOR_RIGHT;
    public static final Model LARGE_THICK_DOOR_RIGHT_OPEN;

    public static final Model BRANCH_CORE;
    public static final Model BRANCH_ARM;
    public static final Model BRANCH_ARM_X;
    public static final Model BRANCH_ARM_Y;
    public static final Model BRANCH_ARM_FAR;
    public static final Model BRANCH_ARM_X_FAR;
    public static final Model BRANCH_ARM_Y_FAR;
    public static final Model BRANCH_INVENTORY;
    public static final Model BOUGH_CORE;
    public static final Model BOUGH_ARM;
    public static final Model BOUGH_ARM_X;
    public static final Model BOUGH_ARM_Y;
    public static final Model BOUGH_ARM_FAR;
    public static final Model BOUGH_ARM_X_FAR;
    public static final Model BOUGH_ARM_Y_FAR;
    public static final Model BOUGH_INVENTORY;

    public static final Model THICK_LADDER;

    public static final Model LARGE_PLANT;
    public static final Model TINTED_LARGE_PLANT;

    public static final Model CROP_VINE;

    public static final Model PATH_BLOCK;

    public static final Model SACK_BLOCK;
    public static final Model SACK_BLOCK_OPEN;

    private static Model block(String parent, TextureKey... requiredTextureKeys) {
        return new Model(Optional.of(Identifier.of(MiddleEarth.MOD_ID, "block/" + parent)), Optional.empty(), requiredTextureKeys);
    }

    private static Model block(String parent, String variant, TextureKey... requiredTextureKeys) {
        return new Model(Optional.of(Identifier.of(MiddleEarth.MOD_ID, "block/" + parent)), Optional.of(variant), requiredTextureKeys);
    }

    static {
        VERTICAL_SLAB = block("vertical_slab", TextureKey.ALL, TextureKey.PARTICLE);
        VERTICAL_SLAB_INNER = block("vertical_slab_inner", "_inner", TextureKey.ALL, TextureKey.PARTICLE);
        VERTICAL_SLAB_OUTER = block("vertical_slab_outer", "_outer", TextureKey.ALL, TextureKey.PARTICLE);
        VERTICAL_COLUMN_SLAB = block("vertical_column_slab", TextureKey.TOP, TextureKey.BOTTOM, TextureKey.SIDE, TextureKey.PARTICLE);
        VERTICAL_COLUMN_SLAB_INNER = block("vertical_column_slab_inner", "_inner", TextureKey.TOP, TextureKey.BOTTOM, TextureKey.SIDE, TextureKey.PARTICLE);
        VERTICAL_COLUMN_SLAB_OUTER = block("vertical_column_slab_outer", "_outer", TextureKey.TOP, TextureKey.BOTTOM, TextureKey.SIDE, TextureKey.PARTICLE);

        COLUMN_WALL_POST = block("template_column_wall_post", "_post", TextureKey.TOP, TextureKey.BOTTOM, TextureKey.WALL, TextureKey.PARTICLE);
        COLUMN_WALL_SIDE = block("template_column_wall_side", "_side", TextureKey.TOP, TextureKey.BOTTOM, TextureKey.WALL, TextureKey.PARTICLE);
        COLUMN_WALL_SIDE_TALL = block("template_column_wall_side_tall", "_side_tall", TextureKey.TOP, TextureKey.BOTTOM, TextureKey.WALL, TextureKey.PARTICLE);
        COLUMN_WALL_INVENTORY = block("template_column_wall_inventory", "_inventory", TextureKey.TOP, TextureKey.BOTTOM, TextureKey.WALL, TextureKey.PARTICLE);

        BRANCH_CORE = block("template_branch_core", "_core", TextureKey.SIDE, TextureKey.END);
        BRANCH_ARM = block("template_branch_arm", "_arm", TextureKey.SIDE, TextureKey.END);
        BRANCH_ARM_X = block("template_branch_arm_x", "_arm_x", TextureKey.SIDE, TextureKey.END);
        BRANCH_ARM_Y = block("template_branch_arm_y", "_arm_y", TextureKey.SIDE, TextureKey.END);
        BRANCH_ARM_FAR = block("template_branch_arm_far", "_arm_far", TextureKey.SIDE, TextureKey.END);
        BRANCH_ARM_X_FAR = block("template_branch_arm_x_far", "_arm_x_far", TextureKey.SIDE, TextureKey.END);
        BRANCH_ARM_Y_FAR = block("template_branch_arm_y_far", "_arm_y_far", TextureKey.SIDE, TextureKey.END);
        BRANCH_INVENTORY = block("template_branch_inventory", "_inventory", TextureKey.SIDE, TextureKey.END);
        BOUGH_CORE = block("template_bough_core", "_core", TextureKey.SIDE, TextureKey.END);
        BOUGH_ARM = block("template_bough_arm", "_arm", TextureKey.SIDE, TextureKey.END);
        BOUGH_ARM_X = block("template_bough_arm_x", "_arm_x", TextureKey.SIDE, TextureKey.END);
        BOUGH_ARM_Y = block("template_bough_arm_y", "_arm_y", TextureKey.SIDE, TextureKey.END);
        BOUGH_ARM_FAR = block("template_bough_arm_far", "_arm_far", TextureKey.SIDE, TextureKey.END);
        BOUGH_ARM_X_FAR = block("template_bough_arm_x_far", "_arm_x_far", TextureKey.SIDE, TextureKey.END);
        BOUGH_ARM_Y_FAR = block("template_bough_arm_y_far", "_arm_y_far", TextureKey.SIDE, TextureKey.END);
        BOUGH_INVENTORY = block("template_bough_inventory", "_inventory", TextureKey.SIDE, TextureKey.END);

        WOOD_STOOL = block("wood_stool_template", TextureKey.ALL, TextureKey.PARTICLE);
        WOOD_BENCH = block("wood_bench_template", TextureKey.ALL, TextureKey.PARTICLE);
        WOOD_TABLE = block("wood_table_template", TextureKey.ALL, TextureKey.PARTICLE);
        WOOD_CHAIR = block("wood_chair_template", TextureKey.ALL, TextureKey.PARTICLE);

        STONE_STOOL = block("stone_stool_template", TextureKey.ALL, TextureKey.PARTICLE);
        STONE_TABLE = block("stone_table_template", TextureKey.ALL, TextureKey.PARTICLE);
        STONE_CHAIR = block("stone_chair_template", TextureKey.ALL, TextureKey.PARTICLE);

        ROCKS_STAGE_0 = block("rocks_stage_0_template", TextureKey.ALL, TextureKey.PARTICLE);
        ROCKS_STAGE_1 = block("rocks_stage_1_template", "_1", TextureKey.ALL, TextureKey.PARTICLE);
        ROCKS_STAGE_2 = block("rocks_stage_2_template", "_2", TextureKey.ALL, TextureKey.PARTICLE);
        ROCKS_STAGE_3 = block("rocks_stage_3_template", "_3", TextureKey.ALL, TextureKey.PARTICLE);

        LARGE_DOOR_LEFT = block("large_door_left", TextureKey.ALL, TextureKey.PARTICLE);
        LARGE_DOOR_LEFT_OPEN = block("large_door_left_open", TextureKey.ALL, TextureKey.PARTICLE);
        LARGE_DOOR_RIGHT = block("large_door_right", TextureKey.ALL, TextureKey.PARTICLE);
        LARGE_DOOR_RIGHT_OPEN = block("large_door_right_open", TextureKey.ALL, TextureKey.PARTICLE);

        LARGE_THICK_DOOR_LEFT = block("thick_large_door_left", TextureKey.ALL, TextureKey.PARTICLE);
        LARGE_THICK_DOOR_LEFT_OPEN = block("thick_large_door_left_open", TextureKey.ALL, TextureKey.PARTICLE);
        LARGE_THICK_DOOR_RIGHT = block("thick_large_door_right", TextureKey.ALL, TextureKey.PARTICLE);
        LARGE_THICK_DOOR_RIGHT_OPEN = block("thick_large_door_right_open", TextureKey.ALL, TextureKey.PARTICLE);

        THICK_LADDER = block("thick_ladder", TextureKey.TEXTURE, TextureKey.PARTICLE);

        LARGE_PLANT = block("large_plant_template", TextureKey.ALL, TextureKey.PARTICLE);
        TINTED_LARGE_PLANT = block("large_tinted_plant_template", TextureKey.ALL, TextureKey.PARTICLE);

        CROP_VINE = block("crop_no_shade_template", TextureKey.CROP);

        PATH_BLOCK = block("path_template", TextureKey.PARTICLE, TextureKey.TOP, TextureKey.SIDE, TextureKey.BOTTOM);

        SACK_BLOCK = block("sack_template", TextureKey.ALL, TextureKey.PARTICLE);
        SACK_BLOCK_OPEN = block("sack_open_template", TextureKey.ALL, TextureKey.PARTICLE);
    }
}
