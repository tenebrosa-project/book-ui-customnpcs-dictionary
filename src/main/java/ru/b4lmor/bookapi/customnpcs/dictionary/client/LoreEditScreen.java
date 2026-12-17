package ru.b4lmor.bookapi.customnpcs.dictionary.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.ConditionType;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.LoreCondition;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.LoreDef;
import ru.b4lmor.bookapi.customnpcs.dictionary.lore.LoreField;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Admin form for one dictionary entry. Three fields (location / description / lore), each with
 * a text, a hint shown while it is hidden and up to {@link LoreDef#MAX_CONDITIONS} visibility conditions.
 * <p>
 * Only one field and one mode (text / conditions) is shown at a time, everything else lives in the
 * drafts below; {@link #capture()} copies the widgets into the drafts before any rebuild.
 */
public final class LoreEditScreen extends Screen {
    private static final int W = 340;
    private static final int H = 224;
    private static final int MODE_TEXT = 0;
    private static final int MODE_CONDITIONS = 1;
    private static final int ROW_H = 21;
    private static final String LANG = "bookuicustomnpcsdictionary.";

    private static final class CondDraft {
        ConditionType type;
        String arg;

        CondDraft(ConditionType type, String arg) {
            this.type = type;
            this.arg = arg;
        }
    }

    private static final class FieldDraft {
        String text = "";
        String hint = "";
        final List<CondDraft> conditions = new ArrayList<>();
    }

    private final Screen parent;
    private final Consumer<LoreDef> onSave;
    private final FieldDraft[] drafts = new FieldDraft[LoreDef.COUNT];

    private int field = LoreDef.LOCATION;
    private int mode = MODE_TEXT;

    private MultiLineEditBox textBox;
    private EditBox hintBox;
    private final List<EditBox> argBoxes = new ArrayList<>();

    /** @param onSave receives the edited definition when the admin presses Save (the card framework stores it) */
    public LoreEditScreen(Screen parent, String entryName, LoreDef def, Consumer<LoreDef> onSave) {
        super(Component.translatable(LANG + "edit.title", entryName));
        this.parent = parent;
        this.onSave = onSave;
        for (int i = 0; i < LoreDef.COUNT; i++) {
            LoreField f = def.field(i);
            FieldDraft d = new FieldDraft();
            d.text = f.text();
            d.hint = f.hint();
            for (LoreCondition c : f.conditions()) {
                d.conditions.add(new CondDraft(c.type(), argOf(c)));
            }
            drafts[i] = d;
        }
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    // ------------------------------------------------------------------ widgets

    @Override
    protected void init() {
        argBoxes.clear();
        textBox = null;
        hintBox = null;
        int l = left();
        int t = top();
        FieldDraft draft = drafts[field];

        for (int i = 0; i < LoreDef.COUNT; i++) {
            final int index = i;
            Button b = Button.builder(Component.translatable(LANG + "info.field." + i), btn -> switchField(index))
                    .bounds(l + 10 + i * 110, t + 18, 106, 18).build();
            b.active = i != field;
            addRenderableWidget(b);
        }
        for (int m = 0; m < 2; m++) {
            final int index = m;
            Button b = Button.builder(Component.translatable(LANG + (m == MODE_TEXT ? "edit.text" : "edit.conditions")),
                            btn -> switchMode(index))
                    .bounds(l + 10 + m * 165, t + 38, 160, 18).build();
            b.active = m != mode;
            addRenderableWidget(b);
        }

        if (mode == MODE_TEXT) {
            textBox = addRenderableWidget(new MultiLineEditBox(font, l + 10, t + 62, W - 20, 78,
                    Component.translatable(LANG + "edit.placeholder." + field), Component.empty()));
            textBox.setCharacterLimit(LoreDef.MAX_TEXT[field]);
            textBox.setValue(draft.text);

            hintBox = addRenderableWidget(new EditBox(font, l + 10, t + 156, W - 20, 18, Component.empty()));
            hintBox.setMaxLength(LoreDef.MAX_HINT);
            hintBox.setHint(Component.translatable(LANG + "edit.hint.placeholder"));
            hintBox.setValue(draft.hint);
        } else {
            for (int i = 0; i < draft.conditions.size(); i++) {
                final int index = i;
                CondDraft cond = draft.conditions.get(i);
                int y = t + 80 + i * ROW_H;

                addRenderableWidget(Button.builder(Component.translatable(LANG + "condition." + cond.type.name()),
                                btn -> {
                                    capture();
                                    int groupBefore = group(cond.type);
                                    cond.type = cond.type.next();
                                    if (group(cond.type) != groupBefore) {
                                        cond.arg = ""; // a quest id means nothing as a dialog id or a score
                                    }
                                    rebuildWidgets();
                                })
                        .bounds(l + 10, y, 124, 18).build());

                LoreRefPickerScreen.Kind kind = LoreRefPickerScreen.kindOf(cond.type);
                int valueWidth = W - 138 - 10 - 24;
                if (kind != null) {
                    // quest / dialog: choose from the existing ones, like in the CustomNPCs editor
                    addRenderableWidget(Button.builder(refLabel(kind, cond.arg), btn -> {
                                capture();
                                Minecraft.getInstance().setScreen(new LoreRefPickerScreen(this, kind,
                                        parseInt(cond.arg, -1), id -> cond.arg = Integer.toString(id)));
                            })
                            .bounds(l + 138, y, valueWidth, 18).build());
                    argBoxes.add(null); // keeps argBoxes aligned with the conditions list
                } else {
                    EditBox arg = addRenderableWidget(new EditBox(font, l + 138, y, valueWidth, 18, Component.empty()));
                    arg.setMaxLength(LoreDef.MAX_ARG);
                    arg.setHint(Component.translatable(LANG + "condition.hint." + cond.type.name()));
                    arg.setValue(cond.arg);
                    argBoxes.add(arg);
                }

                addRenderableWidget(Button.builder(Component.literal("X"), btn -> {
                            capture();
                            draft.conditions.remove(index);
                            rebuildWidgets();
                        })
                        .bounds(l + W - 10 - 20, y, 20, 18).build());
            }
            Button add = Button.builder(Component.translatable(LANG + "edit.add_condition"), btn -> {
                        capture();
                        draft.conditions.add(new CondDraft(ConditionType.QUEST_FINISHED, ""));
                        rebuildWidgets();
                    })
                    .bounds(l + W - 10 - 100, t + 59, 100, 16).build();
            add.active = draft.conditions.size() < LoreDef.MAX_CONDITIONS;
            addRenderableWidget(add);
        }

        addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.save"), btn -> save())
                .bounds(l + 10, t + H - 26, 100, 18).build());
        addRenderableWidget(Button.builder(Component.translatable(LANG + "edit.cancel"), btn -> onClose())
                .bounds(l + W - 10 - 100, t + H - 26, 100, 18).build());
    }

    private void switchField(int index) {
        capture();
        field = index;
        rebuildWidgets();
    }

    private void switchMode(int index) {
        capture();
        mode = index;
        rebuildWidgets();
    }

    /** Copies the visible widgets into the drafts. Call before every rebuild and before saving. */
    private void capture() {
        FieldDraft d = drafts[field];
        if (textBox != null) {
            d.text = textBox.getValue();
        }
        if (hintBox != null) {
            d.hint = hintBox.getValue();
        }
        for (int i = 0; i < argBoxes.size() && i < d.conditions.size(); i++) {
            EditBox box = argBoxes.get(i);
            if (box != null) {
                d.conditions.get(i).arg = box.getValue();
            }
        }
    }

    /** Condition types whose argument has the same meaning (so it can be kept when switching between them). */
    private static int group(ConditionType type) {
        return switch (type) {
            case DIALOG_READ -> 1;
            case QUEST_ACTIVE, QUEST_FINISHED -> 2;
            case SCORE -> 3;
            default -> 0;
        };
    }

    /** Text of the picker button: "#12 Quest title", or a call to choose one when nothing is selected yet. */
    private static Component refLabel(LoreRefPickerScreen.Kind kind, String arg) {
        int id = parseInt(arg, -1);
        if (id < 0) {
            return Component.translatable(LANG + (kind == LoreRefPickerScreen.Kind.QUEST ? "edit.pick_quest" : "edit.pick_dialog"));
        }
        String title = LoreRefPickerScreen.titleOf(kind, id);
        return title != null
                ? Component.literal("#" + id + " " + title)
                : Component.literal("#" + id + " ").append(Component.translatable(LANG + "edit.pick_missing")
                        .withStyle(ChatFormatting.RED));
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        capture();
        super.resize(minecraft, width, height);
    }

    // ------------------------------------------------------------------ save

    private void save() {
        capture();
        onSave.accept(toDef());
        onClose();
    }

    private LoreDef toDef() {
        List<LoreField> fields = new ArrayList<>(LoreDef.COUNT);
        for (FieldDraft d : drafts) {
            List<LoreCondition> conditions = new ArrayList<>();
            for (CondDraft c : d.conditions) {
                conditions.add(parse(c));
            }
            fields.add(new LoreField(d.text, d.hint, conditions));
        }
        return new LoreDef(fields).sanitized();
    }

    /** Editor row text for a condition: the number, or {@code objective:min} for SCORE. */
    private static String argOf(LoreCondition c) {
        return c.type() == ConditionType.SCORE ? c.text() + ":" + c.value() : Integer.toString(c.value());
    }

    private static LoreCondition parse(CondDraft c) {
        String arg = c.arg == null ? "" : c.arg.trim();
        if (c.type == ConditionType.SCORE) {
            int colon = arg.lastIndexOf(':');
            String objective = colon < 0 ? arg : arg.substring(0, colon);
            int min = colon < 0 ? 1 : parseInt(arg.substring(colon + 1), 1);
            return new LoreCondition(c.type, min, objective.trim());
        }
        return new LoreCondition(c.type, parseInt(arg, 0), "");
    }

    private static int parseInt(String s, int fallback) {
        try {
            return Math.max(0, Integer.parseInt(s.trim()));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    // ------------------------------------------------------------------ rendering

    /** Background is drawn in render(); skipping the vanilla one also avoids a second blur pass over the book screen. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int l = left();
        int t = top();
        g.fill(0, 0, width, height, 0xA0000000);
        g.fill(l - 1, t - 1, l + W + 1, t + H + 1, 0xFF555555);
        g.fill(l, t, l + W, t + H, 0xFF1E1E1E);

        // Highlight editable input areas before widgets so the fill does not cover text/caret.
        if (mode == MODE_TEXT) {
            drawInputBg(g, l + 10, t + 62, W - 20, 78, true);
            drawInputBg(g, l + 10, t + 156, W - 20, 18, true);
        } else {
            for (int i = 0; i < drafts[field].conditions.size(); i++) {
                CondDraft cond = drafts[field].conditions.get(i);
                int y = t + 80 + i * ROW_H;
                boolean editable = LoreRefPickerScreen.kindOf(cond.type) == null;
                drawInputBg(g, l + 138, y, W - 138 - 10 - 24, 18, editable);
            }
        }

        super.render(g, mouseX, mouseY, partialTick);

        g.drawString(font, title, l + 10, t + 6, 0xFFFFFF);

        // Clear separation between field tabs and mode tabs.
        g.fill(l + 8, t + 36, l + W - 8, t + 37, 0xFF4A4A4A);
        g.fill(l + 8, t + 58, l + W - 8, t + 59, 0xFF3A3A3A);
        drawTabMarker(g, l + 10 + field * 110, t + 18, 106);
        drawTabMarker(g, l + 10 + mode * 165, t + 38, 160);

        if (mode == MODE_TEXT) {
            g.drawString(font, Component.translatable(LANG + "edit.hint"), l + 10, t + 144, 0xB0B0B0);
        } else {
            g.drawString(font, font.plainSubstrByWidth(
                            Component.translatable(LANG + "edit.conditions.title").getString(), W - 130),
                    l + 10, t + 63, 0xB0B0B0);
            if (drafts[field].conditions.isEmpty()) {
                g.drawString(font, Component.translatable(LANG + "edit.no_conditions"), l + 10, t + 86, 0x808080);
            }
        }
    }

    private static void drawInputBg(GuiGraphics g, int x, int y, int w, int h, boolean editable) {
        // Keep the input background dark/default; mark availability only with the border.
        int border = editable ? 0xFFB0B0B0 : 0xFF8A3A3A;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, border);
        g.fill(x, y, x + w, y + h, 0xFF000000);
    }

    private static void drawTabMarker(GuiGraphics g, int x, int y, int w) {
        // 1px highlight, inset by 1px on left/right to avoid colliding with panel border.
        g.fill(x + 1, y + 17, x + w - 1, y + 18, 0xFFE0C080);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }
}
