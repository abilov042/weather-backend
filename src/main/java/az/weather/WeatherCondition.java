package az.weather;

enum WeatherCondition {

	CLEAR, MAINLY_CLEAR, PARTLY_CLOUDY, OVERCAST, FOG, DRIZZLE, FREEZING_DRIZZLE, RAIN, FREEZING_RAIN, SNOW,
	RAIN_SHOWERS, SNOW_SHOWERS, THUNDERSTORM, THUNDERSTORM_HAIL, UNKNOWN;

	static WeatherCondition fromWmoCode(int code) {
		return switch (code) {
			case 0 -> CLEAR;
			case 1 -> MAINLY_CLEAR;
			case 2 -> PARTLY_CLOUDY;
			case 3 -> OVERCAST;
			case 45, 48 -> FOG;
			case 51, 53, 55 -> DRIZZLE;
			case 56, 57 -> FREEZING_DRIZZLE;
			case 61, 63, 65 -> RAIN;
			case 66, 67 -> FREEZING_RAIN;
			case 71, 73, 75, 77 -> SNOW;
			case 80, 81, 82 -> RAIN_SHOWERS;
			case 85, 86 -> SNOW_SHOWERS;
			case 95 -> THUNDERSTORM;
			case 96, 99 -> THUNDERSTORM_HAIL;
			default -> UNKNOWN;
		};
	}

}
