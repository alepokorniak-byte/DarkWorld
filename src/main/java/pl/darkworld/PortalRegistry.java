package pl.darkworld;

import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PortalRegistry {

    private final DarkWorldPlugin plugin;
    private final File file;
    private final List<Portal> portals = new ArrayList<>();
    /** Portal powrotny w ciemnym świecie (budowany przy starcie, nie zapisywany). */
    private Portal exit;

    public PortalRegistry(DarkWorldPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "portals.yml");
    }

    public void load() {
        portals.clear();
        if (!file.exists()) return;
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(file);
        for (Map<?, ?> m : yml.getMapList("portals")) {
            try {
                portals.add(new Portal(
                        (String) m.get("world"),
                        ((Number) m.get("x")).intValue(),
                        ((Number) m.get("y")).intValue(),
                        ((Number) m.get("z")).intValue(),
                        ((Number) m.get("radius")).intValue(),
                        false));
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Pominięto uszkodzony wpis portalu: " + m);
            }
        }
    }

    public void save() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Portal p : portals) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("world", p.world());
            m.put("x", p.x());
            m.put("y", p.y());
            m.put("z", p.z());
            m.put("radius", p.radius());
            list.add(m);
        }
        YamlConfiguration yml = new YamlConfiguration();
        yml.set("portals", list);
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Nie udało się zapisać portals.yml: " + e.getMessage());
        }
    }

    public void setExit(Portal exit) { this.exit = exit; }

    public void add(Portal p) {
        portals.add(p);
        save();
    }

    public void remove(Portal p) {
        portals.remove(p);
        save();
    }

    public Portal findAt(Location loc) {
        if (exit != null && exit.contains(loc)) return exit;
        for (Portal p : portals) {
            if (p.contains(loc)) return p;
        }
        return null;
    }

    /** Najbliższy portal (bez powrotnego) w podanej odległości w poziomie. */
    public Portal findNear(Location loc, double maxDistance) {
        Portal best = null;
        double bestDist = maxDistance * maxDistance;
        for (Portal p : portals) {
            if (loc.getWorld() == null || !loc.getWorld().getName().equals(p.world())) continue;
            double dx = loc.getX() - (p.x() + 0.5);
            double dz = loc.getZ() - (p.z() + 0.5);
            double d = dx * dx + dz * dz;
            if (d <= bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }
}
