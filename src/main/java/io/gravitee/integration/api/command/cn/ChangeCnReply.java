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
package io.gravitee.integration.api.command.cn;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;
import io.gravitee.exchange.api.command.CommandStatus;
import io.gravitee.integration.api.command.IntegrationCommandType;
import io.gravitee.integration.api.command.IntegrationReply;
import io.gravitee.integration.api.model.BrokerUsernameCheckResult;
import java.util.List;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
public class ChangeCnReply extends IntegrationReply<ChangeCnReply.Payload> {

    public ChangeCnReply() {
        super(IntegrationCommandType.CHANGE_CN);
    }

    public ChangeCnReply(final String commandId, final String errorDetails) {
        super(IntegrationCommandType.CHANGE_CN, commandId, CommandStatus.ERROR);
        this.errorDetails = errorDetails;
    }

    public ChangeCnReply(final String commandId, final ChangeCnReply.Payload payload) {
        super(IntegrationCommandType.CHANGE_CN, commandId, CommandStatus.SUCCEEDED);
        this.payload = payload;
    }

    public record Payload(Outcome outcome, String message, List<BrokerUsernameCheckResult> brokerCheck) implements
        io.gravitee.exchange.api.command.Payload {}

    public enum Outcome {
        APPLIED,
        REFUSED,
        FAILED,
        @JsonEnumDefaultValue
        UNKNOWN,
    }
}
