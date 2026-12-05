package com.pierreduchemin.smsforward.data

data class SimModel(
    val subscriptionId: Int,
    val simSlotIndex: Int,
    val displayName: String,
)
