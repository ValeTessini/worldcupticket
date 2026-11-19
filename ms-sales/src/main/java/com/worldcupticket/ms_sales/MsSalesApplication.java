package com.worldcupticket.ms_sales;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MsSalesApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsSalesApplication.class, args);
	}

}
