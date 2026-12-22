package az.weather;

import java.nio.charset.StandardCharsets;

import com.atlassian.oai.validator.OpenApiInteractionValidator;
import com.atlassian.oai.validator.model.Request;
import com.atlassian.oai.validator.model.SimpleResponse;
import com.atlassian.oai.validator.report.LevelResolverFactory;
import com.atlassian.oai.validator.report.ValidationReport;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static org.assertj.core.api.Assertions.assertThat;

/** Checks the endpoint end to end, and every response against the contract. */
@SpringBootTest
@AutoConfigureMockMvc
class WeatherApiTests {

	private static final String PATH = "/api/v1/weather/current";

	// Without this level resolver the validator rejects every schema that uses allOf.
	private static final OpenApiInteractionValidator contract = OpenApiInteractionValidator
		.createForSpecificationUrl("/weather-api.yaml")
		.withLevelResolver(LevelResolverFactory.withAdditionalPropertiesIgnored())
		.build();

	@RegisterExtension
	static final WireMockExtension server = WireMockExtension.newInstance().build();

	@Autowired
	private MockMvcTester mvc;

	@DynamicPropertySource
	static void openMeteo(DynamicPropertyRegistry registry) {
		registry.add("weather.open-meteo.geocoding-url", server::baseUrl);
		registry.add("weather.open-meteo.forecast-url", server::baseUrl);
	}

	@BeforeEach
	void setUp() {
		OpenMeteoStub.recordedPlaces(server);
		OpenMeteoStub.forecast(server, okJson("{\"current\":{\"temperature_2m\":-0.4,\"weather_code\":3}}"));
	}

	@Test
	void returnsCurrentWeather() throws Exception {
		assertResponse(get("  Yevlax "), 200, """
				{"city":"Yevlax","country":"Azərbaycan","temperatureC":-0.4,"condition":"OVERCAST"}""");
	}

	@Test
	void countryIsNullWhenUnknown() throws Exception {
		OpenMeteoStub.places(server, "X",
				okJson("{\"results\":[{\"id\":1,\"name\":\"X\",\"latitude\":1,\"longitude\":2,\"feature_code\":\"PPL\"}]}"));
		assertResponse(get("X"), 200, """
				{"city":"X","country":null,"temperatureC":-0.4,"condition":"OVERCAST"}""");
	}

	@Test
	void missingCityIsInvalid() throws Exception {
		assertInvalid(this.mvc.get().uri(PATH).exchange());
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "   ", "\u00A0", "\u3000" })
	void blankCityIsInvalid(String city) throws Exception {
		assertInvalid(get(city));
	}

	@Test
	void cityOver100CharactersIsInvalid() throws Exception {
		assertInvalid(get("ə".repeat(101)));
	}

	@Test
	void cityOf100CharactersIsLookedUp() throws Exception {
		String name = "\uD83C\uDF27".repeat(100); // one character each, but two Java chars
		OpenMeteoStub.places(server, name, okJson("{}"));
		assertResponse(get(" " + name + " "), 404, "{\"code\":\"CITY_NOT_FOUND\"}");
	}

	@Test
	void unknownCityIsNotFound() throws Exception {
		assertResponse(get("Xyzqq"), 404, "{\"code\":\"CITY_NOT_FOUND\"}");
	}

	@Test
	void failingSourceIsUnavailable() throws Exception {
		OpenMeteoStub.forecast(server, serverError());
		assertResponse(get("Baku"), 503, "{\"code\":\"WEATHER_UNAVAILABLE\"}");
	}

	@Test
	void contractCheckNoticesARenamedField() {
		assertThat(validate(200, "application/json", """
				{"town":"Bakı","country":null,"temperatureC":1.5,"condition":"CLEAR"}""").hasErrors()).isTrue();
	}

	@Test
	void contractCheckNoticesAWrongErrorCode() {
		assertThat(validate(404, "application/problem+json", """
				{"title":"Not Found","status":404,"code":"INVALID_CITY"}""").hasErrors()).isTrue();
	}

	private MvcTestResult get(String city) {
		return this.mvc.get().uri(PATH + "?city={city}", city).exchange();
	}

	private void assertInvalid(MvcTestResult result) throws Exception {
		assertResponse(result, 400, "{\"code\":\"INVALID_CITY\"}");
		server.verify(0, anyRequestedFor(anyUrl()));
	}

	private void assertResponse(MvcTestResult result, int status, String expectedJson) throws Exception {
		assertThat(result).hasStatus(status).bodyJson().isLenientlyEqualTo(expectedJson);
		String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
		assertThat(validate(status, result.getResponse().getContentType(), body).getMessages()).isEmpty();
	}

	private static ValidationReport validate(int status, String contentType, String body) {
		return contract.validateResponse(PATH, Request.Method.GET,
				SimpleResponse.Builder.status(status).withContentType(contentType).withBody(body).build());
	}

}
