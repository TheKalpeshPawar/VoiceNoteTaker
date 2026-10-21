package com.thekalpeshpawar.recap.core.network.model.interaction

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * Request body that asks a Gemini model for one answer.
 *
 * @property model model ID, e.g. `"gemini-3.5-flash-lite"`.
 * @property store whether Gemini keeps the interaction after answering.
 * @property generationConfig settings for how the model generates its answer.
 * @property input parts sent to the model, e.g. a prompt and an audio file.
 * @property responseFormat format the answer must follow; null for a free-text answer.
 */
@Serializable
data class InteractionRequest(
    val model: String,
    val store: Boolean,
    @SerialName("generation_config")
    val generationConfig: GenerationConfig,
    val input: List<InputPart>,
    @SerialName("response_format")
    val responseFormat: ResponseFormat? = null,
)

/**
 * Settings for how a model generates its answer.
 *
 * @property thinkingLevel how much the model reasons before answering, e.g. `"low"`.
 */
@Serializable
data class GenerationConfig(
    @SerialName("thinking_level")
    val thinkingLevel: String,
)

/**
 * One part of a request's input: text, or audio referenced by its Files API URI.
 *
 * @property type kind of part: `"text"` or `"audio"`.
 * @property text text of a text part; null for an audio part.
 * @property uri Files API URI of an audio part, e.g.
 *   `"https://generativelanguage.googleapis.com/v1beta/files/1fnchtq4pez2"`; null for a text part.
 * @property mimeType MIME type of an audio part, e.g. `"audio/mp4"`; null for a text part.
 */
@Serializable
data class InputPart(
    val type: String,
    val text: String? = null,
    val uri: String? = null,
    @SerialName("mime_type")
    val mimeType: String? = null,
) {
    companion object {
        /** Creates a text part holding [text]. */
        fun text(text: String): InputPart = InputPart(type = "text", text = text)

        /** Creates an audio part for the uploaded file at [uri], of type [mimeType]. */
        fun audio(uri: String, mimeType: String = "audio/mp4"): InputPart =
            InputPart(type = "audio", uri = uri, mimeType = mimeType)
    }
}

/**
 * Output format that makes the model answer with JSON matching a schema.
 *
 * @property type kind of output, e.g. `"text"`.
 * @property mimeType MIME type of the answer, e.g. `"application/json"`.
 * @property schema JSON Schema the answer must follow, e.g.
 *   `{"type": "object", "properties": {"title": {"type": "string"}}}`.
 */
@Serializable
data class ResponseFormat(
    val type: String,
    @SerialName("mime_type")
    val mimeType: String,
    val schema: JsonObject,
)
