package ru.merzko63.townborders.models;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import ru.merzko63.townborders.TownBorders;

public class SignListener implements Listener {
    private final TownBorders plugin;

    public SignListener(TownBorders plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onSignCreate(SignChangeEvent event) {
        Player player = event.getPlayer();
        if (!player.hasPermission("townborders.create")) return;

        String line0 = event.getLine(0);
        if (line0 != null && (line0.equalsIgnoreCase("[City]") || line0.equalsIgnoreCase("[Town]"))) {
            String name = event.getLine(1);
            if (name != null && !name.isEmpty()) {
                Town town = plugin.getTownManager().getTownByName(name);
                if (town != null) {
                    event.setLine(0, ChatColor.GREEN + "[Город]");
                    event.setLine(1, ChatColor.GOLD + town.getName());
                    event.setLine(2, ChatColor.GRAY + "Территория города");
                    player.sendMessage(ChatColor.GREEN + "Табличка города установлена!");
                } else {
                    player.sendMessage(ChatColor.RED + "Город не найден!");
                    event.setCancelled(true);
                }
            }
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if (block == null) return;
        if (!(block.getState() instanceof Sign)) return;

        Sign sign = (Sign) block.getState();
        String name = ChatColor.stripColor(sign.getLine(1));
        Town town = plugin.getTownManager().getTownByName(name);

        if (town != null) {
            Player player = event.getPlayer();
            player.sendMessage(ChatColor.GREEN + "=== " + town.getName() + " ===");
            player.sendMessage(ChatColor.GRAY + "Владелец: " + ChatColor.WHITE +
                    Bukkit.getOfflinePlayer(town.getOwner()).getName());
            player.sendMessage(ChatColor.GRAY + "Чанков: " + ChatColor.WHITE + town.getChunks().size());
        }
    }
}