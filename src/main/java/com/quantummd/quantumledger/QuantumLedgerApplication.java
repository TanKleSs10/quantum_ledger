package com.quantummd.quantumledger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class QuantumLedgerApplication {
	public static void main(String[] args) {
		SpringApplication.run(QuantumLedgerApplication.class, args);
	}
}
