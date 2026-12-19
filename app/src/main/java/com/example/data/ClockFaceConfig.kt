package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import org.json.JSONObject

enum class FaceCategory(val displayEn: String, val displayGu: String) {
    ALL("All", "બધા"),
    GUJARATI("Gujarati", "ગુજરાતી"),
    SANSKRIT("Sanskrit", "સંસ્કૃત"),
    DIGITAL("Digital", "ડિજિટલ"),
    ANALOG("Analog", "એનાલોગ"),
    ART("Art", "આર્ટ")
}

enum class ClockFaceId(
    val displayEn: String,
    val displayGu: String,
    val category: FaceCategory
) {
    // Original 6
    EDITORIAL_STACK("Editorial Stack", "પોસ્ટર સ્ટેક", FaceCategory.DIGITAL),
    OBSIDIAN_ANALOG("Obsidian Analog", "એનાલોગ ડાયલ", FaceCategory.ANALOG),
    MINIMAL_GLASS("Minimal Glass", "ગ્લાસ ડિજિટલ", FaceCategory.DIGITAL),
    ROMAN_CLASSIC("Roman Classic", "રોમન ક્લાસિક", FaceCategory.ANALOG),
    CHRONO_RING("Chrono Ring", "ક્રોનો રિંગ", FaceCategory.ART),
    SPLIT_FLIP("Split Flip", "ફ્લિપ ક્લોક", FaceCategory.DIGITAL),

    // +10 New Digital & Lock-Screen Depth Faces
    HOLLOW_OUTLINE("Hollow Stack", "હોલો આઉટલાઇન", FaceCategory.DIGITAL),
    DOT_MATRIX("Dot Matrix", "ડોટ મેટ્રિક્સ", FaceCategory.DIGITAL),
    SEVEN_SEGMENT("7-Segment", "7-સેગમેન્ટ", FaceCategory.DIGITAL),
    DUAL_WEIGHT("Dual Weight", "ડ્યુઅલ વેઇટ", FaceCategory.DIGITAL),
    SIDE_BY_SIDE("Split Poster", "સ્પ્લિટ પોસ્ટર", FaceCategory.DIGITAL),
    CAPSULE_PILL("Capsule Pills", "કેપ્સ્યુલ પિલ", FaceCategory.DIGITAL),
    BRUTAL_BOX("Swiss Block", "સ્વિસ બ્લોક", FaceCategory.DIGITAL),
    ITALIC_RACING("Aero Italic", "એરો ઇટાલિક", FaceCategory.DIGITAL),
    NEON_GLOW("Neon Tube", "નિયોન ગ્લો", FaceCategory.DIGITAL),
    GRADIENT_HERO("Metallic Stack", "મેટાલિક સ્ટેક", FaceCategory.DIGITAL),

    // +10 New Luxury & Precision Analog Faces
    BAUHAUS_MINIMAL("Bauhaus", "બાઉહાઉસ", FaceCategory.ANALOG),
    DIVER_BEZEL("Diver Pro", "ડાઇવર પ્રો", FaceCategory.ANALOG),
    AVIATOR_PILOT("Aviator", "એવિએટર", FaceCategory.ANALOG),
    SUNBURST_LUXE("Sunburst", "સનબર્સ્ટ", FaceCategory.ANALOG),
    SKELETON_GEAR("Skeleton Gear", "સ્કેલેટન", FaceCategory.ANALOG),
    QUARTER_DOTS("Four Dots", "ફોર ડોટ્સ", FaceCategory.ANALOG),
    RAILROAD_CLASSIC("Railroad", "રેલરોડ", FaceCategory.ANALOG),
    CALIFORNIA_DIAL("California", "કેલિફોર્નિયા", FaceCategory.ANALOG),
    SQUARE_TANK("Tank Dress", "સ્ક્વેર ટેન્ક", FaceCategory.ANALOG),
    RETRO_COMPASS("Compass GMT", "કંપાસ GMT", FaceCategory.ANALOG),

    // +10 New Creative, Futuristic & Art Faces
    ORBIT_PLANETS("Orbit", "ઓર્બિટ", FaceCategory.ART),
    SECTOR_RADAR("Radar Sweep", "રડાર સ્વીપ", FaceCategory.ART),
    WORD_CLOCK("Word Clock", "શબ્દ ઘડિયાળ", FaceCategory.ART),
    BINARY_LED("Binary LED", "બાયનરી LED", FaceCategory.ART),
    SOLAR_HORIZON("Solar Arc", "સોલાર આર્ક", FaceCategory.ART),
    PROGRESS_BARS("Time Bars", "ટાઈમ બાર", FaceCategory.ART),
    STENCIL_CUT("Stencil Cut", "સ્ટેન્સિલ", FaceCategory.ART),
    WAVE_DIGITAL("Horizon Wave", "વેવ ડિજિટલ", FaceCategory.ART),
    TYPEWRITER_STRIP("Journal Strip", "જર્નલ સ્ટ્રીપ", FaceCategory.ART),
    CONCENTRIC_DIAL("Rotating Arc", "રોટેટિંગ આર્ક", FaceCategory.ART),

    // +6 New Lock-Screen Digital Depth Faces
    TALL_STRETCH("Tall Stretch", "લાંબા અંક", FaceCategory.DIGITAL),
    DOUBLE_DECK("Double Deck", "ડબલ ડેક", FaceCategory.DIGITAL),
    SPLIT_DEPTH("Horizon Split", "હોરાઇઝન સ્પ્લિટ", FaceCategory.DIGITAL),
    GLASS_STACK("Frosted Stack", "ફ્રોસ્ટેડ સ્ટેક", FaceCategory.DIGITAL),
    SOFT_ROUND("Soft Puffy", "સોફ્ટ પફી", FaceCategory.DIGITAL),
    BIG_MINUTES("Focus Min", "મોટા મિનિટ", FaceCategory.DIGITAL),

    // +6 Dedicated Gujarati Numeral Clock Faces
    GUJARATI_STACK("Gujarati Stack", "ગુજરાતી સ્ટેક", FaceCategory.GUJARATI),
    GUJARATI_OUTLINE("Gujarati Hollow", "ગુજરાતી હોલો", FaceCategory.GUJARATI),
    GUJARATI_TALL("Gujarati Tall", "ગુજરાતી લાંબા", FaceCategory.GUJARATI),
    GUJARATI_GLASS("Gujarati Glass", "ગુજરાતી ગ્લાસ", FaceCategory.GUJARATI),
    GUJARATI_DIGITAL("Gujarati Digital", "ગુજરાતી ડિજિટલ", FaceCategory.GUJARATI),
    GUJARATI_ANALOG("Gujarati Dial", "ગુજરાતી એનાલોગ", FaceCategory.GUJARATI),

    // +3 3D Page-Flip Seconds Digital Clock Faces
    FLIP_SECONDS("Flip Page Sec", "પેજ ફ્લિપ", FaceCategory.DIGITAL),
    FLIP_FULL_DECK("Page Flip Pro", "ફ્લિપ ડેક પ્રો", FaceCategory.DIGITAL),
    FLIP_GUJARATI("Gujarati Flip", "ગુજરાતી ફ્લિપ", FaceCategory.GUJARATI),

    // +6 Dedicated Classical Sanskrit Numeral Clock Faces (Total = 57!)
    SANSKRIT_STACK("Sanskrit Stack", "સંસ્કૃત સ્ટેક", FaceCategory.SANSKRIT),
    SANSKRIT_OUTLINE("Sanskrit Hollow", "સંસ્કૃત હોલો", FaceCategory.SANSKRIT),
    SANSKRIT_TALL("Sanskrit Tall", "સંસ્કૃત લાંબા", FaceCategory.SANSKRIT),
    SANSKRIT_GLASS("Sanskrit Glass", "સંસ્કૃત ગ્લાસ", FaceCategory.SANSKRIT),
    SANSKRIT_ANALOG("Sanskrit Dial", "સંસ્કૃત એનાલોગ", FaceCategory.SANSKRIT),
    SANSKRIT_FLIP("Sanskrit Flip", "સંસ્કૃત ફ્લિપ", FaceCategory.SANSKRIT);

    val isGujaratiFace: Boolean
        get() = category == FaceCategory.GUJARATI

    val isSanskritFace: Boolean
        get() = category == FaceCategory.SANSKRIT

    val isFlipPageFace: Boolean
        get() = this == FLIP_SECONDS || this == FLIP_FULL_DECK || this == FLIP_GUJARATI || this == SANSKRIT_FLIP
}

enum class NumeralScript(val displayEn: String, val displayGu: String) {
    DEFAULT("0-9", "0-9"),
    GUJARATI("૦-૯", "ગુજ. ૦-૯"),
    SANSKRIT("०-९", "संस्कृत ०-९")
}

enum class DigitDepthLayer(val displayEn: String, val displayGu: String) {
    BEHIND("Behind", "પાછળ"),
    SPLIT("Split 3D", "સ્પ્લિટ 3D"),
    FRONT("Front", "આગળ")
}

enum class ClockShape(val displayEn: String, val displayGu: String) {
    FLOATING("Floating", "ફ્લોટિંગ"),
    CIRCLE("Circle", "ગોળ"),
    SQUIRCLE("Squircle", "સ્ક્વર્કલ"),
    CAPSULE("Capsule", "કેપ્સ્યુલ"),
    ARCH("Arch", "કમાન")
}

enum class ClockFontStyle(val displayEn: String, val displayGu: String) {
    POSTER("Poster", "પોસ્ટર"),
    GEOMETRIC("Modern", "મોડર્ન"),
    MONO("Mono", "મોનો"),
    SERIF("Serif", "સેરિફ")
}

enum class ClockPalette(
    val displayEn: String,
    val displayGu: String,
    val primaryHex: Int,
    val secondaryHex: Int,
    val accentHex: Int,
    val surfaceHex: Int
) {
    AMBER_OBSIDIAN(
        "Amber",
        "એમ્બર",
        0xFFF4F1EA.toInt(),
        0xFFD2CBBF.toInt(),
        0xFFFF9F1C.toInt(),
        0xFF14161B.toInt()
    ),
    ICE_CYAN(
        "Glacier",
        "ગ્લેશિયર",
        0xFFEFF8FF.toInt(),
        0xFFB5DCF4.toInt(),
        0xFF38BDF8.toInt(),
        0xFF0E1B26.toInt()
    ),
    WARM_IVORY(
        "Ivory",
        "હાથીદાંત",
        0xFFFFFBF2.toInt(),
        0xFFE9D8BE.toInt(),
        0xFFE07A22.toInt(),
        0xFF231D16.toInt()
    ),
    ROSE_QUARTZ(
        "Quartz",
        "ક્વાર્ટ્ઝ",
        0xFFFFF2F4.toInt(),
        0xFFF2C6CE.toInt(),
        0xFFFB7185.toInt(),
        0xFF251519.toInt()
    ),
    SAGE_MINT(
        "Sage",
        "સેજ",
        0xFFF0FDF8.toInt(),
        0xFFB7E9D5.toInt(),
        0xFF34D399.toInt(),
        0xFF11211B.toInt()
    ),
    GOLD_NOIR(
        "Noir Gold",
        "ગોલ્ડ",
        0xFFF8E7BE.toInt(),
        0xFFD2B778.toInt(),
        0xFFEAB308.toInt(),
        0xFF151310.toInt()
    );

    val primaryColor: Color get() = Color(primaryHex)
    val accentColor: Color get() = Color(accentHex)
    val surfaceColor: Color get() = Color(surfaceHex)
}

enum class DepthBackdrop(
    val displayEn: String,
    val displayGu: String
) {
    ALPINE("Alpine Peak", "આલ્પાઇન શિખર"),
    DESERT("Desert Dune", "રણની ટેકરી"),
    RIDGE("Misty Ridge", "ધુમ્મસ પર્વત"),
    OBSIDIAN("Pure Dark", "શુદ્ધ ડાર્ક"),
    CUSTOM("My Photo", "મારો ફોટો")
}

data class ClockFaceConfig(
    val faceId: ClockFaceId = ClockFaceId.EDITORIAL_STACK,
    val shape: ClockShape = ClockShape.FLOATING,
    val fontStyle: ClockFontStyle = ClockFontStyle.POSTER,
    val palette: ClockPalette = ClockPalette.AMBER_OBSIDIAN,
    val backdrop: DepthBackdrop = DepthBackdrop.ALPINE,
    val customPhotoUri: String? = null,
    val depthEnabled: Boolean = true,
    val depthStrength: Float = 0.85f,       // 0.0 .. 1.0 (occlusion + shadow + parallax separation)
    val clockScale: Float = 1.0f,           // 0.65 .. 1.35
    val verticalOffset: Float = -0.02f,     // -0.35 .. +0.35 (fraction of height)
    val clockOpacity: Float = 0.94f,        // 0.40 .. 1.0
    val cornerRadiusRatio: Float = 0.22f,   // 0.0 .. 0.45 for Squircle/Flip
    val showDate: Boolean = true,
    val showSeconds: Boolean = false,
    val showShadow: Boolean = true,
    val showParallaxHint: Boolean = true,
    // Independent digit depth & vertical adjustments
    val hourOffsetY: Float = 0f,            // -0.25 .. +0.25 (fraction of height)
    val minuteOffsetY: Float = 0f,          // -0.25 .. +0.25 (fraction of height)
    val digitSpacingY: Float = 1.0f,        // 0.65 .. 1.40 (gap multiplier between HH and MM)
    val digitStretchY: Float = 1.0f,        // 0.85 .. 1.65 (vertical elongation of clock digits)
    val digitDepthLayer: DigitDepthLayer = DigitDepthLayer.BEHIND,
    val useGujaratiDigits: Boolean = false,
    val numeralScript: NumeralScript = NumeralScript.DEFAULT
) {
    val effectiveNumeralScript: NumeralScript
        get() = when {
            faceId.isSanskritFace -> NumeralScript.SANSKRIT
            faceId.isGujaratiFace -> NumeralScript.GUJARATI
            numeralScript != NumeralScript.DEFAULT -> numeralScript
            useGujaratiDigits -> NumeralScript.GUJARATI
            else -> NumeralScript.DEFAULT
        }

    fun toJsonString(): String = JSONObject().apply {
        put("faceId", faceId.name)
        put("shape", shape.name)
        put("fontStyle", fontStyle.name)
        put("palette", palette.name)
        put("backdrop", backdrop.name)
        put("customPhotoUri", customPhotoUri ?: "")
        put("depthEnabled", depthEnabled)
        put("depthStrength", depthStrength.toDouble())
        put("clockScale", clockScale.toDouble())
        put("verticalOffset", verticalOffset.toDouble())
        put("clockOpacity", clockOpacity.toDouble())
        put("cornerRadiusRatio", cornerRadiusRatio.toDouble())
        put("showDate", showDate)
        put("showSeconds", showSeconds)
        put("showShadow", showShadow)
        put("showParallaxHint", showParallaxHint)
        put("hourOffsetY", hourOffsetY.toDouble())
        put("minuteOffsetY", minuteOffsetY.toDouble())
        put("digitSpacingY", digitSpacingY.toDouble())
        put("digitStretchY", digitStretchY.toDouble())
        put("digitDepthLayer", digitDepthLayer.name)
        put("useGujaratiDigits", useGujaratiDigits)
        put("numeralScript", numeralScript.name)
    }.toString()

    companion object {
        fun fromJsonString(raw: String?): ClockFaceConfig {
            if (raw.isNullOrBlank()) return ClockFaceConfig()
            return runCatching {
                val obj = JSONObject(raw)
                val legacyGu = obj.optBoolean("useGujaratiDigits", false)
                val parsedScript = if (obj.has("numeralScript")) {
                    enumOrDefault(obj.optString("numeralScript"), NumeralScript.DEFAULT)
                } else if (legacyGu) {
                    NumeralScript.GUJARATI
                } else {
                    NumeralScript.DEFAULT
                }
                ClockFaceConfig(
                    faceId = enumOrDefault(obj.optString("faceId"), ClockFaceId.EDITORIAL_STACK),
                    shape = enumOrDefault(obj.optString("shape"), ClockShape.FLOATING),
                    fontStyle = enumOrDefault(obj.optString("fontStyle"), ClockFontStyle.POSTER),
                    palette = enumOrDefault(obj.optString("palette"), ClockPalette.AMBER_OBSIDIAN),
                    backdrop = enumOrDefault(obj.optString("backdrop"), DepthBackdrop.ALPINE),
                    customPhotoUri = obj.optString("customPhotoUri").takeIf { it.isNotBlank() },
                    depthEnabled = obj.optBoolean("depthEnabled", true),
                    depthStrength = obj.optDouble("depthStrength", 0.85).toFloat().coerceIn(0f, 1f),
                    clockScale = obj.optDouble("clockScale", 1.0).toFloat().coerceIn(0.65f, 1.35f),
                    verticalOffset = obj.optDouble("verticalOffset", -0.02).toFloat().coerceIn(-0.35f, 0.35f),
                    clockOpacity = obj.optDouble("clockOpacity", 0.94).toFloat().coerceIn(0.4f, 1f),
                    cornerRadiusRatio = obj.optDouble("cornerRadiusRatio", 0.22).toFloat().coerceIn(0f, 0.45f),
                    showDate = obj.optBoolean("showDate", true),
                    showSeconds = obj.optBoolean("showSeconds", false),
                    showShadow = obj.optBoolean("showShadow", true),
                    showParallaxHint = obj.optBoolean("showParallaxHint", true),
                    hourOffsetY = obj.optDouble("hourOffsetY", 0.0).toFloat().coerceIn(-0.25f, 0.25f),
                    minuteOffsetY = obj.optDouble("minuteOffsetY", 0.0).toFloat().coerceIn(-0.25f, 0.25f),
                    digitSpacingY = obj.optDouble("digitSpacingY", 1.0).toFloat().coerceIn(0.65f, 1.40f),
                    digitStretchY = obj.optDouble("digitStretchY", 1.0).toFloat().coerceIn(0.85f, 1.65f),
                    digitDepthLayer = enumOrDefault(obj.optString("digitDepthLayer"), DigitDepthLayer.BEHIND),
                    useGujaratiDigits = legacyGu || parsedScript == NumeralScript.GUJARATI,
                    numeralScript = parsedScript
                )
            }.getOrDefault(ClockFaceConfig())
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T {
            return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
        }
    }
}

/**
 * Synchronous SharedPreferences mirror so Home Screen AppWidgetProvider and
 * Lock Screen WallpaperService can read the exact active ClockFaceConfig instantly.
 */
object ClockFaceConfigStore {
    private const val PREFS_NAME = "chrono_face_config"
    private const val KEY_JSON = "active_face_json"
    private const val KEY_IS_24H = "is_24_hour"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(context: Context, config: ClockFaceConfig, is24Hour: Boolean? = null) {
        val editor = prefs(context).edit().putString(KEY_JSON, config.toJsonString())
        if (is24Hour != null) editor.putBoolean(KEY_IS_24H, is24Hour)
        editor.apply()
    }

    fun load(context: Context): ClockFaceConfig =
        ClockFaceConfig.fromJsonString(prefs(context).getString(KEY_JSON, null))

    fun loadIs24Hour(context: Context): Boolean =
        prefs(context).getBoolean(KEY_IS_24H, false)
}
