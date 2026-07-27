package com.pathshala.util;

import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class JdParsingEngine {

    private final SkillDictionaryEngine skillDictionaryEngine;

    public JdParsingEngine(SkillDictionaryEngine skillDictionaryEngine) {
        this.skillDictionaryEngine = skillDictionaryEngine;
    }

    /**
     * Extracts required experience (in years) from JD text.
     * If no pattern matches, returns 0 by default.
     */
    public int extractRequiredExperience(String jdText) {
        if (jdText == null || jdText.trim().isEmpty()) {
            return 0;
        }

        Pattern pattern = Pattern.compile("(?i)(?:(\\d+)\\s*(?:-|to)\\s*(\\d+)?\\s*(?:years?|yrs?)|(?:minimum|at least|required)\\s*of?\\s*(\\d+)\\s*(?:years?|yrs?)|(\\d+)\\+?\\s*(?:years?|yrs?))");
        Matcher matcher = pattern.matcher(jdText);

        int maxExperience = 0;
        while (matcher.find()) {
            for (int i = 1; i <= matcher.groupCount(); i++) {
                String group = matcher.group(i);
                if (group != null) {
                    try {
                        int val = Integer.parseInt(group);
                        if (val > maxExperience && val < 25) { // safety limit
                            maxExperience = val;
                        }
                    } catch (NumberFormatException ignored) {}
                }
            }
        }

        return maxExperience;
    }

    /**
     * Extracts keywords from JD text, including matched skills and common technical terms.
     */
    public Set<String> extractKeywords(String jdText) {
        if (jdText == null || jdText.trim().isEmpty()) {
            return Collections.emptySet();
        }

        Set<String> keywords = new LinkedHashSet<>();
        
        // 1. Extract and add skills
        Set<String> skills = skillDictionaryEngine.extractSkills(jdText);
        keywords.addAll(skills);

        // 2. Scan for predefined common keywords
        List<String> candidateKeywords = Arrays.asList(
                "agile", "scrum", "git", "ci/cd", "cicd", "cloud", "rest", "api", "database",
                "sql", "nosql", "architecture", "microservice", "testing", "junit", "maven"
        );

        String lowercaseJd = jdText.toLowerCase();
        for (String candidate : candidateKeywords) {
            Pattern p = Pattern.compile("\\b" + Pattern.quote(candidate) + "\\b");
            if (p.matcher(lowercaseJd).find()) {
                keywords.add(candidate.toUpperCase().replace("/", "_").replace("-", "_"));
            }
        }

        return keywords;
    }
}
