description = "OpenTelemetry API bridge for the Kobol observe contracts."

dependencies {
    // The public bridge constructors accept OpenTelemetry API types, so the API
    // is an api dependency and the BOM is exported to align consumer versions.
    api(project(":kobol-observe-core"))
    api(platform(libs.otel.bom))
    api(libs.otel.api)

    testImplementation(libs.otel.sdk)
    testImplementation(libs.otel.sdk.testing)
}
