package com.thekalpeshpawar.recap.core.network

/**
 * A test resource read as text, e.g. `TestResourceLoader("gemini/models_list.json")`.
 *
 * @property path path of the resource under `src/test/resources`, e.g. `"gemini/models_list.json"`.
 * @property content the resource's whole text, read as UTF-8.
 */
class TestResourceLoader(val path: String) {

    val content: String = requireNotNull(javaClass.classLoader?.getResourceAsStream(path)) {
        "Missing test resource $path"
    }.use { it.bufferedReader(Charsets.UTF_8).readText() }
}
