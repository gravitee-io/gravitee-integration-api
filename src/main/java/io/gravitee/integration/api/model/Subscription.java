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
import java.util.Map;
import lombok.Builder;

/**
 * @author Remi Baptiste (remi.baptiste at graviteesource.com)
 * @author GraviteeSource Team
 */
@Builder
public record Subscription(
    String graviteeSubscriptionId,
    String graviteeApplicationId,
    String graviteeApplicationName,
    SubscriptionType type,
    Map<String, String> metadata,
    /** Common name of the application's client certificate, set for mTLS subscriptions only. */
    String clientCertificateCn
) implements Serializable {
    public Subscription(
        String graviteeSubscriptionId,
        String graviteeApplicationId,
        String graviteeApplicationName,
        SubscriptionType type,
        Map<String, String> metadata
    ) {
        this(graviteeSubscriptionId, graviteeApplicationId, graviteeApplicationName, type, metadata, null);
    }

    public static final String METADATA_PLAN_ID = "planId";
    public static final String METADATA_CONSUMER_KEY = "consumerKey";
    public static final String METADATA_CONSUMER_SECRET = "consumerSecret";

    /**
     * Sent by APIM on unsubscribe so the provider addresses the identity it reported at subscribe
     * (see SubscriptionResult#identity), not one derived from the current client id.
     */
    public static final String METADATA_REGISTRATION_ID = "registrationId";
    public static final String METADATA_ACCESS_REQUEST_ID = "accessRequestId";
    /** "true" once APIM has seen the recorded identity live on the provider. */
    public static final String METADATA_IDENTITY_CONFIRMED = "identityConfirmed";
    /** "true" when the provider last reported the subscription as not found. */
    public static final String METADATA_PROVIDER_NOT_FOUND = "providerNotFound";
}
