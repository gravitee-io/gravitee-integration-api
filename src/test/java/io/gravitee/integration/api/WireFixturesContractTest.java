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

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import io.gravitee.exchange.api.command.Command;
import io.gravitee.exchange.api.command.Exchange;
import io.gravitee.exchange.api.command.Reply;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Reads every command and reply from a JSON file checked in as the released version below sends it, then writes it back.
 * The files are written once and never regenerated from the model: a renamed field, a renamed enum value or a field that
 * now serializes when the peer left it out changes the JSON written back and fails the build, before a mixed-version
 * deployment meets it.
 */
class WireFixturesContractTest {

    private static final String RELEASED_VERSION = "6.3.0";
    private static final String FIXTURES = "contract/" + RELEASED_VERSION + "/";
    private static final String COMMAND = ".command.json";
    private static final String REPLY = ".reply.json";

    /** Added after {@link #RELEASED_VERSION}, which never sent them; {@link BrokerStatusBasicAuthSourceContractTest} covers them. */
    private static final Set<String> ADDED_SINCE = Set.of("payload.brokers[].basicAuthSource", "payload.brokers[].basicAuthReadAt");

    static Stream<String> fixtures() {
        return expectedFixtures().stream();
    }

    @Test
    void everyRegisteredTypeHasAFixtureAndNoFixtureIsLeftOver() throws IOException, URISyntaxException {
        Set<String> present = new TreeSet<>();
        try (Stream<Path> files = Files.list(Path.of(WireFixturesContractTest.class.getClassLoader().getResource(FIXTURES).toURI()))) {
            files.forEach(file -> present.add(file.getFileName().toString()));
        }

        assertThat(present).isEqualTo(expectedFixtures());
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void fixtureReadsAsItsRegisteredType(String fixture) throws IOException {
        Exchange<?> read = read(fixture);

        assertThat(read).isExactlyInstanceOf(registeredClass(fixture));
        assertThat(read.getPayload()).isNotNull();
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void fixtureWrittenBackIsUnchanged(String fixture) throws IOException {
        JsonNode sent = SerDeTestSupport.mapper().readTree(load(fixture));

        JsonNode writtenBack = SerDeTestSupport.mapper().readTree(SerDeTestSupport.toJson(read(fixture)));

        assertThat(writtenBack).isEqualTo(sent);
    }

    @ParameterizedTest
    @MethodSource("fixtures")
    void fixtureSetsEveryPayloadProperty(String fixture) throws IOException {
        var mapper = SerDeTestSupport.mapper();
        JsonNode payload = mapper.readTree(load(fixture)).get("payload");
        JavaType payloadType = mapper.constructType(read(fixture).getClass()).findSuperType(Exchange.class).containedType(0);

        List<String> missing = new ArrayList<>();
        collectMissing(payloadType, payload, "payload", missing, new HashSet<>());

        assertThat(missing).isSubsetOf(ADDED_SINCE);
    }

    private static Set<String> expectedFixtures() {
        Set<String> names = new TreeSet<>();
        SerDeTestSupport.registeredTypes(Command.class)
            .keySet()
            .forEach(type -> names.add(type + COMMAND));
        SerDeTestSupport.registeredTypes(Reply.class)
            .keySet()
            .forEach(type -> names.add(type + REPLY));
        return names;
    }

    private static Class<?> registeredClass(String fixture) {
        return fixture.endsWith(COMMAND)
            ? SerDeTestSupport.registeredTypes(Command.class).get(wireType(fixture))
            : SerDeTestSupport.registeredTypes(Reply.class).get(wireType(fixture));
    }

    private static Exchange<?> read(String fixture) throws IOException {
        String json = load(fixture);
        return fixture.endsWith(COMMAND) ? SerDeTestSupport.readCommand(json) : SerDeTestSupport.readReply(wireType(fixture), json);
    }

    private static String wireType(String fixture) {
        return fixture.substring(0, fixture.indexOf('.'));
    }

    private static String load(String fixture) throws IOException {
        try (InputStream in = WireFixturesContractTest.class.getClassLoader().getResourceAsStream(FIXTURES + fixture)) {
            assertThat(in).as(fixture).isNotNull();
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** Lists each property of {@code type}, nested ones included, that {@code node} does not set, so a field left out of a fixture is not left untested. */
    private static void collectMissing(JavaType type, JsonNode node, String path, List<String> missing, Set<Class<?>> ancestors) {
        if (type.isContainerType()) {
            if (type.getContentType() != null && !type.isMapLikeType()) {
                node.forEach(element -> collectMissing(type.getContentType(), element, path + "[]", missing, ancestors));
            }
            return;
        }
        Class<?> raw = type.getRawClass();
        if (!raw.getName().startsWith("io.gravitee.") || raw.isEnum() || !ancestors.add(raw)) {
            return;
        }
        var mapper = SerDeTestSupport.mapper();
        for (BeanPropertyDefinition property : mapper.getSerializationConfig().introspect(type).findProperties()) {
            if (!property.couldSerialize()) {
                continue;
            }
            JsonNode value = node.get(property.getName());
            if (value == null || value.isNull() || (value.isContainerNode() && value.isEmpty())) {
                missing.add(path + "." + property.getName());
            } else {
                collectMissing(property.getPrimaryType(), value, path + "." + property.getName(), missing, ancestors);
            }
        }
        ancestors.remove(raw);
    }
}
