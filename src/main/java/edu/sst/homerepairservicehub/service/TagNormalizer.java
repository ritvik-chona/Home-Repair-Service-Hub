package edu.sst.homerepairservicehub.service;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Tags are stored trimmed and lower-case so "Plumbing " and "plumbing" are one tag. */
final class TagNormalizer {

    private TagNormalizer() {
    }

    static Set<String> normalize(Collection<String> tags) {
        Set<String> result = new LinkedHashSet<>();
        if (tags != null) {
            for (String tag : tags) {
                result.add(tag.trim().toLowerCase(Locale.ROOT));
            }
        }
        return result;
    }

    static List<String> sorted(Collection<String> tags) {
        return tags.stream().sorted().toList();
    }
}
