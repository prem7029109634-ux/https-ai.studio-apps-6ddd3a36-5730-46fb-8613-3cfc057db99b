package com.example.data.repository

import com.example.data.local.BazarDao
import com.example.data.local.CartItemEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.OrderEntity
import com.example.data.local.ProductEntity
import kotlinx.coroutines.flow.Flow

/**
 * Clean persistence contract allowing local Room storage today and a seamless
 * remote/Firebase Firestore implementation later without touching ViewModels or UI.
 */
interface BazarDataSource {
    fun observeProducts(): Flow<List<ProductEntity>>
    suspend fun getProductCount(): Int
    suspend fun getProductById(id: String): ProductEntity?
    suspend fun upsertProduct(product: ProductEntity)
    suspend fun insertProducts(products: List<ProductEntity>)
    suspend fun updateProductStock(id: String, inStock: Boolean)
    suspend fun deleteProduct(id: String)

    fun observeCartItems(): Flow<List<CartItemEntity>>
    suspend fun getCartItem(productId: String): CartItemEntity?
    suspend fun upsertCartItem(item: CartItemEntity)
    suspend fun deleteCartItem(productId: String)
    suspend fun clearCart()

    fun observeOrders(): Flow<List<OrderEntity>>
    suspend fun insertOrder(order: OrderEntity): Long
    suspend fun updateOrderStatus(orderId: Int, statusKey: String, statusBn: String)

    fun observeNotifications(): Flow<List<NotificationEntity>>
    suspend fun getNotificationCount(): Int
    suspend fun insertNotification(notification: NotificationEntity)
    suspend fun insertNotifications(notifications: List<NotificationEntity>)
    suspend fun markNotificationRead(id: Int)
    suspend fun markAllNotificationsRead()
    suspend fun deleteNotification(id: Int)
}

class RoomBazarDataSource(private val dao: BazarDao) : BazarDataSource {
    override fun observeProducts(): Flow<List<ProductEntity>> = dao.observeProducts()
    override suspend fun getProductCount(): Int = dao.getProductCount()
    override suspend fun getProductById(id: String): ProductEntity? = dao.getProductById(id)
    override suspend fun upsertProduct(product: ProductEntity) = dao.upsertProduct(product)
    override suspend fun insertProducts(products: List<ProductEntity>) = dao.insertProducts(products)
    override suspend fun updateProductStock(id: String, inStock: Boolean) =
        dao.updateProductStock(id, inStock)
    override suspend fun deleteProduct(id: String) = dao.deleteProduct(id)

    override fun observeCartItems(): Flow<List<CartItemEntity>> = dao.observeCartItems()
    override suspend fun getCartItem(productId: String): CartItemEntity? = dao.getCartItem(productId)
    override suspend fun upsertCartItem(item: CartItemEntity) = dao.upsertCartItem(item)
    override suspend fun deleteCartItem(productId: String) = dao.deleteCartItem(productId)
    override suspend fun clearCart() = dao.clearCart()

    override fun observeOrders(): Flow<List<OrderEntity>> = dao.observeOrders()
    override suspend fun insertOrder(order: OrderEntity): Long = dao.insertOrder(order)
    override suspend fun updateOrderStatus(orderId: Int, statusKey: String, statusBn: String) =
        dao.updateOrderStatus(orderId, statusKey, statusBn)

    override fun observeNotifications(): Flow<List<NotificationEntity>> = dao.observeNotifications()
    override suspend fun getNotificationCount(): Int = dao.getNotificationCount()
    override suspend fun insertNotification(notification: NotificationEntity) =
        dao.insertNotification(notification)
    override suspend fun insertNotifications(notifications: List<NotificationEntity>) =
        dao.insertNotifications(notifications)
    override suspend fun markNotificationRead(id: Int) = dao.markNotificationRead(id)
    override suspend fun markAllNotificationsRead() = dao.markAllNotificationsRead()
    override suspend fun deleteNotification(id: Int) = dao.deleteNotification(id)
}
