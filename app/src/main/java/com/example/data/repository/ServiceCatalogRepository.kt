package com.example.data.repository

import android.util.Log
import androidx.annotation.DrawableRes
import com.example.R
import com.example.domain.model.BillingCycle
import com.example.domain.model.CatalogService
import com.example.domain.model.CatalogServicePlan
import com.example.domain.model.SubscriptionCategory
import com.example.util.FirebaseGuard
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class ServiceCatalogRepository(
    private val db: FirebaseFirestore? = null
) {
    fun observeServices(): Flow<List<CatalogService>> = flow {
        val currentUser = FirebaseGuard.authOrNull()?.currentUser
        if (db == null || currentUser == null) {
            emit(OfficialBrandCatalog.services)
            return@flow
        }
        db.collection("services")
            .snapshots()
            .map { snapshot ->
                val remote = snapshot.toObjects(CatalogService::class.java)
                    .filter { it.name.isNotBlank() }
                if (remote.isEmpty()) {
                    OfficialBrandCatalog.services
                } else {
                    val remoteKeys = remote.map { it.name.lowercase() }.toSet()
                    val merged = remote + OfficialBrandCatalog.services.filter {
                        it.name.lowercase() !in remoteKeys
                    }
                    merged.sortedBy { it.name.lowercase() }
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Falling back to built-in official service directory", error)
                emit(OfficialBrandCatalog.services)
            }
            .collect { emit(it) }
    }

    companion object {
        private const val TAG = "ServiceCatalogRepo"

        fun normalizeDomain(nameOrDomain: String): String {
            val cleaned = nameOrDomain.trim()
                .lowercase()
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .substringBefore("/")
                .replace(" ", "")
            if (cleaned.isBlank()) return ""
            return if ('.' in cleaned) cleaned else "$cleaned.com"
        }

        fun faviconLogoUrl(domain: String): String {
            val clean = normalizeDomain(domain)
            if (clean.isBlank()) return ""
            return "https://t2.gstatic.com/faviconV2?client=SOCIAL&type=FAVICON&fallback_opts=TYPE,SIZE,URL&url=https://$clean&size=128"
        }

        fun simpleIconUrl(slug: String, hexNoHash: String): String =
            "https://cdn.simpleicons.org/${slug.trim().lowercase()}/${hexNoHash.trim().removePrefix("#")}"
    }
}

object OfficialBrandCatalog {
    val services: List<CatalogService> = listOf(
        CatalogService(
            id = "netflix",
            name = "Netflix",
            category = SubscriptionCategory.STREAMING.name,
            domain = "netflix.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("netflix", "E50914"),
            brandColorHex = "#E50914",
            defaultPriceInr = 649.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Mobile", 149.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Basic", 199.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Standard", 499.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Premium 4K", 649.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://www.netflix.com/cancelplan",
            paymentUrl = "https://www.netflix.com/youraccount"
        ),
        CatalogService(
            id = "spotify",
            name = "Spotify",
            category = SubscriptionCategory.MUSIC.name,
            domain = "spotify.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("spotify", "1DB954"),
            brandColorHex = "#1DB954",
            defaultPriceInr = 119.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Individual", 119.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Duo", 149.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Family", 179.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Annual Individual", 1189.0, BillingCycle.YEARLY.name)
            ),
            cancelUrl = "https://www.spotify.com/account/subscription/cancel/",
            paymentUrl = "https://www.spotify.com/account/overview/"
        ),
        CatalogService(
            id = "youtube_premium",
            name = "YouTube Premium",
            category = SubscriptionCategory.STREAMING.name,
            domain = "youtube.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("youtube", "FF0033"),
            brandColorHex = "#FF0033",
            defaultPriceInr = 149.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Individual", 149.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Family", 299.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Student", 89.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Annual", 1490.0, BillingCycle.YEARLY.name)
            ),
            cancelUrl = "https://www.youtube.com/paid_memberships",
            paymentUrl = "https://www.youtube.com/paid_memberships"
        ),
        CatalogService(
            id = "amazon_prime",
            name = "Amazon Prime",
            category = SubscriptionCategory.STREAMING.name,
            domain = "primevideo.com",
            logoUrl = ServiceCatalogRepository.faviconLogoUrl("primevideo.com"),
            brandColorHex = "#00A8E1",
            defaultPriceInr = 1499.0,
            defaultCycle = BillingCycle.YEARLY.name,
            plans = listOf(
                CatalogServicePlan("Prime Annual", 1499.0, BillingCycle.YEARLY.name),
                CatalogServicePlan("Prime Shopping", 399.0, BillingCycle.YEARLY.name),
                CatalogServicePlan("Prime Monthly", 299.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://www.amazon.in/mc",
            paymentUrl = "https://www.amazon.in/mc"
        ),
        CatalogService(
            id = "disney_hotstar",
            name = "Disney+ Hotstar",
            category = SubscriptionCategory.STREAMING.name,
            domain = "hotstar.com",
            logoUrl = ServiceCatalogRepository.faviconLogoUrl("hotstar.com"),
            brandColorHex = "#1F80E0",
            defaultPriceInr = 299.0,
            defaultCycle = BillingCycle.QUARTERLY.name,
            plans = listOf(
                CatalogServicePlan("Super Quarterly", 299.0, BillingCycle.QUARTERLY.name),
                CatalogServicePlan("Super Annual", 899.0, BillingCycle.YEARLY.name),
                CatalogServicePlan("Premium Annual", 1499.0, BillingCycle.YEARLY.name)
            ),
            cancelUrl = "https://www.hotstar.com/in/subscribe/my-account",
            paymentUrl = "https://www.hotstar.com/in/subscribe/my-account"
        ),
        CatalogService(
            id = "jiocinema",
            name = "JioCinema",
            category = SubscriptionCategory.STREAMING.name,
            domain = "jiocinema.com",
            logoUrl = ServiceCatalogRepository.faviconLogoUrl("jiocinema.com"),
            brandColorHex = "#D9008D",
            defaultPriceInr = 29.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Premium Monthly", 29.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Family Monthly", 89.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://www.jiocinema.com/subscription",
            paymentUrl = "https://www.jiocinema.com/subscription"
        ),
        CatalogService(
            id = "chatgpt",
            name = "ChatGPT Plus",
            category = SubscriptionCategory.AI_PRODUCTIVITY.name,
            domain = "chatgpt.com",
            logoUrl = ServiceCatalogRepository.faviconLogoUrl("chatgpt.com"),
            brandColorHex = "#10A37F",
            defaultPriceInr = 1950.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Plus", 1950.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Pro", 17000.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://chatgpt.com/#settings/Subscription",
            paymentUrl = "https://chatgpt.com/#settings/Subscription"
        ),
        CatalogService(
            id = "claude",
            name = "Claude Pro",
            category = SubscriptionCategory.AI_PRODUCTIVITY.name,
            domain = "claude.ai",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("anthropic", "D97757"),
            brandColorHex = "#D97757",
            defaultPriceInr = 1699.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Pro Monthly", 1699.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Max", 8500.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://claude.ai/settings/billing",
            paymentUrl = "https://claude.ai/settings/billing"
        ),
        CatalogService(
            id = "perplexity",
            name = "Perplexity Pro",
            category = SubscriptionCategory.AI_PRODUCTIVITY.name,
            domain = "perplexity.ai",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("perplexity", "20808D"),
            brandColorHex = "#20808D",
            defaultPriceInr = 1699.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Pro Monthly", 1699.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Pro Annual", 16990.0, BillingCycle.YEARLY.name)
            ),
            cancelUrl = "https://www.perplexity.ai/settings/subscription",
            paymentUrl = "https://www.perplexity.ai/settings/subscription"
        ),
        CatalogService(
            id = "canva",
            name = "Canva Pro",
            category = SubscriptionCategory.AI_PRODUCTIVITY.name,
            domain = "canva.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("canva", "00C4CC"),
            brandColorHex = "#00C4CC",
            defaultPriceInr = 499.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Pro Monthly", 499.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Pro Annual", 3999.0, BillingCycle.YEARLY.name)
            ),
            cancelUrl = "https://www.canva.com/settings/billing-and-plans",
            paymentUrl = "https://www.canva.com/settings/billing-and-plans"
        ),
        CatalogService(
            id = "microsoft_365",
            name = "Microsoft 365",
            category = SubscriptionCategory.AI_PRODUCTIVITY.name,
            domain = "microsoft.com",
            logoUrl = ServiceCatalogRepository.faviconLogoUrl("microsoft.com"),
            brandColorHex = "#0078D4",
            defaultPriceInr = 489.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Personal Monthly", 489.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Personal Annual", 4899.0, BillingCycle.YEARLY.name),
                CatalogServicePlan("Family Annual", 6199.0, BillingCycle.YEARLY.name)
            ),
            cancelUrl = "https://account.microsoft.com/services/",
            paymentUrl = "https://account.microsoft.com/services/"
        ),
        CatalogService(
            id = "apple_music",
            name = "Apple Music",
            category = SubscriptionCategory.MUSIC.name,
            domain = "music.apple.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("applemusic", "FA243C"),
            brandColorHex = "#FA243C",
            defaultPriceInr = 119.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Individual", 119.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Student", 59.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Family", 179.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://reportaproblem.apple.com/",
            paymentUrl = "https://music.apple.com/"
        ),
        CatalogService(
            id = "apple_tv",
            name = "Apple TV+",
            category = SubscriptionCategory.STREAMING.name,
            domain = "tv.apple.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("appletv", "141414"),
            brandColorHex = "#141414",
            defaultPriceInr = 99.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Monthly", 99.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Annual", 990.0, BillingCycle.YEARLY.name)
            ),
            cancelUrl = "https://reportaproblem.apple.com/",
            paymentUrl = "https://tv.apple.com/"
        ),
        CatalogService(
            id = "sonyliv",
            name = "SonyLIV",
            category = SubscriptionCategory.STREAMING.name,
            domain = "sonyliv.com",
            logoUrl = ServiceCatalogRepository.faviconLogoUrl("sonyliv.com"),
            brandColorHex = "#0E172A",
            defaultPriceInr = 399.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Mobile Only Yearly", 699.0, BillingCycle.YEARLY.name),
                CatalogServicePlan("LIV Premium Monthly", 399.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("LIV Premium Yearly", 1499.0, BillingCycle.YEARLY.name)
            ),
            cancelUrl = "https://www.sonyliv.com/subscription",
            paymentUrl = "https://www.sonyliv.com/subscription"
        ),
        CatalogService(
            id = "adobe",
            name = "Adobe Creative Cloud",
            category = SubscriptionCategory.AI_PRODUCTIVITY.name,
            domain = "adobe.com",
            logoUrl = ServiceCatalogRepository.faviconLogoUrl("adobe.com"),
            brandColorHex = "#FF0000",
            defaultPriceInr = 1675.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Photography 20GB", 797.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Single App", 1675.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("All Apps", 4230.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://account.adobe.com/plans",
            paymentUrl = "https://account.adobe.com/plans"
        ),
        CatalogService(
            id = "google_one",
            name = "Google One",
            category = SubscriptionCategory.CLOUD.name,
            domain = "one.google.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("google", "4285F4"),
            brandColorHex = "#4285F4",
            defaultPriceInr = 130.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Basic 100GB", 130.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Standard 200GB", 210.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Premium 2TB", 650.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("AI Premium 2TB", 1950.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://one.google.com/settings",
            paymentUrl = "https://one.google.com/plans"
        ),
        CatalogService(
            id = "icloud",
            name = "iCloud+",
            category = SubscriptionCategory.CLOUD.name,
            domain = "icloud.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("icloud", "3693F3"),
            brandColorHex = "#3693F3",
            defaultPriceInr = 75.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("50GB", 75.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("200GB", 219.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("2TB", 749.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://support.apple.com/en-in/108047",
            paymentUrl = "https://www.icloud.com/"
        ),
        CatalogService(
            id = "dropbox",
            name = "Dropbox Plus",
            category = SubscriptionCategory.CLOUD.name,
            domain = "dropbox.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("dropbox", "0061FF"),
            brandColorHex = "#0061FF",
            defaultPriceInr = 999.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Plus 2TB", 999.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Essentials 3TB", 1599.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://www.dropbox.com/account/plan",
            paymentUrl = "https://www.dropbox.com/account/billing"
        ),
        CatalogService(
            id = "github_copilot",
            name = "GitHub Copilot",
            category = SubscriptionCategory.AI_PRODUCTIVITY.name,
            domain = "github.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("github", "181717"),
            brandColorHex = "#6E40C9",
            defaultPriceInr = 850.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Pro Monthly", 850.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Pro Annual", 8500.0, BillingCycle.YEARLY.name)
            ),
            cancelUrl = "https://github.com/settings/billing",
            paymentUrl = "https://github.com/settings/billing"
        ),
        CatalogService(
            id = "notion",
            name = "Notion",
            category = SubscriptionCategory.AI_PRODUCTIVITY.name,
            domain = "notion.so",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("notion", "000000"),
            brandColorHex = "#111111",
            defaultPriceInr = 850.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Plus", 850.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Business", 1500.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://www.notion.so/my-account",
            paymentUrl = "https://www.notion.so/my-account"
        ),
        CatalogService(
            id = "figma",
            name = "Figma",
            category = SubscriptionCategory.AI_PRODUCTIVITY.name,
            domain = "figma.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("figma", "F24E1E"),
            brandColorHex = "#F24E1E",
            defaultPriceInr = 1000.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Professional", 1000.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://www.figma.com/settings",
            paymentUrl = "https://www.figma.com/settings"
        ),
        CatalogService(
            id = "slack",
            name = "Slack Pro",
            category = SubscriptionCategory.AI_PRODUCTIVITY.name,
            domain = "slack.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("slack", "4A154B"),
            brandColorHex = "#4A154B",
            defaultPriceInr = 650.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Pro", 650.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Business+", 1100.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://slack.com/account/settings",
            paymentUrl = "https://slack.com/pricing"
        ),
        CatalogService(
            id = "zoom",
            name = "Zoom Pro",
            category = SubscriptionCategory.AI_PRODUCTIVITY.name,
            domain = "zoom.us",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("zoom", "0B5CFF"),
            brandColorHex = "#0B5CFF",
            defaultPriceInr = 1300.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Pro Monthly", 1300.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://zoom.us/billing",
            paymentUrl = "https://zoom.us/billing"
        ),
        CatalogService(
            id = "linkedin",
            name = "LinkedIn Premium",
            category = SubscriptionCategory.AI_PRODUCTIVITY.name,
            domain = "linkedin.com",
            logoUrl = ServiceCatalogRepository.faviconLogoUrl("linkedin.com"),
            brandColorHex = "#0A66C2",
            defaultPriceInr = 1599.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Career", 1599.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Business", 2399.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://www.linkedin.com/mypreferences/d/manage-subscription",
            paymentUrl = "https://www.linkedin.com/premium/"
        ),
        CatalogService(
            id = "onepassword",
            name = "1Password",
            category = SubscriptionCategory.UTILITIES.name,
            domain = "1password.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("1password", "0094F5"),
            brandColorHex = "#0094F5",
            defaultPriceInr = 249.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Individual", 249.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Families", 420.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://start.1password.com/settings/billing",
            paymentUrl = "https://1password.com/pricing"
        ),
        CatalogService(
            id = "xbox_game_pass",
            name = "Xbox Game Pass",
            category = SubscriptionCategory.GAMING.name,
            domain = "xbox.com",
            logoUrl = ServiceCatalogRepository.faviconLogoUrl("xbox.com"),
            brandColorHex = "#107C10",
            defaultPriceInr = 489.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("PC Game Pass", 449.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Ultimate", 549.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://account.microsoft.com/services/",
            paymentUrl = "https://account.microsoft.com/services/"
        ),
        CatalogService(
            id = "playstation_plus",
            name = "PlayStation Plus",
            category = SubscriptionCategory.GAMING.name,
            domain = "playstation.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("playstation", "003791"),
            brandColorHex = "#003791",
            defaultPriceInr = 499.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Essential", 499.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Extra", 749.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Deluxe", 849.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://www.playstation.com/acct/management",
            paymentUrl = "https://www.playstation.com/ps-plus/"
        ),
        CatalogService(
            id = "discord_nitro",
            name = "Discord Nitro",
            category = SubscriptionCategory.GAMING.name,
            domain = "discord.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("discord", "5865F2"),
            brandColorHex = "#5865F2",
            defaultPriceInr = 289.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Nitro Basic", 99.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Nitro", 289.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://discord.com/settings/subscriptions",
            paymentUrl = "https://discord.com/nitro"
        ),
        CatalogService(
            id = "steam",
            name = "Steam",
            category = SubscriptionCategory.GAMING.name,
            domain = "steampowered.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("steam", "171A21"),
            brandColorHex = "#171A21",
            defaultPriceInr = 399.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("EA Play on Steam", 399.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://store.steampowered.com/account/subscriptions/",
            paymentUrl = "https://store.steampowered.com/account/"
        ),
        CatalogService(
            id = "twitch",
            name = "Twitch Turbo",
            category = SubscriptionCategory.GAMING.name,
            domain = "twitch.tv",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("twitch", "9146FF"),
            brandColorHex = "#9146FF",
            defaultPriceInr = 499.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Turbo", 499.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://www.twitch.tv/subscriptions",
            paymentUrl = "https://www.twitch.tv/turbo"
        ),
        CatalogService(
            id = "crunchyroll",
            name = "Crunchyroll",
            category = SubscriptionCategory.STREAMING.name,
            domain = "crunchyroll.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("crunchyroll", "F47521"),
            brandColorHex = "#F47521",
            defaultPriceInr = 79.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Fan", 79.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Mega Fan", 99.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://www.crunchyroll.com/account/membership",
            paymentUrl = "https://www.crunchyroll.com/account/membership"
        ),
        CatalogService(
            id = "audible",
            name = "Audible",
            category = SubscriptionCategory.MUSIC.name,
            domain = "audible.in",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("audible", "F7991C"),
            brandColorHex = "#F7991C",
            defaultPriceInr = 199.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Monthly 1 Credit", 199.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://www.audible.in/account/overview",
            paymentUrl = "https://www.audible.in/account/overview"
        ),
        CatalogService(
            id = "duolingo",
            name = "Duolingo Super",
            category = SubscriptionCategory.OTHER.name,
            domain = "duolingo.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("duolingo", "58CC02"),
            brandColorHex = "#58CC02",
            defaultPriceInr = 249.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Super Monthly", 249.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Super Family Annual", 2999.0, BillingCycle.YEARLY.name)
            ),
            cancelUrl = "https://www.duolingo.com/settings/plus",
            paymentUrl = "https://www.duolingo.com/super"
        ),
        CatalogService(
            id = "cultfit",
            name = "Cult.fit",
            category = SubscriptionCategory.FITNESS.name,
            domain = "cult.fit",
            logoUrl = ServiceCatalogRepository.faviconLogoUrl("cult.fit"),
            brandColorHex = "#FF3278",
            defaultPriceInr = 1299.0,
            defaultCycle = BillingCycle.MONTHLY.name,
            plans = listOf(
                CatalogServicePlan("Cultpass Home", 299.0, BillingCycle.MONTHLY.name),
                CatalogServicePlan("Cultpass Elite", 1299.0, BillingCycle.MONTHLY.name)
            ),
            cancelUrl = "https://www.cult.fit/me/subscriptions",
            paymentUrl = "https://www.cult.fit/me/subscriptions"
        ),
        CatalogService(
            id = "swiggy_one",
            name = "Swiggy One",
            category = SubscriptionCategory.OTHER.name,
            domain = "swiggy.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("swiggy", "FC8019"),
            brandColorHex = "#FC8019",
            defaultPriceInr = 199.0,
            defaultCycle = BillingCycle.QUARTERLY.name,
            plans = listOf(
                CatalogServicePlan("One Quarterly", 199.0, BillingCycle.QUARTERLY.name),
                CatalogServicePlan("One Lite", 99.0, BillingCycle.QUARTERLY.name)
            ),
            cancelUrl = "https://www.swiggy.com/support",
            paymentUrl = "https://www.swiggy.com/swiggy-one"
        ),
        CatalogService(
            id = "zomato_gold",
            name = "Zomato Gold",
            category = SubscriptionCategory.OTHER.name,
            domain = "zomato.com",
            logoUrl = ServiceCatalogRepository.simpleIconUrl("zomato", "E23744"),
            brandColorHex = "#E23744",
            defaultPriceInr = 99.0,
            defaultCycle = BillingCycle.QUARTERLY.name,
            plans = listOf(
                CatalogServicePlan("Gold Quarterly", 99.0, BillingCycle.QUARTERLY.name)
            ),
            cancelUrl = "https://www.zomato.com/gold",
            paymentUrl = "https://www.zomato.com/gold"
        )
    )

    @DrawableRes
    fun brandDrawableFor(
        logoKey: String = "",
        name: String = "",
        domain: String = ""
    ): Int? {
        val idNormalized = logoKey.trim().lowercase().replace("-", "_")
        val domainNormalized = domain.trim().lowercase()
        val nameNormalized = name.trim().lowercase()

        when (idNormalized) {
            "netflix" -> return R.drawable.ic_brand_netflix
            "spotify" -> return R.drawable.ic_brand_spotify
            "youtube", "youtube_premium" -> return R.drawable.ic_brand_youtube
            "amazon_prime", "prime_video", "primevideo", "amazon" -> return R.drawable.ic_brand_amazon_prime
            "disney_hotstar", "hotstar", "disney" -> return R.drawable.ic_brand_disney_hotstar
            "jiocinema", "jio_cinema" -> return R.drawable.ic_brand_jiocinema
            "chatgpt", "openai" -> return R.drawable.ic_brand_chatgpt
            "claude", "anthropic" -> return R.drawable.ic_brand_claude
            "perplexity" -> return R.drawable.ic_brand_perplexity
            "canva" -> return R.drawable.ic_brand_canva
            "microsoft_365", "microsoft", "office" -> return R.drawable.ic_brand_microsoft_365
            "apple_music", "applemusic" -> return R.drawable.ic_brand_apple_music
            "apple_tv", "appletv" -> return R.drawable.ic_brand_apple_tv
            "sonyliv", "sony_liv" -> return R.drawable.ic_brand_sonyliv
            "adobe", "creative_cloud" -> return R.drawable.ic_brand_adobe
            "google_one", "google" -> return R.drawable.ic_brand_google_one
            "icloud", "icloud_plus" -> return R.drawable.ic_brand_icloud
            "dropbox" -> return R.drawable.ic_brand_dropbox
            "github_copilot", "github" -> return R.drawable.ic_brand_github
            "notion" -> return R.drawable.ic_brand_notion
            "figma" -> return R.drawable.ic_brand_figma
            "slack" -> return R.drawable.ic_brand_slack
            "zoom" -> return R.drawable.ic_brand_zoom
            "linkedin", "linkedin_premium" -> return R.drawable.ic_brand_linkedin
            "onepassword", "1password" -> return R.drawable.ic_brand_1password
            "xbox_game_pass", "xbox" -> return R.drawable.ic_brand_xbox
            "playstation_plus", "playstation" -> return R.drawable.ic_brand_playstation
            "discord_nitro", "discord" -> return R.drawable.ic_brand_discord
            "steam" -> return R.drawable.ic_brand_steam
            "twitch" -> return R.drawable.ic_brand_twitch
            "crunchyroll" -> return R.drawable.ic_brand_crunchyroll
            "audible" -> return R.drawable.ic_brand_audible
            "duolingo" -> return R.drawable.ic_brand_duolingo
            "cultfit", "cult_fit" -> return R.drawable.ic_brand_cultfit
            "swiggy_one", "swiggy" -> return R.drawable.ic_brand_swiggy
            "zomato_gold", "zomato" -> return R.drawable.ic_brand_zomato
        }

        val combined = "$domainNormalized $nameNormalized"
        return when {
            "netflix" in combined -> R.drawable.ic_brand_netflix
            "spotify" in combined -> R.drawable.ic_brand_spotify
            "youtube" in combined || "youtu.be" in combined -> R.drawable.ic_brand_youtube
            "primevideo" in combined || "prime video" in combined || "amazon prime" in combined -> R.drawable.ic_brand_amazon_prime
            "hotstar" in combined || "disney" in combined -> R.drawable.ic_brand_disney_hotstar
            "jiocinema" in combined || "jio cinema" in combined -> R.drawable.ic_brand_jiocinema
            "chatgpt" in combined || "openai" in combined -> R.drawable.ic_brand_chatgpt
            "claude" in combined || "anthropic" in combined -> R.drawable.ic_brand_claude
            "perplexity" in combined -> R.drawable.ic_brand_perplexity
            "canva" in combined -> R.drawable.ic_brand_canva
            "microsoft" in combined || "office 365" in combined -> R.drawable.ic_brand_microsoft_365
            "apple music" in combined || "music.apple" in combined -> R.drawable.ic_brand_apple_music
            "apple tv" in combined || "tv.apple" in combined -> R.drawable.ic_brand_apple_tv
            "sonyliv" in combined || "sony liv" in combined -> R.drawable.ic_brand_sonyliv
            "adobe" in combined || "photoshop" in combined || "creative cloud" in combined -> R.drawable.ic_brand_adobe
            "one.google" in combined || "google one" in combined || "google" in domainNormalized -> R.drawable.ic_brand_google_one
            "icloud" in combined -> R.drawable.ic_brand_icloud
            "dropbox" in combined -> R.drawable.ic_brand_dropbox
            "github" in combined -> R.drawable.ic_brand_github
            "notion" in combined -> R.drawable.ic_brand_notion
            "figma" in combined -> R.drawable.ic_brand_figma
            "slack" in combined -> R.drawable.ic_brand_slack
            "zoom" in combined -> R.drawable.ic_brand_zoom
            "linkedin" in combined -> R.drawable.ic_brand_linkedin
            "1password" in combined -> R.drawable.ic_brand_1password
            "xbox" in combined || "game pass" in combined -> R.drawable.ic_brand_xbox
            "playstation" in combined || "ps plus" in combined -> R.drawable.ic_brand_playstation
            "discord" in combined -> R.drawable.ic_brand_discord
            "steam" in combined -> R.drawable.ic_brand_steam
            "twitch" in combined -> R.drawable.ic_brand_twitch
            "crunchyroll" in combined -> R.drawable.ic_brand_crunchyroll
            "audible" in combined -> R.drawable.ic_brand_audible
            "duolingo" in combined -> R.drawable.ic_brand_duolingo
            "cult.fit" in combined || "cultfit" in combined -> R.drawable.ic_brand_cultfit
            "swiggy" in combined -> R.drawable.ic_brand_swiggy
            "zomato" in combined -> R.drawable.ic_brand_zomato
            else -> null
        }
    }

    fun findBySubscription(subscription: com.example.domain.model.Subscription): CatalogService? {
        if (subscription.domain.isNotBlank()) {
            services.firstOrNull { it.domain.equals(subscription.domain, ignoreCase = true) }
                ?.let { return it }
        }
        if (subscription.logoKey.isNotBlank()) {
            services.firstOrNull {
                it.id.equals(subscription.logoKey, ignoreCase = true) ||
                    it.id.replace("_", "").equals(subscription.logoKey.replace("_", ""), ignoreCase = true)
            }?.let { return it }
        }
        return services.firstOrNull {
            subscription.name.contains(it.name, ignoreCase = true) ||
                it.name.contains(subscription.name, ignoreCase = true)
        }
    }

    fun badgeColorFor(subscription: com.example.domain.model.Subscription): androidx.compose.ui.graphics.Color {
        findBySubscription(subscription)?.let { return it.brandColor }
        return when (subscription.categoryEnum) {
            SubscriptionCategory.STREAMING -> androidx.compose.ui.graphics.Color(0xFFC8FF2E)
            SubscriptionCategory.MUSIC -> androidx.compose.ui.graphics.Color(0xFF38D399)
            SubscriptionCategory.AI_PRODUCTIVITY -> androidx.compose.ui.graphics.Color(0xFF5CA8FF)
            SubscriptionCategory.FITNESS -> androidx.compose.ui.graphics.Color(0xFFFFB547)
            SubscriptionCategory.GAMING -> androidx.compose.ui.graphics.Color(0xFFA78BFA)
            SubscriptionCategory.CLOUD -> androidx.compose.ui.graphics.Color(0xFF38BDF8)
            SubscriptionCategory.UTILITIES -> androidx.compose.ui.graphics.Color(0xFFF472B6)
            SubscriptionCategory.OTHER -> androidx.compose.ui.graphics.Color(0xFF94A3B8)
        }
    }

    fun cancelStepsFor(subscription: com.example.domain.model.Subscription): List<String> {
        val matchedId = findBySubscription(subscription)?.id ?: subscription.logoKey.lowercase()
        return when (matchedId) {
            "netflix" -> listOf(
                "Sign in to Netflix on a mobile or desktop browser.",
                "Tap your Profile icon in the top-right and open Account.",
                "Under Membership & Billing, tap Cancel Membership.",
                "Tap Finish Cancellation to confirm—access continues until the billing cycle ends."
            )
            "spotify" -> listOf(
                "Open spotify.com/account in your browser and sign in.",
                "Scroll to Your Plan and tap Change Plan.",
                "Scroll down to Spotify Free and tap Cancel Premium.",
                "Confirm on the final screen until you see the cancellation receipt."
            )
            "youtube_premium" -> listOf(
                "Open YouTube and tap your profile avatar.",
                "Go to Purchases and memberships.",
                "Select Premium and tap Manage Membership.",
                "Tap Deactivate or Cancel, pick a reason, and confirm."
            )
            "amazon_prime" -> listOf(
                "Sign in to Amazon.in and open Account -> Prime Membership.",
                "Tap Manage Membership -> Update, cancel and more.",
                "Select End Membership and Benefits.",
                "Confirm cancellation on the reminder screen."
            )
            "disney_hotstar" -> listOf(
                "Open My Space -> Help & Settings in Disney+ Hotstar.",
                "Tap Subscription Details.",
                "Choose Cancel Subscription (or cancel inside Google Play / Apple Subscriptions if billed via store).",
                "Confirm cancellation to prevent auto-debit."
            )
            "chatgpt" -> listOf(
                "Open chatgpt.com or the mobile app settings.",
                "Tap Subscription -> Manage.",
                "If billed via Google Play, open Play Store Subscriptions; if web, open Billing Portal.",
                "Select Cancel Plan and confirm before renewal."
            )
            else -> listOf(
                "Open ${subscription.name} account settings on the web or inside the app store where you subscribed.",
                "Navigate to Billing, Membership, or Subscriptions.",
                "Select Cancel Subscription or Turn Off Auto-Renew before your next renewal date.",
                "Save the confirmation email or receipt, then mark this subscription Cancelled in SUB0."
            )
        }
    }
}
