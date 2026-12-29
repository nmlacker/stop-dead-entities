package local.sdetest;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Callable;
import local.sdetest.mixin.MinecraftAccessor;
import local.stopdeadentities.*;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.*;

/** Drives a real game through every mode, then quits. Results go to sdetest/results.txt. */
public final class TestMod implements ClientModInitializer {
    private final Minecraft mc = Minecraft.getInstance();
    private final Path out = Path.of("sdetest");
    private final List<String> results = new ArrayList<>();
    private final List<SoundInstance> sounds = Collections.synchronizedList(new ArrayList<>());

    @Override public void onInitializeClient() {
        Thread t = new Thread(() -> {
            try { Files.createDirectories(out); run(); }
            catch (Throwable e) { log("FAIL harness: " + e); e.printStackTrace(); }
            finally {
                try { Files.write(out.resolve("results.txt"), results); } catch (Exception e) { e.printStackTrace(); }
                Minecraft.getInstance().execute(Minecraft.getInstance()::stop);
            }
        }, "sdetest");
        t.setDaemon(true); t.start();
    }

    /** Some mods hide the loading overlay early, so also ask for something that only exists once models are loaded. */
    private boolean loaded() {
        if (mc().getOverlay() != null || mc().screen == null) return false;
        return mc().getModelManager().getMissingBlockStateModel() != null;
    }
    private Minecraft mc() { return Minecraft.getInstance(); }
    private <T> T on(Callable<T> c) {
        return mc().submit(() -> { try { return c.call(); } catch (Exception e) { throw new RuntimeException(e); } }).join();
    }
    private void log(String s) { results.add(s); System.out.println("[sdetest] " + s); }
    private void check(String name, boolean ok, Object detail) { log((ok ? "PASS " : "FAIL ") + name + "  [" + detail + "]"); }
    private void ticks(int n) throws Exception { Thread.sleep(n * 50L); }
    private void await(String what, Callable<Boolean> c, int seconds) throws Exception {
        for (int i = 0; i < seconds * 20; i++) { if (on(c)) return; Thread.sleep(50); }
        throw new IllegalStateException("timed out: " + what);
    }
    private void cmd(String c) {
        var s = mc().getSingleplayerServer();
        s.submit(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c)).join();
    }
    private Entity tagged(String name) {
        for (Entity e : mc().level.entitiesForRendering()) if (e.getCustomName() != null && e.getCustomName().getString().equals(name)) return e;
        return null;
    }
    private float serverHealth(String name) {
        var s = mc().getSingleplayerServer();
        return s.submit(() -> {
            for (Entity e : s.overworld().getAllEntities()) if (e.getCustomName() != null && e.getCustomName().getString().equals(name)) return ((LivingEntity) e).getHealth();
            return -1F;
        }).join();
    }
    private void shot(String name) throws Exception {
        on(() -> { Screenshot.takeScreenshot(mc().getMainRenderTarget(), img -> { try (img) { img.writeToFile(out.resolve(name + ".png")); } catch (Exception e) { e.printStackTrace(); } }); return null; });
        Thread.sleep(400);
    }
    private void summon(String type, double x, double z, String name, String extra) {
        cmd("summon " + type + " " + x + " -60 " + z + " {NoAI:1b,PersistenceRequired:1b,Silent:0b,Rotation:[180f,0f],CustomName:\"" + name + "\"" + extra + "}");
    }
    private void clear() throws Exception { cmd("tick unfreeze"); cmd("kill @e[type=!player]"); ticks(26); cmd("kill @e[type=!player]"); ticks(4); }

    private void run() throws Exception {
        while (mc() == null) Thread.sleep(200);
        for (int i = 0; ; i++) { // wait for loading to finish; any first-run screen is replaced
            Thread.sleep(500);
            if (on(this::loaded)) break;
            if (i > 60) throw new IllegalStateException("never reached the title");
        }
        on(() -> { mc().options.pauseOnLostFocus = false; mc().setScreen(new TitleScreen()); return null; });
        ticks(20);
        on(() -> { mc().createWorldOpenFlows().createFreshLevel("sde" + System.currentTimeMillis(),
            new LevelSettings("sde", GameType.SURVIVAL, false, Difficulty.NORMAL, true, new net.minecraft.world.level.gamerules.GameRules(WorldDataConfiguration.DEFAULT.enabledFeatures()), WorldDataConfiguration.DEFAULT),
            new WorldOptions(1, false, false), WorldPresets::createFlatWorldDimensions, new TitleScreen()); return null; });
        await("world", () -> mc().level != null && mc().player != null && mc().getSingleplayerServer() != null, 90);
        ticks(60);
        on(() -> { mc().setScreen(null); mc().getSoundManager().addListener((s, e, r) -> sounds.add(s)); return null; });
        for (String c : new String[]{"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "gamerule mob_drops false", "time set 6000", "tp @a 0.5 -60 0.5 0 5", "effect give @a resistance infinite 5 true"}) cmd(c);
        ticks(20); clear();

        if (System.getProperty("sde.part", "").equals("r")) { entityList(); screen(); log("done"); return; }
        String part = System.getProperty("sde.part", "");
        if (!part.equals("b")) { targeting(); spear(); }
        if (part.isEmpty()) entityList();
        if (!part.equals("a")) { filters(); visuals(); particles(); sounds(); screen(); }
        log("done");
    }

    private Config cfg(Config.Visual v, boolean click) {
        Config c = Config.get(); c.enabled = true; c.visual = v; c.clickThrough = click; c.fadeDelayTicks = 0; c.fadeDurationTicks = 20;
        c.fadeCurve = Config.Curve.LINEAR; c.removeTipOver = c.removeRedTint = c.removePoofParticles = false; c.affectBosses = false; c.affectPlayers = true; c.entityList.clear(); c.entityListMode = Config.ListMode.BLACKLIST;
        return c;
    }
    private String target() {
        return on(() -> { HitResult h = mc().player.raycastHitResult(1, mc().player);
            return h instanceof EntityHitResult e && e.getEntity().getCustomName() != null ? e.getEntity().getCustomName().getString() : String.valueOf(h.getType()); });
    }

    private void targeting() throws Exception {
        for (Config.Visual v : Config.Visual.values()) for (boolean click : new boolean[]{true, false}) {
            on(() -> cfg(v, click));
            summon("zombie", 0.5, 2.0, "front", ""); summon("husk", 0.5, 2.9, "back", "");
            await("spawn", () -> tagged("front") != null && tagged("back") != null, 5); ticks(12);
            String name = v + " clickThrough=" + click;
            String alive = target();
            check(name + ": live mob in front still targeted", alive.equals("front"), alive);
            cmd("damage @e[type=zombie,limit=1] 1000");
            await("dying", () -> tagged("front") instanceof LivingEntity l && l.isDeadOrDying(), 3);
            ticks(3);
            String dead = target(), want = click ? "back" : "front";
            float before = serverHealth("back");
            on(() -> { mc().hitResult = mc().player.raycastHitResult(1, mc().player); ((MinecraftAccessor) mc()).sde$startAttack(); return null; });
            boolean still = on(() -> tagged("front") != null);
            ticks(3);
            float after = serverHealth("back");
            check(name + ": target while dying", dead.equals(want), dead);
            check(name + ": real click " + (click ? "hurts" : "misses") + " the mob behind", still && (after < before) == click, before + " -> " + after + ", corpse present=" + still);
            clear();
        }
        on(() -> { cfg(Config.Visual.INSTANT, true).enabled = false; return null; });
        summon("zombie", 0.5, 2.0, "front", ""); summon("husk", 0.5, 2.9, "back", ""); ticks(15);
        cmd("damage @e[type=zombie,limit=1] 1000"); ticks(4);
        check("mod disabled: vanilla targeting", target().equals("front"), target());
        clear();
    }

    private void spear() throws Exception {
        cmd("item replace entity @a weapon.mainhand with iron_spear"); ticks(5);
        for (boolean click : new boolean[]{true, false}) {
            on(() -> cfg(Config.Visual.FADE, click));
            summon("zombie", 0.5, 3.4, "front", ""); summon("husk", 0.5, 4.2, "back", ""); ticks(15);
            String alive = target();
            cmd("damage @e[type=zombie,limit=1] 1000"); ticks(4);
            String t = target();
            check("spear clickThrough=" + click, alive.equals("front") && t.equals(click ? "back" : "front"), alive + " then " + t);
            clear();
        }
        cmd("clear @a");
    }

    private void filters() throws Exception {
        Config c = on(() -> cfg(Config.Visual.FADE, true));
        summon("creeper", 0.5, 4, "c", ""); summon("wither", 6, 12, "w", ""); ticks(12);
        cmd("damage @e[type=creeper,limit=1] 1000"); cmd("data modify entity @e[type=wither,limit=1] Health set value 0f"); ticks(3);
        on(() -> { Entity w = tagged("w"), k = tagged("c");
            check("dying creeper handled", StopDeadEntities.handles(k), k);
            c.entityList.add("minecraft:creeper"); check("excluded creeper left alone", !StopDeadEntities.handles(k), "");
            check("dying boss left alone by default", w instanceof LivingEntity l && l.isDeadOrDying() && !StopDeadEntities.handles(w), w);
            c.affectBosses = true; check("dying boss handled when enabled", StopDeadEntities.handles(w), "");
            check("live player not handled", !StopDeadEntities.handles(mc().player), ""); return null; });
        clear();
    }

    private void visuals() throws Exception {
        on(() -> { mc().options.hideGui = true; return null; });
        cmd("tp @a 0.5 -60 0.5 0 12"); 
        String gear = ",equipment:{head:{id:iron_helmet},chest:{id:diamond_chestplate,components:{enchantments:{protection:1}}},legs:{id:golden_leggings},feet:{id:iron_boots},mainhand:{id:diamond_sword,components:{enchantments:{sharpness:1}}},offhand:{id:shield}}";
        on(() -> cfg(Config.Visual.VANILLA, true));
        summon("zombie", 3.6, 5, "a", gear); summon("enderman", 1.9, 5, "b", ",carriedBlockState:{Name:\"minecraft:grass_block\"}");
        summon("spider", 0.0, 5, "s", ""); summon("mooshroom", -2.0, 5, "m", ""); summon("skeleton", -3.6, 5, "k", ",equipment:{mainhand:{id:bow}},Fire:400s");
        ticks(20); shot("0_alive");
        cmd("damage @e[type=!player,limit=1,name=a] 1000"); for (String n : "b s m k".split(" ")) cmd("damage @e[name=" + n + ",limit=1] 1000");
        ticks(2); cmd("tick freeze"); ticks(4);
        String[] names = {"a", "b", "s", "m", "k"};
        for (String n : names) on(() -> { if (tagged(n) instanceof LivingEntity l) l.deathTime = 10; else log("FAIL visual mob missing " + n); return null; });
        ticks(4); shot("1_vanilla_t10");
        on(() -> cfg(Config.Visual.FADE, true)); ticks(3); shot("2_fade_t10");
        on(() -> { Config c = cfg(Config.Visual.FADE, true); c.removeTipOver = c.removeRedTint = true; return null; }); ticks(3); shot("3_fade_upright_t10");
        for (String n : names) on(() -> { ((LivingEntity) tagged(n)).deathTime = 16; return null; });
        ticks(3); shot("4_fade_upright_t16");
        on(() -> cfg(Config.Visual.INSTANT, true)); ticks(3); shot("5_instant");
        on(() -> { LivingEntity l = (LivingEntity) tagged("a"); Config c = cfg(Config.Visual.FADE, true); StringBuilder sb = new StringBuilder();
            c.fadeDelayTicks = 5; c.fadeDurationTicks = 10;
            float[] want = {1, 1, .5F, 0}; int[] at = {0, 5, 10, 15}; boolean ok = true;
            for (int i = 0; i < 4; i++) { l.deathTime = at[i]; float o = StopDeadEntities.opacity(l, 1); sb.append(o).append(' '); ok &= Math.abs(o - want[i]) < 1e-4; }
            check("delay 5 + duration 10 timing", ok, sb);
            c.fadeDelayTicks = 15; c.fadeDurationTicks = 20; l.deathTime = 20; check("over-long fade still ends by tick 20", StopDeadEntities.opacity(l, 1) == 0, ""); return null; });
        on(() -> { mc().options.hideGui = false; return null; });
        clear(); cmd("tp @a 0.5 -60 0.5 0 5");
    }

    private void particles() throws Exception {
        int[] n = new int[2];
        for (int i = 0; i < 2; i++) {
            boolean remove = i == 1;
            on(() -> { cfg(Config.Visual.FADE, true).removePoofParticles = remove; mc().particleEngine.clearParticles(); return null; });
            summon("pig", 0.5, 4, "p", ""); ticks(10); cmd("damage @e[type=pig,limit=1] 1000");
            for (int t = 0; t < 40; t++) { Thread.sleep(50); n[i] = Math.max(n[i], Integer.parseInt(on(() -> mc().particleEngine.countParticles()).trim())); }
            clear();
        }
        check("poof particles removed only when asked", n[0] >= 15 && n[1] < 5, "normal=" + n[0] + " removed=" + n[1]);
    }

    private void sounds() throws Exception {
        for (boolean attached : new boolean[]{false, true}) {
            String kind = attached ? "attached sound: " : "positional sound: ";
            on(() -> { Config c = cfg(Config.Visual.FADE, true); c.fadeSounds = true; c.soundFadeTicks = 10; c.soundPitchDrop = true; return null; });
            summon("enderman", 0.5, 4, "e", ""); summon("enderman", 5, 8, "e2", ""); ticks(15); sounds.clear();
            var s = mc().getSingleplayerServer();
            s.submit(() -> { var l = s.overworld();
                if (attached) { for (Entity e : l.getAllEntities()) if (e.getCustomName() != null && e.getCustomName().getString().equals("e")) l.playSound(null, e, SoundEvents.ENDERMAN_STARE, SoundSource.HOSTILE, 1F, 1F); }
                else l.playSound(null, 0.5, -60, 4, SoundEvents.ENDERMAN_STARE, SoundSource.HOSTILE, 1F, 1F); }).join();
            ticks(6);
            List<SoundInstance> screams = List.copyOf(sounds).stream().filter(x -> x.getIdentifier().getPath().contains("stare")).toList();
            check(kind + "played once and tied to its mob", screams.size() == 1 && screams.getFirst() instanceof MobSound, screams);
            if (screams.isEmpty()) { clear(); continue; }
            SoundInstance scream = screams.getFirst();
            float v0 = on(scream::getVolume); boolean a0 = on(() -> mc().getSoundManager().isActive(scream));
            cmd("damage @e[name=e,limit=1] 1000"); ticks(6);
            float v1 = on(scream::getVolume), p1 = on(scream::getPitch); ticks(10);
            boolean a1 = on(() -> mc().getSoundManager().isActive(scream));
            check(kind + "fades then stops", a0 && v1 < v0 && v1 > 0 && p1 < 1 && !a1, "active " + a0 + " vol " + v0 + "->" + v1 + " pitch " + p1 + " active after " + a1);
            check(kind + "death sound untouched", List.copyOf(sounds).stream().anyMatch(x -> x.getIdentifier().getPath().contains("enderman.death") && !(x instanceof MobSound)), "");
            clear();
        }
    }

    /** Flips a switch and picks a mode in the real settings screen, saves, then reloads the file from disk. */
    private void choose(Config.ListMode mode, String entityName) throws Exception {
        on(() -> { mc().setScreen(ConfigScreen.create(null)); return null; }); ticks(4);
        on(() -> { var sc = (me.shedaniel.clothconfig2.gui.AbstractConfigScreen) mc().screen; int hits = 0;
            for (var list : sc.getCategorizedEntries().values()) for (var e : list) {
                boolean modeRow = e instanceof me.shedaniel.clothconfig2.gui.entries.EnumListEntry<?> m && m.getValue() instanceof Config.ListMode;
                boolean mobRow = e instanceof me.shedaniel.clothconfig2.gui.entries.BooleanListEntry && e.getFieldName().getString().equals(entityName);
                if (!modeRow && !mobRow) continue;
                hits++;
                if (modeRow && e.getValue() == mode) continue;
                var button = (net.minecraft.client.gui.components.Button) e.children().get(0);
                button.onPress(new net.minecraft.client.input.KeyEvent(257, 0, 0));
            }
            if (hits != 2) log("FAIL settings rows found: " + hits);
            sc.saveAll(false); mc().setScreen(null);
            var f = Config.class.getDeclaredField("instance"); f.setAccessible(true); f.set(null, null); return null; });
    }

    private void entityList() throws Exception {
        on(() -> { cfg(Config.Visual.FADE, true); return null; });
        for (Config.ListMode mode : Config.ListMode.values()) {
            on(() -> { Config.get().entityList.clear(); return null; });
            choose(mode, "Creeper");
            check(mode + " saved from the screen", on(() -> Config.get().entityListMode == mode && Config.get().entityList.equals(Set.of("minecraft:creeper"))), Config.get().entityList);
            boolean white = mode == Config.ListMode.WHITELIST;
            for (String type : new String[]{"creeper", "zombie"}) {
                boolean affected = type.equals("creeper") == white;
                summon(type, 0.5, 2.0, "front", ""); summon("husk", 0.5, 2.9, "back", ""); ticks(14);
                cmd("damage @e[type=" + type + ",limit=1] 1000"); ticks(5);
                String t = target(); float o = on(() -> StopDeadEntities.opacity((LivingEntity) tagged("front"), 1));
                check(mode + " [creeper]: " + type + (affected ? " affected" : " left alone"), t.equals(affected ? "back" : "front") && (o < 1) == affected, "target " + t + ", opacity " + o);
                clear();
            }
        }
        summon("wither", 6, 12, "w", ""); ticks(12); cmd("data modify entity @e[type=wither,limit=1] Health set value 0f"); ticks(3);
        on(() -> { Config c = Config.get(); c.affectBosses = false; boolean before = StopDeadEntities.handles(tagged("w")); c.entityList.add("minecraft:wither");
            check("WHITELIST decides bosses by itself", !before && StopDeadEntities.handles(tagged("w")), ""); return null; });
        clear();
        Path file = Path.of("config/stopdeadentities.json");
        Files.writeString(file, "{\"excludedEntities\": [\"Creeper\", \" iron golem \", \"minecraft:pig\", \"b@d\", null]}");
        on(() -> { var f = Config.class.getDeclaredField("instance"); f.setAccessible(true); f.set(null, null);
            check("hand-edited and older files are understood", Config.get().entityList.equals(Set.of("minecraft:creeper", "minecraft:iron_golem", "minecraft:pig")), Config.get().entityList); return null; });
    }

    private void screen() throws Exception {
        on(() -> { mc().setScreen(ConfigScreen.create(null)); return null; }); ticks(10); shot("6_settings");
        on(() -> { ((me.shedaniel.clothconfig2.gui.ClothConfigScreen) mc().screen).selectedCategoryIndex = 2; mc().screen.init(mc().getWindow().getGuiScaledWidth(), mc().getWindow().getGuiScaledHeight()); return null; }); ticks(6); shot("7_entity_list");
        on(() -> { mc().setScreen(com.terraformersmc.modmenu.api.ModMenuApi.createModsScreen(null)); return null; }); ticks(20); shot("8_modmenu");
        on(() -> { mc().setScreen(null); Config c = cfg(Config.Visual.INSTANT, false); c.save(); return null; });
        String json = Files.readString(Path.of("config/stopdeadentities.json"));
        check("settings saved", json.contains("\"visual\": \"INSTANT\"") && json.contains("\"clickThrough\": false"), "");
    }
}
