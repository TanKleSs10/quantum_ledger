package com.quantummd.quantumledger;

import com.quantummd.quantumledger.dto.TelegramDTOs.TelegramChatDTO;
import com.quantummd.quantumledger.dto.TelegramDTOs.TelegramEntityDTO;
import com.quantummd.quantumledger.dto.TelegramDTOs.TelegramMessageDTO;
import com.quantummd.quantumledger.dto.TelegramDTOs.TelegramUpdateDTO;
import com.quantummd.quantumledger.entity.Channel;
import com.quantummd.quantumledger.service.InboundEventService;
import com.quantummd.quantumledger.service.outbound.MessageSenderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {
		"telegram.bot-token=test-token",
		"telegram.webhook-secret=test-secret",
		"spring.ai.openai.api-key=test-api-key",
		"quantum.access.registration-mode=OPEN"
})
class QuantumLedgerApplicationTests {
	private static final String CHAT_ID = "8724941470";
	private static final String WEBHOOK_SECRET = "test-secret";
	private static final Pattern MOVEMENT_CODE = Pattern.compile("Movimiento registrado: ([A-Z0-9]{5})");
	private static final Pattern DRAFT_CODE = Pattern.compile("Captura guardada: ([A-Z0-9]{5})");
	private static final Pattern IMPORT_CODE = Pattern.compile("Código: ([A-Z0-9]{5})");

	@Container
	@ServiceConnection
	static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:16"));

	@Autowired
	private InboundEventService inboundEventService;
	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private ObjectMapper objectMapper;
	@MockitoBean
	private MessageSenderService messageSenderService;

	@Test
	void contextLoads() {
	}

	@Test
	void repeatedInboundEventIsClaimedOnlyOnce() {
		assertThat(inboundEventService.claim(Channel.TELEGRAM, "integration:update:1")).isTrue();
		assertThat(inboundEventService.claim(Channel.TELEGRAM, "integration:update:1")).isFalse();
	}

	@Test
	void coreMvpFlowWorksFromTelegramWebhook() throws Exception {
		long updateId = 1000;
		assertThat(send(updateId++, "/start", true)).contains("Bienvenido");
		assertThat(send(updateId++, "/perfil config Diego, 1, 12000, 3000", true))
				.contains("guardé tu configuración inicial");
		assertThat(send(updateId++, "/cuenta nueva Nu, debito, 1234", true))
				.contains("Cuenta creada");

		String expenseResponse = send(updateId++, "108, Nu, despensa", false);
		String expenseCode = code(expenseResponse, MOVEMENT_CODE);
		assertThat(expenseResponse).contains("Categoría:");
		assertThat(send(updateId++, "/gastos", true)).contains("despensa");
		assertThat(send(updateId++, "/resumen", true)).contains("Total gastado: $108");

		assertThat(send(updateId++, "500, Nu -> Efectivo, retiro", false))
				.contains("Transferencia registrada");

		String draftResponse = send(updateId++, "108, boletos de cine", false);
		String draftCode = code(draftResponse, DRAFT_CODE);
		assertThat(send(updateId++, "/pendientes", true)).contains(draftCode);
		assertThat(send(updateId++, "/pendiente " + draftCode + ", cuenta, Efectivo", true))
				.contains("Movimiento registrado");

		String preview = send(updateId++, "50, Nu, cafe\n200, Nu, gasolina", false);
		String importCode = code(preview, IMPORT_CODE);
		assertThat(send(updateId++, "/importar " + importCode + ", confirmar", true))
				.contains("Movimientos creados: 2");

		assertThat(send(updateId++, "/movimiento " + expenseCode + ", monto, 120", true))
				.contains("actualizado");
		assertThat(send(updateId++, "/movimiento " + expenseCode + ", anular, prueba smoke", true))
				.contains("anulado");
		assertThat(send(updateId, "/categoria listar", true)).contains("Categorías de gasto");
	}

	private String send(long updateId, String text, boolean command) throws Exception {
		clearInvocations(messageSenderService);
		List<TelegramEntityDTO> entities = command
				? List.of(new TelegramEntityDTO(0, text.split("\\s+", 2)[0].length(), "bot_command"))
				: List.of();
		TelegramUpdateDTO update = new TelegramUpdateDTO(
				updateId,
				new TelegramMessageDTO(
						updateId,
						new TelegramChatDTO(Long.valueOf(CHAT_ID), "private"),
						text,
						entities
				)
		);

		mockMvc.perform(post("/webhook/telegram")
						.header("X-Telegram-Bot-Api-Secret-Token", WEBHOOK_SECRET)
						.contentType("application/json")
						.content(objectMapper.writeValueAsBytes(update)))
				.andExpect(status().isOk());

		var response = org.mockito.ArgumentCaptor.forClass(String.class);
		verify(messageSenderService).send(eq(Channel.TELEGRAM), eq(CHAT_ID), response.capture());
		return response.getValue();
	}

	private String code(String response, Pattern pattern) {
		var matcher = pattern.matcher(response);
		assertThat(matcher.find()).as("response contains a public code: %s", response).isTrue();
		return matcher.group(1);
	}

}
