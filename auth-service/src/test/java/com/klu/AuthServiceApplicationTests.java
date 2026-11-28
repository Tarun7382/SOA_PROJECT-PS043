package com.klu;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:auth-test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"eureka.client.enabled=false",
		"eureka.client.register-with-eureka=false",
		"eureka.client.fetch-registry=false",
		"twilio.account-sid=AC00000000000000000000000000000000",
		"twilio.auth-token=test-token",
		"twilio.verify-service-sid=VA00000000000000000000000000000000",
		"jwt.secret=testing-secret-that-is-at-least-32-bytes-long",
		"spring.mail.username=",
		"spring.mail.password="
})
class AuthServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
