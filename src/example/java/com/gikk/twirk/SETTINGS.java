package com.gikk.twirk;

import com.crazy.SecretsReader;

public class SETTINGS {
	//TwitchUsage
	public static final String MY_PASS = getSecretOrDefault("password", "password", "oauth:YOUR_TOKEN_HERE");
	public static final String MY_NICK = getSecretOrDefault("nick", "nick", "YOUR_NICK_HERE");
	//YT Creds
	public static final String YT_PASS = getSecretOrDefault("ytpassword", "ytpassword", "YOUR_YT_PASS_HERE");
	public static final String YT_NICK = getSecretOrDefault("ytnick", "ytnick", "YOUR_YT_NICK_HERE");

	private static String getSecretOrDefault(String secretKey, String envKey, String defaultValue) {
		String value = SecretsReader.getSecret(secretKey, envKey);
		if (value == null || value.isEmpty() || value.equals(defaultValue)) {
			System.err.println("** [WARNING]: Secret '" + secretKey + "' (or env var '" + envKey + "') is missing. Using default (might fail auth).");
			return defaultValue;
		}
		return value;
	}
}

