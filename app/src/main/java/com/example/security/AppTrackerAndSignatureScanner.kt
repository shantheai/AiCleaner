package com.example.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.domain.model.ApkSignatureReport
import com.example.domain.model.AppTrackerReport
import com.example.domain.model.ScannedFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.util.zip.ZipFile

/**
 * Purely offline Android App Tracker & APK Signing Certificate Engine (Zero Internet):
 * 1. Offline App Tracker & SDK Scanner (Exodus-style):
 *    Inspects installed user APKs' classes*.dex & zip entries against a curated offline registry
 *    of 30+ advertising, analytics, attribution, and crash telemetry SDKs.
 * 2. APK Signing Certificate & Tamper Verifier:
 *    Reads real X.509 signing certificates via PackageManager (GET_SIGNING_CERTIFICATES / GET_SIGNATURES),
 *    computes SHA-256 certificate fingerprints, warns on Android Debug keys, and flags signature
 *    mismatches between downloaded .apk files and currently installed versions of the same package.
 */
class AppTrackerAndSignatureScanner(private val context: Context) {

    data class TrackerSignature(
        val name: String,
        val category: String,
        val markers: List<String>
    )

    companion object {
        /** Curated 96+ offline advertising, analytics, attribution, session-replay, push, ad-verification & location-broker SDK registry. */
        val TRACKER_DATABASE: List<TrackerSignature> = listOf(
            // Google & Firebase
            TrackerSignature("Google Firebase Analytics", "Analytics", listOf("com/google/firebase/analytics", "com.google.firebase.analytics")),
            TrackerSignature("Google Crashlytics", "Crash Telemetry", listOf("com/google/firebase/crashlytics", "com.google.firebase.crashlytics")),
            TrackerSignature("Google Firebase Performance", "Telemetry", listOf("com/google/firebase/perf", "com.google.firebase.perf")),
            TrackerSignature("Google AdMob / GMS Ads", "Advertising", listOf("com/google/android/gms/ads", "com.google.android.gms.ads")),
            TrackerSignature("Google Tag Manager", "Analytics", listOf("com/google/android/gms/tagmanager", "com.google.android.gms.tagmanager")),
            TrackerSignature("Google Analytics Legacy", "Analytics", listOf("com/google/android/gms/analytics", "com.google.android.gms.analytics")),
            TrackerSignature("Google IMA Ads", "Advertising", listOf("com/google/ads/interactivemedia", "com.google.ads.interactivemedia")),

            // Meta / Social
            TrackerSignature("Meta / Facebook SDK", "Social & Ads", listOf("com/facebook/appevents", "com/facebook/ads", "com.facebook.FacebookSdk")),
            TrackerSignature("Facebook Audience Network", "Advertising", listOf("com/facebook/ads/AudienceNetworkAds", "com.facebook.ads.AudienceNetworkAds")),
            TrackerSignature("TikTok Business SDK", "Attribution", listOf("com/tiktok/appevents", "com.tiktok.TikTokBusinessSdk")),
            TrackerSignature("Snap Kit / Snap Ads", "Social & Ads", listOf("com/snapchat/kit/sdk", "com.snap.adkit")),
            TrackerSignature("Twitter / X MoPub", "Advertising", listOf("com/mopub/mobileads", "com.mopub.mobileads")),
            TrackerSignature("VK MyTarget / MyTracker", "Advertising", listOf("com/my/target/", "com/my/tracker/")),
            TrackerSignature("Tencent Bugly", "Crash Telemetry", listOf("com/tencent/bugly/", "com.tencent.bugly.")),
            TrackerSignature("Tencent MTA / Beacon", "Analytics", listOf("com/tencent/stat/", "com/tencent/beacon/")),
            TrackerSignature("Umeng Analytics (Alibaba)", "Analytics", listOf("com/umeng/analytics", "com/umeng/commonsdk")),

            // Attribution & Deep Linking
            TrackerSignature("AppsFlyer", "Attribution", listOf("com/appsflyer/", "com.appsflyer.")),
            TrackerSignature("Adjust", "Attribution", listOf("com/adjust/sdk", "com.adjust.sdk")),
            TrackerSignature("Branch.io", "Attribution", listOf("io/branch/referral", "io.branch.referral")),
            TrackerSignature("Kochava", "Attribution", listOf("com/kochava/tracker", "com.kochava.")),
            TrackerSignature("Singular", "Attribution", listOf("com/singular/sdk", "com.singular.sdk")),
            TrackerSignature("Tenjin", "Attribution", listOf("com/tenjin/android", "com.tenjin.android")),
            TrackerSignature("Tune / MarketingCloud", "Attribution", listOf("com/tune/", "com/mobileapptracker/")),
            TrackerSignature("Airbridge", "Attribution", listOf("co/ab180/airbridge", "co.ab180.airbridge")),
            TrackerSignature("Apphud", "Attribution", listOf("com/apphud/sdk", "com.apphud.sdk")),
            TrackerSignature("RevenueCat", "Subscription Analytics", listOf("com/revenuecat/purchases", "com.revenuecat.purchases")),
            TrackerSignature("Adapty", "Subscription Analytics", listOf("com/adapty/", "com.adapty.")),
            TrackerSignature("Qonversion", "Subscription Analytics", listOf("com/qonversion/android", "com.qonversion.")),

            // Ad Networks & Mediation
            TrackerSignature("AppLovin MAX", "Advertising", listOf("com/applovin/", "com.applovin.")),
            TrackerSignature("Unity Ads", "Advertising", listOf("com/unity3d/ads", "com.unity3d.ads")),
            TrackerSignature("ironSource / LevelPlay", "Advertising", listOf("com/ironsource/mediationsdk", "com.ironsource.")),
            TrackerSignature("Vungle / Liftoff", "Advertising", listOf("com/vungle/ads", "com/vungle/warren")),
            TrackerSignature("ByteDance Pangle", "Advertising", listOf("com/bytedance/sdk/openadsdk", "com/pgl/ssdk")),
            TrackerSignature("InMobi", "Advertising", listOf("com/inmobi/ads", "com.inmobi.")),
            TrackerSignature("Chartboost", "Advertising", listOf("com/chartboost/sdk", "com.chartboost.")),
            TrackerSignature("Start.io (StartApp)", "Advertising", listOf("com/startapp/sdk", "com.startapp.")),
            TrackerSignature("Mintegral", "Advertising", listOf("com/mbridge/msdk", "com.mbridge.")),
            TrackerSignature("Digital Turbine / Fyber", "Advertising", listOf("com/fyber/inneractive", "com/digitalturbine/ignite")),
            TrackerSignature("AdColony", "Advertising", listOf("com/adcolony/sdk", "com.adcolony.sdk")),
            TrackerSignature("Tapjoy", "Advertising", listOf("com/tapjoy/", "com.tapjoy.")),
            TrackerSignature("Smaato", "Advertising", listOf("com/smaato/sdk", "com.smaato.sdk")),
            TrackerSignature("Criteo", "Advertising", listOf("com/criteo/publisher", "com.criteo.")),
            TrackerSignature("Amazon Publisher Services", "Advertising", listOf("com/amazon/device/ads", "com.amazon.aps.ads")),
            TrackerSignature("BidMachine", "Advertising", listOf("io/bidmachine/", "io.bidmachine.")),
            TrackerSignature("Bigo Ads", "Advertising", listOf("sg/bigo/ads", "sg.bigo.ads")),
            TrackerSignature("Ogury", "Advertising", listOf("com/ogury/", "io/presage/")),
            TrackerSignature("Moloco Ads", "Advertising", listOf("com/moloco/sdk", "com.moloco.sdk")),
            TrackerSignature("PubMatic OpenWrap", "Advertising", listOf("com/pubmatic/sdk", "com.pubmatic.sdk")),
            TrackerSignature("Verve / HyBid", "Advertising", listOf("net/pubnative/lite", "net.pubnative.")),
            TrackerSignature("Taboola", "Advertising", listOf("com/taboola/android", "com.taboola.android")),
            TrackerSignature("Outbrain", "Advertising", listOf("com/outbrain/OBSDK", "com.outbrain.")),
            TrackerSignature("Yandex Mobile Ads", "Advertising", listOf("com/yandex/mobile/ads", "com.yandex.mobile.ads")),
            TrackerSignature("Kidoz", "Advertising", listOf("com/kidoz/sdk", "com.kidoz.sdk")),
            TrackerSignature("SuperAwesome", "Advertising", listOf("tv/superawesome/sdk", "tv.superawesome.")),
            TrackerSignature("Appodeal", "Advertising", listOf("com/appodeal/ads", "com.appodeal.ads")),
            TrackerSignature("CAS.AI", "Advertising", listOf("com/cleversolutions/ads", "com.cleversolutions.")),
            TrackerSignature("Pollfish", "Profiling & Surveys", listOf("com/pollfish/", "com.pollfish.")),

            // Product Analytics & Session Replay
            TrackerSignature("Mixpanel", "Analytics", listOf("com/mixpanel/android", "com.mixpanel.android")),
            TrackerSignature("Amplitude", "Analytics", listOf("com/amplitude/api", "com/amplitude/android")),
            TrackerSignature("Segment Analytics", "Analytics", listOf("com/segment/analytics", "com.segment.analytics")),
            TrackerSignature("Yandex AppMetrica", "Analytics", listOf("com/yandex/metrica", "io/appmetrica/analytics")),
            TrackerSignature("Huawei HMS Analytics", "Analytics", listOf("com/huawei/hms/analytics", "com/huawei/hms/ads")),
            TrackerSignature("Flurry Analytics", "Analytics", listOf("com/flurry/android", "com.flurry.android")),
            TrackerSignature("Microsoft Clarity", "Session Replay", listOf("com/microsoft/clarity/", "com.microsoft.clarity.")),
            TrackerSignature("Microsoft AppCenter", "Analytics", listOf("com/microsoft/appcenter/", "com.microsoft.appcenter.")),
            TrackerSignature("FullStory", "Session Replay", listOf("com/fullstory/", "com.fullstory.")),
            TrackerSignature("Smartlook", "Session Replay", listOf("com/smartlook/android", "com.smartlook.sdk")),
            TrackerSignature("UXCam", "Session Replay", listOf("com/uxcam/", "com.uxcam.")),
            TrackerSignature("Heap Analytics", "Analytics", listOf("com/heapanalytics/android", "com.heapanalytics.")),
            TrackerSignature("PostHog", "Analytics", listOf("com/posthog/android", "com.posthog.")),
            TrackerSignature("Adobe Experience / Analytics", "Analytics", listOf("com/adobe/marketing/mobile", "com.adobe.mobile.")),
            TrackerSignature("Snowplow", "Analytics", listOf("com/snowplowanalytics/snowplow", "com.snowplowanalytics.")),
            TrackerSignature("Countly", "Analytics", listOf("ly/count/android", "ly.count.android")),
            TrackerSignature("Matomo / Piwik", "Analytics", listOf("org/matomo/sdk", "org.piwik.sdk")),
            TrackerSignature("Statsig", "Experimentation", listOf("com/statsig/androidsdk", "com.statsig.")),
            TrackerSignature("Optimizely", "Experimentation", listOf("com/optimizely/ab", "com.optimizely.")),
            TrackerSignature("LaunchDarkly", "Experimentation", listOf("com/launchdarkly/sdk", "com.launchdarkly.")),
            TrackerSignature("GameAnalytics", "Analytics", listOf("com/gameanalytics/sdk", "com.gameanalytics.")),
            TrackerSignature("ByteDance RangersAppLog", "Analytics", listOf("com/bytedance/applog/", "com.bytedance.applog.")),

            // Crash Telemetry & APM
            TrackerSignature("Sentry", "Crash Telemetry", listOf("io/sentry/android", "io.sentry.")),
            TrackerSignature("Bugsnag", "Crash Telemetry", listOf("com/bugsnag/android", "com.bugsnag.")),
            TrackerSignature("Datadog RUM", "Telemetry", listOf("com/datadog/android", "com.datadog.android")),
            TrackerSignature("New Relic Mobile", "Telemetry", listOf("com/newrelic/agent/android", "com.newrelic.")),
            TrackerSignature("Dynatrace", "Telemetry", listOf("com/dynatrace/android", "com.dynatrace.")),
            TrackerSignature("Instabug", "Crash Telemetry", listOf("com/instabug/library", "com.instabug.")),
            TrackerSignature("Embrace.io", "Telemetry", listOf("io/embrace/android", "io.embrace.")),
            TrackerSignature("ACRA Crash Reporter", "Crash Telemetry", listOf("org/acra/", "org.acra.")),

            // Push, Marketing & CRM
            TrackerSignature("OneSignal", "Push & Profiling", listOf("com/onesignal/", "com.onesignal.")),
            TrackerSignature("Braze (Appboy)", "Marketing", listOf("com/braze/", "com/appboy/")),
            TrackerSignature("CleverTap", "Marketing", listOf("com/clevertap/android", "com.clevertap.")),
            TrackerSignature("MoEngage", "Marketing", listOf("com/moengage/", "com.moengage.")),
            TrackerSignature("WebEngage", "Marketing", listOf("com/webengage/sdk", "com.webengage.")),
            TrackerSignature("Leanplum", "Marketing", listOf("com/leanplum/", "com.leanplum.")),
            TrackerSignature("Airship (Urban Airship)", "Push & Profiling", listOf("com/urbanairship/", "com.urbanairship.")),
            TrackerSignature("Pushwoosh", "Push & Profiling", listOf("com/pushwoosh/", "com.pushwoosh.")),
            TrackerSignature("Iterable", "Marketing", listOf("com/iterable/iterableapi", "com.iterable.")),
            TrackerSignature("Customer.io", "Marketing", listOf("io/customer/sdk", "io.customer.")),
            TrackerSignature("Salesforce Marketing Cloud", "Marketing", listOf("com/salesforce/marketingcloud", "com.salesforce.")),
            TrackerSignature("Batch.com", "Push & Profiling", listOf("com/batch/android", "com.batch.")),
            TrackerSignature("Intercom", "CRM & Profiling", listOf("io/intercom/android", "io.intercom.")),
            TrackerSignature("Zendesk SDK", "CRM & Profiling", listOf("zendesk/core/", "com/zendesk/")),

            // Ad Verification, Fraud & Location Brokers
            TrackerSignature("IAB Open Measurement (OMSDK)", "Ad Verification", listOf("com/iab/omid/library", "com.iab.omid.")),
            TrackerSignature("Integral Ad Science (IAS)", "Ad Verification", listOf("com/integralads/avid", "com.integralads.")),
            TrackerSignature("DoubleVerify", "Ad Verification", listOf("com/doubleverify/", "com.doubleverify.")),
            TrackerSignature("Moat Analytics (Oracle)", "Ad Verification", listOf("com/moat/analytics", "com.moat.")),
            TrackerSignature("Radar.io Location", "Location Broker", listOf("io/radar/sdk", "io.radar.sdk")),
            TrackerSignature("Foursquare Pilgrim", "Location Broker", listOf("com/foursquare/pilgrim", "com.foursquare.")),
            TrackerSignature("Cuebiq", "Location Broker", listOf("com/cuebiq/cuebiqsdk", "com.cuebiq.")),
            TrackerSignature("SafeGraph / Unacast", "Location Broker", listOf("com/safegraph/", "com/unacast/"))
        )

        /** Pure-JVM helper for matching tracker markers against decoded DEX/manifest text chunks. */
        fun matchTrackersInText(text: String): List<TrackerSignature> {
            if (text.isEmpty()) return emptyList()
            return TRACKER_DATABASE.filter { sig ->
                sig.markers.any { marker -> text.contains(marker) }
            }
        }

        fun formatSha256ColonHex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return digest.joinToString(":") { "%02X".format(it) }
        }
    }

    /**
     * Scans installed user-facing apps' APK DEX & entry tables offline for embedded trackers.
     */
    suspend fun scanInstalledUserAppTrackers(maxApps: Int = 45): List<AppTrackerReport> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launchIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        }
        val resolved = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launchIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launchIntent, 0)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val packages = resolved.mapNotNull { it.activityInfo?.packageName }
            .distinct()
            .filter { it != context.packageName }
            .take(maxApps)

        val reports = mutableListOf<AppTrackerReport>()
        for (pkg in packages) {
            currentCoroutineContext().ensureActive()
            try {
                val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(pkg, 0)
                }
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                if (isSystem) continue

                val appName = pm.getApplicationLabel(appInfo).toString().ifBlank { pkg }
                val apkFiles = buildList {
                    appInfo.sourceDir?.let { File(it) }?.takeIf { it.exists() && it.canRead() }?.let { add(it) }
                    appInfo.splitSourceDirs?.forEach { splitPath ->
                        File(splitPath).takeIf { it.exists() && it.canRead() }?.let { add(it) }
                    }
                }
                if (apkFiles.isEmpty()) continue

                val report = inspectApkSetForTrackers(pkg, appName, apkFiles)
                reports.add(report)
            } catch (_: Exception) {
                // Skip protected or uninstalled package
            }
        }
        reports.sortedByDescending { it.detectedTrackers.size }
    }

    private fun inspectApkSetForTrackers(
        packageName: String,
        appName: String,
        apkFiles: List<File>
    ): AppTrackerReport {
        val found = LinkedHashMap<String, String>() // name -> category
        var dexCount = 0
        val overlapBytes = 128 // Sliding window overlap prevents chunk-boundary split misses
        val chunkReadSize = 256 * 1024
        val buf = ByteArray(overlapBytes + chunkReadSize)

        for (apkFile in apkFiles) {
            if (found.size == TRACKER_DATABASE.size) break
            try {
                ZipFile(apkFile).use { zip ->
                    val entries = zip.entries()
                    val dexEntries = mutableListOf<java.util.zip.ZipEntry>()
                    val entryNames = StringBuilder()

                    while (entries.hasMoreElements()) {
                        val e = entries.nextElement()
                        val name = e.name
                        if (name.startsWith("classes") && name.endsWith(".dex")) {
                            dexEntries.add(e)
                        } else if (name.startsWith("META-INF/") || name.startsWith("firebase") || name.endsWith(".properties")) {
                            entryNames.append(name).append('\n')
                        }
                    }

                    // Check META-INF / properties markers first
                    matchTrackersInText(entryNames.toString()).forEach { found[it.name] = it.category }

                    // Deep stream-scan up to 8 DEX files (8 MB per DEX) with 128-byte sliding overlap
                    for (dex in dexEntries.take(8)) {
                        dexCount++
                        zip.getInputStream(dex).use { input ->
                            var totalRead = 0
                            var carryLen = 0
                            val maxBytesPerDex = 8 * 1024 * 1024
                            while (totalRead < maxBytesPerDex) {
                                val n = input.read(buf, carryLen, chunkReadSize)
                                if (n <= 0) break
                                totalRead += n
                                val windowLen = carryLen + n
                                val chunkStr = String(buf, 0, windowLen, Charsets.ISO_8859_1)
                                for (sig in TRACKER_DATABASE) {
                                    if (sig.name in found) continue
                                    if (sig.markers.any { chunkStr.contains(it) }) {
                                        found[sig.name] = sig.category
                                    }
                                }
                                if (found.size == TRACKER_DATABASE.size) break
                                // Preserve trailing 128 bytes for next chunk boundary match
                                carryLen = minOf(overlapBytes, windowLen)
                                System.arraycopy(buf, windowLen - carryLen, buf, 0, carryLen)
                            }
                        }
                        if (found.size == TRACKER_DATABASE.size) break
                    }
                }
            } catch (_: Exception) {
            }
        }

        return AppTrackerReport(
            packageName = packageName,
            appName = appName,
            detectedTrackers = found.keys.toList(),
            categories = found.values.distinct(),
            scannedDexCount = dexCount
        )
    }

    /**
     * Verifies signing certificates of downloaded/leftover .apk files AND checks installed user apps
     * for debug signatures or signature mismatches against sideloaded APKs.
     */
    suspend fun verifyApkAndAppSignatures(
        scannedApkFiles: List<ScannedFile>,
        maxInstalledFallback: Int = 20
    ): List<ApkSignatureReport> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val results = mutableListOf<ApkSignatureReport>()

        // 1. Inspect every leftover .apk file found on storage
        for (apk in scannedApkFiles.take(30)) {
            currentCoroutineContext().ensureActive()
            val path = apk.absolutePath ?: continue
            val diskFile = File(path)
            if (!diskFile.exists() || !diskFile.canRead()) continue

            val archiveInfo = getArchiveSignaturePackageInfo(pm, path)
            val certBytes = extractFirstSignerBytes(archiveInfo)
            if (archiveInfo != null && certBytes != null) {
                val sha = formatSha256ColonHex(certBytes)
                val subject = parseX509Subject(certBytes)
                val isDebug = subject.contains("Android Debug", ignoreCase = true)

                // Compare against installed version if already installed!
                val installedInfo = getInstalledSignaturePackageInfo(pm, archiveInfo.packageName)
                val installedBytes = extractFirstSignerBytes(installedInfo)
                val installedSha = installedBytes?.let { formatSha256ColonHex(it) }
                val mismatch = installedSha != null && installedSha != sha

                val statusNote = when {
                    mismatch -> "WARNING: Signature MISMATCH with installed app! Could be a modified/repacked APK."
                    isDebug -> "Signed with Android Debug test key — not an official Play Store release."
                    installedSha != null -> "Verified: Matches currently installed app certificate."
                    else -> "Valid X.509 signing certificate (not currently installed)."
                }

                results.add(
                    ApkSignatureReport(
                        label = apk.name,
                        packageName = archiveInfo.packageName,
                        sourcePath = path,
                        sha256Fingerprint = sha,
                        subjectDn = subject,
                        isDebugSigned = isDebug,
                        isInstalledMismatch = mismatch,
                        statusNote = statusNote
                    )
                )
            }
        }

        // 2. Also audit installed user apps' signing certificates so screen is always informative
        val launchIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        }
        val resolved = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launchIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launchIntent, 0)
            }
        } catch (_: Exception) {
            emptyList()
        }

        val installedPkgs = resolved.mapNotNull { it.activityInfo?.packageName }.distinct().take(maxInstalledFallback)
        for (pkg in installedPkgs) {
            currentCoroutineContext().ensureActive()
            val pkgInfo = getInstalledSignaturePackageInfo(pm, pkg) ?: continue
            val appInfo = pkgInfo.applicationInfo ?: continue
            if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 && pkg != context.packageName) continue
            val certBytes = extractFirstSignerBytes(pkgInfo) ?: continue
            val sha = formatSha256ColonHex(certBytes)
            val subject = parseX509Subject(certBytes)
            val isDebug = subject.contains("Android Debug", ignoreCase = true)
            val appName = pm.getApplicationLabel(appInfo).toString().ifBlank { pkg }

            results.add(
                ApkSignatureReport(
                    label = "$appName (Installed)",
                    packageName = pkg,
                    sourcePath = appInfo.sourceDir ?: "",
                    sha256Fingerprint = sha,
                    subjectDn = subject,
                    isDebugSigned = isDebug,
                    isInstalledMismatch = false,
                    statusNote = if (isDebug) "Debug-signed developer build." else "Signed release certificate verified."
                )
            )
        }

        results.sortedWith(
            compareByDescending<ApkSignatureReport> { it.isInstalledMismatch }
                .thenByDescending { it.isDebugSigned }
        )
    }

    @Suppress("DEPRECATION")
    private fun getArchiveSignaturePackageInfo(pm: PackageManager, apkPath: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    apkPath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNATURES)
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun getInstalledSignaturePackageInfo(pm: PackageManager, pkg: String): PackageInfo? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    pkg,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
            } else {
                pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
            }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun extractFirstSignerBytes(pkgInfo: PackageInfo?): ByteArray? {
        if (pkgInfo == null) return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = pkgInfo.signingInfo
                val signers = if (signingInfo?.hasMultipleSigners() == true) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo?.signingCertificateHistory
                }
                signers?.firstOrNull()?.toByteArray()
            } else {
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseX509Subject(certBytes: ByteArray): String {
        return try {
            val cf = CertificateFactory.getInstance("X.509")
            val cert = cf.generateCertificate(ByteArrayInputStream(certBytes)) as? X509Certificate
            cert?.subjectX500Principal?.name ?: "X.509 Certificate"
        } catch (_: Exception) {
            "X.509 Certificate"
        }
    }
}
