package me.bottdev.kern.dependency.versioned;

import lombok.NonNull;
import me.bottdev.kern.dependency.DependOrder;
import me.bottdev.kern.dependency.DependencyLink;
import me.bottdev.kern.dependency.DependencyRequest;
import org.semver4j.range.RangeListFactory;

import java.util.regex.Pattern;

/// Implementation of [DependencyRequest] used to define a versioned dependency of [VersionedDependencyAware] class.
///
/// @param key key that identifies the dependency object
/// @param link indicates how strongly the dependencies are linked to one another
/// @param order position of object regarding the dependency
/// @param versionRange the required version range of the dependency
///
/// @param <K> type of the key that identifies the dependency object in the graph
public record VersionedDependencyRequest<K>(
        @NonNull K key,
        @NonNull DependencyLink link,
        @NonNull DependOrder order,
        @NonNull String versionRange
) implements DependencyRequest<K> {

    /// Version with optional minor and patch parts, for example `1`, `1.x` or `1.2.3-beta+5`.
    private static final String VERSION = "v?\\d+(\\.(\\d+|[xX*+])){0,2}(-[\\w.-]+)?(\\+[\\w.-]+)?";
    private static final String COMPARATOR = "([<>]=?|=|\\^|~>?)?\\s*" + VERSION;

    /// One alternative of a range. semver4j skips the parts it does not understand, so `1.0.0 foo` would mean `1.0.0`.
    private static final Pattern ALTERNATIVE = Pattern.compile(String.join("|",
            "\\*?",
            "latest(\\.integration)?",
            COMPARATOR + "(\\s+" + COMPARATOR + ")*",
            VERSION + "\\s+-\\s+" + VERSION,
            "[\\[\\]]" + VERSION + "," + VERSION + "[\\[\\]]",
            "[\\[\\]]" + VERSION + ",\\)",
            "\\(," + VERSION + "[\\[\\]]"
    ));

    /// @throws IllegalArgumentException if version range is not valid
    public VersionedDependencyRequest {
        for (String alternative : versionRange.split("\\|\\|", -1)) {
            if (!isValid(alternative.strip())) throw new IllegalArgumentException("Invalid version range: " + versionRange);
        }
    }

    private static boolean isValid(String alternative) {
        return ALTERNATIVE.matcher(alternative).matches() && !RangeListFactory.create(alternative).get().isEmpty();
    }

}
