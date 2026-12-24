package dev.disabledspawns;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/** A list from the config: ids ({@code minecraft:phantom}), whole mods ({@code somemod:*}) and tags ({@code #minecraft:raiders}). */
public final class IdList {
    public static final IdList EMPTY = new IdList(List.of(), List.of());

    private final Set<String> ids = new HashSet<>();
    private final Set<String> namespaces = new HashSet<>();
    private final List<String> tags = new ArrayList<>();
    private final List<String> problems;

    private IdList(List<String> entries, List<String> problems) {
        this.problems = problems;
        for (String raw : entries) {
            if (raw == null) {
                continue;
            }
            String entry = raw.trim().toLowerCase(Locale.ROOT);
            if (entry.isEmpty()) {
                continue;
            }
            if (entry.startsWith("#")) {
                String tag = normalise(entry.substring(1));
                if (tag == null) {
                    problems.add("bad tag \"" + raw + "\"");
                } else {
                    tags.add(tag);
                }
            } else if (entry.endsWith(":*")) {
                String namespace = entry.substring(0, entry.length() - 2);
                if (!validPart(namespace, false)) {
                    problems.add("bad mod id \"" + raw + "\"");
                } else {
                    namespaces.add(namespace);
                }
            } else {
                String id = normalise(entry);
                if (id == null) {
                    problems.add("bad id \"" + raw + "\"");
                } else {
                    ids.add(id);
                }
            }
        }
    }

    /** Entries that cannot be used are left out and described in {@code problems}. */
    public static IdList parse(List<String> entries, List<String> problems) {
        return entries == null || entries.isEmpty() ? EMPTY : new IdList(entries, problems);
    }

    public boolean isEmpty() {
        return ids.isEmpty() && namespaces.isEmpty() && tags.isEmpty();
    }

    public Set<String> ids() {
        return Collections.unmodifiableSet(ids);
    }

    public Set<String> namespaces() {
        return Collections.unmodifiableSet(namespaces);
    }

    public List<String> tags() {
        return Collections.unmodifiableList(tags);
    }

    public boolean matches(String id, Predicate<String> inTag) {
        if (ids.contains(id)) {
            return true;
        }
        int colon = id.indexOf(':');
        if (colon > 0 && namespaces.contains(id.substring(0, colon))) {
            return true;
        }
        for (String tag : tags) {
            if (inTag.test(tag)) {
                return true;
            }
        }
        return false;
    }

    /** The id with {@code minecraft:} filled in when it names no mod, or null if it is not a valid id. */
    static String normalise(String id) {
        int colon = id.indexOf(':');
        String namespace = colon < 0 ? "minecraft" : id.substring(0, colon);
        String path = colon < 0 ? id : id.substring(colon + 1);
        return validPart(namespace, false) && validPart(path, true) ? namespace + ":" + path : null;
    }

    private static boolean validPart(String text, boolean path) {
        if (text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean ok = c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '-' || c == '.' || path && c == '/';
            if (!ok) {
                return false;
            }
        }
        return true;
    }
}
