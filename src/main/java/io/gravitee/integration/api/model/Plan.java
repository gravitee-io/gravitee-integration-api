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
import lombok.Builder;

/**
 * @param id identifier of this plan on the provider, sent back by APIM on subscribe
 * @param stableId optional identifier the provider keeps across versions of the plan (for Solace, the Event API Product id), so APIM
 *     can keep the Gravitee plan and its subscriptions when a new version replaces this one. Null when the provider has none.
 * @author Remi Baptiste (remi.baptiste at graviteesource.com)
 * @author GraviteeSource Team
 */
@Builder
public record Plan(
    String id,
    String name,
    String description,
    PlanSecurityType planSecurityType,
    List<String> characteristics,
    String stableId
) implements Serializable {
    public Plan(String id, String name, String description, PlanSecurityType planSecurityType) {
        this(id, name, description, planSecurityType, List.of());
    }

    public Plan(String id, String name, String description, PlanSecurityType planSecurityType, List<String> characteristics) {
        this(id, name, description, planSecurityType, characteristics, null);
    }
}
