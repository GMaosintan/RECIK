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
import org.bukkit.inventory.ItemMeta;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Random;

/**
 * 酸雨天气事件
 * 效果：雨中受伤、装备腐蚀、地面污染、视野变绿
 */
public class AcidRainWeather extends AbstractWeatherEvent {

    private final Random random = new Random();
    private int tickCounter = 0;
    private final double damageAmount;
    private final int damageInterval;
    private final boolean corrodeArmor;
    private final boolean polluteGround;

    public AcidRainWeather(RecikPlugin plugin) {
        super(plugin, WeatherType.ACID_RAIN,
                plugin.getConfig().getInt("weather.acid-rain.duration-seconds", 240) * 20,
                plugin.getConfig().getInt("weather.acid-rain.warning-seconds", 60) * 20);
        this.damageAmount = plugin.getConfig().getDouble("weather.acid-rain.damage", 2.0);
        this.damageInterval = plugin.getConfig().getInt("weather.acid-rain.damage-interval", 60);
        this.corrodeArmor = plugin.getConfig().getBoolean("weather.acid-rain.corrode-armor", true);
        this.polluteGround = plugin.getConfig().getBoolean("weather.acid-rain.pollute-ground", true);
    }

    @Override
    protected void onStart() {
        for (World world : Bukkit.getWorlds()) {
            world.setStorm(true);
            world.setThundering(false);
            world.setWeatherDuration(durationTicks);
        }

        broadcastMessage(Component.text("天空下起了诡异的绿色酸雨！", NamedTextColor.DARK_GREEN));
        broadcastMessage(Component.text("酸雨会腐蚀装备并造成伤害，寻找掩体或使用雨伞！", NamedTextColor.RED));
    }

    @Override
    protected void tick() {
        tickCounter++;

        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() != World.Environment.NORMAL) continue;

            for (Player player : world.getPlayers()) {
                Location loc = player.getLocation();

                // 检测玩家是否暴露在雨中（检查头顶到天空是否有遮挡，与 isInShelter 不同）
                if (isExposedToRain(loc)) {
                    // 伤害效果，伤害乘以强度
                    if (tickCounter % damageInterval == 0) {
                        player.damage(damageAmount * getIntensityMultiplier());
                        player.sendActionBar(Component.text("酸雨正在腐蚀你的身体！快找掩体！", NamedTextColor.DARK_GREEN));

                        // 播放腐蚀音效
                        player.playSound(loc, Sound.ENTITY_ZOMBIE_ATTACK_WOODEN_DOOR, 0.5f, 1.5f);
                    }

                    // 装备腐蚀
                    if (corrodeArmor && tickCounter % (damageInterval * 2) == 0) {
                        corrodeArmor(player);
                    }

                    // 负面效果
                    if (tickCounter % 100 == 0) {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.POISON, 60, 0, false, false));
                        player.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 60, 0, false, false));
                    }
                }

                // 视野粒子效果
                if (tickCounter % 5 == 0) {
                    world.spawnParticle(Particle.FALLING_WATER, loc.clone().add(0, 3, 0), 3, 1, 0, 1);
                    world.spawnParticle(Particle.SPORE_BLOSSOM_AIR, loc, 2, 2, 2, 2);
                }
            }

            // 地面污染
            if (polluteGround && tickCounter % 200 == 0) {
                polluteGround(world);
            }
        }
    }

    @Override
    protected void onStop() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.removePotionEffect(PotionEffectType.POISON);
            player.removePotionEffect(PotionEffectType.WEAKNESS);
        }
    }

    private void corrodeArmor(Player player) {
        ItemStack[] armorContents = player.getInventory().getArmorContents();
        for (int i = 0; i < armorContents.length; i++) {
            ItemStack armor = armorContents[i];
            if (armor != null && armor.getType() != Material.AIR && random.nextDouble() < 0.1) {
                ItemMeta meta = armor.getItemMeta();
                if (meta instanceof Damageable damageable) {
                    int newDamage = damageable.getDamage() + 1;
                    if (newDamage >= armor.getType().getMaxDurability()) {
                        armorContents[i] = null;
                        player.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                                .append(Component.text("你的装备被酸雨腐蚀殆尽了！", NamedTextColor.RED)));
                    } else {
                        damageable.setDamage(newDamage);
                        armor.setItemMeta(meta);
                    }
                }
            }
        }
        player.getInventory().setArmorContents(armorContents);
    }

    /**
     * 检测玩家是否暴露在雨中（从头顶检查到世界最高点）
     * 与父类 isInShelter（只检查3格）不同，酸雨需要真正暴露在天空下才会生效
     */
    private boolean isExposedToRain(Location loc) {
        World world = loc.getWorld();
        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();

        for (int i = y + 1; i < world.getMaxHeight(); i++) {
            if (world.getBlockAt(x, i, z).getType().isSolid()) {
                return false; // 有遮挡，不在雨中
            }
        }
        return true; // 暴露在天空下
    }

    private void polluteGround(World world) {
        for (Player player : world.getPlayers()) {
            Location loc = player.getLocation();
            int cx = loc.getBlockX();
            int cz = loc.getBlockZ();

            for (int i = 0; i < 5; i++) {
                int x = cx + random.nextInt(20) - 10;
                int z = cz + random.nextInt(20) - 10;
                int y = world.getHighestBlockYAt(x, z);
                Block ground = world.getBlockAt(x, y - 1, z);

                if (ground.getType() == Material.GRASS_BLOCK
                        || ground.getType() == Material.DIRT
                        || ground.getType() == Material.PODZOL) {
                    ground.setType(Material.COARSE_DIRT);
                } else if (ground.getType() == Material.STONE
                        || ground.getType() == Material.COBBLESTONE) {
                    ground.setType(Material.MOSSY_COBBLESTONE);
                }

                // 杀死附近的植物
                Block above = ground.getRelative(BlockFace.UP);
                Material aboveType = above.getType();
                if (aboveType == Material.DANDELION
                        || aboveType == Material.POPPY
                        || aboveType == Material.BLUE_ORCHID
                        || aboveType == Material.ALLIUM
                        || aboveType == Material.AZURE_BLUET
                        || aboveType == Material.OXEYE_DAISY
                        || aboveType == Material.CORNFLOWER
                        || aboveType == Material.LILY_OF_THE_VALLEY
                        || aboveType == Material.SUNFLOWER
                        || aboveType == Material.LILAC
                        || aboveType == Material.PEONY
                        || aboveType == Material.ROSE_BUSH
                        || aboveType == Material.DEAD_BUSH
                        || aboveType == Material.TALL_GRASS
                        || aboveType == Material.SHORT_GRASS
                        || aboveType == Material.FERN
                        || aboveType == Material.LARGE_FERN
                        || aboveType == Material.WHEAT
                        || aboveType == Material.CARROTS
                        || aboveType == Material.POTATOES) {
                    above.setType(Material.DEAD_BUSH);
                }
            }
        }
    }
}
