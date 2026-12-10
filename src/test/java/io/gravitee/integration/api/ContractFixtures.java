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

import io.gravitee.exchange.api.command.Exchange;
import io.gravitee.integration.api.command.IntegrationCommandType;
import io.gravitee.integration.api.command.check.CheckBrokerUsernamesCommand;
import io.gravitee.integration.api.command.check.CheckBrokerUsernamesReply;
import io.gravitee.integration.api.command.cn.ChangeCnCommand;
import io.gravitee.integration.api.command.cn.ChangeCnReply;
import io.gravitee.integration.api.command.discover.DiscoverCommand;
import io.gravitee.integration.api.command.discover.DiscoverReply;
import io.gravitee.integration.api.command.hello.HelloCommand;
import io.gravitee.integration.api.command.ingest.IngestCommand;
import io.gravitee.integration.api.command.ingest.IngestReply;
import io.gravitee.integration.api.command.ingest.StartIngestCommand;
import io.gravitee.integration.api.command.ingest.StartIngestReply;
import io.gravitee.integration.api.command.status.StatusReportCommand;
import io.gravitee.integration.api.command.status.StatusReportReply;
import io.gravitee.integration.api.command.subscribe.SubscribeCommand;
import io.gravitee.integration.api.command.subscribe.SubscribeReply;
import io.gravitee.integration.api.command.unsubscribe.UnsubscribeCommand;
import io.gravitee.integration.api.command.unsubscribe.UnsubscribeReply;
import io.gravitee.integration.api.command.watch.WatchCommand;
import io.gravitee.integration.api.command.watch.WatchReply;
import io.gravitee.integration.api.model.Api;
import io.gravitee.integration.api.model.ApiType;
import io.gravitee.integration.api.model.BrokerStatus;
import io.gravitee.integration.api.model.BrokerUsernameCheckRequest;
import io.gravitee.integration.api.model.BrokerUsernameCheckResult;
import io.gravitee.integration.api.model.Deletion;
import io.gravitee.integration.api.model.DeletionOutcome;
import io.gravitee.integration.api.model.MessageVpnRef;
import io.gravitee.integration.api.model.OrganizationRead;
import io.gravitee.integration.api.model.Plan;
import io.gravitee.integration.api.model.PlanSecurityType;
import io.gravitee.integration.api.model.ProductPlanSetting;
import io.gravitee.integration.api.model.ProviderIdentity;
import io.gravitee.integration.api.model.Subscription;
import io.gravitee.integration.api.model.SubscriptionResult;
import io.gravitee.integration.api.model.SubscriptionType;
import io.gravitee.integration.api.model.WatchedEntry;
import io.gravitee.integration.api.model.WatchedItemStatus;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One fully populated command and reply per message type. Every type in {@link IntegrationCommandType} must have an entry.
 */
final class ContractFixtures {

    private ContractFixtures() {}

    static final MessageVpnRef VPN = new MessageVpnRef("svc-1", "vpn-1");
    static final BrokerUsernameCheckRequest CHECK = new BrokerUsernameCheckRequest(List.of(VPN), List.of("product-1"));
    static final List<BrokerUsernameCheckResult> RESULTS = List.of(
        new BrokerUsernameCheckResult(
            VPN,
            BrokerUsernameCheckResult.Outcome.CANNOT_RUN,
            BrokerUsernameCheckResult.CannotRunReason.CREDENTIALS_REFUSED
        )
    );
    static final Subscription SUBSCRIPTION = new Subscription("s", "app", "App", SubscriptionType.MTLS, Map.of("planId", "p"), "app-cn");
    static final Api API = Api.builder()
        .uniqueId("u")
        .id("api")
        .name("Api")
        .version("1")
        .description("d")
        .type(ApiType.MESSAGE)
        .plans(List.of(new Plan("p", "Plan", "d", PlanSecurityType.MTLS, List.of("c"), "product-1")))
        .build();

    static Map<IntegrationCommandType, List<Exchange<?>>> all() {
        var deletion = new Deletion(Deletion.Kind.ACCESS_REQUEST, "reg", "ar");
        return Map.ofEntries(
            Map.entry(
                IntegrationCommandType.HELLO,
                List.of(new HelloCommand("h", new HelloCommand.Payload("t", "solace", Set.of("mtls"), new OrganizationRead("org", "f"))))
            ),
            Map.entry(IntegrationCommandType.DISCOVER, List.of(new DiscoverCommand(), new DiscoverReply("c", List.of(API), true))),
            Map.entry(
                IntegrationCommandType.START_INGEST,
                List.of(new StartIngestCommand("job", List.of("api")), new StartIngestReply("c", "job", 1L))
            ),
            Map.entry(IntegrationCommandType.INGEST, List.of(new IngestCommand("job", List.of(API), true), new IngestReply("c"))),
            Map.entry(
                IntegrationCommandType.SUBSCRIBE,
                List.of(
                    new SubscribeCommand(new SubscribeCommand.Payload("api", SUBSCRIPTION, 1L, 2L, CHECK, Map.of("airport", "KABQ"))),
                    new SubscribeReply(
                        "c",
                        new SubscriptionResult("s", Map.of("k", "v"), "key", new ProviderIdentity("reg", "ar", "org"), RESULTS)
                    )
                )
            ),
            Map.entry(IntegrationCommandType.UNSUBSCRIBE, List.of(new UnsubscribeCommand("api", SUBSCRIPTION), new UnsubscribeReply("c"))),
            Map.entry(
                IntegrationCommandType.CHANGE_CN,
                List.of(
                    new ChangeCnCommand(new ChangeCnCommand.Payload("app", "reg", "new", "old", List.of("ar"), CHECK, 1L, 2L)),
                    new ChangeCnReply("c", new ChangeCnReply.Payload(ChangeCnReply.Outcome.APPLIED, "m", RESULTS))
                )
            ),
            Map.entry(
                IntegrationCommandType.CHECK_BROKER_USERNAMES,
                List.of(
                    new CheckBrokerUsernamesCommand(new CheckBrokerUsernamesCommand.Payload("app", "cn", CHECK)),
                    new CheckBrokerUsernamesReply("c", new CheckBrokerUsernamesReply.Payload(RESULTS))
                )
            ),
            Map.entry(
                IntegrationCommandType.WATCH,
                List.of(
                    new WatchCommand(new WatchCommand.Payload(List.of(new WatchedEntry("s", "reg", "ar", true, true)))),
                    new WatchReply("c", new WatchReply.Payload())
                )
            ),
            Map.entry(
                IntegrationCommandType.STATUS_REPORT,
                List.of(
                    new StatusReportCommand(
                        new StatusReportCommand.Payload(
                            new OrganizationRead("org", "f"),
                            List.of(new WatchedItemStatus("s", "reg", "ar", WatchedItemStatus.ProviderState.LIVE, "m")),
                            List.of(
                                new BrokerStatus(
                                    "product-1",
                                    "svc-1",
                                    "cloud-1",
                                    BrokerStatus.ServiceState.EXISTS,
                                    BrokerStatus.BasicAuth.ENABLED,
                                    BrokerStatus.ManagementPort.REACHABLE,
                                    List.of("u1")
                                )
                            ),
                            List.of(
                                new ProductPlanSetting("product-1", List.of(PlanSecurityType.MTLS), ProductPlanSetting.Source.BUILT_IN)
                            ),
                            List.of("s"),
                            List.of(new DeletionOutcome(deletion, DeletionOutcome.Result.FAILED, "r"))
                        )
                    ),
                    new StatusReportReply("c", new StatusReportReply.Payload(List.of(deletion)))
                )
            )
        );
    }
}
