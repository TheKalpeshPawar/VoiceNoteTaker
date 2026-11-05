package com.thekalpeshpawar.recap.core.network.gemini

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * JSON Schemas the answers to Gemini requests must follow.
 */
object GeminiSchemas {

    /** `{transcript, title, summary}`, all required strings. */
    val PROCESSING: JsonObject = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {
            putJsonObject("transcript") { put("type", "string") }
            putJsonObject("title") { put("type", "string") }
            putJsonObject("summary") { put("type", "string") }
        }
        putJsonArray("required") {
            add("transcript")
            add("title")
            add("summary")
        }
    }

    /** `{title, summary}`, both required strings. */
    val SUMMARY: JsonObject = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {
            putJsonObject("title") { put("type", "string") }
            putJsonObject("summary") { put("type", "string") }
        }
        putJsonArray("required") {
            add("title")
            add("summary")
        }
    }

    /** `{actionItems: [{task, owner?, dueDate?}]}`; only `task` is required in each item. */
    val ACTION_ITEMS: JsonObject = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {
            putJsonObject("actionItems") {
                put("type", "array")
                putJsonObject("items") {
                    put("type", "object")
                    putJsonObject("properties") {
                        putJsonObject("task") { put("type", "string") }
                        putJsonObject("owner") {
                            putJsonArray("type") {
                                add("string")
                                add("null")
                            }
                        }
                        putJsonObject("dueDate") {
                            putJsonArray("type") {
                                add("string")
                                add("null")
                            }
                            put("description", "YYYY-MM-DD")
                        }
                    }
                    putJsonArray("required") { add("task") }
                }
            }
        }
        putJsonArray("required") { add("actionItems") }
    }
}
