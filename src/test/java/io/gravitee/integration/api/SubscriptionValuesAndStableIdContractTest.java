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
import io.gravitee.common.component.Lifecycle;
import io.gravitee.integration.api.command.ingest.IngestCommand;
import io.gravitee.integration.api.command.subscribe.SubscribeCommand;
import io.gravitee.integration.api.model.Api;
import io.gravitee.integration.api.model.BrokerUsernameCheckRequest;
import io.gravitee.integration.api.model.IngestStarted;
import io.gravitee.integration.api.model.Plan;
import io.gravitee.integration.api.model.PlanSecurityType;
import io.gravitee.integration.api.model.Subscription;
import io.gravitee.integration.api.model.SubscriptionResult;
import io.gravitee.integration.api.model.SubscriptionType;
import io.gravitee.integration.api.plugin.IntegrationProvider;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SubscriptionValuesAndStableIdContractTest {

    private static final Subscription SUBSCRIPTION = Subscription.builder()
        .graviteeSubscriptionId("s")
        .type(SubscriptionType.OAUTH)
        .metadata(Map.of(Subscription.METADATA_PLAN_ID, "p"))
        .build();

    /** {@link SubscribeCommand.Payload} as an agent built on 6.1.0 knows it. */
    record SubscribePayloadV610(
        String apiId,
        Subscription subscription,
        Long sentAtEpochMs,
        Long commandTimeoutMs,
        BrokerUsernameCheckRequest brokerCheck
    ) {}

    /** {@link Plan} as APIM built on 6.1.0 knows it. */
    record PlanV610(String id, String name, String description, PlanSecurityType planSecurityType, List<String> characteristics) {}

    private static JsonNode payloadOf(String json) throws Exception {
        return SerDeTestSupport.mapper().readTree(json).get("payload");
    }

    @Nested
    class SubscriptionValues {

        @Test
        void newSubscribeRoundTripsWithValuesApartFromMetadata() {
            var values = Map.of("airport", "KABQ,KJFK", "region", "EU");
            var command = new SubscribeCommand(new SubscribeCommand.Payload("api", SUBSCRIPTION, 1L, 2L, null, values));

            String json = SerDeTestSupport.toJson(command);
            SubscribeCommand read = SerDeTestSupport.readCommand(json);

            assertThat(json).contains("\"subscriptionValues\":{").contains("\"airport\":\"KABQ,KJFK\"");
            assertThat(read.getPayload()).isEqualTo(command.getPayload());
            assertThat(read.getPayload().subscription().metadata()).containsExactly(Map.entry(Subscription.METADATA_PLAN_ID, "p"));
        }

        @Test
        void valueNamedLikeAMetadataKeyLeavesMetadataUntouched() {
            var command = new SubscribeCommand(
                new SubscribeCommand.Payload("api", SUBSCRIPTION, null, null, null, Map.of(Subscription.METADATA_PLAN_ID, "other"))
            );

            SubscribeCommand read = SerDeTestSupport.roundTripCommand(command);

            assertThat(read.getPayload().subscription().metadata()).containsEntry(Subscription.METADATA_PLAN_ID, "p");
            assertThat(read.getPayload().subscriptionValues()).containsEntry(Subscription.METADATA_PLAN_ID, "other");
        }

        @Test
        void oldShapeSubscribeReadsWithoutValues() {
            String json = """
                {"id":"cmd-1","type":"SUBSCRIBE","payload":{"apiId":"api","sentAtEpochMs":1,"commandTimeoutMs":2,
                 "subscription":{"graviteeSubscriptionId":"s","type":"OAUTH","metadata":{"planId":"p"}}}}
                """;

            SubscribeCommand read = SerDeTestSupport.readCommand(json);

            assertThat(read.getPayload().apiId()).isEqualTo("api");
            assertThat(read.getPayload().sentAtEpochMs()).isEqualTo(1L);
            assertThat(read.getPayload().subscriptionValues()).isNull();
        }

        @Test
        void emptyValuesReadAsEmpty() {
            String json = """
                {"id":"cmd-1","type":"SUBSCRIBE","payload":{"apiId":"api","subscription":{"graviteeSubscriptionId":"s"},
                 "subscriptionValues":{}}}
                """;

            SubscribeCommand read = SerDeTestSupport.readCommand(json);

            assertThat(read.getPayload().subscriptionValues()).isEmpty();
        }

        @Test
        void newSubscribeReadByAnOldAgentIgnoresValues() throws Exception {
            var command = new SubscribeCommand(new SubscribeCommand.Payload("api", SUBSCRIPTION, 1L, 2L, null, Map.of("airport", "KABQ")));

            var read = SerDeTestSupport.mapper().treeToValue(payloadOf(SerDeTestSupport.toJson(command)), SubscribePayloadV610.class);

            assertThat(read).isEqualTo(new SubscribePayloadV610("api", SUBSCRIPTION, 1L, 2L, null));
        }

        @Test
        void oldPayloadConstructorsLeaveValuesNull() {
            assertThat(new SubscribeCommand.Payload("api", SUBSCRIPTION).subscriptionValues()).isNull();
            assertThat(new SubscribeCommand.Payload("api", SUBSCRIPTION, 1L, 2L, null).subscriptionValues()).isNull();
            assertThat(new SubscribeCommand("api", SUBSCRIPTION).getPayload().subscriptionValues()).isNull();
        }

        @Test
        void subscribeWithoutValuesKeepsThe610Shape() throws Exception {
            String json = SerDeTestSupport.toJson(new SubscribeCommand(new SubscribeCommand.Payload("api", SUBSCRIPTION, 1L, 2L, null)));

            assertThat(payloadOf(json).fieldNames())
                .toIterable()
                .containsExactlyInAnyOrder("apiId", "subscription", "sentAtEpochMs", "commandTimeoutMs");
        }
    }

    @Nested
    class ProviderDefault {

        private final SubscriptionResult result = new SubscriptionResult("s", Map.of(), null);

        @Test
        void withoutValuesFallsBackToTheTwoArgumentSubscribe() {
            var provider = new TwoArgumentProvider(result);

            provider.subscribe("api", SUBSCRIPTION, null).test().assertValue(result);
            provider.subscribe("api", SUBSCRIPTION, Map.of()).test().assertValue(result);
            assertThat(provider.calls).isEqualTo(2);
        }

        @Test
        void withValuesFailsInsteadOfDroppingThem() {
            var provider = new TwoArgumentProvider(result);

            provider.subscribe("api", SUBSCRIPTION, Map.of("airport", "KABQ")).test().assertError(UnsupportedOperationException.class);
            assertThat(provider.calls).isZero();
        }
    }

    @Nested
    class StableId {

        @Test
        void ingestRoundTripsStableId() {
            var plan = Plan.builder().id("plan-v2").name("Gold").planSecurityType(PlanSecurityType.OAUTH2).stableId("product-1").build();
            var command = new IngestCommand("job", List.of(Api.builder().id("api").plans(List.of(plan)).build()), true);

            String json = SerDeTestSupport.toJson(command);
            IngestCommand read = SerDeTestSupport.readCommand(json);

            assertThat(json).contains("\"stableId\":\"product-1\"");
            assertThat(read.getPayload().apis().get(0).getPlans()).containsExactly(plan);
        }

        @Test
        void oldShapePlanReadsWithoutStableId() {
            String json = """
                {"id":"cmd-1","type":"INGEST","payload":{"ingestJobId":"job","apis":[{"id":"api","plans":[
                  {"id":"p1","name":"Gold","planSecurityType":"OAUTH2","characteristics":["c"]}]}]}}
                """;

            IngestCommand read = SerDeTestSupport.readCommand(json);

            assertThat(read.getPayload().apis().get(0).getPlans()).containsExactly(
                new Plan("p1", "Gold", null, PlanSecurityType.OAUTH2, List.of("c"))
            );
        }

        @Test
        void newPlanReadByAnOldApimIgnoresStableId() throws Exception {
            var command = new IngestCommand(
                "job",
                List.of(
                    Api.builder()
                        .id("api")
                        .plans(List.of(new Plan("p1", "Gold", "d", PlanSecurityType.MTLS, List.of("c"), "product-1")))
                        .build()
                ),
                true
            );

            JsonNode plan = payloadOf(SerDeTestSupport.toJson(command)).get("apis").get(0).get("plans").get(0);
            var read = SerDeTestSupport.mapper().treeToValue(plan, PlanV610.class);

            assertThat(read).isEqualTo(new PlanV610("p1", "Gold", "d", PlanSecurityType.MTLS, List.of("c")));
        }

        @Test
        void planWithoutStableIdKeepsThe610Shape() throws Exception {
            var plan = new Plan("p1", "Gold", "d", PlanSecurityType.MTLS, List.of("c"));
            String json = SerDeTestSupport.toJson(
                new IngestCommand("job", List.of(Api.builder().id("api").plans(List.of(plan)).build()), true)
            );

            JsonNode written = payloadOf(json).get("apis").get(0).get("plans").get(0);
            assertThat(written.fieldNames())
                .toIterable()
                .containsExactlyInAnyOrder("id", "name", "description", "planSecurityType", "characteristics");
        }

        @Test
        void oldConstructorsLeaveStableIdNull() {
            assertThat(new Plan("p", "n", "d", PlanSecurityType.API_KEY).stableId()).isNull();
            assertThat(new Plan("p", "n", "d", PlanSecurityType.API_KEY, List.of()).stableId()).isNull();
        }
    }

    private static final class TwoArgumentProvider implements IntegrationProvider {

        private final SubscriptionResult result;
        private int calls;

        private TwoArgumentProvider(SubscriptionResult result) {
            this.result = result;
        }

        @Override
        public Single<SubscriptionResult> subscribe(String apiId, Subscription subscription) {
            calls++;
            return Single.just(result);
        }

        @Override
        public Flowable<Api> discover() {
            return Flowable.empty();
        }

        @Override
        public Single<IngestStarted> startIngest(String ingestJobId, List<String> apiIds) {
            return Single.never();
        }

        @Override
        public Completable unsubscribe(String apiId, Subscription subscription) {
            return Completable.complete();
        }

        @Override
        public Lifecycle.State lifecycleState() {
            return Lifecycle.State.INITIALIZED;
        }

        @Override
        public IntegrationProvider start() {
            return this;
        }

        @Override
        public IntegrationProvider stop() {
            return this;
        }
    }
}
