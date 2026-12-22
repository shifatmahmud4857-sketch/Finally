package com.example.data

object AppConstants {
    const val APP_NAME = "Bill Collect"
    const val APP_TAGLINE = "WiFi / ISP Bill Collection"
    const val APP_VERSION = "1.0.0"

    const val DEVELOPER_NAME = "Shifat Mahmud"
    const val DEVELOPER_CONTACT = "01859214857"
    const val DEVELOPER_LOCATION = "Banskhali, Chittagong, Bangladesh"

    const val CUSTOMER_ID_PREFIX = "DI-"

    val FIXED_AREAS: List<String> = listOf(
        "বণিক/লস্কর পাড়া",
        "পাইরাং",
        "চিন্নি পুকুর",
        "নেয়াজর পাড়া",
        "মিয়ার বাজার",
        "চুম্মা পাড়া",
        "নোয়া পাড়া",
        "বাহার উল্লাহ",
        "ফকিরা মুড়া বালুর চর"
    )

    val PRESET_BILL_AMOUNTS: List<Int> = listOf(500, 600, 700, 800, 900, 1000)

    val EXPENSE_CATEGORIES_BN: List<String> = listOf(
        "ইন্টারনেট ব্যান্ডউইথ",
        "বিদ্যুৎ বিল",
        "রাউটার / ক্যাবল / ডিভাইস",
        "স্টাফ বেতন",
        "যাতায়াত খরচ",
        "অফিস ভাড়া",
        "লাইন মেরামত",
        "অন্যান্য"
    )

    val EXPENSE_CATEGORIES_EN: List<String> = listOf(
        "Internet Bandwidth",
        "Electricity Bill",
        "Router / Cable / Device",
        "Staff Salary",
        "Transport",
        "Office Rent",
        "Line Maintenance",
        "Other"
    )

    // Auto-lock timer options in seconds (0 = Never)
    val AUTO_LOCK_OPTIONS_SECONDS: List<Int> = listOf(
        30,
        60,
        120,
        300,
        600,
        900,
        1800,
        3600,
        0
    )

    const val DEFAULT_USERNAME = "admin"
    const val DEFAULT_PASSWORD = "1234"
    const val DEFAULT_PIN = "1234"

    const val NOTIFICATION_CHANNEL_ID = "bill_collect_reminders"
    const val NOTIFICATION_CHANNEL_NAME = "Bill Collection Reminders"
}
