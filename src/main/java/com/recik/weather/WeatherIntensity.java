package com.recik.weather;

import net.kyori.adventure.text.format.NamedTextColor;

/**
 * 天气强度等级
 */
public enum WeatherIntensity {

    LOW("低", 0.5, NamedTextColor.GREEN),
    MEDIUM("中", 1.0, NamedTextColor.YELLOW),
    HIGH("高", 1.8, NamedTextColor.RED);

    private final String displayName;
    private final double damageMultiplier;
    private final NamedTextColor color;

    WeatherIntensity(String displayName, double damageMultiplier, NamedTextColor color) {
        this.displayName = displayName;
        this.damageMultiplier = damageMultiplier;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getDamageMultiplier() {
        return damageMultiplier;
    }

    public NamedTextColor getColor() {
        return color;
    }

    /**
     * 通过名称解析强度
     */
    public static WeatherIntensity fromName(String name) {
        return switch (name.toLowerCase()) {
            case "low", "低" -> LOW;
            case "medium", "mid", "中" -> MEDIUM;
            case "high", "高" -> HIGH;
            default -> null;
        };
    }
}
