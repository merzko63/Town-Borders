package ru.merzko63.townborders.commands;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.merzko63.townborders.TownBorders;
import ru.merzko63.townborders.models.Town;

public class TownCommand implements CommandExecutor {
    private final TownBorders plugin;

    public TownCommand(TownBorders plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) return true;
        Player player = (Player) sender;

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create":
                if (args.length < 2) {
                    player.sendMessage(ChatColor.RED + "/town create <название>");
                    return true;
                }
                String color = plugin.getConfig().getString("default-town-color", "#00FF00");
                if (plugin.getTownManager().createTown(player, args[1], color)) {
                    player.sendMessage(ChatColor.GREEN + "Город " + args[1] + " создан!");
                } else {
                    player.sendMessage(ChatColor.RED + "Не удалось создать город!");
                }
                break;

            case "claim":
                plugin.getTownManager().addChunk(player, player.getLocation().getChunk());
                player.sendMessage(ChatColor.GREEN + "Чанк добавлен к вашему городу!");
                break;

            case "unclaim":
                plugin.getTownManager().removeChunk(player, player.getLocation().getChunk());
                player.sendMessage(ChatColor.GREEN + "Чанк удалён из вашего города!");
                break;

            case "info":
                Town town = plugin.getTownManager().getTownByPlayer(player.getUniqueId());
                if (town == null) {
                    player.sendMessage(ChatColor.RED + "Вы не состоите в городе!");
                    return true;
                }
                player.sendMessage(ChatColor.GREEN + "=== " + town.getName() + " ===");
                player.sendMessage(ChatColor.GRAY + "Владелец: " + ChatColor.WHITE +
                        org.bukkit.Bukkit.getOfflinePlayer(town.getOwner()).getName());
                player.sendMessage(ChatColor.GRAY + "Чанков: " + ChatColor.WHITE + town.getChunks().size());
                break;

            default:
                sendHelp(player);
        }
        return true;
    }

    private void sendHelp(Player player) {
        player.sendMessage(ChatColor.GOLD + "=== TownBorders Commands ===");
        player.sendMessage(ChatColor.YELLOW + "/town create <name> " + ChatColor.GRAY + "- создать город");
        player.sendMessage(ChatColor.YELLOW + "/town claim " + ChatColor.GRAY + "- занять чанк");
        player.sendMessage(ChatColor.YELLOW + "/town unclaim " + ChatColor.GRAY + "- удалить чанк");
        player.sendMessage(ChatColor.YELLOW + "/town info " + ChatColor.GRAY + "- инфо о городе");
    }
}