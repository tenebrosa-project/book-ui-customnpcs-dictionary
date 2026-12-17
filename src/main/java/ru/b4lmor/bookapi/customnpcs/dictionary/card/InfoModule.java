package ru.b4lmor.bookapi.customnpcs.dictionary.card;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import noppes.npcs.controllers.DialogController;
import noppes.npcs.controllers.QuestController;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.InfoView;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.LoreCondition;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.LoreDef;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.LoreField;
import ru.b4lmor.bookapi.customnpcs.dictionary.server.CardService;
import ru.b4lmor.bookapi.customnpcs.dictionary.server.LoreConditions;

import java.util.ArrayList;
import java.util.List;

/** Location / description / lore with per-field visibility conditions. */
public final class InfoModule implements CardModule {
    public static final String ID = InfoView.MODULE_ID;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public CompoundTag sanitize(CompoundTag data) {
        return LoreDef.fromTag(data).sanitized().toTag();
    }

    @Override
    public boolean isEmpty(CompoundTag data) {
        return LoreDef.fromTag(data).isEmpty();
    }

    /** Conditions are evaluated here, per player; locked text never leaves the server. */
    @Override
    public CompoundTag view(ServerPlayer player, String key, CompoundTag data, boolean admin) {
        LoreDef def = LoreDef.fromTag(data);
        List<InfoView.View> views = new ArrayList<>(LoreDef.COUNT);
        for (int i = 0; i < LoreDef.COUNT; i++) {
            LoreField field = def.field(i);
            if (field.text().isBlank()) {
                views.add(InfoView.View.EMPTY);
            } else if (LoreConditions.test(player, key, field.conditions())) {
                views.add(new InfoView.View(InfoView.STATE_UNLOCKED, field.text(), ""));
            } else if (admin) {
                views.add(new InfoView.View(InfoView.STATE_PREVIEW, field.text(), field.hint()));
            } else {
                views.add(new InfoView.View(InfoView.STATE_LOCKED, "", field.hint()));
            }
        }
        return InfoView.encode(views);
    }

    @Override
    public void afterSave(ServerPlayer admin, CompoundTag data) {
        LoreDef def = LoreDef.fromTag(data);
        for (int i = 0; i < LoreDef.COUNT; i++) {
            for (LoreCondition c : def.field(i).conditions()) {
                switch (c.type()) {
                    case DIALOG_READ -> {
                        if (!DialogController.instance.dialogs.containsKey(c.value())) {
                            CardService.warn(admin, "bookuicustomnpcsdictionary.message.lore_warn_dialog", c.value());
                        }
                    }
                    case QUEST_ACTIVE, QUEST_FINISHED -> {
                        if (!QuestController.instance.quests.containsKey(c.value())) {
                            CardService.warn(admin, "bookuicustomnpcsdictionary.message.lore_warn_quest", c.value());
                        }
                    }
                    case SCORE -> {
                        if (admin.getScoreboard().getObjective(c.text()) == null) {
                            CardService.warn(admin, "bookuicustomnpcsdictionary.message.lore_warn_score", c.text());
                        }
                    }
                    default -> {
                    }
                }
            }
        }
    }
}
