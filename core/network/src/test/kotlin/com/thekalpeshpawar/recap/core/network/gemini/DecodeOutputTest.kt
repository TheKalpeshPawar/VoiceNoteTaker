package com.thekalpeshpawar.recap.core.network.gemini

import com.thekalpeshpawar.recap.core.network.NetworkError
import com.thekalpeshpawar.recap.core.network.TestResourceLoader
import com.thekalpeshpawar.recap.core.network.di.NetworkModule
import com.thekalpeshpawar.recap.core.network.model.interaction.Content
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionResponse
import com.thekalpeshpawar.recap.core.network.model.interaction.Step
import org.junit.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class DecodeOutputTest {

    private val json = NetworkModule.provideJson()

    private val isoDate = Regex("""\d{4}-\d{2}-\d{2}""")

    private fun recorded(name: String): InteractionResponse =
        json.decodeFromString(TestResourceLoader("gemini/$name").content)

    private fun answer(text: String) = InteractionResponse(
        status = "completed",
        steps = listOf(Step(type = "model_output", content = listOf(Content(type = "text", text = text)))),
    )

    @Test
    fun `recorded processing answer decodes`() {
        val result = recorded("interaction_processing.json").decodeOutput<ProcessingResult>(json)

        assertTrue(result.transcript.isNotBlank())
        assertTrue(result.title.isNotBlank())
        assertTrue(result.summary.isNotBlank())
    }

    @Test
    fun `recorded action items answer decodes with ISO due dates`() {
        val result = recorded("interaction_action_items.json").decodeOutput<ActionItemsResult>(json)

        assertTrue(result.actionItems.isNotEmpty())
        result.actionItems.forEach { item ->
            assertTrue(item.task.isNotBlank())
            item.dueDate?.let { assertTrue(isoDate.matches(it), "dueDate $it") }
        }
    }

    @Test
    fun `answer that is not JSON is not retryable`() {
        assertFailsWith<NetworkError.NotRetryable> {
            answer("not json").decodeOutput<ProcessingResult>(json)
        }
    }

    @Test
    fun `answer missing a required field is not retryable`() {
        assertFailsWith<NetworkError.NotRetryable> {
            answer("""{"title": "Sprint review"}""").decodeOutput<ProcessingResult>(json)
        }
    }

    @Test
    fun `response without an answer is not retryable`() {
        val response = InteractionResponse(status = "completed", steps = listOf(Step(type = "thought")))

        assertFailsWith<NetworkError.NotRetryable> {
            response.decodeOutput<SummaryResult>(json)
        }
    }
}
