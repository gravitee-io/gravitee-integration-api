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
 * One subscription the agent must keep reporting on.
 *
 * @param closedInGraviteeOnly the subscription is closed in Gravitee but its provider objects still exist
 */
@Builder
public record WatchedEntry(
    String subscriptionId,
    String registrationId,
    String accessRequestId,
    boolean identityConfirmed,
    boolean closedInGraviteeOnly
) implements Serializable {}
