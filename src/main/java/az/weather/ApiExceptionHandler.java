package az.weather;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ApiExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

	@ExceptionHandler(InvalidCityException.class)
	ProblemDetail invalidCity() {
		return problem(HttpStatus.BAD_REQUEST, "INVALID_CITY", "City name must be 1 to 100 characters long");
	}

	@ExceptionHandler(CityNotFoundException.class)
	ProblemDetail cityNotFound() {
		return problem(HttpStatus.NOT_FOUND, "CITY_NOT_FOUND", "No city matches the given name");
	}

	@ExceptionHandler(WeatherUnavailableException.class)
	ProblemDetail weatherUnavailable(WeatherUnavailableException ex) {
		log.warn("Weather source is unavailable", ex);
		return problem(HttpStatus.SERVICE_UNAVAILABLE, "WEATHER_UNAVAILABLE", "The weather source is unavailable");
	}

	private static ProblemDetail problem(HttpStatus status, String code, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setProperty("code", code);
		return problem;
	}

}
