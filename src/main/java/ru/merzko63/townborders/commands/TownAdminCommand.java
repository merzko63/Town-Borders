package ru.merzko63.townborders.commands;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.merzko63.townborders.TownBorders;
import ru.merzko63.townborders.models.Town;

import java.util.ArrayList;
import java.util.List;

public class TownAdminCommand implements CommandExecutor {
    private final TownBorders plugin;

    public TownAdminCommand(TownBorders plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("townborders.admin")) {
            sender.sendMessage(ChatColor.RED + plugin.getMessage("no_permission"));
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
                    player.sendMessage("§c/townadmin addchunk <town>");
                    return true;
                }
                Town town = plugin.getTownManager().getTownByName(args[1]);
                if (town != null) {
                    String chunkKey = player.getLocation().getChunk().getWorld().getName() + ";" +
                            player.getLocation().getChunk().getX() + ";" +
                            player.getLocation().getChunk().getZ();
                    town.addChunk(chunkKey);
                    plugin.getDatabaseManager().saveChunks(town).thenRun(() ->
                            plugin.getDynmap().addChunkMarker(town, chunkKey));
                    player.sendMessage(ChatColor.GREEN + plugin.getMessage("admin_chunk_added", town.getName()));
                } else {
                    player.sendMessage(ChatColor.RED + plugin.getMessage("town_not_found"));
                }
                break;

            case "removechunk":
                if (!(sender instanceof Player)) return true;
                Player remPlayer = (Player) sender;
                if (args.length < 2) {
                    remPlayer.sendMessage("§c/townadmin removechunk <town>");
                    return true;
                }
                Town remTown = plugin.getTownManager().getTownByName(args[1]);
                if (remTown != null) {
                    String chunkKey = remPlayer.getLocation().getChunk().getWorld().getName() + ";" +
                            remPlayer.getLocation().getChunk().getX() + ";" +
                            remPlayer.getLocation().getChunk().getZ();
                    if (remTown.hasChunk(chunkKey)) {
                        remTown.removeChunk(chunkKey);
                        plugin.getDatabaseManager().saveChunks(remTown).thenRun(() ->
                                plugin.getDynmap().removeChunkMarker(remTown, chunkKey));
                        remPlayer.sendMessage("§aChunk removed from " + remTown.getName());
                    } else {
                        remPlayer.sendMessage("§cThis chunk is not claimed by " + remTown.getName());
                    }
                } else {
                    remPlayer.sendMessage(ChatColor.RED + plugin.getMessage("town_not_found"));
                }
                break;

            case "color":
                if (args.length < 3) {
                    sender.sendMessage("§c/townadmin color <town> <color>");
                    sender.sendMessage("§7Color format: #RRGGBB or RRGGBB (e.g., #FF0000 or FF0000)");
                    return true;
                }
                Town colorTown = plugin.getTownManager().getTownByName(args[1]);
                if (colorTown == null) {
                    sender.sendMessage(ChatColor.RED + plugin.getMessage("town_not_found"));
                    return true;
                }

                String newColor = args[2];
                if (!newColor.startsWith("#") && !newColor.isEmpty() && !newColor.matches("^[0-9A-Fa-f]{6}$")) {
                    newColor = "#" + newColor;
                }
                if (!newColor.matches("^#[0-9A-Fa-f]{6}$")) {
                    sender.sendMessage("§cInvalid color format! Use hex format like #FF0000 or FF0000");
                    return true;
                }

                final String finalNewColor = newColor;
                final String oldColor = colorTown.getColor();
                final String townName = colorTown.getName();

                plugin.getDatabaseManager().updateTownColor(colorTown.getId(), finalNewColor).thenRun(() -> {
                    colorTown.setColor(finalNewColor);
                    plugin.getDynmap().updateTownMarkers(colorTown);
                    sender.sendMessage("§aChanged color of town " + townName +
                            " from " + oldColor + " to " + finalNewColor);
                }).exceptionally(throwable -> {
                    sender.sendMessage("§cFailed to update color in database!");
                    throwable.printStackTrace();
                    return null;
                });
                break;

            case "delete":
                if (args.length < 2) return true;
                Town delTown = plugin.getTownManager().getTownByName(args[1]);
                if (delTown != null) {
                    plugin.getTownManager().deleteTown(delTown);
                    sender.sendMessage(ChatColor.GREEN + plugin.getMessage("admin_town_deleted"));
                } else {
                    sender.sendMessage(ChatColor.RED + plugin.getMessage("town_not_found"));
                }
                break;

            case "reload":
                plugin.reloadConfig();
                plugin.getTownManager().reload();
                plugin.loadMessages();
                sender.sendMessage(ChatColor.GREEN + plugin.getMessage("reloaded"));
                break;

            case "clearallchunks":
                if (args.length < 2) return true;
                Town clearTown = plugin.getTownManager().getTownByName(args[1]);
                if (clearTown != null) {
                    int count = clearTown.getChunks().size();
                    List<String> chunksToRemove = new ArrayList<>(clearTown.getChunks());
                    for (String chunk : chunksToRemove) {
                        clearTown.removeChunk(chunk);
                        plugin.getDynmap().removeChunkMarker(clearTown, chunk);
                    }
                    plugin.getDatabaseManager().saveChunks(clearTown);
                    sender.sendMessage("§aRemoved " + count + " chunks from " + clearTown.getName());
                } else {
                    sender.sendMessage(plugin.getMessage("town_not_found"));
                }
                break;

            default:
                sendHelp(sender);
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§6=== TownAdmin " + plugin.getMessage("commands") + " ===");
        sender.sendMessage("§e/townadmin addchunk <town> §7- Add current chunk to town");
        sender.sendMessage("§e/townadmin removechunk <town> §7- Remove current chunk from town");
        sender.sendMessage("§e/townadmin color <town> <color> §7- Change town color");
        sender.sendMessage("§e/townadmin clearallchunks <town> §7- Remove ALL chunks from town");
        sender.sendMessage("§e/townadmin delete <town> §7- Delete town");
        sender.sendMessage("§e/townadmin reload §7- Reload plugin");
    }
}