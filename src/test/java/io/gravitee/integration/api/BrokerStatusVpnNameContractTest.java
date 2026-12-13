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
import io.gravitee.integration.api.command.status.StatusReportCommand;
import io.gravitee.integration.api.model.BrokerStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

class BrokerStatusVpnNameContractTest {

    /** {@link BrokerStatus} as APIM built on 6.2.0 knows it. */
    record BrokerStatusV620(
        String productId,
        String messagingServiceId,
        String cloudServiceId,
        BrokerStatus.ServiceState serviceState,
        BrokerStatus.BasicAuth basicAuth,
        BrokerStatus.ManagementPort managementPort,
        List<String> usernamesFound
    ) {}

    private static StatusReportCommand report(BrokerStatus broker) {
        return new StatusReportCommand(new StatusReportCommand.Payload(null, null, List.of(broker), null, null, null));
    }

    private static JsonNode brokerOf(String json) throws Exception {
        return SerDeTestSupport.mapper().readTree(json).get("payload").get("brokers").get(0);
    }

    @Test
    void statusReportRoundTripsMessageVpnName() {
        var broker = BrokerStatus.builder()
            .productId("product-1")
            .messagingServiceId("svc-1")
            .cloudServiceId("cloud-1")
            .serviceState(BrokerStatus.ServiceState.EXISTS)
            .basicAuth(BrokerStatus.BasicAuth.DISABLED)
            .msgVpnName("vpn-1")
            .build();

        String json = SerDeTestSupport.toJson(report(broker));
        StatusReportCommand read = SerDeTestSupport.readCommand(json);

        assertThat(json).contains("\"msgVpnName\":\"vpn-1\"");
        assertThat(read.getPayload().brokers()).containsExactly(broker);
    }

    @Test
    void brokerFromAnAgentThatPredatesTheFieldReadsWithoutVpnName() {
        StatusReportCommand read = SerDeTestSupport.readCommand(
            """
            {"id":"cmd-1","type":"STATUS_REPORT","payload":{"brokers":[
              {"productId":"product-1","messagingServiceId":"svc-1","cloudServiceId":"cloud-1","serviceState":"EXISTS",
               "basicAuth":"ENABLED"}]}}
            """
        );

        assertThat(read.getPayload().brokers()).containsExactly(
            new BrokerStatus("product-1", "svc-1", "cloud-1", BrokerStatus.ServiceState.EXISTS, BrokerStatus.BasicAuth.ENABLED, null, null)
        );
        assertThat(read.getPayload().brokers().get(0).msgVpnName()).isNull();
    }

    @Test
    void brokerWithVpnNameReadByAnOldApimIgnoresIt() throws Exception {
        var broker = new BrokerStatus(
            "product-1",
            "svc-1",
            "cloud-1",
            BrokerStatus.ServiceState.EXISTS,
            BrokerStatus.BasicAuth.ENABLED,
            null,
            null,
            "vpn-1"
        );

        var read = SerDeTestSupport.mapper().treeToValue(brokerOf(SerDeTestSupport.toJson(report(broker))), BrokerStatusV620.class);

        assertThat(read).isEqualTo(
            new BrokerStatusV620(
                "product-1",
                "svc-1",
                "cloud-1",
                BrokerStatus.ServiceState.EXISTS,
                BrokerStatus.BasicAuth.ENABLED,
                null,
                null
            )
        );
    }

    @Test
    void brokerWithoutVpnNameKeepsThe620Shape() throws Exception {
        var broker = new BrokerStatus("product-1", "svc-1", "cloud-1", BrokerStatus.ServiceState.DOES_NOT_EXIST, null, null, null);

        assertThat(brokerOf(SerDeTestSupport.toJson(report(broker))).fieldNames())
            .toIterable()
            .containsExactlyInAnyOrder("productId", "messagingServiceId", "cloudServiceId", "serviceState");
    }

    @Test
    void oldConstructorLeavesVpnNameNull() {
        assertThat(
            new BrokerStatus("p", "s", "c", BrokerStatus.ServiceState.EXISTS, BrokerStatus.BasicAuth.ENABLED, null, null).msgVpnName()
        ).isNull();
    }
}
