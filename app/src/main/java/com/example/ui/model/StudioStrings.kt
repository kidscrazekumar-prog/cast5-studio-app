package com.example.ui.model

import androidx.compose.runtime.Immutable
import com.example.data.local.AppLanguage

data class YouTubeCategoryOption(
    val id: String,
    val labelEn: String,
    val labelHi: String
) {
    fun label(lang: AppLanguage): String = if (lang == AppLanguage.HINDI) labelHi else labelEn
}

val YOUTUBE_CATEGORIES = listOf(
    YouTubeCategoryOption("22", "People & Blogs", "पीपल और ब्लॉग्स"),
    YouTubeCategoryOption("24", "Entertainment", "एंटरटेनमेंट"),
    YouTubeCategoryOption("27", "Education", "एजुकेशन"),
    YouTubeCategoryOption("28", "Science & Technology", "साइंस और टेक"),
    YouTubeCategoryOption("20", "Gaming", "गेमिंग"),
    YouTubeCategoryOption("10", "Music", "म्यूज़िक"),
    YouTubeCategoryOption("26", "Howto & Style", "हाउ-टू और स्टाइल"),
    YouTubeCategoryOption("23", "Comedy", "कॉमेडी"),
    YouTubeCategoryOption("17", "Sports", "स्पोर्ट्स"),
    YouTubeCategoryOption("25", "News & Politics", "न्यूज़ और पॉलिटिक्स")
)

@Immutable
data class StudioText(val lang: AppLanguage) {
    private val hi = lang == AppLanguage.HINDI

    val appTitle get() = "Cast5 Studio"
    val tabUpload get() = if (hi) "अपलोड" else "Upload"
    val tabDashboard get() = if (hi) "डैशबोर्ड" else "Dashboard"
    val tabChannels get() = if (hi) "चैनल" else "Channels"
    val tabQueue get() = if (hi) "कतार" else "Queue"
    val tabCoach get() = if (hi) "AI कोच" else "AI Coach"

    val heroBadge get() = if (hi) "1 जगह अपलोड • 5 चैनल ऑटो-सिंक" else "1 UPLOAD • 5 CHANNELS AUTO-SYNC"
    val heroTitle get() = if (hi) "एक बार वीडियो डालें,\nपाँचों चैनल पर एक साथ पब्लिश करें" else "Upload Once,\nPublish to 5 Channels"
    fun channelsReadyCount(count: Int) = if (hi) "$count / 5 चैनल जुड़े हैं" else "$count / 5 Channels Linked"

    val pickVideoTitle get() = if (hi) "वीडियो चुनें (यहाँ अपलोड करें)" else "Select Video to Broadcast"
    val pickVideoSubtitle get() = if (hi) "MP4, MOV, MKV • फ़ोन गैलरी से चुनें" else "MP4, MOV, MKV • Pick from device"
    val changeVideo get() = if (hi) "वीडियो बदलें" else "Change"
    val pickThumbnailTitle get() = if (hi) "कस्टम थंबनेल जोड़ें (वैकल्पिक)" else "Custom Thumbnail (Optional)"
    val pickThumbnailSubtitle get() = if (hi) "JPG / PNG • 1280×720 (16:9) • गैलरी से चुनें" else "JPG / PNG • 1280×720 (16:9) • Pick from gallery"
    val addThumbnailBtn get() = if (hi) "थंबनेल चुनें" else "Add Thumbnail"
    val changeThumbnailBtn get() = if (hi) "बदलें" else "Change"
    val removeThumbnailDesc get() = if (hi) "थंबनेल हटाएँ" else "Remove thumbnail"
    val thumbnailReadyNote get() = if (hi) "वीडियो अपलोड के बाद सभी चैनलों पर लागू होगा" else "Auto-applied across all selected channels"
    val thumbnailBadgeLabel get() = if (hi) "कस्टम थंबनेल" else "Custom Thumbnail"
    val videoDetailsSection get() = if (hi) "वीडियो की जानकारी (सभी चैनलों के लिए)" else "Video Metadata (Applied to All)"
    val labelTitle get() = if (hi) "वीडियो टाइटल *" else "Video Title *"
    val labelDescription get() = if (hi) "डिस्क्रिप्शन" else "Description"
    val labelTags get() = if (hi) "टैग्स (कॉमा से अलग करें)" else "Tags (comma separated)"
    val labelPrivacy get() = if (hi) "प्राइवेसी सेटिंग" else "Visibility"
    val privacyPublic get() = if (hi) "Public (पब्लिक)" else "Public"
    val privacyUnlisted get() = if (hi) "Unlisted" else "Unlisted"
    val privacyPrivate get() = if (hi) "Private (प्राइवेट)" else "Private"
    val privacyScheduled get() = if (hi) "शेड्यूल करें" else "Schedule"
    val scheduleDateTimeLabel get() = if (hi) "पब्लिश होने का समय (YouTube Schedule)" else "Scheduled Publish Time"
    val schedulePickDateBtn get() = if (hi) "तारीख चुनें" else "Pick Date"
    val schedulePickTimeBtn get() = if (hi) "समय चुनें" else "Pick Time"
    val schedulePreset2Hrs get() = if (hi) "+2 घंटे" else "+2 hrs"
    val schedulePresetTomorrow6Pm get() = if (hi) "कल शाम 6 बजे" else "Tomorrow 6 PM"
    val scheduleHelperNote get() = if (hi) "वीडियो अभी Private के रूप में अपलोड होगा और तय समय पर सभी चैनलों पर अपने-आप Public हो जाएगा।" else "Uploads now as Private and auto-publishes on all selected channels at the scheduled time."
    val confirmSet get() = if (hi) "सेट करें" else "Set"
    val labelCategory get() = if (hi) "कैटेगरी" else "Category"
    val labelMadeForKids get() = if (hi) "क्या यह वीडियो बच्चों के लिए है? (Made for Kids)" else "Made for Kids"

    val targetChannelsTitle get() = if (hi) "लक्ष्य YouTube चैनल (ऑटो अपलोड)" else "Target YouTube Channels"
    val noChannelsPrompt get() = if (hi) "अभी कोई YouTube चैनल जुड़ा नहीं है। पहले कम से कम 1 (अधिकतम 5) चैनल जोड़ें।" else "No YouTube channels linked yet. Link up to 5 channels to start."
    val goToChannels get() = if (hi) "चैनल जोड़ें" else "Link Channels"

    fun uploadNowCta(count: Int) = if (hi) {
        if (count > 0) "$count चैनलों पर एक साथ अपलोड करें" else "अपलोड करने के लिए चैनल जोड़ें"
    } else {
        if (count > 0) "Upload to $count Channels Now" else "Link a Channel First"
    }
    val preparingVideo get() = if (hi) "वीडियो तैयार हो रहा है..." else "Preparing video for upload..."

    // Channels screen
    val channelsHeaderTitle get() = if (hi) "5 YouTube चैनल स्लॉट" else "5 YouTube Channel Slots"
    val channelsHeaderDesc get() = if (hi) "हर स्लॉट में अलग Google / Brand YouTube चैनल लिंक करें। वीडियो एक जगह अपलोड करने पर सभी चालू चैनलों पर ऑटोमैटिक अपलोड होगा।" else "Connect up to 5 separate Google or Brand YouTube channels. Every enabled slot receives your video automatically."
    val emptyChannelsTip get() = if (hi) "नीचे दिए गए स्लॉट 01 से 05 पर टैप करके अपने YouTube चैनल जोड़ें" else "Tap any slot 01–05 below to authorize a YouTube channel"
    fun slotLabel(index: Int) = if (hi) "स्लॉट 0$index" else "SLOT 0$index"
    val emptySlotTitle get() = if (hi) "खाली स्लॉट — चैनल जोड़ें" else "Empty Slot — Link Channel"
    val emptySlotSubtitle get() = if (hi) "YouTube OAuth से कनेक्ट करें" else "Authorize via YouTube OAuth"
    val connectBtn get() = if (hi) "जोड़ें" else "Link"
    val reauthBtn get() = if (hi) "री-ऑथ" else "Re-auth"
    val autoUploadOn get() = if (hi) "ऑटो-अपलोड चालू" else "Auto-upload ON"
    val autoUploadOff get() = if (hi) "पॉज़्ड" else "Paused"
    fun subscribersLabel(subs: String) = if (hi) "$subs सब्सक्राइबर्स" else "$subs subscribers"

    // Connect Sheet
    fun connectSlotTitle(slot: Int) = if (hi) "स्लॉट 0$slot में YouTube चैनल जोड़ें" else "Link YouTube Channel (Slot 0$slot)"
    val connectGooglePrimary get() = if (hi) "Google अकाउंट चुनकर कनेक्ट करें" else "Connect via Google Account"
    val connectGoogleDirect get() = if (hi) "डिफ़ॉल्ट Google OAuth से जोड़ें" else "Quick Authorize (Default Account)"
    val connectTokenToggle get() = if (hi) "या OAuth2 Access Token से जोड़ें (एडवांस्ड)" else "Or Connect with OAuth2 Access Token"
    val tokenHint get() = if (hi) "ya29.a0... Bearer टोकन पेस्ट करें" else "Paste OAuth2 Bearer token (ya29...)"
    val verifyAndSave get() = if (hi) "चैनल सत्यापित करें और जोड़ें" else "Verify & Link Channel"
    val verifying get() = if (hi) "चैनल की जाँच हो रही है..." else "Verifying channel..."
    val cancel get() = if (hi) "रद्द करें" else "Cancel"

    // Queue Screen
    val queueTitle get() = if (hi) "मल्टी-चैनल अपलोड कतार" else "Multi-Channel Upload Queue"
    val clearCompleted get() = if (hi) "पूर्ण हटाएँ" else "Clear Done"
    val queueEmptyTitle get() = if (hi) "अभी कोई अपलोड कतार नहीं है" else "No Uploads Yet"
    val queueEmptyDesc get() = if (hi) "अपलोड टैब से एक वीडियो चुनें — वह सभी जुड़े हुए चैनलों पर एक साथ यहाँ दिखेगा।" else "Select a video in the Upload tab to broadcast it across all linked channels simultaneously."
    val openOnYoutube get() = if (hi) "YouTube पर देखें" else "Open Video"
    val retry get() = if (hi) "पुनः प्रयास" else "Retry"
    val statusQueued get() = if (hi) "कतार में" else "Queued"
    val statusInitializing get() = if (hi) "शुरू हो रहा है" else "Initializing"
    val statusUploading get() = if (hi) "अपलोड हो रहा है" else "Uploading"
    val statusCompleted get() = if (hi) "सफल ✓" else "Published ✓"
    val statusFailed get() = if (hi) "विफल" else "Failed"
    val statusCancelled get() = if (hi) "रद्द" else "Cancelled"

    val msgNeedTitle get() = if (hi) "कृपया वीडियो का टाइटल लिखें।" else "Please enter a video title."
    val msgNeedVideo get() = if (hi) "कृपया पहले एक वीडियो चुनें।" else "Please select a video first."
    val msgNeedChannel get() = if (hi) "कम से कम एक YouTube चैनल चुनें।" else "Select at least one linked channel."
    val msgScheduleMustBeFuture get() = if (hi) "कृपया भविष्य की तारीख और समय चुनें (कम से कम 2 मिनट आगे)।" else "Please pick a scheduled time at least 2 minutes in the future."
    val scheduledBadgePrefix get() = if (hi) "शेड्यूल्ड" else "Scheduled"
    val msgUploadStarted get() = if (hi) "सभी चुने गए चैनलों पर अपलोड शुरू हो गया है!" else "Simultaneous upload started across selected channels!"
    fun msgChannelLinked(name: String) = if (hi) "चैनल जुड़ गया: $name" else "Linked channel: $name"

    // Auth Screen
    val authTitle get() = if (hi) "Cast5 Studio में साइन इन करें" else "Sign in to Cast5 Studio"
    val authSubtitle get() = if (hi) "अपने 5 YouTube चैनलों को सुरक्षित रूप से जोड़ने और एक साथ वीडियो अपलोड करने के लिए अपने Google अकाउंट से लॉग इन करें।" else "Sign in with Google to securely manage your 5 YouTube channels and broadcast videos in one tap."
    val signInWithGoogle get() = if (hi) "Google से साइन इन करें" else "Sign in with Google"
    val checkingSession get() = if (hi) "आपका सेशन जाँचा जा रहा है..." else "Checking your session..."
    val signOutLabel get() = if (hi) "साइन आउट" else "Sign out"
    fun videoCountLabel(count: String) = if (hi) "$count वीडियो" else "$count videos"
    val syncStatsBtn get() = if (hi) "सिंक" else "Sync"
    fun msgChannelSynced(name: String) = if (hi) "चैनल डेटा अपडेट हुआ: $name" else "Synced metadata: $name"

    // AI Pre-Flight Scorer & Channel Fit Decision
    val aiPreflightTitle get() = if (hi) "AI प्री-फ़्लाइट स्कोर और चैनल फ़िट जाँच" else "AI Pre-Flight Score & Channel Fit"
    val aiPreflightDesc get() = if (hi) "अपलोड से पहले टाइटल/SEO को 0–100 पर स्कोर करें, हाँ/ना जाँच देखें और 5 चैनलों को फिट के हिसाब से रैंक करें।" else "Score title & SEO 0–100, run Yes/No readiness checks, and rank your channels before broadcasting."
    val aiRunCheckBtn get() = if (hi) "AI से स्कोर और चैनल रैंक जाँचें" else "Run AI Score & Fit Check"
    val aiChecking get() = if (hi) "Gemini स्कोर और चैनल फ़िट निकाल रहा है..." else "Gemini is scoring & ranking channels..."
    val aiOverallScore get() = if (hi) "कुल स्कोर" else "Overall"
    val aiHookScore get() = if (hi) "हुक/CTR" else "Hook"
    val aiSeoScore get() = if (hi) "SEO स्कोर" else "SEO"
    val aiCheckHook get() = if (hi) "टाइटल हुक मजबूत" else "Strong Title Hook"
    val aiCheckSeo get() = if (hi) "SEO और टैग तैयार" else "SEO & Tags Ready"
    val aiCheckReady get() = if (hi) "ब्रॉडकास्ट के लिए तैयार" else "Ready to Publish"
    val aiYes get() = if (hi) "हाँ" else "YES"
    val aiNo get() = if (hi) "नहीं" else "NO"
    val aiRecommendedPrivacy get() = if (hi) "सुझाई गई प्राइवेसी" else "Suggested Visibility"
    val aiSuggestedTitleLabel get() = if (hi) "बेहतर टाइटल सुझाव" else "Suggested High-CTR Title"
    val aiSuggestedTagsLabel get() = if (hi) "सुझाए गए टैग्स" else "Suggested Tags"
    val aiApplySuggestionsBtn get() = if (hi) "सुझाया टाइटल और टैग्स लागू करें" else "Apply Suggested Title & Tags"
    val aiSuggestionsAppliedMsg get() = if (hi) "AI द्वारा सुझाया टाइटल, टैग्स और प्राइवेसी लागू हो गए।" else "Applied AI-suggested title, tags, and visibility."
    val aiChannelFitTitle get() = if (hi) "AI चैनल रैंकिंग (सर्वश्रेष्ठ फ़िट पहले)" else "Channel Fit Ranking (Best Match First)"

    // AI Coach Chat
    val coachHeaderTitle get() = if (hi) "Cast5 AI क्रिएटर कोच" else "Cast5 AI Creator Coach"
    val coachHeaderDesc get() = if (hi) "अपने 5 YouTube चैनलों के लिए टाइटल, टैग्स, अपलोड रणनीति और ग्रोथ प्लान पूछें।" else "Ask Gemini for high-CTR titles, SEO tags, and multi-channel publishing strategy."
    val coachConnectedPrefix get() = if (hi) "जुड़े चैनल" else "Linked"
    val coachClearBtn get() = if (hi) "रीसेट" else "Clear"
    val coachWelcomeTitle get() = if (hi) "Gemini के साथ YouTube ग्रोथ चैट" else "Multi-Channel YouTube Strategy Chat"
    val coachStartersLabel get() = if (hi) "जल्दी शुरू करें:" else "Try asking:"
    val coachInputHint get() = if (hi) "टाइटल, SEO टैग या 5-चैनल प्लान पूछें..." else "Ask about titles, tags, or 5-channel strategy..."
    val coachSendDesc get() = if (hi) "संदेश भेजें" else "Send message"
    val coachThinking get() = if (hi) "Gemini लिख रहा है..." else "Gemini is typing..."
    val coachStarterPrompts: List<String>
        get() = if (hi) {
            listOf(
                "एक ही वीडियो को 5 अलग चैनलों पर बिना डुप्लीकेट समस्या के कैसे डालें?",
                "मेरे अगले टेक वीडियो के लिए 5 हाई-CTR हिंदी+अंग्रेज़ी टाइटल बताओ",
                "Shorts और लॉन्ग वीडियो के लिए बेस्ट अपलोड चेकलिस्ट दो",
                "डिस्क्रिप्शन और टैग्स से ज़्यादा सर्च व्यूज़ कैसे लाएँ?"
            )
        } else {
            listOf(
                "How do I publish one video across 5 channels without duplicate-content issues?",
                "Give me 5 high-CTR title ideas for my next tech tutorial",
                "Build a pre-upload checklist for Shorts + long-form broadcasts",
                "How should I structure my description and tags for YouTube Search?"
            )
        }

    // Settings, Support, Legal, Account Deletion & AI Reporting
    val settingsTitle get() = if (hi) "सेटिंग्स और सहायता" else "Settings & Support"
    val settingsAccountLabel get() = if (hi) "Google क्रिएटर अकाउंट" else "Creator Account"
    val backLabel get() = if (hi) "वापस" else "Back"
    val closeLabel get() = if (hi) "बंद करें" else "Close"
    val loadingLabel get() = if (hi) "लोड हो रहा है..." else "Loading..."
    val submittingLabel get() = if (hi) "सहेजा जा रहा है..." else "Submitting..."

    val faqTitle get() = if (hi) "मदद और अक्सर पूछे जाने वाले प्रश्न (FAQ)" else "Help & FAQ"
    val faqItems: List<Pair<String, String>>
        get() = if (hi) {
            listOf(
                "1 वीडियो 5 YouTube चैनलों पर एक साथ कैसे अपलोड होता है?" to
                    "चैनल (5) टैब में अपने 5 YouTube चैनल जोड़ें। फिर अपलोड टैब में वीडियो और जानकारी भरें — Cast5 Studio सभी चालू स्लॉट पर बैकग्राउंड में एक साथ Resumable Upload करता है।",
                "दूसरा चैनल जोड़ते समय 'Access blocked / Google verification' क्यों दिखता है?" to
                    "जब ऐप Testing मोड में होता है, तो Google Cloud Console → OAuth consent screen → Audience (Test users) में उस दूसरे चैनल का Gmail ID जोड़ना ज़रूरी होता है। जोड़ते ही वह तुरंत कनेक्ट हो जाएगा।",
                "शेड्यूल (Schedule) कैसे काम करता है?" to
                    "शेड्यूल चुनने पर वीडियो अभी Private रूप में YouTube पर अपलोड हो जाता है और आपके चुने गए समय पर YouTube द्वारा अपने-आप Public हो जाता है।",
                "मेरा Firebase डेटा कैसे सुरक्षित रहता है?" to
                    "आपके सपोर्ट संदेश और AI रिपोर्ट आपकी यूनीक Firebase User ID से जुड़े होते हैं। कोई दूसरा यूज़र आपका डेटा देख या बदल नहीं सकता।"
            )
        } else {
            listOf(
                "How does 1-to-5 channel broadcasting work?" to
                    "Link up to 5 YouTube channels in the Channels tab, pick one video in Upload, and Cast5 Studio runs parallel resumable uploads across every enabled slot.",
                "Why does a 2nd Gmail show 'Access blocked / Google verification'?" to
                    "While your OAuth consent screen is in Testing mode, add every channel's Gmail address under Google Cloud Console → OAuth consent screen → Test users.",
                "How does Scheduled Publishing work?" to
                    "Videos upload immediately as Private with a publishAt timestamp, and YouTube automatically publishes them at your scheduled date and time.",
                "How is my Firebase data protected?" to
                    "All support tickets and AI content flags are stored strictly under your unique Firebase Auth UID with zero-trust Firestore rules."
            )
        }

    val supportTitle get() = if (hi) "सपोर्ट से संपर्क करें (Contact Support)" else "Contact Support"
    val supportDesc get() = if (hi) "आपकी समस्या सीधे आपके खाते से जुड़े Firebase सपोर्ट लॉग में सुरक्षित सहेजी जाती है।" else "Submit a message saved securely under your account in Firebase."
    val supportCatGeneral get() = if (hi) "सामान्य" else "General"
    val supportCatChannel get() = if (hi) "चैनल लिंक" else "Channels"
    val supportCatUpload get() = if (hi) "अपलोड समस्या" else "Uploads"
    val supportCatSchedule get() = if (hi) "शेड्यूल" else "Schedule"
    val supportCatAccount get() = if (hi) "अकाउंट" else "Account"
    val supportEmailLabel get() = if (hi) "संपर्क ईमेल" else "Contact Email"
    val supportSubjectLabel get() = if (hi) "विषय (कम से कम 3 अक्षर)" else "Subject (min 3 chars)"
    val supportMessageLabel get() = if (hi) "संदेश (कम से कम 10 अक्षर)" else "Message (min 10 chars)"
    val supportSubmitBtn get() = if (hi) "सपोर्ट संदेश भेजें" else "Send Support Message"
    val supportHistoryTitle get() = if (hi) "आपके पिछले सपोर्ट संदेश" else "Your Recent Support Messages"
    val supportNoTickets get() = if (hi) "अभी तक कोई सपोर्ट संदेश नहीं भेजा गया है।" else "No support messages submitted yet."

    val legalSectionTitle get() = if (hi) "गोपनीयता और नियम" else "Legal & Policies"
    val privacyPolicyTitle get() = if (hi) "गोपनीयता नीति" else "Privacy Policy"
    val termsTitle get() = if (hi) "नियम और शर्तें" else "Terms & Conditions"
    val privacyPolicyBody get() = if (hi) {
        "Cast5 Studio गोपनीयता नीति\n\n" +
            "1. डेटा संग्रह: हम आपकी Google साइन-इन पहचान (UID और ईमेल), आपके द्वारा जोड़े गए YouTube चैनल प्रोफ़ाइल, सपोर्ट संदेश और AI फ़ीडबैक रिपोर्ट का उपयोग केवल ऐप की सेवाएँ देने के लिए करते हैं।\n\n" +
            "2. YouTube API उपयोग: वीडियो अपलोड और चैनल सूची YouTube Data API v3 के माध्यम से सीधे आपके अधिकृत OAuth टोकन का उपयोग करके चलती है। वीडियो फ़ाइलें हमारे सर्वर पर सहेजी नहीं जातीं।\n\n" +
            "3. यूज़र अलगाव: आपका Firebase डेटा सख्ती से आपकी यूनीक User ID से जुड़ा है। कोई अन्य यूज़र आपके दस्तावेज़ नहीं देख सकता।\n\n" +
            "4. डेटा हटाना: आप सेटिंग्स में जाकर कभी भी 'अकाउंट हटाएँ' बटन से अपना खाता और सारा Firebase डेटा स्थायी रूप से हटा सकते हैं।"
    } else {
        "Cast5 Studio Privacy Policy\n\n" +
            "1. Information We Collect: We use your Google Sign-In identity (Firebase UID and email), connected YouTube channel metadata, support messages you submit, and AI content reports solely to operate the app.\n\n" +
            "2. YouTube API Services: Video uploads and channel metadata syncing operate directly via YouTube Data API v3 using your authorized OAuth tokens. Your video files are never uploaded to third-party storage outside YouTube.\n\n" +
            "3. Strict User Isolation: All Firebase records are isolated under your unique User ID via security rules so only you can read or delete your data.\n\n" +
            "4. Account & Data Deletion: You may permanently delete your account and all associated Firebase records at any time from Settings → Delete Account."
    }
    val termsBody get() = if (hi) {
        "Cast5 Studio नियम और शर्तें\n\n" +
            "1. सेवा का उपयोग: आप अपने YouTube चैनलों पर वीडियो अपलोड करने के लिए YouTube की सेवा की शर्तों (YouTube Terms of Service) और कॉपीराइट नियमों का पालन करने के लिए स्वयं ज़िम्मेदार हैं।\n\n" +
            "2. AI सुझाव: Gemini AI द्वारा दिए गए टाइटल, SEO स्कोर और कोचिंग सुझाव केवल मार्गदर्शन के लिए हैं; प्रकाशित करने से पहले सामग्री की समीक्षा करना आपकी ज़िम्मेदारी है।\n\n" +
            "3. अनुचित सामग्री रिपोर्ट: किसी भी अनुचित या गलत AI उत्तर को आप 'रिपोर्ट / फ्लैग' बटन से रिपोर्ट कर सकते हैं।\n\n" +
            "4. खाता समाप्ति: आप किसी भी समय अपना खाता और जुड़ा हुआ डेटा हटा सकते हैं।"
    } else {
        "Cast5 Studio Terms & Conditions\n\n" +
            "1. Acceptable Use: By connecting YouTube channels and publishing videos with Cast5 Studio, you agree to comply with the YouTube Terms of Service and Google API Services User Data Policy.\n\n" +
            "2. AI-Generated Guidance: Scores, rankings, and creator coach responses generated by Gemini AI are advisory tools; you remain responsible for all published titles, tags, and videos.\n\n" +
            "3. Content Reporting: You may flag inappropriate or inaccurate AI outputs using the Report/Flag button on any AI result.\n\n" +
            "4. Termination: You can permanently delete your account and stored Firebase records at any time through Settings."
    }

    val deleteAccountTitle get() = if (hi) "अकाउंट स्थायी रूप से हटाएँ" else "Delete Account"
    val deleteAccountDesc get() = if (hi) "यह आपका Firebase खाता, सभी सपोर्ट टिकट, AI रिपोर्ट और जुड़े चैनल सेटअप हमेशा के लिए हटा देगा।" else "Permanently deletes your Firebase user account, support messages, AI reports, and local channel links."
    val deleteAccountBtn get() = if (hi) "मेरा अकाउंट और डेटा हटाएँ" else "Delete Account & Data"
    val deletingAccountLabel get() = if (hi) "अकाउंट हटाया जा रहा है..." else "Deleting account..."
    val deleteAccountConfirmTitle get() = if (hi) "क्या आप पक्का अकाउंट हटाना चाहते हैं?" else "Permanently Delete Account?"
    val deleteAccountConfirmDesc get() = if (hi) "यह कार्रवाई वापस नहीं हो सकती। आपका लॉग-इन खाता और सारा Firebase डेटा स्थायी रूप से मिटा दिया जाएगा।" else "This action cannot be undone. Your Firebase account and all user data will be permanently erased."
    val deleteAccountConfirmBtn get() = if (hi) "हाँ, स्थायी रूप से हटाएँ" else "Yes, Delete Permanently"

    val reportBtnLabel get() = if (hi) "रिपोर्ट" else "Report"
    val reportTitle get() = if (hi) "AI उत्तर रिपोर्ट करें" else "Report AI Response"
    val reportSubtitle get() = if (hi) "बताएँ कि यह AI सामग्री क्यों गलत या अनुचित है:" else "Tell us why this AI output should be flagged:"
    val reportReasonInaccurate get() = if (hi) "गलत / भ्रामक" else "Inaccurate"
    val reportReasonInappropriate get() = if (hi) "अनुचित" else "Inappropriate"
    val reportReasonHarmful get() = if (hi) "नुकसानदेह" else "Harmful"
    val reportReasonOther get() = if (hi) "अन्य" else "Other"
    val reportDetailsHint get() = if (hi) "अतिरिक्त विवरण (वैकल्पिक)" else "Additional details (optional)"
    val reportSubmitBtn get() = if (hi) "रिपोर्ट भेजें" else "Submit Report"

    // Dashboard & App Reviews Hub
    val dashboardTitle get() = if (hi) "स्टूडियो डैशबोर्ड" else "Studio Dashboard"
    val dashboardSubtitle get() = if (hi) "लाइव चैनल आँकड़े, अपलोड प्रदर्शन और ऐप रिव्यू बोर्ड" else "Live channel metrics, upload performance & app reviews"
    val kpiLinkedChannels get() = if (hi) "जुड़े चैनल" else "Linked Channels"
    val kpiCombinedSubs get() = if (hi) "कुल सब्सक्राइबर्स" else "Total Subscribers"
    val kpiPublishedUploads get() = if (hi) "सफल अपलोड" else "Published Tasks"
    val kpiSuccessRate get() = if (hi) "सफलता दर" else "Success Rate"
    val kpiActiveNow get() = if (hi) "सक्रिय अपलोड" else "Active Now"
    val kpiChannelVideos get() = if (hi) "कुल चैनल वीडियो" else "Channel Videos"
    val channelPulseTitle get() = if (hi) "चैनल पल्स (01–05)" else "Channel Pulse (01–05)"
    val recentBroadcastsTitle get() = if (hi) "हाल के ब्रॉडकास्ट" else "Recent Broadcasts"
    val viewAllQueue get() = if (hi) "कतार खोलें" else "Open Queue"
    val noBroadcastsYet get() = if (hi) "अभी कोई ब्रॉडकास्ट नहीं हुआ है — अपलोड टैब से वीडियो डालें।" else "No broadcasts yet — publish a video from Upload."
    val dashboardNoChannels get() = if (hi) "अपने चैनल का लाइव डेटा देखने के लिए कम से कम 1 YouTube चैनल जोड़ें।" else "Link a YouTube channel to see live stats here."

    val kaizenSectionTitle get() = if (hi) "कॉम्यूनिटी ऐप रिव्यू और सुझाव" else "Community App Reviews"
    val kaizenSectionDesc get() = if (hi) "सभी यूज़र के रिव्यू देखें, ज़रूरी सुझावों को Upvote (👍) करें, और टेक्स्ट व स्क्रीनशॉट के साथ अपना रिव्यू शेयर करें।" else "Browse community reviews, upvote (👍) the best ideas, and share feedback with text or screenshots."
    fun kaizenCreditsButtonLabel(contributorNames: List<String>, shippedCount: Int): String {
        val distinct = contributorNames.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        return when {
            distinct.isEmpty() -> if (hi) "ऐप रिव्यू • पहला रिव्यू लिखें" else "App Reviews • Write First Review"
            distinct.size == 1 -> if (hi) "ऐप रिव्यू • ${distinct[0]}" else "App Reviews • By ${distinct[0]}"
            else -> {
                val head = distinct.take(2).joinToString(", ")
                val extra = distinct.size - 2
                val suffix = if (extra > 0) " +$extra" else ""
                if (hi) {
                    if (shippedCount > 0) "रिव्यू अपडेट ($shippedCount) • $head$suffix"
                    else "ऐप रिव्यू • $head$suffix"
                } else {
                    if (shippedCount > 0) "Review Updates ($shippedCount) • $head$suffix"
                    else "App Reviews • $head$suffix"
                }
            }
        }
    }
    val kaizenSubmitBtn get() = if (hi) "रिव्यू दें (टेक्स्ट + फ़ोटो)" else "Write a Review"
    val kaizenBoardBtn get() = if (hi) "रिव्यू बोर्ड देखें" else "All Reviews"
    val kaizenDialogTitle get() = if (hi) "ऐप रिव्यू लिखें" else "Write an App Review"
    val kaizenDialogDesc get() = if (hi) "टेक्स्ट में अपना सुझाव लिखें और चाहें तो स्क्रीनशॉट या इमेज भी जोड़ें।" else "Share text feedback and optionally attach a screenshot or photo to help improve the app."
    val kaizenNameLabel get() = if (hi) "आपका नाम *" else "Your Name *"
    val kaizenPillarLabel get() = if (hi) "रिव्यू की श्रेणी" else "Review Category"
    val kaizenIssueLabel get() = if (hi) "क्या कमी / समस्या दिखी? *" else "What needs improvement? *"
    val kaizenProposalLabel get() = if (hi) "आपका रिव्यू और सुधार सुझाव (टेक्स्ट) *" else "Your Review & Suggestion *"
    val kaizenBenefitLabel get() = if (hi) "इससे ऐप कैसे बेहतर होगा? (वैकल्पिक)" else "How will this help? (Optional)"
    val kaizenSaveBtn get() = if (hi) "रिव्यू सबमिट करें" else "Submit Review"
    val kaizenStatusSubmitted get() = if (hi) "समीक्षा में" else "Submitted"
    val kaizenStatusImplemented get() = if (hi) "अपडेट में लागू ✓" else "Fixed in Update ✓"
    val kaizenMarkShippedBtn get() = if (hi) "अपडेट लागू करें" else "Mark Fixed"
    val kaizenVersionDialogTitle get() = if (hi) "अपडेट में सुधार चिह्नित करें" else "Mark Review Addressed"
    val kaizenVersionLabel get() = if (hi) "अपडेट वर्ज़न (जैसे v2.1)" else "Update Version (e.g. v2.1)"
    val kaizenContributorsTitle get() = if (hi) "यूज़र रिव्यू और सुझाव बोर्ड" else "User Reviews & Suggestions"
    val kaizenEmptyTitle get() = if (hi) "अभी कोई ऐप रिव्यू नहीं है" else "No App Reviews Yet"
    val kaizenEmptyDesc get() = if (hi) "पहला रिव्यू दें — टेक्स्ट और इमेज शेयर कर ऐप को बेहतर बनाने में मदद करें।" else "Submit the first review with text or an image to help make the app better."
    val kaizenSubmittedToast get() = if (hi) "रिव्यू सेव हुआ — धन्यवाद, आपका नाम रिव्यू बोर्ड में जुड़ गया है!" else "Review saved — thank you, your name is now on the Review Board!"
    val kaizenShippedToast get() = if (hi) "रिव्यू को अपडेट में सुधार चिह्नित किया गया ✓" else "Review marked as addressed in update ✓"
    fun kaizenByLine(name: String) = if (hi) "रिव्यू: $name" else "By $name"
    val kaizenDeleteDesc get() = if (hi) "रिव्यू हटाएँ" else "Delete review"
    val reviewAttachImageBtn get() = if (hi) "फ़ोटो / स्क्रीनशॉट जोड़ें" else "Attach Image / Screenshot"
    val reviewChangeImageBtn get() = if (hi) "फ़ोटो बदलें" else "Change Image"
    val reviewRemoveImageDesc get() = if (hi) "जुड़ी फ़ोटो हटाएँ" else "Remove attached image"
    val reviewImageAttachedLabel get() = if (hi) "स्क्रीनशॉट / फ़ोटो जुड़ी है" else "Screenshot / photo attached"
    val reviewImageEncodingLabel get() = if (hi) "इमेज तैयार हो रही है..." else "Preparing image..."
    val reviewShareBtn get() = if (hi) "शेयर करें" else "Share"
    val reviewShareChooserTitle get() = if (hi) "ऐप रिव्यू शेयर करें" else "Share App Review"
    val reviewShareHeader get() = if (hi) "Cast5 Studio ऐप रिव्यू और सुझाव" else "Cast5 Studio App Review"
    val reviewShareIssuePrefix get() = if (hi) "सुधार विषय" else "Area"
    val reviewShareBenefitPrefix get() = if (hi) "सुझाया लाभ" else "Expected impact"
    val reviewImagePreviewTitle get() = if (hi) "रिव्यू इमेज" else "Review Image"
    val reviewTapToZoomHint get() = if (hi) "बड़ा देखें" else "Tap to enlarge"
    val reviewImageInvalidError get() = if (hi) "यह इमेज पढ़ी नहीं जा सकी — कृपया दूसरी फ़ोटो चुनें।" else "Could not read this image — please pick another photo."
    val reviewFilterTopVoted get() = if (hi) "टॉप वोटेड" else "Top Voted"
    val reviewFilterNewest get() = if (hi) "नए रिव्यू" else "Newest"
    val reviewFilterMine get() = if (hi) "मेरे रिव्यू" else "My Reviews"
    val reviewUpvoteDesc get() = if (hi) "रिव्यू को अपवोट करें" else "Upvote review"
    val reviewEmptyFilterMine get() = if (hi) "आपने अभी कोई रिव्यू नहीं दिया है — ऊपर 'रिव्यू दें' से शुरू करें।" else "You haven't posted a review yet — tap 'Write a Review' above."
    val reviewCommunityBadge get() = if (hi) "कॉम्यूनिटी" else "Community"
    fun kaizenPillarLabelFor(pillar: String): String = when (pillar) {
        "ui_ux" -> "UI / UX"
        "upload_speed" -> if (hi) "अपलोड स्पीड" else "Upload Speed"
        "thumbnails_seo" -> if (hi) "थंबनेल और SEO" else "Thumbnails & SEO"
        "scheduling" -> if (hi) "शेड्यूलिंग" else "Scheduling"
        "ai_coach" -> "AI Coach"
        else -> if (hi) "अन्य" else "Other"
    }

    // YouTube Shorts Mode & Video Aspect Detection
    val uploadModeLabel get() = if (hi) "वीडियो फॉर्मेट (YouTube Short या सामान्य)" else "Video Format"
    val modeStandardVideo get() = if (hi) "सामान्य वीडियो (16:9)" else "Standard Video"
    val modeYoutubeShort get() = if (hi) "YouTube Short (#Shorts)" else "YouTube Short (#Shorts)"
    val shortDetectedBadge get() = if (hi) "Short वीडियो मिला (9:16)" else "Short Detected"
    val shortsBadgeLabel get() = "#Shorts"
    val shortHelperNote get() = if (hi) "#Shorts टैग ऑटो-जुड़ेगा ताकि सभी चैनलों पर वीडियो YouTube Shorts फ़ीड में जाए।" else "Auto-adds #Shorts metadata so YouTube routes this upload to the Shorts feed."
    val shortRatioWarning get() = if (hi) "सुझाव: YouTube Shorts के लिए वर्टिकल (9:16) या स्क्वेयर वीडियो सबसे बेहतर काम करता है।" else "Tip: Vertical (9:16) or square video is recommended for YouTube Shorts."
    val shortDurationWarning get() = if (hi) "ध्यान दें: वीडियो 3 मिनट से लंबा है — YouTube इसे सामान्य वीडियो मान सकता है।" else "Note: Video exceeds 3 minutes — YouTube may classify it as standard long-form."

    // Thumbnail Validation & Retry
    fun thumbSpecsLabel(w: Int, h: Int, sizeStr: String) =
        if (w > 0 && h > 0) "${w}×${h} • $sizeStr" else sizeStr
    val thumbOverLimitNote get() = if (hi) "2 MB से बड़ा — अपलोड से पहले अपने-आप < 1.8 MB कंप्रेस होगा" else "Over 2 MB — auto-compresses under 1.8 MB before upload"
    val thumbRatioWarning get() = if (hi) "सुझाव: 16:9 (1280×720) थंबनेल YouTube पर बिना कटे दिखता है।" else "Tip: 16:9 (1280×720) thumbnail avoids cropping on YouTube."
    val retryThumbnailBtn get() = if (hi) "थंबनेल पुनः अपलोड" else "Retry Thumbnail"
    val thumbRetryingMsg get() = if (hi) "थंबनेल दोबारा अपलोड हो रहा है..." else "Retrying thumbnail upload..."

    // Draft Auto-Save & Metadata Templates
    val draftAutoSavedBadge get() = if (hi) "ड्राफ्ट ऑटो-सेव ✓" else "Draft Auto-Saved ✓"
    val clearDraftBtn get() = if (hi) "साफ़ करें" else "Reset Draft"
    val templatesBtn get() = if (hi) "टेम्पलेट्स" else "Templates"
    val templatesDialogTitle get() = if (hi) "मेटाडेटा टेम्पलेट्स" else "Metadata Templates"
    val saveCurrentTemplateBtn get() = if (hi) "मौजूदा जानकारी टेम्पलेट में सेव करें" else "Save Current as Template"
    val templateNameHint get() = if (hi) "टेम्पलेट नाम (जैसे Daily Shorts / Tech Review)" else "Template name (e.g. Daily Shorts)"
    val saveTemplateBtn get() = if (hi) "टेम्पलेट सेव करें" else "Save Template"
    val templateSavedMsg get() = if (hi) "टेम्पलेट सेव हो गया ✓" else "Template saved ✓"
    val templateAppliedMsg get() = if (hi) "टेम्पलेट लागू हो गया!" else "Template applied!"
    val noTemplatesYet get() = if (hi) "अभी कोई सेव किया टेम्पलेट नहीं है। ऊपर अपना पहला टेम्पलेट सेव करें या नीचे स्टार्टर प्रीसेट चुनें।" else "No saved templates yet. Save your current fields above or pick a quick starter preset below."
    val templateQuickPresetsTitle get() = if (hi) "1-टैप स्टार्टर प्रीसेट" else "Quick Starter Presets"
    val templatePresetShortsTitle get() = if (hi) "YouTube Shorts" else "YouTube Shorts"
    val templatePresetTechTitle get() = if (hi) "टेक / ट्यूटोरियल" else "Tech / Tutorial"
    val templatePresetVlogTitle get() = if (hi) "डेली व्लॉग" else "Daily Vlog"

    // Wi-Fi Only, Queue Cancel, Token Health Check, Duplicate Guard & Channel Suffix
    val wifiOnlyTitle get() = if (hi) "केवल Wi-Fi से अपलोड करें" else "Upload on Wi-Fi Only"
    val wifiOnlyDesc get() = if (hi) "चालू होने पर 5 चैनलों के बड़े अपलोड केवल Wi-Fi नेटवर्क पर चलेंगे (मोबाइल डेटा बचेगा)।" else "When enabled, large multi-channel uploads wait for an unmetered Wi-Fi connection."
    val wifiOnlyChip get() = if (hi) "केवल Wi-Fi" else "Wi-Fi Only"
    val cancelUploadBtn get() = if (hi) "रोकें" else "Cancel"
    val cancelBatchDesc get() = if (hi) "सक्रिय अपलोड रद्द करें" else "Cancel active uploads"
    val uploadCancelledMsg get() = if (hi) "अपलोड रद्द कर दिया गया।" else "Upload cancelled."

    val checkingTokensMsg get() = if (hi) "चैनलों का लॉग-इन टोकन जाँचा जा रहा है..." else "Verifying channel tokens before staging..."
    val tokenIssueTitle get() = if (hi) "चैनल टोकन री-ऑथ आवश्यक है" else "Channel Re-Auth Required"
    fun tokenIssueDesc(channelList: String) = if (hi) {
        "नीचे दिए चैनलों का YouTube टोकन एक्सपायर हो गया है। वीडियो कॉपी करने से पहले कृपया Channels टैब से 'Re-auth' करें:\n\n$channelList"
    } else {
        "The YouTube OAuth token expired for:\n\n$channelList\n\nPlease re-authorize them in Channels before uploading."
    }

    val duplicateTitle get() = if (hi) "मिलता-जुलता वीडियो पहले से अपलोड है" else "Possible Duplicate Broadcast"
    fun duplicateDesc(videoTitle: String) = if (hi) {
        "\"$videoTitle\" नाम और इसी फ़ाइल के साथ हाल ही में अपलोड हो चुका है। क्या आप इसे दोबारा अपलोड करना चाहते हैं?"
    } else {
        "A broadcast matching this video file and title (\"$videoTitle\") was already queued recently. Upload anyway?"
    }
    val uploadAnywayBtn get() = if (hi) "हाँ, फिर भी अपलोड करें" else "Upload Anyway"

    val channelSuffixTitle get() = if (hi) "चैनल-विशेष टैग / लिंक" else "Channel Custom Suffix"
    val channelSuffixHint get() = if (hi) "जैसे #MySecondChannel या Subscribe लिंक" else "e.g. #ChannelTwo or Subscribe CTA"
    val editSuffixBtn get() = if (hi) "टैग" else "Suffix"
    val saveLabel get() = if (hi) "सेव करें" else "Save"

    // Dashboard Views, Pull-to-Refresh & Daily API Quota
    val kpiCombinedViews get() = if (hi) "कुल चैनल व्यूज़" else "Total Views"
    fun viewsCountLabel(views: String) = if (hi) "$views व्यूज़" else "$views views"
    val dashboardPullHint get() = if (hi) "रीफ़्रेश करने के लिए नीचे स्वाइप करें" else "Swipe down to refresh Studio stats"
    fun dashboardSyncedToast(count: Int) = if (hi) {
        if (count > 0) "$count चैनल के व्यूज़ और सब्सक्राइबर्स अपडेट हो गए ✓"
        else "कोई जुड़ा हुआ YouTube चैनल नहीं मिला।"
    } else {
        if (count > 0) "Synced live views & subscribers across $count channels ✓"
        else "No linked channels to refresh."
    }
    val quotaMeterTitle get() = if (hi) "आज का YouTube API कोटा" else "Daily YouTube API Quota"
    fun quotaUsedSummary(used: Int, limit: Int) = if (hi) {
        "$used / $limit यूनिट उपयोग"
    } else {
        "$used / $limit units used today"
    }
    fun quotaRemainingUploads(remaining: Int) = if (hi) {
        "लगभग $remaining वीडियो अपलोड शेष"
    } else {
        "~$remaining video uploads remaining"
    }
    fun dashboardShortsChip(count: Int) = if (hi) "$count Shorts" else "$count Shorts"
    fun dashboardScheduledChip(count: Int) = if (hi) "$count शेड्यूल्ड" else "$count Scheduled"

    // Settings Default Privacy & Share Intent
    val defaultPrivacyTitle get() = if (hi) "डिफ़ॉल्ट वीडियो प्राइवेसी" else "Default Video Visibility"
    val defaultPrivacyDesc get() = if (hi) "नए वीडियो ड्राफ़्ट के लिए अपने-आप चुनी जाने वाली प्राइवेसी सेटिंग।" else "Automatically pre-selected visibility for every new upload draft."
    val sharedVideoLoadedMsg get() = if (hi) "शेयर किया गया वीडियो अपलोड के लिए तैयार है ✓" else "Shared video loaded into Upload Hub ✓"

    // Resumable Checkpoint & Queue Search / Filters / Copy Links
    fun resumingCheckpointNote(percent: Int) = if (hi) {
        "चेकपॉइंट सेव है ($percent%) — Retry पर यहीं से आगे बढ़ेगा"
    } else {
        "Checkpoint saved at $percent% — Retry resumes mid-file"
    }
    val queueSearchHint get() = if (hi) "टाइटल या चैनल खोजें..." else "Search by title or channel..."
    val queueFilterAll get() = if (hi) "सभी" else "All"
    val queueFilterActive get() = if (hi) "सक्रिय" else "Active"
    val queueFilterFailed get() = if (hi) "विफल" else "Failed"
    val queueFilterShorts get() = if (hi) "Shorts" else "Shorts"
    val queueFilterEmpty get() = if (hi) "इस फ़िल्टर से मेल खाने वाला कोई अपलोड नहीं मिला।" else "No broadcasts match your search or filter."
    val copyAllLinksBtn get() = if (hi) "सभी लिंक कॉपी करें" else "Copy All Links"
    fun copiedAllLinksMsg(count: Int) = if (hi) "$count YouTube वीडियो लिंक कॉपी हो गए ✓" else "Copied $count YouTube video links ✓"

    // YouTube Feed Preview & AI Thumbnail Hook
    val feedPreviewTitle get() = if (hi) "YouTube फ़ीड प्रीव्यू" else "YouTube Feed Preview"
    val feedPreviewUntitled get() = if (hi) "आपका वीडियो टाइटल यहाँ दिखेगा..." else "Your video title appears here..."
    val feedPreviewChannelFallback get() = if (hi) "आपका YouTube चैनल" else "Your YouTube Channel"
    val aiThumbnailHookLabel get() = if (hi) "थंबनेल टेक्स्ट हुक सुझाव" else "Thumbnail Visual Hook"

    // Video Playback & Thumbnail Preview Dialog
    val previewVideoBtn get() = if (hi) "प्रीव्यू / चलाएँ" else "Preview"
    val previewDialogTitle get() = if (hi) "ब्रॉडकास्ट प्रीव्यू" else "Broadcast Preview"
    val tabVideoPlayback get() = if (hi) "वीडियो चलाएँ" else "Video Playback"
    val tabThumbnailPreview get() = if (hi) "थंबनेल प्रीव्यू" else "Thumbnail Check"
    val playDesc get() = if (hi) "वीडियो चलाएँ" else "Play video"
    val pauseDesc get() = if (hi) "वीडियो रोकें" else "Pause video"
    val replayDesc get() = if (hi) "फिर से चलाएँ" else "Replay video"
    val muteDesc get() = if (hi) "आवाज़ बंद करें" else "Mute audio"
    val unmuteDesc get() = if (hi) "आवाज़ चालू करें" else "Unmute audio"
    val previewDoneBtn get() = if (hi) "तैयार है" else "Looks Good"
    val previewThumbnailSourceCustom get() = if (hi) "कस्टम थंबनेल सक्रिय" else "Custom Thumbnail Active"
    val previewThumbnailSourceFrame get() = if (hi) "ऑटो वीडियो फ़्रेम प्रीव्यू" else "Auto Video Frame Preview"
    val previewPlaybackError get() = if (hi) "इस डिवाइस पर यह वीडियो फॉर्मेट प्रीव्यू में नहीं चल सका, लेकिन आप इसे अपलोड कर सकते हैं।" else "Unable to play this video format in preview, though it can still be uploaded."
    val previewNoVideoSelected get() = if (hi) "प्रीव्यू करने के लिए पहले कोई वीडियो चुनें।" else "Select a video first to preview playback."
    val previewNoThumbnailYet get() = if (hi) "अभी कोई कस्टम थंबनेल या वीडियो फ़्रेम उपलब्ध नहीं है।" else "No thumbnail or video frame available yet."
    fun previewReadinessSummary(enabledChannels: Int, privacy: String) = if (hi) {
        "$enabledChannels/5 चैनल • ${privacy.uppercase()}"
    } else {
        "$enabledChannels/5 Channels • ${privacy.uppercase()}"
    }

    // Settings Dark Mode Toggle
    val darkModeTitle get() = if (hi) "डार्क मोड (स्टूडियो थीम)" else "Dark Mode"
    val darkModeDesc get() = if (hi) "कम रोशनी में आरामदायक स्टूडियो प्रबंधन के लिए डार्क थीम चालू रखें।" else "Keep dark studio theme enabled for comfortable low-light management."

    // Personal Profile / Reels: Share to Facebook + Scheduled Reminder
    val shareToFacebookTitle get() = if (hi) "Facebook / Reels पर शेयर करें" else "Share to Facebook / Reels"
    val shareFacebookBtn get() = if (hi) "Facebook / Reels" else "Share to Facebook"
    val shareFacebookDesc get() = if (hi) "पर्सनल प्रोफ़ाइल, Reels या Page पर 1 टैप में पोस्ट करने के लिए सीधे Facebook ऐप खोलें (कैप्शन अपने-आप कॉपी होगा)।" else "Opens Facebook directly for Personal Profile, Reels, or Page posting (caption copied automatically)."
    val fbScheduleToggleTitle get() = if (hi) "तय समय पर Facebook / Reels रिमाइंडर भी भेजें" else "Also send Facebook / Reels reminder at scheduled time"
    val fbScheduleToggleDesc get() = if (hi) "Meta नीति के कारण पर्सनल प्रोफ़ाइल पर बैकग्राउंड ऑटो-पोस्ट बंद है — तय समय पर नोटिफिकेशन टैप करते ही वीडियो Facebook में खुल जाएगा।" else "Meta blocks background auto-posting on personal profiles — tapping the reminder notification opens this video straight in Facebook."
    val scheduleFbOnlyBtn get() = if (hi) "Facebook रिमाइंडर सेट करें" else "Schedule FB Reminder"
    val fbOpenedCaptionCopiedMsg get() = if (hi) "Facebook खुल गया — टाइटल और #Tags क्लिपबोर्ड में कॉपी हो गए हैं ✓" else "Facebook opened — title & #tags copied to clipboard ✓"
    val fbShareFailedMsg get() = if (hi) "इस डिवाइस पर Facebook शेयर करने के लिए ऐप नहीं मिला।" else "Could not find Facebook or a compatible share app."
    fun fbReminderScheduledMsg(whenText: String) = if (hi) {
        "Facebook / Reels रिमाइंडर सेट हो गया ($whenText) ✓"
    } else {
        "Facebook / Reels reminder scheduled for $whenText ✓"
    }
    val shareFbVideoQueueBtn get() = if (hi) "FB / Reels शेयर" else "Share Video FB"
    val shareFbLinkQueueBtn get() = if (hi) "FB लिंक शेयर" else "Share Link FB"
    val remindFbBatchBtn get() = if (hi) "FB रिमाइंडर" else "FB Remind"
    val fbFileMissingMsg get() = if (hi) "इस अपलोड की स्थानीय वीडियो फ़ाइल हटाई जा चुकी है; आप YouTube लिंक शेयर कर सकते हैं।" else "Local video file was cleaned up; you can still share the YouTube link to Facebook."

    // YouTube Playlist Auto-Select
    val playlistBtnLabel get() = if (hi) "प्लेलिस्ट" else "Playlist"
    val playlistNoneLabel get() = if (hi) "कोई नहीं (ऑटो-ऐड बंद)" else "None (Don't add to playlist)"
    val playlistChipPrefix get() = if (hi) "प्लेलिस्ट" else "Playlist"
    fun playlistPickerTitle(channelName: String) = if (hi) {
        "प्लेलिस्ट चुनें • $channelName"
    } else {
        "Select Playlist • $channelName"
    }
    val playlistPickerSubtitle get() = if (hi) {
        "अपलोड पूरा होते ही वीडियो अपने-आप चुनी गई प्लेलिस्ट में जुड़ जाएगा।"
    } else {
        "Uploaded videos are automatically added to this playlist once upload completes."
    }
    val playlistLoadingMsg get() = if (hi) "YouTube से प्लेलिस्ट लोड हो रही हैं..." else "Fetching channel playlists from YouTube..."
    val playlistEmptyMsg get() = if (hi) {
        "इस चैनल पर अभी कोई प्लेलिस्ट नहीं मिली। पहले YouTube पर एक प्लेलिस्ट बनाएँ।"
    } else {
        "No playlists found on this channel yet. Create a playlist on YouTube first."
    }
    val playlistRefreshBtn get() = if (hi) "रीफ़्रेश" else "Refresh"
    val playlistReauthNotice get() = if (hi) {
        "नोट: पहले से जुड़े चैनलों पर ऑटो-ऐड के लिए Channels में बस 1 बार 'Re-auth' करें।"
    } else {
        "Tip: Previously linked channels need 1x Re-auth in Channels for playlist write permission."
    }
    val playlistScopeErrorHint get() = if (hi) {
        "प्लेलिस्ट अनुमति की कमी (403) — Channels टैब में जाकर इस चैनल पर 'Re-auth' करें।"
    } else {
        "Playlist permission missing (403) — tap Re-auth on this channel in Channels."
    }
    fun playlistSelectedMsg(title: String) = if (hi) {
        "ऑटो-प्लेलिस्ट सेट: $title ✓"
    } else {
        "Auto-playlist set: $title ✓"
    }
    val playlistClearedMsg get() = if (hi) "ऑटो-प्लेलिस्ट हटा दी गई।" else "Auto-playlist cleared."
    fun playlistAppliedBadge(title: String) = if (hi) "प्लेलिस्ट: $title ✓" else "Playlist: $title ✓"
    fun playlistFailedBadge(title: String) = if (hi) "प्लेलिस्ट विफल: $title" else "Playlist failed: $title"
    fun playlistPendingBadge(title: String) = if (hi) "प्लेलिस्ट लक्ष्य: $title" else "Target playlist: $title"
    val retryPlaylistBtn get() = if (hi) "प्लेलिस्ट जोड़ें" else "Retry Playlist"
    val playlistRetryingMsg get() = if (hi) "वीडियो को प्लेलिस्ट में फिर से जोड़ा जा रहा है..." else "Retrying playlist insertion..."
    fun playlistVideoCount(count: Int) = if (hi) "$count वीडियो" else "$count videos"

    // Rich 5-Channel Analytics Tab
    val tabAnalytics get() = if (hi) "आँकड़े" else "Analytics"
    val analyticsTitle get() = if (hi) "ब्रॉडकास्ट एनालिटिक्स" else "Broadcast Analytics"
    val analyticsSubtitle get() = if (hi) "सभी 5 जुड़े YouTube चैनलों की सफलता दर, कुल व्यूज़ और डिलीवरी स्थिति" else "Success rates, total views & delivery status across all 5 channels"
    val analyticsRefreshBtn get() = if (hi) "सिंक करें" else "Sync Stats"
    val analyticsFilterAll get() = if (hi) "सभी समय" else "All Time"
    val analyticsFilter7d get() = if (hi) "7 दिन" else "7 Days"
    val analyticsFilter30d get() = if (hi) "30 दिन" else "30 Days"
    val analyticsKpiSuccess get() = if (hi) "सफलता दर" else "Success Rate"
    val analyticsKpiViews get() = if (hi) "कुल व्यूज़ (5 CH)" else "Total Views"
    val analyticsKpiDeliveries get() = if (hi) "कुल डिलीवरी" else "Deliveries"
    val analyticsKpiActiveSlots get() = if (hi) "सक्रिय चैनल" else "Active Channels"
    fun analyticsTasksSummary(done: Int, total: Int) = if (hi) "$done / $total सफल" else "$done / $total ok"
    fun analyticsBatchesCount(count: Int) = if (hi) "$count ब्रॉडकास्ट" else "$count broadcasts"
    val analyticsDonutTitle get() = if (hi) "ब्रॉडकास्ट डिलीवरी स्थिति" else "Broadcast Delivery Status"
    val analyticsDonutEmpty get() = if (hi) "इस अवधि में अभी कोई अपलोड डिलीवरी नहीं हुई है।" else "No upload deliveries recorded in this timeframe yet."
    val analyticsPublishedLabel get() = if (hi) "प्रकाशित" else "Published"
    val analyticsInProgressLabel get() = if (hi) "प्रगति में" else "In Progress"
    val analyticsFailedLabel get() = if (hi) "विफल" else "Failed"
    val analyticsCancelledLabel get() = if (hi) "रद्द" else "Cancelled"
    fun analyticsThumbRate(applied: Int, expected: Int) = if (hi) {
        "थंबनेल: $applied/$expected"
    } else {
        "Thumbnails: $applied/$expected"
    }
    fun analyticsPlaylistRate(applied: Int, target: Int) = if (hi) {
        "प्लेलिस्ट: $applied/$target"
    } else {
        "Playlists: $applied/$target"
    }
    val analyticsViewsShareTitle get() = if (hi) "5 चैनलों में व्यूज़ वितरण" else "Total Views Across 5 Channels"
    val analyticsViewsNoChannels get() = if (hi) "लाइव व्यूज़ और सब्सक्राइबर तुलना देखने के लिए अपने YouTube चैनल जोड़ें।" else "Connect YouTube channels to compare live views and audience share."
    val analyticsTopViewsBadge get() = if (hi) "शीर्ष व्यूज़" else "Top Views"
    val analyticsTopSuccessBadge get() = if (hi) "शीर्ष सफलता" else "Best Reliability"
    fun analyticsViewsShareLabel(pct: Int, viewsText: String) = if (hi) {
        "$viewsText • $pct% हिस्सा"
    } else {
        "$viewsText • $pct% share"
    }
    val analyticsChannelBreakdownTitle get() = if (hi) "5-चैनल डिलीवरी और सफलता दर" else "5-Channel Success & Delivery Health"
    val analyticsUnlinkedSlotTitle get() = if (hi) "खाली स्लॉट — अभी जुड़ा नहीं" else "Unlinked Slot"
    val analyticsHealthActive get() = if (hi) "सक्रिय" else "Active"
    val analyticsHealthPaused get() = if (hi) "पॉज़्ड" else "Paused"
    val analyticsHealthUnlinked get() = if (hi) "खाली" else "Empty"
    val analyticsLastDeliveryPrefix get() = if (hi) "आख़िरी अपलोड" else "Last delivery"
    val analyticsNoDeliveriesYet get() = if (hi) "अभी कोई अपलोड इतिहास नहीं" else "No deliveries yet"
    val analyticsMatrixTitle get() = if (hi) "हाल के ब्रॉडकास्ट × 5 चैनल मैट्रिक्स" else "5-Channel Delivery Matrix"
    val analyticsMatrixDesc get() = if (hi) "हर ब्रॉडकास्ट का स्लॉट 01 से 05 तक डिलीवरी स्टेटस" else "Per-slot delivery outcome across your latest broadcasts"
    val analyticsMatrixEmpty get() = if (hi) "पहला मल्टी-चैनल अपलोड करने के बाद यहाँ मैट्रिक्स दिखेगा।" else "Queue a multi-channel upload to inspect slot-by-slot delivery."

    // Interface Clarity Labels (3-Step Upload, Stats Segmented Switcher & Queue Strip)
    val stepMediaTitle get() = if (hi) "01 • वीडियो और फॉर्मेट" else "01 • Media & Format"
    val stepDetailsTitle get() = if (hi) "02 • जानकारी और प्राइवेसी" else "02 • Details & Visibility"
    val stepPublishTitle get() = if (hi) "03 • AI जाँच और 5 चैनल" else "03 • AI Check & Channels"
    val showFeedPreviewBtn get() = if (hi) "YouTube फ़ीड प्रीव्यू देखें" else "Show YouTube Preview"
    val hideFeedPreviewBtn get() = if (hi) "प्रीव्यू छिपाएँ" else "Hide Preview"
    val moreOptionsTitle get() = if (hi) "कैटेगरी, Kids और Wi-Fi विकल्प" else "Category, Kids & Wi-Fi"
    val statsTabAnalytics get() = if (hi) "5-CH एनालिटिक्स" else "5-CH Analytics"
    val statsTabOverview get() = if (hi) "ओवरव्यू और रिव्यू" else "Overview & Reviews"
    val queueSummaryDone get() = if (hi) "सफल" else "Done"
    val queueSummaryActive get() = if (hi) "जारी" else "Active"
    val queueSummaryFailed get() = if (hi) "विफल" else "Failed"
}
