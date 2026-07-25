package com.example.buynow.data.model

import com.example.buynow.data.local.room.ProductEntity

data class Order(
    var userId : String ?= null,
    val orderId: String? = null,
    val location: String = "",
    val phoneNumber: String = "",
    val totalPrice: Int = 0,
    val items: List<ProductEntity> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    var paid: Boolean ?= false
)