package com.cook.servers;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
		properties = {
				"spring.datasource.url=jdbc:h2:mem:testdb;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
				"spring.datasource.driver-class-name=org.h2.Driver",
				"spring.datasource.username=sa",
				"spring.datasource.password=",
				"spring.ai.openai.api-key=test-key",
				"spring.ai.openai.base-url=https://api.openai.com"
		}
)
class ServersApplicationTests {

	@Test
	void contextLoads() {
	}

}
