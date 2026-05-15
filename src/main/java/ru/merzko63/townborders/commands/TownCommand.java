// TownCommand.java
package ru.merzko63.townborders.commands;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import ru.merzko63.townborders.TownBorders;
import ru.merzko63.townborders.models.Town;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class TownCommand implements CommandExecutor, TabCompleter {
    private final TownBorders plugin;
    private final List<String> availableColors;

    public TownCommand(TownBorders plugin) {
        this.plugin = plugin;
        this.availableColors = new ArrayList<>();
        if (plugin.getConfig().getConfigurationSection("town-colors") != null) {
            availableColors.addAll(plugin.getConfig().getConfigurationSection("town-colors").getKeys(false));
        }
        availableColors.addAll(Arrays.asList("#00FF00", "#FFD700", "#FF5555", "#00AAFF", "#FF00AA", "#AAFF00", "#FFAA00", "#AA00FF"));
        availableColors.addAll(Arrays.asList("00FF00", "FFD700", "FF5555", "00AAFF", "FF00AA", "AAFF00", "FFAA00", "AA00FF"));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length > 0 && (args[0].equalsIgnoreCase("addchunk") ||
                args[0].equalsIgnoreCase("removechunk") ||
                args[0].equalsIgnoreCase("delete") ||
                args[0].equalsIgnoreCase("clearallchunks") ||
                args[0].equalsIgnoreCase("reload"))) {

            if (!sender.hasPermission("townborders.admin")) {
                sender.sendMessage(ChatColor.RED + plugin.getMessage("no_permission"));
                return true;
            }
            return handleAdminCommand(sender, args);
        }

        if (!(sender instanceof Player)) {
            if (args.length > 0 && args[0].equalsIgnoreCase("list")) {
                showTownList(sender);
                return true;
            }
            sender.sendMessage(ChatColor.RED + "This command can only be used by players!");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create":
                if (args.length < 2) {
                    player.sendMessage("§c/town create <name> [color]");
                    player.sendMessage("§7Available colors: " + String.join(", ", availableColors));
                    return true;
                }

                if (plugin.getTownManager().getTownByName(args[1]) != null) {
                    player.sendMessage(ChatColor.RED + plugin.getMessage("town_exists"));
                    return true;
                }

                String color = args.length >= 3 ? args[2] : plugin.getConfig().getString("default-town-color", "#00FF00");

                if (!color.startsWith("#") && !color.isEmpty() && !color.matches("^[0-9A-Fa-f]{6}$")) {
                    color = "#" + color;
                }

                if (!color.matches("^#[0-9A-Fa-f]{6}$")) {
                    player.sendMessage("§cInvalid color format! Use hex format like #FF0000 or FF0000");
                    return true;
                }

                final String finalColor = color;
                plugin.getTownManager().createTown(player, args[1], finalColor, success -> {
                    if (success) {
                        player.sendMessage(ChatColor.GREEN + plugin.getMessage("town_created", args[1]));
                    } else {
                        player.sendMessage(ChatColor.RED + plugin.getMessage("town_create_failed"));
                    }
                });
                break;

            case "claim":
                if (args.length < 2) {
                    player.sendMessage("§c/town claim <town_name>");
                    return true;
                }
                Town claimTown = plugin.getTownManager().getTownByName(args[1]);
                if (claimTown == null) {
                    player.sendMessage(ChatColor.RED + plugin.getMessage("town_not_found"));
                    return true;
                }
                if (!claimTown.getOwner().equals(player.getUniqueId())) {
                    player.sendMessage(ChatColor.RED + plugin.getMessage("not_owner"));
                    return true;
                }
                plugin.getTownManager().addChunk(player, player.getLocation().getChunk(), claimTown);
                break;

            case "unclaim":
                if (args.length < 2) {
                    player.sendMessage("§c/town unclaim <town_name>");
                    return true;
                }
                Town unclaimTown = plugin.getTownManager().getTownByName(args[1]);
                if (unclaimTown == null) {
                    player.sendMessage(ChatColor.RED + plugin.getMessage("town_not_found"));
                    return true;
                }
                if (!unclaimTown.getOwner().equals(player.getUniqueId())) {
                    player.sendMessage(ChatColor.RED + plugin.getMessage("not_owner"));
                    return true;
                }
                plugin.getTownManager().removeChunk(player, player.getLocation().getChunk(), unclaimTown);
                break;

            case "unclaimall":
                Town unclaimAllTown = plugin.getTownManager().getTownByPlayer(player.getUniqueId());
                if (unclaimAllTown == null) {
                    player.sendMessage(ChatColor.RED + plugin.getMessage("town_not_found"));
                    return true;
                }
                if (!unclaimAllTown.getOwner().equals(player.getUniqueId())) {
                    player.sendMessage(ChatColor.RED + plugin.getMessage("not_owner"));
                    return true;
                }
                int chunksCount = unclaimAllTown.getChunks().size();
                List<String> chunksToRemove = new ArrayList<>(unclaimAllTown.getChunks());
                for (String chunk : chunksToRemove) {
                    unclaimAllTown.removeChunk(chunk);
                    plugin.getDatabaseManager().saveChunks(unclaimAllTown);
                    plugin.getDynmap().removeChunkMarker(unclaimAllTown, chunk);
                }
                player.sendMessage("§aRemoved " + chunksCount + " chunks from " + unclaimAllTown.getName());
                break;

            case "info":
                Town town = null;
                if (args.length >= 2) {
                    town = plugin.getTownManager().getTownByName(args[1]);
                    if (town == null) {
                        player.sendMessage(ChatColor.RED + plugin.getMessage("town_not_found"));
                        return true;
                    }
                    if (!player.hasPermission("townborders.admin") && !town.getOwner().equals(player.getUniqueId())) {
                        player.sendMessage(ChatColor.RED + plugin.getMessage("no_permission"));
                        return true;
                    }
                } else {
                    town = plugin.getTownManager().getTownByPlayer(player.getUniqueId());
                    if (town == null) {
                        player.sendMessage(ChatColor.RED + plugin.getMessage("town_not_found"));
                        return true;
                    }
                }
                player.sendMessage("§a=== " + town.getName() + " ===");
                player.sendMessage("§7Owner: §f" + Bukkit.getOfflinePlayer(town.getOwner()).getName());
                player.sendMessage("§7Chunks: §f" + town.getChunks().size());
                player.sendMessage("§7Color: §f" + town.getColor());
                break;

            case "list":
                showTownList(player);
                break;

            case "my":
                showMyTowns(player);
                break;

            default:
                sendHelp(player);
        }
        return true;
    }

    private void showMyTowns(Player player) {
        List<Town> towns = plugin.getTownManager().getAllTowns();
        List<Town> playerTowns = towns.stream()
                .filter(t -> t.getOwner().equals(player.getUniqueId()))
                .collect(Collectors.toList());

        if (playerTowns.isEmpty()) {
            player.sendMessage("§eYou don't own any towns!");
            return;
        }

        player.sendMessage("§6=== Your Towns ===");

        for (Town town : playerTowns) {
            player.sendMessage("§7- " + town.getName() + " §7(Chunks: " + town.getChunks().size() + ")");
        }

        player.sendMessage("§7Total: " + playerTowns.size() + " towns");
    }

    private boolean handleAdminCommand(CommandSender sender, String[] args) {
        switch (args[0].toLowerCase()) {
            case "addchunk":
                if (!(sender instanceof Player)) {
                    sender.sendMessage("§cThis command must be used by a player!");
                    return true;
                }
                Player player = (Player) sender;
                if (args.length < 2) {
                    player.sendMessage("§c/town addchunk <town>");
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
                if (!(sender instanceof Player)) {
                    sender.sendMessage("§cThis command must be used by a player!");
                    return true;
                }
                Player remPlayer = (Player) sender;
                if (args.length < 2) {
                    remPlayer.sendMessage("§c/town removechunk <town>");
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

            case "reload":
                plugin.reloadConfig();
                plugin.getTownManager().reload();
                plugin.loadMessages();
                sender.sendMessage(ChatColor.GREEN + plugin.getMessage("reloaded"));
                break;

            default:
                sendAdminHelp(sender);
        }
        return true;
    }

    private void showTownList(CommandSender sender) {
        List<Town> towns = plugin.getTownManager().getAllTowns();

        if (sender instanceof Player && !sender.hasPermission("townborders.admin")) {
            Player player = (Player) sender;
            towns = towns.stream()
                    .filter(t -> t.getOwner().equals(player.getUniqueId()))
                    .collect(Collectors.toList());

            if (towns.isEmpty()) {
                player.sendMessage("§eYou don't own any towns!");
                return;
            }

            player.sendMessage("§6=== Your Towns ===");
        } else {
            if (towns.isEmpty()) {
                sender.sendMessage("§eNo towns created yet!");
                return;
            }
            sender.sendMessage("§6=== All Towns ===");
        }

        for (Town town : towns) {
            sender.sendMessage("§7- " + town.getName() + " §7(Chunks: " + town.getChunks().size() + ")");
        }

        sender.sendMessage("§7Total: " + towns.size() + " towns");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<>();

        if (args.length == 1) {
            List<String> commands = new ArrayList<>(Arrays.asList("create", "claim", "unclaim", "unclaimall", "info", "list", "my"));

            if (sender.hasPermission("townborders.admin")) {
                commands.addAll(Arrays.asList("addchunk", "removechunk", "delete", "clearallchunks", "reload"));
            }

            for (String c : commands) {
                if (c.toLowerCase().startsWith(args[0].toLowerCase())) {
                    result.add(c);
                }
            }
        }

        if (args.length == 2 && (args[0].equalsIgnoreCase("claim") || args[0].equalsIgnoreCase("unclaim") ||
                args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("addchunk") ||
                args[0].equalsIgnoreCase("removechunk") || args[0].equalsIgnoreCase("delete") ||
                args[0].equalsIgnoreCase("clearallchunks"))) {

            List<Town> townsToShow;

            if (sender instanceof Player && !sender.hasPermission("townborders.admin")) {
                Player player = (Player) sender;
                townsToShow = plugin.getTownManager().getAllTowns().stream()
                        .filter(t -> t.getOwner().equals(player.getUniqueId()))
                        .collect(Collectors.toList());
            } else {
                townsToShow = plugin.getTownManager().getAllTowns();
            }

            for (Town town : townsToShow) {
                if (town.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
                    result.add(town.getName());
                }
            }
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("create")) {
            for (String c : availableColors) {
                String cleanColor = c.startsWith("#") ? c : "#" + c;
                if (cleanColor.toLowerCase().startsWith(args[2].toLowerCase()) || c.toLowerCase().startsWith(args[2].toLowerCase())) {
                    result.add(c);
                }
            }
        }

        return result;
    }

    private void sendHelp(Player player) {
        player.sendMessage("§6=== TownBorders Commands ===");
        player.sendMessage("§e/town create <name> [color] §7- create a town");
        player.sendMessage("§e/town claim <name> §7- claim a chunk for your town");
        player.sendMessage("§e/town unclaim <name> §7- remove a chunk from your town");
        player.sendMessage("§e/town unclaimall §7- remove all chunks from your town");
        player.sendMessage("§e/town info [name] §7- info about a town");
        player.sendMessage("§e/town list §7- list your towns");
        player.sendMessage("§e/town my §7- list all your towns");

        if (player.hasPermission("townborders.admin")) {
            player.sendMessage("§7--- Admin Commands ---");
            player.sendMessage("§e/town addchunk <town> §7- add current chunk to town");
            player.sendMessage("§e/town removechunk <town> §7- remove current chunk from town");
            player.sendMessage("§e/town clearallchunks <town> §7- remove ALL chunks from town");
            player.sendMessage("§e/town delete <town> §7- delete town");
            player.sendMessage("§e/town reload §7- reload plugin");
        }
    }

    private void sendAdminHelp(CommandSender sender) {
        sender.sendMessage("§6=== TownBorders Admin Commands ===");
        sender.sendMessage("§e/town addchunk <town> §7- add current chunk to town");
        sender.sendMessage("§e/town removechunk <town> §7- remove current chunk from town");
        sender.sendMessage("§e/town clearallchunks <town> §7- remove ALL chunks from town");
        sender.sendMessage("§e/town delete <town> §7- delete town");
        sender.sendMessage("§e/town reload §7- reload plugin");
    }
}