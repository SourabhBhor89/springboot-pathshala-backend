package com.pathshala.util;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SkillDictionaryEngine {

    public static final String JAVA = "JAVA";
    public static final String SPRING_BOOT = "SPRING_BOOT";
    public static final String SPRING = "SPRING";
    public static final String MICROSERVICES = "MICROSERVICES";
    public static final String REST_API = "REST_API";
    public static final String MYSQL = "MYSQL";
    public static final String POSTGRESQL = "POSTGRESQL";
    public static final String DOCKER = "DOCKER";
    public static final String KAFKA = "KAFKA";
    public static final String HIBERNATE = "HIBERNATE";
    public static final String JPA = "JPA";
    public static final String AWS = "AWS";

    private static final Map<String, List<Pattern>> SKILL_PATTERNS = new LinkedHashMap<>();

    static {
        // SPRING_BOOT (Must be placed before SPRING to prevent substring collision)
        SKILL_PATTERNS.put(SPRING_BOOT, Arrays.asList(
                Pattern.compile("(?i)\\bspring\\s*boot\\b"),
                Pattern.compile("(?i)\\bspringboot\\b"),
                Pattern.compile("(?i)\\bspring-boot\\b")
        ));

        // SPRING
        SKILL_PATTERNS.put(SPRING, Collections.singletonList(
                Pattern.compile("(?i)\\bspring\\b")
        ));

        // JAVA
        SKILL_PATTERNS.put(JAVA, Collections.singletonList(
                Pattern.compile("(?i)\\bjava\\b")
        ));

        // MICROSERVICES
        SKILL_PATTERNS.put(MICROSERVICES, Arrays.asList(
                Pattern.compile("(?i)\\bmicroservices?\\b"),
                Pattern.compile("(?i)\\bmicro-services?\\b")
        ));

        // REST_API
        SKILL_PATTERNS.put(REST_API, Arrays.asList(
                Pattern.compile("(?i)\\brest\\s*apis?\\b"),
                Pattern.compile("(?i)\\brest-apis?\\b"),
                Pattern.compile("(?i)\\brestapi\\b"),
                Pattern.compile("(?i)\\brestful\\s*apis?\\b"),
                Pattern.compile("(?i)\\brestful-apis?\\b"),
                Pattern.compile("(?i)\\brestful\\b")
        ));

        // MYSQL
        SKILL_PATTERNS.put(MYSQL, Arrays.asList(
                Pattern.compile("(?i)\\bmysql\\b"),
                Pattern.compile("(?i)\\bmy-sql\\b")
        ));

        // POSTGRESQL
        SKILL_PATTERNS.put(POSTGRESQL, Arrays.asList(
                Pattern.compile("(?i)\\bpostgresql\\b"),
                Pattern.compile("(?i)\\bpostgres\\b"),
                Pattern.compile("(?i)\\bpostgre-sql\\b")
        ));

        // DOCKER
        SKILL_PATTERNS.put(DOCKER, Collections.singletonList(
                Pattern.compile("(?i)\\bdocker\\b")
        ));

        // KAFKA
        SKILL_PATTERNS.put(KAFKA, Collections.singletonList(
                Pattern.compile("(?i)\\bkafka\\b")
        ));

        // HIBERNATE
        SKILL_PATTERNS.put(HIBERNATE, Collections.singletonList(
                Pattern.compile("(?i)\\bhibernate\\b")
        ));

        // JPA
        SKILL_PATTERNS.put(JPA, Collections.singletonList(
                Pattern.compile("(?i)\\bjpa\\b")
        ));

        // AWS
        SKILL_PATTERNS.put(AWS, Arrays.asList(
                Pattern.compile("(?i)\\baws\\b"),
                Pattern.compile("(?i)\\bamazon\\s+web\\s+services\\b")
        ));
    }

    /**
     * Extracts a list of normalized skills present in the raw text.
     */
    public Set<String> extractSkills(String text) {
        if (text == null || text.trim().isEmpty()) {
            return Collections.emptySet();
        }

        Set<String> matchedSkills = new LinkedHashSet<>();
        String workingText = text;

        for (Map.Entry<String, List<Pattern>> entry : SKILL_PATTERNS.entrySet()) {
            String skill = entry.getKey();
            boolean found = false;
            for (Pattern pattern : entry.getValue()) {
                Matcher matcher = pattern.matcher(workingText);
                if (matcher.find()) {
                    found = true;
                    workingText = matcher.replaceAll(" ");
                }
            }
            if (found) {
                matchedSkills.add(skill);
            }
        }

        return matchedSkills;
    }

    /**
     * Normalizes a raw skill string if it matches a known synonym.
     */
    public Optional<String> normalize(String rawSkill) {
        if (rawSkill == null || rawSkill.trim().isEmpty()) {
            return Optional.empty();
        }
        String trimmed = rawSkill.trim();
        for (Map.Entry<String, List<Pattern>> entry : SKILL_PATTERNS.entrySet()) {
            for (Pattern pattern : entry.getValue()) {
                if (pattern.matcher(trimmed).matches()) {
                    return Optional.of(entry.getKey());
                }
            }
        }
        return Optional.empty();
    }
}
