package az.weather;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

/**
 * Picks the best place for a typed name. Open-Meteo's first result is often wrong for Azerbaijani cities ("Qax" gives
 * a city in Nigeria), while its order is the better guide for foreign ones ("Baku", "Moskva").
 */
@Component
class CityFinder {

	private final OpenMeteoClient client;

	CityFinder(OpenMeteoClient client) {
		this.client = client;
	}

	Optional<Place> find(String name) {
		List<Place> typed = this.client.findPlaces(name);
		Optional<Place> match = largestNamesake(name, typed.stream().filter(CityFinder::isInAzerbaijan));
		if (match.isPresent()) {
			return match;
		}
		if (!typed.isEmpty() && !CityNames.hasAzerbaijaniLetters(name)) {
			return Optional.of(typed.getFirst());
		}

		String fallbackName = CityNames.fallbackSpelling(name);
		List<Place> fallback = fallbackName.equals(CityNames.lowerCase(name)) ? List.of()
				: this.client.findPlaces(fallbackName);
		return largestNamesake(name, fallback.stream().filter(CityFinder::isInAzerbaijan))
			.or(() -> largestNamesake(name, Stream.concat(typed.stream(), fallback.stream())))
			.or(() -> Stream.concat(typed.stream(), fallback.stream()).findFirst());
	}

	private static Optional<Place> largestNamesake(String name, Stream<Place> places) {
		String key = CityNames.comparisonKey(name);
		return places.filter(place -> !key.isEmpty() && CityNames.comparisonKey(place.name()).equals(key))
			.max(Comparator.comparingLong(Place::population));
	}

	private static boolean isInAzerbaijan(Place place) {
		return "AZ".equals(place.countryCode());
	}

}
