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
package io.gravitee.integration.api.command.status;

import io.gravitee.exchange.api.command.CommandStatus;
import io.gravitee.integration.api.command.IntegrationCommandType;
import io.gravitee.integration.api.command.IntegrationReply;
import io.gravitee.integration.api.model.Deletion;
import java.util.List;
import lombok.EqualsAndHashCode;

/**
 * APIM's answer to a status report: the provider objects the agent must delete next.
 */
@EqualsAndHashCode(callSuper = true)
public class StatusReportReply extends IntegrationReply<StatusReportReply.Payload> {

    public StatusReportReply() {
        super(IntegrationCommandType.STATUS_REPORT);
    }

    public StatusReportReply(final String commandId, final String errorDetails) {
        super(IntegrationCommandType.STATUS_REPORT, commandId, CommandStatus.ERROR);
        this.errorDetails = errorDetails;
    }

    public StatusReportReply(final String commandId, final StatusReportReply.Payload payload) {
        super(IntegrationCommandType.STATUS_REPORT, commandId, CommandStatus.SUCCEEDED);
        this.payload = payload;
    }

    public record Payload(List<Deletion> deletions) implements io.gravitee.exchange.api.command.Payload {}
}
