# Maps API - Next Steps Implementation Plan

## Current Implementation Status

### What's Working
- ✅ Basic geocoding via Nominatim API
- ✅ Station search via Overpass API
- ✅ Rate limiting (1 req/sec for Nominatim)
- ✅ Background processing (SwingWorker)
- ✅ Basic error handling (catches exceptions)
- ✅ UI with location input, search button, station list

### Current Limitations
- ⚠️ Generic error messages (not user-friendly)
- ⚠️ No retry logic for network failures
- ⚠️ No caching of API responses
- ⚠️ Regex-based JSON parsing (may fail on complex responses)
- ⚠️ No input validation for location strings
- ⚠️ Fixed timeouts (may be too short for slow networks)

## Phase 1: Enhanced Error Handling (HIGH PRIORITY)

### Goal
Provide clear, actionable error messages to users instead of generic failures.

### Implementation Steps

1. **Create ApiException Class**
   - File: `src/com/octaaware/service/ApiException.java`
   - Error types: NETWORK_ERROR, API_ERROR, DATA_ERROR, RATE_LIMIT, INVALID_INPUT
   - User-friendly message strings for each type

2. **Update MapService Methods**
   - `geocodeLocation()`: Throw ApiException with specific error types
   - `searchNearbyPetrolStations()`: Throw ApiException for API failures
   - Map HTTP status codes to error types:
     - 200: Success
     - 400: INVALID_INPUT
     - 429: RATE_LIMIT
     - 500-599: API_ERROR
     - Network exceptions: NETWORK_ERROR
     - Empty results: DATA_ERROR

3. **Update FuelStationsForm**
   - Catch ApiException in SwingWorker
   - Display user-friendly messages based on error type
   - Show actionable guidance (e.g., "Check internet connection", "Try again in a moment")

### Expected Outcome
Users see messages like:
- "Network connection failed. Please check your internet and try again."
- "Location not found. Try a more specific address or city name."
- "Too many requests. Please wait a moment and try again."

## Phase 2: Retry Logic (MEDIUM PRIORITY)

### Goal
Automatically retry transient failures to improve reliability.

### Implementation Steps

1. **Add Retry Method to MapService**
   - `executeWithRetry(Supplier<T> operation, int maxRetries)`
   - Exponential backoff: 1s, 2s, 4s delays
   - Only retry on transient errors (network, 5xx, 429)
   - Don't retry on 4xx client errors (except 429)

2. **Wrap API Calls**
   - Wrap `geocodeLocation()` HTTP calls in retry logic
   - Wrap `searchNearbyPetrolStations()` HTTP calls in retry logic
   - Update UI to show retry attempts (optional)

### Expected Outcome
Network hiccups automatically retry 3 times before failing, improving success rate.

## Phase 3: Response Validation (HIGH PRIORITY)

### Goal
Validate API responses before parsing to prevent crashes.

### Implementation Steps

1. **Validate JSON Structure**
   - Check if response is valid JSON (starts with `[` or `{`)
   - Validate coordinate ranges (lat: -90 to 90, lon: -180 to 180)
   - Check for empty arrays before parsing

2. **Improve Parsing**
   - Add fallback parsing strategies
   - Handle missing fields gracefully
   - Validate extracted data before creating GasStation objects

3. **Handle Edge Cases**
   - Empty station lists (show "No stations found" message)
   - Invalid coordinates (skip or show error)
   - Malformed JSON (clear error message)

### Expected Outcome
Application handles malformed or unexpected API responses gracefully without crashing.

## Phase 4: Input Validation & Sanitization (MEDIUM PRIORITY)

### Goal
Validate and sanitize location inputs before API calls.

### Implementation Steps

1. **Location Input Validation**
   - Check for empty/null inputs
   - Limit length (max 100 characters)
   - Sanitize special characters that might break URL encoding
   - Validate format (at least 2 characters, not just whitespace)

2. **Add Validation to FuelStationsForm**
   - Validate location before calling `geocodeLocation()`
   - Show clear error if validation fails
   - Prevent API calls with invalid input

### Expected Outcome
Invalid inputs are caught early with clear error messages, reducing unnecessary API calls.

## Phase 5: Caching (LOW PRIORITY - Optional)

### Goal
Reduce API calls by caching recent results.

### Implementation Steps

1. **Create Simple Cache**
   - In-memory cache with expiration
   - Cache geocoded coordinates (location -> coords) for 1 hour
   - Cache station results (coords + radius -> stations) for 30 minutes

2. **Implement Cache in MapService**
   - Check cache before API call
   - Store successful results in cache
   - Clear expired entries

### Expected Outcome
Repeated searches for same location use cached data, reducing API load and improving speed.

## Phase 6: Improved Timeout Configuration (MEDIUM PRIORITY)

### Goal
Better timeout handling for different network conditions.

### Implementation Steps

1. **Increase Overpass Timeout**
   - Overpass queries can be slow (complex queries)
   - Increase read timeout from 30s to 45s

2. **Make Timeouts Configurable**
   - Add constants for easy adjustment
   - Consider user-configurable timeouts (future)

### Expected Outcome
Fewer timeout errors on slow networks or complex queries.

## Implementation Order

**Week 1:**
1. Phase 1: Enhanced Error Handling (Critical for user experience)
2. Phase 3: Response Validation (Prevents crashes)

**Week 2:**
3. Phase 2: Retry Logic (Improves reliability)
4. Phase 4: Input Validation (Prevents bad API calls)

**Week 3 (Optional):**
5. Phase 5: Caching (Performance optimization)
6. Phase 6: Improved Timeouts (Fine-tuning)

## Testing Checklist

After each phase, test:
- [ ] Network failure scenarios (disconnect internet)
- [ ] Invalid location inputs
- [ ] API errors (mock 429, 500 responses)
- [ ] Empty results handling
- [ ] Malformed JSON responses
- [ ] Timeout scenarios
- [ ] Successful searches (verify results display correctly)

## Files to Create/Modify

### New Files
- `src/com/octaaware/service/ApiException.java` - Exception class for API errors

### Modified Files
- `src/com/octaaware/service/MapService.java` - Enhanced error handling, retry logic, validation
- `src/com/octaaware/form/FuelStationsForm.java` - Better error display, input validation

### Optional Files
- `src/com/octaaware/service/ApiCache.java` - Caching utility (if implementing Phase 5)

## Success Metrics

- **Error Message Clarity**: Users understand what went wrong and how to fix it
- **Reliability**: 95%+ success rate on retry attempts
- **User Experience**: No crashes on malformed API responses
- **Performance**: Reduced API calls through caching (if implemented)

