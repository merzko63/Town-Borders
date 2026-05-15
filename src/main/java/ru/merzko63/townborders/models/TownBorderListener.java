package ru.merzko63.townborders.models;

import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.scheduler.BukkitRunnable;
import ru.merzko63.townborders.TownBorders;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TownBorderListener implements Listener {
    private final TownBorders plugin;
    private final Map<UUID, String> lastTown = new HashMap<>();
    private final Map<UUID, Long> messageCooldown = new HashMap<>();

    public TownBorderListener(TownBorders plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (event.getFrom().getChunk().equals(event.getTo().getChunk())) return;

        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        Town currentTown = plugin.getTownManager().getTownByChunk(event.getTo().getChunk());
        String currentTownName = currentTown != null ? currentTown.getName() : null;
        String lastTownName = lastTown.get(uuid);

        long now = System.currentTimeMillis();
        long cooldown = plugin.getConfig().getLong("border-messages.cooldown", 3000);
        if (messageCooldown.containsKey(uuid) && messageCooldown.get(uuid) + cooldown > now) return;

        if (currentTownName != null && !currentTownName.equals(lastTownName)) {
            lastTown.put(uuid, currentTownName);
            messageCooldown.put(uuid, now);
            sendBorderMessage(player, "enter", currentTownName);
        } else if (currentTownName == null && lastTownName != null) {
            lastTown.remove(uuid);
            messageCooldown.put(uuid, now);
            sendBorderMessage(player, "exit", lastTownName);
        }
    }

    private void sendBorderMessage(Player player, String type, String townName) {
        String messageType = plugin.getConfig().getString("border-messages.type", "title");
        boolean titleEnabled = plugin.getConfig().getBoolean("border-messages.title-enabled", true);
        boolean actionbarEnabled = plugin.getConfig().getBoolean("border-messages.actionbar-enabled", true);
        boolean showInActionbarAfterTitle = plugin.getConfig().getBoolean("border-messages.show-in-actionbar", true);

        int titleFadeIn = plugin.getConfig().getInt("border-messages.title-fade-in", 10);
        int titleShow = plugin.getConfig().getInt("border-messages.title-show", 40);
        int titleFadeOut = plugin.getConfig().getInt("border-messages.title-fade-out", 10);

        String message;
        String configMessage = plugin.getConfig().getString("border-messages." + type + "_message");

        if (configMessage != null && !configMessage.isEmpty()) {
            message = configMessage.replace("{0}", townName);
        } else {
            message = type.equals("enter") ?
                    plugin.getMessage("enter_town", townName) :
                    plugin.getMessage("exit_town", townName);
        }

        String coloredMessage = ChatColor.translateAlternateColorCodes('&', message);

        if (titleEnabled) {
            switch (messageType.toLowerCase()) {
                case "title":
                default:
                    player.sendTitle(coloredMessage, "", titleFadeIn, titleShow, titleFadeOut);
                    break;
                case "chat":
                    player.sendMessage(coloredMessage);
                    break;
            }
        }

        if (actionbarEnabled) {
            if (messageType.equalsIgnoreCase("actionbar")) {
                player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(coloredMessage));
            } else if (titleEnabled && showInActionbarAfterTitle) {
                long actionbarDelay = plugin.getConfig().getLong("border-messages.actionbar-delay", 20L);
                new BukkitRunnable() {
                    @Override
                    public void run() {
                        player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(coloredMessage));
                    }
                }.runTaskLater(plugin, actionbarDelay);
            } else if (!titleEnabled) {
                player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(coloredMessage));
            }
        }
    }
}