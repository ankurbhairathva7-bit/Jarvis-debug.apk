package com.jarvis.assistant.tools

object BlockedApps {
    // Preserved blocklist from Jarvis v1.0
    private val blockedPackages = setOf(
        "com.phonepe.app",
        "net.one97.paytm",
        "com.google.android.apps.nbu.paisa.user",
        "in.org.npci.upiapp",
        "com.google.android.apps.walletnfcrel",
        "com.paypal.android.p2pmobile",
        "com.squareup.cash",
        "com.venmo",
        "com.agilebits.onepassword",
        "com.x8bit.bitwarden",
        "com.dashlane",
        "com.lastpass.lpandroid",
        "com.authy.authy",
        "com.google.android.apps.authenticator2",
        "com.azure.authenticator",
        "com.okta.android.auth"
    )

    private val blockedKeywords = listOf(
        "bank", "banking", "upi", "paytm", "phonepe", "gpay",
        "citibank", "hdfc", "icici", "sbi", "axis", "kotak",
        "wallet", "authenticator", "password", "passkey", "vault", "netbank"
    )

    fun isBlocked(packageName: String?, label: String? = null): Boolean {
        val pkg = packageName?.lowercase().orEmpty()
        val lbl = label?.lowercase().orEmpty()
        if (pkg in blockedPackages) return true
        return blockedKeywords.any { kw -> pkg.contains(kw) || lbl.contains(kw) }
    }

    fun isSensitiveTapLabel(label: String): Boolean {
        val lower = label.lowercase()
        val sensitiveWords = listOf(
            "pay", "confirm payment", "transfer", "send money", "buy now",
            "purchase", "checkout", "delete", "uninstall", "factory reset", "call"
        )
        return sensitiveWords.any { lower.contains(it) }
    }
}
