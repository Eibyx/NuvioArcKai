package com.nuvio.tv.data.remote.api

import com.squareup.moshi.Moshi
import org.junit.Assert.assertEquals
import org.junit.Test

class ParentalGuideApiTest {
    @Test
    fun `a level without votes does not lose the whole guide`() {
        val answer = """
            {"parentsGuide":[{"category":"VIOLENCE","severityBreakdowns":[
              {"severityLevel":"mild","voteCount":12},
              {"severityLevel":"severe"}
            ]}]}
        """.trimIndent()

        val guide = Moshi.Builder().build()
            .adapter(ImdbApiParentsGuideResponse::class.java)
            .fromJson(answer)

        assertEquals(listOf(12, 0), guide!!.parentsGuide!!.single().severityBreakdowns!!.map { it.voteCount })
    }
}
