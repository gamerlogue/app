package it.maicol07.gamerlogue.data

import gamerlogue.sharedui.generated.resources.Res
import gamerlogue.sharedui.generated.resources.review_aspect__audio
import gamerlogue.sharedui.generated.resources.review_aspect__cast
import gamerlogue.sharedui.generated.resources.review_aspect__gameplay
import gamerlogue.sharedui.generated.resources.review_aspect__longevity
import gamerlogue.sharedui.generated.resources.review_aspect__story
import gamerlogue.sharedui.generated.resources.review_aspect__technical
import org.jetbrains.compose.resources.StringResource

/** The top of a section's weight, a percentage of importance. */
const val MAX_SECTION_WEIGHT = 100

/** The weight of a custom section, and of a predefined one with no other default. */
const val DEFAULT_SECTION_WEIGHT = 50

/**
 * A predefined part of a detailed review; [key] is what `rating_details` stores, [defaultWeight] the weight it starts
 * with until the settings change it.
 */
enum class ReviewAspect(val label: StringResource, val defaultWeight: Int) {
    GAMEPLAY(Res.string.review_aspect__gameplay, 80),
    STORY(Res.string.review_aspect__story, 60),
    CAST(Res.string.review_aspect__cast, 40),
    TECHNICAL(Res.string.review_aspect__technical, 50),
    AUDIO(Res.string.review_aspect__audio, 40),
    LONGEVITY(Res.string.review_aspect__longevity, 50);

    val key: String = name.lowercase()

    companion object {
        fun of(key: String): ReviewAspect? = entries.find { it.key == key }
    }
}

/**
 * One part of a detailed review: [key] is a [ReviewAspect.key] or a title the user wrote. [weight] is null when the
 * review weighs every section the same, as every review saved before weights did.
 */
data class ReviewSection(val key: String, val rating: Double?, val review: String, val weight: Int? = null)

/**
 * The mean of `rating to weight` pairs, each rating counting as much as its weight; null without any. Weights that
 * are all zero count the same, so the result is still a rating.
 */
fun weightedRating(ratings: List<Pair<Float, Float>>): Float? {
    if (ratings.isEmpty()) return null
    val totalWeight = ratings.sumOf { it.second.toDouble() }
    if (totalWeight == 0.0) return ratings.map { it.first }.average().toFloat()
    return (ratings.sumOf { (rating, weight) -> rating.toDouble() * weight } / totalWeight).toFloat()
}

/** The whole text of the entry's review, its sections included, as Markdown. */
val LibraryEntry.reviewText: String
    get() = (listOfNotNull(review) + reviewSections.map { it.review }).filter(String::isNotBlank).joinToString("\n\n")
