package com.recik.weather;

import com.recik.RecikPlugin;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;

/**
 * 极端天气事件抽象基类
 * 支持强度系统
 */
public abstract class AbstractWeatherEvent {

    protected final RecikPlugin plugin;
    protected final WeatherType weatherType;
    protected int durationTicks;
    protected final int warningTicks;
    protected WeatherIntensity intensity;

    protected BukkitTask activeTask;
    protected boolean isActive = false;
    protected int remainingTicks = 0;
    protected BossBar bossBar;
    private boolean scheduledNext = false;

    public AbstractWeatherEvent(RecikPlugin plugin, WeatherType weatherType, int durationTicks, int warningTicks) {
        this.plugin = plugin;
        this.weatherType = weatherType;
        this.durationTicks = durationTicks;
        this.warningTicks = warningTicks;
        this.intensity = WeatherIntensity.MEDIUM; // 默认中等强度
    }

    /**
     * 设置天气强度
     */
    public void setIntensity(WeatherIntensity intensity) {
        this.intensity = intensity;
    }

    public WeatherIntensity getIntensity() {
        return intensity;
    }

    /**
     * 获取强度乘数
     */
    protected double getIntensityMultiplier() {
        return intensity.getDamageMultiplier();
    }

    /**
     * 发送预警广播
     */
    public void broadcastWarning() {
        int warningSeconds = warningTicks / 20;
        Component warningTitle = Component.text(weatherType.getIcon() + " ", weatherType.getColor())
                .append(Component.text(weatherType.getDisplayName(), weatherType.getColor()))
                .append(Component.text(" [", NamedTextColor.GRAY))
                .append(Component.text(intensity.getDisplayName(), intensity.getColor()))
                .append(Component.text("]", NamedTextColor.GRAY))
                .append(Component.text(" 预警", weatherType.getColor()));
        Component warningSubtitle = Component.text("将在 ", NamedTextColor.YELLOW)
                .append(Component.text(warningSeconds + " 秒", NamedTextColor.RED))
                .append(Component.text(" 后抵达！请寻找庇护所！", NamedTextColor.YELLOW));

        Title.Times times = Title.Times.times(
                Duration.ofMillis(500),
                Duration.ofSeconds(3),
                Duration.ofMillis(500)
        );

        Title title = Title.title(warningTitle, warningSubtitle, times);

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showTitle(title);
            player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 0.5f);
        }

        broadcastMessage(Component.text("================================", NamedTextColor.RED));
        broadcastMessage(Component.text(weatherType.getIcon() + " ", weatherType.getColor())
                .append(Component.text(weatherType.getDisplayName(), weatherType.getColor()))
                .append(Component.text(" [", NamedTextColor.GRAY))
                .append(Component.text(intensity.getDisplayName() + "强度", intensity.getColor()))
                .append(Component.text("]", NamedTextColor.GRAY))
                .append(Component.text(" 即将来袭！", weatherType.getColor())));
        broadcastMessage(Component.text("预计到达时间: ", NamedTextColor.YELLOW)
                .append(Component.text(warningSeconds + " 秒", NamedTextColor.RED)));
        broadcastMessage(Component.text("请立即寻找庇护所或采取防护措施！", NamedTextColor.RED));
        broadcastMessage(Component.text("================================", NamedTextColor.RED));
    }

    /**
     * 开始天气事件
     */
    public void start() {
        if (isActive) return;

        isActive = true;
        remainingTicks = durationTicks;

        Component barName = Component.text(weatherType.getIcon() + " ", weatherType.getColor())
                .append(Component.text(weatherType.getDisplayName(), weatherType.getColor()))
                .append(Component.text(" [", NamedTextColor.GRAY))
                .append(Component.text(intensity.getDisplayName(), intensity.getColor()))
                .append(Component.text("]", NamedTextColor.GRAY));
        bossBar = BossBar.bossBar(barName, 1.0f, BossBar.Color.RED, BossBar.Overlay.NOTCHED_20);

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showBossBar(bossBar);
        }

        broadcastMessage(Component.text(weatherType.getIcon() + " ", weatherType.getColor())
                .append(Component.text(weatherType.getDisplayName() + " [", weatherType.getColor()))
                .append(Component.text(intensity.getDisplayName(), intensity.getColor()))
                .append(Component.text("]", weatherType.getColor()))
                .append(Component.text(" 已经降临！", weatherType.getColor()))
                .append(Component.text(" 保护好自己！", NamedTextColor.RED)));

        onStart();

        activeTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (remainingTicks <= 0) {
                    stop();
                    return;
                }

                float progress = (float) remainingTicks / durationTicks;
                bossBar.progress(progress);

                tick();
                remainingTicks--;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /**
     * 停止天气事件
     */
    public void stop() {
        if (!isActive) return;

        isActive = false;

        if (activeTask != null) {
            activeTask.cancel();
            activeTask = null;
        }

        if (bossBar != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.hideBossBar(bossBar);
            }
            bossBar = null;
        }

        onStop();

        broadcastMessage(Component.text(weatherType.getIcon() + " ", NamedTextColor.GREEN)
                .append(Component.text(weatherType.getDisplayName() + " 已结束", NamedTextColor.GREEN))
                .append(Component.text("，天空逐渐恢复平静...", NamedTextColor.YELLOW)));

        for (World world : Bukkit.getWorlds()) {
            world.setStorm(false);
            world.setThundering(false);
        }

        // 天气自然结束后，通知管理器安排下一次天气（仅触发一次）
        if (!scheduledNext) {
            scheduledNext = true;
            var manager = plugin.getWeatherManager();
            if (manager != null && manager.getCurrentWeather() == this) {
                // 延迟 5 秒后安排下一次，给玩家喘息时间
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    manager.onWeatherEnded(this);
                }, 100L);
            }
        }
    }

    /**
     * 每 tick 执行的效果
     */
    protected abstract void tick();

    /**
     * 天气开始时的初始化
     */
    protected abstract void onStart();

    /**
     * 天气结束时的清理
     */
    protected abstract void onStop();

    protected void broadcastMessage(Component message) {
        Bukkit.broadcast(Component.text("[RECIK] ", NamedTextColor.GREEN).append(message));
    }

    /**
     * 检测指定位置是否在庇护所内（头顶有遮挡）
     */
    protected boolean isInShelter(Location loc) {
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();
        World world = loc.getWorld();

        for (int i = 1; i <= 3; i++) {
            if (world.getBlockAt(x, y + i, z).getType().isSolid()) {
                return true;
            }
        }
        return false;
    }

    public boolean isActive() {
        return isActive;
    }

    public WeatherType getWeatherType() {
        return weatherType;
    }

    public int getRemainingTicks() {
        return remainingTicks;
    }

    public int getDurationTicks() {
        return durationTicks;
    }

    /**
     * 获取预警时间（ticks）
     */
    public int getWarningTicks() {
        return warningTicks;
    }

    /**
     * 设置持续时间（管理员可调）
     */
    public void setDurationTicks(int ticks) {
        this.durationTicks = ticks;
    }

    public BossBar getBossBar() {
        return bossBar;
    }
}
