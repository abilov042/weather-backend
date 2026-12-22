package az.weather;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class WeatherConditionTests {

	@ParameterizedTest
	@CsvSource({ "0,CLEAR", "1,MAINLY_CLEAR", "2,PARTLY_CLOUDY", "3,OVERCAST", "45,FOG", "48,FOG", "51,DRIZZLE",
			"53,DRIZZLE", "55,DRIZZLE", "56,FREEZING_DRIZZLE", "57,FREEZING_DRIZZLE", "61,RAIN", "63,RAIN", "65,RAIN",
			"66,FREEZING_RAIN", "67,FREEZING_RAIN", "71,SNOW", "73,SNOW", "75,SNOW", "77,SNOW", "80,RAIN_SHOWERS",
			"81,RAIN_SHOWERS", "82,RAIN_SHOWERS", "85,SNOW_SHOWERS", "86,SNOW_SHOWERS", "95,THUNDERSTORM",
			"96,THUNDERSTORM_HAIL", "99,THUNDERSTORM_HAIL", "42,UNKNOWN", "-1,UNKNOWN" })
	void mapsWmoCodes(int code, WeatherCondition expected) {
		assertThat(WeatherCondition.fromWmoCode(code)).isEqualTo(expected);
	}

}
