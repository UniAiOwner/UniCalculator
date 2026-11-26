package com.unicalculator.core.common.prefs

import android.content.Context
import android.content.SharedPreferences
import com.unicalculator.core.model.ProFeature
import com.unicalculator.core.model.ProPlanType
import com.unicalculator.core.model.SubscriptionConfig
import com.unicalculator.core.model.SubscriptionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class NumberFormatStyle {
    INDIAN_VEDIC, // 12,34,567.00
    INTERNATIONAL_WESTERN // 1,234,567.00
}

enum class HapticIntensity {
    OFF,
    SOFT,
    MEDIUM,
    STRONG
}

class UniCalculatorPreferences private constructor(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // --- Dynamic Remote Subscription Configuration ---
    private val _subscriptionConfig = MutableStateFlow(
        SubscriptionConfig(
            trialDurationDays = prefs.getInt(KEY_TRIAL_DURATION_DAYS, 30),
            monthlyPrice = prefs.getString(KEY_MONTHLY_PRICE, "₹29") ?: "₹29",
            annualPrice = prefs.getString(KEY_ANNUAL_PRICE, "₹199") ?: "₹199",
            lifetimePrice = prefs.getString(KEY_LIFETIME_PRICE, "₹499") ?: "₹499",
            discountBanner = prefs.getString(KEY_DISCOUNT_BANNER, null),
            isGstProGated = prefs.getBoolean(KEY_GATE_GST_PRO, true),
            isCashTallyGated = prefs.getBoolean(KEY_GATE_CASH_TALLY, true),
            isToolsGated = prefs.getBoolean(KEY_GATE_TOOLS, true)
        )
    )
    val subscriptionConfig: StateFlow<SubscriptionConfig> = _subscriptionConfig.asStateFlow()

    // --- Trial & Pro Subscription State ---
    private var _firstLaunchTimestamp: Long
    private var _lastKnownTimestamp: Long
    private val _subscriptionStatus = MutableStateFlow<SubscriptionStatus>(SubscriptionStatus.TrialExpired("Calculating..."))
    val subscriptionStatus: StateFlow<SubscriptionStatus> = _subscriptionStatus.asStateFlow()

    private val _trialDaysRemaining = MutableStateFlow(30)
    val trialDaysRemaining: StateFlow<Int> = _trialDaysRemaining.asStateFlow()

    private val _isProOrTrialActive = MutableStateFlow(true)
    val isProOrTrialActive: StateFlow<Boolean> = _isProOrTrialActive.asStateFlow()

    init {
        val now = System.currentTimeMillis()
        val storedFirstLaunch = prefs.getLong(KEY_FIRST_LAUNCH_TIMESTAMP, 0L)
        if (storedFirstLaunch == 0L) {
            _firstLaunchTimestamp = now
            prefs.edit().putLong(KEY_FIRST_LAUNCH_TIMESTAMP, now).apply()
        } else {
            _firstLaunchTimestamp = storedFirstLaunch
        }

        _lastKnownTimestamp = maxOf(now, prefs.getLong(KEY_LAST_KNOWN_TIMESTAMP, _firstLaunchTimestamp))
        prefs.edit().putLong(KEY_LAST_KNOWN_TIMESTAMP, _lastKnownTimestamp).apply()

        evaluateSubscriptionStatus()
    }

    /**
     * Monotonically checks and updates device timestamp to prevent clock rollback attacks
     */
    fun refreshClockAndEvaluate() {
        val currentNow = System.currentTimeMillis()
        _lastKnownTimestamp = maxOf(_lastKnownTimestamp, currentNow)
        prefs.edit().putLong(KEY_LAST_KNOWN_TIMESTAMP, _lastKnownTimestamp).apply()
        evaluateSubscriptionStatus()
    }

    fun isFeatureUnlocked(feature: ProFeature): Boolean {
        if (_isProOrTrialActive.value) return true
        val config = _subscriptionConfig.value
        return when (feature) {
            ProFeature.GST_PRO -> !config.isGstProGated
            ProFeature.CASH_TALLY -> !config.isCashTallyGated
            ProFeature.BUSINESS_TOOLS -> !config.isToolsGated
        }
    }

    private fun evaluateSubscriptionStatus() {
        val isProUser = prefs.getBoolean(KEY_IS_PRO_USER, false)
        val planTypeName = prefs.getString(KEY_PRO_PLAN_TYPE, null)
        val proExpiryTimestamp = prefs.getLong(KEY_PRO_EXPIRY_TIMESTAMP, 0L)
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

        if (isProUser && planTypeName != null) {
            val plan = try { ProPlanType.valueOf(planTypeName) } catch (e: Exception) { ProPlanType.LIFETIME }
            if (plan == ProPlanType.LIFETIME) {
                val activationDate = dateFormat.format(Date(_firstLaunchTimestamp))
                _subscriptionStatus.value = SubscriptionStatus.LifetimePro(activationDate)
                _isProOrTrialActive.value = true
                return
            } else if (proExpiryTimestamp > _lastKnownTimestamp) {
                val expiryDate = dateFormat.format(Date(proExpiryTimestamp))
                _subscriptionStatus.value = SubscriptionStatus.Subscribed(plan, expiryDate)
                _isProOrTrialActive.value = true
                return
            }
        }

        // Evaluate Dynamic Config Free Trial
        val trialDaysConfig = _subscriptionConfig.value.trialDurationDays
        val trialDurationMillis = trialDaysConfig * 24L * 60L * 60L * 1000L
        val trialExpiryTimestamp = _firstLaunchTimestamp + trialDurationMillis
        val effectiveCurrentTime = maxOf(System.currentTimeMillis(), _lastKnownTimestamp)
        val millisLeft = trialExpiryTimestamp - effectiveCurrentTime

        if (millisLeft > 0) {
            val days = ((millisLeft / (24 * 60 * 60 * 1000L)) + 1).toInt().coerceIn(1, trialDaysConfig)
            val expiryDate = dateFormat.format(Date(trialExpiryTimestamp))
            _trialDaysRemaining.value = days
            _subscriptionStatus.value = SubscriptionStatus.TrialActive(days, expiryDate, trialDaysConfig)
            _isProOrTrialActive.value = true
        } else {
            val expiredDate = dateFormat.format(Date(trialExpiryTimestamp))
            _trialDaysRemaining.value = 0
            _subscriptionStatus.value = SubscriptionStatus.TrialExpired(expiredDate)
            _isProOrTrialActive.value = false
        }
    }

    fun activateProPlan(plan: ProPlanType) {
        val now = maxOf(System.currentTimeMillis(), _lastKnownTimestamp)
        val expiry = when (plan) {
            ProPlanType.MONTHLY -> now + (30L * 24 * 60 * 60 * 1000L)
            ProPlanType.ANNUAL -> now + (365L * 24 * 60 * 60 * 1000L)
            ProPlanType.LIFETIME -> Long.MAX_VALUE
        }
        prefs.edit()
            .putBoolean(KEY_IS_PRO_USER, true)
            .putString(KEY_PRO_PLAN_TYPE, plan.name)
            .putLong(KEY_PRO_EXPIRY_TIMESTAMP, expiry)
            .apply()
        evaluateSubscriptionStatus()
    }

    fun restorePurchases(onResult: (Boolean, String) -> Unit) {
        evaluateSubscriptionStatus()
        if (_isProOrTrialActive.value) {
            onResult(true, "Pro subscription status restored successfully!")
        } else {
            onResult(false, "No active subscription found on this device.")
        }
    }

    fun updateSubscriptionConfig(config: SubscriptionConfig) {
        prefs.edit()
            .putInt(KEY_TRIAL_DURATION_DAYS, config.trialDurationDays)
            .putString(KEY_MONTHLY_PRICE, config.monthlyPrice)
            .putString(KEY_ANNUAL_PRICE, config.annualPrice)
            .putString(KEY_LIFETIME_PRICE, config.lifetimePrice)
            .putString(KEY_DISCOUNT_BANNER, config.discountBanner)
            .putBoolean(KEY_GATE_GST_PRO, config.isGstProGated)
            .putBoolean(KEY_GATE_CASH_TALLY, config.isCashTallyGated)
            .putBoolean(KEY_GATE_TOOLS, config.isToolsGated)
            .apply()
        _subscriptionConfig.value = config
        evaluateSubscriptionStatus()
    }

    // --- Founder Simulation & Remote Control Methods ---
    fun simulateTrialActive(daysRemaining: Int, totalTrialDays: Int = 30) {
        val now = System.currentTimeMillis()
        val totalMillis = totalTrialDays * 24L * 60L * 60L * 1000L
        val remainingMillis = daysRemaining * 24L * 60L * 60L * 1000L
        _firstLaunchTimestamp = now - (totalMillis - remainingMillis)
        _lastKnownTimestamp = now
        prefs.edit()
            .putBoolean(KEY_IS_PRO_USER, false)
            .remove(KEY_PRO_PLAN_TYPE)
            .remove(KEY_PRO_EXPIRY_TIMESTAMP)
            .putLong(KEY_FIRST_LAUNCH_TIMESTAMP, _firstLaunchTimestamp)
            .putLong(KEY_LAST_KNOWN_TIMESTAMP, _lastKnownTimestamp)
            .putInt(KEY_TRIAL_DURATION_DAYS, totalTrialDays)
            .apply()
        _subscriptionConfig.value = _subscriptionConfig.value.copy(trialDurationDays = totalTrialDays)
        evaluateSubscriptionStatus()
    }

    fun simulateTrialExpired() {
        val now = System.currentTimeMillis()
        val totalMillis = _subscriptionConfig.value.trialDurationDays * 24L * 60L * 60L * 1000L
        _firstLaunchTimestamp = now - totalMillis - (24L * 60L * 60L * 1000L) // 1 day past trial
        _lastKnownTimestamp = now
        prefs.edit()
            .putBoolean(KEY_IS_PRO_USER, false)
            .remove(KEY_PRO_PLAN_TYPE)
            .remove(KEY_PRO_EXPIRY_TIMESTAMP)
            .putLong(KEY_FIRST_LAUNCH_TIMESTAMP, _firstLaunchTimestamp)
            .putLong(KEY_LAST_KNOWN_TIMESTAMP, _lastKnownTimestamp)
            .apply()
        evaluateSubscriptionStatus()
    }

    fun simulateLifetimePro() {
        activateProPlan(ProPlanType.LIFETIME)
    }

    fun resetSubscriptionToFactoryDefaults() {
        val now = System.currentTimeMillis()
        _firstLaunchTimestamp = now
        _lastKnownTimestamp = now
        val defaultConfig = SubscriptionConfig()
        prefs.edit()
            .remove(KEY_IS_PRO_USER)
            .remove(KEY_PRO_PLAN_TYPE)
            .remove(KEY_PRO_EXPIRY_TIMESTAMP)
            .putLong(KEY_FIRST_LAUNCH_TIMESTAMP, now)
            .putLong(KEY_LAST_KNOWN_TIMESTAMP, now)
            .putInt(KEY_TRIAL_DURATION_DAYS, defaultConfig.trialDurationDays)
            .putString(KEY_MONTHLY_PRICE, defaultConfig.monthlyPrice)
            .putString(KEY_ANNUAL_PRICE, defaultConfig.annualPrice)
            .putString(KEY_LIFETIME_PRICE, defaultConfig.lifetimePrice)
            .remove(KEY_DISCOUNT_BANNER)
            .putBoolean(KEY_GATE_GST_PRO, defaultConfig.isGstProGated)
            .putBoolean(KEY_GATE_CASH_TALLY, defaultConfig.isCashTallyGated)
            .putBoolean(KEY_GATE_TOOLS, defaultConfig.isToolsGated)
            .apply()
        _subscriptionConfig.value = defaultConfig
        evaluateSubscriptionStatus()
    }

    // --- Standard Settings State ---
    private val _decimalPrecision = MutableStateFlow(prefs.getInt(KEY_DECIMAL_PRECISION, -1)) // -1 means auto
    val decimalPrecision: StateFlow<Int> = _decimalPrecision.asStateFlow()

    private val _numberFormat = MutableStateFlow(
        NumberFormatStyle.valueOf(prefs.getString(KEY_NUMBER_FORMAT, NumberFormatStyle.INDIAN_VEDIC.name) ?: NumberFormatStyle.INDIAN_VEDIC.name)
    )
    val numberFormat: StateFlow<NumberFormatStyle> = _numberFormat.asStateFlow()

    private val _hapticIntensity = MutableStateFlow(
        HapticIntensity.valueOf(prefs.getString(KEY_HAPTIC_INTENSITY, HapticIntensity.MEDIUM.name) ?: HapticIntensity.MEDIUM.name)
    )
    val hapticIntensity: StateFlow<HapticIntensity> = _hapticIntensity.asStateFlow()

    private val _soundClickEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUND_CLICK, false))
    val soundClickEnabled: StateFlow<Boolean> = _soundClickEnabled.asStateFlow()

    private val _keepScreenAwake = MutableStateFlow(prefs.getBoolean(KEY_KEEP_SCREEN_AWAKE, false))
    val keepScreenAwake: StateFlow<Boolean> = _keepScreenAwake.asStateFlow()

    private val _showCurrencySymbol = MutableStateFlow(prefs.getBoolean(KEY_SHOW_CURRENCY_SYMBOL, false))
    val showCurrencySymbol: StateFlow<Boolean> = _showCurrencySymbol.asStateFlow()

    private val _wordsLanguage = MutableStateFlow(
        com.unicalculator.core.common.words.WordsLanguage.valueOf(
            prefs.getString(KEY_WORDS_LANGUAGE, com.unicalculator.core.common.words.WordsLanguage.ENGLISH.name) ?: com.unicalculator.core.common.words.WordsLanguage.ENGLISH.name
        )
    )
    val wordsLanguage: StateFlow<com.unicalculator.core.common.words.WordsLanguage> = _wordsLanguage.asStateFlow()

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean(KEY_IS_DARK_MODE, false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // --- GST Pro Settings State ---
    private val _defaultGstRate = MutableStateFlow(prefs.getInt(KEY_DEFAULT_GST_RATE, 18))
    val defaultGstRate: StateFlow<Int> = _defaultGstRate.asStateFlow()

    private val _isInterStateDefault = MutableStateFlow(prefs.getBoolean(KEY_IS_INTER_STATE, false))
    val isInterStateDefault: StateFlow<Boolean> = _isInterStateDefault.asStateFlow()

    private val _isBankersRounding = MutableStateFlow(prefs.getBoolean(KEY_BANKERS_ROUNDING, true))
    val isBankersRounding: StateFlow<Boolean> = _isBankersRounding.asStateFlow()

    // --- Cash Tally Settings State ---
    private val _show2000Note = MutableStateFlow(prefs.getBoolean(KEY_SHOW_2000_NOTE, false))
    val show2000Note: StateFlow<Boolean> = _show2000Note.asStateFlow()

    private val _show2Note = MutableStateFlow(prefs.getBoolean(KEY_SHOW_2_NOTE, true))
    val show2Note: StateFlow<Boolean> = _show2Note.asStateFlow()

    private val _show1Note = MutableStateFlow(prefs.getBoolean(KEY_SHOW_1_NOTE, true))
    val show1Note: StateFlow<Boolean> = _show1Note.asStateFlow()

    private val _firmName = MutableStateFlow(prefs.getString(KEY_FIRM_NAME, "") ?: "")
    val firmName: StateFlow<String> = _firmName.asStateFlow()

    private val _cashierName = MutableStateFlow(prefs.getString(KEY_CASHIER_NAME, "") ?: "")
    val cashierName: StateFlow<String> = _cashierName.asStateFlow()

    private val _isProfileSetupDone = MutableStateFlow(prefs.getBoolean(KEY_PROFILE_SETUP_DONE, false))
    val isProfileSetupDone: StateFlow<Boolean> = _isProfileSetupDone.asStateFlow()

    private val _autoCopySlip = MutableStateFlow(prefs.getBoolean(KEY_AUTO_COPY_SLIP, true))
    val autoCopySlip: StateFlow<Boolean> = _autoCopySlip.asStateFlow()

    private val _enableBundleMode = MutableStateFlow(prefs.getBoolean(KEY_ENABLE_BUNDLE_MODE, true))
    val enableBundleMode: StateFlow<Boolean> = _enableBundleMode.asStateFlow()

    // --- Tools & Converters Settings State ---
    private val _autoSaveToolsHistory = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SAVE_TOOLS, true))
    val autoSaveToolsHistory: StateFlow<Boolean> = _autoSaveToolsHistory.asStateFlow()

    private val _defaultCurrency = MutableStateFlow(prefs.getString(KEY_DEFAULT_CURRENCY, "INR (₹)") ?: "INR (₹)")
    val defaultCurrency: StateFlow<String> = _defaultCurrency.asStateFlow()

    // Setters
    fun setIsDarkMode(darkMode: Boolean) {
        prefs.edit().putBoolean(KEY_IS_DARK_MODE, darkMode).apply()
        _isDarkMode.value = darkMode
    }

    fun setDecimalPrecision(precision: Int) {
        prefs.edit().putInt(KEY_DECIMAL_PRECISION, precision).apply()
        _decimalPrecision.value = precision
    }

    fun setNumberFormat(format: NumberFormatStyle) {
        prefs.edit().putString(KEY_NUMBER_FORMAT, format.name).apply()
        _numberFormat.value = format
    }

    fun setHapticIntensity(intensity: HapticIntensity) {
        prefs.edit().putString(KEY_HAPTIC_INTENSITY, intensity.name).apply()
        _hapticIntensity.value = intensity
    }

    fun setSoundClickEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_CLICK, enabled).apply()
        _soundClickEnabled.value = enabled
    }

    fun setKeepScreenAwake(awake: Boolean) {
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_AWAKE, awake).apply()
        _keepScreenAwake.value = awake
    }

    fun setShowCurrencySymbol(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_CURRENCY_SYMBOL, show).apply()
        _showCurrencySymbol.value = show
    }

    fun setDefaultGstRate(rate: Int) {
        prefs.edit().putInt(KEY_DEFAULT_GST_RATE, rate).apply()
        _defaultGstRate.value = rate
    }

    fun setIsInterStateDefault(interState: Boolean) {
        prefs.edit().putBoolean(KEY_IS_INTER_STATE, interState).apply()
        _isInterStateDefault.value = interState
    }

    fun setIsBankersRounding(bankers: Boolean) {
        prefs.edit().putBoolean(KEY_BANKERS_ROUNDING, bankers).apply()
        _isBankersRounding.value = bankers
    }

    fun setShow2000Note(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_2000_NOTE, show).apply()
        _show2000Note.value = show
    }

    fun setShow2Note(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_2_NOTE, show).apply()
        _show2Note.value = show
    }

    fun setShow1Note(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_1_NOTE, show).apply()
        _show1Note.value = show
    }

    fun setFirmName(name: String) {
        prefs.edit().putString(KEY_FIRM_NAME, name).apply()
        _firmName.value = name
    }

    fun setCashierName(name: String) {
        prefs.edit().putString(KEY_CASHIER_NAME, name).apply()
        _cashierName.value = name
    }

    fun completeStoreProfileSetup(firmName: String, cashierName: String) {
        val cleanFirm = firmName.trim()
        val cleanCashier = cashierName.trim()
        prefs.edit()
            .putString(KEY_FIRM_NAME, cleanFirm)
            .putString(KEY_CASHIER_NAME, cleanCashier)
            .putBoolean(KEY_PROFILE_SETUP_DONE, true)
            .apply()
        _firmName.value = cleanFirm
        _cashierName.value = cleanCashier
        _isProfileSetupDone.value = true
    }

    fun skipStoreProfileSetup() {
        prefs.edit().putBoolean(KEY_PROFILE_SETUP_DONE, true).apply()
        _isProfileSetupDone.value = true
    }

    fun setAutoCopySlip(autoCopy: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_COPY_SLIP, autoCopy).apply()
        _autoCopySlip.value = autoCopy
    }

    fun setEnableBundleMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLE_BUNDLE_MODE, enabled).apply()
        _enableBundleMode.value = enabled
    }

    fun setAutoSaveToolsHistory(autoSave: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SAVE_TOOLS, autoSave).apply()
        _autoSaveToolsHistory.value = autoSave
    }

    fun setDefaultCurrency(currency: String) {
        prefs.edit().putString(KEY_DEFAULT_CURRENCY, currency).apply()
        _defaultCurrency.value = currency
    }

    fun setWordsLanguage(language: com.unicalculator.core.common.words.WordsLanguage) {
        prefs.edit().putString(KEY_WORDS_LANGUAGE, language.name).apply()
        _wordsLanguage.value = language
    }

    companion object {
        private const val PREFS_NAME = "unicalculator_user_prefs"
        private const val KEY_FIRST_LAUNCH_TIMESTAMP = "first_launch_timestamp"
        private const val KEY_LAST_KNOWN_TIMESTAMP = "last_known_timestamp"
        private const val KEY_IS_PRO_USER = "is_pro_user"
        private const val KEY_PRO_PLAN_TYPE = "pro_plan_type"
        private const val KEY_PRO_EXPIRY_TIMESTAMP = "pro_expiry_timestamp"

        private const val KEY_TRIAL_DURATION_DAYS = "trial_duration_days"
        private const val KEY_MONTHLY_PRICE = "monthly_price"
        private const val KEY_ANNUAL_PRICE = "annual_price"
        private const val KEY_LIFETIME_PRICE = "lifetime_price"
        private const val KEY_DISCOUNT_BANNER = "discount_banner"
        private const val KEY_GATE_GST_PRO = "gate_gst_pro"
        private const val KEY_GATE_CASH_TALLY = "gate_cash_tally"
        private const val KEY_GATE_TOOLS = "gate_tools"

        private const val KEY_IS_DARK_MODE = "is_dark_mode"
        private const val KEY_DECIMAL_PRECISION = "decimal_precision"
        private const val KEY_NUMBER_FORMAT = "number_format"
        private const val KEY_HAPTIC_INTENSITY = "haptic_intensity"
        private const val KEY_SOUND_CLICK = "sound_click"
        private const val KEY_KEEP_SCREEN_AWAKE = "keep_screen_awake"
        private const val KEY_SHOW_CURRENCY_SYMBOL = "show_currency_symbol"
        private const val KEY_WORDS_LANGUAGE = "words_language"
        private const val KEY_DEFAULT_GST_RATE = "default_gst_rate"
        private const val KEY_IS_INTER_STATE = "is_inter_state"
        private const val KEY_BANKERS_ROUNDING = "bankers_rounding"
        private const val KEY_SHOW_2000_NOTE = "show_2000_note"
        private const val KEY_SHOW_2_NOTE = "show_2_note"
        private const val KEY_SHOW_1_NOTE = "show_1_note"
        private const val KEY_FIRM_NAME = "firm_name"
        private const val KEY_CASHIER_NAME = "cashier_name"
        private const val KEY_PROFILE_SETUP_DONE = "profile_setup_done"
        private const val KEY_AUTO_COPY_SLIP = "auto_copy_slip"
        private const val KEY_ENABLE_BUNDLE_MODE = "enable_bundle_mode"
        private const val KEY_AUTO_SAVE_TOOLS = "auto_save_tools"
        private const val KEY_DEFAULT_CURRENCY = "default_currency"

        @Volatile
        private var INSTANCE: UniCalculatorPreferences? = null

        fun getInstance(context: Context): UniCalculatorPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: UniCalculatorPreferences(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
