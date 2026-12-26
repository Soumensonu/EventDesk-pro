package com.example.core.sync

/**
 * Dormant Cloud Backend Configuration.
 * Flip ENABLE_CLOUD_BACKEND to true and supply endpoint credentials in a future release
 * to activate CloudDatabaseTransport without refactoring repositories, DAOs, or UI screens.
 */
object CloudConfig {
    const val ENABLE_CLOUD_BACKEND: Boolean = false
    const val CLOUD_URL: String = ""
    const val CLOUD_API_KEY: String = ""
    const val SYNC_SCHEMA_VERSION: Int = 9
}
