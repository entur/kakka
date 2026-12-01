package no.entur.kakka.config;

import no.entur.kakka.KakkaRouteBuilderIntegrationTestBase;
import no.entur.kakka.TestApp;
import org.entur.ror.permission.RemoteBabaRoleAssignmentExtractor;
import org.junit.jupiter.api.Test;
import org.rutebanken.helper.organisation.RoleAssignmentExtractor;
import org.rutebanken.helper.organisation.authorization.AuthorizationService;
import org.rutebanken.helper.organisation.authorization.DefaultAuthorizationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The authorization settings from the Helm configmap. The baba extractor needs a WebClient.Builder bean.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, classes = TestApp.class, properties = {
        "kakka.security.role.assignment.extractor=baba",
        "kakka.security.authorization-service=token-based",
        "user.permission.rest.service.url=http://localhost/services/organisations/users"
})
class ProductionAuthorizationConfigTest extends KakkaRouteBuilderIntegrationTestBase {

    @Autowired
    private RoleAssignmentExtractor roleAssignmentExtractor;

    @Autowired
    private AuthorizationService<Long> authorizationService;

    @Test
    void contextStartsWithProductionAuthorization() {
        assertThat(roleAssignmentExtractor).isInstanceOf(RemoteBabaRoleAssignmentExtractor.class);
        assertThat(authorizationService).isInstanceOf(DefaultAuthorizationService.class);
    }
}
