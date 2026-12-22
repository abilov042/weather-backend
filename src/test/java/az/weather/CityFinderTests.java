package az.weather;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static org.assertj.core.api.Assertions.assertThat;

class CityFinderTests {

	@RegisterExtension
	static final WireMockExtension server = WireMockExtension.newInstance().build();

	private CityFinder finder;

	@BeforeEach
	void setUp() {
		OpenMeteoStub.recordedPlaces(server);
		this.finder = new CityFinder(OpenMeteoStub.client(server));
	}

	@ParameterizedTest
	@CsvSource({ "Gəncə,Gəncə,AZ,330663", "GƏNCƏ,Gəncə,AZ,330663", "Lənkəran,Lankaran,AZ,89300",
			"Ağcabədi,Ağcabedi,AZ,41200", "Yevlax,Yevlax,AZ,127400", "Şuşa,Şuşa,AZ,19400", "Qax,Qax,AZ,11992",
			"BAKI,Bakı,AZ,2351300", "Baku,Bakı,AZ,2351300", "Təbriz,Tabriz,IR,1424641", "London,London,GB,8961989",
			"Paris,Paris,FR,2138551", "Moskva,Moscow,RU,10381222", "VIENNA,Vyana,AT,1691468" })
	void findsTheBestMatch(String typed, String name, String countryCode, long population) {
		assertThat(this.finder.find(typed)).hasValueSatisfying(place -> {
			assertThat(place.name()).isEqualTo(name);
			assertThat(place.countryCode()).isEqualTo(countryCode);
			assertThat(place.population()).isEqualTo(population);
		});
	}

	@Test
	void azerbaijaniCityFoundByFallbackSpellingBeatsALargerNamesake() {
		OpenMeteoStub.places(server, "Əcə", okJson("{}"));
		OpenMeteoStub.places(server, "aja", okJson(places(place("Aja", "EG", 900), place("Əcə", "AZ", 10))));
		assertThat(this.finder.find("Əcə")).map(Place::countryCode).hasValue("AZ");
	}

	@Test
	void largestNamesakeWinsRegardlessOfOrder() {
		OpenMeteoStub.places(server, "Əcə", okJson(places(place("Əcə", "AZ", 10), place("Əcə", "AZ", 20))));
		assertThat(this.finder.find("Əcə")).map(Place::population).hasValue(20L);
	}

	private static String places(String... places) {
		return "{\"results\":[" + String.join(",", places) + "]}";
	}

	private static String place(String name, String countryCode, long population) {
		return """
				{"id":1,"name":"%s","country_code":"%s","population":%d,"latitude":1,"longitude":2,"feature_code":"PPL"}"""
			.formatted(name, countryCode, population);
	}

	@Test
	void unknownNameIsNotFound() {
		assertThat(this.finder.find("Xyzqq")).isEmpty();
	}

}
