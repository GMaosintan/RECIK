package com.recik.weather;

import com.recik.RecikPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 天气管理器
 * 负责调度极端天气事件，支持随机时长（0.5-2 游戏日）和随机强度
 *
 * 每次触发天气时创建全新的实例，避免状态污染
 */
public class WeatherManager {

    private final RecikPlugin plugin;
    private final Random random = new Random();

    private AbstractWeatherEvent currentWeather = null;

    private BukkitTask schedulerTask;
    private BukkitTask warningTask;

    // 调度配置
    private final int minIntervalDays;
    private final int maxIntervalDays;
    private final boolean announceInterval;

    // 当前状态
    private int ticksUntilNextWeather = 0;
    private boolean warningSent = false;

    public WeatherManager(RecikPlugin plugin) {
        this.plugin = plugin;

        this.minIntervalDays = plugin.getConfig().getInt("weather.interval.min-days", 30);
        this.maxIntervalDays = plugin.getConfig().getInt("weather.interval.max-days", 90);
        this.announceInterval = plugin.getConfig().getBoolean("weather.announce-interval", true);
    }

    /**
     * 根据天气类型创建新的天气实例（避免复用导致状态污染）
     */
    private AbstractWeatherEvent createWeatherEvent(WeatherType type, int durationTicks, WeatherIntensity intensity) {
        AbstractWeatherEvent event = switch (type) {
            case HURRICANE -> new HurricaneWeather(plugin);
            case ACID_RAIN -> new AcidRainWeather(plugin);
            case TSUNAMI -> new TsunamiWeather(plugin);
            case BLIZZARD -> new BlizzardWeather(plugin);
            case SANDSTORM -> new SandstormWeather(plugin);
        };
        event.setDurationTicks(durationTicks);
        event.setIntensity(intensity);
        return event;
    }

    /**
     * 生成随机时长（0.5-2 游戏日，即 12000-48000 ticks）
     */
    private int randomDurationTicks() {
        double gameDays = 0.5 + random.nextDouble() * 1.5;
        return (int) (gameDays * 24000);
    }

    /**
     * 生成随机强度
     */
    private WeatherIntensity randomIntensity() {
        return WeatherIntensity.values()[random.nextInt(WeatherIntensity.values().length)];
    }

    /**
     * 生成随机天气类型
     */
    private WeatherType randomWeatherType() {
        WeatherType[] types = WeatherType.values();
        return types[random.nextInt(types.length)];
    }

    /**
     * 启动天气调度器
     */
    public void start() {
        scheduleNextWeather();

        // 主调度循环（每 20 ticks 即 1 秒检查一次）
        schedulerTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (currentWeather != null && currentWeather.isActive()) {
                    return; // 天气进行中，等待结束
                }

                ticksUntilNextWeather -= 20;

                if (ticksUntilNextWeather <= 0 && !warningSent) {
                    triggerNextWeather();
                }
            }
        }.runTaskTimer(plugin, 20L, 20L);

        plugin.getLogger().info("天气调度器已启动，下次极端天气将在 " + (ticksUntilNextWeather / 24000) + " 游戏日后到来");
    }

    /**
     * 停止天气调度器
     */
    public void stop() {
        if (schedulerTask != null) {
            schedulerTask.cancel();
            schedulerTask = null;
        }
        if (warningTask != null) {
            warningTask.cancel();
            warningTask = null;
        }
        if (currentWeather != null && currentWeather.isActive()) {
            currentWeather.stop();
        }
        currentWeather = null;
    }

    /**
     * 安排下一次天气
     */
    public void scheduleNextWeather() {
        int days = minIntervalDays + random.nextInt(maxIntervalDays - minIntervalDays + 1);
        ticksUntilNextWeather = days * 24000;
        warningSent = false;

        if (announceInterval) {
            broadcastMessage(Component.text("天气预报：下一次极端天气预计在 ", NamedTextColor.AQUA)
                    .append(Component.text(days + " 游戏日", NamedTextColor.YELLOW))
                    .append(Component.text(" 后到来", NamedTextColor.AQUA)));
        }

        plugin.getLogger().info("下次极端天气已安排，将在 " + days + " 游戏日后到来");
    }

    /**
     * 触发下一个天气事件（随机类型、随机时长、随机强度）
     */
    private void triggerNextWeather() {
        WeatherType type = randomWeatherType();
        int durationTicks = randomDurationTicks();
        WeatherIntensity intensity = randomIntensity();

        triggerWeather(type, durationTicks, intensity);
    }

    /**
     * 触发指定天气（核心方法）
     */
    private void triggerWeather(WeatherType type, int durationTicks, WeatherIntensity intensity) {
        // 如果有上一次天气残留，先清理
        if (currentWeather != null && currentWeather.isActive()) {
            currentWeather.stop();
        }
        currentWeather = null;

        // 取消旧的预警任务（防止残留）
        if (warningTask != null) {
            warningTask.cancel();
            warningTask = null;
        }

        // 创建全新的天气实例
        AbstractWeatherEvent event = createWeatherEvent(type, durationTicks, intensity);
        this.currentWeather = event;
        this.warningSent = true;

        // 发送预警
        event.broadcastWarning();

        // 预警倒计时结束后开始天气（使用天气自身配置的预警时间）
        int warningTicks = event.getWarningTicks();
        warningTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (event == currentWeather) {
                    event.start();
                }
            }
        }.runTaskLater(plugin, warningTicks);

        plugin.getLogger().info("触发极端天气: " + type.getDisplayName()
                + " | 时长: " + (durationTicks / 24000) + " 游戏日 | 强度: " + intensity.getDisplayName());
    }

    /**
     * 强制触发指定类型的天气
     *
     * @param type 天气类型
     * @param durationGameDays 持续时长（游戏日数，0.5-2）
     * @param intensity 天气强度
     */
    public boolean forceWeather(WeatherType type, double durationGameDays, WeatherIntensity intensity) {
        // 如果有活跃天气，拒绝
        if (currentWeather != null && currentWeather.isActive()) {
            return false;
        }

        // 清理预警阶段的残留状态（允许在预警期间强制触发）
        if (currentWeather != null) {
            currentWeather.stop();
            currentWeather = null;
        }
        if (warningTask != null) {
            warningTask.cancel();
            warningTask = null;
        }

        int durationTicks = (int) (durationGameDays * 24000);

        // 创建全新的天气实例并直接开始（不经过预警）
        AbstractWeatherEvent event = createWeatherEvent(type, durationTicks, intensity);
        this.currentWeather = event;
        this.warningSent = true;
        event.start();

        return true;
    }

    /**
     * 停止当前天气
     */
    public boolean stopCurrentWeather() {
        if (currentWeather != null && currentWeather.isActive()) {
            currentWeather.stop();
            currentWeather = null;
            scheduleNextWeather();
            return true;
        }
        return false;
    }

    /**
     * 跳过等待，立即安排下一次天气（随机时长和强度）
     */
    public void skipToNext() {
        if (currentWeather != null && currentWeather.isActive()) {
            currentWeather.stop();
        }
        currentWeather = null;
        scheduleNextWeather();
        triggerNextWeather();
    }

    /**
     * 修改当前正在进行天气的强度
     */
    public boolean setCurrentIntensity(WeatherIntensity intensity) {
        if (currentWeather != null && currentWeather.isActive()) {
            currentWeather.setIntensity(intensity);
            broadcastMessage(Component.text(currentWeather.getWeatherType().getIcon() + " ", currentWeather.getWeatherType().getColor())
                    .append(Component.text(currentWeather.getWeatherType().getDisplayName() + " 强度已调整为 ", currentWeather.getWeatherType().getColor()))
                    .append(Component.text(intensity.getDisplayName(), intensity.getColor())));
            return true;
        }
        return false;
    }

    /**
     * 天气自然结束后的回调
     * 由 AbstractWeatherEvent.stop() 调用
     */
    public void onWeatherEnded(AbstractWeatherEvent event) {
        if (event == currentWeather) {
            currentWeather = null;
            scheduleNextWeather();
        }
    }

    private void broadcastMessage(Component message) {
        Bukkit.broadcast(Component.text("[RECIK] ", NamedTextColor.GREEN).append(message));
    }

    public AbstractWeatherEvent getCurrentWeather() {
        return currentWeather;
    }

    public int getDaysUntilNext() {
        return ticksUntilNextWeather / 24000;
    }

    public boolean isWarningSent() {
        return warningSent;
    }

    /**
     * 获取所有可用的天气类型
     */
    public List<WeatherType> getAvailableWeatherTypes() {
        return new ArrayList<>(List.of(WeatherType.values()));
    }
}
