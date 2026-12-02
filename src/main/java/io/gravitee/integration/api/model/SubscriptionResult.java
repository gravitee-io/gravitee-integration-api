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

import java.io.Serializable;
import java.util.List;
import java.util.Map;
import lombok.Builder;

/**
 * @param identity what the provider created for this subscription, when it reports it
 * @param brokerCheck per Message VPN result of the broker username check, when one was requested
 */
@Builder
public record SubscriptionResult(
    String graviteeSubscriptionId,
    Map<String, String> metadata,
    String apiKey,
    ProviderIdentity identity,
    List<BrokerUsernameCheckResult> brokerCheck
) implements Serializable {
    public SubscriptionResult(String graviteeSubscriptionId, Map<String, String> metadata, String apiKey) {
        this(graviteeSubscriptionId, metadata, apiKey, null, null);
    }
}
