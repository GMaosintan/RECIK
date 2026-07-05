package com.recik.command;

import com.recik.RecikPlugin;
import com.recik.weather.WeatherIntensity;
import com.recik.weather.WeatherType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * RECIK 天气插件命令处理器
 */
public class WeatherCommand implements TabExecutor {

    private final RecikPlugin plugin;
    private final Random random = new Random();

    public WeatherCommand(RecikPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sendStatus(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "help":
                sendHelp(sender);
                return true;
            case "status":
                sendStatus(sender);
                return true;
            case "force":
                if (!sender.hasPermission("recik.admin")) {
                    sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                            .append(Component.text("你没有权限使用此命令！", NamedTextColor.WHITE)));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                            .append(Component.text("用法: /recik force <type> [游戏日数] [强度]", NamedTextColor.WHITE)));
                    return true;
                }
                forceWeather(sender, args);
                return true;
            case "stop":
                if (!sender.hasPermission("recik.admin")) {
                    sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                            .append(Component.text("你没有权限使用此命令！", NamedTextColor.WHITE)));
                    return true;
                }
                stopWeather(sender);
                return true;
            case "skip":
                if (!sender.hasPermission("recik.admin")) {
                    sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                            .append(Component.text("你没有权限使用此命令！", NamedTextColor.WHITE)));
                    return true;
                }
                skipWeather(sender);
                return true;
            case "intensity":
                if (!sender.hasPermission("recik.admin")) {
                    sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                            .append(Component.text("你没有权限使用此命令！", NamedTextColor.WHITE)));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                            .append(Component.text("用法: /recik intensity <low/medium/high>", NamedTextColor.WHITE)));
                    return true;
                }
                setIntensity(sender, args[1]);
                return true;
            case "reload":
                if (!sender.hasPermission("recik.admin")) {
                    sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                            .append(Component.text("你没有权限使用此命令！", NamedTextColor.WHITE)));
                    return true;
                }
                reloadPlugin(sender);
                return true;
            case "version":
                sendVersion(sender);
                return true;
            default:
                sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                        .append(Component.text("未知子命令。使用 /recik help 查看帮助。", NamedTextColor.WHITE)));
                return true;
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> subCommands = new ArrayList<>();
            subCommands.add("help");
            subCommands.add("status");
            subCommands.add("version");
            if (sender.hasPermission("recik.admin")) {
                subCommands.add("force");
                subCommands.add("stop");
                subCommands.add("skip");
                subCommands.add("intensity");
                subCommands.add("reload");
            }
            return filterStartsWith(subCommands, args[0]);
        }

        // args[1] - force 子命令的天气类型
        if (args.length == 2 && args[0].equalsIgnoreCase("force") && sender.hasPermission("recik.admin")) {
            return filterStartsWith(List.of("hurricane", "acidrain", "tsunami", "blizzard", "sandstorm"), args[1]);
        }

        // args[2] - force 子命令的游戏日数
        if (args.length == 3 && args[0].equalsIgnoreCase("force") && sender.hasPermission("recik.admin")) {
            return filterStartsWith(List.of("0.5", "1", "1.5", "2"), args[2]);
        }

        // args[3] - force 子命令的强度
        if (args.length == 4 && args[0].equalsIgnoreCase("force") && sender.hasPermission("recik.admin")) {
            return filterStartsWith(List.of("low", "medium", "high"), args[3]);
        }

        // args[1] - intensity 子命令的强度
        if (args.length == 2 && args[0].equalsIgnoreCase("intensity") && sender.hasPermission("recik.admin")) {
            return filterStartsWith(List.of("low", "medium", "high"), args[1]);
        }

        return Collections.emptyList();
    }

    private void sendStatus(CommandSender sender) {
        sender.sendMessage(Component.text("========== ", NamedTextColor.GREEN)
                .append(Component.text("RECIK 天气状态", NamedTextColor.YELLOW))
                .append(Component.text(" ==========", NamedTextColor.GREEN)));

        if (plugin.getWeatherManager() == null) {
            sender.sendMessage(Component.text("天气管理器未初始化", NamedTextColor.RED));
            return;
        }

        var current = plugin.getWeatherManager().getCurrentWeather();
        if (current != null && current.isActive()) {
            sender.sendMessage(Component.text("当前天气: ", NamedTextColor.YELLOW)
                    .append(Component.text(current.getWeatherType().getIcon() + " ", current.getWeatherType().getColor()))
                    .append(Component.text(current.getWeatherType().getDisplayName(), current.getWeatherType().getColor())));
            sender.sendMessage(Component.text("强度: ", NamedTextColor.YELLOW)
                    .append(Component.text(current.getIntensity().getDisplayName(), current.getIntensity().getColor())));
            sender.sendMessage(Component.text("剩余时间: ", NamedTextColor.YELLOW)
                    .append(Component.text((current.getRemainingTicks() / 20) + " 秒 (约 "
                            + (current.getRemainingTicks() / 24000.0) + " 游戏日)", NamedTextColor.AQUA)));
        } else {
            int days = plugin.getWeatherManager().getDaysUntilNext();
            sender.sendMessage(Component.text("当前天气: ", NamedTextColor.YELLOW)
                    .append(Component.text("平静", NamedTextColor.GREEN)));
            sender.sendMessage(Component.text("距离下次极端天气: ", NamedTextColor.YELLOW)
                    .append(Component.text(days + " 游戏日", NamedTextColor.AQUA)));
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("========== ", NamedTextColor.GREEN)
                .append(Component.text("RECIK 帮助", NamedTextColor.YELLOW))
                .append(Component.text(" ==========", NamedTextColor.GREEN)));
        sender.sendMessage(Component.text("/recik", NamedTextColor.YELLOW)
                .append(Component.text(" - 查看天气状态", NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("/recik help", NamedTextColor.YELLOW)
                .append(Component.text(" - 显示此帮助", NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("/recik status", NamedTextColor.YELLOW)
                .append(Component.text(" - 查看天气状态", NamedTextColor.WHITE)));
        sender.sendMessage(Component.text("/recik version", NamedTextColor.YELLOW)
                .append(Component.text(" - 查看插件版本", NamedTextColor.WHITE)));

        if (sender.hasPermission("recik.admin")) {
            sender.sendMessage(Component.text("", NamedTextColor.WHITE));
            sender.sendMessage(Component.text("管理员命令:", NamedTextColor.GOLD));
            sender.sendMessage(Component.text("/recik force <type> [游戏日数] [强度]", NamedTextColor.YELLOW)
                    .append(Component.text(" - 强制触发天气 (0.5-2游戏日)", NamedTextColor.WHITE)));
            sender.sendMessage(Component.text("  类型: hurricane/acidrain/tsunami/blizzard/sandstorm", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("  天数: 0.5-2 (默认随机)", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("  强度: low/medium/high (默认随机)", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("/recik intensity <强度>", NamedTextColor.YELLOW)
                    .append(Component.text(" - 修改当前天气强度 (low/medium/high)", NamedTextColor.WHITE)));
            sender.sendMessage(Component.text("/recik stop", NamedTextColor.YELLOW)
                    .append(Component.text(" - 停止当前天气", NamedTextColor.WHITE)));
            sender.sendMessage(Component.text("/recik skip", NamedTextColor.YELLOW)
                    .append(Component.text(" - 跳过等待，立即触发随机天气", NamedTextColor.WHITE)));
            sender.sendMessage(Component.text("/recik reload", NamedTextColor.YELLOW)
                    .append(Component.text(" - 重载配置", NamedTextColor.WHITE)));
        }
    }

    private void forceWeather(CommandSender sender, String[] args) {
        // 解析天气类型
        WeatherType weatherType = WeatherType.fromName(args[1]);
        if (weatherType == null) {
            sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                    .append(Component.text("无效的天气类型！可用: hurricane, acidrain, tsunami, blizzard, sandstorm", NamedTextColor.WHITE)));
            return;
        }

        // 解析游戏日数（可选，默认随机 0.5-2）
        double durationGameDays;
        if (args.length >= 3) {
            try {
                durationGameDays = Double.parseDouble(args[2]);
                if (durationGameDays < 0.5 || durationGameDays > 2.0) {
                    sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                            .append(Component.text("游戏日数必须在 0.5 到 2.0 之间！", NamedTextColor.WHITE)));
                    return;
                }
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                        .append(Component.text("无效的天数参数！请输入 0.5 到 2.0 之间的数字", NamedTextColor.WHITE)));
                return;
            }
        } else {
            // 随机 0.5-2 游戏日
            durationGameDays = 0.5 + random.nextDouble() * 1.5;
        }

        // 解析强度（可选，默认随机）
        WeatherIntensity intensity;
        if (args.length >= 4) {
            intensity = WeatherIntensity.fromName(args[3]);
            if (intensity == null) {
                sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                        .append(Component.text("无效的强度参数！可用: low, medium, high", NamedTextColor.WHITE)));
                return;
            }
        } else {
            // 随机强度
            intensity = WeatherIntensity.values()[random.nextInt(WeatherIntensity.values().length)];
        }

        if (plugin.getWeatherManager().forceWeather(weatherType, durationGameDays, intensity)) {
            sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                    .append(Component.text("已强制触发 ", NamedTextColor.WHITE))
                    .append(Component.text(weatherType.getDisplayName(), weatherType.getColor()))
                    .append(Component.text(" [", NamedTextColor.GRAY))
                    .append(Component.text(intensity.getDisplayName(), intensity.getColor()))
                    .append(Component.text("]", NamedTextColor.GRAY))
                    .append(Component.text(" 时长: " + durationGameDays + " 游戏日", NamedTextColor.AQUA)));
        } else {
            sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                    .append(Component.text("已有天气正在进行中！", NamedTextColor.WHITE)));
        }
    }

    private void setIntensity(CommandSender sender, String intensityArg) {
        WeatherIntensity intensity = WeatherIntensity.fromName(intensityArg);
        if (intensity == null) {
            sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                    .append(Component.text("无效的强度参数！可用: low, medium, high", NamedTextColor.WHITE)));
            return;
        }

        if (plugin.getWeatherManager().setCurrentIntensity(intensity)) {
            sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                    .append(Component.text("当前天气强度已调整为 ", NamedTextColor.WHITE))
                    .append(Component.text(intensity.getDisplayName(), intensity.getColor())));
        } else {
            sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                    .append(Component.text("当前没有正在进行的天气。", NamedTextColor.WHITE)));
        }
    }

    private void stopWeather(CommandSender sender) {
        if (plugin.getWeatherManager().stopCurrentWeather()) {
            sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                    .append(Component.text("当前天气已停止。", NamedTextColor.WHITE)));
        } else {
            sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.RED)
                    .append(Component.text("没有正在进行的天气。", NamedTextColor.WHITE)));
        }
    }

    private void skipWeather(CommandSender sender) {
        plugin.getWeatherManager().skipToNext();
        sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                .append(Component.text("已跳过等待，新的极端天气即将到来！", NamedTextColor.WHITE)));
    }

    private void reloadPlugin(CommandSender sender) {
        plugin.reloadConfig();
        sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                .append(Component.text("配置已重载！", NamedTextColor.WHITE)));
    }

    private void sendVersion(CommandSender sender) {
        sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                .append(Component.text("版本: ", NamedTextColor.YELLOW))
                .append(Component.text(plugin.getPluginMeta().getVersion(), NamedTextColor.AQUA)));
        sender.sendMessage(Component.text("[RECIK] ", NamedTextColor.GREEN)
                .append(Component.text("Paper API: ", NamedTextColor.YELLOW))
                .append(Component.text(plugin.getServer().getBukkitVersion(), NamedTextColor.AQUA)));
    }

    private List<String> filterStartsWith(List<String> list, String prefix) {
        List<String> result = new ArrayList<>();
        for (String s : list) {
            if (s.toLowerCase().startsWith(prefix.toLowerCase())) {
                result.add(s);
            }
        }
        return result;
    }
}
