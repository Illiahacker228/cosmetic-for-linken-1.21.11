package hornsmod;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    public static final List<String> ALL = List.of("horns", "crown", "hat", "feathers", "pumpkin", "fire", "bluefire", "hood", "wings", "headless", "noleg");
    private static final List<String> HEADWEAR = List.of("horns", "crown", "hat", "feathers", "pumpkin");
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("hornsmod.txt");
    private static final Set<String> on = new HashSet<>(List.of("horns", "fire", "hood", "wings"));

    public static boolean is(String name) { return on.contains(name); }

    public static void load() {
        try {
            if (Files.exists(FILE)) { on.clear(); on.addAll(Files.readAllLines(FILE)); }
        } catch (IOException ignored) { }
    }

    public static boolean toggle(String name) {
        boolean enable = !on.contains(name);
        if (enable && HEADWEAR.contains(name)) on.removeAll(HEADWEAR); // головной убор только один
        if (enable) on.add(name); else on.remove(name);
        try { Files.write(FILE, on); } catch (IOException ignored) { }
        return enable;
    }
}
