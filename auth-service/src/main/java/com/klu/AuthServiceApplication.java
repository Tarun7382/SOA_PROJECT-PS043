package com.klu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import java.time.Clock;

@SpringBootApplication
public class AuthServiceApplication {
	@Bean
	Clock authClock() { return Clock.systemUTC(); }

	public static void main(String[] args) {
		SpringApplication.run(AuthServiceApplication.class, args);
	}

}
