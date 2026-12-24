package dev.disabledspawns;

import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;

public final class DisabledSpawns {
    /**
     * Put on a mob that a rule names but whose spawn reason the rule lets through, such as a summoned one. It is saved
     * with the mob, so {@link #removeExisting} leaves it alone after a restart, when the reason is no longer known.
     */
    public static final String ALLOWED_TAG = "disabledspawns.allowed";

    private static final Path FILE = Path.of("config", "disabledspawns.json");

    private static final Map<String, TagKey<EntityType<?>>> MOB_TAGS = new ConcurrentHashMap<>();
    private static final Map<String, TagKey<Biome>> BIOME_TAGS = new ConcurrentHashMap<>();

    // Volatile because world generation asks from its own threads.
    private static volatile DisabledSpawnsConfig config;

    private DisabledSpawns() {
    }

    public static DisabledSpawnsConfig config() {
        DisabledSpawnsConfig current = config;
        return current != null ? current : reload();
    }

    public static synchronized DisabledSpawnsConfig reload() {
        config = DisabledSpawnsConfig.load(FILE);
        if (config.active()) {
            DisabledSpawnsConfig.LOGGER.info("Disabled Spawns: {} rules loaded", config.rules().size());
        }
        return config;
    }

    public static String reasonOf(Entity entity) {
        String reason = entity instanceof SpawnInfo info ? info.disabledspawns$reason() : null;
        return reason != null ? reason : DisabledSpawnsConfig.REASON_OTHER;
    }

    public static boolean blocks(Entity entity, String reason, LevelReader where) {
        if (entity instanceof Player) {
            return false;
        }
        DisabledSpawnsConfig config = config();
        if (!config.active()) {
            return false;
        }

        Place place = new Place(entity, where);
        boolean namedButAllowed = false;
        for (DisabledSpawnsConfig.Rule rule : config.rules()) {
            if (!place.matches(rule)) {
                continue;
            }
            if (rule.blocks(reason)) {
                if (config.logBlocked()) {
                    DisabledSpawnsConfig.LOGGER.info("Blocked {} ({}) at {} in {}",
                            place.mobId, reason, entity.blockPosition().toShortString(), place.dimensionId);
                }
                return true;
            }
            namedButAllowed = true;
        }
        if (namedButAllowed) {
            entity.addTag(ALLOWED_TAG);
        }
        return false;
    }

    public static boolean removeExisting(Entity entity, LevelReader where) {
        DisabledSpawnsConfig config = config();
        if (!config.active() || entity instanceof Player || entity.entityTags().contains(ALLOWED_TAG)) {
            return false;
        }

        Place place = new Place(entity, where);
        for (DisabledSpawnsConfig.Rule rule : config.rules()) {
            if (rule.removesExisting() && place.matches(rule)) {
                return true;
            }
        }
        return false;
    }

    private static TagKey<EntityType<?>> mobTag(String tag) {
        return MOB_TAGS.computeIfAbsent(tag, t -> TagKey.create(Registries.ENTITY_TYPE, Identifier.parse(t)));
    }

    private static TagKey<Biome> biomeTag(String tag) {
        return BIOME_TAGS.computeIfAbsent(tag, t -> TagKey.create(Registries.BIOME, Identifier.parse(t)));
    }

    /** One mob and where it is. The biome is only looked up if a rule asks for it. */
    private static final class Place {
        private final Entity entity;
        private final LevelReader where;
        private final String mobId;
        private final String dimensionId;
        private Holder<Biome> biome;

        Place(Entity entity, LevelReader where) {
            this.entity = entity;
            this.where = where;
            mobId = EntityType.getKey(entity.getType()).toString();
            dimensionId = entity.level().dimension().identifier().toString();
        }

        boolean matches(DisabledSpawnsConfig.Rule rule) {
            Predicate<String> mobInTag = tag -> entity.getType().builtInRegistryHolder().is(mobTag(tag));
            Supplier<String> biomeId = () -> biome().unwrapKey().map(key -> key.identifier().toString()).orElse(null);
            Predicate<String> biomeInTag = tag -> biome().is(biomeTag(tag));
            return rule.matches(mobId, mobInTag, dimensionId, biomeId, biomeInTag);
        }

        private Holder<Biome> biome() {
            if (biome == null) {
                biome = where.getBiome(entity.blockPosition());
            }
            return biome;
        }
    }
}
