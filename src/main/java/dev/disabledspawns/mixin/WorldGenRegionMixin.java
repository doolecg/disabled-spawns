package dev.disabledspawns.mixin;

import dev.disabledspawns.DisabledSpawns;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionMixin {
    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void disabledspawns$blockSpawn(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (DisabledSpawns.blocks(entity, DisabledSpawns.reasonOf(entity), (WorldGenRegion) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
