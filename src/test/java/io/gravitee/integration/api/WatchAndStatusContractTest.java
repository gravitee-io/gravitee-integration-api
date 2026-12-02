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

import io.gravitee.integration.api.command.status.StatusReportCommand;
import io.gravitee.integration.api.command.status.StatusReportReply;
import io.gravitee.integration.api.command.watch.WatchCommand;
import io.gravitee.integration.api.command.watch.WatchReply;
import io.gravitee.integration.api.model.BrokerStatus;
import io.gravitee.integration.api.model.Deletion;
import io.gravitee.integration.api.model.DeletionOutcome;
import io.gravitee.integration.api.model.OrganizationRead;
import io.gravitee.integration.api.model.PlanSecurityType;
import io.gravitee.integration.api.model.ProductPlanSetting;
import io.gravitee.integration.api.model.WatchedEntry;
import io.gravitee.integration.api.model.WatchedItemStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

class WatchAndStatusContractTest {

    @Test
    void watchCommandRoundTrips() {
        var command = new WatchCommand(
            new WatchCommand.Payload(
                List.of(new WatchedEntry("s", "reg", "ar", true, false), new WatchedEntry("s2", "reg2", null, false, true))
            )
        );

        String json = SerDeTestSupport.toJson(command);
        WatchCommand read = SerDeTestSupport.readCommand(json);

        assertThat(json).contains("\"type\":\"WATCH\"");
        assertThat(read.getPayload()).isEqualTo(command.getPayload());
    }

    @Test
    void watchReplyRoundTrips() {
        var reply = new WatchReply("cmd-1", new WatchReply.Payload());

        WatchReply read = SerDeTestSupport.roundTripReply(reply);

        assertThat(SerDeTestSupport.toJson(reply)).contains("\"type\":\"WATCH\"");
        assertThat(read.getCommandId()).isEqualTo("cmd-1");
    }

    @Test
    void statusReportRoundTrips() {
        var deletion = new Deletion(Deletion.Kind.REGISTRATION, "reg", null);
        var command = new StatusReportCommand(
            new StatusReportCommand.Payload(
                new OrganizationRead("org-1", null),
                List.of(new WatchedItemStatus("s", "reg", "ar", WatchedItemStatus.ProviderState.LIVE, null)),
                List.of(
                    new BrokerStatus(
                        "product-1",
                        "svc-1",
                        "cloud-1",
                        BrokerStatus.ServiceState.DOES_NOT_EXIST,
                        BrokerStatus.BasicAuth.ENABLED,
                        BrokerStatus.ManagementPort.REACHABLE,
                        List.of("u1")
                    ),
                    new BrokerStatus(
                        "product-1",
                        "svc-2",
                        "cloud-2",
                        BrokerStatus.ServiceState.READ_FAILED,
                        BrokerStatus.BasicAuth.READ_FAILED,
                        BrokerStatus.ManagementPort.UNREACHABLE,
                        null
                    )
                ),
                List.of(
                    new ProductPlanSetting(
                        "product-1",
                        List.of(PlanSecurityType.MTLS, PlanSecurityType.OAUTH2),
                        ProductPlanSetting.Source.ATTRIBUTE
                    )
                ),
                List.of("dropped-1"),
                List.of(new DeletionOutcome(deletion, DeletionOutcome.Result.SKIPPED, "registration holds an access request"))
            )
        );

        String json = SerDeTestSupport.toJson(command);
        StatusReportCommand read = SerDeTestSupport.readCommand(json);

        assertThat(json).contains("\"type\":\"STATUS_REPORT\"");
        assertThat(read.getPayload()).isEqualTo(command.getPayload());
        assertThat(read.getPayload().brokers().get(0).serviceState()).isNotEqualTo(read.getPayload().brokers().get(1).serviceState());
    }

    @Test
    void statusReportReplyRoundTrips() {
        var reply = new StatusReportReply(
            "cmd-1",
            new StatusReportReply.Payload(
                List.of(
                    new Deletion(Deletion.Kind.ACCESS_REQUEST, "reg", "ar", "org-1", "sub-1"),
                    new Deletion(Deletion.Kind.REGISTRATION, "reg", null)
                )
            )
        );

        StatusReportReply read = SerDeTestSupport.roundTripReply(reply);

        assertThat(read.getPayload().deletions().get(0).organizationId()).isEqualTo("org-1");
        assertThat(read.getPayload().deletions().get(0).subscriptionId()).isEqualTo("sub-1");

        assertThat(SerDeTestSupport.toJson(reply)).contains("\"type\":\"STATUS_REPORT\"");
        assertThat(read.getPayload()).isEqualTo(reply.getPayload());
    }

    @Test
    void emptyStatusReportDeserializes() {
        StatusReportCommand read = SerDeTestSupport.readCommand(
            """
            {"id":"cmd-1","type":"STATUS_REPORT","payload":{}}
            """
        );

        assertThat(read.getPayload()).isEqualTo(new StatusReportCommand.Payload(null, null, null, null, null, null));
    }

    @Test
    void deletionOmitsOrganizationAndSubscriptionWhenNull() {
        var reply = new StatusReportReply(
            "cmd-1",
            new StatusReportReply.Payload(List.of(new Deletion(Deletion.Kind.REGISTRATION, "reg", null)))
        );

        assertThat(SerDeTestSupport.toJson(reply)).doesNotContain("organizationId").doesNotContain("subscriptionId");
    }

    @Test
    void unknownProviderStateReadsAsUnknown() {
        StatusReportCommand read = SerDeTestSupport.readCommand(
            """
            {"id":"cmd-1","type":"STATUS_REPORT","payload":{"items":[{"subscriptionId":"s","providerState":"SOMETHING_NEW"}]}}
            """
        );

        assertThat(read.getPayload().items().get(0).providerState()).isEqualTo(WatchedItemStatus.ProviderState.UNKNOWN);
    }
}
