package info.freelibrary.iiif.presentation.v3.services;

import info.freelibrary.iiif.presentation.v3.Service;

import java.util.Arrays;
import java.util.Optional;

/**
 * Looks up the service profiles that are enums, so they all find a profile from its label the same way.
 */
final class Profiles {

    /**
     * Prevents instantiation of this utility class.
     */
    private Profiles() {
        // This is intentionally left empty
    }

    /**
     * Gets the profile of the supplied enum type whose label matches the supplied label, ignoring case.
     *
     * @param <P> A type of profile
     * @param aType The profile's enum class
     * @param aLabel A profile label, which may be {@code null}
     * @return The matching profile, or an empty optional if no profile's label matches
     */
    static <P extends Enum<P> & Service.Profile> Optional<P> fromLabel(final Class<P> aType, final String aLabel) {
        return Arrays.stream(aType.getEnumConstants()).filter(profile -> profile.label().equalsIgnoreCase(aLabel))
                .findFirst();
    }
}
