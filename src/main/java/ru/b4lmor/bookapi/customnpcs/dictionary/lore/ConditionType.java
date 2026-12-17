package ru.b4lmor.bookapi.customnpcs.dictionary.lore;

/**
 * Visibility conditions for a lore field. Evaluated on the server only
 * (see {@code LoreConditions}), the client never receives text it may not see.
 * <p>
 * To add a new condition: add a constant here, a branch in {@code LoreConditions.test}
 * and lang keys {@code bookuicustomnpcsdictionary.condition.<NAME>} / {@code ...condition.hint.<NAME>}.
 */
public enum ConditionType {
    /** value = CustomNPCs dialog id; true once the player has read that dialog. */
    DIALOG_READ,
    /** value = CustomNPCs quest id; true while the quest is active. */
    QUEST_ACTIVE,
    /** value = CustomNPCs quest id; true once the quest is finished (turned in). */
    QUEST_FINISHED,
    /** value = number of kills of this very mob. */
    KILLS,
    /** value = minimum vanilla experience level. */
    PLAYER_LEVEL,
    /** text = scoreboard objective, value = minimum score of the player. */
    SCORE;

    public ConditionType next() {
        ConditionType[] all = values();
        return all[(ordinal() + 1) % all.length];
    }
}
