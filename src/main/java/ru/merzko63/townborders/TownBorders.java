package ru.merzko63.townborders;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import ru.merzko63.townborders.commands.TownCommand;
import ru.merzko63.townborders.commands.TownAdminCommand;
import ru.merzko63.townborders.managers.DatabaseManager;
import ru.merzko63.townborders.managers.DynmapIntegration;
import ru.merzko63.townborders.models.SignListener;
import ru.merzko63.townborders.managers.TownManager;

public class TownBorders extends JavaPlugin {
    private static TownBorders instance;
    private DatabaseManager databaseManager;
    private TownManager townManager;
    private DynmapIntegration dynmap;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        reloadConfig();

        databaseManager = new DatabaseManager(this);
        townManager = new TownManager(this);
        dynmap = new DynmapIntegration(this);

        if (getConfig().getBoolean("auto-detect-signs", true)) {
            getServer().getPluginManager().registerEvents(new SignListener(this), this);
        }

        if (getCommand("town") != null) {
            getCommand("town").setExecutor(new TownCommand(this));
        }
        if (getCommand("townadmin") != null) {
            getCommand("townadmin").setExecutor(new TownAdminCommand(this));
        }

        Bukkit.getConsoleSender().sendMessage("§a[TownBorders] Плагин включен с поддержкой Dynmap!");
    }

    @Override
    public void onDisable() {
        if (dynmap != null) dynmap.cleanup();
        if (databaseManager != null) databaseManager.close();
        Bukkit.getConsoleSender().sendMessage("§c[TownBorders] Плагин выключен!");
    }

    public static TownBorders getInstance() {
        return instance;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public TownManager getTownManager() {
        return townManager;
    }

    public DynmapIntegration getDynmap() {
        return dynmap;
    }
}