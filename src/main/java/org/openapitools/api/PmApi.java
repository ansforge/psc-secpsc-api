package org.openapitools.api;

import java.io.IOException;
import java.util.List;

import org.openapitools.model.ApiError;
import org.openapitools.model.GenericInternalServerErrorDto;
import org.openapitools.model.PersonneMoraleDto;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * API PM (personnes morales) : recherche des structures d'exercice, par identifiant ou par raison sociale.
 */
@Tag(name = "rechercher-pm-controller", description = "Recherche des personnes morales (structures d'exercice)")
public interface PmApi {

	@Operation(operationId = "rechercherPmParIdentifiant", summary = "Rechercher une personne morale par identifiant",
			description = "Cherche identifier dans tous les identifiants de la structure : FINESS site, SIRET site, SIREN site, "
					+ "FINESS d'entité juridique et identifiant RPPS rang. FINESS en premier. identifierType est accepté "
					+ "mais pas utilisé.",
			tags = { "rechercher-pm-controller" }, responses = {
					@ApiResponse(responseCode = "200", description = "Personnes morales trouvées (tableau vide si aucune)", content = {
							@Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = PersonneMoraleDto.class))) }),
					@ApiResponse(responseCode = "400", description = "Paramètre absent ou invalide", content = {
							@Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)) }),
					@ApiResponse(responseCode = "500", description = "Erreur interne serveur", content = {
							@Content(mediaType = "application/json", schema = @Schema(implementation = GenericInternalServerErrorDto.class)) }) })
	@RequestMapping(method = RequestMethod.GET, value = "/pm", produces = { "application/json" })
	ResponseEntity<List<PersonneMoraleDto>> rechercherPmParIdentifiant(
			@Parameter(name = "identifier", description = "FINESS, SIRET, SIREN ou identifiant RPPS rang (9 à 14 caractères)", required = true, in = ParameterIn.QUERY) @RequestParam(value = "identifier", required = false) @Nullable String identifier,
			@Parameter(name = "identifierType", description = "1 FINESS, 3 SIRET, 4 RPPS rang ; accepté mais pas utilisé", in = ParameterIn.QUERY, schema = @Schema(allowableValues = { "1", "3", "4" })) @RequestParam(value = "identifierType", required = false) @Nullable String identifierType,
			@Parameter(name = "limit", description = "Nombre maximum de résultats (1 à 100)", in = ParameterIn.QUERY, schema = @Schema(defaultValue = "20", minimum = "1", maximum = "100")) @RequestParam(value = "limit", required = false) @Nullable String limit)
			throws IOException, InterruptedException;

	@Operation(operationId = "rechercherPmParRaisonSociale", summary = "Rechercher des personnes morales par raison sociale",
			description = "Tous les mots saisis doivent être présents (mots entiers), dans n'importe quel ordre, casse et accents "
					+ "ignorés. Filtres facultatifs : code secteur d'activité, début du code postal. FINESS en premier, puis les "
					+ "structures qui ont le plus de PS rattachés.",
			tags = { "rechercher-pm-controller" }, responses = {
					@ApiResponse(responseCode = "200", description = "Personnes morales trouvées (tableau vide si aucune)", content = {
							@Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = PersonneMoraleDto.class))) }),
					@ApiResponse(responseCode = "400", description = "Paramètre absent ou invalide", content = {
							@Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)) }),
					@ApiResponse(responseCode = "500", description = "Erreur interne serveur", content = {
							@Content(mediaType = "application/json", schema = @Schema(implementation = GenericInternalServerErrorDto.class)) }) })
	@RequestMapping(method = RequestMethod.GET, value = "/pm/search", produces = { "application/json" })
	ResponseEntity<List<PersonneMoraleDto>> rechercherPmParRaisonSociale(
			@Parameter(name = "legalCommercialName", description = "Mots de la raison sociale (3 caractères minimum)", required = true, in = ParameterIn.QUERY) @RequestParam(value = "legalCommercialName", required = false) @Nullable String legalCommercialName,
			@Parameter(name = "activitySectorCode", description = "Code secteur d'activité, recherche exacte (ex. SA01)", in = ParameterIn.QUERY) @RequestParam(value = "activitySectorCode", required = false) @Nullable String activitySectorCode,
			@Parameter(name = "postalCode", description = "Code postal ou début de code postal (2 à 5 caractères)", in = ParameterIn.QUERY) @RequestParam(value = "postalCode", required = false) @Nullable String postalCode,
			@Parameter(name = "limit", description = "Nombre maximum de résultats (1 à 100)", in = ParameterIn.QUERY, schema = @Schema(defaultValue = "20", minimum = "1", maximum = "100")) @RequestParam(value = "limit", required = false) @Nullable String limit)
			throws IOException, InterruptedException;
}
