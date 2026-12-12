/*
 * Copyright © 2015 The Gravitee team (http://gravitee.io)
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

package io.gravitee.integration.api.command.subscribe;

import io.gravitee.exchange.api.command.Payload;
import io.gravitee.integration.api.command.IntegrationCommand;
import io.gravitee.integration.api.command.IntegrationCommandType;
import io.gravitee.integration.api.model.BrokerUsernameCheckRequest;
import io.gravitee.integration.api.model.Subscription;
import java.util.Map;
import lombok.EqualsAndHashCode;

/**
 * @author Remi Baptiste (remi.baptiste at graviteesource.com)
 * @author GraviteeSource Team
 */
@EqualsAndHashCode(callSuper = true)
public class SubscribeCommand extends IntegrationCommand<SubscribeCommand.Payload> {

    public SubscribeCommand() {
        super(IntegrationCommandType.SUBSCRIBE);
    }

    public SubscribeCommand(final SubscribeCommand.Payload subscribeCommandPayload) {
        this();
        this.payload = subscribeCommandPayload;
    }

    public SubscribeCommand(String apiId, Subscription subscription) {
        this(new Payload(apiId, subscription));
    }

    /**
     * @param sentAtEpochMs when APIM sent the command, so the agent can drop it once {@code commandTimeoutMs} has passed
     * @param brokerCheck set when the agent must check the client username on the brokers before subscribing
     * @param subscriptionValues values the consumer entered in the subscription form, by field name (e.g. {@code airport -> "KABQ,KJFK"}).
     *     Kept apart from {@link Subscription#metadata()} to avoid key collisions with it. Null or empty when there are none.
     *     Send them only to an agent that declared
     *     {@link io.gravitee.integration.api.command.hello.HelloCommand#CAPABILITY_SUBSCRIPTION_VALUES} in its HELLO.
     */
    public record Payload(
        String apiId,
        Subscription subscription,
        Long sentAtEpochMs,
        Long commandTimeoutMs,
        BrokerUsernameCheckRequest brokerCheck,
        Map<String, String> subscriptionValues
    ) implements io.gravitee.exchange.api.command.Payload {
        public Payload(String apiId, Subscription subscription) {
            this(apiId, subscription, null, null, null);
        }

        public Payload(
            String apiId,
            Subscription subscription,
            Long sentAtEpochMs,
            Long commandTimeoutMs,
            BrokerUsernameCheckRequest brokerCheck
        ) {
            this(apiId, subscription, sentAtEpochMs, commandTimeoutMs, brokerCheck, null);
        }
    }
}
