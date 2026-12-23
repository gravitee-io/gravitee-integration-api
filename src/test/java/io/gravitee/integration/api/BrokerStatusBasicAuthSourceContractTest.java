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

class BrokerStatusBasicAuthSourceContractTest {

    /** {@link BrokerStatus} as APIM built on 6.3.0 knows it. */
    record BrokerStatusV630(
        String productId,
        String messagingServiceId,
        String cloudServiceId,
        BrokerStatus.ServiceState serviceState,
        BrokerStatus.BasicAuth basicAuth,
        BrokerStatus.ManagementPort managementPort,
        List<String> usernamesFound,
        String msgVpnName
    ) {}

    private static BrokerStatus.BrokerStatusBuilder broker() {
        return BrokerStatus.builder()
            .productId("product-1")
            .messagingServiceId("svc-1")
            .cloudServiceId("cloud-1")
            .serviceState(BrokerStatus.ServiceState.EXISTS)
            .basicAuth(BrokerStatus.BasicAuth.DISABLED)
            .msgVpnName("vpn-1");
    }

    private static String report(BrokerStatus broker) {
        return SerDeTestSupport.toJson(
            new StatusReportCommand(new StatusReportCommand.Payload(null, null, List.of(broker), null, null, null))
        );
    }

    private static JsonNode brokerOf(String json) throws Exception {
        return SerDeTestSupport.mapper().readTree(json).get("payload").get("brokers").get(0);
    }

    private static BrokerStatus readBroker(String json) {
        StatusReportCommand read = SerDeTestSupport.readCommand(json);
        return read.getPayload().brokers().get(0);
    }

    @Test
    void statusReportRoundTripsTheSourceAndTheReadTime() throws Exception {
        var broker = broker().basicAuthSource(BrokerStatus.BasicAuthSource.MISSION_CONTROL).basicAuthReadAt(1798041600123L).build();

        String json = report(broker);

        assertThat(brokerOf(json).get("basicAuthSource").asText()).isEqualTo("MISSION_CONTROL");
        assertThat(brokerOf(json).get("basicAuthReadAt").asLong()).isEqualTo(1798041600123L);
        assertThat(readBroker(json)).isEqualTo(broker);
    }

    @Test
    void brokerFromAnAgentThatPredatesTheFieldsReadsWithoutThem() {
        var read = readBroker(
            """
            {"id":"cmd-1","type":"STATUS_REPORT","payload":{"brokers":[
              {"productId":"product-1","messagingServiceId":"svc-1","cloudServiceId":"cloud-1","serviceState":"EXISTS",
               "basicAuth":"DISABLED","msgVpnName":"vpn-1"}]}}
            """
        );

        assertThat(read).isEqualTo(broker().build());
        assertThat(read.basicAuthSource()).isNull();
        assertThat(read.basicAuthReadAt()).isNull();
    }

    @Test
    void sourceOfALaterVersionReadsAsUnknown() {
        var read = readBroker(
            """
            {"id":"cmd-1","type":"STATUS_REPORT","payload":{"brokers":[{"productId":"product-1","basicAuthSource":"SOMETHING_NEW"}]}}
            """
        );

        assertThat(read.basicAuthSource()).isEqualTo(BrokerStatus.BasicAuthSource.UNKNOWN);
    }

    @Test
    void brokerWithTheFieldsReadByAnOldApimIgnoresThem() throws Exception {
        var broker = broker().basicAuthSource(BrokerStatus.BasicAuthSource.BROKER).basicAuthReadAt(1L).build();

        var read = SerDeTestSupport.mapper().treeToValue(brokerOf(report(broker)), BrokerStatusV630.class);

        assertThat(read).isEqualTo(
            new BrokerStatusV630(
                "product-1",
                "svc-1",
                "cloud-1",
                BrokerStatus.ServiceState.EXISTS,
                BrokerStatus.BasicAuth.DISABLED,
                null,
                null,
                "vpn-1"
            )
        );
    }

    @Test
    void oldConstructorKeepsThe630Shape() throws Exception {
        var broker = new BrokerStatus(
            "product-1",
            "svc-1",
            "cloud-1",
            BrokerStatus.ServiceState.EXISTS,
            BrokerStatus.BasicAuth.DISABLED,
            BrokerStatus.ManagementPort.REACHABLE,
            List.of("user-1"),
            "vpn-1"
        );

        assertThat(broker).isEqualTo(
            broker().managementPort(BrokerStatus.ManagementPort.REACHABLE).usernamesFound(List.of("user-1")).build()
        );
        assertThat(brokerOf(report(broker)).fieldNames())
            .toIterable()
            .containsExactlyInAnyOrder(
                "productId",
                "messagingServiceId",
                "cloudServiceId",
                "serviceState",
                "basicAuth",
                "managementPort",
                "usernamesFound",
                "msgVpnName"
            );
    }
}
