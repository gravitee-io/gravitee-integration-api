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
import java.util.List;
import lombok.Builder;

/**
 * What the agent could read about one messaging service behind a product. Never carries broker credentials.
 *
 * @param usernamesFound set only on the first sync after the broker was attached to the product: the client usernames
 *     on the broker's Message VPN that equal the CN of one of the product's accepted or paused mTLS subscriptions.
 *     No other username of the broker is read or reported. Null when the broker was not newly attached or could not be
 *     read; empty when none of those CNs exists there.
 * @param msgVpnName the Message VPN of the service, as the read returned it. Null when the service was not read, or
 *     from an agent that predates this field.
 * @param basicAuthSource where the {@code basicAuth} value was read. Null when there is no value, or from an agent that
 *     predates this field.
 * @param basicAuthReadAt when the {@code basicAuth} value was read, in epoch milliseconds on the agent's clock. Null when
 *     there is no value, or from an agent that predates this field.
 */
@Builder
public record BrokerStatus(
    String productId,
    String messagingServiceId,
    String cloudServiceId,
    ServiceState serviceState,
    BasicAuth basicAuth,
    ManagementPort managementPort,
    List<String> usernamesFound,
    String msgVpnName,
    BasicAuthSource basicAuthSource,
    Long basicAuthReadAt
) implements Serializable {
    public BrokerStatus(
        String productId,
        String messagingServiceId,
        String cloudServiceId,
        ServiceState serviceState,
        BasicAuth basicAuth,
        ManagementPort managementPort,
        List<String> usernamesFound
    ) {
        this(productId, messagingServiceId, cloudServiceId, serviceState, basicAuth, managementPort, usernamesFound, null);
    }

    public BrokerStatus(
        String productId,
        String messagingServiceId,
        String cloudServiceId,
        ServiceState serviceState,
        BasicAuth basicAuth,
        ManagementPort managementPort,
        List<String> usernamesFound,
        String msgVpnName
    ) {
        this(
            productId,
            messagingServiceId,
            cloudServiceId,
            serviceState,
            basicAuth,
            managementPort,
            usernamesFound,
            msgVpnName,
            null,
            null
        );
    }

    public enum ServiceState {
        EXISTS,
        DOES_NOT_EXIST,
        READ_FAILED,
        @JsonEnumDefaultValue
        UNKNOWN,
    }

    public enum BasicAuth {
        ENABLED,
        DISABLED,
        READ_FAILED,
        @JsonEnumDefaultValue
        UNKNOWN,
    }

    public enum BasicAuthSource {
        /** The broker itself, through its management endpoint. */
        BROKER,
        /** Solace Mission Control, which can be several hours behind the broker. */
        MISSION_CONTROL,
        @JsonEnumDefaultValue
        UNKNOWN,
    }

    public enum ManagementPort {
        REACHABLE,
        UNREACHABLE,
        @JsonEnumDefaultValue
        UNKNOWN,
    }
}
