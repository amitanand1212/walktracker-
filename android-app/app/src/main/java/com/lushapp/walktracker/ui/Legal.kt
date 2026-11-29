package com.lushapp.walktracker.ui

/**
 * In-app About / Privacy text. The hosted privacy policy (the URL in Play
 * Console) must say the same thing: keep both in sync.
 */
data class LegalBlock(val heading: String?, val body: String)

object Legal {
    const val PRIVACY_UPDATED = "Last updated: 29 November 2026"
    const val PRIVACY_URL = "https://amitanand1212.github.io/walktracker-/privacy-policy.html"
    private const val CONTACT_EMAIL = "hello@lush-app.com"

    const val ABOUT_TITLE = "About Walk Tracker"
    val ABOUT = listOf(
        LegalBlock(
            null,
            "Walk Tracker helps you stay active by counting your daily steps and turning them into distance, calories, active time, daily-goal progress, and history.",
        ),
        LegalBlock(
            "How it works",
            "The app reads your phone's built-in step-counter sensor. With the live step counter on, a foreground service keeps counting even when the app is closed, and shows an ongoing notification with your steps, calories, and distance.",
        ),
        LegalBlock(
            "Your data",
            "Everything stays on your device. There is no account, no sign-in, and nothing is uploaded. You can clear your data anytime from Settings → Reset progress, or by uninstalling the app.",
        ),
        LegalBlock("Contact", "Questions or feedback? Email $CONTACT_EMAIL."),
    )

    const val CALC_TITLE = "How we calculate"
    fun calc(p: com.lushapp.walktracker.data.Profile): List<LegalBlock> {
        val stride = com.lushapp.walktracker.data.Metrics.strideM(p)
        return listOf(
            LegalBlock(
                "Steps",
                "Counted by your phone's built-in step-counter chip, the same low-power sensor fitness bands use. It keeps counting with the screen off, without draining the battery.",
            ),
            LegalBlock(
                "Distance",
                String.format(
                    java.util.Locale.getDefault(),
                    "Steps × stride length. Your stride is estimated as 41.5%% of your height: %.2f m for %d cm. Set your height in Settings → Your profile for a better estimate.",
                    stride, p.heightCm,
                ),
            ),
            LegalBlock(
                "Calories",
                "Estimated from your steps and body weight (about 0.04 kcal per step at 70 kg). Heavier bodies burn more per step. These are estimates, not medical measurements.",
            ),
            LegalBlock("Active time", "Based on an average walking pace of about 110 steps per minute."),
            LegalBlock(
                "Streaks & achievements",
                "A streak is the number of days in a row you reached your daily goal. If today isn't done yet, your streak is safe until midnight.",
            ),
        )
    }

    const val PRIVACY_TITLE = "Privacy Policy"
    val PRIVACY = listOf(
        LegalBlock(
            "Overview",
            "Walk Tracker (“the app”, “we”) respects your privacy. This policy explains what data the app uses and how. By using the app you agree to this policy.",
        ),
        LegalBlock(
            "Data we use",
            "The app uses your device's physical-activity / motion sensor (step counter) to count your steps. From your step count it calculates distance, calories, and active time. This information is stored only on your device, is never transmitted to us or any third party, and is not linked to your identity (the app has no account or login).",
        ),
        LegalBlock(
            "Permissions we request",
            "• Physical activity (Activity Recognition): to count steps using the device's step sensor.\n• Notifications: to show an ongoing notification while the live step counter is on.\n• Foreground service: to keep counting steps while the app is in the background.\n• Start at boot: to resume step counting after your phone restarts, if you left it on.",
        ),
        LegalBlock(
            "Advertising",
            "The app shows ads provided by Google AdMob. To serve ads, AdMob may collect device and usage information, including your device's advertising identifier (Advertising ID) and approximate location derived from your IP address, as described in Google's privacy policy (https://policies.google.com/privacy). This data is sent over an encrypted (HTTPS) connection. Your step data is never shared for advertising. You can reset or delete your Advertising ID in your device settings.",
        ),
        LegalBlock(
            "Data sharing",
            "We do not sell your data. Apart from the advertising data handled by Google AdMob (described above), the app contains no analytics and no other third-party SDKs that collect data. Your step, distance, and activity data stays on your device.",
        ),
        LegalBlock(
            "Data retention & deletion",
            "All data is stored locally on your device. You can delete it anytime from Settings → Reset progress, or by uninstalling the app, which removes all stored data.",
        ),
        LegalBlock(
            "Children's privacy",
            "The app is intended for adults (18+). It is not directed at children and does not knowingly collect any data from children.",
        ),
        LegalBlock(
            "Changes to this policy",
            "We may update this policy from time to time. Material changes will be reflected here with a new “last updated” date.",
        ),
        LegalBlock(
            "Contact",
            "If you have any questions about this policy, contact us at:\n\nLush Privacy Team\nEmail: $CONTACT_EMAIL\nAddress: Hitech City, Hyderabad, Telangana 500085",
        ),
    )
}
