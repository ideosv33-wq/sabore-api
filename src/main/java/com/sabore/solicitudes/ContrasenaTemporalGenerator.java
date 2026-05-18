/*
 * Genera contraseñas temporales que cumplen las reglas de @PasswordSegura.
 */
package com.sabore.solicitudes;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

@Component
public class ContrasenaTemporalGenerator {

	private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
	private static final String LOWER = "abcdefghjkmnpqrstuvwxyz";
	private static final String DIGITS = "23456789";
	private static final String SYMBOLS = "!@#$%&*";
	private static final String ALL = UPPER + LOWER + DIGITS + SYMBOLS;
	private static final SecureRandom RANDOM = new SecureRandom();

	public String generate() {
		char[] password = new char[12];
		password[0] = UPPER.charAt(RANDOM.nextInt(UPPER.length()));
		password[1] = LOWER.charAt(RANDOM.nextInt(LOWER.length()));
		password[2] = DIGITS.charAt(RANDOM.nextInt(DIGITS.length()));
		password[3] = SYMBOLS.charAt(RANDOM.nextInt(SYMBOLS.length()));
		for (int i = 4; i < password.length; i++) {
			password[i] = ALL.charAt(RANDOM.nextInt(ALL.length()));
		}
		shuffle(password);
		return new String(password);
	}

	private static void shuffle(char[] array) {
		for (int i = array.length - 1; i > 0; i--) {
			int j = RANDOM.nextInt(i + 1);
			char tmp = array[i];
			array[i] = array[j];
			array[j] = tmp;
		}
	}
}
