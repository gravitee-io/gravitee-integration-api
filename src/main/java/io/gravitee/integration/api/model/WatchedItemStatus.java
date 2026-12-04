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
import lombok.Builder;

/**
 * State of one watched subscription on the provider, e.g. {@code providerState} "LIVE" or "NOT_FOUND".
 */
@Builder
public record WatchedItemStatus(
    String subscriptionId,
    String registrationId,
    String accessRequestId,
    String providerState,
    String message
) implements Serializable {}
