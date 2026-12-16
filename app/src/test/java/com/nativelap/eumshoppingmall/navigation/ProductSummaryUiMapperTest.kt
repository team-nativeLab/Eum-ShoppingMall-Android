package com.nativelap.eumshoppingmall.navigation

import com.nativelap.eumshoppingmall.core.model.catalog.ProductSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class ProductSummaryUiMapperTest {
    @Test
    fun serverOptionRequirementIsPreservedForHomeAndCatalogQuickAddPolicies() {
        listOf(false, true).forEach { optionRequired ->
            val product = serverProduct(optionRequired)

            assertEquals(optionRequired, product.toHomeProductUiModel().hasOptions)
            assertEquals(optionRequired, product.toCatalogProductUiModel().hasOptions)
        }
    }

    private fun serverProduct(optionRequired: Boolean) = ProductSummary(
        id = 10001L,
        name = "안전모",
        brand = "이음세이프",
        imageUrl = null,
        price = 18_900L,
        listPrice = 22_000L,
        priceVisible = true,
        status = "ON_SALE",
        soldOut = false,
        rating = 5.0,
        reviewCount = 1,
        optionRequired = optionRequired,
        defaultSkuId = 12L,
    )
}
