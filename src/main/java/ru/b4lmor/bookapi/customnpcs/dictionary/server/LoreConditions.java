package ru.b4lmor.bookapi.customnpcs.dictionary.server;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.Scoreboard;
import noppes.npcs.controllers.data.PlayerData;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.LoreCondition;

import java.util.List;
import java.util.Map;

/** Server-side evaluation of lore visibility conditions. */
public final class LoreConditions {
    private LoreConditions() {
    }

    /** AND over all conditions; an empty list is always true. */
    public static boolean test(ServerPlayer player, String key, List<LoreCondition> conditions) {
        for (LoreCondition c : conditions) {
            if (!test(player, key, c)) {
                return false;
            }
        }
        return true;
    }

    public static boolean test(ServerPlayer player, String key, LoreCondition c) {
        return switch (c.type()) {
            case DIALOG_READ -> PlayerData.get(player).dialogData.dialogsRead.contains(c.value());
            case QUEST_ACTIVE -> PlayerData.get(player).questData.activeQuests.containsKey(c.value());
            case QUEST_FINISHED -> PlayerData.get(player).questData.finishedQuests.containsKey(c.value());
            case KILLS -> kills(player, key) >= c.value();
            case PLAYER_LEVEL -> player.experienceLevel >= c.value();
            case SCORE -> score(player, c.text()) >= c.value();
        };
    }

    /**
     * Kill counter of this mob. A discovered entry counts as at least one kill, so players who
     * unlocked it before counters existed (or through a note) still satisfy {@code KILLS >= 1}.
     */
    public static int kills(ServerPlayer player, String key) {
        int counted = player.getData(DictionaryAttachments.KILLS.get()).getOrDefault(key, 0);
        Map<String, ?> discovered = player.getData(DictionaryAttachments.DISCOVERED.get());
        return Math.max(counted, discovered.containsKey(key) ? 1 : 0);
    }

    private static int score(ServerPlayer player, String objectiveName) {
        Scoreboard scoreboard = player.getScoreboard();
        Objective objective = scoreboard.getObjective(objectiveName);
        if (objective == null) {
            return Integer.MIN_VALUE;
        }
        ReadOnlyScoreInfo info = scoreboard.getPlayerScoreInfo(player, objective);
        return info == null ? 0 : info.value();
    }
}
