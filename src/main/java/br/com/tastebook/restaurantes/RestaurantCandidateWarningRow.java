package br.com.tastebook.restaurantes;

import java.util.UUID;

interface RestaurantCandidateWarningRow {

    UUID getId();

    Boolean getSameNameInCity();

    Boolean getSameNameAndAddressInCity();

    Boolean getSameNameCandidate();

}
