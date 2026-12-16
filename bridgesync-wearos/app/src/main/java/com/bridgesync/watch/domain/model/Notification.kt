package com.bridgesync.watch.domain.model

/**
 * Represents a notification received from iPhone via ANCS
 */
data class AncsNotification(
    val uid: Long,
    val eventId: AncsEventId,
    val category: AncsCategory,
    val appIdentifier: String?,
    val title: String?,
    val subtitle: String?,
    val message: String?,
    val date: Long?,
    val positiveActionLabel: String?,
    val negativeActionLabel: String?,
    val hasPositiveAction: Boolean = false,
    val hasNegativeAction: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) {
    /**
     * Get display-friendly app name
     */
    fun getAppName(): String {
        return appIdentifier?.let { AppIdentifiers.getAppName(it) } ?: "Unknown"
    }

    /**
     * Get appropriate icon resource for this notification
     */
    fun getIconResource(): Int {
        return appIdentifier?.let { AppIdentifiers.getAppIcon(it) } 
            ?: category.defaultIcon
    }
}

/**
 * ANCS Event IDs
 */
enum class AncsEventId(val value: Byte) {
    ADDED(0),
    MODIFIED(1),
    REMOVED(2);

    companion object {
        fun fromByte(value: Byte): AncsEventId? = entries.find { it.value == value }
    }
}

/**
 * ANCS Category IDs with default icons
 */
enum class AncsCategory(val value: Byte, val displayName: String, val defaultIcon: Int) {
    OTHER(0, "Other", android.R.drawable.ic_dialog_info),
    INCOMING_CALL(1, "Incoming Call", android.R.drawable.ic_menu_call),
    MISSED_CALL(2, "Missed Call", android.R.drawable.ic_menu_call),
    VOICEMAIL(3, "Voicemail", android.R.drawable.ic_btn_speak_now),
    SOCIAL(4, "Social", android.R.drawable.ic_menu_share),
    SCHEDULE(5, "Schedule", android.R.drawable.ic_menu_my_calendar),
    EMAIL(6, "Email", android.R.drawable.ic_dialog_email),
    NEWS(7, "News", android.R.drawable.ic_menu_agenda),
    HEALTH(8, "Health", android.R.drawable.ic_menu_info_details),
    BUSINESS(9, "Business", android.R.drawable.ic_menu_manage),
    LOCATION(10, "Location", android.R.drawable.ic_menu_mylocation),
    ENTERTAINMENT(11, "Entertainment", android.R.drawable.ic_media_play);

    companion object {
        fun fromByte(value: Byte): AncsCategory = entries.find { it.value == value } ?: OTHER
    }
}

/**
 * App identifier mappings for popular iOS apps
 * Based on k97/WearBridge (MIT License)
 */
object AppIdentifiers {
    private val appNames = mapOf(
        // Apple Apps
        "com.apple.MobileSMS" to "Messages",
        "com.apple.mobilemail" to "Mail",
        "com.apple.mobilephone" to "Phone",
        "com.apple.facetime" to "FaceTime",
        "com.apple.mobilecal" to "Calendar",
        "com.apple.reminders" to "Reminders",
        "com.apple.mobilenotes" to "Notes",
        "com.apple.Music" to "Music",
        "com.apple.podcasts" to "Podcasts",
        "com.apple.news" to "News",
        "com.apple.Health" to "Health",
        "com.apple.Fitness" to "Fitness",
        "com.apple.wallet" to "Wallet",
        "com.apple.weather" to "Weather",
        "com.apple.Maps" to "Maps",
        "com.apple.Home" to "Home",
        "com.apple.AppStore" to "App Store",
        "com.apple.iBooks" to "Books",
        "com.apple.tv" to "TV",
        "com.apple.Photos" to "Photos",

        // Social Media
        "com.whatsapp" to "WhatsApp",
        "com.facebook.Facebook" to "Facebook",
        "com.facebook.Messenger" to "Messenger",
        "com.burbn.instagram" to "Instagram",
        "com.atebits.Tweetie2" to "X (Twitter)",
        "ph.telegra.Telegraph" to "Telegram",
        "com.skype.skype" to "Skype",
        "com.snapchat.snapchat" to "Snapchat",
        "com.linkedin.LinkedIn" to "LinkedIn",
        "com.zhiliaoapp.musically" to "TikTok",
        "com.reddit.Reddit" to "Reddit",
        "com.pinterest" to "Pinterest",
        "net.whatsapp.WhatsApp" to "WhatsApp Business",
        "com.viber" to "Viber",
        "jp.naver.line" to "LINE",
        "com.tencent.xin" to "WeChat",
        "com.discord" to "Discord",
        "org.whispersystems.signal" to "Signal",
        "com.slack.Slack" to "Slack",
        "us.zoom.videomeetings" to "Zoom",
        "com.microsoft.teams" to "Teams",

        // Email
        "com.google.Gmail" to "Gmail",
        "com.microsoft.Office.Outlook" to "Outlook",
        "com.readdle.smartemail" to "Spark",
        "com.yahoo.Aerogram" to "Yahoo Mail",

        // Productivity
        "com.google.Drive" to "Google Drive",
        "com.dropbox.Dropbox" to "Dropbox",
        "com.microsoft.Office.Word" to "Word",
        "com.microsoft.Office.Excel" to "Excel",
        "com.evernote" to "Evernote",
        "com.notion.id" to "Notion",
        "com.todoist.ios" to "Todoist",
        "com.trello" to "Trello",

        // Shopping/Food
        "com.amazon.Amazon" to "Amazon",
        "com.ebay.iphone" to "eBay",
        "com.ubercab.UberClient" to "Uber",
        "com.ubercab.UberEats" to "Uber Eats",
        "com.lyft.ios.Lyft" to "Lyft",
        "com.doordash.DoorDash" to "DoorDash",
        "com.grubhub.grubhub" to "Grubhub",

        // Finance
        "com.paypal.PPClient" to "PayPal",
        "com.venmo" to "Venmo",
        "com.squareup.cashapp" to "Cash App",
        "com.mint.internal" to "Mint",

        // Entertainment
        "com.spotify.client" to "Spotify",
        "com.netflix.Netflix" to "Netflix",
        "com.google.ios.youtube" to "YouTube",
        "com.hulu.plus" to "Hulu",
        "com.disney.disneyplus" to "Disney+",
        "com.amazon.aiv.AIVApp" to "Prime Video",
        "com.hbo.hbonow" to "Max",
        "com.apple.tv" to "Apple TV+",
        "com.soundcloud.TouchApp" to "SoundCloud",
        "com.pandora" to "Pandora",

        // News
        "com.nytimes.NYTimes" to "NY Times",
        "com.washingtonpost.ios" to "Washington Post",
        "com.cnn.iphone" to "CNN",
        "com.bbc.news" to "BBC News",
        "com.flipboard.flipboard-ipad" to "Flipboard",

        // Health/Fitness
        "com.nike.running" to "Nike Run Club",
        "com.strava" to "Strava",
        "com.fitnesskeeper.runkeeper" to "Runkeeper",
        "com.myfitnesspal" to "MyFitnessPal",
        "com.headspace.meditation" to "Headspace",
        "com.calm.calm" to "Calm"
    )

    private val appIcons = mapOf<String, Int>(
        // Add custom icons here if bundled
        // For now, return null to use category defaults
    )

    fun getAppName(identifier: String): String {
        return appNames[identifier] ?: identifier.split(".").lastOrNull() ?: identifier
    }

    fun getAppIcon(identifier: String): Int? {
        return appIcons[identifier]
    }
}
