package com.quantummd.quantumledger;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class QuantumLedgerApplication {

	public static void main(String[] args) {
		System.out.println("[QuantumLedgerApplication] starting quantum-ledger");
		SpringApplication.run(QuantumLedgerApplication.class, args);
		System.out.println("[QuantumLedgerApplication] quantum-ledger started");
	}

}
