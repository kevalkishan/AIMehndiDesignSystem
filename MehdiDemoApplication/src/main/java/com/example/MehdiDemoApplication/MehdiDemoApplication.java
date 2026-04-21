package com.example.MehdiDemoApplication;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;

@SpringBootApplication
@EntityScan(basePackages = "com.example.MehdiDemoApplication.model")
public class MehdiDemoApplication {

	public static void main(String[] args) {
		SpringApplication.run(MehdiDemoApplication.class, args);
	}

}
