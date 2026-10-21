package com.thekalpeshpawar.recap.core.network.model

import kotlinx.serialization.Serializable

/**
 * One page of the Gemini models the API key can use.
 *
 * @property models models on this page.
 * @property nextPageToken token that fetches the next page, e.g. `"Chdtb2RlbHMvZ2VtaW5pLTIuNS1mbGFzaA=="`; null on
 *   the last page.
 */
@Serializable
data class ModelListResponse(
    val models: List<ModelDto> = emptyList(),
    val nextPageToken: String? = null,
)

/**
 * A Gemini model.
 *
 * @property name resource name, e.g. `"models/gemini-2.5-flash"`.
 * @property displayName human-readable name, e.g. `"Gemini 2.5 Flash"`.
 */
@Serializable
data class ModelDto(
    val name: String,
    val displayName: String? = null,
)
