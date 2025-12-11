package com.example.giftcodemod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class GiftCodeCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("giftcode")
                // 1. 玩家兑换: /giftcode redeem <码>
                .then(Commands.literal("redeem")
                        .then(Commands.argument("code", StringArgumentType.word())
                                .executes(ctx -> redeem(ctx.getSource(), StringArgumentType.getString(ctx, "code")))
                        )
                )
                // --- 以下全是 OP 指令 ---
                // 2. 创建: /giftcode create <码> <类型> <次数>
                .then(Commands.literal("create")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("code", StringArgumentType.word())
                                .then(Commands.literal("once").executes(ctx -> create(ctx.getSource(), StringArgumentType.getString(ctx, "code"), CodeEntry.Type.GLOBAL_ONCE, 1)))
                                .then(Commands.literal("per_player").executes(ctx -> create(ctx.getSource(), StringArgumentType.getString(ctx, "code"), CodeEntry.Type.PER_PLAYER, 1)))
                                .then(Commands.literal("infinite").executes(ctx -> create(ctx.getSource(), StringArgumentType.getString(ctx, "code"), CodeEntry.Type.INFINITE, 999)))
                                .then(Commands.literal("limit")
                                        .then(Commands.argument("count", IntegerArgumentType.integer(1))
                                                .executes(ctx -> create(ctx.getSource(), StringArgumentType.getString(ctx, "code"), CodeEntry.Type.LIMITED_COUNT, IntegerArgumentType.getInteger(ctx, "count")))
                                        )
                                )
                        )
                )
                // 3. 添加手中物品: /giftcode addhand <码>
                .then(Commands.literal("addhand")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("code", StringArgumentType.word())
                                .executes(ctx -> addHand(ctx.getSource(), StringArgumentType.getString(ctx, "code")))
                        )
                )
                // 4. 添加指令奖励: /giftcode addcmd <码> <指令>
                .then(Commands.literal("addcmd")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("code", StringArgumentType.word())
                                .then(Commands.argument("command", StringArgumentType.greedyString())
                                        .executes(ctx -> addCmd(ctx.getSource(), StringArgumentType.getString(ctx, "code"), StringArgumentType.getString(ctx, "command")))
                                )
                        )
                )
                // 5. 删除: /giftcode delete <码>
                .then(Commands.literal("delete")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("code", StringArgumentType.word())
                                .executes(ctx -> delete(ctx.getSource(), StringArgumentType.getString(ctx, "code")))
                        )
                )
                // 6. 查询详情: /giftcode info <码>
                .then(Commands.literal("info")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("code", StringArgumentType.word())
                                .executes(ctx -> info(ctx.getSource(), StringArgumentType.getString(ctx, "code")))
                        )
                )
        );
    }

    private static int create(CommandSourceStack source, String code, CodeEntry.Type type, int count) {
        CodeStorage storage = CodeStorage.get(source.getServer().overworld());
        if (storage.getCode(code) != null) {
            source.sendFailure(Component.literal("§c兑换码 " + code + " 已存在！"));
            return 0;
        }
        CodeEntry entry = new CodeEntry();
        entry.type = type;
        entry.maxUses = count;
        storage.putCode(code, entry);
        source.sendSuccess(() -> Component.literal("§a成功创建兑换码: §e" + code + " §7(模式: " + type.name() + ")"), true);
        source.sendSuccess(() -> Component.literal("§7下一步: 手持物品输入 /giftcode addhand " + code), false);
        return 1;
    }

    private static int addHand(CommandSourceStack source, String code) {
        try {
            ServerPlayer player = source.getPlayerOrException();
            CodeStorage storage = CodeStorage.get(source.getServer().overworld());
            CodeEntry entry = storage.getCode(code);
            if (entry == null) {
                source.sendFailure(Component.literal("§c找不到兑换码: " + code));
                return 0;
            }
            ItemStack stack = player.getMainHandItem();
            if (stack.isEmpty()) {
                source.sendFailure(Component.literal("§c你手里没有物品！"));
                return 0;
            }
            entry.rewards.add(stack.copy());
            storage.setDirty();
            source.sendSuccess(() -> Component.literal("§a已将物品 §f" + stack.getDisplayName().getString() + "x" + stack.getCount() + " §a加入兑换码 §e" + code), true);
        } catch (Exception e) {
            source.sendFailure(Component.literal("§c只能由玩家执行。"));
        }
        return 1;
    }

    private static int addCmd(CommandSourceStack source, String code, String cmd) {
        CodeStorage storage = CodeStorage.get(source.getServer().overworld());
        CodeEntry entry = storage.getCode(code);
        if (entry == null) {
            source.sendFailure(Component.literal("§c找不到兑换码: " + code));
            return 0;
        }
        entry.commands.add(cmd);
        storage.setDirty();
        source.sendSuccess(() -> Component.literal("§a已添加指令奖励: §7" + cmd), true);
        return 1;
    }

    private static int delete(CommandSourceStack source, String code) {
        CodeStorage storage = CodeStorage.get(source.getServer().overworld());
        if (storage.getCode(code) == null) {
            source.sendFailure(Component.literal("§c找不到兑换码: " + code));
            return 0;
        }
        storage.removeCode(code);
        source.sendSuccess(() -> Component.literal("§c已删除兑换码: " + code), true);
        return 1;
    }

    private static int info(CommandSourceStack source, String code) {
        CodeStorage storage = CodeStorage.get(source.getServer().overworld());
        CodeEntry entry = storage.getCode(code);
        if (entry == null) {
            source.sendFailure(Component.literal("§c找不到兑换码: " + code));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("§e=== 兑换码详情: " + code + " ==="), false);
        source.sendSuccess(() -> Component.literal("§7类型: " + entry.type + " | 剩余次数: " + (entry.type == CodeEntry.Type.INFINITE ? "无限" : (entry.maxUses - entry.currentUses))), false);
        source.sendSuccess(() -> Component.literal("§7包含物品数: " + entry.rewards.size()), false);
        source.sendSuccess(() -> Component.literal("§7包含指令数: " + entry.commands.size()), false);
        return 1;
    }

    private static int redeem(CommandSourceStack source, String code) {
        try {
            ServerPlayer player = source.getPlayerOrException();
            CodeStorage storage = CodeStorage.get(source.getServer().overworld());
            CodeEntry entry = storage.getCode(code);

            if (entry == null) {
                source.sendFailure(Component.literal("§c兑换码不存在。"));
                return 0;
            }
            if (entry.type == CodeEntry.Type.PER_PLAYER && entry.redeemedPlayers.contains(player.getUUID())) {
                source.sendFailure(Component.literal("§c你已经领过这个礼包了。"));
                return 0;
            }
            if (entry.type != CodeEntry.Type.INFINITE && entry.type != CodeEntry.Type.PER_PLAYER && entry.currentUses >= entry.maxUses) {
                source.sendFailure(Component.literal("§c手慢了，礼包已领完。"));
                return 0;
            }

            // 发放物品
            for (ItemStack reward : entry.rewards) {
                if (!player.getInventory().add(reward.copy())) {
                    player.drop(reward.copy(), false);
                    source.sendSuccess(() -> Component.literal("§e背包已满，物品已掉落。"), false);
                }
            }
            // 发放指令
            for (String cmd : entry.commands) {
                source.getServer().getCommands().performPrefixedCommand(
                        source.getServer().createCommandSourceStack().withSuppressedOutput().withPermission(2),
                        cmd.replace("%player%", player.getScoreboardName())
                );
            }

            // 更新数据
            entry.currentUses++;
            entry.redeemedPlayers.add(player.getUUID());
            if (entry.type == CodeEntry.Type.GLOBAL_ONCE) storage.removeCode(code);
            else storage.setDirty();

            source.sendSuccess(() -> Component.literal("§a兑换成功！"), false);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.literal("§c只有玩家可以使用此指令。"));
            return 0;
        }
    }
}