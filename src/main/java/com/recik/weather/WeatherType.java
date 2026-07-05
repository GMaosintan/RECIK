package com.recik.weather;

import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * 极端天气类型枚举
 */
public enum WeatherType {

    HURRICANE("飓风", NamedTextColor.DARK_RED, "\u26A1"),
    ACID_RAIN("酸雨", NamedTextColor.DARK_GREEN, "\u2614"),
    TSUNAMI("海啸", NamedTextColor.BLUE, "\uD83C\uDF0A"),
    BLIZZARD("极寒", NamedTextColor.AQUA, "\u2744"),
    SANDSTORM("沙尘暴", NamedTextColor.GOLD, "\uD83C\uDFDC");

    private final String displayName;
    private final TextColor color;
    private final String icon;

    WeatherType(String displayName, TextColor color, String icon) {
        this.displayName = displayName;
        this.color = color;
        this.icon = icon;
    }

    public String getDisplayName() {
        return displayName;
    }

    public TextColor getColor() {
        return color;
    }

    public String getIcon() {
        return icon;
    }

    /**
     * 通过名称解析天气类型
     */
    public static WeatherType fromName(String name) {
        return switch (name.toLowerCase()) {
            case "hurricane", "飓风" -> HURRICANE;
            case "acidrain", "acid_rain", "酸雨" -> ACID_RAIN;
            case "tsunami", "海啸" -> TSUNAMI;
            case "blizzard", "极寒" -> BLIZZARD;
            case "sandstorm", "sand_storm", "沙尘暴" -> SANDSTORM;
            default -> null;
        };
    }
}
