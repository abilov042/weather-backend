package az.weather;

import java.text.Normalizer;
import java.util.Locale;

/** Spelling helpers for matching Azerbaijani place names. */
final class CityNames {

	private static final Locale AZERBAIJANI = Locale.of("az");

	private static final String AZERBAIJANI_LETTERS = "əışçğöüƏİŞÇĞÖÜ";

	private CityNames() {
	}

	/** Whether the name has letters outside the English alphabet that Azerbaijani uses. A plain "I" does not count. */
	static boolean hasAzerbaijaniLetters(String name) {
		return compose(name).chars().anyMatch(c -> AZERBAIJANI_LETTERS.indexOf(c) >= 0);
	}

	static String lowerCase(String name) {
		return compose(name).toLowerCase(AZERBAIJANI);
	}

	/** The spelling the weather source tends to know when it lacks the Azerbaijani one: "Yevlax" becomes "yevlakh". */
	static String fallbackSpelling(String name) {
		StringBuilder result = new StringBuilder();
		for (char c : lowerCase(name).toCharArray()) {
			result.append(switch (c) {
				case 'ə' -> "a";
				case 'ı' -> "i";
				case 'ş' -> "sh";
				case 'ç' -> "ch";
				case 'ğ' -> "gh";
				case 'ö' -> "o";
				case 'ü' -> "u";
				case 'c' -> "j";
				case 'x' -> "kh";
				case 'q' -> "g";
				default -> String.valueOf(c);
			});
		}
		return result.toString();
	}

	/** Equal for spellings of the same name, such as "Ağcabədi" and "Ağcabedi". For comparison only. */
	static String comparisonKey(String name) {
		return Normalizer.normalize(fallbackSpelling(name), Normalizer.Form.NFD)
			.replace('e', 'a')
			.replaceAll("\\P{L}", "");
	}

	private static String compose(String name) {
		return Normalizer.normalize(name, Normalizer.Form.NFC);
	}

}
