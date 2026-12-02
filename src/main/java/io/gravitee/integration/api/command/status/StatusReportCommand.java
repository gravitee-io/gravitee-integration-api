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

import io.gravitee.integration.api.command.IntegrationCommand;
import io.gravitee.integration.api.command.IntegrationCommandType;
import io.gravitee.integration.api.model.BrokerStatus;
import io.gravitee.integration.api.model.DeletionOutcome;
import io.gravitee.integration.api.model.OrganizationRead;
import io.gravitee.integration.api.model.ProductPlanSetting;
import io.gravitee.integration.api.model.WatchedItemStatus;
import java.util.List;
import lombok.EqualsAndHashCode;

/**
 * Sent by the agent to APIM: state of the watched subscriptions and brokers, and outcomes of the deletions
 * APIM asked for in its previous reply.
 */
@EqualsAndHashCode(callSuper = true)
public class StatusReportCommand extends IntegrationCommand<StatusReportCommand.Payload> {

    public StatusReportCommand() {
        super(IntegrationCommandType.STATUS_REPORT);
    }

    public StatusReportCommand(final StatusReportCommand.Payload payload) {
        this();
        this.payload = payload;
    }

    /**
     * @param droppedSubscriptionIds subscribe commands the agent dropped because they arrived after their timeout
     */
    public record Payload(
        OrganizationRead organization,
        List<WatchedItemStatus> items,
        List<BrokerStatus> brokers,
        List<ProductPlanSetting> productPlanSettings,
        List<String> droppedSubscriptionIds,
        List<DeletionOutcome> deletionOutcomes
    ) implements io.gravitee.exchange.api.command.Payload {}
}
