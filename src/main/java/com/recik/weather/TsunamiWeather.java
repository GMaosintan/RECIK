package com.recik.weather;

import com.recik.RecikPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.Random;

/**
 * 海啸天气事件
 * 效果：水位上涨、冲击波、溺水伤害、沿海破坏
 */
public class TsunamiWeather extends AbstractWeatherEvent {

    private final Random random = new Random();
    private int tickCounter = 0;
    private final double waveHeight;
    private final double pushForce;
    private final boolean destroyCoast;

    public TsunamiWeather(RecikPlugin plugin) {
        super(plugin, WeatherType.TSUNAMI,
                plugin.getConfig().getInt("weather.tsunami.duration-seconds", 150) * 20,
                plugin.getConfig().getInt("weather.tsunami.warning-seconds", 60) * 20);
        this.waveHeight = plugin.getConfig().getDouble("weather.tsunami.wave-height", 3.0);
        this.pushForce = plugin.getConfig().getDouble("weather.tsunami.push-force", 2.0);
        this.destroyCoast = plugin.getConfig().getBoolean("weather.tsunami.destroy-coast", true);
    }

    @Override
    protected void onStart() {
        for (World world : Bukkit.getWorlds()) {
            world.setStorm(true);
            world.setThundering(false);
            world.setWeatherDuration(durationTicks);
        }

        broadcastMessage(Component.text("海啸警报！巨大的海浪正在逼近！", NamedTextColor.DARK_BLUE));
        broadcastMessage(Component.text("远离海岸线！向高处逃跑！海啸会把你卷入深海！", NamedTextColor.RED));
    }

    @Override
    protected void tick() {
        tickCounter++;

        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() != World.Environment.NORMAL) continue;

            for (Player player : world.getPlayers()) {
                Location loc = player.getLocation();

                // 检测是否在海平面附近
                if (isNearWater(loc)) {
                    // 冲击波效果
                    if (tickCounter % 10 == 0) {
                        applyWaveForce(player);
                    }

                    // 溺水效果，伤害乘以强度
                    if (player.isInWater() || player.getLocation().getBlock().getType() == Material.WATER) {
                        if (tickCounter % 20 == 0) {
                            player.damage(3.0 * getIntensityMultiplier());
                            player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 40, 0, false, false));
                            player.sendActionBar(Component.text("海啸的水流让你无法呼吸！快往上游！", NamedTextColor.DARK_BLUE));
                        }

                        // 拉扯效果
                        Vector pull = new Vector(0, -0.3, 0);
                        player.setVelocity(player.getVelocity().add(pull));
                    }

                    // 粒子效果
                    if (tickCounter % 3 == 0) {
                        world.spawnParticle(Particle.SPLASH, loc, 10, 1, 0.5, 1, 0.5);
                        world.spawnParticle(Particle.BUBBLE, loc, 5, 0.5, 0.5, 0.5, 0.1);
                    }

                    // 音效
                    if (tickCounter % 40 == 0) {
                        player.playSound(loc, Sound.ENTITY_GENERIC_SPLASH, 1.0f, 0.5f);
                    }
                }
            }

            // 海岸线破坏
            if (destroyCoast && tickCounter % 100 == 0) {
                destroyCoastline(world);
            }
        }
    }

    @Override
    protected void onStop() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.removePotionEffect(PotionEffectType.BLINDNESS);
        }
    }

    private boolean isNearWater(Location loc) {
        World world = loc.getWorld();
        int x = loc.getBlockX();
        int z = loc.getBlockZ();
        int y = loc.getBlockY();
        int seaLevel = world.getSeaLevel();

        // 检查玩家是否在海平面附近
        if (Math.abs(y - seaLevel) > waveHeight + 5) {
            return false;
        }

        // 检查周围是否有水
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int dy = -3; dy <= 3; dy++) {
                    Block block = world.getBlockAt(x + dx, y + dy, z + dz);
                    if (block.getType() == Material.WATER) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void applyWaveForce(Player player) {
        // 向随机方向推动玩家，推力乘以强度
        Vector wave = new Vector(
                random.nextDouble() * 2 - 1,
                random.nextDouble() * 0.8,
                random.nextDouble() * 2 - 1
        ).normalize().multiply(pushForce * getIntensityMultiplier());

        player.setVelocity(player.getVelocity().add(wave));
        player.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                .append(Component.text("一股巨浪冲击了你！", NamedTextColor.DARK_BLUE)));
    }

    private void destroyCoastline(World world) {
        for (Player player : world.getPlayers()) {
            Location loc = player.getLocation();
            int cx = loc.getBlockX();
            int cz = loc.getBlockZ();
            int seaLevel = world.getSeaLevel();

            for (int i = 0; i < 8; i++) {
                int x = cx + random.nextInt(30) - 15;
                int z = cz + random.nextInt(30) - 15;
                int y = seaLevel;

                // 沿海破坏
                for (int dy = 0; dy < waveHeight; dy++) {
                    Block block = world.getBlockAt(x, y + dy, z);
                    Material type = block.getType();

                    if (type == Material.SAND) {
                        if (random.nextDouble() < 0.3) {
                            block.setType(Material.WATER);
                        }
                    } else if (type == Material.DIRT
                            || type == Material.GRASS_BLOCK
                            || type == Material.PODZOL) {
                        if (random.nextDouble() < 0.2) {
                            block.setType(Material.SAND);
                        }
                    } else if (type.toString().contains("LEAVES")
                            || type.toString().contains("LOG")
                            || type.toString().contains("PLANKS")) {
                        if (random.nextDouble() < 0.4) {
                            block.breakNaturally();
                        }
                    }
                }
            }
        }
    }
}
