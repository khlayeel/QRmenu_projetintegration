package com.example.qrmenu.util;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Petites fonctions utilitaires : textes multilingues, slug, date au format ISO avec fuseau. */
public final class Texts {
    private Texts() {}

    private static final DateTimeFormatter ISO_UTC = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSSxxx");

    /** Garde seulement fr/en/ar non vides (espaces retirés). Renvoie null s'il ne reste rien. */
    public static Map<String, String> clean(Map<String, String> value) {
        if (value == null) return null;
        Map<String, String> out = new LinkedHashMap<>();
        for (String lang : new String[]{"fr", "en", "ar"}) {
            String s = value.get(lang);
            if (s != null && !s.isBlank()) out.put(lang, s.strip());
        }
        return out.isEmpty() ? null : out;
    }

    /** Un seul texte lisible : français, sinon anglais, sinon arabe. */
    public static String label(Map<String, String> name) {
        if (name == null) return "";
        for (String lang : new String[]{"fr", "en", "ar"}) {
            String s = name.get(lang);
            if (s != null && !s.isEmpty()) return s;
        }
        return "";
    }

    /** "Café Les Jasmins" -> "cafe-les-jasmins" ; un nom sans lettres latines donne "cafe". */
    public static String slugify(String name) {
        String ascii = Normalizer.normalize(name, Normalizer.Form.NFKD).replaceAll("[^\\x00-\\x7F]", "");
        String slug = Pattern.compile("[^a-z0-9]+").matcher(ascii.toLowerCase()).replaceAll("-").replaceAll("^-+|-+$", "");
        if (slug.length() > 60) slug = slug.substring(0, 60);
        return slug.length() >= 2 ? slug : "cafe";
    }

    /** Date UTC explicite (+00:00) : le téléphone la convertit en heure locale. */
    public static String iso(LocalDateTime utc) {
        return utc.atOffset(ZoneOffset.UTC).format(ISO_UTC);
    }
}
