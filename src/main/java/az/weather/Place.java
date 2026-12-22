package az.weather;

/** A populated place. The country is null when the weather source gives none. */
record Place(String name, String country, String countryCode, double latitude, double longitude, long population) {
}
