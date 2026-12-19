package com.smartplay.pronext.data

import com.smartplay.pronext.R
import java.util.Locale

enum class MarutiChannel(val label: String) {
    NEXA("NEXA"),
    ARENA("ARENA")
}

data class MarutiCarModel(
    val id: String,
    val name: String,
    val channel: MarutiChannel,
    val bodyStyle: String, // hatchback | suv | sedan | mpv
    val bodyLabel: String,
    val systemLabel: String,
    val heroRes: Int,
    val topDownRes: Int,
    val codeHints: List<String> = emptyList(),
    val exactRender: Boolean = false
)

data class ResolvedMarutiSelection(
    val model: MarutiCarModel?,
    val displayTitle: String,
    val bodyLabel: String,
    val colorLabel: String,
    val heroRes: Int,
    val topDownRes: Int,
    val autoDetected: Boolean,
    val needsUserSelection: Boolean,
    val suggestedModels: List<MarutiCarModel>
)

/**
 * Full catalog of Maruti Suzuki models equipped with SmartPlay Pro / SmartPlay Pro+.
 */
object MarutiCatalog {

    val allModels: List<MarutiCarModel> = listOf(
        // NEXA
        MarutiCarModel(
            id = "baleno",
            name = "Baleno",
            channel = MarutiChannel.NEXA,
            bodyStyle = "hatchback",
            bodyLabel = "Hatchback",
            systemLabel = "SmartPlay Pro / Pro+",
            heroRes = R.drawable.car_model_baleno,
            topDownRes = R.drawable.car_topdown_hatch,
            codeHints = listOf("YRA", "YTA"),
            exactRender = true
        ),
        MarutiCarModel(
            id = "fronx",
            name = "Fronx",
            channel = MarutiChannel.NEXA,
            bodyStyle = "suv",
            bodyLabel = "Crossover SUV",
            systemLabel = "SmartPlay Pro / Pro+",
            heroRes = R.drawable.car_model_fronx,
            topDownRes = R.drawable.car_topdown_suv,
            codeHints = listOf("YTB", "YTA/B"),
            exactRender = true
        ),
        MarutiCarModel(
            id = "grand_vitara",
            name = "Grand Vitara",
            channel = MarutiChannel.NEXA,
            bodyStyle = "suv",
            bodyLabel = "SUV",
            systemLabel = "SmartPlay Pro / Pro+",
            heroRes = R.drawable.car_model_grand_vitara,
            topDownRes = R.drawable.car_topdown_suv,
            codeHints = listOf("YFG", "YWD"),
            exactRender = true
        ),
        MarutiCarModel(
            id = "jimny",
            name = "Jimny",
            channel = MarutiChannel.NEXA,
            bodyStyle = "suv",
            bodyLabel = "4x4 SUV",
            systemLabel = "SmartPlay Pro+",
            heroRes = R.drawable.car_hero_suv,
            topDownRes = R.drawable.car_topdown_suv,
            codeHints = listOf("YHB", "JB74")
        ),
        MarutiCarModel(
            id = "xl6",
            name = "XL6",
            channel = MarutiChannel.NEXA,
            bodyStyle = "mpv",
            bodyLabel = "MPV",
            systemLabel = "SmartPlay Pro",
            heroRes = R.drawable.car_hero_mpv,
            topDownRes = R.drawable.car_topdown_mpv,
            codeHints = listOf("YXL")
        ),
        // ARENA
        MarutiCarModel(
            id = "swift",
            name = "Swift",
            channel = MarutiChannel.ARENA,
            bodyStyle = "hatchback",
            bodyLabel = "Hatchback",
            systemLabel = "SmartPlay Pro / Pro+",
            heroRes = R.drawable.car_hero_hatch,
            topDownRes = R.drawable.car_topdown_hatch,
            codeHints = listOf("YED", "Z12")
        ),
        MarutiCarModel(
            id = "dzire",
            name = "Dzire",
            channel = MarutiChannel.ARENA,
            bodyStyle = "sedan",
            bodyLabel = "Sedan",
            systemLabel = "SmartPlay Pro / Pro+",
            heroRes = R.drawable.car_hero_sedan,
            topDownRes = R.drawable.car_topdown_sedan,
            codeHints = listOf("YSD")
        ),
        MarutiCarModel(
            id = "brezza",
            name = "Brezza",
            channel = MarutiChannel.ARENA,
            bodyStyle = "suv",
            bodyLabel = "Compact SUV",
            systemLabel = "SmartPlay Pro / Pro+",
            heroRes = R.drawable.car_hero_suv,
            topDownRes = R.drawable.car_topdown_suv,
            codeHints = listOf("YTA")
        ),
        MarutiCarModel(
            id = "ertiga",
            name = "Ertiga",
            channel = MarutiChannel.ARENA,
            bodyStyle = "mpv",
            bodyLabel = "MPV",
            systemLabel = "SmartPlay Pro",
            heroRes = R.drawable.car_hero_mpv,
            topDownRes = R.drawable.car_topdown_mpv,
            codeHints = listOf("YNC", "YHA")
        )
    )

    fun findById(id: String): MarutiCarModel? = allModels.firstOrNull { it.id == id }

    fun resolve(snapshot: CarSnapshot, profile: SavedSyncProfile): ResolvedMarutiSelection {
        val rawColor = snapshot.deviceInfo.colorTheme
            .ifBlank { snapshot.telemetry.tpms.carColor }
            .lowercase(Locale.US)
        val colorLabel = rawColor
            .takeIf { it.isNotBlank() && it != "unknown" }
            ?.replaceFirstChar { it.uppercaseChar() }
            ?: "Obsidian"

        // 1. Explicit user model selection always wins
        val manualModel = findById(profile.selectedMarutiModelId)
        if (manualModel != null) {
            val title = profile.carDisplayName.ifBlank { "Maruti ${manualModel.name}" }
            return ResolvedMarutiSelection(
                model = manualModel,
                displayTitle = title,
                bodyLabel = manualModel.bodyLabel,
                colorLabel = colorLabel,
                heroRes = manualModel.heroRes,
                topDownRes = manualModel.topDownRes,
                autoDetected = false,
                needsUserSelection = false,
                suggestedModels = allModels
            )
        }

        // 2. Try automatic detection from HU deviceInfo / TPMS metadata
        val rawCode = snapshot.deviceInfo.model.uppercase(Locale.US)
        val rawType = snapshot.deviceInfo.carType
            .ifBlank { snapshot.telemetry.tpms.carType }
            .lowercase(Locale.US)
        val detectedBody = normalizeBodyStyle(rawType)

        val codeMatches = if (rawCode.isNotBlank()) {
            allModels.filter { m -> m.codeHints.any { hint -> rawCode.contains(hint) } }
        } else {
            emptyList()
        }
        val bodyMatches = if (detectedBody != null) {
            allModels.filter { it.bodyStyle == detectedBody }
        } else {
            emptyList()
        }

        val refined = when {
            codeMatches.isNotEmpty() && detectedBody != null ->
                codeMatches.filter { it.bodyStyle == detectedBody }.ifEmpty { codeMatches }
            codeMatches.isNotEmpty() -> codeMatches
            else -> bodyMatches
        }

        // Exact unique match (e.g., YED -> Swift, YSD -> Dzire, YFG -> Grand Vitara)
        if (refined.size == 1 && !rawCode.contains("/")) {
            val detected = refined.single()
            return ResolvedMarutiSelection(
                model = detected,
                displayTitle = profile.carDisplayName.ifBlank { "Maruti ${detected.name}" },
                bodyLabel = detected.bodyLabel,
                colorLabel = colorLabel,
                heroRes = detected.heroRes,
                topDownRes = detected.topDownRes,
                autoDetected = true,
                needsUserSelection = false,
                suggestedModels = allModels
            )
        }

        // Ambiguous or unknown: fallback visual by body style / override, and prompt user to select
        val fallbackStyle = profile.carAvatarOverride
            .takeIf { it != "auto" }
            ?: detectedBody
            ?: "hatchback"
        val (heroRes, topRes, bodyLabel) = visualsForStyle(fallbackStyle)

        val suggested = if (refined.isNotEmpty()) refined else allModels
        val displayTitle = profile.carDisplayName.ifBlank {
            if (detectedBody != null) "$colorLabel $bodyLabel" else "Select Your Maruti"
        }

        return ResolvedMarutiSelection(
            model = null,
            displayTitle = displayTitle,
            bodyLabel = bodyLabel,
            colorLabel = colorLabel,
            heroRes = heroRes,
            topDownRes = topRes,
            autoDetected = false,
            needsUserSelection = !profile.hasConfirmedCarAvatar,
            suggestedModels = suggested
        )
    }

    private fun normalizeBodyStyle(raw: String): String? = when {
        raw.contains("hatch") -> "hatchback"
        raw.contains("suv") || raw.contains("cross") || raw.contains("yed") -> "suv"
        raw.contains("sedan") -> "sedan"
        raw.contains("mpv") || raw.contains("van") -> "mpv"
        else -> null
    }

    private fun visualsForStyle(style: String): Triple<Int, Int, String> = when (style) {
        "suv" -> Triple(R.drawable.car_hero_suv, R.drawable.car_topdown_suv, "SUV")
        "sedan" -> Triple(R.drawable.car_hero_sedan, R.drawable.car_topdown_sedan, "Sedan")
        "mpv" -> Triple(R.drawable.car_hero_mpv, R.drawable.car_topdown_mpv, "MPV")
        else -> Triple(R.drawable.car_hero_hatch, R.drawable.car_topdown_hatch, "Hatchback")
    }
}
