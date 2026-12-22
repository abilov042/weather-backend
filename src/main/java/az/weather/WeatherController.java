package az.weather;

import java.util.regex.Pattern;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Implements contracts/weather-api.yaml from weather-spec. */
@RestController
class WeatherController {

	/** Unlike strip(), also covers no-break spaces. */
	private static final Pattern SURROUNDING_SPACE = Pattern.compile("^[\\s\\p{Z}]+|[\\s\\p{Z}]+$");

	private static final int MAX_CITY_LENGTH = 100;

	private final CityFinder cityFinder;

	private final OpenMeteoClient client;

	WeatherController(CityFinder cityFinder, OpenMeteoClient client) {
		this.cityFinder = cityFinder;
		this.client = client;
	}

	@GetMapping("/api/v1/weather/current")
	CurrentWeather currentWeather(@RequestParam(defaultValue = "") String city) {
		String name = SURROUNDING_SPACE.matcher(city).replaceAll("");
		if (name.isEmpty() || name.codePointCount(0, name.length()) > MAX_CITY_LENGTH) {
			throw new InvalidCityException();
		}
		Place place = this.cityFinder.find(name).orElseThrow(CityNotFoundException::new);
		OpenMeteoClient.Conditions conditions = this.client.currentConditions(place);
		return new CurrentWeather(place.name(), place.country(), conditions.temperatureC(), conditions.condition());
	}

	record CurrentWeather(String city, String country, double temperatureC, WeatherCondition condition) {
	}

}
