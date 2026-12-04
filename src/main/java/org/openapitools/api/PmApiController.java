package org.openapitools.api;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.openapitools.model.ApiError;
import org.openapitools.model.PersonneMoraleDto;
import org.openapitools.model.PmStructureFromPsApiDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;

/**
 * API PM : relaie les recherches vers l'index des structures de psc-ps-api ({@code /v2/structure}).
 */
@Slf4j
@Controller
@RequestMapping("${openapi.pscPsi.base-path:/api}")
public class PmApiController implements PmApi {

	static final int DEFAULT_LIMIT = 20;
	static final int MAX_LIMIT = 100;
	private static final Set<String> IDENTIFIER_TYPES = Set.of("1", "3", "4");
	private static final Pattern POSTAL_CODE_PREFIX = Pattern.compile("^[0-9AB]{2,5}$");

	private static final ObjectMapper MAPPER = new ObjectMapper()
			.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
	private static final TypeReference<List<PmStructureFromPsApiDto>> STRUCTURE_LIST = new TypeReference<>() {
	};

	private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

	@Value("${openapi.pscApiMajV2.base-path:/api}")
	private String psPath;

	@Override
	public ResponseEntity<List<PersonneMoraleDto>> rechercherPmParIdentifiant(String identifier, String identifierType,
			String limit) throws IOException, InterruptedException {
		log.info("Start - rechercherPmParIdentifiant identifier={} identifierType={} limit={}", identifier,
				identifierType, limit);

		String id = identifier == null ? "" : identifier.trim();
		if (id.length() < 9 || id.length() > 14) {
			return badRequest("/pm", "identifier", identifier, "identifier doit contenir de 9 à 14 caractères");
		}
		if (identifierType != null && !identifierType.isBlank() && !IDENTIFIER_TYPES.contains(identifierType.trim())) {
			return badRequest("/pm", "identifierType", identifierType, "identifierType doit valoir 1, 3 ou 4");
		}
		Integer max = parseLimit(limit);
		if (max == null) {
			return badRequest("/pm", "limit", limit, "limit doit être un entier de 1 à 100");
		}

		// identifierType n'est pas transmis : la recherche porte sur tous les identifiants de la structure
		UriComponentsBuilder uri = UriComponentsBuilder.fromHttpUrl(psPath).path("/v2/structure")
				.queryParam("identifier", id).queryParam("limit", max);
		return callPsApi(uri);
	}

	@Override
	public ResponseEntity<List<PersonneMoraleDto>> rechercherPmParRaisonSociale(String legalCommercialName,
			String activitySectorCode, String postalCode, String limit) throws IOException, InterruptedException {
		log.info("Start - rechercherPmParRaisonSociale legalCommercialName={} activitySectorCode={} postalCode={} limit={}",
				legalCommercialName, activitySectorCode, postalCode, limit);

		String name = legalCommercialName == null ? "" : legalCommercialName.trim();
		if (name.length() < 3) {
			return badRequest("/pm/search", "legalCommercialName", legalCommercialName,
					"legalCommercialName doit contenir au moins 3 caractères");
		}
		String postal = postalCode == null ? "" : postalCode.trim();
		if (!postal.isEmpty() && !POSTAL_CODE_PREFIX.matcher(postal).matches()) {
			return badRequest("/pm/search", "postalCode", postalCode,
					"postalCode doit être un code postal ou un début de code postal (2 à 5 caractères)");
		}
		Integer max = parseLimit(limit);
		if (max == null) {
			return badRequest("/pm/search", "limit", limit, "limit doit être un entier de 1 à 100");
		}

		UriComponentsBuilder uri = UriComponentsBuilder.fromHttpUrl(psPath).path("/v2/structure/search")
				.queryParam("legalCommercialName", name).queryParam("limit", max);
		if (activitySectorCode != null && !activitySectorCode.isBlank()) {
			uri.queryParam("activitySectorCode", activitySectorCode.trim());
		}
		if (!postal.isEmpty()) {
			uri.queryParam("postalCode", postal);
		}
		return callPsApi(uri);
	}

	private ResponseEntity<List<PersonneMoraleDto>> callPsApi(UriComponentsBuilder uriBuilder)
			throws IOException, InterruptedException {
		String uri = uriBuilder.encode().build().toUriString();
		HttpRequest request = HttpRequest.newBuilder().uri(URI.create(uri)).timeout(Duration.ofSeconds(30))
				.header("Accept", "application/json").GET().build();
		log.info("Send request to [{}]", uri);

		HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
		if (response.statusCode() != 200) {
			log.error("psc-ps-api a répondu {} à [{}] : {}", response.statusCode(), uri, response.body());
			return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
		}
		List<PersonneMoraleDto> result = MAPPER.readValue(response.body(), STRUCTURE_LIST).stream()
				.map(PmStructureFromPsApiDto::toPersonneMorale).collect(Collectors.toList());
		log.info("End - {} personne(s) morale(s)", result.size());
		return ResponseEntity.ok(result);
	}

	/** @return la limite, 20 si absente, null si invalide */
	static Integer parseLimit(String limit) {
		if (limit == null || limit.isBlank()) {
			return DEFAULT_LIMIT;
		}
		try {
			int value = Integer.parseInt(limit.trim());
			return value >= 1 && value <= MAX_LIMIT ? value : null;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static ResponseEntity<List<PersonneMoraleDto>> badRequest(String path, String field, Object value,
			String message) {
		log.info("400 {} : {}", path, message);
		ApiError error = new ApiError().timestamp(OffsetDateTime.now()).addFaultyFieldsItem(field)
				.addFaultyValuesItem(value == null ? "" : value).errorMessage(message).path(path);
		return (ResponseEntity) ResponseEntity.badRequest().body(error);
	}
}
