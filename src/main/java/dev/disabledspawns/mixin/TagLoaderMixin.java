package dev.disabledspawns.mixin;

import dev.disabledspawns.DisabledSpawns;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TagLoader.class)
public abstract class TagLoaderMixin {
    @Shadow
    @Final
    private String directory;

    // Tags load at server start and on /reload, on both loaders. Entity type tags are loaded once each time.
    @Inject(method = "load", at = @At("RETURN"))
    private void disabledspawns$reloadConfig(
            ResourceManager resources, CallbackInfoReturnable<Map<Identifier, List<TagLoader.EntryWithSource>>> cir) {
        if ("tags/entity_type".equals(directory)) {
            DisabledSpawns.reload();
        }
    }
}
