package com.monitor.platform.bot.user;

import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Sub2API 管理员加款的余额桶类型。
 *
 * <p>Sub2API 将余额分为正常余额与奖励余额；机器人每条入账路径都必须显式声明自己的桶，
 * 不能依赖上游默认值，否则手工充值与抽奖奖励会被记到同一个桶里。</p>
 */
public enum Sub2BalanceType {

    /** 管理员手工充值，进入正常余额。 */
    NORMAL("normal"),

    /** 每日抽奖奖励，进入奖励余额。 */
    REWARD("reward");

    private final String value;

    Sub2BalanceType(String value) {
        this.value = value;
    }

    /** 序列化到 JSON {@code balance_type} 字段的取值。 */
    @JsonValue
    public String value() {
        return value;
    }
}
