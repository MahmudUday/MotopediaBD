package com.example.ui.i18n

import com.example.data.local.AppLanguage
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class AppStrings(
  val appTitle: String,
  val tagline: String,
  val navHome: String,
  val navExplore: String,
  val navCompare: String,
  val navNews: String,
  val navMore: String,
  val featuredBikes: String,
  val trendingInBd: String,
  val recentlyVerified: String,
  val quickTools: String,
  val budgetFinder: String,
  val showroomDirectory: String,
  val maintenanceGuides: String,
  val techEncyclopedia: String,
  val favorites: String,
  val notifications: String,
  val searchHint: String,
  val filters: String,
  val resetFilters: String,
  val brand: String,
  val category: String,
  val availability: String,
  val ccRange: String,
  val priceRangeBdt: String,
  val features: String,
  val all: String,
  val statusCurrent: String,
  val statusUpcoming: String,
  val statusDiscontinued: String,
  val statusGreyMarket: String,
  val unavailable: String,
  val priceNotDisclosed: String,
  val variantsTitle: String,
  val specifications: String,
  val priceHistory: String,
  val verificationSource: String,
  val verifiedDate: String,
  val imageSourceLabel: String,
  val neutralPlaceholderNote: String,
  val reportCorrection: String,
  val addToCompare: String,
  val inCompare: String,
  val compareTitle: String,
  val compareSubtitle: String,
  val selectBikeToCompare: String,
  val newsTitle: String,
  val upcomingLaunches: String,
  val syncNow: String,
  val languageLabel: String,
  val notificationsToggle: String,
  val cloudSyncStatus: String,
  val noFavoritesTitle: String,
  val noFavoritesHint: String,
  val submit: String,
  val cancel: String,
  val noResultsTitle: String,
  val noResultsHint: String,
  val greyMarketWarning: String,
)

object StringsProvider {
  fun get(lang: AppLanguage): AppStrings =
    if (lang == AppLanguage.BN) BanglaStrings else EnglishStrings

  private val EnglishStrings =
    AppStrings(
      appTitle = "MOTOPEDIA BD",
      tagline = "Bangladesh Motorcycle Encyclopedia",
      navHome = "Home",
      navExplore = "Explore",
      navCompare = "Compare",
      navNews = "News",
      navMore = "More",
      featuredBikes = "Featured in Bangladesh",
      trendingInBd = "Trending Now",
      recentlyVerified = "Recently Verified",
      quickTools = "Rider Tools & Knowledge",
      budgetFinder = "Budget Finder",
      showroomDirectory = "BD Showrooms",
      maintenanceGuides = "Maintenance Guides",
      techEncyclopedia = "Tech Encyclopedia",
      favorites = "Saved Favorites",
      notifications = "Alerts & Updates",
      searchHint = "Search model, brand, CC...",
      filters = "Filters",
      resetFilters = "Reset",
      brand = "Brand",
      category = "Category",
      availability = "Market Status",
      ccRange = "Engine CC",
      priceRangeBdt = "Budget (BDT)",
      features = "Features",
      all = "All",
      statusCurrent = "Official Current",
      statusUpcoming = "Upcoming (BD)",
      statusDiscontinued = "Discontinued",
      statusGreyMarket = "Grey-Market Import",
      unavailable = "Unavailable / Not Disclosed",
      priceNotDisclosed = "Price Not Disclosed",
      variantsTitle = "Select Variant",
      specifications = "Technical Specifications",
      priceHistory = "Bangladesh Price History",
      verificationSource = "Verification & Source",
      verifiedDate = "Verified",
      imageSourceLabel = "Image Metadata",
      neutralPlaceholderNote = "Neutral placeholder shown — awaiting authorized manufacturer/distributor photo.",
      reportCorrection = "Report Info Correction",
      addToCompare = "Compare",
      inCompare = "In Compare",
      compareTitle = "Side-by-Side Comparison",
      compareSubtitle = "Compare up to 3 motorcycles across specs and BDT prices",
      selectBikeToCompare = "Select Bike",
      newsTitle = "BD Moto News & Launches",
      upcomingLaunches = "Upcoming in Bangladesh",
      syncNow = "Sync Cloud Now",
      languageLabel = "Language (EN / বাংলা)",
      notificationsToggle = "Price & Launch Alerts",
      cloudSyncStatus = "Cloud Data Pipeline",
      noFavoritesTitle = "No Saved Motorcycles Yet",
      noFavoritesHint = "Tap the heart icon on any bike to save it locally without an account.",
      submit = "Submit",
      cancel = "Cancel",
      noResultsTitle = "No Matching Motorcycles",
      noResultsHint = "Try clearing filters or expanding your CC / BDT price range.",
      greyMarketWarning = "Individual / Grey-market import: official Bangladesh distributor warranty is not guaranteed.",
    )

  private val BanglaStrings =
    AppStrings(
      appTitle = "মোটোপিডিয়া বিডি",
      tagline = "বাংলাদেশ মোটরসাইকেল এনসাইক্লোপিডিয়া",
      navHome = "হোম",
      navExplore = "খুঁজুন",
      navCompare = "তুলনা",
      navNews = "সংবাদ",
      navMore = "আরও",
      featuredBikes = "বাংলাদেশে নির্বাচিত বাইক",
      trendingInBd = "বর্তমানে জনপ্রিয়",
      recentlyVerified = "সাম্প্রতিক যাচাইকৃত",
      quickTools = "রাইডার টুলস ও জ্ঞানকোষ",
      budgetFinder = "বাজেট ফাইন্ডার",
      showroomDirectory = "বাংলাদেশ শোরুম",
      maintenanceGuides = "মেইনটেন্যান্স গাইড",
      techEncyclopedia = "টেক এনসাইক্লোপিডিয়া",
      favorites = "পছন্দের তালিকা",
      notifications = "নোটিফিকেশন",
      searchHint = "মডেল, ব্র্যান্ড বা সিসি লিখুন...",
      filters = "ফিল্টার",
      resetFilters = "রিসেট",
      brand = "ব্র্যান্ড",
      category = "ক্যাটাগরি",
      availability = "মার্কেট অবস্থা",
      ccRange = "ইঞ্জিন সিসি",
      priceRangeBdt = "বাজেট (টাকা)",
      features = "ফিচারসমূহ",
      all = "সব",
      statusCurrent = "অফিশিয়াল বর্তমান",
      statusUpcoming = "আসন্ন (বাংলাদেশ)",
      statusDiscontinued = "উৎপাদন বন্ধ",
      statusGreyMarket = "গ্রে-মার্কেট ইমপোর্ট",
      unavailable = "তথ্য পাওয়া যায়নি",
      priceNotDisclosed = "মূল্য প্রকাশিত হয়নি",
      variantsTitle = "ভ্যারিয়েন্ট নির্বাচন করুন",
      specifications = "টেকনিক্যাল স্পেসিফিকেশন",
      priceHistory = "বাংলাদেশ মূল্য ইতিহাস",
      verificationSource = "যাচাইকরণ ও উৎস",
      verifiedDate = "যাচাইকৃত",
      imageSourceLabel = "ছবির উৎস তথ্য",
      neutralPlaceholderNote = "নিরপেক্ষ প্লেসহোল্ডার — অনুমোদিত অফিশিয়াল ছবির অপেক্ষায়।",
      reportCorrection = "তথ্য সংশোধন পাঠান",
      addToCompare = "তুলনা করুন",
      inCompare = "তুলনায় যুক্ত",
      compareTitle = "পাশাপাশি তুলনা",
      compareSubtitle = "দাম ও স্পেসিফিকেশন অনুযায়ী সর্বোচ্চ ৩টি বাইক তুলনা করুন",
      selectBikeToCompare = "বাইক যোগ করুন",
      newsTitle = "বাইক সংবাদ ও লঞ্চ",
      upcomingLaunches = "বাংলাদেশে আসন্ন বাইক",
      syncNow = "ক্লাউড সিঙ্ক করুন",
      languageLabel = "ভাষা (EN / বাংলা)",
      notificationsToggle = "মূল্য ও লঞ্চ অ্যালার্ট",
      cloudSyncStatus = "ক্লাউড ডেটা সিস্টেম",
      noFavoritesTitle = "কোনো পছন্দের বাইক নেই",
      noFavoritesHint = "একাউন্ট ছাড়াই সেভ করতে যেকোনো বাইকের হার্ট আইকনে ট্যাপ করুন।",
      submit = "জমা দিন",
      cancel = "বাতিল",
      noResultsTitle = "কোনো বাইক পাওয়া যায়নি",
      noResultsHint = "ফিল্টার রিসেট করুন অথবা সিসি ও বাজেট সীমা বাড়িয়ে দেখুন।",
      greyMarketWarning = "ব্যক্তিগত/গ্রে-মার্কেট ইমপোর্ট: অফিশিয়াল বাংলাদেশ ডিস্ট্রিবিউটর ওয়ারেন্টি প্রযোজ্য নয়।",
    )
}

fun formatBdt(amount: Int?, lang: AppLanguage): String {
  if (amount == null) return StringsProvider.get(lang).priceNotDisclosed
  // South Asian / Bangladesh grouping (e.g. 2,75,500)
  val str = amount.toString()
  val formatted =
    if (str.length <= 3) {
      str
    } else {
      val lastThree = str.takeLast(3)
      val rest = str.dropLast(3)
      val groupedRest =
        rest.reversed().chunked(2).joinToString(",").reversed()
      "$groupedRest,$lastThree"
    }
  return if (lang == AppLanguage.BN) {
    "৳${toBanglaDigits(formatted)}"
  } else {
    "৳$formatted"
  }
}

fun formatSimpleNumber(value: Number, lang: AppLanguage): String {
  val df = DecimalFormat("#.##", DecimalFormatSymbols(Locale.US))
  val s = df.format(value)
  return if (lang == AppLanguage.BN) toBanglaDigits(s) else s
}

fun toBanglaDigits(input: String): String {
  val map =
    mapOf(
      '0' to '০',
      '1' to '১',
      '2' to '২',
      '3' to '৩',
      '4' to '৪',
      '5' to '৫',
      '6' to '৬',
      '7' to '৭',
      '8' to '৮',
      '9' to '৯',
    )
  return input.map { map[it] ?: it }.joinToString("")
}

fun localizedStatus(status: String, s: AppStrings): String =
  when (status) {
    "current" -> s.statusCurrent
    "upcoming" -> s.statusUpcoming
    "discontinued" -> s.statusDiscontinued
    "grey_market" -> s.statusGreyMarket
    else -> status
  }
