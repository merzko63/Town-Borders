package ru.merzko63.townborders.managers;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitRunnable;
import ru.merzko63.townborders.TownBorders;
import ru.merzko63.townborders.models.Town;

import java.util.logging.Filter;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public class DynmapIntegration {
    private final TownBorders plugin;
    private final boolean enabled;
    private final Logger dynmapLogger;

    public DynmapIntegration(TownBorders plugin) {
        this.plugin = plugin;
        this.enabled = Bukkit.getPluginManager().getPlugin("dynmap") != null;
        this.dynmapLogger = enabled ? Bukkit.getPluginManager().getPlugin("dynmap").getLogger() : null;

        if (enabled) {
            plugin.getLogger().info("Dynmap found");
            suppressLogging();
        }
    }

    private void suppressLogging() {
        if (dynmapLogger == null) return;
        Filter oldFilter = dynmapLogger.getFilter();
        dynmapLogger.setFilter(new Filter() {
            @Override
            public boolean isLoggable(LogRecord record) {
                String message = record.getMessage();
                if (message != null) {
                    if (message.contains("Error creating area") ||
                            message.contains("area not found") ||
                            message.contains("Added corner") ||
                            message.contains("Deleted area") ||
                            message.contains("Added area")) {
                        return false;
                    }
                }
                return oldFilter != null ? oldFilter.isLoggable(record) : true;
            }
        });
    }

    private void sendDynmapCommand(String command) {
        if (!enabled) return;
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    }

    public void updateAllMarkers() {
        return;
    }

    private void createMarkerDirect(Town town, String chunkKey) {
        String[] parts = chunkKey.split(";");
        if (parts.length < 3) return;

        String worldName = parts[0];
        int chunkX = Integer.parseInt(parts[1]);
        int chunkZ = Integer.parseInt(parts[2]);

        int minX = chunkX * 16;
        int minZ = chunkZ * 16;
        int maxX = (chunkX + 1) * 16;
        int maxZ = (chunkZ + 1) * 16;

        String areaId = "town_" + town.getId() + "_" + worldName + "_" + chunkX + "_" + chunkZ;
        String color = town.getColor();
        String dynmapColor = color.startsWith("#") ? color.substring(1) : color;
        double opacity = plugin.getConfig().getDouble("dynmap.area-opacity", 0.3);

        sendDynmapCommand(String.format("dmarker addcorner %d %d %d %s", minX, 0, minZ, worldName));
        sendDynmapCommand(String.format("dmarker addcorner %d %d %d %s", maxX, 0, minZ, worldName));
        sendDynmapCommand(String.format("dmarker addcorner %d %d %d %s", maxX, 0, maxZ, worldName));
        sendDynmapCommand(String.format("dmarker addcorner %d %d %d %s", minX, 0, maxZ, worldName));

        String createAreaCommand = String.format(
                "dmarker addarea id:%s label:%s world:%s color:%s fillcolor:%s opacity:%f",
                areaId, town.getName(), worldName, dynmapColor, dynmapColor, opacity);

        sendDynmapCommand(createAreaCommand);
    }

    public void addChunkMarker(Town town, String chunkKey) {
        if (!enabled) return;
        new BukkitRunnable() {
            @Override
            public void run() {
                createMarkerDirect(town, chunkKey);
            }
        }.runTask(plugin);
    }

    public void removeChunkMarker(Town town, String chunkKey) {
        if (!enabled) return;
        new BukkitRunnable() {
            @Override
            public void run() {
                String[] parts = chunkKey.split(";");
                if (parts.length < 3) return;
                String areaId = "town_" + town.getId() + "_" + parts[0] + "_" + parts[1] + "_" + parts[2];
                sendDynmapCommand("dmarker deletearea id=" + areaId);
            }
        }.runTask(plugin);
    }

    public void updateTownMarkers(Town town) {
        if (!enabled) return;
        new BukkitRunnable() {
            @Override
            public void run() {
                for (String chunkKey : town.getChunks()) {
                    createMarkerDirect(town, chunkKey);
                }
            }
        }.runTask(plugin);
    }

    public void cleanupTown(Town town) {
        if (!enabled) return;
        new BukkitRunnable() {
            @Override
            public void run() {
                for (String chunkKey : town.getChunks()) {
                    String[] parts = chunkKey.split(";");
                    if (parts.length < 3) continue;
                    String areaId = "town_" + town.getId() + "_" + parts[0] + "_" + parts[1] + "_" + parts[2];
                    sendDynmapCommand("dmarker deletearea id=" + areaId);
                }
            }
        }.runTask(plugin);
    }

    public void cleanup() {
        if (!enabled) return;
        new BukkitRunnable() {
            @Override
            public void run() {
                for (Town town : plugin.getTownManager().getAllTowns()) {
                    cleanupTown(town);
                }
            }
        }.runTask(plugin);
    }
}