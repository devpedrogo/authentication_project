package com.devpedrogo.authentication_module;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AuthenticationModuleApplication {

	public static void main(String[] args) {
		SpringApplication.run(AuthenticationModuleApplication.class, args);
	}

}
