package top.szzz666.KokonaLike;


import top.szzz666.KokonaLike.config.LikeData;
import top.szzz666.KokonaLike.config.MyConfig;
import top.szzz666.command.CommandManage;
import top.szzz666.plugin.KokonaPlugin;
import top.szzz666.plugin.PluginBase;
import top.szzz666.qq.ws.WebSocketServer;

import static top.szzz666.KokonaLike.config.MyConfig.*;
import static top.szzz666.command.Command.PERM_ALL;
import static top.szzz666.command.Command.SCOPE_BOTH;
import static top.szzz666.qq.send.Send.*;
import static top.szzz666.tools.TaskUtil.Cron;


@KokonaPlugin(name = "KokonaLike")
public class KokonaLikelMain extends PluginBase {
    public static PluginBase plugin;


    @Override
    public void onLoad() {
        plugin = this;
        MyConfig.initConfig();
        LikeData.init();
        plugin.getLogger().info("{} 插件读取...", this.getName());
    }

    @Override
    public void onEnable() {
        CommandManage.register(trigger_key, "给你的主页点赞", "点赞",
                PERM_ALL, SCOPE_BOTH, (event, commandName, args) -> {

                    long user_id = event.getUser_id();
                    // 检查每日点赞次数限制
                    int usedCount = LikeData.getLikeCount(user_id);
                    if (usedCount >= like_times_per_day) {
                        String limitMsg = like_limit_msg
                                .replace("%used%", String.valueOf(usedCount))
                                .replace("%max%", String.valueOf(like_times_per_day));
                        if (event.isMineGroupMessage()) {
                            event.send(GroupAtReplyMsg(event.getGroup_id(), user_id, event.getMessage_id(), "\n" + limitMsg));
                        }
                        if (event.isPrivateMessage()) {
                            event.send(PrivateTextMsg(user_id, limitMsg));
                        }
                        return;
                    }
                    if (event.isMineGroupMessage()) {
                        event.send(GroupAtReplyMsg(event.getGroup_id(), user_id, event.getMessage_id(), "\n" + reply_msg));
                    }
                    if (event.isPrivateMessage()) {
                        event.send(PrivateTextMsg(user_id, reply_msg));
                    }
                    event.send(LikeMsg(user_id, like_times));
                    LikeData.incrementLikeCount(user_id);

                });
        startAutoLike();
        plugin.getLogger().info("{}  插件已启用", this.getName());
    }

    @Override
    public void onDisable() {
        plugin.getLogger().info("{} 插件已关闭", this.getName());
    }

    //启动自动点赞定时任务
    public static void startAutoLike() {

        if (!auto_like) {
            plugin.getLogger().info("自动点赞已关闭");
            return;
        }

        for (String cron : auto_like_uid.keySet()) {
            long uid = auto_like_uid.get(cron);
            Cron(() -> {
                int usedCount = LikeData.getLikeCount(uid);
                if (usedCount >= like_times_per_day) {
                    plugin.getLogger().info("自动点赞跳过: QQ号：{} 今日已达上限 ({}/{})", uid, usedCount, like_times_per_day);
                    return;
                }
                WebSocketServer.QQbroadcast(LikeMsg(uid, like_times));
                WebSocketServer.QQbroadcast(PrivateTextMsg(uid, auto_like_reply_msg));
                LikeData.incrementLikeCount(uid);
                plugin.getLogger().info("已执行自动点赞任务: QQ号：{}", uid);
            }, cron);
        }
        plugin.getLogger().info("自动点赞定时任务已启动，共 {} 个任务", auto_like_uid.size());
    }

}
