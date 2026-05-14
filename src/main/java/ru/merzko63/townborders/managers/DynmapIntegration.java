package ru.merzko63.townborders.managers;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitRunnable;
import ru.merzko63.townborders.TownBorders;
import ru.merzko63.townborders.models.Town;
import java.util.*;

public class DynmapIntegration {
    private final TownBorders plugin;
    private final boolean enabled;

    public DynmapIntegration(TownBorders plugin) {
        this.plugin = plugin;
        this.enabled = Bukkit.getPluginManager().getPlugin("dynmap") != null;
        if (enabled) {
            plugin.getLogger().info("Dynmap found");
        }
    }

    public void updateAllMarkers() {
        if (!enabled) return;

        new BukkitRunnable() {
            @Override
            public void run() {
                cleanup();
                for (Town town : plugin.getTownManager().getAllTowns()) {
                    updateTownMarkers(town);
                }
            }
        }.runTask(plugin);
    }

    public void updateTownMarkers(Town town) {
        if (!enabled) return;

        new BukkitRunnable() {
            @Override
            public void run() {
                String townPrefix = "town_" + town.getId() + "_";

                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "dmarker deletearea id=" + townPrefix + "*");

                for (String chunkKey : town.getChunks()) {
                    String[] parts = chunkKey.split(";");
                    if (parts.length < 3) continue;

                    String worldName = parts[0];
                    int chunkX = Integer.parseInt(parts[1]);
                    int chunkZ = Integer.parseInt(parts[2]);

                    int minX = chunkX * 16;
                    int minZ = chunkZ * 16;
                    int maxX = (chunkX + 1) * 16;
                    int maxZ = (chunkZ + 1) * 16;

                    String areaId = "town_" + town.getId() + "_" + worldName + "_" + chunkX + "_" + chunkZ;
                    String color = town.getColor();

                    String corner1 = String.format("dmarker addcorner %d %d %d %s", minX, 0, minZ, worldName);
                    String corner2 = String.format("dmarker addcorner %d %d %d %s", maxX, 0, minZ, worldName);
                    String corner3 = String.format("dmarker addcorner %d %d %d %s", maxX, 0, maxZ, worldName);
                    String corner4 = String.format("dmarker addcorner %d %d %d %s", minX, 0, maxZ, worldName);

                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), corner1);
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), corner2);
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), corner3);
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), corner4);

                    String createAreaCommand = String.format(
                            "dmarker addarea id=%s name=%s world=%s color=%s corners=%d,%d %d,%d %d,%d %d,%d",
                            areaId, town.getName(), worldName, color, minX, minZ, maxX, minZ, maxX, maxZ, minX, maxZ);

                    plugin.getLogger().info("Executing: " + createAreaCommand);
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), createAreaCommand);
                }
            }
        }.runTask(plugin);
    }

    public void cleanupTown(Town town) {
        if (!enabled) return;

        new BukkitRunnable() {
            @Override
            public void run() {
                String prefix = "town_" + town.getId() + "_";
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "dmarker deletearea id=" + prefix + "*");
            }
        }.runTask(plugin);
    }

    public void cleanup() {
        if (!enabled) return;

        new BukkitRunnable() {
            @Override
            public void run() {
                for (Town town : plugin.getTownManager().getAllTowns()) {
                    String prefix = "town_" + town.getId() + "_";
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "dmarker deletearea id=" + prefix + "*");
                }
            }
        }.runTask(plugin);
    }
}