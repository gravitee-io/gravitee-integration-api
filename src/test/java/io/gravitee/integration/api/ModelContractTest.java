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
package io.gravitee.integration.api;

import static org.assertj.core.api.Assertions.assertThat;

import io.gravitee.integration.api.command.subscribe.SubscribeCommand;
import io.gravitee.integration.api.command.subscribe.SubscribeReply;
import io.gravitee.integration.api.model.BrokerUsernameCheckResult;
import io.gravitee.integration.api.model.MessageVpnRef;
import io.gravitee.integration.api.model.ProviderIdentity;
import io.gravitee.integration.api.model.Subscription;
import io.gravitee.integration.api.model.SubscriptionResult;
import io.gravitee.integration.api.model.SubscriptionType;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ModelContractTest {

    @Test
    void mtlsSubscribeRoundTrips() {
        var command = new SubscribeCommand(
            "api",
            Subscription.builder()
                .graviteeSubscriptionId("s")
                .type(SubscriptionType.MTLS)
                .clientCertificateCn("app-cn")
                .metadata(Map.of("planId", "p"))
                .build()
        );

        SubscribeCommand read = SerDeTestSupport.roundTripCommand(command);

        assertThat(read.getPayload()).isEqualTo(command.getPayload());
        assertThat(read.getPayload().subscription().type()).isEqualTo(SubscriptionType.MTLS);
        assertThat(read.getPayload().subscription().clientCertificateCn()).isEqualTo("app-cn");
    }

    @Test
    void subscribeReplyCarriesIdentityAndCheck() {
        var vpn = new MessageVpnRef("svc-1", "vpn-1");
        var result = SubscriptionResult.builder()
            .graviteeSubscriptionId("s")
            .identity(new ProviderIdentity("reg", "ar", "org"))
            .brokerCheck(
                List.of(
                    new BrokerUsernameCheckResult(vpn, BrokerUsernameCheckResult.Outcome.FOREIGN, null),
                    new BrokerUsernameCheckResult(
                        new MessageVpnRef("svc-2", "vpn-2"),
                        BrokerUsernameCheckResult.Outcome.CANNOT_RUN,
                        BrokerUsernameCheckResult.CannotRunReason.MANAGEMENT_PORT_UNREACHABLE
                    )
                )
            )
            .build();
        var reply = new SubscribeReply("cmd-1", result);

        SubscribeReply read = SerDeTestSupport.roundTripReply(reply);

        assertThat(SerDeTestSupport.toJson(reply)).contains("\"organizationId\":\"org\"");
        assertThat(read.getPayload()).isEqualTo(reply.getPayload());
        assertThat(read.getPayload().subscription().identity().registrationId()).isEqualTo("reg");
        assertThat(read.getPayload().subscription().brokerCheck()).hasSize(2);
    }

    @Test
    void oldShapeSubscribeReplyDeserializes() {
        String json = """
            {"id":"r-1","commandId":"cmd-1","type":"SUBSCRIBE","commandStatus":"SUCCEEDED",
             "payload":{"subscription":{"graviteeSubscriptionId":"s","apiKey":"k","metadata":{"planId":"p"}}}}
            """;

        SubscribeReply read = SerDeTestSupport.readReply("SUBSCRIBE", json);

        assertThat(read.getPayload().subscription().apiKey()).isEqualTo("k");
        assertThat(read.getPayload().subscription().identity()).isNull();
        assertThat(read.getPayload().subscription().brokerCheck()).isNull();
    }

    @Test
    void oldConstructorsCompile() {
        var subscription = new Subscription("s", "app", "App", SubscriptionType.API_KEY, Map.of());
        var result = new SubscriptionResult("s", Map.of(), "k");

        assertThat(subscription.clientCertificateCn()).isNull();
        assertThat(result.identity()).isNull();
        assertThat(result.brokerCheck()).isNull();
    }
}
