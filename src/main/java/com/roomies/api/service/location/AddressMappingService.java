package com.roomies.api.service.location;

import com.roomies.api.model.GenericAddressInformation;

import java.util.List;

/**
 * Provider-neutral boundary for address autocomplete and address normalization.
 * Implementations adapt provider-specific responses to the shared address model.
 *
 * @author Kofi Boateng
 */
public interface AddressMappingService {
    GenericAddressInformation mapAddress(String address);
    List<String> getAutocompleteSuggestions(String partialAddress);
}
