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

import io.gravitee.integration.api.command.hello.HelloCommand;
import io.gravitee.integration.api.command.subscribe.SubscribeCommand;
import io.gravitee.integration.api.model.BrokerUsernameCheckRequest;
import io.gravitee.integration.api.model.MessageVpnRef;
import io.gravitee.integration.api.model.OrganizationRead;
import io.gravitee.integration.api.model.Subscription;
import io.gravitee.integration.api.model.SubscriptionType;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HelloAndSubscribeContractTest {

    @Test
    void helloCarriesCapabilitiesAndOrganization() {
        var command = new HelloCommand(
            "cmd-1",
            new HelloCommand.Payload(
                "target",
                "solace",
                Set.of(HelloCommand.CAPABILITY_MTLS, HelloCommand.CAPABILITY_IDENTITY, HelloCommand.CAPABILITY_SUBSCRIPTION_VALUES),
                new OrganizationRead("org-1", null)
            )
        );

        HelloCommand read = SerDeTestSupport.roundTripCommand(command);

        assertThat(SerDeTestSupport.toJson(command)).contains("\"organization\":{\"id\":\"org-1\"}");
        assertThat(read.getPayload().getTargetId()).isEqualTo("target");
        assertThat(read.getPayload().getProvider()).isEqualTo("solace");
        assertThat(read.getPayload().getCapabilities()).containsExactlyInAnyOrder("mtls", "identity", "subscription-values");
        assertThat(read.getPayload().getOrganization()).isEqualTo(new OrganizationRead("org-1", null));
    }

    @Test
    void helloCarriesOrganizationFailure() {
        var command = new HelloCommand(
            "cmd-1",
            new HelloCommand.Payload("target", "solace", Set.of(), new OrganizationRead(null, "timeout"))
        );

        HelloCommand read = SerDeTestSupport.roundTripCommand(command);

        assertThat(read.getPayload().getOrganization().id()).isNull();
        assertThat(read.getPayload().getOrganization().failure()).isEqualTo("timeout");
    }

    @Test
    void oldShapeHelloDeserializes() {
        String json = """
            {"id":"cmd-1","type":"HELLO","payload":{"targetId":"target","provider":"solace"}}
            """;

        HelloCommand read = SerDeTestSupport.readCommand(json);

        assertThat(read.getPayload().getProvider()).isEqualTo("solace");
        assertThat(read.getPayload().getCapabilities()).isNull();
        assertThat(read.getPayload().getOrganization()).isNull();
    }

    @Test
    void subscribeCarriesTimingAndCheck() {
        var subscription = Subscription.builder().graviteeSubscriptionId("s").type(SubscriptionType.MTLS).clientCertificateCn("cn").build();
        var check = new BrokerUsernameCheckRequest(
            List.of(new MessageVpnRef("svc-1", "vpn-1"), new MessageVpnRef("svc-2", "vpn-2")),
            List.of("product-1")
        );
        var command = new SubscribeCommand(new SubscribeCommand.Payload("api", subscription, 1700000000000L, 30000L, check));

        SubscribeCommand read = SerDeTestSupport.roundTripCommand(command);

        assertThat(read.getPayload()).isEqualTo(command.getPayload());
        assertThat(read.getPayload().sentAtEpochMs()).isEqualTo(1700000000000L);
        assertThat(read.getPayload().commandTimeoutMs()).isEqualTo(30000L);
        assertThat(read.getPayload().brokerCheck().vpns()).hasSize(2);
    }

    @Test
    void oldSubscribePayloadConstructorLeavesNewFieldsNull() {
        var payload = new SubscribeCommand.Payload("api", Subscription.builder().graviteeSubscriptionId("s").build());

        assertThat(payload.sentAtEpochMs()).isNull();
        assertThat(payload.commandTimeoutMs()).isNull();
        assertThat(payload.brokerCheck()).isNull();
    }

    @Test
    void unknownFieldIgnored() {
        String json = """
            {"id":"cmd-1","type":"SUBSCRIBE","futureField":1,
             "payload":{"apiId":"api","futureField":1,"subscription":{"graviteeSubscriptionId":"s","futureField":1,"metadata":{}}}}
            """;

        SubscribeCommand read = SerDeTestSupport.readCommand(json);

        assertThat(read.getPayload().apiId()).isEqualTo("api");
        assertThat(read.getPayload().subscription().graviteeSubscriptionId()).isEqualTo("s");
    }
}
