package utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class ServletUtil {

	/** Gson is thread-safe, one instance is enough */
	private static final Gson GSON = new Gson();

	/** Larger request bodies are rejected (1 MB of text) */
	private static final int MAX_BODY_CHARS = 1_000_000;

	/** Ensure that we will not create an instance of this class */
	private ServletUtil() {

	}

	/**
	 * Read the JSON request body into an object.
	 * Returns null when the body is empty, too large or not valid JSON.
	 */
	public static <T> T getRequestData(Class<T> cls, HttpServletRequest request) throws IOException {
		// fetch() sends "application/json" without a charset; without this line
		// Tomcat reads the body as ISO-8859-1 and Cyrillic text arrives broken
		if (request.getCharacterEncoding() == null) {
			request.setCharacterEncoding(StandardCharsets.UTF_8.name());
		}

		// Get HTTP Request Body as (JSON) String
		final StringBuilder sb = new StringBuilder();
	    try (BufferedReader reader = request.getReader()) {
	        String line;
	        while ((line = reader.readLine()) != null) {
	        	sb.append(line).append('\n');
	        	if (sb.length() > MAX_BODY_CHARS) {
	        		return null;
	        	}
	        }
	    }
	    // Convert (JSON) String to Object
	    return jsonStrToObj(cls, sb.toString());
	}

	public static void sendResponseData(Object obj, HttpServletResponse response) throws IOException {
		// Set HTTP Response Content-Type (with charset, so Cyrillic messages arrive intact)
		response.setContentType("application/json");
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		// Write JSON (String) in the HTTP Response Body
        PrintWriter out = response.getWriter();
        out.println(objToJsonStr(obj));
        out.flush();
	}

	public static String getPathFirstParam(HttpServletRequest request) {
		final String path = request.getPathInfo();
		if (path == null) return null;
		String[] tokens = path.split("/");
		for (String token : tokens) {
			if (token.trim().equals("")) continue;
			return token;
		}
		return null;
	}

	/* The following two methods use Gson Library */

	private static <T> T jsonStrToObj(Class<T> cls, String str) {
		try {
			return GSON.fromJson(str, cls);   // null for an empty body
		} catch (JsonParseException e) {
			return null;
		}
	}

	private static String objToJsonStr(Object obj) {
		return GSON.toJson(obj);
	}

	/** For testing purposes ... */

	// A Plain Old Java Object (POJO)
	// https://www.codecademy.com/resources/docs/java/pojo

	public static final class TestData {

		private int intValue;
		public final String strValue;
		public boolean booleanValue;

		public TestData(int intValue, String strValue, boolean booleanValue) {
			super();
			this.intValue = intValue;
			this.strValue = strValue;
			this.booleanValue = booleanValue;
		}

		@Override
		public String toString() {
			return "TestData [intValue=" + intValue + ", strValue=" + strValue + ", booleanValue=" + booleanValue + "]";
		}

	}

	public static void main(String[] args) {

		System.out.println(">> ServletUtil - main() - START\n");

		// Java Object to JSON String
		final TestData pojo = new TestData(123, "text", true);
		final String jsonStr = objToJsonStr(pojo);
		System.out.println("String: " + jsonStr);

		System.out.println("\n...\n");

		// JSON String to Java Object
		final TestData newpojo = jsonStrToObj(TestData.class, jsonStr);
		System.out.println("Object: " + newpojo);

		// Broken JSON gives null instead of an exception
		System.out.println("Broken: " + jsonStrToObj(TestData.class, "{oops"));

		System.out.println("\n>> ServletUtil - main() - END");
	}

}
