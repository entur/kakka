package no.entur.kakka.config;

import org.apache.camel.CamelContext;
import org.apache.camel.Endpoint;
import org.apache.camel.Exchange;
import org.apache.camel.component.google.pubsub.GooglePubsubComponent;
import org.apache.camel.component.google.pubsub.GooglePubsubEndpoint;
import org.apache.camel.component.google.pubsub.GooglePubsubHeaderFilterStrategy;
import org.apache.camel.spi.ComponentCustomizer;
import org.apache.camel.spi.InterceptSendToEndpoint;
import org.apache.camel.spring.boot.CamelContextConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CamelPubSubConfig {

    /**
     * Since Camel 4.14.1 the producer also copies all Camel headers to message attributes. Block that,
     * so only the attribute map from BaseRouteBuilder is published.
     */
    @Bean
    ComponentCustomizer googlePubsubHeaderFilterCustomizer() {
        return ComponentCustomizer
                .builder(GooglePubsubComponent.class)
                .build(component -> component.setHeaderFilterStrategy(new OutboundFilteringHeaderFilterStrategy()));
    }

    /**
     * Since Camel 4.19 consumers read the dead-letter policy of the subscription at startup. The service
     * account cannot do that, and the subscriptions have no dead-letter policy. 0 skips the lookup.
     */
    @Bean
    CamelContextConfiguration pubsubMaxDeliveryAttemptsDefault() {
        return new CamelContextConfiguration() {
            @Override
            public void beforeApplicationStart(CamelContext camelContext) {
                camelContext.getCamelContextExtension()
                        .registerEndpointCallback(CamelPubSubConfig::defaultPubsubMaxDeliveryAttempts);
            }

            @Override
            public void afterApplicationStart(CamelContext camelContext) {
                // nothing to do
            }
        };
    }

    static Endpoint defaultPubsubMaxDeliveryAttempts(String uri, Endpoint endpoint) {
        // interceptSendToEndpoint can wrap the endpoint before this callback runs
        Endpoint target = endpoint instanceof InterceptSendToEndpoint intercepted
                ? intercepted.getOriginalEndpoint()
                : endpoint;
        if (target instanceof GooglePubsubEndpoint pubsub && !pubsub.isMaxDeliveryAttemptsExplicitlySet()) {
            pubsub.setMaxDeliveryAttempts(0);
        }
        return endpoint;
    }

    static class OutboundFilteringHeaderFilterStrategy extends GooglePubsubHeaderFilterStrategy {

        @Override
        public boolean applyFilterToCamelHeaders(String headerName, Object headerValue, Exchange exchange) {
            return true;
        }
    }
}
