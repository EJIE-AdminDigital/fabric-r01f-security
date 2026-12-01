package r01f.security.basicauth;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import r01f.oids.SecurityIDs.*;
import r01f.security.basicauth.utils.R01FBasicAuthConstants;

/**
 * R01FBasicAuthHeaderGenerator
 * -----------------------------------------------------------------------------
 * HTTP Basic Auth security context provider for r01f security context.
 *
 * Responsibilities:
 *  - Build HTTP headers map with Authorization: Basic &lt;base64(user:pass)&gt;
 *  - Validate incoming requests contain valid Basic Auth credentials
 *
 * Design notes:
 *  - Stateless: credentials are provided externally on each call
 *  - No credentials are written to the log at any level
 *
 * Since: 1.0
 */
@Slf4j
public class R01FBasicAuthHeaderGenerator {

//////////////////////////////////////////////////////////////////////////////
// HEADER GENERATION
//////////////////////////////////////////////////////////////////////////////
    /**
     * Builds an HTTP headers map with the {@code Authorization: Basic} header.
     *
     * @param username  username (must not be null or blank)
     * @param password  password (must not be null or blank)
     * @return Map containing the {@code Authorization} header
     * @throws IllegalArgumentException if username or password is null or blank
     */
    public Map<String,String> generateHeaders(final LoginID username,
                                              final Password password) {
        if (username == null || username.toString().isBlank()) throw new IllegalArgumentException("username is required");
        if (password == null || password.toString().isBlank()) throw new IllegalArgumentException("password is required");

        log.debug("Building Basic Authorization header");

        String encoded = Base64.getEncoder()
                               .encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));

        Map<String,String> headers = new HashMap<>();
        headers.put(R01FBasicAuthConstants.HEADER_NAME,
                    R01FBasicAuthConstants.BASIC_PREFIX + encoded);
        return headers;
    }

//////////////////////////////////////////////////////////////////////////////
// CREDENTIALS VALIDATION
//////////////////////////////////////////////////////////////////////////////
    /**
     * Validates that the incoming Authorization header value matches the expected credentials.
     * Accepts both raw Base64 and {@code "Basic <base64>"} formats in {@code incomingValue}.
     *
     * @param incomingValue      value received in the Authorization header (may be null)
     * @param expectedUsername   expected username (must not be null or blank)
     * @param expectedPassword   expected password (must not be null or blank)
     * @return {@code true} if the decoded credentials match, {@code false} otherwise
     */
    public boolean validateCredentials(final String incomingValue,
                                       final LoginID expectedUsername,
                                       final Password expectedPassword) {
        if (expectedUsername == null || expectedUsername.toString().isBlank()) {
            log.warn("Expected username is not configured");
            return false;
        }
        if (expectedPassword == null || expectedPassword.toString().isBlank()) {
            log.warn("Expected password is not configured");
            return false;
        }
        if (incomingValue == null) return false;

        String encoded = incomingValue.startsWith(R01FBasicAuthConstants.BASIC_PREFIX)
                             ? incomingValue.substring(R01FBasicAuthConstants.BASIC_PREFIX.length())
                             : incomingValue;

        try {
            String decoded = new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
            String[] parts  = decoded.split(":", 2);
            if (parts.length != 2) return false;
            return expectedUsername.equals(parts[0]) && expectedPassword.equals(parts[1]);
        } catch (IllegalArgumentException e) {
            log.warn("Invalid Base64 encoding in Authorization header");
            return false;
        }
    }
}
