
package fr.miage.skull.market;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:marketcontext;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"skull.jwt.secret=market-test-secret-at-least-32-bytes"
})
class MarketServiceApplicationTests {

	@Test
	void contextLoads() {
	}
}
