package com.roomies.api.util.custom;

import com.roomies.api.util.custom.interfaces.Trie;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class SearchTrie implements Trie {
    protected SearchTrieNode root;
    protected int size;

    public SearchTrie(){
        root = new SearchTrieNode();
        size = 0;
    }
    @Override
    public boolean containsPrefix(String prefix) {
        if(root == null) return false;
        SearchTrieNode node = root;
        for(Character ch: prefix.toCharArray()){
            if(node.getValues().containsKey(ch)) node = (SearchTrieNode) node.getValues().get(ch);
            else return false;
        }
        return true;
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public void insert(String wordToInsert) {
        if(wordToInsert == null || wordToInsert.trim().isEmpty()) return;
        SearchTrieNode node = root;
        for(Character ch:wordToInsert.toCharArray()){
            if(!node.getValues().containsKey(ch)){
                node.getValues().putIfAbsent(ch,new SearchTrieNode());
            }
            node = (SearchTrieNode) node.getValues().get(ch);
            node.getFinishedWords().add(wordToInsert);
        }
        if (!node.isEnd()) {
            size++;
        }
        node.setEnd(true);
    }

    @Override
    public void insert(List<String> prefixes) {
        if (prefixes != null) {
            prefixes.forEach(this::insert);
        }
    }

    @Override
    public void insert(String[] prefixes) {
        if (prefixes != null) {
            for (String prefix : prefixes) {
                insert(prefix);
            }
        }
    }

    @Override
    public void delete(String prefix) {
        if (prefix == null || prefix.trim().isEmpty()) return;
        SearchTrieNode node = root;
        List<SearchTrieNode> path = new ArrayList<>();
        for(Character ch:prefix.toCharArray()){
            if(!node.getValues().containsKey(ch)){
                return;
            }
            node = (SearchTrieNode) node.getValues().get(ch);
            path.add(node);
        }
        if (!node.isEnd()) {
            return;
        }
        node.setEnd(false);
        size--;
        path.forEach(pathNode -> pathNode.getFinishedWords().remove(prefix));
    }

    @Override
    public void delete(String[] prefixes) {
        if (prefixes != null) {
            for (String prefix : prefixes) {
                delete(prefix);
            }
        }
    }

    @Override
    public void delete(List<String> prefixes) {
        if (prefixes != null) {
            prefixes.forEach(this::delete);
        }
    }

    @Override
    public Set<String> getMatches(String prefix) {
        SearchTrieNode node = root;
        char[] prefixArr = prefix.toCharArray();
        for(Character character: prefixArr){
            if(!node.getValues().containsKey(character)) return Set.of();
            node = (SearchTrieNode) node.getValues().get(character);
        }
        return Set.copyOf(node.getFinishedWords());
    }
}
