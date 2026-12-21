package com.roomies.api.util.custom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AddressTrieTest {

    private AddressTrie addressTrie;

    @BeforeEach
    void setUp() {
        addressTrie = new AddressTrie();
    }

    @Test
    void matchesCaseInsensitivelyAndIgnoresWhitespaceInAddressPrefixes() {
        addressTrie.insert("New York", 40.7128, -74.0060, "NY");
        addressTrie.insert("Newark", 40.7357, -74.1724, "NJ");

        assertEquals(Set.of("New York", "Newark"), addressTrie.getMatches("n e w"));
        assertTrue(addressTrie.containsPrefix("NEW Y"));
        assertFalse(addressTrie.containsPrefix("New Z"));
        assertEquals(2, addressTrie.size());
    }

    @Test
    void returnsAndUpdatesCoordinatesOnlyForInsertedAddresses() {
        addressTrie.insert("Paris, France", 48.8566, 2.3522, "France");

        assertArrayEquals(new double[]{48.8566, 2.3522},
                addressTrie.getCoords("paris, france"), 0.000001);
        assertNull(addressTrie.getCoords("Paris"));

        addressTrie.updateNode("PARIS, FRANCE", 48.9, 2.4, "FR");

        assertArrayEquals(new double[]{48.9, 2.4},
                addressTrie.getCoords("Paris, France"), 0.000001);
        assertEquals("FR", addressTrie.getNode("Paris, France").getLocale());
        assertNull(addressTrie.getNode("Unknown"));
    }

    @Test
    void deletingAnAddressPreservesOtherMatchesAndDoesNotDecrementForMissingWords() {
        addressTrie.insert("Main Street");
        addressTrie.insert("Main Square");

        addressTrie.delete("MAIN STREET");
        addressTrie.delete("Missing");
        addressTrie.delete("Main Street");

        assertEquals(Set.of("Main Square"), addressTrie.getMatches("Main"));
        assertEquals(1, addressTrie.size());
        assertNull(addressTrie.getCoords("Main Street"));
    }

    @Test
    void supportsBatchInsertAndDeleteAcrossListAndArrayOverloads() {
        addressTrie.insert(List.of("Alpha Road", "Beta Road"));
        addressTrie.insert(new String[]{"Gamma Road"});
        addressTrie.delete(List.of("Missing", "Alpha Road"));
        addressTrie.delete(new String[]{"Beta Road", "Gamma Road"});
        addressTrie.insert((List<String>) null);
        addressTrie.insert((String[]) null);
        addressTrie.delete((List<String>) null);
        addressTrie.delete((String[]) null);

        assertEquals(0, addressTrie.size());
        assertTrue(addressTrie.getMatches("Road").isEmpty());
    }

    @Test
    void ignoresBlankInsertionsAndKeepsDuplicateInsertionsAtOneEntry() {
        addressTrie.insert("   ");
        addressTrie.insert("Oak Avenue");
        addressTrie.insert("Oak Avenue");

        assertEquals(1, addressTrie.size());
        assertEquals(Set.of("Oak Avenue"), addressTrie.getMatches("Oak"));
    }

    @Test
    void handlesNullAndNonTerminalQueriesAndUpdates() {
        assertFalse(addressTrie.containsPrefix(null));
        assertTrue(addressTrie.getMatches(null).isEmpty());
        assertNull(addressTrie.getCoords(null));
        addressTrie.insert("Maple Street");
        assertNull(addressTrie.getCoords("Maple"));
        addressTrie.updateNode("Missing", 1, 2, "locale");
        addressTrie.delete((String) null);
        addressTrie.delete("  ");

        assertEquals(Set.of("Maple Street"), addressTrie.getMatches("Maple"));
    }
}
