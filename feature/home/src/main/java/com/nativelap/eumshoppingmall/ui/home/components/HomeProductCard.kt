package com.nativelap.eumshoppingmall.ui.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nativelap.eumshoppingmall.feature.home.R
import com.nativelap.eumshoppingmall.ui.common.FavoriteToggleButton
import com.nativelap.eumshoppingmall.ui.common.pressScale
import com.nativelap.eumshoppingmall.ui.home.HomeProductUiModel
import com.nativelap.eumshoppingmall.ui.theme.EumRadius
import com.nativelap.eumshoppingmall.ui.theme.EumSpacing
import com.nativelap.eumshoppingmall.ui.theme.eumColors

@Composable
fun HomeProductCard(
    product: HomeProductUiModel,
    isFavorite: Boolean,
    onClick: (HomeProductUiModel) -> Unit,
    onFavoriteClick: (HomeProductUiModel) -> Unit,
    modifier: Modifier = Modifier,
    // null이면 담기 버튼을 그리지 않는다. 버튼이 있어도 옵션·품절·가격 문의 상품에는 나오지 않는다.
    onQuickCartClick: (() -> Unit)? = null,
) {
    val cardShape = RoundedCornerShape(EumRadius.x8)
    Column(
        modifier.pressScale().clip(cardShape)
            .background(MaterialTheme.eumColors.surface)
            .border(1.dp, MaterialTheme.eumColors.line, cardShape)
            .clickable { onClick(product) }
            .padding(EumSpacing.x8),
        verticalArrangement = Arrangement.spacedBy(EumSpacing.x8),
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(EumRadius.x6))
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            MaterialTheme.eumColors.imagePlaceholderStart,
                            MaterialTheme.eumColors.imagePlaceholderEnd,
                        ),
                    ),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (product.imageUrl != null) {
                com.nativelap.eumshoppingmall.ui.theme.EumRemoteImage(
                    product.imageUrl,
                    product.imageDescription ?: product.name,
                    Modifier.fillMaxSize(),
                )
            } else if (product.imageResId != null) {
                androidx.compose.foundation.Image(
                    painterResource(product.imageResId),
                    product.imageDescription ?: product.name,
                    Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painterResource(R.drawable.ic_image),
                    contentDescription = stringResource(R.string.home_product_image_placeholder),
                    tint = MaterialTheme.eumColors.placeholderGlyph,
                    modifier = Modifier.size(32.dp),
                )
            }
            if (product.isSoldOut) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.eumColors.dim))
                Text(
                    stringResource(R.string.product_sold_out),
                    Modifier.align(Alignment.Center)
                        .padding(EumSpacing.x8).clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.eumColors.dangerTint)
                        .padding(horizontal = EumSpacing.x8, vertical = EumSpacing.x4),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.eumColors.danger,
                )
            }
            (product.bestRank?.let { "$it" } ?: product.badgeLabel)?.let { badgeLabel ->
                Text(
                    badgeLabel,
                    Modifier.align(Alignment.TopStart).padding(EumSpacing.x8)
                        .clip(RoundedCornerShape(EumRadius.x4))
                        .background(MaterialTheme.eumColors.surface)
                        .padding(horizontal = EumSpacing.x6, vertical = EumSpacing.x4),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.eumColors.textPrimary,
                )
            }
            FavoriteToggleButton(
                isFavorite = isFavorite,
                onToggle = { onFavoriteClick(product) },
                contentDescription = stringResource(
                    if (isFavorite) R.string.home_product_favorite_remove else R.string.home_product_favorite_add,
                    product.name,
                ),
                modifier = Modifier.align(Alignment.TopEnd),
                buttonSize = 44.dp,
            )
            onQuickCartClick?.takeIf {
                product.priceLabel != null && !product.isSoldOut && product.hasOptions == false
            }?.let { addToCart ->
                Button(
                    onClick = addToCart,
                    modifier = Modifier.align(Alignment.BottomEnd).heightIn(min = EumSpacing.x40),
                ) {
                    Text(stringResource(R.string.catalog_quick_add_to_cart))
                }
            }
        }
        // 슬롯 순서: 상품명 1줄 · 규격 1줄 · 평점 1줄 · 가격 2줄 · 배송·혜택 칩 1줄. 값이 없으면 빈 줄을 유지한다.
        // 상품명을 1줄로 두는 것은 사용자 결정이다(카탈로그 카드는 2줄). 바꾸려면 사용자 확인이 필요하다.
        Column(
            Modifier.padding(horizontal = EumSpacing.x4),
            verticalArrangement = Arrangement.spacedBy(EumSpacing.x4),
        ) {
            Text(
                product.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.eumColors.textPrimary,
                minLines = 1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                product.specLabel.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.eumColors.textSecondary,
                minLines = 1,
                maxLines = 1,
            )
            Text(
                product.ratingLabel ?: product.ratingValue?.let { "★ ${"%.1f".format(it)}" }.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.eumColors.textSecondary,
                minLines = 1,
                maxLines = 1,
            )
            Text(
                product.originalPriceLabel.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.eumColors.textTertiary,
                minLines = 1,
                maxLines = 1,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(EumSpacing.x4)) {
                product.discountRateLabel?.let { Text(it, color = MaterialTheme.eumColors.danger) }
                Text(
                    when {
                        product.isPriceUndisclosed -> stringResource(R.string.product_price_undisclosed)
                        product.isPurchaseUnavailable -> stringResource(R.string.product_purchase_unavailable)
                        product.priceLabel != null -> product.priceLabel
                        else -> stringResource(R.string.home_product_price_unknown)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.eumColors.textPrimary,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EumSpacing.x4),
            ) {
                listOfNotNull(product.shippingLabel, *product.benefitLabels.toTypedArray()).forEach { label ->
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.eumColors.textSecondary)
                }
            }
        }
    }
}
