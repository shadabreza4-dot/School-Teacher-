package com.example.data

import android.net.Uri

object OwnerPaymentConfig {
    const val ACCOUNT_NAME = "Shadab Reza"
    const val UPI_ID = "8709231691@okbizaxis"
    const val DEFAULT_AMOUNT_INR = 199
    const val VALIDITY_DAYS = 30
    const val THIRTY_DAYS_MILLIS = 30L * 24L * 60L * 60L * 1000L
}

// Replaceable abstraction so future Razorpay / PhonePe / Google Play Billing SDKs can swap in cleanly.
interface PaymentGateway {
    fun buildDeepLinkUri(amountInr: Int, note: String): Uri
}

class OwnerUpiQrPaymentGateway : PaymentGateway {
    override fun buildDeepLinkUri(amountInr: Int, note: String): Uri {
        return Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", OwnerPaymentConfig.UPI_ID)
            .appendQueryParameter("pn", OwnerPaymentConfig.ACCOUNT_NAME)
            .appendQueryParameter("am", amountInr.toString())
            .appendQueryParameter("cu", "INR")
            .appendQueryParameter("tn", note)
            .build()
    }
}
