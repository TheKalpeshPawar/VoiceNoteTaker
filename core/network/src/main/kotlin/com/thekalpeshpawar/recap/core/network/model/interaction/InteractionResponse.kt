package com.thekalpeshpawar.recap.core.network.model.interaction

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * A Gemini model's answer to an [InteractionRequest].
 *
 * @property status outcome of the interaction, e.g. `"completed"`.
 * @property model ID of the model that answered, e.g. `"gemini-3.6-flash"`; it can differ from the requested one.
 * @property steps steps the model took, in order, e.g. a `"thought"` step then a `"model_output"` step.
 * @property errors errors reported for the interaction; null when there are none.
 */
@Serializable
data class InteractionResponse(
    val status: String,
    val model: String? = null,
    val steps: List<Step> = emptyList(),
    val errors: JsonElement? = null,
)

/**
 * One step of an interaction.
 *
 * @property type kind of step, e.g. `"thought"` or `"model_output"`.
 * @property content what the step produced; empty for a `"thought"` step.
 * @property error error reported for this step; null when there is none.
 */
@Serializable
data class Step(
    val type: String,
    val content: List<Content> = emptyList(),
    val error: JsonElement? = null,
)

/**
 * One piece of a step's content.
 *
 * @property type kind of content, e.g. `"text"`.
 * @property text text of a `"text"` piece, e.g. the model's JSON answer `"{\"title\": \"Sprint review\"}"`.
 */
@Serializable
data class Content(
    val type: String,
    val text: String? = null,
)
