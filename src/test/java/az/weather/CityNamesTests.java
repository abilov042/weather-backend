package az.weather;

import java.text.Normalizer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class CityNamesTests {

	@ParameterizedTest
	@CsvSource({ "ə,a", "ı,i", "ş,sh", "ç,ch", "ğ,gh", "ö,o", "ü,u", "c,j", "x,kh", "q,g", "b,b", "Ə,a", "I,i", "İ,i",
			"Ş,sh", "Ç,ch", "Ğ,gh", "Ö,o", "Ü,u", "C,j", "X,kh", "Q,g", "Yevlax,yevlakh", "Lənkəran,lankaran" })
	void fallbackSpelling(String name, String expected) {
		assertThat(CityNames.fallbackSpelling(name)).isEqualTo(expected);
	}

	@Test
	void lowerCaseFollowsAzerbaijaniRules() {
		assertThat(CityNames.lowerCase("Iİ GƏNCƏ")).isEqualTo("ıi gəncə");
	}

	@Test
	void decomposedInputIsTheSameName() {
		String decomposed = Normalizer.normalize("İmişli Göyçay", Normalizer.Form.NFD);
		assertThat(decomposed).isNotEqualTo("İmişli Göyçay");
		assertThat(CityNames.lowerCase(decomposed)).isEqualTo("imişli göyçay");
		assertThat(CityNames.fallbackSpelling(decomposed)).isEqualTo("imishli goychay");
		assertThat(CityNames.hasAzerbaijaniLetters(Normalizer.normalize("Göy", Normalizer.Form.NFD))).isTrue();
	}

	@ParameterizedTest
	@CsvSource({ "Ağcabədi,Ağcabedi", "Lənkəran,Lankaran", "Təbriz,Tabrīz", "BAKI,Bakı", "Nyu-York,nyu york" })
	void comparisonKeyIsEqualForSpellingsOfOneName(String first, String second) {
		assertThat(CityNames.comparisonKey(first)).isEqualTo(CityNames.comparisonKey(second));
	}

	@Test
	void comparisonKeyDiffersForOtherNames() {
		assertThat(CityNames.comparisonKey("Şuşa")).isNotEqualTo(CityNames.comparisonKey("Sus"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "ə", "ı", "ş", "ç", "ğ", "ö", "ü", "Ə", "İ", "Ş", "Ç", "Ğ", "Ö", "Ü" })
	void azerbaijaniLetters(String letter) {
		assertThat(CityNames.hasAzerbaijaniLetters("a" + letter)).isTrue();
	}

	@Test
	void plainCapitalIIsNotAnAzerbaijaniLetter() {
		assertThat(CityNames.hasAzerbaijaniLetters("VIENNA")).isFalse();
	}

}
