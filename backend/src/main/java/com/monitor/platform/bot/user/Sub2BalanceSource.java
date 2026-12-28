package com.monitor.platform.bot.user;

/**
 * 机器人加款时上报给 Sub2API 的 {@code source} 取值，用于区分不同入账来源。
 */
public final class Sub2BalanceSource {

    /** 管理员通过 QQ 机器人手工充值。 */
    public static final String BOT_MANUAL_RECHARGE = "bot_manual_recharge";

    /** QQ 机器人每日抽奖奖励。 */
    public static final String BOT_LOTTERY = "bot_lottery";

    private Sub2BalanceSource() {
    }
}
