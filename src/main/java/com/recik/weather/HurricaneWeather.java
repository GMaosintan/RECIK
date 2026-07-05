package com.recik.weather;

import com.recik.RecikPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.Random;

/**
 * 飓风天气事件
 * 效果：强风、雷暴、实体被吹飞、视野受限
 */
public class HurricaneWeather extends AbstractWeatherEvent {

    private final Random random = new Random();
    private int tickCounter = 0;
    private final double windStrength;
    private final int lightningInterval;

    public HurricaneWeather(RecikPlugin plugin) {
        super(plugin, WeatherType.HURRICANE,
                plugin.getConfig().getInt("weather.hurricane.duration-seconds", 180) * 20,
                plugin.getConfig().getInt("weather.hurricane.warning-seconds", 60) * 20);
        this.windStrength = plugin.getConfig().getDouble("weather.hurricane.wind-strength", 1.5);
        this.lightningInterval = plugin.getConfig().getInt("weather.hurricane.lightning-interval", 40);
    }

    @Override
    protected void onStart() {
        for (World world : Bukkit.getWorlds()) {
            world.setStorm(true);
            world.setThundering(true);
            world.setThunderDuration(durationTicks);
            world.setWeatherDuration(durationTicks);
        }

        broadcastMessage(Component.text("狂风呼啸，雷电交加！", NamedTextColor.DARK_RED));
        broadcastMessage(Component.text("飓风会将你吹向空中，寻找掩体或潜入水下躲避！", NamedTextColor.RED));
    }

    @Override
    protected void tick() {
        tickCounter++;

        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() != World.Environment.NORMAL) continue;

            // 随机闪电
            if (tickCounter % lightningInterval == 0) {
                strikeLightning(world);
            }

            // 风吹效果
            if (tickCounter % 5 == 0) {
                applyWindEffect(world);
            }

            // 粒子效果
            if (tickCounter % 2 == 0) {
                spawnParticles(world);
            }
        }
    }

    @Override
    protected void onStop() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.removePotionEffect(PotionEffectType.SLOWNESS);
            player.removePotionEffect(PotionEffectType.DARKNESS);
        }
    }

    private void strikeLightning(World world) {
        for (Player player : world.getPlayers()) {
            if (random.nextDouble() < 0.3) {
                Location loc = player.getLocation().clone();
                loc.add(random.nextInt(20) - 10, 0, random.nextInt(20) - 10);
                loc.setY(world.getHighestBlockYAt(loc));
                world.strikeLightningEffect(loc);

                // 如果闪电击中玩家附近，伤害乘以强度
                if (loc.distance(player.getLocation()) < 5) {
                    player.damage(4.0 * getIntensityMultiplier());
                    player.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                            .append(Component.text("闪电击中了你附近！快躲开！", NamedTextColor.RED)));
                }
            }
        }
    }

    private void applyWindEffect(World world) {
        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof LivingEntity)) continue;

            LivingEntity living = (LivingEntity) entity;
            Location loc = living.getLocation();

            // 不在水下的实体受影响
            if (loc.getBlock().getType().toString().contains("WATER")) {
                continue;
            }

            // 不在封闭空间内的实体受影响（使用父类的 isInShelter 方法）
            if (isInShelter(loc)) {
                continue;
            }

            // 应用风力，风力乘以强度
            Vector wind = new Vector(
                    random.nextDouble() * 2 - 1,
                    random.nextDouble() * 0.5,
                    random.nextDouble() * 2 - 1
            ).normalize().multiply(windStrength * getIntensityMultiplier());

            living.setVelocity(living.getVelocity().add(wind));

            // 玩家额外效果
            if (living instanceof Player) {
                Player player = (Player) living;
                player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 1, false, false));

                // 高空坠落警告
                if (loc.getY() > 100) {
                    player.sendActionBar(Component.text("警告：你被飓风吹到了高空！", NamedTextColor.RED));
                }
            }
        }
    }

    private void spawnParticles(World world) {
        for (Player player : world.getPlayers()) {
            Location loc = player.getLocation();
            world.spawnParticle(Particle.CLOUD, loc, 10, 3, 2, 3, 0.1);
            world.spawnParticle(Particle.WHITE_ASH, loc, 5, 2, 1, 2, 0.05);
        }
    }
}
