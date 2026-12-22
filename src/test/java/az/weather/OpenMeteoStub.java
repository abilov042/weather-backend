package az.weather;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.time.Duration;

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

/** Stubs both Open-Meteo APIs on one WireMock server. */
final class OpenMeteoStub {

	static final Duration TIMEOUT = Duration.ofSeconds(1);

	private OpenMeteoStub() {
	}

	static OpenMeteoClient client(WireMockExtension server) {
		URI url = URI.create(server.baseUrl());
		return new OpenMeteoClient(new OpenMeteoProperties(url, url, TIMEOUT));
	}

	/** Real answers recorded from Open-Meteo on 2026-12-23. Names that were not recorded get a 404. */
	static void recordedPlaces(WireMockExtension server) {
		try (InputStream recordings = OpenMeteoStub.class.getResourceAsStream("/geocoding-recordings.json")) {
			JsonNode responses = JsonMapper.shared().readTree(recordings);
			responses.properties().forEach(entry -> places(server, entry.getKey(), okJson(entry.getValue().toString())));
		}
		catch (IOException ex) {
			throw new UncheckedIOException(ex);
		}
	}

	static void places(WireMockExtension server, String name, ResponseDefinitionBuilder response) {
		server.stubFor(get(urlPathEqualTo("/v1/search")).withQueryParam("name", equalTo(name))
			.withQueryParam("language", equalTo("az"))
			.withQueryParam("count", equalTo("10"))
			.willReturn(response));
	}

	static void forecast(WireMockExtension server, ResponseDefinitionBuilder response) {
		server.stubFor(get(urlPathEqualTo("/v1/forecast"))
			.withQueryParam("current", equalTo("temperature_2m,weather_code"))
			.willReturn(response));
	}

}
