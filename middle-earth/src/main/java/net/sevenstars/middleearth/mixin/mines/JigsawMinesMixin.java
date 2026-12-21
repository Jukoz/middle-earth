package net.sevenstars.middleearth.mixin.mines;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePiecesCollector;
import net.minecraft.world.gen.structure.JigsawStructure;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.features.generation.caves.LongbeardMine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.Optional;

// A Longbeard fortress grows its mine once its own pieces are assembled
@Mixin(JigsawStructure.class)
public abstract class JigsawMinesMixin {
    @ModifyReturnValue(method = "getStructurePosition", at = @At("RETURN"))
    private Optional<Structure.StructurePosition> middleearth$growMine(Optional<Structure.StructurePosition> result, Structure.Context context) {
        if (result.isEmpty()) return result;
        LongbeardMine.Tier tier = LongbeardMine.tierOf(context, (Structure) (Object) this);
        if (tier == null) return result;
        Structure.StructurePosition position = result.get();
        return Optional.of(new Structure.StructurePosition(position.position(), collector -> {
            List<StructurePiece> pieces = position.generate().toList().pieces();
            pieces.forEach(collector::addPiece);
            LongbeardMine.grow(context, tier, pieces).forEach(collector::addPiece);
        }));
    }
}
