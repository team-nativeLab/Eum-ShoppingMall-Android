package com.nativelap.eumshoppingmall.core.model

data class AppConfig(
    val minVersion: String?,
    val latestVersion: String?,
    val maintenance: Boolean?,
    val maintenanceMessage: String?,
)
