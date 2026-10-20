package com.thekalpeshpawar.recap.core.network.model.interaction

/**
 * The model's answer as one string: the text of every `"model_output"` step, in order, with `"thought"` steps left
 * out, e.g. `{"transcript": "…", "title": "…", "summary": "…"}`; empty when the response holds no answer text.
 */
fun InteractionResponse.outputText(): String =
    steps
        .filter { it.type == "model_output" }
        .flatMap { it.content }
        .mapNotNull { it.text }
        .joinToString(separator = "")
