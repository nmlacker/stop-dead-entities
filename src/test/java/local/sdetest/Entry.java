package local.sdetest;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

/** Either runs the tests, or with -Dsde.part=load just loads the game and quits, which also works without the mod installed. */
public final class Entry implements ClientModInitializer {
    @Override public void onInitializeClient() {
        if (!System.getProperty("sde.part", "").equals("load")) { new TestMod().onInitializeClient(); return; }
        Thread t = new Thread(() -> {
            try { while (Minecraft.getInstance() == null) Thread.sleep(100); Thread.sleep(9000); } catch (InterruptedException e) { return; }
            Minecraft.getInstance().execute(Minecraft.getInstance()::stop);
        });
        t.setDaemon(true); t.start();
    }
}
