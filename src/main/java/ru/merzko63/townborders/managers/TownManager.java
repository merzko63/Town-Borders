package ru.merzko63.townborders.managers;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.entity.Player;
import ru.merzko63.townborders.TownBorders;
import ru.merzko63.townborders.models.Town;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class TownManager {
    private final TownBorders plugin;
    private final Map<Integer, Town> towns = new ConcurrentHashMap<>();
    private final Map<String, Integer> chunkOwner = new ConcurrentHashMap<>();

    public TownManager(TownBorders plugin) {
        this.plugin = plugin;
        load();
    }

    private void load() {
        plugin.getDatabaseManager().getAllTowns().thenAccept(list -> {
            for (Town town : list) {
                towns.put(town.getId(), town);
                for (String chunk : town.getChunks()) {
                    chunkOwner.put(chunk, town.getId());
                }
            }
            Bukkit.getScheduler().runTask(plugin, () -> plugin.getDynmap().updateAllMarkers());
            plugin.getLogger().info("Loaded " + towns.size() + " towns");
        });
    }

    public Town getTownByName(String name) {
        return towns.values().stream()
                .filter(t -> t.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    public Town getTownByPlayer(UUID uuid) {
        return towns.values().stream()
                .filter(t -> t.getOwner().equals(uuid) || t.isMember(uuid.toString()))
                .findFirst()
                .orElse(null);
    }

    public Town getTownByChunk(Chunk chunk) {
        String key = chunk.getWorld().getName() + ";" + chunk.getX() + ";" + chunk.getZ();
        Integer id = chunkOwner.get(key);
        return id != null ? towns.get(id) : null;
    }

    public void createTown(Player player, String name, String color, Consumer<Boolean> callback) {
        if (getTownByPlayer(player.getUniqueId()) != null) {
            callback.accept(false);
            return;
        }
        if (getTownByName(name) != null) {
            callback.accept(false);
            return;
        }

        plugin.getDatabaseManager().createTown(name, player.getUniqueId(), color).thenAccept(id -> {
            if (id != -1) {
                Town town = new Town(id, name, player.getUniqueId(), color);
                towns.put(id, town);
                Bukkit.getScheduler().runTask(plugin, () -> {
                    plugin.getDynmap().updateAllMarkers();
                    callback.accept(true);
                });
            } else {
                Bukkit.getScheduler().runTask(plugin, () -> callback.accept(false));
            }
        });
    }

    public void addChunk(Player player, Chunk chunk, Town town) {
        String chunkKey = chunk.getWorld().getName() + ";" + chunk.getX() + ";" + chunk.getZ();

        Town existingOwner = getTownByChunk(chunk);
        if (existingOwner != null && existingOwner.getId() != town.getId()) {
            player.sendMessage(plugin.getMessage("chunk_already_claimed", existingOwner.getName()));
            return;
        }

        if (town.hasChunk(chunkKey)) {
            player.sendMessage(plugin.getMessage("chunk_already_yours"));
            return;
        }

        town.addChunk(chunkKey);
        chunkOwner.put(chunkKey, town.getId());
        player.sendMessage(plugin.getMessage("chunk_added", town.getName()));

        plugin.getDatabaseManager().saveChunks(town).thenRun(() -> {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.getDynmap().updateTownMarkers(town));
        });
    }

    public void removeChunk(Player player, Chunk chunk, Town town) {
        String chunkKey = chunk.getWorld().getName() + ";" + chunk.getX() + ";" + chunk.getZ();

        if (!town.hasChunk(chunkKey)) {
            player.sendMessage(plugin.getMessage("chunk_not_yours", town.getName()));
            return;
        }

        town.removeChunk(chunkKey);
        chunkOwner.remove(chunkKey);
        player.sendMessage(plugin.getMessage("chunk_removed", town.getName()));

        plugin.getDatabaseManager().saveChunks(town).thenRun(() -> {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.getDynmap().updateTownMarkers(town));
        });
    }

    public void deleteTown(Town town) {
        for (String chunk : town.getChunks()) {
            chunkOwner.remove(chunk);
        }
        towns.remove(town.getId());
        plugin.getDatabaseManager().deleteTown(town.getId()).thenRun(() -> {
            Bukkit.getScheduler().runTask(plugin, () -> plugin.getDynmap().cleanupTown(town));
        });
    }

    public List<Town> getAllTowns() {
        return new ArrayList<>(towns.values());
    }

    public void reload() {
        towns.clear();
        chunkOwner.clear();
        load();
    }
}