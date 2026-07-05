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
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemMeta;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.Random;

/**
 * 沙尘暴天气事件
 * 效果：失明、挖掘疲劳、伤害、冲击波推力、装备耐久消耗
 */
public class SandstormWeather extends AbstractWeatherEvent {

    private final Random random = new Random();
    private int tickCounter = 0;
    private final double damageAmount;
    private final int damageInterval;
    private final double pushForce;

    public SandstormWeather(RecikPlugin plugin) {
        super(plugin, WeatherType.SANDSTORM,
                plugin.getConfig().getInt("weather.sandstorm.duration-seconds", 300) * 20,
                plugin.getConfig().getInt("weather.sandstorm.warning-seconds", 60) * 20);
        this.damageAmount = plugin.getConfig().getDouble("weather.sandstorm.damage", 1.5);
        this.damageInterval = plugin.getConfig().getInt("weather.sandstorm.damage-interval", 80);
        this.pushForce = plugin.getConfig().getDouble("weather.sandstorm.push-force", 1.0);
    }

    @Override
    protected void onStart() {
        for (World world : Bukkit.getWorlds()) {
            world.setStorm(false);
            world.setThundering(false);
            // 沙尘暴天气下设置较短的天气时长，避免被 Bukkit 自动恢复
            world.setWeatherDuration(durationTicks);
        }

        broadcastMessage(Component.text("黄沙漫天，沙尘暴来袭！", NamedTextColor.GOLD));
        broadcastMessage(Component.text("沙尘暴会让你失明并造成伤害，寻找掩体躲避！", NamedTextColor.RED));
    }

    @Override
    protected void tick() {
        tickCounter++;

        for (World world : Bukkit.getWorlds()) {
            if (world.getEnvironment() != World.Environment.NORMAL) continue;

            for (Player player : world.getPlayers()) {
                Location loc = player.getLocation();

                // 室外玩家受沙尘暴影响（使用父类的 isInShelter 方法）
                if (!isInShelter(loc)) {
                    // 失明效果
                    if (tickCounter % 40 == 0) {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 60, 1, false, false));
                    }

                    // 挖掘疲劳
                    if (tickCounter % 60 == 0) {
                        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_DIGGING, 80, 2, false, false));
                    }

                    // 伤害效果，伤害乘以强度
                    if (tickCounter % damageInterval == 0) {
                        player.damage(damageAmount * getIntensityMultiplier());
                        player.sendActionBar(Component.text("沙尘暴正在侵蚀你的身体！快找掩体！", NamedTextColor.GOLD));
                    }

                    // 冲击波推力（较弱于飓风），推力乘以强度
                    if (tickCounter % 15 == 0) {
                        Vector wind = new Vector(
                                random.nextDouble() * 2 - 1,
                                random.nextDouble() * 0.2,
                                random.nextDouble() * 2 - 1
                        ).normalize().multiply(pushForce * getIntensityMultiplier());
                        player.setVelocity(player.getVelocity().add(wind));
                    }

                    // 装备耐久消耗
                    if (tickCounter % 120 == 0) {
                        damageEquipment(player);
                    }

                    // 沙尘暴音效
                    if (tickCounter % 50 == 0) {
                        player.playSound(loc, Sound.ENTITY_PHANTOM_FLAP, 0.3f, 0.8f);
                    }
                }

                // 粒子效果 - 沙和尘埃飘散
                if (tickCounter % 2 == 0) {
                    world.spawnParticle(Particle.SAND, loc.clone().add(0, 3, 0), 4, 3, 1, 3, 0.1);
                    world.spawnParticle(Particle.DUST, loc, 6, 2, 1, 2, 0.05);
                }
            }
        }
    }

    @Override
    protected void onStop() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.removePotionEffect(PotionEffectType.BLINDNESS);
            player.removePotionEffect(PotionEffectType.SLOW_DIGGING);
        }
    }

    /**
     * 消耗玩家装备耐久
     */
    private void damageEquipment(Player player) {
        ItemStack[] armorContents = player.getInventory().getArmorContents();
        for (int i = 0; i < armorContents.length; i++) {
            ItemStack armor = armorContents[i];
            if (armor != null && armor.getType() != Material.AIR) {
                if (random.nextDouble() < 0.15) {
                    ItemMeta meta = armor.getItemMeta();
                    if (meta instanceof Damageable damageable) {
                        // 随机消耗 1-3 点耐久
                        int damage = random.nextInt(3) + 1;
                        int newDamage = damageable.getDamage() + damage;

                        // 装备损坏提示
                        if (newDamage >= armor.getType().getMaxDurability()) {
                            armorContents[i] = null;
                            player.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                                    .append(Component.text("你的装备被沙尘暴磨损坏了！", NamedTextColor.RED)));
                        } else {
                            damageable.setDamage(newDamage);
                            armor.setItemMeta(meta);
                        }
                    }
                }
            }
        }
        player.getInventory().setArmorContents(armorContents);

        // 手持物品也有概率损耗
        ItemStack heldItem = player.getInventory().getItemInMainHand();
        if (heldItem.getType() != Material.AIR && random.nextDouble() < 0.05) {
            ItemMeta heldMeta = heldItem.getItemMeta();
            if (heldMeta instanceof Damageable heldDamageable) {
                heldDamageable.setDamage(heldDamageable.getDamage() + 1);
                heldItem.setItemMeta(heldMeta);
                player.getInventory().setItemInMainHand(heldItem);
            }
        }
    }
}
