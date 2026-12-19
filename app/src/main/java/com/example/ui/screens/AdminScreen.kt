package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.RemoveShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.remote.FirestoreOrder
import com.example.data.model.GroceryCategory
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.ui.components.BengaliSearchBar
import com.example.ui.components.EmptyStateView
import com.example.util.formatBengaliDateTime
import com.example.util.formatBengaliDiscount
import com.example.util.formatBengaliRating
import com.example.util.formatTaka
import com.example.util.toBengaliString
import com.example.viewmodel.BazarUiState

@Composable
fun AdminScreen(
    uiState: BazarUiState,
    onSaveProduct: (Product, Boolean) -> Unit,
    onToggleStock: (Product, Boolean) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onUpdateOrderStatus: (FirestoreOrder, OrderStatus) -> Unit,
    onLockPanel: () -> Unit,
    onChangePin: (String, String, String) -> String?,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var productSearch by remember { mutableStateOf("") }
    var productCategoryFilter by remember { mutableStateOf<GroceryCategory?>(null) }
    var orderStatusFilter by remember { mutableStateOf<OrderStatus?>(null) }

    var showEditor by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var pendingDeleteProduct by remember { mutableStateOf<Product?>(null) }

    val filteredAdminProducts = remember(uiState.products, productSearch, productCategoryFilter) {
        val q = productSearch.trim().lowercase()
        uiState.products.filter { product ->
            val catOk = productCategoryFilter == null || product.category == productCategoryFilter
            val queryOk = q.isEmpty() ||
                product.nameBn.lowercase().contains(q) ||
                product.category.titleBn.lowercase().contains(q) ||
                product.category.shortBn.lowercase().contains(q)
            catOk && queryOk
        }
    }

    val filteredOrders = remember(uiState.orders, orderStatusFilter) {
        if (orderStatusFilter == null) uiState.orders
        else uiState.orders.filter { OrderStatus.fromKey(it.statusKey) == orderStatusFilter }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (selectedTab == 1) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingProduct = null
                        showEditor = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.admin_add_product_fab)) },
                    modifier = Modifier.testTag("admin_add_product_fab")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Admin Header + Tabs
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.admin_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.admin_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showChangePinDialog = true },
                            modifier = Modifier.testTag("admin_change_pin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = stringResource(R.string.admin_change_pin_button),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onLockPanel,
                            modifier = Modifier.testTag("admin_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = stringResource(R.string.admin_lock_button),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text(stringResource(R.string.admin_tab_overview)) },
                            modifier = Modifier.testTag("admin_tab_overview")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = {
                                Text(
                                    "${stringResource(R.string.admin_tab_products)} (${uiState.products.size.toBengaliString()})"
                                )
                            },
                            modifier = Modifier.testTag("admin_tab_products")
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = {
                                Text(
                                    "${stringResource(R.string.admin_tab_orders)} (${uiState.orders.size.toBengaliString()})"
                                )
                            },
                            modifier = Modifier.testTag("admin_tab_orders")
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> AdminOverviewTab(
                    uiState = uiState,
                    onToggleStock = onToggleStock,
                    onOpenProductsTab = { selectedTab = 1 },
                    onOpenOrdersTab = { selectedTab = 2 }
                )

                1 -> AdminProductsTab(
                    products = filteredAdminProducts,
                    searchQuery = productSearch,
                    selectedCategory = productCategoryFilter,
                    onSearchChange = { productSearch = it },
                    onCategoryChange = { productCategoryFilter = it },
                    onEdit = { product ->
                        editingProduct = product
                        showEditor = true
                    },
                    onDeleteRequest = { pendingDeleteProduct = it },
                    onToggleStock = onToggleStock
                )

                2 -> AdminOrdersTab(
                    orders = filteredOrders,
                    statusFilter = orderStatusFilter,
                    onStatusFilterChange = { orderStatusFilter = it },
                    onUpdateStatus = onUpdateOrderStatus
                )
            }
        }
    }

    if (showEditor) {
        AdminProductEditorSheet(
            existingProduct = editingProduct,
            onDismiss = { showEditor = false },
            onSave = onSaveProduct
        )
    }

    if (showChangePinDialog) {
        ChangeAdminPinDialog(
            onDismiss = { showChangePinDialog = false },
            onSubmit = { current, next, confirm ->
                val error = onChangePin(current, next, confirm)
                if (error == null) {
                    showChangePinDialog = false
                }
                error
            }
        )
    }

    pendingDeleteProduct?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProduct = null },
            title = { Text("পণ্যটি মুছে ফেলবেন?") },
            text = {
                Text("\"${target.nameBn}\" মুর্শিদাবাদ বাজারের তালিকা থেকে স্থায়ীভাবে মুছে ফেলা হবে।")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteProduct(target)
                        pendingDeleteProduct = null
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("admin_confirm_delete_button")
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProduct = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun AdminOverviewTab(
    uiState: BazarUiState,
    onToggleStock: (Product, Boolean) -> Unit,
    onOpenProductsTab: () -> Unit,
    onOpenOrdersTab: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!uiState.isCloudAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.admin_cloud_readonly_notice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
        // 2x2 Summary KPI Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AdminStatCard(
                    icon = Icons.Rounded.Payments,
                    label = stringResource(R.string.admin_metric_sales),
                    value = formatTaka(uiState.totalSales),
                    tint = MaterialTheme.colorScheme.primary,
                    container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f)
                )
                AdminStatCard(
                    icon = Icons.Rounded.ReceiptLong,
                    label = stringResource(R.string.admin_metric_orders),
                    value = "${uiState.totalOrderCount.toBengaliString()} টি",
                    tint = MaterialTheme.colorScheme.secondary,
                    container = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AdminStatCard(
                    icon = Icons.Rounded.Inventory2,
                    label = stringResource(R.string.stock_in),
                    value = "${uiState.inStockCount.toBengaliString()} টি",
                    tint = MaterialTheme.colorScheme.primary,
                    container = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.weight(1f)
                )
                AdminStatCard(
                    icon = Icons.Rounded.RemoveShoppingCart,
                    label = stringResource(R.string.stock_out),
                    value = "${uiState.outOfStockCount.toBengaliString()} টি",
                    tint = MaterialTheme.colorScheme.error,
                    container = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Order Status Summary Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "অর্ডার অবস্থার সারসংক্ষেপ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = onOpenOrdersTab) {
                            Text("সব অর্ডার")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OrderStatus.entries.forEach { status ->
                            val count = uiState.countOrdersByStatus(status)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = statusContainerColor(status),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = count.toBengaliString(),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = statusContentColor(status)
                                    )
                                    Text(
                                        text = status.labelBn,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = statusContentColor(status)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Store Availability Controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "দ্রুত স্টক নিয়ন্ত্রণ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onOpenProductsTab) {
                    Text("পণ্য সম্পাদনা")
                }
            }
        }

        items(uiState.products, key = { "ctrl_${it.id}" }) { product ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(product.imageRes),
                        contentDescription = product.nameBn,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .alpha(if (product.inStock) 1f else 0.45f)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.nameBn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${product.category.shortBn} • ${formatTaka(product.price)} (${product.unitBn})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (product.inStock) "স্টকে আছে" else "শেষ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (product.inStock) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                    Switch(
                        checked = product.inStock,
                        onCheckedChange = { onToggleStock(product, it) },
                        modifier = Modifier.testTag("overview_stock_${product.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminProductsTab(
    products: List<Product>,
    searchQuery: String,
    selectedCategory: GroceryCategory?,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (GroceryCategory?) -> Unit,
    onEdit: (Product) -> Unit,
    onDeleteRequest: (Product) -> Unit,
    onToggleStock: (Product, Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(top = 10.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BengaliSearchBar(
                query = searchQuery,
                onQueryChange = onSearchChange,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onCategoryChange(null) },
                        label = { Text("সব পণ্য") }
                    )
                }
                items(GroceryCategory.entries, key = { it.id }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onCategoryChange(cat) },
                        label = { Text(cat.shortBn) }
                    )
                }
            }
        }

        if (products.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Storefront,
                title = "কোনো পণ্য পাওয়া যায়নি",
                subtitle = "নিচের \"নতুন পণ্য\" বাটনে ট্যাপ করে মুর্শিদাবাদ বাজারে পণ্য যোগ করুন।"
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(products, key = { it.id }) { product ->
                    AdminProductRowCard(
                        product = product,
                        onEdit = { onEdit(product) },
                        onDelete = { onDeleteRequest(product) },
                        onToggleStock = { onToggleStock(product, it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminProductRowCard(
    product: Product,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleStock: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(product.imageRes),
                    contentDescription = product.nameBn,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .alpha(if (product.inStock) 1f else 0.45f)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = product.nameBn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${product.category.shortBn} • ${product.unitBn}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color(0xFFB57B00),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = formatBengaliRating(product.rating),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = formatTaka(product.price),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (product.originalPrice > product.price) {
                            Text(
                                text = formatTaka(product.originalPrice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                            Text(
                                text = formatBengaliDiscount(product.discountPercent),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Switch(
                        checked = product.inStock,
                        onCheckedChange = onToggleStock,
                        modifier = Modifier.testTag("admin_stock_${product.id}")
                    )
                    Text(
                        text = if (product.inStock) "স্টকে আছে" else "স্টক শেষ",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (product.inStock) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("admin_edit_${product.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "সম্পাদনা",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("admin_delete_${product.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "মুছুন",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOrdersTab(
    orders: List<FirestoreOrder>,
    statusFilter: OrderStatus?,
    onStatusFilterChange: (OrderStatus?) -> Unit,
    onUpdateStatus: (FirestoreOrder, OrderStatus) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { onStatusFilterChange(null) },
                    label = { Text("সব অর্ডার") }
                )
            }
            items(OrderStatus.entries, key = { it.key }) { status ->
                FilterChip(
                    selected = statusFilter == status,
                    onClick = { onStatusFilterChange(status) },
                    label = { Text(status.labelBn) }
                )
            }
        }

        if (orders.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.ReceiptLong,
                title = "কোনো অর্ডার নেই",
                subtitle = "গ্রাহক কার্ট থেকে অর্ডার করলে তা এখানে সঙ্গে সঙ্গে চলে আসবে।"
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(orders, key = { it.id }) { order ->
                    AdminOrderCard(
                        order = order,
                        onUpdateStatus = { newStatus -> onUpdateStatus(order, newStatus) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminOrderCard(
    order: FirestoreOrder,
    onUpdateStatus: (OrderStatus) -> Unit
) {
    val currentStatus = OrderStatus.fromKey(order.statusKey)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "অর্ডার #${order.orderCodeBn}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatBengaliDateTime(order.createdAtMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusContainerColor(currentStatus)
                ) {
                    Text(
                        text = currentStatus.labelBn,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusContentColor(currentStatus),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Customer details block
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = order.customerNameBn,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${order.customerPhone} • ${order.areaNameBn} (${order.addressNote})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = order.itemsSummaryBn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.paymentMethodBn,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "মোট: ${formatTaka(order.totalAmountInt)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Text(
                text = "স্ট্যাটাস আপডেট করুন:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OrderStatus.entries.forEach { status ->
                    FilterChip(
                        selected = currentStatus == status,
                        onClick = { onUpdateStatus(status) },
                        label = {
                            Text(
                                text = status.labelBn,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = statusContainerColor(status),
                            selectedLabelColor = statusContentColor(status)
                        ),
                        modifier = Modifier.testTag("order_${order.id}_status_${status.key.lowercase()}")
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun statusContainerColor(status: OrderStatus): Color = when (status) {
    OrderStatus.NEW -> MaterialTheme.colorScheme.secondaryContainer
    OrderStatus.PACKING -> MaterialTheme.colorScheme.tertiaryContainer
    OrderStatus.DELIVERING -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    OrderStatus.COMPLETED -> MaterialTheme.colorScheme.primary
}

@Composable
private fun statusContentColor(status: OrderStatus): Color = when (status) {
    OrderStatus.NEW -> MaterialTheme.colorScheme.onSecondaryContainer
    OrderStatus.PACKING -> MaterialTheme.colorScheme.onTertiaryContainer
    OrderStatus.DELIVERING -> MaterialTheme.colorScheme.onPrimaryContainer
    OrderStatus.COMPLETED -> MaterialTheme.colorScheme.onPrimary
}

@Composable
private fun ChangeAdminPinDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String) -> String?
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorBn by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.admin_change_pin_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = {
                        currentPin = it.filter { ch -> ch.isDigit() }.take(4)
                        errorBn = null
                    },
                    label = { Text(stringResource(R.string.admin_current_pin_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pin_current_input")
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = {
                        newPin = it.filter { ch -> ch.isDigit() }.take(4)
                        errorBn = null
                    },
                    label = { Text(stringResource(R.string.admin_new_pin_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pin_new_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.filter { ch -> ch.isDigit() }.take(4)
                        errorBn = null
                    },
                    label = { Text(stringResource(R.string.admin_confirm_pin_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pin_confirm_input")
                )
                if (errorBn != null) {
                    Text(
                        text = errorBn.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { errorBn = onSubmit(currentPin, newPin, confirmPin) },
                modifier = Modifier.testTag("change_pin_save_button")
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

