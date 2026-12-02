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
package io.gravitee.integration.api.model;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;
import java.io.Serializable;
import lombok.Builder;

/**
 * State of one watched subscription on the provider.
 *
 * @param message the provider's own message for the state, e.g. the reason of an {@link ProviderState#ERROR}
 */
@Builder
public record WatchedItemStatus(
    String subscriptionId,
    String registrationId,
    String accessRequestId,
    ProviderState providerState,
    String message
) implements Serializable {
    public enum ProviderState {
        PENDING_APPROVAL,
        APPROVED,
        LIVE,
        ERROR,
        REJECTED,
        REVOKED,
        /** The provider has no such access request. */
        NOT_FOUND,
        /** The agent could not read it; APIM keeps the last known state. */
        READ_FAILED,
        @JsonEnumDefaultValue
        UNKNOWN,
    }
}
