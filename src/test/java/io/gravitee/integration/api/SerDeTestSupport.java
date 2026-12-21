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
package io.gravitee.integration.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.AnnotatedClassResolver;
import io.gravitee.exchange.api.command.Command;
import io.gravitee.exchange.api.command.Exchange;
import io.gravitee.exchange.api.command.Reply;
import io.gravitee.exchange.api.websocket.protocol.ProtocolVersion;
import io.gravitee.integration.api.websocket.command.IntegrationExchangeSerDe;
import java.util.Map;
import java.util.TreeMap;

public final class SerDeTestSupport {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final IntegrationExchangeSerDe SERDE = new IntegrationExchangeSerDe(MAPPER);

    private SerDeTestSupport() {}

    /** The mapper the serializer registered its command and reply types on. */
    public static ObjectMapper mapper() {
        return MAPPER;
    }

    public static String toJson(Exchange<?> exchange) {
        return SERDE.serialize(ProtocolVersion.V1, exchange);
    }

    public static <C extends Command<?>> C readCommand(String json) {
        return SERDE.deserializeAsCommand(ProtocolVersion.V1, null, json);
    }

    public static <R extends Reply<?>> R readReply(String type, String json) {
        return SERDE.deserializeAsReply(ProtocolVersion.V1, type, json);
    }

    public static <C extends Command<?>> C roundTripCommand(C command) {
        return readCommand(toJson(command));
    }

    public static <R extends Reply<?>> R roundTripReply(R reply) {
        return readReply(reply.getType(), toJson(reply));
    }

    /** The integration subtypes of {@code base} the serializer registered, by wire type name, so a new one cannot be missed. */
    public static Map<String, Class<?>> registeredTypes(Class<?> base) {
        var config = MAPPER.getDeserializationConfig();
        Map<String, Class<?>> types = new TreeMap<>();
        MAPPER.getSubtypeResolver()
            .collectAndResolveSubtypesByClass(config, AnnotatedClassResolver.resolveWithoutSuperTypes(config, base))
            .stream()
            .filter(type -> type.getType().getName().startsWith("io.gravitee.integration."))
            .forEach(type -> types.put(type.getName(), type.getType()));
        return types;
    }
}
