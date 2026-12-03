package pl.darkworld;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public final class DarkWorldCommand implements CommandExecutor, TabCompleter {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final DarkWorldPlugin plugin;

    public DarkWorldCommand(DarkWorldPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            msg(sender, "<gold>/" + label + " <white>tp | remove | reload");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "tp" -> {
                if (!(sender instanceof Player p)) {
                    msg(sender, "<red>Tylko dla graczy.");
                    return true;
                }
                if (plugin.darkWorld().world() == null) {
                    msg(p, "<red>Ciemny świat nie jest załadowany.");
                    return true;
                }
                p.teleportAsync(plugin.darkWorld().spawn());
            }
            case "remove" -> {
                if (!(sender instanceof Player p)) {
                    msg(sender, "<red>Tylko dla graczy.");
                    return true;
                }
                Portal portal = plugin.registry().findNear(p.getLocation(), 6);
                if (portal == null) {
                    msg(p, "<red>Nie ma portalu w promieniu 6 bloków.");
                    return true;
                }
                var world = p.getWorld();
                for (int dx = -portal.radius(); dx <= portal.radius(); dx++) {
                    for (int dz = -portal.radius(); dz <= portal.radius(); dz++) {
                        Block b = world.getBlockAt(portal.x() + dx, portal.y(), portal.z() + dz);
                        if (b.getType() == Material.END_PORTAL) b.setType(Material.WATER, false);
                    }
                }
                plugin.registry().remove(portal);
                msg(p, "<green>Usunięto portal.");
            }
            case "reload" -> {
                plugin.reloadConfig();
                plugin.registry().load();
                plugin.darkWorld().setup();
                msg(sender, "<green>Przeładowano.");
            }
            default -> msg(sender, "<red>Nieznana podkomenda.");
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("tp", "remove", "reload").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        return List.of();
    }

    private void msg(CommandSender s, String mini) {
        s.sendMessage(MM.deserialize(mini));
    }
}
