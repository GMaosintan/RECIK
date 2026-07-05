package com.recik;

import com.recik.command.WeatherCommand;
import com.recik.listener.WeatherListener;
import com.recik.weather.WeatherManager;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * RECIK - 极端天气模拟插件
 * 基于 Paper 1.21.2
 *
 * @author RECIK Team
 * @version 1.0.0
 */
public class RecikPlugin extends JavaPlugin {

    private static RecikPlugin instance;
    private WeatherManager weatherManager;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        reloadConfig();

        weatherManager = new WeatherManager(this);
        weatherManager.start();

        getServer().getPluginManager().registerEvents(new WeatherListener(this), this);

        WeatherCommand command = new WeatherCommand(this);
        getCommand("recik").setExecutor(command);
        getCommand("recik").setTabCompleter(command);

        getLogger().info("=================================");
        getLogger().info("RECIK v" + getPluginMeta().getVersion() + " 已加载!");
        getLogger().info("极端天气模拟插件");
        getLogger().info("支持天气: 飓风 | 酸雨 | 海啸 | 极寒 | 沙尘暴");
        getLogger().info("=================================");
    }

    @Override
    public void onDisable() {
        if (weatherManager != null) {
            weatherManager.stop();
        }

        getLogger().info("RECIK 已卸载!");
    }

    /**
     * 获取插件实例
     */
    public static RecikPlugin getInstance() {
        return instance;
    }

    /**
     * 获取天气管理器
     */
    public WeatherManager getWeatherManager() {
        return weatherManager;
    }
}
