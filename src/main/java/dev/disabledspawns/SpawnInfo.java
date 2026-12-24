package dev.disabledspawns;

/** What the mod remembers about a mob while it is loaded. Every {@code Mob} implements this through a mixin. */
public interface SpawnInfo {
    String disabledspawns$reason();

    void disabledspawns$setReason(String reason);

    boolean disabledspawns$checked();

    void disabledspawns$setChecked(boolean checked);
}
