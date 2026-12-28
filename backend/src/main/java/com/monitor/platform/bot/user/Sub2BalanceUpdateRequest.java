package com.monitor.platform.bot.user;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/**
 * Sub2API 管理员余额调整请求。
 *
 * <p>机器人只使用 {@code add}，不开放 {@code set} / {@code subtract}。</p>
 *
 * <p>{@code balance_type} 与 {@code source} 必须由调用方显式给出，上游据此决定入账的余额桶与来源。</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record Sub2BalanceUpdateRequest(
        BigDecimal balance,
        String operation,
        String notes,
        @JsonProperty("balance_type") Sub2BalanceType balanceType,
        String source
) {
}
