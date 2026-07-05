package com.recik.listener;

import com.recik.RecikPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * 天气事件监听器
 * 处理玩家加入/退出时的BossBar显示
 */
public class WeatherListener implements Listener {

    private final RecikPlugin plugin;

    public WeatherListener(RecikPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // 如果有天气正在进行，给新加入的玩家显示BossBar
        if (plugin.getWeatherManager() != null
                && plugin.getWeatherManager().getCurrentWeather() != null
                && plugin.getWeatherManager().getCurrentWeather().isActive()) {
            var weather = plugin.getWeatherManager().getCurrentWeather();
            if (weather.getBossBar() != null) {
                player.showBossBar(weather.getBossBar());
            }
        }

        // 发送天气状态信息
        if (plugin.getWeatherManager() != null) {
            int daysUntil = plugin.getWeatherManager().getDaysUntilNext();
            var current = plugin.getWeatherManager().getCurrentWeather();

            if (current != null && current.isActive()) {
                player.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                        .append(Component.text("警告：当前正有 ", NamedTextColor.RED))
                        .append(Component.text(current.getWeatherType().getDisplayName(), current.getWeatherType().getColor()))
                        .append(Component.text(" 进行中！请小心！", NamedTextColor.RED)));
            } else {
                player.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                        .append(Component.text("下次极端天气预计在 ", NamedTextColor.AQUA))
                        .append(Component.text(daysUntil + " 天", NamedTextColor.YELLOW))
                        .append(Component.text(" 后到来", NamedTextColor.AQUA)));
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // 玩家退出时隐藏BossBar
        if (plugin.getWeatherManager() != null
                && plugin.getWeatherManager().getCurrentWeather() != null
                && plugin.getWeatherManager().getCurrentWeather().getBossBar() != null) {
            player.hideBossBar(plugin.getWeatherManager().getCurrentWeather().getBossBar());
        }
    }
}
