package com.roomies.api.util.custom;

import com.roomies.api.util.custom.interfaces.CoordinateTrie;
import lombok.Data;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Data
public class AddressTrie implements CoordinateTrie {
    private AddressNode root;
    private int size;

    public AddressTrie() {
        root = new AddressNode();
    }

    @Override
    public void insert(String address, double lat, double lon, String locale) {
        if (address.trim().isEmpty()) {
            return;
        }

        AddressNode node = root;
        for (char character : address.toCharArray()) {
            if (Character.isWhitespace(character)) {
                continue;
            }
            node = childFor(node, character, true);
            node.getFinishedWords().add(address);
        }
        if (!node.isEnd()) {
            size++;
        }
        node.setEnd(true);
        node.setLatitude(lat);
        node.setLongitude(lon);
        node.setLocale(locale);
    }

    @Override
    public boolean containsPrefix(String prefix) {
        return findNode(prefix) != null;
    }

    @Override
    public int size() {
        return size;
    }

    @Override
    public void insert(String address) {
        insert(address, 0, 0, null);
    }

    @Override
    public void insert(List<String> addresses) {
        if (addresses == null) {
            return;
        }
        addresses.forEach(this::insert);
    }

    @Override
    public void insert(String[] addresses) {
        if (addresses == null) {
            return;
        }
        Arrays.stream(addresses).forEach(this::insert);
    }

    @Override
    public void delete(String address) {
        deleteAddress(address);
    }

    @Override
    public void delete(String[] addresses) {
        if (addresses != null) {
            Arrays.stream(addresses).forEach(this::deleteAddress);
        }
    }

    @Override
    public void delete(List<String> addresses) {
        if (addresses != null) {
            addresses.forEach(this::deleteAddress);
        }
    }

    @Override
    public Set<String> getMatches(String prefix) {
        AddressNode node = findNode(prefix);
        return node == null ? Set.of() : Set.copyOf(node.getFinishedWords());
    }

    @Override
    public double[] getCoords(String address) {
        AddressNode node = findNode(address);
        if (node == null || !node.isEnd()) {
            return null;
        }
        return new double[]{node.getLatitude(), node.getLongitude()};
    }

    @Override
    public AddressNode getNode(String address) {
        return findNode(address);
    }

    @Override
    public void updateNode(String address, double lat, double lon, String locale) {
        AddressNode node = findNode(address);
        if (node == null || !node.isEnd()) {
            return;
        }
        node.setLatitude(lat);
        node.setLongitude(lon);
        node.setLocale(locale);
    }

    private void deleteAddress(String address) {
        if (address == null || address.trim().isEmpty()) {
            return;
        }

        AddressNode node = root;
        java.util.ArrayList<AddressNode> path = new java.util.ArrayList<>();
        for (char character : address.toCharArray()) {
            if (Character.isWhitespace(character)) {
                continue;
            }
            node = childFor(node, character, false);
            if (node == null) {
                return;
            }
            path.add(node);
        }

        String storedAddress = node.getFinishedWords().stream()
                .filter(word -> normalize(word).equals(normalize(address)))
                .findFirst()
                .orElse(null);
        if (!node.isEnd() || storedAddress == null) {
            return;
        }
        node.setEnd(false);
        size--;
        path.forEach(pathNode -> pathNode.getFinishedWords().remove(storedAddress));
    }

    private AddressNode findNode(String address) {
        if (address == null) {
            return null;
        }
        AddressNode node = root;
        for (char character : address.toCharArray()) {
            if (Character.isWhitespace(character)) {
                continue;
            }
            node = childFor(node, character, false);
            if (node == null) {
                return null;
            }
        }
        return node;
    }

    private AddressNode childFor(AddressNode node, char character, boolean create) {
        Object child = node.getValues().get(character);
        if (child == null) {
            child = node.getValues().get(Character.toUpperCase(character));
        }
        if (child == null) {
            child = node.getValues().get(Character.toLowerCase(character));
        }
        if (child != null) {
            return (AddressNode) child;
        }
        if (!create) {
            return null;
        }
        AddressNode newChild = new AddressNode();
        node.getValues().put(character, newChild);
        return newChild;
    }

    private String normalize(String address) {
        return address.replaceAll("\\s", "").toLowerCase(java.util.Locale.ROOT);
    }
}
