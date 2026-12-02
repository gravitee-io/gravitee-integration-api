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

@Builder
public record BrokerUsernameCheckResult(MessageVpnRef vpn, Outcome outcome, CannotRunReason reason) implements Serializable {
    public enum Outcome {
        PASSED,
        FOREIGN,
        CANNOT_RUN,
        @JsonEnumDefaultValue
        UNKNOWN,
    }

    /** Set only when the outcome is {@link Outcome#CANNOT_RUN}. */
    public enum CannotRunReason {
        MANAGEMENT_PORT_UNREACHABLE,
        CREDENTIALS_REFUSED,
        MANAGEMENT_CERTIFICATE_NOT_VERIFIED,
        BROKER_NOT_RESOLVED,
        @JsonEnumDefaultValue
        UNKNOWN,
    }
}
