package org.openapitools.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.sun.net.httpserver.HttpServer;

class PmApiControllerTest {

	private static final String PS_API_BODY = "[{\"structureTechnicalId\":\"F750100232\",\"identifierType\":\"1\","
			+ "\"identifier\":\"750100232\",\"siteFINESS\":\"750100232\",\"siteSIRET\":\"26750045200201\","
			+ "\"legalEstablishmentFINESS\":\"750712184\",\"legalCommercialName\":\"GHU APHP NUP SITE BICHAT C BERNARD\","
			+ "\"postalCode\":\"75877\",\"communeCode\":\"75118\",\"activitySectorCode\":\"SA01\",\"nbSituations\":3724},"
			+ "{\"structureTechnicalId\":\"R10100000216844\",\"identifierType\":\"3\",\"identifier\":\"26750045200201\","
			+ "\"legalEstablishmentFINESS\":\"\",\"legalCommercialName\":\"etablissement public de santé\","
			+ "\"postalCode\":\"75018\",\"communeCode\":\"75118\",\"activitySectorCode\":\"SA62\",\"nbSituations\":2}]";

	private HttpServer psApi;
	private final List<String> received = new ArrayList<>();
	private int psApiStatus = 200;
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() throws IOException {
		psApi = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
		psApi.createContext("/psc-api-maj/api/v2/structure", exchange -> {
			received.add(exchange.getRequestURI().toString());
			byte[] body = (psApiStatus == 200 ? PS_API_BODY : "{}").getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(psApiStatus, body.length);
			try (OutputStream os = exchange.getResponseBody()) {
				os.write(body);
			}
		});
		psApi.start();

		PmApiController controller = new PmApiController();
		ReflectionTestUtils.setField(controller, "psPath",
				"http://localhost:" + psApi.getAddress().getPort() + "/psc-api-maj/api");
		mockMvc = MockMvcBuilders.standaloneSetup(controller).addPlaceholderValue("openapi.pscPsi.base-path", "/api")
				.build();
	}

	@AfterEach
	void tearDown() {
		psApi.stop(0);
	}

	@Test
	@DisplayName("GET /pm : format PersonneMoraleDto (idEJ), identifierType non transmis à ps-api")
	void rechercherParIdentifiant() throws Exception {
		mockMvc.perform(get("/api/pm").param("identifier", " 26750045200201 ").param("identifierType", "3"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].identifierType").value("1"))
				.andExpect(jsonPath("$[0].identifier").value("750100232"))
				.andExpect(jsonPath("$[0].legalCommercialName").value("GHU APHP NUP SITE BICHAT C BERNARD"))
				.andExpect(jsonPath("$[0].postalCode").value("75877"))
				.andExpect(jsonPath("$[0].communeCode").value("75118"))
				.andExpect(jsonPath("$[0].idEJ").value("750712184"))
				.andExpect(jsonPath("$[0].activitySectorCode").value("SA01"))
				.andExpect(jsonPath("$[0].structureTechnicalId").doesNotExist())
				.andExpect(jsonPath("$[0].nbSituations").doesNotExist())
				.andExpect(jsonPath("$[1].identifierType").value("3"))
				.andExpect(jsonPath("$[1].idEJ").value(""));

		assertThat(received).containsExactly("/psc-api-maj/api/v2/structure?identifier=26750045200201&limit=20");
	}

	@Test
	@DisplayName("GET /pm/search : paramètres relayés à ps-api, accents encodés")
	void rechercherParRaisonSociale() throws Exception {
		mockMvc.perform(get("/api/pm/search").param("legalCommercialName", "hôpital bichat")
				.param("activitySectorCode", "SA01").param("postalCode", "75").param("limit", "5"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2));

		assertThat(received).containsExactly("/psc-api-maj/api/v2/structure/search"
				+ "?legalCommercialName=h%C3%B4pital%20bichat&limit=5&activitySectorCode=SA01&postalCode=75");
	}

	@Test
	@DisplayName("Paramètres invalides : 400 ApiError, ps-api pas appelé")
	void parametresInvalides() throws Exception {
		mockMvc.perform(get("/api/pm")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.faultyFields[0]").value("identifier"));
		mockMvc.perform(get("/api/pm").param("identifier", "12345678")).andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/pm").param("identifier", "123456789012345")).andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/pm").param("identifier", "750100232").param("identifierType", "2"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.faultyFields[0]").value("identifierType"));
		mockMvc.perform(get("/api/pm").param("identifier", "750100232").param("limit", "101"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.faultyFields[0]").value("limit"));
		mockMvc.perform(get("/api/pm").param("identifier", "750100232").param("limit", "abc"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/pm/search").param("legalCommercialName", " ab "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errorMessage").value("legalCommercialName doit contenir au moins 3 caractères"))
				.andExpect(jsonPath("$.path").value("/pm/search"));
		mockMvc.perform(get("/api/pm/search").param("legalCommercialName", "bichat").param("postalCode", "7"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.faultyFields[0]").value("postalCode"));

		assertThat(received).isEmpty();
	}

	@Test
	@DisplayName("Erreur de ps-api : 500")
	void erreurPsApi() throws Exception {
		psApiStatus = 503;
		mockMvc.perform(get("/api/pm").param("identifier", "750100232")).andExpect(status().isInternalServerError());
	}

	@Test
	@DisplayName("limit : 20 par défaut, 1 à 100")
	void parseLimit() {
		assertThat(PmApiController.parseLimit(null)).isEqualTo(20);
		assertThat(PmApiController.parseLimit(" ")).isEqualTo(20);
		assertThat(PmApiController.parseLimit("1")).isEqualTo(1);
		assertThat(PmApiController.parseLimit("100")).isEqualTo(100);
		assertThat(PmApiController.parseLimit("0")).isNull();
		assertThat(PmApiController.parseLimit("x")).isNull();
	}
}
