package no.entur.kakka.security;

import no.entur.kakka.KakkaRouteBuilderIntegrationTestBase;
import no.entur.kakka.TestApp;
import org.entur.oauth2.multiissuer.MultiIssuerAuthenticationManagerResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The production security filter chain in front of the Camel servlet.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        classes = {TestApp.class, KakkaWebSecurityConfigurerAdapter.class},
        properties = {
                "spring.profiles.active=default,in-memory-blobstore,google-pubsub-autocreate",
                "management.endpoints.web.exposure.exclude=",
                "management.endpoints.web.exposure.include=health,prometheus",
                "management.endpoint.health.access=read-only",
                "management.endpoint.health.probes.enabled=true",
                "management.endpoint.prometheus.access=read-only",
                "management.prometheus.metrics.export.enabled=true"
        })
@ActiveProfiles(value = {"default", "in-memory-blobstore", "google-pubsub-autocreate"}, inheritProfiles = false)
@AutoConfigureTestRestTemplate
class KakkaWebSecurityConfigurerAdapterIntegrationTest extends KakkaRouteBuilderIntegrationTestBase {

    @Autowired
    private TestRestTemplate restTemplate;

    @MockitoBean
    private MultiIssuerAuthenticationManagerResolver multiIssuerAuthenticationManagerResolver;

    @BeforeEach
    void startContext() {
        context.start();
    }

    @Test
    void openApiDocumentIsPublic() {
        ResponseEntity<String> response = restTemplate.getForEntity("/services/openapi.json", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("Kakka Admin API");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/services/geocoder_admin/openapi.json",
            "/services/organisation_admin/openapi.json",
            "/actuator/prometheus",
            "/actuator/health",
            "/actuator/health/liveness",
            "/actuator/health/readiness"
    })
    void publicPathsAreReachableWithoutAuthentication(String path) {
        ResponseEntity<String> response = restTemplate.getForEntity(path, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/services/geocoder_admin/build_pipeline?task=ADMINISTRATIVE_UNITS_DOWNLOAD",
            "/services/organisation_admin/administrative_zones/update",
            "/services/export/stop_places/v2"
    })
    void adminEndpointsRequireAuthentication(String path) {
        ResponseEntity<String> response = restTemplate.postForEntity(path, null, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE)).startsWith("Bearer");
    }
}
