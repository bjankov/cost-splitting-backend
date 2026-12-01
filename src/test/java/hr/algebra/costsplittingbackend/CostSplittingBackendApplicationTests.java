package hr.algebra.costsplittingbackend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "app.jwt.secret=integration-test-secret-integration-test-123")
@SpringBootTest
class CostSplittingBackendApplicationTests {

  @Test
  void contextLoads() {
  }

}
