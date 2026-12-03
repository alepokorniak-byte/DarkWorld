package pl.darkworld;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import net.kyori.adventure.text.minimessage.MiniMessage;

/** Wrzucenie diamentu do rzeki tworzy portal. */
public final class DiamondListener implements Listener {

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final int MAX_TRACK_TICKS = 600; // 30 s

    private final DarkWorldPlugin plugin;

    public DiamondListener(DarkWorldPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        Item item = event.getItemDrop();
        if (item.getItemStack().getType() != Material.DIAMOND) return;

        Player player = event.getPlayer();
        if (!player.hasPermission("darkworld.create")) return;

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                ticks += 5;
                if (!item.isValid()
                        || item.getItemStack().getType() != Material.DIAMOND
                        || ticks > MAX_TRACK_TICKS) {
                    cancel();
                    return;
                }
                if (!item.isInWater()) return;

                Block block = item.getLocation().getBlock();
                if (block.getType() != Material.WATER) return;

                boolean requireRiver = plugin.getConfig().getBoolean("require-river", true);
                if (requireRiver && !isRiver(block.getBiome())) {
                    player.sendActionBar(MM.deserialize("<gray>To nie rzeka, diament nic tu nie zrobi."));
                    cancel();
                    return;
                }

                if (createPortal(block, item, player)) {
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 5L, 5L);
    }

    private boolean isRiver(Biome biome) {
        return biome.equals(Biome.RIVER) || biome.equals(Biome.FROZEN_RIVER);
    }

    private boolean createPortal(Block start, Item item, Player player) {
        World world = start.getWorld();
        int cx = start.getX();
        int cz = start.getZ();

        // Powierzchnia wody nad diamentem
        int y = start.getY();
        while (world.getBlockAt(cx, y + 1, cz).getType() == Material.WATER) {
            y++;
        }

        int radius = Math.max(1, plugin.getConfig().getInt("portal-radius", 1));

        // Nie twórz portalu na portalu
        Portal near = plugin.registry().findNear(item.getLocation(), radius * 2 + 2);
        if (near != null && near.y() == y) return false;

        int placed = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                Block b = world.getBlockAt(cx + dx, y, cz + dz);
                if (b.getType() == Material.WATER) {
                    b.setType(Material.END_PORTAL, false);
                    placed++;
                }
            }
        }
        if (placed == 0) return false;

        plugin.registry().add(new Portal(world.getName(), cx, y, cz, radius, false));

        if (plugin.getConfig().getBoolean("consume-diamond", true)) {
            ItemStack stack = item.getItemStack();
            if (stack.getAmount() > 1) {
                stack.setAmount(stack.getAmount() - 1);
                item.setItemStack(stack);
            } else {
                item.remove();
            }
        }

        var center = new org.bukkit.Location(world, cx + 0.5, y + 0.5, cz + 0.5);
        world.playSound(center, Sound.BLOCK_END_PORTAL_SPAWN, SoundCategory.BLOCKS, 1f, 1f);
        world.spawnParticle(Particle.PORTAL, center, 120, radius, 0.5, radius, 0.5);
        player.sendMessage(MM.deserialize("<dark_purple>✦ <light_purple>Diament zniknął w nurcie, a woda zrobiła się czarna..."));
        return true;
    }
}
