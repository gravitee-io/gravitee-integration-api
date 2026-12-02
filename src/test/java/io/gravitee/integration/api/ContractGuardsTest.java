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

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import io.gravitee.exchange.api.command.unknown.UnknownCommand;
import io.gravitee.integration.api.command.IntegrationCommandType;
import io.gravitee.integration.api.command.check.CheckBrokerUsernamesReply;
import io.gravitee.integration.api.command.cn.ChangeCnReply;
import io.gravitee.integration.api.model.BrokerStatus;
import io.gravitee.integration.api.model.BrokerUsernameCheckResult;
import io.gravitee.integration.api.model.Deletion;
import io.gravitee.integration.api.model.DeletionOutcome;
import io.gravitee.integration.api.model.ProductPlanSetting;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ContractGuardsTest {

    private static final Pattern ADMIN_CREDENTIAL = Pattern.compile("(?i)password|adminuser|adminpass|semp|secret|privatekey");

    @Test
    void unregisteredTypeBecomesUnknownCommand() {
        Object read = SerDeTestSupport.readCommand(
            """
            {"id":"cmd-1","type":"SOME_FUTURE_TYPE","payload":{"newCn":"x"}}
            """
        );

        assertThat(read).isInstanceOf(UnknownCommand.class);
    }

    @Test
    void unknownEnumValueReadsAsUnknown() {
        CheckBrokerUsernamesReply read = SerDeTestSupport.readReply(
            "CHECK_BROKER_USERNAMES",
            """
            {"id":"r-1","commandId":"c","type":"CHECK_BROKER_USERNAMES","commandStatus":"SUCCEEDED",
             "payload":{"results":[{"outcome":"SOMETHING_NEW","reason":"ALSO_NEW"}]}}
            """
        );

        assertThat(read.getPayload().results().get(0).outcome()).isEqualTo(BrokerUsernameCheckResult.Outcome.UNKNOWN);
        assertThat(read.getPayload().results().get(0).reason()).isEqualTo(BrokerUsernameCheckResult.CannotRunReason.UNKNOWN);
    }

    @Test
    void everyNewEnumHasAnUnknownDefault() throws Exception {
        List<Class<? extends Enum<?>>> enums = List.of(
            BrokerUsernameCheckResult.Outcome.class,
            BrokerUsernameCheckResult.CannotRunReason.class,
            ChangeCnReply.Outcome.class,
            BrokerStatus.ServiceState.class,
            BrokerStatus.BasicAuth.class,
            BrokerStatus.ManagementPort.class,
            ProductPlanSetting.Source.class,
            Deletion.Kind.class,
            DeletionOutcome.Result.class
        );
        for (Class<? extends Enum<?>> type : enums) {
            assertThat(type.getField("UNKNOWN").isAnnotationPresent(JsonEnumDefaultValue.class)).as(type.getName()).isTrue();
        }
    }

    @Test
    void everyMessageTypeHasAFixture() {
        assertThat(ContractFixtures.all().keySet()).containsExactlyInAnyOrder(IntegrationCommandType.values());
    }

    @Test
    void noMessageCarriesAdminCredential() {
        var mapper = new ObjectMapper();
        Set<String> properties = new TreeSet<>();
        Set<Class<?>> visited = new HashSet<>();
        ContractFixtures.all()
            .values()
            .forEach(exchanges ->
                exchanges.forEach(e -> collectProperties(mapper, mapper.constructType(e.getClass()), "", properties, visited))
            );

        assertThat(properties).isNotEmpty();
        assertThat(properties)
            .filteredOn(name -> ADMIN_CREDENTIAL.matcher(name).find())
            .isEmpty();
    }

    /** Walks the serialised property names of a type from Jackson's metadata, so a field left null in a fixture is still seen. */
    private static void collectProperties(ObjectMapper mapper, JavaType type, String path, Set<String> out, Set<Class<?>> visited) {
        if (type.isContainerType()) {
            if (type.getContentType() != null) {
                collectProperties(mapper, type.getContentType(), path, out, visited);
            }
            return;
        }
        Class<?> raw = type.getRawClass();
        if (!raw.getName().startsWith("io.gravitee.") || raw.isEnum() || !visited.add(raw)) {
            return;
        }
        for (BeanPropertyDefinition property : mapper.getSerializationConfig().introspect(type).findProperties()) {
            out.add(path + property.getName());
            collectProperties(mapper, property.getPrimaryType(), path + property.getName() + ".", out, visited);
        }
    }
}
