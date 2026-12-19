package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.ProductImageCatalog
import com.example.data.model.GroceryCategory
import com.example.data.model.Product
import com.example.util.formatBengaliDiscount
import com.example.util.formatBengaliRating
import com.example.util.formatTaka
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminProductEditorSheet(
    existingProduct: Product?,
    onDismiss: () -> Unit,
    onSave: (Product, Boolean) -> Unit
) {
    val isNew = existingProduct == null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var nameBn by remember(existingProduct?.id) { mutableStateOf(existingProduct?.nameBn.orEmpty()) }
    var category by remember(existingProduct?.id) {
        mutableStateOf(existingProduct?.category ?: GroceryCategory.FISH)
    }
    var unitBn by remember(existingProduct?.id) {
        mutableStateOf(existingProduct?.unitBn ?: "৫০০ গ্রাম")
    }
    var priceText by remember(existingProduct?.id) {
        mutableStateOf(existingProduct?.price?.toString().orEmpty())
    }
    var discountText by remember(existingProduct?.id) {
        mutableStateOf(existingProduct?.discountPercent?.toString() ?: "10")
    }
    var rating by remember(existingProduct?.id) {
        mutableFloatStateOf(existingProduct?.rating ?: 4.8f)
    }
    var sourceBn by remember(existingProduct?.id) {
        mutableStateOf(existingProduct?.sourceBn ?: "মুর্শিদাবাদের স্থানীয় বাজার")
    }
    var descriptionBn by remember(existingProduct?.id) {
        mutableStateOf(existingProduct?.descriptionBn.orEmpty())
    }
    var inStock by remember(existingProduct?.id) {
        mutableStateOf(existingProduct?.inStock ?: true)
    }
    var imageKey by remember(existingProduct?.id) {
        mutableStateOf(
            existingProduct?.imageKey ?: ProductImageCatalog.defaultKeyForCategory(category.id)
        )
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedPrice = priceText.trim().toIntOrNull() ?: 0
    val parsedDiscount = (discountText.trim().toIntOrNull() ?: 0).coerceIn(0, 70)
    val computedOriginalPrice = if (parsedPrice > 0 && parsedDiscount > 0) {
        ((parsedPrice * 100.0) / (100.0 - parsedDiscount)).roundToInt().coerceAtLeast(parsedPrice)
    } else {
        parsedPrice
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isNew) {
                    stringResource(R.string.admin_add_product_title)
                } else {
                    stringResource(R.string.admin_edit_product_title)
                },
                style = MaterialTheme.typography.headlineSmall
            )

            // Product name
            OutlinedTextField(
                value = nameBn,
                onValueChange = {
                    nameBn = it
                    validationError = null
                },
                label = { Text(stringResource(R.string.admin_field_name)) },
                placeholder = { Text("যেমন: তাজা কাতলা মাছ (গাদা)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_product_name_input")
            )

            // Category chips (Strictly 4 grocery categories)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.admin_field_category),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GroceryCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                val currentImgCat = ProductImageCatalog.options
                                    .find { it.key == imageKey }?.categoryId
                                if (currentImgCat != cat.id) {
                                    imageKey = ProductImageCatalog.defaultKeyForCategory(cat.id)
                                }
                            },
                            label = { Text("${cat.shortBn} (${cat.titleBn})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("admin_cat_${cat.id}")
                        )
                    }
                }
            }

            // Unit/Weight
            OutlinedTextField(
                value = unitBn,
                onValueChange = { unitBn = it },
                label = { Text(stringResource(R.string.admin_field_unit)) },
                placeholder = { Text("যেমন: ৫০০ গ্রাম / ১ কেজি / ১ লিটার") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_product_unit_input")
            )

            // Price & Discount % row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input ->
                        priceText = input.filter { it.isDigit() }
                        validationError = null
                    },
                    label = { Text(stringResource(R.string.admin_field_price)) },
                    placeholder = { Text("340") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_product_price_input")
                )
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { input ->
                        discountText = input.filter { it.isDigit() }.take(2)
                    },
                    label = { Text(stringResource(R.string.admin_field_discount)) },
                    placeholder = { Text("15") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_product_discount_input")
                )
            }

            // Live MRP & discount preview pill
            if (parsedPrice > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "মূল্য প্রিভিউ:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = formatTaka(parsedPrice),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (parsedDiscount > 0) {
                            Text(
                                text = formatTaka(computedOriginalPrice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textDecoration = TextDecoration.LineThrough
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondary
                            ) {
                                Text(
                                    text = formatBengaliDiscount(parsedDiscount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Unique Image Picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.admin_field_image),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                val orderedOptions = remember(category) {
                    val matching = ProductImageCatalog.options.filter { it.categoryId == category.id }
                    val others = ProductImageCatalog.options.filter { it.categoryId != category.id }
                    matching + others
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(orderedOptions, key = { it.key }) { option ->
                        val isSelected = option.key == imageKey
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .width(102.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { imageKey = option.key }
                                .testTag("admin_img_${option.key}")
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(72.dp)
                                ) {
                                    Image(
                                        painter = painterResource(option.resId),
                                        contentDescription = option.labelBn,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.28f))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(20.dp)
                                                    .background(
                                                        MaterialTheme.colorScheme.primary,
                                                        CircleShape
                                                    )
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = option.labelBn,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Realistic Rating Selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "রেটিং নির্বাচন করুন",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4.6f, 4.7f, 4.8f, 4.9f).forEach { candidate ->
                        FilterChip(
                            selected = rating == candidate,
                            onClick = { rating = candidate },
                            label = { Text("★ ${formatBengaliRating(candidate)}") }
                        )
                    }
                }
            }

            // Source & Description
            OutlinedTextField(
                value = sourceBn,
                onValueChange = { sourceBn = it },
                label = { Text(stringResource(R.string.admin_field_source)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = descriptionBn,
                onValueChange = { descriptionBn = it },
                label = { Text(stringResource(R.string.admin_field_description)) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Stock Toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (inStock) {
                                stringResource(R.string.stock_in)
                            } else {
                                stringResource(R.string.stock_out)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (inStock) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                        Text(
                            text = if (inStock) {
                                "গ্রাহকরা এই পণ্যটি কার্টে যোগ করতে পারবেন"
                            } else {
                                "দোকানে 'স্টক শেষ' হিসেবে দেখাবে"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = inStock,
                        onCheckedChange = { inStock = it },
                        modifier = Modifier.testTag("admin_product_stock_switch")
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val trimmedName = nameBn.trim()
                    val trimmedUnit = unitBn.trim().ifBlank { "৫০০ গ্রাম" }
                    when {
                        trimmedName.isEmpty() -> {
                            validationError = "অনুগ্রহ করে পণ্যের নাম লিখুন।"
                        }
                        parsedPrice <= 0 -> {
                            validationError = "অনুগ্রহ করে সঠিক বিক্রয় মূল্য (₹) লিখুন।"
                        }
                        else -> {
                            val newId = existingProduct?.id
                                ?: "${category.id}_${UUID.randomUUID().toString().take(8)}"
                            val saved = Product(
                                id = newId,
                                nameBn = trimmedName,
                                category = category,
                                unitBn = trimmedUnit,
                                price = parsedPrice,
                                originalPrice = computedOriginalPrice,
                                descriptionBn = descriptionBn.trim().ifBlank {
                                    "মুর্শিদাবাদের তাজা ও যাচাইকৃত ${category.titleBn}।"
                                },
                                sourceBn = sourceBn.trim().ifBlank { "মুর্শিদাবাদের স্থানীয় বাজার" },
                                freshnessNoteBn = existingProduct?.freshnessNoteBn
                                    ?: "১০০% তাজা ও স্বাস্থ্যসম্মত সরবরাহ",
                                badgeBn = if (parsedDiscount >= 15) "বিশেষ ছাড়" else existingProduct?.badgeBn,
                                rating = rating,
                                inStock = inStock,
                                isPopular = existingProduct?.isPopular ?: false,
                                isTodayDeal = existingProduct?.isTodayDeal ?: (parsedDiscount >= 15),
                                cutOptionsBn = existingProduct?.cutOptionsBn.orEmpty(),
                                imageKey = imageKey,
                                imageRes = ProductImageCatalog.resolve(imageKey, category.id)
                            )
                            onSave(saved, isNew)
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_save_product_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Save,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isNew) "নতুন পণ্য সংরক্ষণ করুন" else "পরিবর্তন সংরক্ষণ করুন",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
