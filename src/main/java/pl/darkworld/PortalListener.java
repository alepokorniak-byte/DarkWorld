package pl.darkworld;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PortalListener implements Listener {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final DarkWorldPlugin plugin;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public PortalListener(DarkWorldPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock()) return;

        Player player = event.getPlayer();
        Portal portal = plugin.registry().findAt(event.getTo());
        if (portal == null) return;
        if (!player.hasPermission("darkworld.use")) return;

        long now = System.currentTimeMillis();
        long cooldownMs = plugin.getConfig().getLong("cooldown-seconds", 3) * 1000L;
        Long last = cooldowns.get(player.getUniqueId());
        if (last != null && now - last < cooldownMs) return;
        cooldowns.put(player.getUniqueId(), now);

        if (portal.exit()) {
            leave(player);
        } else {
            enter(player, event.getFrom());
        }
    }

    private void enter(Player player, Location origin) {
        World dark = plugin.darkWorld().world();
        if (dark == null) {
            player.sendMessage(MM.deserialize("<red>Ciemny świat jest niedostępny."));
            return;
        }
        saveOrigin(player, origin);
        teleport(player, plugin.darkWorld().spawn(), "<dark_purple>✦ Wchodzisz w ciemność...");
    }

    private void leave(Player player) {
        Location target = loadOrigin(player);
        if (target == null) {
            target = Bukkit.getWorlds().get(0).getSpawnLocation();
        }
        teleport(player, target, "<green>✦ Wracasz do świata żywych.");
    }

    private void teleport(Player player, Location dest, String message) {
        Location from = player.getLocation();
        from.getWorld().playSound(from, Sound.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1f, 0.7f);
        player.teleportAsync(dest, PlayerTeleportEvent.TeleportCause.PLUGIN).thenAccept(ok -> {
            if (!ok) return;
            Bukkit.getScheduler().runTask(plugin, () -> {
                dest.getWorld().playSound(dest, Sound.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1f, 1.1f);
                player.sendActionBar(MM.deserialize(message));
            });
        });
    }

    // --- Blokujemy wbudowaną teleportację do Endu dla naszych portali ---

    @EventHandler
    public void onPlayerPortal(PlayerPortalEvent event) {
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.END_PORTAL
                && plugin.registry().findAt(event.getFrom()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onEntityPortal(EntityPortalEvent event) {
        if (plugin.registry().findAt(event.getFrom()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cooldowns.remove(event.getPlayer().getUniqueId());
    }

    // --- Zapamiętywanie miejsca, z którego gracz wszedł ---

    private void saveOrigin(Player player, Location loc) {
        String s = String.join(";",
                loc.getWorld().getName(),
                String.valueOf(loc.getX()), String.valueOf(loc.getY()), String.valueOf(loc.getZ()),
                String.valueOf(loc.getYaw()), String.valueOf(loc.getPitch()));
        player.getPersistentDataContainer().set(plugin.originKey(), PersistentDataType.STRING, s);
    }

    private Location loadOrigin(Player player) {
        String s = player.getPersistentDataContainer().get(plugin.originKey(), PersistentDataType.STRING);
        if (s == null) return null;
        String[] a = s.split(";");
        if (a.length != 6) return null;
        World w = Bukkit.getWorld(a[0]);
        if (w == null) return null;
        try {
            return new Location(w,
                    Double.parseDouble(a[1]), Double.parseDouble(a[2]), Double.parseDouble(a[3]),
                    Float.parseFloat(a[4]), Float.parseFloat(a[5]));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
