package no.entur.kakka.rest;

import no.entur.kakka.KakkaRouteBuilderIntegrationTestBase;
import no.entur.kakka.TestApp;
import no.entur.kakka.security.KakkaAuthorizationService;
import org.apache.camel.EndpointInject;
import org.apache.camel.builder.AdviceWith;
import org.apache.camel.component.mock.MockEndpoint;
import org.junit.jupiter.api.Test;
import org.rutebanken.helper.organisation.NotAuthenticatedException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;

/**
 * Rejected requests to the admin REST API get 403 or 401, and nothing downstream runs.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, classes = TestApp.class)
@AutoConfigureTestRestTemplate
class AdminRestRouteAuthorizationIntegrationTest extends KakkaRouteBuilderIntegrationTestBase {

    @Autowired
    private TestRestTemplate restTemplate;

    @MockitoBean
    private KakkaAuthorizationService kakkaAuthorizationService;

    @EndpointInject("mock:netexExport")
    protected MockEndpoint netexExport;

    @EndpointInject("mock:taskStartBatch")
    protected MockEndpoint taskStartBatch;

    @EndpointInject("mock:orgRegUpdate")
    protected MockEndpoint orgRegUpdate;

    @Test
    void exportIsForbiddenWithoutAdminPrivileges() throws Exception {
        doThrow(new AccessDeniedException("denied")).when(kakkaAuthorizationService).verifyRouteDataAdministratorPrivileges();
        AdviceWith.adviceWith(context, "admin-tiamat-publish-export-full-v2",
                a -> a.weaveByToUri("direct:startNetexExport").replace().to("mock:netexExport"));
        context.start();

        ResponseEntity<String> response = restTemplate.postForEntity("/services/export/stop_places/v2", null, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(netexExport.getReceivedCounter()).isZero();
    }

    @Test
    void buildPipelineRequiresAuthentication() throws Exception {
        doThrow(new NotAuthenticatedException()).when(kakkaAuthorizationService).verifyRouteDataAdministratorPrivileges();
        AdviceWith.adviceWith(context, "admin-task-start-route",
                a -> a.weaveByToUri("direct:taskStartBatch").replace().to("mock:taskStartBatch"));
        context.start();

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/services/geocoder_admin/build_pipeline?task=ADMINISTRATIVE_UNITS_DOWNLOAD", null, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(taskStartBatch.getReceivedCounter()).isZero();
    }

    @Test
    void administrativeZonesUpdateIsForbiddenWithoutOrganisationAdminPrivileges() throws Exception {
        doThrow(new AccessDeniedException("denied")).when(kakkaAuthorizationService).verifyOrganisationAdministratorPrivileges();
        adviceOrgRegUpdate();
        context.start();

        ResponseEntity<String> response = postAdministrativeZonesUpdate();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(orgRegUpdate.getReceivedCounter()).isZero();
    }

    @Test
    void administrativeZonesUpdateRequiresAuthentication() throws Exception {
        doThrow(new NotAuthenticatedException()).when(kakkaAuthorizationService).verifyOrganisationAdministratorPrivileges();
        adviceOrgRegUpdate();
        context.start();

        ResponseEntity<String> response = postAdministrativeZonesUpdate();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(orgRegUpdate.getReceivedCounter()).isZero();
    }

    private void adviceOrgRegUpdate() throws Exception {
        AdviceWith.adviceWith(context, "admin-org-reg-import-admin-zones",
                a -> a.weaveByToUri("direct:updateAdminUnitsInOrgReg").replace().to("mock:orgRegUpdate"));
    }

    private ResponseEntity<String> postAdministrativeZonesUpdate() {
        return restTemplate.postForEntity("/services/organisation_admin/administrative_zones/update", null, String.class);
    }
}
