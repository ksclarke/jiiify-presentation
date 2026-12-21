package info.freelibrary.iiif.presentation.v3.utils.json;

import java.util.List;

import info.freelibrary.iiif.presentation.v3.properties.Label;
import info.freelibrary.iiif.presentation.v3.properties.MediaType;

/**
 * The JSON fields shared by homepage, see also and rendering link properties.
 *
 * @param id The link property ID
 * @param type The link property type
 * @param label The link property label
 * @param format The link property format
 * @param profile The link property profile
 * @param languages The link property languages
 */
record LinkFields(String id, String type, Label label, MediaType format, String profile, List<String> languages) {
}
