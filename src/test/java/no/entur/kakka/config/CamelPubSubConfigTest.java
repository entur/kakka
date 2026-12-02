package no.entur.kakka.config;

import org.apache.camel.Endpoint;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.component.google.pubsub.GooglePubsubEndpoint;
import org.apache.camel.impl.DefaultCamelContext;
import org.apache.camel.spi.InterceptSendToEndpoint;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CamelPubSubConfigTest {

    @Test
    void producerCopiesNoHeadersToAttributes() {
        CamelPubSubConfig.OutboundFilteringHeaderFilterStrategy strategy = new CamelPubSubConfig.OutboundFilteringHeaderFilterStrategy();

        assertThat(strategy.applyFilterToCamelHeaders("RutebankenFileName", "file.zip", null)).isTrue();
        assertThat(strategy.applyFilterToExternalHeaders("RutebankenFileName", "file.zip", null)).isFalse();
    }

    @Test
    void maxDeliveryAttemptsDefaultsToZero() throws Exception {
        try (DefaultCamelContext context = contextWithConfig()) {
            context.start();

            GooglePubsubEndpoint endpoint = context.getEndpoint("google-pubsub:project:queue", GooglePubsubEndpoint.class);

            assertThat(endpoint.isMaxDeliveryAttemptsExplicitlySet()).isTrue();
            assertThat(endpoint.getMaxDeliveryAttempts()).isZero();
        }
    }

    @Test
    void explicitMaxDeliveryAttemptsIsKept() throws Exception {
        try (DefaultCamelContext context = contextWithConfig()) {
            context.start();

            GooglePubsubEndpoint endpoint = context.getEndpoint("google-pubsub:project:queue?maxDeliveryAttempts=5", GooglePubsubEndpoint.class);

            assertThat(endpoint.getMaxDeliveryAttempts()).isEqualTo(5);
        }
    }

    @Test
    void maxDeliveryAttemptsDefaultsToZeroOnInterceptedEndpoints() throws Exception {
        try (DefaultCamelContext context = contextWithConfig()) {
            for (int i = 0; i < 10; i++) {
                int n = i;
                context.addRoutes(new RouteBuilder() {
                    @Override
                    public void configure() {
                        interceptSendToEndpoint("google-pubsub:*").to("mock:intercepted" + n);
                        from("direct:in" + n).autoStartup(false).to("google-pubsub:project:queue" + n);
                    }
                });
            }
            context.start();

            for (int i = 0; i < 10; i++) {
                Endpoint endpoint = context.getEndpoint("google-pubsub:project:queue" + i);
                GooglePubsubEndpoint pubsub = (GooglePubsubEndpoint) (endpoint instanceof InterceptSendToEndpoint intercepted
                        ? intercepted.getOriginalEndpoint()
                        : endpoint);
                assertThat(pubsub.getMaxDeliveryAttempts()).as("queue" + i).isZero();
            }
        }
    }

    private static DefaultCamelContext contextWithConfig() {
        DefaultCamelContext context = new DefaultCamelContext();
        new CamelPubSubConfig().pubsubMaxDeliveryAttemptsDefault().beforeApplicationStart(context);
        return context;
    }
}
