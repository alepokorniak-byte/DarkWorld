package pl.darkworld;

import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.block.Block;

/** Tworzy i pilnuje ciemnego świata. */
public final class DarkWorld {

    /** Środek portalu powrotnego względem punktu odrodzenia (0, 0). */
    private static final int EXIT_X = 6;
    private static final int EXIT_Z = 0;

    private final DarkWorldPlugin plugin;
    private World world;

    public DarkWorld(DarkWorldPlugin plugin) {
        this.plugin = plugin;
    }

    public World world() { return world; }

    public Location spawn() {
        return new Location(world, 0.5, FlatGrassGenerator.GRASS_Y + 1, 0.5, -90f, 0f);
    }

    public void setup() {
        String name = plugin.getConfig().getString("world-name", "dark_world");

        if (world == null) {
            WorldCreator creator = new WorldCreator(name)
                    .environment(World.Environment.NORMAL)
                    .generator(new FlatGrassGenerator())
                    .biomeProvider(new FlatGrassGenerator.PlainsOnly())
                    .generateStructures(false);
            world = creator.createWorld();
            if (world == null) {
                plugin.getLogger().severe("Nie udało się utworzyć świata " + name);
                return;
            }
        }

        applyDarkness();
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setStorm(false);
        world.setThundering(false);
        world.setSpawnLocation(0, FlatGrassGenerator.GRASS_Y + 1, 0);

        buildExitPad();
    }

    /** Zamraża czas na godzinie dającej zadaną ciemność. */
    public void applyDarkness() {
        if (world == null) return;
        int percent = plugin.getConfig().getInt("darkness-percent", 35);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setTime(timeForDarkness(percent));
    }

    /** Portal powrotny: 3x3 END_PORTAL na poziomie trawy, w ramce z obsydianu. */
    private void buildExitPad() {
        int y = FlatGrassGenerator.GRASS_Y;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                Block b = world.getBlockAt(EXIT_X + dx, y, EXIT_Z + dz);
                boolean inner = Math.max(Math.abs(dx), Math.abs(dz)) <= 1;
                b.setType(inner ? Material.END_PORTAL : Material.OBSIDIAN, false);
            }
        }
        plugin.registry().setExit(new Portal(world.getName(), EXIT_X, y, EXIT_Z, 1, true));
    }

    /**
     * Wyszukuje godzinę (tick), przy której jasność nieba jest najbliższa
     * (100 - percent)% jasności z południa. Wzór odwzorowuje ten z Minecrafta.
     */
    static long timeForDarkness(int percent) {
        double target = 1.0 - Math.max(0, Math.min(100, percent)) / 100.0;
        long best = 12000;
        double bestDiff = Double.MAX_VALUE;
        for (long t = 6000; t <= 18000; t++) {
            double diff = Math.abs(skyBrightness(t) - target);
            if (diff < bestDiff) {
                bestDiff = diff;
                best = t;
            }
        }
        return best;
    }

    private static double skyBrightness(long time) {
        double d0 = (time / 24000.0 - 0.25) % 1.0;
        if (d0 < 0) d0 += 1.0;
        double d1 = 0.5 - Math.cos(d0 * Math.PI) / 2.0;
        double angle = (d0 * 2.0 + d1) / 3.0;
        double dark = 1.0 - (Math.cos(angle * 2.0 * Math.PI) * 2.0 + 0.5);
        dark = Math.max(0.0, Math.min(1.0, dark));
        return (1.0 - dark) * 0.8 + 0.2;
    }
}
