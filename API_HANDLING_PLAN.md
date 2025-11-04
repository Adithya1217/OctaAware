# API Handling Improvement Plan

## Current State Analysis

### MapService.java
- **Rate Limiting**: ✅ Implemented (1 request/second for Nominatim)
- **Timeouts**: ✅ Basic (5s connect, 10s read for Nominatim; 10s connect, 30s read for Overpass)
- **Error Handling**: ⚠️ Basic - catches exceptions but only logs to console
- **User Feedback**: ❌ No user-friendly error messages
- **Retry Logic**: ❌ None
- **Caching**: ❌ None
- **Response Validation**: ⚠️ Basic - checks HTTP_OK but doesn't validate JSON structure

### FuelStationsForm.java
- **UI Feedback**: ✅ Has status label and loading indicators
- **Error Display**: ⚠️ Shows generic error messages
- **Network Handling**: ✅ Uses SwingWorker for background operations

## Proposed Improvements

### 1. Enhanced Error Handling & User Feedback
**Priority: HIGH**

**Issues:**
- Errors are only logged to console
- Generic error messages don't help users
- No distinction between network errors, API errors, and parsing errors

**Solution:**
- Create `ApiException` class for structured error handling
- Map HTTP status codes to user-friendly messages
- Distinguish between:
  - Network failures (timeout, connection refused)
  - API errors (429 rate limit, 500 server error)
  - Data errors (empty results, malformed JSON)
  - Invalid inputs (location not found)

**Implementation:**
```java
// New ApiException class
public class ApiException extends Exception {
    public enum ErrorType {
        NETWORK_ERROR, API_ERROR, DATA_ERROR, RATE_LIMIT, INVALID_INPUT
    }
    private ErrorType type;
    // ... getters, constructors
}

// Update MapService methods to throw ApiException
// Update FuelStationsForm to catch and display user-friendly messages
```

### 2. Retry Logic for Transient Failures
**Priority: MEDIUM**

**Issues:**
- Network timeouts cause immediate failure
- No retry for transient errors (429, 500, network issues)

**Solution:**
- Implement exponential backoff retry (3 attempts)
- Only retry on transient errors (network, 5xx, 429)
- Don't retry on 4xx client errors (except 429)

**Implementation:**
```java
private <T> T executeWithRetry(Supplier<T> operation, int maxRetries) {
    int attempts = 0;
    while (attempts < maxRetries) {
        try {
            return operation.get();
        } catch (TransientException e) {
            attempts++;
            if (attempts >= maxRetries) throw e;
            Thread.sleep(calculateBackoff(attempts));
        }
    }
}
```

### 3. Response Validation & Parsing Improvements
**Priority: HIGH**

**Issues:**
- Regex parsing may fail on malformed JSON
- No validation of coordinate ranges
- No check for empty JSON arrays

**Solution:**
- Validate JSON structure before parsing
- Check coordinate ranges (lat: -90 to 90, lon: -180 to 180)
- Handle empty responses gracefully
- Add fallback parsing strategies

**Implementation:**
```java
private void validateCoordinates(double lat, double lon) throws ApiException {
    if (lat < -90 || lat > 90) throw new ApiException("Invalid latitude");
    if (lon < -180 || lon > 180) throw new ApiException("Invalid longitude");
}

private boolean isValidJsonStructure(String json) {
    return json != null && (json.startsWith("[") || json.startsWith("{"));
}
```

### 4. Input Validation & Sanitization
**Priority: MEDIUM**

**Issues:**
- Location input not validated before API call
- No check for malicious input in location strings

**Solution:**
- Validate location string format
- Sanitize special characters that might break URL encoding
- Limit location string length

**Implementation:**
```java
private String sanitizeLocationInput(String location) {
    if (location == null || location.trim().isEmpty()) {
        throw new IllegalArgumentException("Location cannot be empty");
    }
    String sanitized = location.trim();
    if (sanitized.length() > 100) {
        sanitized = sanitized.substring(0, 100);
    }
    return sanitized;
}
```

### 5. Caching for Recent Searches
**Priority: LOW**

**Issues:**
- Repeated searches for same location hit API unnecessarily
- No caching of geocoded coordinates or station lists

**Solution:**
- Cache geocoded coordinates (location -> coords) for 1 hour
- Cache station search results (coords + radius -> stations) for 30 minutes
- Use simple in-memory cache with expiration

**Implementation:**
```java
private Map<String, CachedResult<Double[]>> geocodeCache = new ConcurrentHashMap<>();
private Map<String, CachedResult<List<GasStation>>> stationCache = new ConcurrentHashMap<>();

private static class CachedResult<T> {
    T data;
    long timestamp;
    long expiryMs;
}
```

### 6. Better Timeout Configuration
**Priority: MEDIUM**

**Issues:**
- Fixed timeouts may be too short for slow networks
- No differentiation between geocoding and station search timeouts

**Solution:**
- Make timeouts configurable
- Increase Overpass API timeout (it can be slow)
- Add connection pool settings if needed

**Implementation:**
```java
private static final int GEOCODE_CONNECT_TIMEOUT = 5000;
private static final int GEOCODE_READ_TIMEOUT = 10000;
private static final int OVERPASS_CONNECT_TIMEOUT = 10000;
private static final int OVERPASS_READ_TIMEOUT = 45000; // Increased for slow queries
```

### 7. Improved Rate Limiting
**Priority: LOW**

**Issues:**
- Only handles Nominatim rate limiting
- Overpass API may have different limits

**Solution:**
- Track rate limits per API endpoint
- Add configurable rate limit windows
- Handle 429 responses with retry-after header

### 8. Better Logging & Debugging
**Priority: LOW**

**Issues:**
- Console errors only
- No request/response logging for debugging

**Solution:**
- Add structured logging (if logging framework available)
- Log request URLs, response codes, timing
- Add debug mode for detailed logs

## Implementation Priority

1. **Phase 1 (Critical)**: Enhanced error handling, response validation
2. **Phase 2 (Important)**: Retry logic, input validation
3. **Phase 3 (Nice to have)**: Caching, improved logging

## Testing Scenarios

1. **Network Failures**: Test with no internet, timeout scenarios
2. **API Errors**: Test with invalid locations, rate limit responses
3. **Invalid Data**: Test with malformed JSON, empty responses
4. **Edge Cases**: Very long location names, special characters, coordinates at boundaries

## Files to Modify

1. `src/com/octaaware/service/MapService.java` - Core API handling
2. `src/com/octaaware/form/FuelStationsForm.java` - UI error display
3. `src/com/octaaware/service/ApiException.java` - NEW - Exception class
4. `src/com/octaaware/service/ApiCache.java` - NEW (optional) - Caching utility

