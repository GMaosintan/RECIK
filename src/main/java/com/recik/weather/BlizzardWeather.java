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
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Snow;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Random;

/**
 * 极寒天气事件
 * 效果：积雪、冻伤减速、水面结冰、饥饿加速、视野模糊
 */
public class BlizzardWeather extends AbstractWeatherEvent {

    private final Random random = new Random();
    private int tickCounter = 0;
    private final double coldDamage;
    private final int coldInterval;
    private final boolean freezeWater;
    private final boolean accumulateSnow;

    public BlizzardWeather(RecikPlugin plugin) {
        super(plugin, WeatherType.BLIZZARD,
                plugin.getConfig().getInt("weather.blizzard.duration-seconds", 300) * 20,
                plugin.getConfig().getInt("weather.blizzard.warning-seconds", 60) * 20);
        this.coldDamage = plugin.getConfig().getDouble("weather.blizzard.cold-damage", 1.5);
        this.coldInterval = plugin.getConfig().getInt("weather.blizzard.cold-interval", 80);
        this.freezeWater = plugin.getConfig().getBoolean("weather.blizzard.freeze-water", true);
        this.accumulateSnow = plugin.getConfig().getBoolean("weather.blizzard.accumulate-snow", true);
    }

    @Override
    protected void onStart() {
        for (World world : Bukkit.getWorlds()) {
            world.setStorm(true);
            world.setThundering(false);
            world.setWeatherDuration(durationTicks);
        }

        broadcastMessage(Component.text("气温骤降，暴风雪来袭！", NamedTextColor.AQUA));
        broadcastMessage(Component.text("极寒天气会导致冻伤和饥饿，寻找温暖庇护所或生火取暖！", NamedTextColor.RED));
    }

    @Override
    protected void tick() {
        tickCounter++;

        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() != World.Environment.NORMAL) continue;

            for (Player player : world.getPlayers()) {
                Location loc = player.getLocation();

                // 室外玩家受冻（使用父类的 isInShelter 方法）
                if (!isInShelter(loc)) {
                    // 冻伤伤害，伤害乘以强度
                    if (tickCounter % coldInterval == 0) {
                        player.damage(coldDamage * getIntensityMultiplier());
                        player.sendActionBar(Component.text("你正在被冻伤！体温急剧下降！", NamedTextColor.AQUA));
                        player.playSound(loc, Sound.ENTITY_PLAYER_HURT_FREEZE, 0.8f, 1.0f);
                    }

                    // 减速效果
                    if (tickCounter % 60 == 0) {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 80, 2, false, false));
                    }

                    // 挖掘疲劳
                    if (tickCounter % 100 == 0) {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_DIGGING, 100, 1, false, false));
                    }

                    // 饥饿加速
                    if (tickCounter % 120 == 0) {
                        int foodLevel = player.getFoodLevel();
                        player.setFoodLevel(Math.max(0, foodLevel - 1));
                        player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 80, 0, false, false));
                    }
                }

                // 靠近火源/熔岩则不受冻（已通过 isInShelter 或手动检测火源判断）
                if (isNearHeatSource(loc) && tickCounter % 60 == 0) {
                    player.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                            .append(Component.text("火源的温暖暂时驱散了寒冷...", NamedTextColor.YELLOW)));
                }

                // 粒子效果 - 雪花飘落
                if (tickCounter % 3 == 0) {
                    world.spawnParticle(Particle.SNOWFLAKE, loc.clone().add(0, 3, 0), 6, 3, 1, 3, 0.02);
                    world.spawnParticle(Particle.WHITE_ASH, loc, 3, 2, 1, 2, 0.01);
                }

                // 寒冷音效
                if (tickCounter % 60 == 0) {
                    player.playSound(loc, Sound.AMBIENT_CAVE, 0.3f, 1.5f);
                }
            }

            // 水面结冰
            if (freezeWater && tickCounter % 200 == 0) {
                freezeNearbyWater(world);
            }

            // 积雪效果
            if (accumulateSnow && tickCounter % 300 == 0) {
                accumulateSnow(world);
            }
        }
    }

    @Override
    protected void onStop() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.removePotionEffect(PotionEffectType.SLOWNESS);
            player.removePotionEffect(PotionEffectType.SLOW_DIGGING);
            player.removePotionEffect(PotionEffectType.WEAKNESS);
        }
    }

    private boolean isNearHeatSource(Location loc) {
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();
        World world = loc.getWorld();

        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    Block block = world.getBlockAt(x + dx, y + dy, z + dz);
                    Material type = block.getType();
                    if (type == Material.FIRE
                            || type == Material.LAVA
                            || type == Material.CAMPFIRE
                            || type == Material.SOUL_CAMPFIRE
                            || type.toString().contains("FURNACE")
                            || type.toString().contains("TORCH")
                            || type.toString().contains("LANTERN")) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void freezeNearbyWater(World world) {
        for (Player player : world.getPlayers()) {
            Location loc = player.getLocation();
            int cx = loc.getBlockX();
            int cz = loc.getBlockZ();

            for (int i = 0; i < 6; i++) {
                int x = cx + random.nextInt(20) - 10;
                int z = cz + random.nextInt(20) - 10;
                int y = world.getHighestBlockYAt(x, z);

                for (int dy = -2; dy <= 2; dy++) {
                    Block block = world.getBlockAt(x, y + dy, z);
                    if (block.getType() == Material.WATER) {
                        block.setType(Material.FROSTED_ICE);
                        break;
                    }
                }
            }
        }
    }

    private void accumulateSnow(World world) {
        for (Player player : world.getPlayers()) {
            Location loc = player.getLocation();
            int cx = loc.getBlockX();
            int cz = loc.getBlockZ();

            for (int i = 0; i < 4; i++) {
                int x = cx + random.nextInt(16) - 8;
                int z = cz + random.nextInt(16) - 8;
                int y = world.getHighestBlockYAt(x, z);
                Block top = world.getBlockAt(x, y, z);
                Block above = top.getRelative(BlockFace.UP);

                // 在暴露的方块上积雪
                if (above.getType() == Material.AIR && top.getType().isSolid()) {
                    if (random.nextDouble() < 0.4) {
                        above.setType(Material.SNOW);
                    }
                }

                // 将已有的雪层加厚（使用 BlockData API）
                if (above.getType() == Material.SNOW) {
                    BlockData blockData = above.getBlockData();
                    if (blockData instanceof Snow snow) {
                        int layers = snow.getLayers();
                        if (layers < snow.getMaximumLayers() && random.nextDouble() < 0.2) {
                            snow.setLayers(layers + 1);
                            above.setBlockData(snow);
                        }
                    }
                }
            }
        }
    }
}
