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
import com.fasterxml.jackson.databind.introspect.AnnotatedClassResolver;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.fasterxml.jackson.databind.jsontype.NamedType;
import io.gravitee.exchange.api.command.Command;
import io.gravitee.exchange.api.command.Reply;
import io.gravitee.exchange.api.command.unknown.UnknownCommand;
import io.gravitee.integration.api.command.IntegrationCommandType;
import io.gravitee.integration.api.command.check.CheckBrokerUsernamesReply;
import io.gravitee.integration.api.command.cn.ChangeCnReply;
import io.gravitee.integration.api.command.ingest.IngestCommand;
import io.gravitee.integration.api.command.subscribe.SubscribeCommand;
import io.gravitee.integration.api.model.BrokerStatus;
import io.gravitee.integration.api.model.BrokerUsernameCheckResult;
import io.gravitee.integration.api.model.Deletion;
import io.gravitee.integration.api.model.DeletionOutcome;
import io.gravitee.integration.api.model.Plan;
import io.gravitee.integration.api.model.PlanSecurityType;
import io.gravitee.integration.api.model.ProductPlanSetting;
import io.gravitee.integration.api.model.SubscriptionType;
import io.gravitee.integration.api.model.WatchedItemStatus;
import io.gravitee.integration.api.websocket.command.IntegrationExchangeSerDe;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ContractGuardsTest {

    private static final Pattern ADMIN_CREDENTIAL = Pattern.compile(
        "(?i)password|passwd|pwd|adminuser|adminpass|semp|secret|privatekey|token|credential|pem"
    );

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
    void unknownSubscriptionTypeReadsAsUnknown() {
        SubscribeCommand read = SerDeTestSupport.readCommand(
            """
            {"id":"cmd-1","type":"SUBSCRIBE","payload":{"apiId":"api","subscription":{"type":"SOMETHING_NEW"}}}
            """
        );

        assertThat(read.getPayload().subscription().type()).isEqualTo(SubscriptionType.UNKNOWN);
    }

    @Test
    void unknownPlanSecurityTypeKeepsTheOtherPlans() {
        IngestCommand read = SerDeTestSupport.readCommand(
            """
            {"id":"cmd-1","type":"INGEST","payload":{"ingestJobId":"job","apis":[{"id":"api","plans":[
              {"id":"p1","planSecurityType":"SOMETHING_NEW"},{"id":"p2","planSecurityType":"MTLS"}]}]}}
            """
        );

        assertThat(read.getPayload().apis().get(0).getPlans())
            .extracting(Plan::planSecurityType)
            .containsExactly(PlanSecurityType.UNKNOWN, PlanSecurityType.MTLS);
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
            DeletionOutcome.Result.class,
            WatchedItemStatus.ProviderState.class,
            SubscriptionType.class,
            PlanSecurityType.class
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
    void everyFixtureTypeIsRegistered() {
        Set<Class<?>> fixtureTypes = new HashSet<>();
        ContractFixtures.all()
            .values()
            .forEach(exchanges -> exchanges.forEach(e -> fixtureTypes.add(e.getClass())));

        assertThat(registeredExchangeTypes()).containsAll(fixtureTypes);
    }

    @Test
    void noMessageCarriesAdminCredential() {
        var mapper = SerDeTestSupport.mapper();
        Set<String> properties = new TreeSet<>();
        Set<Class<?>> visited = new HashSet<>();
        registeredExchangeTypes().forEach(type -> collectProperties(mapper, mapper.constructType(type), "", properties, visited));

        assertThat(properties).isNotEmpty();
        assertThat(properties)
            .filteredOn(name -> ADMIN_CREDENTIAL.matcher(name).find())
            .isEmpty();
    }

    /** Every command and reply class {@link IntegrationExchangeSerDe} registers on the mapper, so a new one cannot be missed. */
    private static Set<Class<?>> registeredExchangeTypes() {
        var mapper = SerDeTestSupport.mapper();
        var config = mapper.getDeserializationConfig();
        Set<Class<?>> types = new HashSet<>();
        for (Class<?> base : List.of(Command.class, Reply.class)) {
            mapper
                .getSubtypeResolver()
                .collectAndResolveSubtypesByClass(config, AnnotatedClassResolver.resolveWithoutSuperTypes(config, base))
                .stream()
                .map(NamedType::getType)
                .filter(type -> type.getName().startsWith("io.gravitee.integration."))
                .forEach(types::add);
        }
        return types;
    }

    /** Walks the serialized property names of a type from Jackson's metadata, so a field left null in a fixture is still seen. */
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
