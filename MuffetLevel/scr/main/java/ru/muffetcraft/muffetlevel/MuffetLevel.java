package ru.muffetcraft.muffetlevel;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

public final class MuffetLevel extends JavaPlugin implements Listener, CommandExecutor {

    private NamespacedKey levelKey;
    private NamespacedKey xpKey;
    private final MiniMessage mm = MiniMessage.miniMessage();

    @Override
    public void onEnable() {
        levelKey = new NamespacedKey(this, "profile_level");
        xpKey = new NamespacedKey(this, "profile_xp");

        Bukkit.getPluginManager().registerEvents(this, this);
        var cmd = getCommand("level");
        if (cmd != null) {
            cmd.setExecutor(this);
        }
        getLogger().info("Плагин MuffetLevel успешно включён!");
    }

    private Component text(String miniMessage) {
        return mm.deserialize(miniMessage).decoration(TextDecoration.ITALIC, false);
    }

    public int getLevel(Player player) {
        return player.getPersistentDataContainer().getOrDefault(levelKey, PersistentDataType.INTEGER, 1);
    }

    public int getXp(Player player) {
        return player.getPersistentDataContainer().getOrDefault(xpKey, PersistentDataType.INTEGER, 0);
    }

    public int getRequiredXp(int level) {
        return level * 100;
    }

    public void addXp(Player player, int amount) {
        PersistentDataContainer pdc = player.getPersistentDataContainer();
        int level = getLevel(player);
        int xp = getXp(player) + amount;
        boolean leveledUp = false;

        while (xp >= getRequiredXp(level)) {
            xp -= getRequiredXp(level);
            level++;
            leveledUp = true;
        }

        pdc.set(levelKey, PersistentDataType.INTEGER, level);
        pdc.set(xpKey, PersistentDataType.INTEGER, xp);

        if (leveledUp) {
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.2f);
            player.sendMessage(text("<#9b4dca><bold>MuffetCraft</bold> <dark_gray>» <white>Новый уровень! Вы достигли <#d8a6ff><bold>" + level + " ур.</bold><white>!"));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        addXp(event.getPlayer(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer != null) {
            addXp(killer, 5);
        }
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 3 && args[0].equalsIgnoreCase("set") && sender.hasPermission("muffetlevel.admin")) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage(text("<#9b4dca><bold>MuffetCraft</bold> <dark_gray>» <red>Игрок не найден в сети!"));
                return true;
            }
            try {
                int newLvl = Math.max(1, Integer.parseInt(args[2]));
                target.getPersistentDataContainer().set(levelKey, PersistentDataType.INTEGER, newLvl);
                target.getPersistentDataContainer().set(xpKey, PersistentDataType.INTEGER, 0);
                sender.sendMessage(text("<#9b4dca><bold>MuffetCraft</bold> <dark_gray>» <green>Игроку <#d8a6ff>" + target.getName() + " <green>установлен " + newLvl + " уровень."));
            } catch (NumberFormatException e) {
                sender.sendMessage(text("<#9b4dca><bold>MuffetCraft</bold> <dark_gray>» <red>Укажите число!"));
            }
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Команда доступна только игрокам!");
            return true;
        }

        int lvl = getLevel(player);
        int xp = getXp(player);
        int req = getRequiredXp(lvl);
        player.sendMessage(text("<#9b4dca><bold>MuffetCraft</bold> <dark_gray>» <white>Ваш уровень: <#d8a6ff><bold>" + lvl + " ур.</bold> <gray>(" + xp + "/" + req + " XP)"));
        return true;
    }
}
