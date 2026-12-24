package dev.disabledspawns;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The rules in {@code config/disabledspawns.json}. An entry that cannot be used is skipped with a warning in the log. */
public final class DisabledSpawnsConfig {
    public static final String MOD_ID = "disabledspawns";
    static final Logger LOGGER = LoggerFactory.getLogger("Disabled Spawns");

    /** Used when the game gives no reason for a spawn. */
    static final String REASON_OTHER = "other";
    private static final String REASON_COMMAND = "command";
    private static final String REASON_SPAWN_EGG = "spawn_egg";
    /** The game's own name for {@link #REASON_SPAWN_EGG}. */
    private static final String REASON_SPAWN_ITEM_USE = "spawn_item_use";

    /** The game's {@code EntitySpawnReason} names in lower case, with the two differences above. */
    public static final Set<String> REASONS = Set.of(
            "natural",
            "chunk_generation",
            "spawner",
            "structure",
            "breeding",
            "mob_summoned",
            "jockey",
            "event",
            "conversion",
            "reinforcement",
            "triggered",
            "bucket",
            REASON_SPAWN_EGG,
            REASON_COMMAND,
            "dispenser",
            "patrol",
            "trial_spawner",
            "load",
            "dimension_travel",
            REASON_OTHER);
    private static final Set<String> DEFAULT_REASONS;

    static {
        Set<String> reasons = new HashSet<>(REASONS);
        reasons.remove(REASON_COMMAND);
        DEFAULT_REASONS = Set.copyOf(reasons);
    }

    public static final DisabledSpawnsConfig OFF = new DisabledSpawnsConfig(List.of(), false);

    private static final long MAX_FILE_BYTES = 1024 * 1024;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final List<Rule> rules;
    private final boolean logBlocked;

    private DisabledSpawnsConfig(List<Rule> rules, boolean logBlocked) {
        this.rules = rules;
        this.logBlocked = logBlocked;
    }

    public boolean active() {
        return !rules.isEmpty();
    }

    public List<Rule> rules() {
        return rules;
    }

    public boolean logBlocked() {
        return logBlocked;
    }

    public static String reasonName(Enum<?> reason) {
        if (reason == null) {
            return REASON_OTHER;
        }
        String name = reason.name().toLowerCase(Locale.ROOT);
        return name.equals(REASON_SPAWN_ITEM_USE) ? REASON_SPAWN_EGG : name;
    }

    public static DisabledSpawnsConfig load(Path file) {
        FileLayout layout;
        if (Files.isRegularFile(file)) {
            layout = read(file);
            if (layout == null) {
                return OFF;
            }
        } else {
            layout = new FileLayout();
            write(file, layout);
        }

        List<Rule> rules = new ArrayList<>();
        if (layout.rules != null) {
            int number = 0;
            for (RuleLayout ruleLayout : layout.rules) {
                number++;
                if (ruleLayout == null) {
                    continue;
                }
                List<String> problems = new ArrayList<>();
                Rule rule = new Rule(ruleLayout, problems);
                for (String problem : problems) {
                    LOGGER.warn("{} rule {}: skipping {}", file, number, problem);
                }
                if (rule.mobs.isEmpty()) {
                    LOGGER.warn("{} rule {} lists no mobs, so it does nothing", file, number);
                } else {
                    rules.add(rule);
                }
            }
        }
        return new DisabledSpawnsConfig(List.copyOf(rules), layout.logBlocked);
    }

    private static FileLayout read(Path file) {
        try {
            if (Files.size(file) > MAX_FILE_BYTES) {
                LOGGER.warn("{} is over 1 MB, so it was not read. No spawns are blocked.", file);
                return null;
            }
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                FileLayout layout = GSON.fromJson(reader, FileLayout.class);
                return layout == null ? new FileLayout() : layout;
            }
        } catch (IOException | JsonParseException e) {
            LOGGER.warn("Could not read {}: {}. No spawns are blocked until it is fixed.", file, e.getMessage());
            return null;
        }
    }

    private static void write(Path file, FileLayout layout) {
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(layout, writer);
            }
        } catch (IOException e) {
            LOGGER.warn("Could not create {}: {}", file, e.getMessage());
        }
    }

    private static Set<String> parseReasons(List<String> names, List<String> problems) {
        Set<String> reasons = new HashSet<>();
        for (String name : names) {
            String key = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
            if (key.equals("all")) {
                reasons.addAll(REASONS);
            } else if (key.equals(REASON_SPAWN_ITEM_USE)) {
                reasons.add(REASON_SPAWN_EGG);
            } else if (REASONS.contains(key)) {
                reasons.add(key);
            } else {
                problems.add("unknown reason \"" + name + "\"");
            }
        }
        return Set.copyOf(reasons);
    }

    public static final class Rule {
        private final IdList mobs;
        private final IdList dimensions;
        private final IdList biomes;
        private final Set<String> reasons;
        private final boolean reasonsGiven;
        private final boolean removeExisting;

        private Rule(RuleLayout layout, List<String> problems) {
            mobs = IdList.parse(layout.mobs, problems);
            dimensions = IdList.parse(layout.dimensions, problems);
            biomes = IdList.parse(layout.biomes, problems);
            reasonsGiven = layout.reasons != null && !layout.reasons.isEmpty();
            reasons = reasonsGiven ? parseReasons(layout.reasons, problems) : DEFAULT_REASONS;
            removeExisting = layout.removeExisting;
        }

        public boolean matches(String mobId, Predicate<String> mobInTag, String dimensionId, Supplier<String> biomeId, Predicate<String> biomeInTag) {
            if (!mobs.matches(mobId, mobInTag)) {
                return false;
            }
            // Dimensions have no tags, so a "#tag" entry matches none of them.
            if (!dimensions.isEmpty() && !dimensions.matches(dimensionId, tag -> false)) {
                return false;
            }
            if (biomes.isEmpty()) {
                return true;
            }
            String biome = biomeId.get();
            return biome != null && biomes.matches(biome, biomeInTag);
        }

        public boolean blocks(String reason) {
            return reasons.contains(reason);
        }

        /** Only for rules without reasons: once a mob has been saved and loaded, why it spawned is no longer known. */
        public boolean removesExisting() {
            return removeExisting && !reasonsGiven;
        }
    }

    /** The file as Gson reads and writes it. An option missing from the file keeps the value given here. */
    private static final class FileLayout {
        String _help = "Each rule stops the listed mobs spawning. mobs: \"minecraft:phantom\", \"somemod:*\" or \"#minecraft:raiders\"."
                + " Optional: dimensions, biomes (ids or #tags), reasons (natural, chunk_generation, spawner, structure, patrol,"
                + " spawn_egg, command, ... or all; default is every reason except command). logBlocked writes each stopped spawn"
                + " to the log. Changes apply on /reload or restart.";
        List<RuleLayout> rules = new ArrayList<>();
        boolean logBlocked = false;
    }

    private static final class RuleLayout {
        List<String> mobs;
        List<String> dimensions;
        List<String> biomes;
        List<String> reasons;
        boolean removeExisting = true;
    }
}
