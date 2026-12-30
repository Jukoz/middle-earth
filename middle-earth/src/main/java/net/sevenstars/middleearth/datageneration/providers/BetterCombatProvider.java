package net.sevenstars.middleearth.datageneration.providers;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricCodecDataProvider;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttackRangeComponent;
import net.minecraft.data.DataOutput;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.item.dataComponents.WeaponTypeDataComponent;
import net.sevenstars.middleearth.item.utils.WeaponTypesME;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

// Tells Better Combat how each weapon swings, otherwise it guesses from the item's name
public class BetterCombatProvider extends FabricCodecDataProvider<BetterCombatProvider.WeaponAttributes> {
    // Better Combat takes 0 as not set. Our weapons already carry their own reach
    private static final double NO_BONUS = 0.01;

    private static final Map<String, String> STYLES_BY_TYPE = Arrays.stream(WeaponTypesME.values())
            .collect(Collectors.toMap(type -> type.name, BetterCombatProvider::getStyle));

    private static final Map<Item, String> SPECIAL_STYLES = Map.of(
            WeaponItemsME.LORIEN_GLAIVE, "glaive",
            WeaponItemsME.LORIEN_NOBLE_GLAIVE, "glaive",
            WeaponItemsME.HAMMER_OF_HELM_HAMMERHAND, "mace",
            WeaponItemsME.MACE_OF_SAURON, "mace");

    public BetterCombatProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output, registriesFuture, DataOutput.OutputType.DATA_PACK, "weapon_attributes", WeaponAttributes.CODEC);
    }

    @Override
    protected void configure(BiConsumer<Identifier, WeaponAttributes> provider, RegistryWrapper.WrapperLookup lookup) {
        for (Item item : Registries.ITEM) {
            Identifier id = Registries.ITEM.getId(item);
            WeaponTypeDataComponent type = item.getComponents().get(DataComponentTypesME.WEAPON_TYPE_DATA);
            if (type == null || !id.getNamespace().equals(MiddleEarth.MOD_ID)) continue;

            // Staffs have the spear type
            String style = WeaponItemsME.staffs.contains(item) ? "wand"
                    : SPECIAL_STYLES.getOrDefault(item, STYLES_BY_TYPE.get(type.type()));
            // Bows, crossbows and shields
            if (style == null) continue;

            AttackRangeComponent range = item.getComponents().get(DataComponentTypes.ATTACK_RANGE);
            double rangeBonus = range == null ? 0 : range.maxRange() - PlayerEntity.ENTITY_INTERACTION_RANGE;
            provider.accept(id, new WeaponAttributes(Identifier.of("bettercombat", style), rangeBonus == 0 ? NO_BONUS : rangeBonus));
        }
    }

    // No default, so a new weapon type has to pick a style
    private static String getStyle(WeaponTypesME type) {
        return switch (type) {
            case SWORD -> "sword";
            case AXE -> "axe";
            case DAGGER -> "dagger";
            // The spear style is two-handed and hides the shield
            case SPEAR -> "trident";
            case LONGSWORD -> "claymore";
            case TROLL_WEAPON -> "hammer";
        };
    }

    @Override
    public String getName() {
        return "Better Combat weapon attributes";
    }

    public record WeaponAttributes(Identifier parent, double rangeBonus) {
        private static final Codec<WeaponAttributes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("parent").forGetter(WeaponAttributes::parent),
                Codec.DOUBLE.fieldOf("range_bonus").codec().fieldOf("attributes").forGetter(WeaponAttributes::rangeBonus)
        ).apply(instance, WeaponAttributes::new));
    }
}
