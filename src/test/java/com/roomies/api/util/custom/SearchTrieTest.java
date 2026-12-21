package com.roomies.api.util.custom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchTrieTest {

    private SearchTrie searchTrie;

    @BeforeEach
    void setUp() {
        searchTrie = new SearchTrie();
        searchTrie.insert(List.of("Attend", "At", "Attention", "Attitude", "Bull"));
    }

    @Test
    void returnsAllWordsMatchingAnInsertedPrefix() {
        assertEquals(Set.of("Attend", "Attention", "Attitude"), searchTrie.getMatches("Att"));
        assertTrue(searchTrie.containsPrefix("Attention"));
        assertFalse(searchTrie.containsPrefix("Absent"));
    }

    @Test
    void deletingAnInsertedWordRemovesOnlyThatMatchAndUpdatesSizeOnce() {
        searchTrie.delete("Attend");
        searchTrie.delete("Attend");

        assertEquals(Set.of("Attention", "Attitude"), searchTrie.getMatches("Att"));
        assertEquals(4, searchTrie.size());
    }

    @Test
    void supportsBatchInsertAndDeleteWithoutStoppingAtMissingWords() {
        searchTrie.insert(new String[]{"Cat", "Car"});
        searchTrie.delete(List.of("Missing", "Cat"));

        assertEquals(Set.of("Car"), searchTrie.getMatches("Ca"));
        assertEquals(6, searchTrie.size());
    }

    @Test
    void ignoresNullOrBlankWordsAndHandlesNullBatches() {
        searchTrie.insert((String) null);
        searchTrie.insert(" ");
        searchTrie.insert((List<String>) null);
        searchTrie.insert((String[]) null);
        searchTrie.delete((String) null);
        searchTrie.delete((List<String>) null);
        searchTrie.delete((String[]) null);

        assertEquals(5, searchTrie.size());
        assertFalse(searchTrie.containsPrefix("Absent"));
        assertTrue(searchTrie.getMatches("Absent").isEmpty());
        searchTrie.delete("Att");
        assertEquals(5, searchTrie.size());
        searchTrie.delete(new String[]{"Attend", "Bull"});
        assertEquals(3, searchTrie.size());
    }
}
