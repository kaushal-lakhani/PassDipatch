package com.example.PassDispatch.PassDispatch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PassDispatchApplication {
	public static void main(String[] args) {
		SpringApplication.run(PassDispatchApplication.class, args);
	}
}
