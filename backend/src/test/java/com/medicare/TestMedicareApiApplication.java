package com.medicare;

import org.springframework.boot.SpringApplication;

public class TestMedicareApiApplication {

	public static void main(String[] args) {
		SpringApplication.from(MedicareApiApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
