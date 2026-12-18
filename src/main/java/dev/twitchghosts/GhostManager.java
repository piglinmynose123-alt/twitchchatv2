package dev.twitchghosts;

import com.mojang.math.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Spawns client-side only text_display entities (nobody else sees them, no server needed)
 * and makes them drift upward, wobble, and fade out like ghosts.
 */
public final class GhostManager {
    private static final int FAKE_ID_BASE = 1_900_000_000;
    private static final int FADE_TICKS = 40;
    private static final int BASE_OPACITY = 215;
    private static final List<Ghost> GHOSTS = new ArrayList<>();
    private static int idCounter = 0;

    private static final class Ghost {
        Display.TextDisplay entity;
        ClientLevel level;
        double bx, by, bz;
        int age;
        int life;
        float phase;
        int lastOpacity = BASE_OPACITY;
    }

    private GhostManager() {}

    public static void spawn(String name, int nameColor, String message) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) return;

        Config cfg = Config.get();
        ThreadLocalRandom rnd = ThreadLocalRandom.current();

        if (message.length() > 200) message = message.substring(0, 199) + "\u2026";

        Component text = Component.literal("~ ").withStyle(s -> s.withColor(0x9FB8D0))
            .append(Component.literal(name).withStyle(s -> s.withColor(nameColor)))
            .append(Component.literal(" ~\n").withStyle(s -> s.withColor(0x9FB8D0)))
            .append(Component.literal(message).withStyle(s -> s.withColor(0xEAF6FF)));

        // random spot in a cone in front of the player
        Vec3 eye = player.getEyePosition();
        double yaw = Math.toRadians(player.getYRot() + rnd.nextDouble(-60, 60));
        double dist = 3.0 + rnd.nextDouble() * 3.5;
        double x = eye.x + (-Math.sin(yaw)) * dist;
        double z = eye.z + Math.cos(yaw) * dist;
        double y = eye.y - 0.8 + rnd.nextDouble() * 2.2;

        Display.TextDisplay e = new Display.TextDisplay(EntityType.TEXT_DISPLAY, level);
        e.setId(FAKE_ID_BASE + (idCounter++ & 0xFFFFF));
        e.setPos(x, y, z);
        e.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        e.setText(text);
        e.setLineWidth(220);
        e.setBackgroundColor(0x30101828);
        e.setTextOpacity((byte) BASE_OPACITY);
        e.setBrightnessOverride(Brightness.FULL_BRIGHT);
        float s = cfg.scale;
        e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(s, s, s), new Quaternionf()));
        level.addEntity(e);

        Ghost g = new Ghost();
        g.entity = e;
        g.level = level;
        g.bx = x;
        g.by = y;
        g.bz = z;
        g.life = Math.max(40, cfg.lifetimeSeconds * 20);
        g.phase = rnd.nextFloat() * 6.28f;
        GHOSTS.add(g);

        while (GHOSTS.size() > Math.max(1, cfg.maxGhosts)) {
            GHOSTS.remove(0).entity.discard();
        }
    }

    public static void tick(Minecraft mc) {
        if (GHOSTS.isEmpty()) return;
        Iterator<Ghost> it = GHOSTS.iterator();
        while (it.hasNext()) {
            Ghost g = it.next();
            if (mc.level == null || g.level != mc.level || g.entity.isRemoved()) {
                g.entity.discard();
                it.remove();
                continue;
            }
            g.age++;
            if (g.age >= g.life) {
                g.entity.discard();
                it.remove();
                continue;
            }
            double wx = Math.sin(g.age * 0.08 + g.phase) * 0.25;
            double wz = Math.cos(g.age * 0.06 + g.phase) * 0.25;
            double rise = g.age * 0.012 + Math.sin(g.age * 0.12 + g.phase) * 0.06;
            g.entity.setPos(g.bx + wx, g.by + rise, g.bz + wz);

            int remaining = g.life - g.age;
            if (remaining < FADE_TICKS) {
                int op = Math.max(26, BASE_OPACITY * remaining / FADE_TICKS);
                if (op != g.lastOpacity) {
                    g.lastOpacity = op;
                    g.entity.setTextOpacity((byte) op);
                }
            }
        }
    }

    public static void clear() {
        for (Ghost g : GHOSTS) g.entity.discard();
        GHOSTS.clear();
    }
}
