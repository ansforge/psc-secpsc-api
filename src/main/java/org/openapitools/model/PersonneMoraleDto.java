package org.openapitools.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Personne morale (structure d'exercice) renvoyée par GET /pm et GET /pm/search.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(name = "PersonneMoraleDto", description = "Personne morale (structure d'exercice). Même format pour les deux recherches.")
public class PersonneMoraleDto {

	@Schema(description = "Type d'identifiant, calculé par le SEC PSC : 1 FINESS, 3 SIRET, 4 RPPS rang", example = "1",
			allowableValues = { "1", "3", "4" })
	@JsonProperty("identifierType")
	private String identifierType;

	@Schema(description = "Identifiant de la structure (priorité FINESS site › SIRET site › RPPS rang)", example = "750100232")
	@JsonProperty("identifier")
	private String identifier;

	@Schema(description = "Raison sociale du site", example = "GHU APHP NUP SITE BICHAT C BERNARD")
	@JsonProperty("legalCommercialName")
	private String legalCommercialName;

	@Schema(description = "Code postal", example = "75877")
	@JsonProperty("postalCode")
	private String postalCode;

	@Schema(description = "Code commune INSEE (peut être vide)", example = "75118")
	@JsonProperty("communeCode")
	private String communeCode;

	@Schema(description = "FINESS de l'entité juridique (vide pour les structures sans FINESS)", example = "750712184")
	@JsonProperty("idEJ")
	private String idEJ;

	@Schema(description = "Code secteur d'activité (TRE_R02-SecteurActivite, peut être vide)", example = "SA01")
	@JsonProperty("activitySectorCode")
	private String activitySectorCode;
}
