package com.monitor.platform.bot;

import com.monitor.platform.bot.identity.Sub2ApiUserCache;
import com.monitor.platform.bot.usage.Sub2UserUsageReader;
import com.monitor.platform.bot.user.Sub2BalanceSource;
import com.monitor.platform.bot.user.Sub2BalanceType;
import com.monitor.platform.bot.user.Sub2UserAdminClient;
import com.monitor.platform.collector.repository.PlatformRepository;
import com.monitor.platform.collector.repository.entity.PlatformEntity;
import com.monitor.platform.common.time.BusinessTime;
import com.monitor.platform.pool.PoolAdminKeyResolver;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BotLotteryServiceTest {

    private static final BotLotterySettings SETTINGS = new BotLotterySettings(
            true,
            new BigDecimal("10"),
            new BigDecimal("0.03"),
            new BigDecimal("0.8"),
            new BigDecimal("1.2"),
            new BigDecimal("5"),
            new BigDecimal("50"));

    @Test
    void shouldCalculateRatioAndRandomMultiplier() {
        assertEquals(new BigDecimal("0.72"), BotLotteryService.calculateReward(
                new BigDecimal("20"), SETTINGS, new BigDecimal("1.2")));
    }

    @Test
    void shouldApplyOnlyUpperRewardCap() {
        assertEquals(new BigDecimal("5.00"), BotLotteryService.calculateReward(
                new BigDecimal("500"), SETTINGS, new BigDecimal("1.2")));
        assertEquals(new BigDecimal("0.00"), BotLotteryService.calculateReward(
                new BigDecimal("0.01"), SETTINGS, new BigDecimal("0.8")));
    }

    @Test
    void shouldUsePreviousCompleteCalendarDay() {
        BotLotteryService.UsageWindow window = BotLotteryService.usageWindowFor(LocalDate.of(2026, 10, 28));

        assertEquals(OffsetDateTime.parse("2026-10-27T00:00:00+08:00"), window.start());
        assertEquals(OffsetDateTime.parse("2026-10-28T00:00:00+08:00"), window.end());
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldCreditLotteryRewardToRewardBucket() {
        BotLotterySettingsService settingsService = mock(BotLotterySettingsService.class);
        BotLotteryDrawRepository drawRepository = mock(BotLotteryDrawRepository.class);
        BotEmailBindingService bindingService = mock(BotEmailBindingService.class);
        Sub2ApiUserCache userCache = mock(Sub2ApiUserCache.class);
        Sub2UserUsageReader usageReader = mock(Sub2UserUsageReader.class);
        PlatformRepository platformRepository = mock(PlatformRepository.class);
        PoolAdminKeyResolver adminKeyResolver = mock(PoolAdminKeyResolver.class);
        Sub2UserAdminClient adminClient = mock(Sub2UserAdminClient.class);
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOps = mock(ValueOperations.class);

        PlatformEntity platform = new PlatformEntity();
        platform.setUrl("https://sub2.example.com");
        platform.setStatus(true);
        platform.setPoolMonitoringEnabled(true);

        when(settingsService.current()).thenReturn(SETTINGS);
        when(bindingService.trustedEmail(10001L)).thenReturn(Optional.of("alice@example.com"));
        when(usageReader.isAvailable()).thenReturn(true);
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(platformRepository.findAll()).thenReturn(List.of(platform));
        when(adminKeyResolver.resolve(platform)).thenReturn(Optional.of("admin-key"));
        when(userCache.userId("alice@example.com")).thenReturn(Optional.of(7L));
        when(usageReader.actualCostByUser(eq(7L), any(OffsetDateTime.class), any(OffsetDateTime.class)))
                .thenReturn(new BigDecimal("1000"));
        when(drawRepository.reservedBudget(any(LocalDate.class), any(OffsetDateTime.class)))
                .thenReturn(BigDecimal.ZERO);

        LocalDate today = LocalDate.now(BusinessTime.ZONE);
        BotLotteryService service = new BotLotteryService(settingsService, drawRepository, bindingService,
                userCache, usageReader, platformRepository, adminKeyResolver, adminClient, redis);

        String result = service.draw(10001L);

        assertTrue(result.contains("奖励已发放"), result);
        verify(adminClient).updateBalance(
                eq("https://sub2.example.com"),
                eq("admin-key"),
                eq(7L),
                eq(new BigDecimal("5.00")),
                eq("QQ机器人每日抽奖奖励 " + today),
                eq(Sub2BalanceType.REWARD),
                eq(Sub2BalanceSource.BOT_LOTTERY),
                eq("qq-lottery-" + today + "-10001"));
    }
}
