package com.quantummd.quantumledger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.service.InboundEventService;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(properties = {
		"telegram.bot-token=test-token",
		"telegram.webhook-secret=test-secret",
		"spring.ai.openai.api-key=test-api-key"
})
class QuantumLedgerApplicationTests {
	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:16"));

	@Autowired
	private InboundEventService inboundEventService;

	@Test
	void contextLoads() {
	}

	@Test
	void repeatedInboundEventIsClaimedOnlyOnce() {
		assertThat(inboundEventService.claim(Channel.TELEGRAM, "integration:update:1")).isTrue();
		assertThat(inboundEventService.claim(Channel.TELEGRAM, "integration:update:1")).isFalse();
	}

}
