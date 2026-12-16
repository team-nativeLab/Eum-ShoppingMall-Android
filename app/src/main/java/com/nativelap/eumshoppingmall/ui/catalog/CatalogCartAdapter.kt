package com.nativelap.eumshoppingmall.ui.catalog

import com.nativelap.eumshoppingmall.core.model.catalog.ProductDetail
import com.nativelap.eumshoppingmall.data.local.CartLine
import com.nativelap.eumshoppingmall.feature.catalog.CatalogSkuSelection
import java.text.NumberFormat
import java.util.Locale

/** SKU.price is already the server's final unit price; keep it as base and add no option surcharge. */
fun List<CatalogSkuSelection>.toCartLines(product: ProductDetail): List<CartLine>? {
    if (!product.priceVisible || product.soldOut) return null
    val selectedLines = map { selection ->
        val sku = product.skus.firstOrNull { it.id == selection.skuId } ?: return null
        val finalUnitPrice = sku.price ?: return null
        if (sku.soldOut) return null
        CartLine(
            productId = product.id.toString(),
            productName = product.name,
            optionId = sku.id.toString(),
            optionLabel = sku.optionName,
            quantity = selection.quantity,
            optionExtraWon = 0L,
            productPriceLabel = finalUnitPrice.toWonLabel(),
            isPriceUndisclosed = false,
            productUnitPriceWon = finalUnitPrice,
        )
    }
    return selectedLines.takeIf { it.isNotEmpty() }
}

private fun Long.toWonLabel(): String = NumberFormat.getNumberInstance(Locale.KOREA).format(this) + "원"
