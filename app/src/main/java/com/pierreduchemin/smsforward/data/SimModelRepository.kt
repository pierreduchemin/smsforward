package com.pierreduchemin.smsforward.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SubscriptionManager
import android.util.Log
import androidx.core.content.ContextCompat

object SimModelRepository {

    private val TAG by lazy { SimModelRepository::class.java.simpleName }

    fun getActiveSimModels(context: Context): List<SimModel> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1) {
            return emptyList()
        }
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return emptyList()
        }

        val subscriptionManager =
            context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
        if (subscriptionManager == null) {
            Log.e(TAG, "SubscriptionManager is not available")
            return emptyList()
        }

        return try {
            subscriptionManager.activeSubscriptionInfoList
                ?.sortedBy { it.simSlotIndex }
                ?.map {
                    SimModel(
                        subscriptionId = it.subscriptionId,
                        simSlotIndex = it.simSlotIndex,
                        displayName = it.displayName.toString(),
                    )
                }
                .orEmpty()
        } catch (e: SecurityException) {
            Log.e(TAG, "Unable to read active SIM subscriptions", e)
            emptyList()
        }
    }

    fun hasMultipleActiveSims(context: Context): Boolean =
        getActiveSimModels(context).size > 1
}
