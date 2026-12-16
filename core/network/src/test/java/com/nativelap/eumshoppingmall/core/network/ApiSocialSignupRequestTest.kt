package com.nativelap.eumshoppingmall.core.network

import com.nativelap.eumshoppingmall.core.network.auth.ApiSocialSignupRequest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class ApiSocialSignupRequestTest {
    @Test
    fun requiredConsentFieldsAreEncodedWhenTrueWithDefaultJsonSettings() {
        val request = ApiSocialSignupRequest(
            signupToken = "signup-token",
            name = "Sample User",
            termsAgreed = true,
            privacyAgreed = true,
        )

        val encodedRequest = NetworkClients.json().encodeToString(request)
        val requestJson = Json.parseToJsonElement(encodedRequest).jsonObject

        assertEquals(true, requestJson.getValue("termsAgreed").jsonPrimitive.boolean)
        assertEquals(true, requestJson.getValue("privacyAgreed").jsonPrimitive.boolean)
    }
}
