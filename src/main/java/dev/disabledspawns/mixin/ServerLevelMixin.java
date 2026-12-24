package dev.disabledspawns.mixin;

import dev.disabledspawns.DisabledSpawns;
import dev.disabledspawns.SpawnInfo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void disabledspawns$blockSpawn(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (DisabledSpawns.blocks(entity, DisabledSpawns.reasonOf(entity), (ServerLevel) (Object) this)) {
            cir.setReturnValue(false);
        } else if (entity instanceof SpawnInfo info) {
            info.disabledspawns$setChecked(true);
        }
    }
}
