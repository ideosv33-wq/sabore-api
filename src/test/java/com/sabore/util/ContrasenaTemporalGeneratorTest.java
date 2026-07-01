/*
 * Tests unitarios de ContrasenaTemporalGenerator: longitud, complejidad y cumplimiento de @PasswordSegura.
 */
package com.sabore.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import com.sabore.validation.PasswordSeguraValidator;

class ContrasenaTemporalGeneratorTest {

	private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
	private static final String LOWER = "abcdefghjkmnpqrstuvwxyz";
	private static final String DIGITS = "23456789";
	private static final String SYMBOLS = "!@#$%&*";
	private static final String ALL = UPPER + LOWER + DIGITS + SYMBOLS;

	private ContrasenaTemporalGenerator generator;

	private final PasswordSeguraValidator validator = new PasswordSeguraValidator();

	@BeforeEach
	void setUp() {
		generator = new ContrasenaTemporalGenerator();
	}

	@Test
	void generate_devuelveContrasenaDe12Caracteres() {
		assertThat(generator.generate()).hasSize(12);
	}

	@Test
	void generate_contieneAlMenosUnaMayusculaMinusculaDigitoYSimbolo() {
		String pw = generator.generate();

		assertThat(atLeastOne(pw, UPPER)).isTrue();
		assertThat(atLeastOne(pw, LOWER)).isTrue();
		assertThat(atLeastOne(pw, DIGITS)).isTrue();
		assertThat(atLeastOne(pw, SYMBOLS)).isTrue();
	}

	@Test
	void generate_soloUsaCaracteresDelAlfabetoPermitido() {
		String pw = generator.generate();

		for (char c : pw.toCharArray()) {
			assertThat(ALL.indexOf(c)).as("carácter no permitido: '%c'", c).isGreaterThanOrEqualTo(0);
		}
	}

	@Test
	void generate_noContieneEspaciosNiCaracteresAmbiguos() {
		String pw = generator.generate();

		assertThat(pw).doesNotContain(" ");
		assertThat(pw).doesNotContain("0", "O", "I", "l", "1", "o", "i");
	}

	@Test
	void generate_cumpleReglasDePasswordSegura() {
		assertThat(validator.isValid(generator.generate(), null)).isTrue();
	}

	@RepeatedTest(50)
	void generate_muestrasAleatoriasCumplenReglasYLongitud() {
		String pw = generator.generate();

		assertThat(pw).hasSize(12);
		assertThat(validator.isValid(pw, null)).isTrue();
	}

	@Test
	void generate_produceValoresDistintosEnSucesion() {
		Set<String> muestras = new HashSet<>();

		for (int i = 0; i < 200; i++) {
			muestras.add(generator.generate());
		}

		assertThat(muestras).hasSize(200);
	}

	private static boolean atLeastOne(String pw, String alphabet) {
		for (char c : pw.toCharArray()) {
			if (alphabet.indexOf(c) >= 0) {
				return true;
			}
		}
		return false;
	}
}
