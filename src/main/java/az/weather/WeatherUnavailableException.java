package az.weather;

class WeatherUnavailableException extends RuntimeException {

	WeatherUnavailableException(String message) {
		super(message);
	}

	WeatherUnavailableException(String message, Throwable cause) {
		super(message, cause);
	}

}
