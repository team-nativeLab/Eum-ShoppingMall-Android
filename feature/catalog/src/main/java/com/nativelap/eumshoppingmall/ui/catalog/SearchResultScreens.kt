package com.nativelap.eumshoppingmall.ui.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nativelap.eumshoppingmall.feature.catalog.R
import com.nativelap.eumshoppingmall.ui.catalog.components.CatalogLoadMoreButton
import com.nativelap.eumshoppingmall.ui.catalog.components.CatalogProductCard
import com.nativelap.eumshoppingmall.ui.catalog.components.CatalogProductRow
import com.nativelap.eumshoppingmall.ui.catalog.components.CatalogScreenScaffold
import com.nativelap.eumshoppingmall.ui.catalog.components.CatalogTopBar
import com.nativelap.eumshoppingmall.ui.common.EumOutlinedButton
import com.nativelap.eumshoppingmall.ui.common.MainNavigationTab
import com.nativelap.eumshoppingmall.ui.theme.EumRadius
import com.nativelap.eumshoppingmall.ui.theme.EumSpacing
import com.nativelap.eumshoppingmall.ui.theme.eumColors

@Composable
fun CatalogSearchResultsScreen(
    uiModel: CatalogSearchResultsUiModel,
    onEvent: (CatalogSearchResultsEvent) -> Unit,
    selectedBottomItem: MainNavigationTab = MainNavigationTab.Search,
    onBottomItemSelected: (MainNavigationTab) -> Unit = {},
    cartItemCount: Int = 0,
    modifier: Modifier = Modifier,
    snackbarHostState: androidx.compose.material3.SnackbarHostState? = null,
    showQuickCart: Boolean = false,
    // 페이지 분량만 보여 줄 때 true면 목록 끝에 "더 보기" 버튼을 둔다.
    hasMoreProducts: Boolean = false,
) {
    CatalogScreenScaffold(
        selectedBottomItem = selectedBottomItem,
        onBottomItemSelected = onBottomItemSelected,
        cartItemCount = cartItemCount,
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        topBar = {
            CatalogSearchHeader(
                query = uiModel.query,
                onQueryChanged = { onEvent(CatalogSearchResultsEvent.QueryChanged(it)) },
                onSubmit = { onEvent(CatalogSearchResultsEvent.SearchSubmitted) },
                onCancel = { onEvent(CatalogSearchResultsEvent.Cancelled) },
                modifier = Modifier.statusBarsPadding(),
            )
        },
        content = { contentModifier ->
            BoxWithConstraints(contentModifier) {
                val columns = when {
                    maxWidth >= 960.dp -> 4
                    maxWidth >= 600.dp -> 3
                    else -> 2
                }
                Column(Modifier.fillMaxSize()) {
                    // Figma(180:1511)처럼 칩 줄은 가로로 스크롤되어 넘치는 칩이 잘려 보이게 한다.
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = EumSpacing.pageGutter),
                        horizontalArrangement = Arrangement.spacedBy(EumSpacing.x8),
                    ) {
                        items(uiModel.filters) { filter ->
                            CatalogSelectionChip(
                                label = filter,
                                selected = filter == uiModel.selectedFilter,
                                onClick = { onEvent(CatalogSearchResultsEvent.FilterSelected(filter)) },
                            )
                        }
                    }
                    CatalogSearchResultHeader(
                        query = uiModel.query,
                        resultCount = uiModel.resultCount,
                        sortLabel = uiModel.sortLabel,
                        isListLayout = uiModel.isListLayout,
                        onSortClick = { onEvent(CatalogSearchResultsEvent.SortClicked) },
                        onFilterClick = { onEvent(CatalogSearchResultsEvent.FilterClicked) },
                        onLayoutClick = { onEvent(CatalogSearchResultsEvent.LayoutToggled) },
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = EumSpacing.pageGutter, vertical = EumSpacing.x8),
                        verticalArrangement = Arrangement.spacedBy(EumSpacing.x16),
                    ) {
                        if (uiModel.isLoading && uiModel.products.isEmpty()) {
                            item {
                                Column(
                                    Modifier.fillMaxWidth().padding(vertical = EumSpacing.x32),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                        } else if (uiModel.loadFailed) {
                            item {
                                Column(
                                    Modifier.fillMaxWidth().padding(vertical = EumSpacing.x32),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text("검색 결과를 불러오지 못했습니다.", color = MaterialTheme.eumColors.textSecondary)
                                    TextButton(onClick = { onEvent(CatalogSearchResultsEvent.RetryClicked) }) { Text("다시 시도") }
                                }
                            }
                        } else if (uiModel.products.isEmpty()) {
                            item { Text("검색 결과가 없습니다.", Modifier.padding(EumSpacing.x20)) }
                        } else if (uiModel.isListLayout) {
                            items(uiModel.products, key = { it.id }) { product ->
                                CatalogProductRow(
                                    product = product,
                                    highlightQuery = uiModel.query,
                                    onQuickCartClick = if (showQuickCart) {
                                        { onEvent(CatalogSearchResultsEvent.QuickCartClicked(product.id)) }
                                    } else {
                                        null
                                    },
                                    onClick = { onEvent(CatalogSearchResultsEvent.ProductSelected(product.id)) },
                                    onFavoriteClick = { onEvent(CatalogSearchResultsEvent.FavoriteToggled(product.id)) },
                                )
                            }
                        } else {
                            items(uiModel.products.chunked(columns), key = { row -> row.joinToString { it.id } }) { row ->
                                // 같은 행의 카드는 가장 높은 카드에 맞춘다.
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(EumSpacing.x12),
                                    modifier = Modifier.height(IntrinsicSize.Max),
                                ) {
                                    row.forEach { product ->
                                        CatalogProductCard(
                                            product = product,
                                            highlightQuery = uiModel.query,
                                            onClick = { onEvent(CatalogSearchResultsEvent.ProductSelected(product.id)) },
                                            onFavoriteClick = { onEvent(CatalogSearchResultsEvent.FavoriteToggled(product.id)) },
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                            onQuickCartClick = if (showQuickCart) {
                                                { onEvent(CatalogSearchResultsEvent.QuickCartClicked(product.id)) }
                                            } else {
                                                null
                                            },
                                        )
                                    }
                                    if (row.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        if (uiModel.isLoadingMore) {
                            item {
                                Column(
                                    Modifier.fillMaxWidth().padding(vertical = EumSpacing.x16),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                        } else if (uiModel.loadMoreFailed) {
                            item {
                                TextButton(onClick = { onEvent(CatalogSearchResultsEvent.LoadMoreClicked) }) {
                                    Text("검색 결과를 더 불러오지 못했습니다. 다시 시도")
                                }
                            }
                        } else if (hasMoreProducts) {
                            item {
                                CatalogLoadMoreButton(onClick = { onEvent(CatalogSearchResultsEvent.LoadMoreClicked) })
                            }
                        }
                    }
                }
            }
        },
    )
}

// A-06b 결과 헤더 Figma(180:1511): 결과 수는 왼쪽, 정렬·필터·보기 전환은 오른쪽 인라인 버튼이다.
// 정렬 pill은 공용 CatalogProductListControls에 묶여 있어 이 화면에서만 헤더 행을 따로 구성한다.
@Composable
private fun CatalogSearchResultHeader(
    query: String,
    resultCount: Int,
    sortLabel: String,
    isListLayout: Boolean,
    onSortClick: () -> Unit,
    onFilterClick: () -> Unit,
    onLayoutClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = EumSpacing.pageGutter, top = EumSpacing.x20, end = EumSpacing.pageGutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.catalog_search_result_header, query, resultCount),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.eumColors.textSecondary,
        )
        Row(
            modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onSortClick).padding(horizontal = EumSpacing.x4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EumSpacing.x4),
        ) {
            Icon(painterResource(R.drawable.ic_arrow_up_down), null, modifier = Modifier.size(16.dp), tint = MaterialTheme.eumColors.textPrimary)
            Text(sortLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.eumColors.textPrimary)
        }
        Row(
            modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onFilterClick).padding(horizontal = EumSpacing.x4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EumSpacing.x4),
        ) {
            Icon(painterResource(R.drawable.ic_sliders_horizontal), null, modifier = Modifier.size(20.dp), tint = MaterialTheme.eumColors.textPrimary)
            Text(stringResource(R.string.common_filter), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.eumColors.textPrimary)
        }
        IconButton(onClick = onLayoutClick, modifier = Modifier.size(48.dp)) {
            Icon(
                painterResource(if (isListLayout) R.drawable.ic_layout_list else R.drawable.ic_layout_grid),
                contentDescription = stringResource(R.string.catalog_toggle_layout),
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.eumColors.textPrimary,
            )
        }
    }
}

// A-06z 검색 결과 없음 Figma(180:1681): 가운데 안내와 하단 1:1 문의 카드 순서다. 헤더는 기존 CatalogTopBar를 유지한다.
// 인기 검색어 행은 Figma에 없어 제거했고, 인기 검색어 보기 버튼이 같은 동작을 맡는다.
@Composable
fun CatalogSearchEmptyScreen(
    query: String,
    onEvent: (CatalogSearchResultsEvent) -> Unit,
    selectedBottomItem: MainNavigationTab = MainNavigationTab.Search,
    onBottomItemSelected: (MainNavigationTab) -> Unit = {},
    cartItemCount: Int = 0,
    modifier: Modifier = Modifier,
) {
    CatalogScreenScaffold(
        selectedBottomItem = selectedBottomItem,
        onBottomItemSelected = onBottomItemSelected,
        cartItemCount = cartItemCount,
        modifier = modifier,
        topBar = {
            CatalogTopBar(
                title = query,
                onBackClick = { onEvent(CatalogSearchResultsEvent.BackClicked) },
                modifier = Modifier.statusBarsPadding(),
            )
        },
        content = { contentModifier ->
            Column(
                modifier = contentModifier.fillMaxSize().padding(horizontal = EumSpacing.pageGutter),
            ) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(MaterialTheme.eumColors.surfaceSecondary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_search_x),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.eumColors.textSecondary,
                        )
                    }
                    Text(
                        stringResource(R.string.catalog_search_empty_result_title, query),
                        modifier = Modifier.padding(top = EumSpacing.x20),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        stringResource(R.string.catalog_search_empty_result_guide),
                        modifier = Modifier.padding(top = EumSpacing.x8),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.eumColors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    OutlinedButton(
                        onClick = { onEvent(CatalogSearchResultsEvent.PopularSearchClicked) },
                        modifier = Modifier.padding(top = EumSpacing.x24).widthIn(min = 160.dp),
                        shape = RoundedCornerShape(EumRadius.x8),
                    ) {
                        Text(stringResource(R.string.catalog_popular_search_button))
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = EumSpacing.x24)
                        .border(1.dp, MaterialTheme.eumColors.line, RoundedCornerShape(EumRadius.x12))
                        .padding(EumSpacing.x20),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(R.string.catalog_search_inquiry_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        stringResource(R.string.catalog_search_inquiry_card_description),
                        modifier = Modifier.padding(top = EumSpacing.x4),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.eumColors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    EumOutlinedButton(
                        onClick = { onEvent(CatalogSearchResultsEvent.PriceInquiryClicked) },
                        modifier = Modifier.fillMaxWidth().padding(top = EumSpacing.x16),
                    ) {
                        Text(stringResource(R.string.catalog_inquiry_action))
                    }
                }
            }
        },
    )
}
