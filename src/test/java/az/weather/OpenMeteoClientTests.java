package az.weather;

import java.time.Duration;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.junit.jupiter.api.Assertions.assertTimeout;

class OpenMeteoClientTests {

	private static final Place BAKU = new Place("Bakı", "Azərbaycan", "AZ", 40.37767, 49.89201, 2351300);

	@RegisterExtension
	static final WireMockExtension server = WireMockExtension.newInstance().build();

	private OpenMeteoClient client;

	@BeforeEach
	void setUp() {
		this.client = OpenMeteoStub.client(server);
	}

	@Test
	void returnsOnlyPopulatedPlaces() {
		OpenMeteoStub.recordedPlaces(server);
		assertThat(this.client.findPlaces("Lənkəran")).isEmpty();
		assertThat(this.client.findPlaces("Baku").getFirst()).isEqualTo(BAKU);
	}

	@Test
	void unknownNameHasNoPlaces() {
		OpenMeteoStub.recordedPlaces(server);
		assertThat(this.client.findPlaces("Xyzqq")).isEmpty();
	}

	@Test
	void encodesTheNameAsUtf8() {
		OpenMeteoStub.places(server, "Gəncə", okJson("{}"));
		this.client.findPlaces("Gəncə");
		server.verify(getRequestedFor(urlEqualTo("/v1/search?name=G%C9%99nc%C9%99&count=10&language=az")));
	}

	@Test
	void nameCannotChangeTheQuery() {
		OpenMeteoStub.places(server, "a&count=1+{b}%", okJson("{}"));
		assertThat(this.client.findPlaces("a&count=1+{b}%")).isEmpty();
	}

	@Test
	void missingCountryAndPopulationAreAllowed() {
		OpenMeteoStub.places(server, "X",
				okJson("{\"results\":[{\"id\":1,\"name\":\"X\",\"latitude\":1,\"longitude\":2,\"feature_code\":\"PPL\"}]}"));
		assertThat(this.client.findPlaces("X")).containsExactly(new Place("X", null, null, 1, 2, 0));
	}

	@Test
	void readsCurrentConditions() {
		OpenMeteoStub.forecast(server, okJson("{\"current\":{\"temperature_2m\":-0.4,\"weather_code\":3}}"));
		assertThat(this.client.currentConditions(BAKU))
			.isEqualTo(new OpenMeteoClient.Conditions(-0.4, WeatherCondition.OVERCAST));
		server.verify(getRequestedFor(urlPathEqualTo("/v1/forecast")).withQueryParam("latitude", equalTo("40.37767"))
			.withQueryParam("longitude", equalTo("49.89201")));
	}

	static Stream<Named<ResponseDefinitionBuilder>> failures() {
		return Stream.of(Named.of("429", aResponse().withStatus(429)), Named.of("500", aResponse().withStatus(500)),
				Named.of("400", aResponse().withStatus(400).withBody("{\"error\":true}")),
				Named.of("connection reset", aResponse().withFault(Fault.CONNECTION_RESET_BY_PEER)),
				Named.of("not JSON", okJson("<html>")), Named.of("wrong content type", aResponse().withBody("hello")),
				Named.of("empty body", okJson("")),
				Named.of("redirect", okJson("{}").withStatus(302)),
				Named.of("malformed content type", aResponse().withHeader("Content-Type", ";;;").withBody("{}")),
				Named.of("error with status 200", okJson("{\"error\":true}")));
	}

	@ParameterizedTest
	@MethodSource("failures")
	void failuresMeanUnavailable(ResponseDefinitionBuilder response) {
		OpenMeteoStub.places(server, "Bakı", response);
		OpenMeteoStub.forecast(server, response);
		assertThatExceptionOfType(WeatherUnavailableException.class).isThrownBy(() -> this.client.findPlaces("Bakı"));
		assertThatExceptionOfType(WeatherUnavailableException.class)
			.isThrownBy(() -> this.client.currentConditions(BAKU));
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"current\":{\"weather_code\":3}}", "{\"current\":{\"temperature_2m\":1.0}}",
			"{\"current\":{\"temperature_2m\":null,\"weather_code\":3}}",
			"{\"current\":{\"temperature_2m\":\"warm\",\"weather_code\":3}}" })
	void incompleteForecastMeansUnavailable(String body) {
		OpenMeteoStub.forecast(server, okJson(body));
		assertThatExceptionOfType(WeatherUnavailableException.class)
			.isThrownBy(() -> this.client.currentConditions(BAKU));
	}

	@Test
	void emptyResultEntryIsIgnored() {
		OpenMeteoStub.places(server, "X", okJson("{\"results\":[null]}"));
		assertThat(this.client.findPlaces("X")).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "\"name\":\"X\"", "\"name\":\"\",\"latitude\":1,\"longitude\":2" })
	void incompletePlaceMeansUnavailable(String fields) {
		OpenMeteoStub.places(server, "X",
				okJson("{\"results\":[{\"id\":1,\"feature_code\":\"PPL\"," + fields + "}]}"));
		assertThatExceptionOfType(WeatherUnavailableException.class).isThrownBy(() -> this.client.findPlaces("X"));
	}

	@Test
	void slowResponseIsCutOff() {
		assertCutOff(okJson("{}").withFixedDelay(5000));
	}

	@Test
	void slowlyDrippingBodyIsCutOff() {
		assertCutOff(okJson("{}" + " ".repeat(200)).withChunkedDribbleDelay(50, 5000));
	}

	private void assertCutOff(ResponseDefinitionBuilder response) {
		OpenMeteoStub.places(server, "Bakı", response);
		assertTimeout(OpenMeteoStub.TIMEOUT.plus(Duration.ofSeconds(1)),
				() -> assertThatExceptionOfType(WeatherUnavailableException.class)
					.isThrownBy(() -> this.client.findPlaces("Bakı")));
	}

}
