package az.weather;

import java.net.URI;
import java.net.http.HttpClient;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

/** Every failure or unusable answer from Open-Meteo surfaces as {@link WeatherUnavailableException}. */
@Component
class OpenMeteoClient {

	/** Names that Open-Meteo gets wrong in Azerbaijani, by place id. It labels Yevlax "Gəncə". */
	private static final Map<Long, String> NAME_CORRECTIONS = Map.of(584649L, "Yevlax");

	private final RestClient geocoding;

	private final RestClient forecast;

	OpenMeteoClient(OpenMeteoProperties properties) {
		HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.timeout()).build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(properties.timeout());
		RestClient.Builder builder = RestClient.builder().requestFactory(requestFactory);
		this.geocoding = builder.clone().baseUrl(properties.geocodingUrl()).build();
		this.forecast = builder.clone().baseUrl(properties.forecastUrl()).build();
	}

	/** Populated places for the name, in Open-Meteo's order of relevance. */
	List<Place> findPlaces(String name) {
		GeocodingResponse response = get(this.geocoding, GeocodingResponse.class,
				uri -> uri.path("/v1/search")
					.queryParam("name", "{name}")
					.queryParam("count", 10)
					.queryParam("language", "az")
					.build(name));
		if (Boolean.TRUE.equals(response.error())) {
			throw new WeatherUnavailableException("Geocoding response reports an error");
		}
		if (response.results() == null) {
			return List.of();
		}
		return response.results().stream().filter(Objects::nonNull).filter(GeocodingResult::isPopulatedPlace).map(GeocodingResult::toPlace).toList();
	}

	Conditions currentConditions(Place place) {
		ForecastResponse response = get(this.forecast, ForecastResponse.class,
				uri -> uri.path("/v1/forecast")
					.queryParam("latitude", place.latitude())
					.queryParam("longitude", place.longitude())
					.queryParam("current", "temperature_2m,weather_code")
					.build());
		Current current = response.current();
		if (current == null || current.temperature() == null || current.weatherCode() == null) {
			throw new WeatherUnavailableException("Forecast response has no current weather");
		}
		return new Conditions(current.temperature(), WeatherCondition.fromWmoCode(current.weatherCode()));
	}

	private static <T> T get(RestClient client, Class<T> type, Function<UriBuilder, URI> uri) {
		T body;
		try {
			body = client.get().uri(uri).retrieve().onStatus(status -> !status.is2xxSuccessful(), (request, response) -> {
				throw new WeatherUnavailableException("Open-Meteo answered with status " + response.getStatusCode());
			}).body(type);
		}
		catch (WeatherUnavailableException ex) {
			throw ex;
		}
		// Not only RestClientException: a malformed Content-Type header, for one, throws something else.
		catch (RuntimeException ex) {
			throw new WeatherUnavailableException("Open-Meteo request failed", ex);
		}
		if (body == null) {
			throw new WeatherUnavailableException("Open-Meteo returned an empty response");
		}
		return body;
	}

	record Conditions(double temperatureC, WeatherCondition condition) {
	}

	private record GeocodingResponse(List<GeocodingResult> results, Boolean error) {
	}

	private record GeocodingResult(Long id, String name, Double latitude, Double longitude, String country,
			Long population, @JsonProperty("feature_code") String featureCode,
			@JsonProperty("country_code") String countryCode) {

		boolean isPopulatedPlace() {
			return this.featureCode != null && this.featureCode.startsWith("PPL");
		}

		Place toPlace() {
			if (this.id == null || this.name == null || this.name.isBlank() || this.latitude == null || this.longitude == null) {
				throw new WeatherUnavailableException("Geocoding result is incomplete");
			}
			return new Place(NAME_CORRECTIONS.getOrDefault(this.id, this.name), this.country, this.countryCode,
					this.latitude, this.longitude, (this.population != null) ? this.population : 0);
		}

	}

	private record ForecastResponse(Current current) {
	}

	private record Current(@JsonProperty("temperature_2m") Double temperature,
			@JsonProperty("weather_code") Integer weatherCode) {
	}

}
