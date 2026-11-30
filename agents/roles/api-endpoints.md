# Feature constants and API endpoints

Rename the `Constants` object generated in `common/src/commonMain/kotlin/Constants.kt` to `<FeatureName>Constants`, using the feature name in UpperCamelCase. Store the feature's common constants in this object.

Declare every Ktor API endpoint path in the object as a named constant, including server-only endpoints. Keep the feature's fixed prefixes, path segments, parameter names and route templates there.

Use the common definitions in server route registration and client request construction. Bind dynamic values to those definitions when building the URL.
