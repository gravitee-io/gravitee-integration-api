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

import com.fasterxml.jackson.databind.JsonNode;
import io.gravitee.integration.api.command.hello.HelloCommand;
import io.gravitee.integration.api.command.ingest.IngestCommand;
import io.gravitee.integration.api.command.subscribe.SubscribeCommand;
import io.gravitee.integration.api.command.subscribe.SubscribeReply;
import io.gravitee.integration.api.model.Api;
import io.gravitee.integration.api.model.BrokerStatus;
import io.gravitee.integration.api.model.BrokerUsernameCheckRequest;
import io.gravitee.integration.api.model.BrokerUsernameCheckResult;
import io.gravitee.integration.api.model.Deletion;
import io.gravitee.integration.api.model.MessageVpnRef;
import io.gravitee.integration.api.model.Plan;
import io.gravitee.integration.api.model.PlanSecurityType;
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
    void oldSubscriptionConstructorLeavesTheCertificateCnOut() throws Exception {
        var subscription = new Subscription("sub-1", "app-1", "App One", SubscriptionType.API_KEY, Map.of("planId", "plan-1"));

        assertThat(subscription).isEqualTo(
            new Subscription("sub-1", "app-1", "App One", SubscriptionType.API_KEY, Map.of("planId", "plan-1"), null)
        );
        assertRoundTripsWithOnly(
            subscription,
            Subscription.class,
            "graviteeSubscriptionId",
            "graviteeApplicationId",
            "graviteeApplicationName",
            "type",
            "metadata"
        );
    }

    @Test
    void oldSubscriptionResultConstructorLeavesIdentityAndCheckOut() throws Exception {
        var result = new SubscriptionResult("sub-1", Map.of("consumerKey", "ck-1"), "api-key-1");

        assertThat(result).isEqualTo(new SubscriptionResult("sub-1", Map.of("consumerKey", "ck-1"), "api-key-1", null, null));
        assertRoundTripsWithOnly(result, SubscriptionResult.class, "graviteeSubscriptionId", "metadata", "apiKey");
    }

    @Test
    void fourArgumentPlanConstructorDefaultsToNoCharacteristicsAndNoStableId() throws Exception {
        var plan = new Plan("plan-1", "Plan One", "A plan", PlanSecurityType.API_KEY);

        assertThat(plan).isEqualTo(new Plan("plan-1", "Plan One", "A plan", PlanSecurityType.API_KEY, List.of(), null));
        assertRoundTripsWithOnly(plan, Plan.class, "id", "name", "description", "planSecurityType", "characteristics");
    }

    @Test
    void fiveArgumentPlanConstructorLeavesTheStableIdOut() throws Exception {
        var plan = new Plan("plan-1", "Plan One", "A plan", PlanSecurityType.API_KEY, List.of("characteristic-1"));

        assertThat(plan).isEqualTo(new Plan("plan-1", "Plan One", "A plan", PlanSecurityType.API_KEY, List.of("characteristic-1"), null));
        assertRoundTripsWithOnly(plan, Plan.class, "id", "name", "description", "planSecurityType", "characteristics");
    }

    @Test
    void oldBrokerStatusConstructorLeavesTheVpnNameOut() throws Exception {
        var broker = new BrokerStatus(
            "product-1",
            "svc-1",
            "cloud-1",
            BrokerStatus.ServiceState.EXISTS,
            BrokerStatus.BasicAuth.ENABLED,
            BrokerStatus.ManagementPort.REACHABLE,
            List.of("user-1")
        );

        assertThat(broker).isEqualTo(
            new BrokerStatus(
                "product-1",
                "svc-1",
                "cloud-1",
                BrokerStatus.ServiceState.EXISTS,
                BrokerStatus.BasicAuth.ENABLED,
                BrokerStatus.ManagementPort.REACHABLE,
                List.of("user-1"),
                null
            )
        );
        assertRoundTripsWithOnly(
            broker,
            BrokerStatus.class,
            "productId",
            "messagingServiceId",
            "cloudServiceId",
            "serviceState",
            "basicAuth",
            "managementPort",
            "usernamesFound"
        );
    }

    @Test
    void oldDeletionConstructorLeavesOrganizationAndSubscriptionOut() throws Exception {
        var deletion = new Deletion(Deletion.Kind.REGISTRATION, "reg-1", "ar-1");

        assertThat(deletion).isEqualTo(new Deletion(Deletion.Kind.REGISTRATION, "reg-1", "ar-1", null, null));
        assertRoundTripsWithOnly(deletion, Deletion.class, "kind", "registrationId", "accessRequestId");
    }

    @Test
    void twoArgumentSubscribeConstructorsLeaveTimingCheckAndValuesOut() throws Exception {
        var subscription = new Subscription("sub-1", "app-1", "App One", SubscriptionType.API_KEY, Map.of());
        var command = new SubscribeCommand("api-1", subscription);

        assertThat(command.getPayload())
            .isEqualTo(new SubscribeCommand.Payload("api-1", subscription))
            .isEqualTo(new SubscribeCommand.Payload("api-1", subscription, null, null, null, null));
        assertRoundTripsWithOnly(command.getPayload(), SubscribeCommand.Payload.class, "apiId", "subscription");
        assertThat(SerDeTestSupport.roundTripCommand(command)).isEqualTo(command);
    }

    @Test
    void fiveArgumentSubscribePayloadConstructorLeavesTheValuesOut() throws Exception {
        var subscription = new Subscription("sub-1", "app-1", "App One", SubscriptionType.MTLS, Map.of(), "app-cn");
        var check = new BrokerUsernameCheckRequest(List.of(new MessageVpnRef("svc-1", "vpn-1")), List.of("product-1"));
        var payload = new SubscribeCommand.Payload("api-1", subscription, 1L, 2L, check);

        assertThat(payload).isEqualTo(new SubscribeCommand.Payload("api-1", subscription, 1L, 2L, check, null));
        assertRoundTripsWithOnly(
            payload,
            SubscribeCommand.Payload.class,
            "apiId",
            "subscription",
            "sentAtEpochMs",
            "commandTimeoutMs",
            "brokerCheck"
        );
    }

    @Test
    void oldHelloConstructorsLeaveCapabilitiesAndOrganizationOut() throws Exception {
        var command = new HelloCommand("cmd-1", "target-1", "solace");

        assertThat(command.getId()).isEqualTo("cmd-1");
        assertThat(command.getPayload().getTargetId()).isEqualTo("target-1");
        assertThat(command.getPayload().getProvider()).isEqualTo("solace");
        assertThat(command.getPayload().getCapabilities()).isNull();
        assertThat(command.getPayload().getOrganization()).isNull();
        assertThat(SerDeTestSupport.mapper().readTree(SerDeTestSupport.toJson(command)).get("payload").fieldNames())
            .toIterable()
            .containsExactlyInAnyOrder("targetId", "provider");
        HelloCommand read = SerDeTestSupport.roundTripCommand(command);
        assertThat(read.getPayload().getTargetId()).isEqualTo("target-1");
        assertThat(read.getPayload().getProvider()).isEqualTo("solace");
    }

    @Test
    void oneArgumentIngestPayloadConstructorLeavesTheJobOutAndIsNotDone() throws Exception {
        var api = Api.builder().id("api-1").build();
        var payload = new IngestCommand.Payload(List.of(api));

        assertThat(payload).isEqualTo(new IngestCommand.Payload(null, List.of(api), false));
        assertRoundTripsWithOnly(payload, IngestCommand.Payload.class, "apis", "done");
    }

    /** Writes {@code value} as JSON, checks it carries exactly {@code fields} and reads back equal. */
    private static <T> void assertRoundTripsWithOnly(T value, Class<T> type, String... fields) throws Exception {
        var mapper = SerDeTestSupport.mapper();
        JsonNode json = mapper.readTree(mapper.writeValueAsString(value));

        assertThat(json.fieldNames()).toIterable().containsExactlyInAnyOrder(fields);
        assertThat(mapper.treeToValue(json, type)).isEqualTo(value);
    }
}
