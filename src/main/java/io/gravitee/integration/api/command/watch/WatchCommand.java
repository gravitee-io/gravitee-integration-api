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
package io.gravitee.integration.api.command.watch;

import io.gravitee.integration.api.command.IntegrationCommand;
import io.gravitee.integration.api.command.IntegrationCommandType;
import io.gravitee.integration.api.model.WatchedEntry;
import java.util.List;
import lombok.EqualsAndHashCode;

/**
 * Tells the agent which subscriptions to report on in its status reports. Replaces the previous list.
 */
@EqualsAndHashCode(callSuper = true)
public class WatchCommand extends IntegrationCommand<WatchCommand.Payload> {

    public WatchCommand() {
        super(IntegrationCommandType.WATCH);
    }

    public WatchCommand(final WatchCommand.Payload payload) {
        this();
        this.payload = payload;
    }

    public record Payload(List<WatchedEntry> entries) implements io.gravitee.exchange.api.command.Payload {}
}
