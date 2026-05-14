package ru.merzko63.townborders.commands;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.merzko63.townborders.TownBorders;
import ru.merzko63.townborders.models.Town;

public class TownAdminCommand implements CommandExecutor {
    private final TownBorders plugin;

    public TownAdminCommand(TownBorders plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("townborders.admin")) {
            sender.sendMessage(ChatColor.RED + "Нет прав");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "addchunk":
                if (!(sender instanceof Player)) return true;
                Player player = (Player) sender;
                if (args.length < 2) {
                    player.sendMessage(ChatColor.RED + "/townadmin addchunk <город>");
                    return true;
                }
                Town town = plugin.getTownManager().getTownByName(args[1]);
                if (town != null) {
                    String chunkKey = player.getLocation().getChunk().getWorld().getName() + ";" +
                            player.getLocation().getChunk().getX() + ";" +
                            player.getLocation().getChunk().getZ();
                    town.addChunk(chunkKey);
                    plugin.getDatabaseManager().saveChunks(town).thenRun(() ->
                            plugin.getDynmap().updateTownMarkers(town));
                    player.sendMessage(ChatColor.GREEN + "Чанк добавлен городу " + town.getName());
                } else {
                    player.sendMessage(ChatColor.RED + "Город не найден");
                }
                break;

            case "delete":
                if (args.length < 2) return true;
                Town delTown = plugin.getTownManager().getTownByName(args[1]);
                if (delTown != null) {
                    plugin.getTownManager().deleteTown(delTown);
                    sender.sendMessage(ChatColor.GREEN + "Город удалён");
                } else {
                    sender.sendMessage(ChatColor.RED + "Город не найден");
                }
                break;

            case "reload":
                plugin.reloadConfig();
                plugin.getTownManager().reload();
                sender.sendMessage(ChatColor.GREEN + "Перезагружено");
                break;

            default:
                sendHelp(sender);
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "=== TownAdmin Commands ===");
        sender.sendMessage(ChatColor.YELLOW + "/townadmin addchunk <город> " + ChatColor.GRAY + "- добавить чанк");
        sender.sendMessage(ChatColor.YELLOW + "/townadmin delete <город> " + ChatColor.GRAY + "- удалить город");
        sender.sendMessage(ChatColor.YELLOW + "/townadmin reload " + ChatColor.GRAY + "- перезагрузка");
    }
}