package dev.disabledspawns.mixin;

import dev.disabledspawns.DisabledSpawns;
import dev.disabledspawns.DisabledSpawnsConfig;
import dev.disabledspawns.SpawnInfo;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobMixin implements SpawnInfo {
    @Unique
    private String disabledspawns$reason;

    /** False for a mob that came from a saved chunk, until its first tick. */
    @Unique
    private boolean disabledspawns$checked;

    @Override
    public String disabledspawns$reason() {
        return disabledspawns$reason;
    }

    @Override
    public void disabledspawns$setReason(String reason) {
        this.disabledspawns$reason = reason;
    }

    @Override
    public boolean disabledspawns$checked() {
        return disabledspawns$checked;
    }

    @Override
    public void disabledspawns$setChecked(boolean checked) {
        this.disabledspawns$checked = checked;
    }

    @Inject(method = "finalizeSpawn", at = @At("HEAD"))
    private void disabledspawns$rememberReason(
            ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, SpawnGroupData data,
            CallbackInfoReturnable<SpawnGroupData> cir) {
        disabledspawns$reason = DisabledSpawnsConfig.reasonName(reason);
    }

    // Asked before a natural or spawner mob is set up, which is cheaper than stopping it when it is added to the world.
    @Inject(method = "checkSpawnRules", at = @At("HEAD"), cancellable = true)
    private void disabledspawns$checkRules(LevelAccessor level, EntitySpawnReason reason, CallbackInfoReturnable<Boolean> cir) {
        if (DisabledSpawns.blocks((Mob) (Object) this, DisabledSpawnsConfig.reasonName(reason), level)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void disabledspawns$removeExisting(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (!disabledspawns$checked && !self.level().isClientSide()) {
            disabledspawns$checked = true;
            if (DisabledSpawns.removeExisting(self, self.level())) {
                self.discard();
            }
        }
    }
}
