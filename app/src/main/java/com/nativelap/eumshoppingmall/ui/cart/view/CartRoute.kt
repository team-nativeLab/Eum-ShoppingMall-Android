package com.nativelap.eumshoppingmall.ui.cart.view

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nativelap.eumshoppingmall.R
import com.nativelap.eumshoppingmall.core.model.ShippingPolicyDefaults
import com.nativelap.eumshoppingmall.data.local.CartLine
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.CartItemType
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.CartItemUiModel
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.CartPriceLabels
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.CartScreenEvent
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.CartUiModel
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.CartViewModel
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.FallbackQuantitySaver
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.canChangeOption
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.cartAmountLabel
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.cartAmountSummary
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.cartExpectedPaymentText
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.cartItemId
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.cartProductAmountWon
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.cartUiModelOf
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.withFallbackQuantities
import com.nativelap.eumshoppingmall.ui.catalog.CartEditNotice
import com.nativelap.eumshoppingmall.ui.catalog.CartEditOutcome
import com.nativelap.eumshoppingmall.ui.catalog.cartEditNoticeToShow
import com.nativelap.eumshoppingmall.ui.catalog.cartShippingFeeWon
import com.nativelap.eumshoppingmall.ui.catalog.formatWonLabel
import com.nativelap.eumshoppingmall.ui.catalog.shippingPolicyStatusLabel
import com.nativelap.eumshoppingmall.ui.common.MainNavigationTab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

/**
 * 장바구니 화면. 저장된 줄([savedLines])이 있으면 그것을 보여 준다.
 * 저장 기록이 한 번이라도 있었으면(마지막 줄을 지운 경우 포함) 기본 목록([fallback])은 다시 쓰지 않는다(L3).
 * 수량 변경과 삭제는 저장된 줄에서 [onQuantityChanged]·[onItemsRemoved]로 저장소에 반영한다.
 * 저장 기록이 없을 때만 기본 목록(샘플)을 쓰며, 그 편집은 이 화면 안에서만 유지된다.
 * 선택(체크) 상태는 저장하지 않는다. 재진입하면 주문 가능한 줄은 다시 기본 선택이 된다.
 */
@Composable
fun CartRoute(
    savedLines: List<CartLine>,
    fallback: CartUiModel,
    isLoggedIn: Boolean,
    cartItemCount: Int,
    onTabSelected: (MainNavigationTab) -> Unit,
    onSearchClick: () -> Unit,
    onMenuClick: () -> Unit,
    onCheckoutClick: (selectedItems: List<CartItemUiModel>) -> Unit,
    onLoginClick: () -> Unit,
    // 가격 미표시 줄의 문의 버튼. 상품명을 1:1 문의 제목에 미리 채우도록 넘긴다.
    onPriceInquiryClick: (productName: String) -> Unit,
    onBrowseProductsClick: () -> Unit,
    onOptionChangeClick: (line: CartLine) -> Unit = {},
    onQuantityChanged: suspend (itemId: String, quantity: Int) -> Unit,
    onItemsRemoved: suspend (itemIds: Set<String>) -> Unit,
    onCartLinesRestored: suspend (lines: List<CartLine>) -> Unit,
    // 편집 화면에서 넘어온 안내 결과(C). 장바구니가 한 번 보여 주고 표시를 남긴 뒤 비운다.
    editOutcome: CartEditOutcome? = null,
    onEditOutcomeChange: (CartEditOutcome?) -> Unit = {},
    onEditOutcomeCleared: (serial: Long) -> Unit = {},
) {
    val shippingPolicySnapshot by ShippingPolicyDefaults.state.collectAsStateWithLifecycle()
    val cartViewModel: CartViewModel = koinViewModel()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val priceLabels = CartPriceLabels(
        priceCheck = stringResource(R.string.cart_price_check_needed),
        undisclosedPrice = stringResource(R.string.cart_price_undisclosed_note),
    )
    val freeShippingLabel = stringResource(R.string.checkout_delivery_free)
    val shippingAtOrderLabel = stringResource(R.string.cart_shipping_at_order)
    val deletedMessage = stringResource(R.string.cart_deleted_message)
    val undoLabel = stringResource(R.string.cart_undo)
    val partialAmountTemplate = stringResource(R.string.cart_product_amount_partial)
    val saveFailedMessage = stringResource(R.string.cart_save_failed)
    val editInvalidMessage = stringResource(R.string.cart_option_edit_failed)
    val editSourceMissingMessage = stringResource(R.string.cart_option_edit_source_missing)
    val editSaveFailedMessage = stringResource(R.string.cart_option_edit_save_failed)
    // 같은 결과는 한 번만 띄운다. 띄우기 전에 표시를 남기고, 띄운 뒤 상태를 비워 재진입에서 다시 뜨지 않게 한다(C).
    // at-most-once: 띄우기 전에 shown=true를 저장하고, 비울 때는 표시한 serial과 같을 때만 비운다(S1).
    LaunchedEffect(editOutcome?.serial) {
        val outcome = editOutcome ?: return@LaunchedEffect
        val notice = cartEditNoticeToShow(outcome)
        if (notice == null) {
            onEditOutcomeCleared(outcome.serial)
            return@LaunchedEffect
        }
        onEditOutcomeChange(outcome.markedShown())
        snackbarHostState.showSnackbar(
            message = when (notice) {
                CartEditNotice.InvalidEdit -> editInvalidMessage
                CartEditNotice.SourceMissing -> editSourceMissingMessage
                CartEditNotice.SaveFailed -> editSaveFailedMessage
            },
        )
        onEditOutcomeCleared(outcome.serial)
    }

    val hasSavedLines = savedLines.isNotEmpty()
    // 저장 기록이 한 번이라도 있었는지 기억한다. 이후 빈 목록이어도 샘플이 다시 나오지 않는다.
    var hadSavedLines by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(hasSavedLines) {
        if (hasSavedLines) hadSavedLines = true
    }
    val isSavedMode = hasSavedLines || hadSavedLines

    // 기본 목록의 로컬 편집. 저장 기록이 있으면 쓰이지 않는다.
    var fallbackItems by remember(fallback) { mutableStateOf(fallback.items) }
    // 샘플 줄의 수량 변경. 탭을 떠났다 돌아와도 유지되도록 저장 가능한 상태에 둔다(F2). 저장된 줄은 저장소가 보관한다.
    var fallbackQuantities by rememberSaveable(stateSaver = FallbackQuantitySaver) { mutableStateOf(emptyMap<String, Int>()) }
    // 선택 상태는 항목 id별 덮어쓰기로만 둔다. 재진입하면 비어 있으므로 기본 선택으로 돌아간다.
    var selectionOverrides by remember { mutableStateOf(emptyMap<String, Boolean>()) }
    // 수량 저장 중인 줄 id. 쓰기가 끝날 때까지 그 줄의 스테퍼를 잠근다(L1).
    var quantityLockIds by remember { mutableStateOf(emptySet<String>()) }

    val baseItems = if (isSavedMode) {
        cartUiModelOf(savedLines, priceLabels) { CartUiModel() }.items
    } else {
        fallbackItems.withFallbackQuantities(fallbackQuantities, priceLabels)
    }
    // 가격 미표시 상품은 주문 선택에서 항상 제외한다. 선택 덮어쓰기는 주문 가능한 줄에만 적용된다.
    val items = baseItems.map { item ->
        val isSelected = item.type == CartItemType.Orderable && (selectionOverrides[item.id] ?: item.isSelected)
        item.copy(isSelected = isSelected)
    }

    val productWon = cartProductAmountWon(items)
    // 배송비는 선택한 상품금액 합계 기준 규칙에서 구한다(F1). 선택이 없거나 금액을 모르면 주문 단계에서 계산한다.
    val shippingWon = productWon?.takeIf { total -> total > 0L }?.let { total -> cartShippingFeeWon(total, shippingPolicySnapshot) }
    val expectedWon = if (productWon != null && shippingWon != null) {
        try {
            Math.addExact(productWon, shippingWon)
        } catch (exception: ArithmeticException) {
            null
        }
    } else {
        null
    }
    val summaryUiModel = CartUiModel(
        items = items,
        productAmountLabel = cartAmountLabel(
            summary = cartAmountSummary(items),
            priceCheck = priceLabels.priceCheck,
            partialTemplate = partialAmountTemplate,
            formatWon = ::formatWonLabel,
        ),
        shippingFeeLabel = when (shippingWon) {
            null -> shippingPolicyStatusLabel(shippingPolicySnapshot).ifBlank { shippingAtOrderLabel }
            0L -> freeShippingLabel
            else -> formatWonLabel(shippingWon)
        },
        expectedPaymentLabel = cartExpectedPaymentText(
            productWon = productWon,
            shippingWon = shippingWon,
            priceCheck = priceLabels.priceCheck,
            shippingAtOrder = shippingAtOrderLabel,
            formatWon = ::formatWonLabel,
        ),
        expectedPaymentWon = expectedWon,
    )

    // 저장소 쓰기는 화면 밖에서도 끝나야 하므로 scope로 실행한다. 잠금은 쓰기가 끝나는 즉시 풀고, 실패는 안내로만 알린다.
    fun saveChange(lockedItemId: String?, block: suspend () -> Unit) {
        if (lockedItemId != null) quantityLockIds = quantityLockIds + lockedItemId
        scope.launch {
            var failed = false
            try {
                block()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                failed = true
            } finally {
                if (lockedItemId != null) quantityLockIds = quantityLockIds - lockedItemId
            }
            if (failed) snackbarHostState.showSnackbar(message = saveFailedMessage)
        }
    }

    // 삭제하면 "삭제했어요 / 실행 취소" 안내를 띄운다. 실행 취소는 지운 줄을 그대로 다시 넣는다(화면을 떠나면 취소할 수 없다).
    fun removeItems(itemIds: Set<String>) {
        if (itemIds.isEmpty()) return
        if (isSavedMode) {
            val removedLines = savedLines.filter { line -> line.cartItemId() in itemIds }
            saveChange(lockedItemId = null) { onItemsRemoved(itemIds) }
            scope.launch {
                val result = snackbarHostState.showSnackbar(message = deletedMessage, actionLabel = undoLabel, duration = SnackbarDuration.Short)
                if (result == SnackbarResult.ActionPerformed) {
                    saveChange(lockedItemId = null) { onCartLinesRestored(removedLines) }
                }
            }
        } else {
            val removedItems = fallbackItems.filter { item -> item.id in itemIds }
            fallbackItems = fallbackItems.filterNot { item -> item.id in itemIds }
            scope.launch {
                val result = snackbarHostState.showSnackbar(message = deletedMessage, actionLabel = undoLabel, duration = SnackbarDuration.Short)
                if (result == SnackbarResult.ActionPerformed) {
                    fallbackItems = fallbackItems + removedItems.filterNot { item -> fallbackItems.any { it.id == item.id } }
                }
            }
        }
    }

    fun changeQuantity(itemId: String, quantity: Int) {
        val safeQuantity = quantity.coerceAtLeast(1)
        if (isSavedMode) {
            if (itemId in quantityLockIds) return
            saveChange(lockedItemId = itemId) { onQuantityChanged(itemId, safeQuantity) }
        } else {
            fallbackQuantities = fallbackQuantities + (itemId to safeQuantity)
        }
    }

    CartScreen(
        uiModel = summaryUiModel,
        isLoggedIn = isLoggedIn,
        cartItemCount = cartItemCount,
        snackbarHostState = snackbarHostState,
        quantityLockedItemIds = quantityLockIds,
        shippingPolicySnapshot = shippingPolicySnapshot,
        onEvent = { event ->
            when (event) {
                CartScreenEvent.MenuClicked -> onMenuClick()

                CartScreenEvent.SearchClicked -> onSearchClick()

                is CartScreenEvent.BottomTabSelected -> onTabSelected(event.tab)

                is CartScreenEvent.SelectAllChanged -> {
                    selectionOverrides = selectionOverrides + items
                        .filter(::isSelectable)
                        .associate { item -> item.id to event.isSelected }
                }

                is CartScreenEvent.ItemSelectionChanged -> {
                    selectionOverrides = selectionOverrides + (event.itemId to event.isSelected)
                }

                CartScreenEvent.DeleteSelectedClicked -> {
                    removeItems(items.filter { item -> item.type == CartItemType.Orderable && item.isSelected }.map { it.id }.toSet())
                }

                is CartScreenEvent.ItemRemoved -> removeItems(setOf(event.itemId))

                is CartScreenEvent.QuantityChanged -> changeQuantity(event.itemId, event.quantity)

                is CartScreenEvent.PriceInquiryClicked -> {
                    items.firstOrNull { item -> item.id == event.itemId && item.type == CartItemType.PriceUndisclosed }
                        ?.let { item -> onPriceInquiryClick(item.name) }
                }

                CartScreenEvent.BrowseProductsClicked -> onBrowseProductsClick()

                CartScreenEvent.ShippingPolicyRetryClicked -> {
                    cartViewModel.retryShippingPolicy()
                }

                CartScreenEvent.CheckoutClicked -> {
                    // 주문 대상은 화면에서 선택된 주문 가능한 줄이다. 선택이 없으면 이동하지 않는다.
                    val selectedItems = items.filter { item -> isSelectable(item) && item.isSelected }
                    if (selectedItems.isNotEmpty()) onCheckoutClick(selectedItems)
                }

                CartScreenEvent.LoginClicked -> onLoginClick()

                // 샘플(폴백) 줄은 상품 ID가 없어 열 수 없다. 저장된 줄만 그 상품의 옵션을 고르는 화면으로 보낸다.
                is CartScreenEvent.OptionChangeClicked -> {
                    // 버튼 노출과 같은 판정(canChangeOption)을 쓴다. 샘플(폴백) 줄은 savedLines에 없어 열리지 않는다.
                    val canChange = items.firstOrNull { item -> item.id == event.itemId }?.canChangeOption() == true
                    if (canChange) {
                        savedLines
                            .firstOrNull { line -> line.cartItemId() == event.itemId }
                            ?.let(onOptionChangeClick)
                    }
                }
            }
        },
    )
}

private fun isSelectable(item: CartItemUiModel): Boolean = item.type == CartItemType.Orderable && !item.isSoldOut

// 주문 대상은 선택된 주문 가능한 줄이다. 품절·가격 미표시 상품은 선택돼 있어도 제외한다.
internal fun orderedCartLineIds(items: List<CartItemUiModel>): List<String> = items.filter { item -> isSelectable(item) && item.isSelected }.map { item -> item.id }
