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
        if (!(sender instanceof Player)) {
            // Console support for list command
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
                    player.sendMessage(ChatColor.RED + plugin.getMessage("command_create_usage"));
                    player.sendMessage(ChatColor.GRAY + plugin.getMessage("available_colors") + ": " + String.join(", ", availableColors));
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
                    player.sendMessage(ChatColor.RED + "Invalid color format! Use hex format like #FF0000 or FF0000");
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
                    player.sendMessage(ChatColor.RED + plugin.getMessage("command_claim_usage"));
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
                    player.sendMessage(ChatColor.RED + plugin.getMessage("command_unclaim_usage"));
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
                player.sendMessage(ChatColor.GREEN + "Removed " + chunksCount + " chunks from " + unclaimAllTown.getName());
                break;

            case "info":
                Town town = null;
                if (args.length >= 2) {
                    town = plugin.getTownManager().getTownByName(args[1]);
                } else {
                    town = plugin.getTownManager().getTownByPlayer(player.getUniqueId());
                }
                if (town == null) {
                    player.sendMessage(ChatColor.RED + plugin.getMessage("town_not_found"));
                    return true;
                }
                player.sendMessage(ChatColor.GREEN + "=== " + town.getName() + " ===");
                player.sendMessage(ChatColor.GRAY + plugin.getMessage("owner") + ": " + ChatColor.WHITE +
                        Bukkit.getOfflinePlayer(town.getOwner()).getName());
                player.sendMessage(ChatColor.GRAY + plugin.getMessage("chunks_count") + ": " + ChatColor.WHITE + town.getChunks().size());
                player.sendMessage(ChatColor.GRAY + plugin.getMessage("color") + ": " + ChatColor.WHITE + town.getColor());
                break;

            case "list":
                showTownList(player);
                break;

            default:
                sendHelp(player);
        }
        return true;
    }

    private void showTownList(CommandSender sender) {
        List<Town> towns = plugin.getTownManager().getAllTowns();

        if (towns.isEmpty()) {
            sender.sendMessage(ChatColor.YELLOW + "No towns created yet!");
            return;
        }

        String header = plugin.getConfig().getString("town-list-format.header", "&6=== All Towns ===");
        String footer = plugin.getConfig().getString("town-list-format.footer", "&7Total: {total} towns");
        String lineFormat = plugin.getConfig().getString("town-list-format.line", "&7- &{color}{name} &7(Chunks: {chunks})");

        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', header));

        for (Town town : towns) {
            String colorCode = town.getColor();
            // Convert hex color to closest Minecraft color code for display
            String mcColor = getMinecraftColorFromHex(colorCode);

            String line = lineFormat
                    .replace("{name}", town.getName())
                    .replace("{color}", mcColor)
                    .replace("{chunks}", String.valueOf(town.getChunks().size()))
                    .replace("{owner}", Bukkit.getOfflinePlayer(town.getOwner()).getName());

            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', line));
        }

        String footerMsg = footer.replace("{total}", String.valueOf(towns.size()));
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', footerMsg));
    }

    private String getMinecraftColorFromHex(String hex) {
        // Simple mapping for common colors
        switch(hex.toLowerCase()) {
            case "#00ff00": return "a";
            case "#ffd700": return "6";
            case "#ff5555": return "c";
            case "#00aaff": return "b";
            case "#ff00aa": return "d";
            case "#aaff00": return "a";
            case "#ffaa00": return "6";
            case "#aa00ff": return "5";
            default: return "f";
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        List<String> result = new ArrayList<>();
        if (args.length == 1) {
            String[] commands = {"create", "claim", "unclaim", "unclaimall", "info", "list"};
            for (String c : commands) {
                if (c.startsWith(args[0].toLowerCase())) {
                    result.add(c);
                }
            }
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("claim") || args[0].equalsIgnoreCase("unclaim") || args[0].equalsIgnoreCase("info"))) {
            for (Town town : plugin.getTownManager().getAllTowns()) {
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
        player.sendMessage(ChatColor.GOLD + "=== TownBorders " + plugin.getMessage("commands") + " ===");
        player.sendMessage(ChatColor.YELLOW + "/town create <name> [color] " + ChatColor.GRAY + "- " + plugin.getMessage("help_create"));
        player.sendMessage(ChatColor.YELLOW + "/town claim <name> " + ChatColor.GRAY + "- " + plugin.getMessage("help_claim"));
        player.sendMessage(ChatColor.YELLOW + "/town unclaim <name> " + ChatColor.GRAY + "- " + plugin.getMessage("help_unclaim"));
        player.sendMessage(ChatColor.YELLOW + "/town unclaimall " + ChatColor.GRAY + "- Remove all chunks from your town");
        player.sendMessage(ChatColor.YELLOW + "/town info [name] " + ChatColor.GRAY + "- " + plugin.getMessage("help_info"));
        player.sendMessage(ChatColor.YELLOW + "/town list " + ChatColor.GRAY + "- List all towns");
    }
}