package cos;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;

public class Cosmetics implements ClientModInitializer {
    private final Properties config = new Properties();
    private int ticks;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("simplecosmetics.properties");
        try {
            if (!Files.exists(file)) {
                Files.writeString(file, "wings=true\nhalo=true\ncrown=false\nwingColor=FFFFFF\n");
            }
            try (Reader r = Files.newBufferedReader(file)) {
                config.clear();
                config.load(r);
            }
        } catch (IOException ignored) {
        }
    }

    private boolean on(String key) {
        return Boolean.parseBoolean(config.getProperty(key, "false").trim());
    }

    private void tick(Minecraft mc) {
        if (ticks++ % 40 == 0) load();
        var p = mc.player;
        if (p == null || mc.level == null || mc.isPaused() || p.isInvisible()) return;
        if (mc.options.getCameraType().isFirstPerson() || ticks % 3 != 0) return;

        double yaw = Math.toRadians(p.yBodyRot);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double top = p.getY() + p.getBbHeight();

        if (on("wings")) {
            int color;
            try {
                color = Integer.parseInt(config.getProperty("wingColor", "FFFFFF").trim(), 16);
            } catch (NumberFormatException e) {
                color = 0xFFFFFF;
            }
            var dust = new DustParticleOptions(color, 0.6f);
            double flap = 0.25 + 0.15 * Math.sin(ticks * 0.2);
            for (int i = 1; i <= 8; i++) {
                double side = i * 0.13;
                double upper = top - 0.6 + Math.sin(i / 8.0 * Math.PI) * 0.45;
                double lower = top - 1.1 + i * 0.04;
                double back = 0.25 + side * flap;
                for (double y = lower; y <= upper; y += 0.16) {
                    for (int s = -1; s <= 1; s += 2) {
                        mc.level.addParticle(dust,
                            p.getX() + rx * side * s - fx * back, y,
                            p.getZ() + rz * side * s - fz * back, 0, 0, 0);
                    }
                }
            }
        }
        if (on("halo")) ring(mc, p.getX(), top + 0.3, p.getZ(), 0.3, 0xFFE55C);
        if (on("crown")) {
            ring(mc, p.getX(), top + 0.02, p.getZ(), 0.3, 0xF5C428);
            var gem = new DustParticleOptions(0xD2213C, 0.6f);
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2 + yaw;
                mc.level.addParticle(gem, p.getX() + Math.cos(a) * 0.3, top + 0.18,
                    p.getZ() + Math.sin(a) * 0.3, 0, 0, 0);
            }
        }
    }

    private void ring(Minecraft mc, double x, double y, double z, double radius, int color) {
        var dust = new DustParticleOptions(color, 0.5f);
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            mc.level.addParticle(dust, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius, 0, 0, 0);
        }
    }
}
