package net.sevenstars.middleearth.resources.datas.races;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.resources.datas.attributes.AttributeRoll;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class RaceStatTooltip {
    private static final String betterSign = "▲";
    private static final String equalSign = "=";
    private static final String worstSign = "▼";
    private static final String removedSign = "Х";
    private static final String additionSign = "+";
    private static final String continuationSign = "▶";
    private static final String listStart = "●";
    private static final String modifierSpacing = "   ";

    private static List<Text> tooltipText;

    public static void draw(Race race, LivingEntity entity, DrawContext context, TextRenderer renderer, int x, int y, List<AttributeRoll> playerAttributes, boolean detailed){
        tooltipText = new ArrayList<>();
        addRaceName(race);
        addAttributeListHeader();

        boolean hasAttribute = false;
        var registry = entity.getEntityWorld().getRegistryManager().getOptional(RegistryKeys.ATTRIBUTE).get();
        List<AttributeRoll> nextBoundAttributes = race.getBaseAttributes();
        // The player's gear and effects stay whatever the race
        Set<Identifier> raceModifiers = RaceLookup.getAllRaces(entity.getEntityWorld()).stream().flatMap(other -> other.getBaseAttributes().stream())
                .flatMap(roll -> roll.modifiers().stream()).map(EntityAttributeModifier::id).collect(Collectors.toSet());
        for (AttributeRoll currentEntityAttribute : playerAttributes){
            hasAttribute = addAttributeLine(entity, registry, currentEntityAttribute, nextBoundAttributes, raceModifiers, detailed) || hasAttribute;
        }
        if(!hasAttribute){
            addNoAttributeChanges();
        }

        context.drawTooltip(renderer, tooltipText, x, y);
    }

    private static void addRaceName(Race race) {
        tooltipText.add(race.getFullName().formatted(Formatting.BOLD).formatted(Formatting.WHITE));
    }

    private static void addAttributeListHeader() {
        tooltipText.add(Text.translatable(MiddleEarth.id("race_stats.attribute_header").toTranslationKey("tooltip")).formatted(Formatting.GRAY));
    }

    private static void addNoAttributeChanges() {
        tooltipText.add(Text.translatable(MiddleEarth.id("race_stats.no_attribute_change").toTranslationKey("tooltip")).formatted(Formatting.DARK_GRAY));
    }

    private static boolean addAttributeLine(LivingEntity entity, Registry<EntityAttribute> registry, AttributeRoll currentEntityAttribute, List<AttributeRoll> nextBoundAttributes, Set<Identifier> raceModifiers, boolean detailed) {
        Identifier attributeId = currentEntityAttribute.id();
        boolean buffIsReversed = registry.getEntry(attributeId).get().isIn(TagKey.of(RegistryKeys.ATTRIBUTE, MiddleEarth.id("is_buff_reversed")));

        AttributeRoll nextAttribute = nextBoundAttributes.stream().filter(attribute -> attributeId.equals(attribute.id())).findFirst().orElse(null);

        double currentValue = round(baseOf(currentEntityAttribute));
        double defaultValue = round(AttributeRoll.defaultBase(currentEntityAttribute.attribute(), entity));

        double expectedNextValue = nextAttribute == null ? defaultValue : baseOf(nextAttribute);

        // Compare modifiers
        List<Text> modifierTexts = new ArrayList<>();

        List<EntityAttributeModifier> currentModifiers = currentEntityAttribute.modifiers().stream().filter(modifier -> raceModifiers.contains(modifier.id())).toList();
        List<EntityAttributeModifier> nextBoundModifiers = nextAttribute == null ? List.of() : nextAttribute.modifiers();

        if(!currentModifiers.isEmpty() || !nextBoundModifiers.isEmpty()){
            List<EntityAttributeModifier> removedModifiersList = new ArrayList<>();
            List<EntityAttributeModifier> willFollowInNextModifiersList = new ArrayList<>();


            List<EntityAttributeModifier> unchangedModifierList = new ArrayList<>();
            List<EntityAttributeModifier> modifiedModifierList = new ArrayList<>();
            List<EntityAttributeModifier> addedModifiersList = new ArrayList<>();

            /// Compute the current value following the modifiers
            double currentTotal = currentValue;
            for(EntityAttributeModifier currentModifier : currentModifiers){
                boolean willFollow = verifyIfModifierExistInList(currentModifier, nextBoundModifiers);
                double modifierValue = currentModifier.value();
                currentTotal += switch (currentModifier.operation()){
                    case ADD_VALUE -> modifierValue;
                    case ADD_MULTIPLIED_BASE -> round(currentValue * modifierValue);
                    case ADD_MULTIPLIED_TOTAL -> round(currentTotal * modifierValue);
                };

                if(!willFollow){
                    removedModifiersList.add(currentModifier);
                } else {
                    willFollowInNextModifiersList.add(currentModifier);
                }
            }
            currentValue = currentTotal;

            /// Compute the future value based on the bound modifiers
            if(nextAttribute != null){
                double nextTotal = baseOf(nextAttribute);
                for(EntityAttributeModifier nextModifier : nextBoundModifiers){
                    EntityAttributeModifier linkedCurrentModifier = willFollowInNextModifiersList.stream().filter(x -> x.id().equals(nextModifier.id())).findAny().orElse(null);
                    if(linkedCurrentModifier != null){
                        if(linkedCurrentModifier.value() == nextModifier.value()){
                            unchangedModifierList.add(linkedCurrentModifier);
                        } else if(linkedCurrentModifier.value() != nextModifier.value()){
                            modifiedModifierList.add(linkedCurrentModifier);
                        }
                    } else {
                        addedModifiersList.add(nextModifier);
                    }
                    double modifierValue = nextModifier.value();
                    nextTotal += switch (nextModifier.operation()){
                        case ADD_VALUE -> modifierValue;
                        case ADD_MULTIPLIED_BASE -> round( baseOf(nextAttribute) * modifierValue);
                        case ADD_MULTIPLIED_TOTAL -> round(nextTotal * modifierValue);
                    };
                }
                expectedNextValue = nextTotal;
            }

            for (var modifiedModifier : modifiedModifierList){
                String sign = betterSign;
                Formatting formatting = Formatting.GREEN;

                EntityAttributeModifier nextModifier = nextBoundModifiers.stream().filter(x -> x.id().equals(modifiedModifier.id())).findAny().orElse(null);
                if(modifiedModifier.value() > nextModifier.value()){
                    sign = worstSign;
                    formatting = Formatting.RED;
                }

                MutableText modifierLine = Text.literal(modifierSpacing + listStart).formatted(Formatting.GOLD);
                modifierLine.append(Text.literal(" " + sign + " ").formatted(formatting));
                modifierLine.append(Text.translatable("attribute.modifiers." + modifiedModifier.id().getPath()).formatted(Formatting.GRAY));
                modifierLine.append(Text.literal(" ["+ modifiedModifier.value() + " " + continuationSign + " " + nextModifier.value() + "] ").formatted(Formatting.WHITE));
                double difference = nextModifier.value() - modifiedModifier.value();
                String differencePrefix = (difference > 0) ? "+" : "";
                modifierLine.append(Text.literal("(" + differencePrefix + round(difference) + ")").formatted(Formatting.GRAY));
                modifierTexts.add(modifierLine);
            }

            for (var addedModifier : addedModifiersList){
                MutableText modifierLine = Text.literal(modifierSpacing + listStart).formatted(Formatting.GOLD);
                modifierLine.append(Text.literal(" " + additionSign + " ").formatted(Formatting.GREEN));
                modifierLine.append(Text.translatable("attribute.modifiers." + addedModifier.id().getPath()).formatted(Formatting.GRAY));
                modifierLine.append(Text.literal(" ["+ addedModifier.value() + "] ").formatted(Formatting.WHITE));
                modifierTexts.add(modifierLine);
            }

            for (var unchangedModifier : unchangedModifierList){
                MutableText modifierLine = Text.literal(modifierSpacing + listStart).formatted(Formatting.GOLD);
                modifierLine.append(Text.literal(" " + equalSign + " ").formatted(Formatting.GRAY));
                modifierLine.append(Text.translatable("attribute.modifiers." + unchangedModifier.id().getPath()).formatted(Formatting.GRAY));
                modifierLine.append(Text.literal(" ["+ unchangedModifier.value() + " " + continuationSign + " " + unchangedModifier.value() + "] ").formatted(Formatting.WHITE));
                modifierTexts.add(modifierLine);
            }

            for (var removedModifier : removedModifiersList){
                MutableText modifierLine = Text.literal(modifierSpacing + listStart).formatted(Formatting.GOLD);
                modifierLine.append(Text.literal(" " + removedSign + " ").formatted(Formatting.DARK_GRAY));
                modifierLine.append(Text.translatable("attribute.modifiers." + removedModifier.id().getPath()).formatted(Formatting.DARK_GRAY));
                modifierLine.append(Text.literal(" ["+ removedModifier.value() + "] ").formatted(Formatting.WHITE));
                modifierTexts.add(modifierLine);
            }
        }

        // The new race does not include that attribute
        Formatting signFormatting = Formatting.GRAY;
        Formatting textFormatting = Formatting.GRAY;
        String sign = equalSign;
        if(nextAttribute == null) {
            if(defaultValue == currentValue){
                return false;
            }
            else if(defaultValue == 0){
                if(buffIsReversed){
                    sign = additionSign;
                    signFormatting = Formatting.YELLOW;
                    textFormatting = Formatting.YELLOW;
                } else {
                    sign = removedSign;
                    signFormatting = Formatting.DARK_GRAY;
                    textFormatting = Formatting.DARK_GRAY;
                }
            } else if(defaultValue > currentValue){
                if(buffIsReversed){
                    sign = worstSign;
                    signFormatting = Formatting.RED;
                    textFormatting = Formatting.RED;
                } else {
                    sign = betterSign;
                    signFormatting = Formatting.GREEN;
                    textFormatting = Formatting.GREEN;
                }
            } else if(defaultValue < currentValue){
                if(buffIsReversed){
                    sign = betterSign;
                    signFormatting = Formatting.GREEN;
                    textFormatting = Formatting.GREEN;
                } else {
                    sign = worstSign;
                    signFormatting = Formatting.RED;
                    textFormatting = Formatting.RED;
                }
            }
        } else {
            if(expectedNextValue < currentValue){
                if(buffIsReversed){
                    sign = betterSign;
                    signFormatting = Formatting.GREEN;
                    textFormatting = Formatting.GREEN;
                } else {
                    sign = worstSign;
                    signFormatting = Formatting.RED;
                    textFormatting = Formatting.RED;
                }
            } else if(expectedNextValue > currentValue){
                if(buffIsReversed){
                    sign = worstSign;
                    signFormatting = Formatting.RED;
                    textFormatting = Formatting.RED;
                } else {
                    sign = betterSign;
                    signFormatting = Formatting.GREEN;
                    textFormatting = Formatting.GREEN;
                }
            }
        }

        MutableText newCustomLine = Text.literal(sign).formatted(signFormatting);
        newCustomLine.append(Text.literal(" "));
        newCustomLine.append(Text.translatable("attribute.name." + attributeId.getPath()).formatted(textFormatting));
        if(!modifierTexts.isEmpty()){
            newCustomLine.append(Text.literal("*").formatted(Formatting.GOLD));
        }
        if(!detailed){
            tooltipText.add(newCustomLine);
        } else {
            double difference;
            if(nextAttribute == null){
                newCustomLine.append(Text.literal(" "));
                newCustomLine.append(Text.literal("["+ currentValue +" " + continuationSign + " "+ defaultValue +"]").formatted(Formatting.WHITE));
                difference = defaultValue - currentValue;
            } else {
                newCustomLine.append(Text.literal(" "));
                double newValue = round(expectedNextValue);
                newCustomLine.append(Text.literal("[" + currentValue +" " + continuationSign + " "+ newValue +"]").formatted(Formatting.WHITE));
                difference = newValue - currentValue;
            }
            newCustomLine.append(Text.literal(" "));
            String differencePrefix = (difference > 0) ? "+" : "";

            newCustomLine.append(Text.literal("(" + differencePrefix + round(difference) + ")").formatted(Formatting.GRAY));

            tooltipText.add(newCustomLine);
            tooltipText.addAll(modifierTexts);
        }
        return true;
    }

    private static boolean verifyIfModifierExistInList(EntityAttributeModifier currentModifier, List<EntityAttributeModifier> nextBoundModifiers) {
        if(nextBoundModifiers == null || nextBoundModifiers.isEmpty()){
            return false;
        }
        return nextBoundModifiers.stream().anyMatch(x -> x.id().equals(currentModifier.id()));
    }

    // Race base attributes and player snapshots are fixed values, so the low end is the value
    private static double baseOf(AttributeRoll roll) {
        return round(roll.base().getMin());
    }

    private static double round(double value){
        return Math.round(value * 1000) / 1000.0;
    }
}
