package com.example.core

enum class ChannelCategory(val label: String) {
    KIDS_EDUCATION("Kids Education"),
    DRAWING_PAINTING("Drawing and Painting"),
    GAMING("Gaming"),
    TECHNOLOGY("Technology"),
    ENTERTAINMENT("Entertainment"),
    COOKING("Cooking"),
    TRAVEL("Travel"),
    VLOGGING("Vlogging"),
    MUSIC("Music"),
    FITNESS("Fitness"),
    BUSINESS("Business"),
    EDUCATION("Education"),
    SCIENCE("Science"),
    LIFESTYLE("Lifestyle"),
    OTHER("Other")
}

enum class MonetizationProgram(
    val code: String,
    val label: String,
    val subscriberTarget: Int,
    val watchHoursTarget: Double,
    val shortsViewsTarget: Long,
    val rollingDescription: String
) {
    EXPANDED_YPP(
        code = "EXPANDED_YPP",
        label = "Expanded YPP (Fan Funding & Shopping)",
        subscriberTarget = 500,
        watchHoursTarget = 3000.0,
        shortsViewsTarget = 3_000_000L,
        rollingDescription = "500 subs + 3 uploads in 90 days + (3,000 watch hrs in 365d OR 3M Shorts views in 90d)"
    ),
    FULL_ADS_YPP(
        code = "FULL_ADS_YPP",
        label = "Full Ad Revenue YPP",
        subscriberTarget = 1000,
        watchHoursTarget = 4000.0,
        shortsViewsTarget = 10_000_000L,
        rollingDescription = "1,000 subs + (4,000 valid public watch hrs in 365d OR 10M valid public Shorts views in 90d)"
    )
}

data class CountryMonetizationProfile(
    val code: String,
    val displayName: String,
    val expandedYppSupported: Boolean,
    val fullYppSupported: Boolean,
    val notes: String
)

val SUPPORTED_COUNTRIES = listOf(
    CountryMonetizationProfile("US", "United States", true, true, "Expanded & Full YPP available"),
    CountryMonetizationProfile("GB", "United Kingdom", true, true, "Expanded & Full YPP available"),
    CountryMonetizationProfile("IN", "India", true, true, "Expanded & Full YPP available"),
    CountryMonetizationProfile("AE", "United Arab Emirates", true, true, "Expanded & Full YPP available"),
    CountryMonetizationProfile("SA", "Saudi Arabia", true, true, "Expanded & Full YPP available"),
    CountryMonetizationProfile("ID", "Indonesia", true, true, "Expanded & Full YPP available"),
    CountryMonetizationProfile("BR", "Brazil", true, true, "Expanded & Full YPP available"),
    CountryMonetizationProfile("ES", "Spain", true, true, "Expanded & Full YPP available"),
    CountryMonetizationProfile("FR", "France", true, true, "Expanded & Full YPP available"),
    CountryMonetizationProfile("PK", "Pakistan", true, true, "Check YouTube Studio Earn for local payout options"),
    CountryMonetizationProfile("GLOBAL", "Other / Global", true, true, "Verify country eligibility in YouTube Studio Earn")
)
