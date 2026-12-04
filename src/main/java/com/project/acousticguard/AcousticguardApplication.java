package com.project.acousticguard;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@OpenAPIDefinition(
		info = @Info(
				title = "AcousticGuard REST API",
				version = "1.0",
				description = "Automated Music Similarity, Sampling & Melodic Plagiarism Detection System"
		)
)
@SpringBootApplication
public class AcousticguardApplication {
	public static void main(String[] args) {
		SpringApplication.run(AcousticguardApplication.class, args);
	}
}
