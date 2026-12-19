/*
 * Copyright 2019 Maksim Zheravin
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package exchange.core2.tests.integration;

import exchange.core2.core.common.OrderAction;
import exchange.core2.core.common.OrderType;
import exchange.core2.core.common.api.ApiPlaceOrder;
import exchange.core2.core.common.cmd.CommandResultCode;
import exchange.core2.core.common.config.PerformanceConfiguration;
import exchange.core2.tests.util.ExchangeTestContainer;
import exchange.core2.tests.util.L2MarketDataHelper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static exchange.core2.tests.util.TestConstants.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FatFingerRiskControlTest {

    private static final long ETH_BALANCE = 20_000_000_000L;
    private static final long XBT_BALANCE = 100_000_000L;

    private ExchangeTestContainer createContainer() {
        final ExchangeTestContainer container = ExchangeTestContainer.create(PerformanceConfiguration.baseBuilder().build());
        container.initBasicSymbols();
        container.createUserWithMoney(UID_1, CURRENECY_ETH, ETH_BALANCE);
        container.createUserWithMoney(UID_2, CURRENECY_XBT, XBT_BALANCE);
        return container;
    }

    private static ApiPlaceOrder ask(long orderId, long size) {
        return ApiPlaceOrder.builder()
                .uid(UID_1)
                .orderId(orderIdOf(orderId))
                .price(30_000)
                .reservePrice(30_000)
                .size(size)
                .action(OrderAction.ASK)
                .orderType(OrderType.GTC)
                .symbol(SYMBOL_EXCHANGE)
                .build();
    }

    @Test
    @Timeout(10)
    void acceptsOrderBelowLimit() {
        try (final ExchangeTestContainer container = createContainer()) {
            container.submitCommandSync(ask(101, 99_999), CommandResultCode.SUCCESS);
            assertEquals(new L2MarketDataHelper().addAsk(30_000, 99_999).build(),
                    container.requestCurrentOrderBook(SYMBOL_EXCHANGE));
        }
    }

    @Test
    @Timeout(10)
    void acceptsOrderAtLimit() {
        try (final ExchangeTestContainer container = createContainer()) {
            container.submitCommandSync(ask(102, 100_000), CommandResultCode.SUCCESS);
            assertEquals(new L2MarketDataHelper().addAsk(30_000, 100_000).build(),
                    container.requestCurrentOrderBook(SYMBOL_EXCHANGE));
        }
    }

    @Test
    @Timeout(10)
    void rejectsOrderAboveLimitBeforeMatching() throws Exception {
        try (final ExchangeTestContainer container = createContainer()) {
            container.submitCommandSync(ApiPlaceOrder.builder()
                    .uid(UID_2)
                    .orderId(orderIdOf(201))
                    .price(30_000)
                    .reservePrice(30_000)
                    .size(1)
                    .action(OrderAction.BID)
                    .orderType(OrderType.GTC)
                    .symbol(SYMBOL_EXCHANGE)
                    .build(), CommandResultCode.SUCCESS);

            container.submitCommandSync(ask(103, 100_001), cmd -> {
                assertEquals(CommandResultCode.RISK_NSF, cmd.resultCode);
                assertNull(cmd.matcherEvent);
            });

            assertEquals(new L2MarketDataHelper().addBid(30_000, 1).build(),
                    container.requestCurrentOrderBook(SYMBOL_EXCHANGE));
            container.validateUserState(UID_1, profile -> {
                assertEquals(ETH_BALANCE, profile.getAccounts().get(CURRENECY_ETH));
                assertTrue(profile.fetchIndexedOrders().isEmpty());
            });
        }
    }
}
