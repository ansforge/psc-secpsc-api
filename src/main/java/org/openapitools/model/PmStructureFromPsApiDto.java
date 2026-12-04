package org.openapitools.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Structure telle que renvoyée par psc-ps-api (GET /v2/structure, GET /v2/structure/search).
 */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PmStructureFromPsApiDto {

	private String structureTechnicalId;
	private String identifierType;
	private String identifier;
	private String legalCommercialName;
	private String postalCode;
	private String communeCode;
	private String legalEstablishmentFINESS;
	private String activitySectorCode;

	public PersonneMoraleDto toPersonneMorale() {
		return new PersonneMoraleDto(identifierType, identifier, legalCommercialName, postalCode, communeCode,
				legalEstablishmentFINESS, activitySectorCode);
	}
}
