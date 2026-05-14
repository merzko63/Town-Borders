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
            plugin.getLogger().info("Dynmap найден");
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
                Map<String, List<int[]>> worldChunks = new HashMap<>();

                for (String chunkKey : town.getChunks()) {
                    String[] parts = chunkKey.split(";");
                    if (parts.length < 3) continue;
                    String worldName = parts[0];
                    int x = Integer.parseInt(parts[1]);
                    int z = Integer.parseInt(parts[2]);
                    worldChunks.computeIfAbsent(worldName, k -> new ArrayList<>()).add(new int[]{x, z});
                }

                for (Map.Entry<String, List<int[]>> entry : worldChunks.entrySet()) {
                    String worldName = entry.getKey();
                    List<int[]> chunks = entry.getValue();
                    if (chunks.isEmpty()) continue;

                    int minX = chunks.stream().mapToInt(c -> c[0] * 16).min().getAsInt();
                    int minZ = chunks.stream().mapToInt(c -> c[1] * 16).min().getAsInt();
                    int maxX = chunks.stream().mapToInt(c -> (c[0] + 1) * 16).max().getAsInt();
                    int maxZ = chunks.stream().mapToInt(c -> (c[1] + 1) * 16).max().getAsInt();

                    String areaId = "town_" + town.getId() + "_" + worldName;
                    String color = town.getColor();

                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            "dmarker deletearea id=" + areaId);
                    String command = String.format("dmarker addarea id=%s label=\"%s\" world=%s x0=%d z0=%d x1=%d z1=%d color=%s fillopacity=0.3",
                            areaId, town.getName(), worldName, minX, minZ, maxX, maxZ, color);

                    plugin.getLogger().info("Executing: " + command);
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
                }
            }
        }.runTask(plugin);
    }

    public void cleanupTown(Town town) {
        if (!enabled) return;

        new BukkitRunnable() {
            @Override
            public void run() {
                Set<String> worlds = new HashSet<>();
                for (String chunkKey : town.getChunks()) {
                    String[] parts = chunkKey.split(";");
                    if (parts.length >= 1) {
                        worlds.add(parts[0]);
                    }
                }
                for (String world : worlds) {
                    String areaId = "town_" + town.getId() + "_" + world;
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            "dmarker deletearea id=" + areaId);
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
                    Set<String> worlds = new HashSet<>();
                    for (String chunkKey : town.getChunks()) {
                        String[] parts = chunkKey.split(";");
                        if (parts.length >= 1) {
                            worlds.add(parts[0]);
                        }
                    }
                    for (String world : worlds) {
                        String areaId = "town_" + town.getId() + "_" + world;
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                                "dmarker deletearea id=" + areaId);
                    }
                }
            }
        }.runTask(plugin);
    }
}