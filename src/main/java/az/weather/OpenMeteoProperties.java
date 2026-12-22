package az.weather;

import java.net.URI;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.Assert;

@ConfigurationProperties("weather.open-meteo")
record OpenMeteoProperties(URI geocodingUrl, URI forecastUrl, Duration timeout) {

	OpenMeteoProperties {
		Assert.notNull(geocodingUrl, "weather.open-meteo.geocoding-url must be set");
		Assert.notNull(forecastUrl, "weather.open-meteo.forecast-url must be set");
		Assert.isTrue(timeout != null && timeout.isPositive(), "weather.open-meteo.timeout must be positive");
	}

}
