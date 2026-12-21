package com.roomies.api.util;

import jakarta.servlet.http.HttpServletRequest;
import org.bson.Document;
import org.bson.types.ObjectId;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public class Utils {
    public static String getRealIp(HttpServletRequest request) {
        return request.getRemoteAddr();
    }

    public static boolean emailCheck(String email){
        String regex = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$";
        return email.matches(regex);
    }

    public static boolean passwordChecker(String password){
        String regex = "^(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#$%^&*])[a-zA-Z0-9!@#$%^&*]{8,}$";
        return password.trim().length() >= 8 && password.matches(regex);
    }

    public static boolean idChecker(String id){return id != null && id.trim().length() > 0 && ObjectId.isValid(id);}

    public static Object toMongoId(String id) {
        return ObjectId.isValid(id) ? new ObjectId(id) : id;
    }

    public static String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    public static Document roommateSearchProjection() {
        return new Document("_id", 1)
                .append("firstName", 1)
                .append("lastName", 1)
                .append("profilePicture", 1)
                .append("biography", 1)
                .append("availabilityDate", 1)
                .append("demographics.race", 1)
                .append("demographics.gender", 1)
                .append("demographics.occupation", 1)
                .append("location.country", 1)
                .append("location.administrativeArea", 1);
    }
}
