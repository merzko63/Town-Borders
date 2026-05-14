package ru.merzko63.townborders;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import ru.merzko63.townborders.commands.TownCommand;
import ru.merzko63.townborders.commands.TownAdminCommand;
import ru.merzko63.townborders.managers.DatabaseManager;
import ru.merzko63.townborders.managers.DynmapIntegration;
import ru.merzko63.townborders.models.SignListener;
import ru.merzko63.townborders.managers.TownManager;
import ru.merzko63.townborders.models.TownBorderListener;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class TownBorders extends JavaPlugin {
    private static TownBorders instance;
    private DatabaseManager databaseManager;
    private TownManager townManager;
    private DynmapIntegration dynmap;
    private Map<String, String> messages = new HashMap<>();
    private String currentLanguage;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        reloadConfig();

        currentLanguage = getConfig().getString("language", "en");
        loadMessages();

        databaseManager = new DatabaseManager(this);
        townManager = new TownManager(this);
        dynmap = new DynmapIntegration(this);

        if (getConfig().getBoolean("auto-detect-signs", true)) {
            getServer().getPluginManager().registerEvents(new SignListener(this), this);
        }

        if (getConfig().getBoolean("border-messages.enabled", true)) {
            getServer().getPluginManager().registerEvents(new TownBorderListener(this), this);
            getLogger().info("Border messages enabled!");
        }

        if (getCommand("town") != null) {
            getCommand("town").setExecutor(new TownCommand(this));
        }
        if (getCommand("townadmin") != null) {
            getCommand("townadmin").setExecutor(new TownAdminCommand(this));
        }

        Bukkit.getConsoleSender().sendMessage("§a[TownBorders] Plugin enabled with Dynmap support! Language: " + currentLanguage);
    }

    @Override
    public void onDisable() {
        if (dynmap != null) dynmap.cleanup();
        if (databaseManager != null) databaseManager.close();
        Bukkit.getConsoleSender().sendMessage("§c[TownBorders] Plugin disabled!");
    }

    public void loadMessages() {
        messages.clear();
        String filePath = "/messages_" + currentLanguage + ".yml";

        try (InputStream input = getClass().getResourceAsStream(filePath)) {
            if (input == null) {
                getLogger().warning("Language file not found: " + filePath + ", using English fallback");
                try (InputStream fallback = getClass().getResourceAsStream("/messages_en.yml")) {
                    if (fallback != null) {
                        YamlConfiguration msgConfig = YamlConfiguration.loadConfiguration(new InputStreamReader(fallback, StandardCharsets.UTF_8));
                        for (String key : msgConfig.getKeys(false)) {
                            messages.put(key, msgConfig.getString(key));
                        }
                    }
                }
                return;
            }

            YamlConfiguration msgConfig = YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8));
            for (String key : msgConfig.getKeys(false)) {
                messages.put(key, msgConfig.getString(key));
            }
            getLogger().info("Loaded " + messages.size() + " messages for language: " + currentLanguage);
        } catch (Exception e) {
            getLogger().warning("Failed to load language file: " + e.getMessage());
        }
    }

    public String getMessage(String key, String... args) {
        String message = messages.getOrDefault(key, key);
        for (int i = 0; i < args.length; i++) {
            message = message.replace("{" + i + "}", args[i]);
        }
        return ChatColor.translateAlternateColorCodes('&', message);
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