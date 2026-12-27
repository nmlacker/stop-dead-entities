package local.stopdeadentities;

import java.util.Comparator;
import java.util.function.Consumer;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

public final class ConfigScreen {
    private ConfigScreen() {}

    private static Component text(String key) {
        return Component.translatable("stopdeadentities." + key);
    }

    private static void toggle(ConfigCategory category, ConfigEntryBuilder entries, String key, boolean value, boolean def, Consumer<Boolean> save) {
        category.addEntry(entries.startBooleanToggle(text(key), value).setDefaultValue(def)
            .setTooltip(text(key + ".tip")).setSaveConsumer(save).build());
    }

    private static void slider(ConfigCategory category, ConfigEntryBuilder entries, String key, int value, int min, int max, int def, Consumer<Integer> save) {
        category.addEntry(entries.startIntSlider(text(key), value, min, max).setDefaultValue(def)
            .setTextGetter(ticks -> Component.translatable("stopdeadentities.ticks", ticks, ticks * 50))
            .setTooltip(text(key + ".tip")).setSaveConsumer(save).build());
    }

    public static Screen create(Screen parent) {
        Config c = Config.get();
        Config d = new Config();
        ConfigBuilder builder = ConfigBuilder.create().setParentScreen(parent).setTitle(text("title")).setSavingRunnable(c::save);
        ConfigEntryBuilder e = builder.entryBuilder();

        ConfigCategory main = builder.getOrCreateCategory(text("general"));
        toggle(main, e, "enabled", c.enabled, d.enabled, v -> c.enabled = v);
        toggle(main, e, "clickThrough", c.clickThrough, d.clickThrough, v -> c.clickThrough = v);
        main.addEntry(e.startEnumSelector(text("visual"), Config.Visual.class, c.visual).setDefaultValue(d.visual)
            .setEnumNameProvider(v -> text("visual." + v.name())).setTooltip(text("visual.tip")).setSaveConsumer(v -> c.visual = v).build());
        slider(main, e, "fadeDelay", c.fadeDelayTicks, 0, 19, d.fadeDelayTicks, v -> c.fadeDelayTicks = v);
        slider(main, e, "fadeDuration", c.fadeDurationTicks, 1, 20, d.fadeDurationTicks, v -> c.fadeDurationTicks = v);
        main.addEntry(e.startEnumSelector(text("fadeCurve"), Config.Curve.class, c.fadeCurve).setDefaultValue(d.fadeCurve)
            .setEnumNameProvider(v -> text("fadeCurve." + v.name())).setSaveConsumer(v -> c.fadeCurve = v).build());
        toggle(main, e, "removeTipOver", c.removeTipOver, d.removeTipOver, v -> c.removeTipOver = v);
        toggle(main, e, "removeRedTint", c.removeRedTint, d.removeRedTint, v -> c.removeRedTint = v);
        toggle(main, e, "removePoof", c.removePoofParticles, d.removePoofParticles, v -> c.removePoofParticles = v);

        ConfigCategory sound = builder.getOrCreateCategory(text("sounds"));
        toggle(sound, e, "fadeSounds", c.fadeSounds, d.fadeSounds, v -> c.fadeSounds = v);
        slider(sound, e, "soundFade", c.soundFadeTicks, 0, 100, d.soundFadeTicks, v -> c.soundFadeTicks = v);
        toggle(sound, e, "soundPitch", c.soundPitchDrop, d.soundPitchDrop, v -> c.soundPitchDrop = v);

        ConfigCategory filter = builder.getOrCreateCategory(text("entityList"));
        filter.addEntry(e.startEnumSelector(text("listMode"), Config.ListMode.class, c.entityListMode).setDefaultValue(d.entityListMode)
            .setEnumNameProvider(v -> text("listMode." + v.name())).setTooltip(text("listMode.tip")).setSaveConsumer(v -> c.entityListMode = v).build());
        toggle(filter, e, "affectPlayers", c.affectPlayers, d.affectPlayers, v -> c.affectPlayers = v);
        toggle(filter, e, "affectBosses", c.affectBosses, d.affectBosses, v -> c.affectBosses = v);
        BuiltInRegistries.ENTITY_TYPE.stream().filter(DefaultAttributes::hasSupplier) // living entities only
            .sorted(Comparator.comparing(type -> type.getDescription().getString(), String.CASE_INSENSITIVE_ORDER))
            .forEach(type -> {
                String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
                filter.addEntry(e.startBooleanToggle(type.getDescription(), c.entityList.contains(id)).setDefaultValue(false)
                    .setYesNoTextSupplier(on -> text(on ? "listed" : "notListed").copy().withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY))
                    .setTooltip(Component.literal(id))
                    .setSaveConsumer(on -> { if (on) c.entityList.add(id); else c.entityList.remove(id); }).build());
            });
        return builder.build();
    }
}
