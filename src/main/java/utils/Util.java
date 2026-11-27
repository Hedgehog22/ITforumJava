package utils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Arrays;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class Util {

	/**
	 * Ensure that we will not create an instance of this class
	 */
	private Util() {

	}

	private static final String PBKDF2_PREFIX = "pbkdf2$";
	private static final int PBKDF2_ITERATIONS = 600_000;   // OWASP recommendation for PBKDF2-HMAC-SHA256
	private static final int SALT_BYTES = 16;
	private static final int HASH_BITS = 256;
	private static final SecureRandom RANDOM = new SecureRandom();

	/** Hash a password for storing in the database. */
	public static String hashPassword(final String password) {
		byte[] salt = new byte[SALT_BYTES];
		RANDOM.nextBytes(salt);
		byte[] hash = pbkdf2(password, salt, PBKDF2_ITERATIONS);
		Base64.Encoder b64 = Base64.getEncoder();
		return PBKDF2_PREFIX + PBKDF2_ITERATIONS + "$" + b64.encodeToString(salt) + "$" + b64.encodeToString(hash);
	}

	/** Check a password against a value from users.upasshash (new or old format). */
	public static boolean verifyPassword(final String password, final String stored) {
		if (password == null || stored == null) return false;

		if (stored.startsWith(PBKDF2_PREFIX)) {
			String[] parts = stored.split("\\$");
			if (parts.length != 4) return false;
			try {
				int iterations = Integer.parseInt(parts[1]);
				byte[] salt = Base64.getDecoder().decode(parts[2]);
				byte[] expected = Base64.getDecoder().decode(parts[3]);
				byte[] actual = pbkdf2(password, salt, iterations);
				return MessageDigest.isEqual(expected, actual);
			} catch (IllegalArgumentException e) {
				return false;
			}
		}

		// old plain SHA-256
		String legacy = getHash256(password);
		return MessageDigest.isEqual(
				legacy.getBytes(StandardCharsets.US_ASCII),
				stored.toLowerCase().getBytes(StandardCharsets.US_ASCII));
	}

	/** True when the stored value should be replaced with a fresh hashPassword(). */
	public static boolean needsRehash(final String stored) {
		if (stored == null || !stored.startsWith(PBKDF2_PREFIX)) return true;
		String[] parts = stored.split("\\$");
		try {
			return parts.length != 4 || Integer.parseInt(parts[1]) < PBKDF2_ITERATIONS;
		} catch (NumberFormatException e) {
			return true;
		}
	}

	/**
	 * Rules for a new password, shared by "change password" and "reset password".
	 * Returns a message for the user, or null when the password is fine.
	 */
	public static String newPasswordProblem(final String newPassword, final String confirmPassword) {
		String next = newPassword == null ? "" : newPassword.trim();
		String confirm = confirmPassword == null ? "" : confirmPassword.trim();
		if (next.length() <= 5) {
			return "The new password needs at least 6 characters.";
		}
		if (!next.matches(".*[A-Za-z].*") || !next.matches(".*[0-9].*")) {
			return "The new password needs both letters and digits.";
		}
		if (!next.equals(confirm)) {
			return "The new passwords don't match.";
		}
		return null;
	}

	// ------------------------------------------------------------------
	// Recovery codes (reset a forgotten password)
	// ------------------------------------------------------------------
	//
	// Shown to the user once, stored only as a hash in users.recovery_hash:
	//     ALTER TABLE users ADD COLUMN recovery_hash VARCHAR(255) NULL;

	/** No 0/O and 1/I, so the code is easy to copy by hand. 32 symbols = 5 bits each. */
	private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

	/** A new random code like K7QM-3XPD-9RTA-W2HF (80 bits). */
	public static String generateRecoveryCode() {
		StringBuilder sb = new StringBuilder(19);
		for (int i = 0; i < 16; i++) {
			if (i > 0 && i % 4 == 0) sb.append('-');
			sb.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
		}
		return sb.toString();
	}

	/** Same form for typing and storing: upper case, no spaces or dashes. */
	public static String normalizeRecoveryCode(final String code) {
		if (code == null) return "";
		return code.toUpperCase().replaceAll("[\\s-]", "");
	}

	/** Hash of a recovery code for users.recovery_hash. */
	public static String hashRecoveryCode(final String code) {
		return hashPassword(normalizeRecoveryCode(code));
	}

	/** Check a typed recovery code against users.recovery_hash. */
	public static boolean verifyRecoveryCode(final String code, final String stored) {
		if (stored == null || !stored.startsWith(PBKDF2_PREFIX)) return false;
		String normalized = normalizeRecoveryCode(code);
		return normalized.length() == 16 && verifyPassword(normalized, stored);
	}

	private static byte[] pbkdf2(final String password, final byte[] salt, final int iterations) {
		PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, HASH_BITS);
		try {
			return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
		} catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
			throw new RuntimeException("pbkdf2() problem !", e);
		} finally {
			spec.clearPassword();
		}
	}

	// ------------------------------------------------------------------
	// Limit on wrong password attempts
	// ------------------------------------------------------------------
	//
	// After MAX_FAILURES wrong attempts for the same key (username + IP)
	// the key is locked for LOCK_MINUTES. Kept in memory: a server restart resets it.

	public static final int MAX_FAILURES = 5;
	public static final int LOCK_MINUTES = 15;
	private static final long LOCK_MS = LOCK_MINUTES * 60_000L;

	/** key -> { failure count, time of first failure } */
	private static final ConcurrentHashMap<String, long[]> FAILURES = new ConcurrentHashMap<>();

	public static boolean isLocked(final String key) {
		long now = System.currentTimeMillis();
		long[] entry = FAILURES.computeIfPresent(key, (k, f) -> now - f[1] > LOCK_MS ? null : f);
		return entry != null && entry[0] >= MAX_FAILURES;
	}

	public static void recordFailure(final String key) {
		long now = System.currentTimeMillis();
		FAILURES.compute(key, (k, f) -> {
			if (f == null || now - f[1] > LOCK_MS) return new long[] { 1, now };
			f[0]++;
			return f;
		});
		if (FAILURES.size() > 10_000) {
			FAILURES.values().removeIf(f -> now - f[1] > LOCK_MS);
		}
	}

	public static void clearFailures(final String key) {
		FAILURES.remove(key);
	}

	// ------------------------------------------------------------------
	// Old SHA-256 helper (kept for reading old passwords)
	// ------------------------------------------------------------------

	/**
	 * SHA (Secure Hash Algorithm) 256
	 * Do not use for new passwords, use hashPassword() instead.
	 * @see <a href="https://www.baeldung.com/sha-256-hashing-java">Read more...</a>
	 */
	public static String getHash256(final String str) {
		if (str == null) return null;
		try {
			final MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] encodedhash = digest.digest(str.getBytes(StandardCharsets.UTF_8));
			return bytesToHex(encodedhash);
		} catch(NoSuchAlgorithmException e) {
			throw new RuntimeException("getHash256() problem !", e);
		}
	}

	private static String bytesToHex(byte[] hash) {
	    StringBuilder hexString = new StringBuilder(2 * hash.length);
	    for (int i = 0; i < hash.length; i++) {
	        String hex = Integer.toHexString(0xff & hash[i]);
	        if(hex.length() == 1) {
	            hexString.append('0');
	        }
	        hexString.append(hex);
	    }
	    return hexString.toString();
	}

	/**
	 * For testing purposes
	 */
	public static void main(String[] args) {
		System.out.println(">> Util - main() - START - " + new Date());
		System.out.println();

		final List<String> strList = Arrays.asList("t", "test", "tim", "vas", "maria", "eleni");
		strList.forEach( str -> {
			final String stored = hashPassword(str);
			System.out.println(str + "\t-->\t" + stored + "\tok=" + verifyPassword(str, stored));
		});

		System.out.println();
		System.out.println(">> Util - main() - END - " + new Date());

	}

}
