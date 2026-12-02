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

import io.gravitee.integration.api.command.IntegrationCommand;
import io.gravitee.integration.api.command.IntegrationCommandType;
import io.gravitee.integration.api.model.BrokerUsernameCheckRequest;
import java.util.List;
import lombok.EqualsAndHashCode;

/**
 * Asks the agent to move an application's client certificate common name from {@code oldCn} to {@code newCn}
 * on the provider registration {@code registrationId}. An agent that does not know this type answers "unknown command"
 * and changes nothing.
 *
 * <p>Before any replacement, the agent reads the CN that the registration's credential carries now:
 * <ul>
 *     <li>equal to {@code newCn}: the change is already applied, for example by an earlier attempt whose reply was
 *     lost. The agent sends no replacement and replies {@link ChangeCnReply.Outcome#APPLIED}.</li>
 *     <li>equal to {@code oldCn}: the agent replaces the credential.</li>
 *     <li>any other CN: the agent sends no replacement and replies {@link ChangeCnReply.Outcome#REFUSED}, naming the
 *     CN it read in the message. A command built on a stale view never overwrites a CN that APIM did not expect.</li>
 *     <li>no registration or no credential: the agent sends no replacement and replies with an error naming what is
 *     missing, not with an outcome. APIM decides when the change fails.</li>
 * </ul>
 * The organization-wide CN collision checks, and the undo they can trigger, apply on top of this.
 *
 * <p>CNs are compared as exact strings: case-sensitive, with no trimming and no RFC 4514 unescaping. APIM only sends
 * CNs that meet the provider's credential format (Solace Event Portal: 8 to 64 letters, digits, {@code _} and
 * {@code -}), which holds no whitespace and no character that RFC 4514 escapes, so the value is the one the provider
 * stores.
 *
 * <p>{@code sentAtEpochMs} is APIM's wall clock when it sent the command and {@code commandTimeoutMs} is APIM's
 * time-out for it. The agent's deadline is the earlier of {@code sentAtEpochMs + commandTimeoutMs} and its own
 * receive time plus {@code commandTimeoutMs}, read on its own clock: an APIM clock ahead of the agent's never extends
 * the deadline, and an APIM clock behind it shortens the deadline by the skew. Past the deadline the agent starts no
 * replacement for the command and replies with an error, not with an outcome; the collision undo of a replacement
 * already sent still runs. When either field is null, or the time-out is not positive (an APIM that predates them),
 * the command has no deadline. A CHANGE_CN dropped at its deadline, or applied after APIM stopped waiting for the
 * reply, is not reported to APIM.
 */
@EqualsAndHashCode(callSuper = true)
public class ChangeCnCommand extends IntegrationCommand<ChangeCnCommand.Payload> {

    public ChangeCnCommand() {
        super(IntegrationCommandType.CHANGE_CN);
    }

    public ChangeCnCommand(final ChangeCnCommand.Payload payload) {
        this();
        this.payload = payload;
    }

    public record Payload(
        String applicationId,
        String registrationId,
        String newCn,
        String oldCn,
        List<String> liveAccessRequestIds,
        BrokerUsernameCheckRequest brokerCheck,
        Long sentAtEpochMs,
        Long commandTimeoutMs
    ) implements io.gravitee.exchange.api.command.Payload {}
}
