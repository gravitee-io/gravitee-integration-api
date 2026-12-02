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

import io.gravitee.exchange.api.command.CommandStatus;
import io.gravitee.integration.api.command.check.CheckBrokerUsernamesCommand;
import io.gravitee.integration.api.command.check.CheckBrokerUsernamesReply;
import io.gravitee.integration.api.command.cn.ChangeCnCommand;
import io.gravitee.integration.api.command.cn.ChangeCnReply;
import io.gravitee.integration.api.model.BrokerUsernameCheckRequest;
import io.gravitee.integration.api.model.BrokerUsernameCheckResult;
import io.gravitee.integration.api.model.MessageVpnRef;
import java.util.List;
import org.junit.jupiter.api.Test;

class CnChangeAndCheckContractTest {

    private static final BrokerUsernameCheckRequest CHECK = new BrokerUsernameCheckRequest(
        List.of(new MessageVpnRef("svc-1", "vpn-1")),
        List.of("product-1")
    );
    private static final List<BrokerUsernameCheckResult> RESULTS = List.of(
        new BrokerUsernameCheckResult(new MessageVpnRef("svc-1", "vpn-1"), BrokerUsernameCheckResult.Outcome.PASSED, null)
    );

    @Test
    void changeCnCommandRoundTrips() {
        var command = new ChangeCnCommand(
            new ChangeCnCommand.Payload("app", "reg", "new-cn", "old-cn", List.of("ar-1", "ar-2"), CHECK, 1700000000000L, 30000L)
        );

        String json = SerDeTestSupport.toJson(command);
        ChangeCnCommand read = SerDeTestSupport.readCommand(json);

        assertThat(json).contains("\"type\":\"CHANGE_CN\"");
        assertThat(read.getPayload()).isEqualTo(command.getPayload());
    }

    @Test
    void changeCnReplyRoundTrips() {
        var reply = new ChangeCnReply("cmd-1", new ChangeCnReply.Payload(ChangeCnReply.Outcome.REFUSED, "username in use", RESULTS));

        ChangeCnReply read = SerDeTestSupport.roundTripReply(reply);

        assertThat(SerDeTestSupport.toJson(reply)).contains("\"type\":\"CHANGE_CN\"");
        assertThat(read.getPayload()).isEqualTo(reply.getPayload());
        assertThat(read.getCommandStatus()).isEqualTo(CommandStatus.SUCCEEDED);
    }

    @Test
    void changeCnErrorReplyRoundTrips() {
        ChangeCnReply read = SerDeTestSupport.roundTripReply(new ChangeCnReply("cmd-1", "boom"));

        assertThat(read.getCommandStatus()).isEqualTo(CommandStatus.ERROR);
        assertThat(read.getErrorDetails()).isEqualTo("boom");
    }

    @Test
    void checkCommandRoundTrips() {
        var command = new CheckBrokerUsernamesCommand(new CheckBrokerUsernamesCommand.Payload("app", "cn", CHECK));

        String json = SerDeTestSupport.toJson(command);
        CheckBrokerUsernamesCommand read = SerDeTestSupport.readCommand(json);

        assertThat(json).contains("\"type\":\"CHECK_BROKER_USERNAMES\"");
        assertThat(read.getPayload()).isEqualTo(command.getPayload());
    }

    @Test
    void checkReplyRoundTrips() {
        var reply = new CheckBrokerUsernamesReply("cmd-1", new CheckBrokerUsernamesReply.Payload(RESULTS));

        CheckBrokerUsernamesReply read = SerDeTestSupport.roundTripReply(reply);

        assertThat(SerDeTestSupport.toJson(reply)).contains("\"type\":\"CHECK_BROKER_USERNAMES\"");
        assertThat(read.getPayload()).isEqualTo(reply.getPayload());
    }

    @Test
    void checkErrorReplyRoundTrips() {
        CheckBrokerUsernamesReply read = SerDeTestSupport.roundTripReply(new CheckBrokerUsernamesReply("cmd-1", "boom"));

        assertThat(read.getCommandStatus()).isEqualTo(CommandStatus.ERROR);
        assertThat(read.getErrorDetails()).isEqualTo("boom");
    }

    @Test
    void checkCommandHasNoCnChangeFields() {
        String json = SerDeTestSupport.toJson(new CheckBrokerUsernamesCommand(new CheckBrokerUsernamesCommand.Payload("app", "cn", CHECK)));

        assertThat(json).doesNotContain("newCn").doesNotContain("oldCn").doesNotContain("liveAccessRequestIds");
    }
}
