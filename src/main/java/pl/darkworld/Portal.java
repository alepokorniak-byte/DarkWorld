package pl.darkworld;

import org.bukkit.Location;

/**
 * Kwadratowy portal z bloków END_PORTAL na wysokości y.
 * exit = true oznacza portal powrotny w ciemnym świecie.
 */
public record Portal(String world, int x, int y, int z, int radius, boolean exit) {

    /** Gracz stoi w portalu albo tuż nad/pod nim (np. płynie w wodzie). */
    public boolean contains(Location loc) {
        if (loc.getWorld() == null || !loc.getWorld().getName().equals(world)) return false;
        int by = loc.getBlockY();
        return by >= y - 1 && by <= y
                && Math.abs(loc.getBlockX() - x) <= radius
                && Math.abs(loc.getBlockZ() - z) <= radius;
    }
}
