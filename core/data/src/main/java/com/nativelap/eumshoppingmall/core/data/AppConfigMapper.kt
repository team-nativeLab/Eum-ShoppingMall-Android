package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.model.AppConfig
import com.nativelap.eumshoppingmall.core.network.ApiAppConfig

internal fun ApiAppConfig.toDomain() = AppConfig(
    minVersion = minVersion,
    latestVersion = latestVersion,
    maintenance = maintenance,
    maintenanceMessage = maintenanceMessage,
)
