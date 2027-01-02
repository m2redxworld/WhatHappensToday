package com.m2redx.whtandroid.core.designsystem

import androidx.compose.ui.graphics.luminance
import com.m2redx.whtandroid.core.designsystem.paper.AttentionPaper
import com.m2redx.whtandroid.core.designsystem.paper.LeftoverPaper
import com.m2redx.whtandroid.core.designsystem.paper.Paper
import com.m2redx.whtandroid.core.designsystem.paper.SecondAttentionPaper
import com.m2redx.whtandroid.core.designsystem.paper.SkyTime
import com.m2redx.whtandroid.core.designsystem.paper.colors
import com.m2redx.whtandroid.core.designsystem.paper.skyTimeAt
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyTest {

    @Test
    fun theSkyFollowsTheClock() {
        assertEquals(SkyTime.NIGHT, skyTimeAt(LocalTime.of(5, 59), isDark = false))
        assertEquals(SkyTime.DAY, skyTimeAt(LocalTime.of(6, 0), isDark = false))
        assertEquals(SkyTime.EVENING, skyTimeAt(LocalTime.of(17, 0), isDark = false))
        assertEquals(SkyTime.NIGHT, skyTimeAt(LocalTime.of(20, 0), isDark = false))
        assertEquals(SkyTime.NIGHT, skyTimeAt(LocalTime.NOON, isDark = true))
    }

    /** 4.5 is what WCAG asks for small text. */
    @Test
    fun everythingWrittenOnPaperCanBeRead() {
        SkyTime.entries.forEach { time ->
            val colors = time.colors
            (colors.hills + colors.sky + colors.past + colors.ground + AttentionPaper + SecondAttentionPaper + LeftoverPaper).forEach { paper ->
                assertTrue("$time $paper ${contrast(paper)}", contrast(paper) >= 4.5f)
            }
            colors.rings.forEach { assertTrue("$time $it", contrast(Paper(it, colors.sky.content)) >= 4.5f) }
        }
    }

    @Test
    fun neighbouringHillsDiffer() {
        SkyTime.entries.forEach { time ->
            (1..12).forEach { count ->
                (0 until count).map { time.colors.hill(it, count) }.zipWithNext().forEach { (upper, lower) ->
                    assertNotEquals("$time $count", upper, lower)
                }
            }
        }
    }

    private fun contrast(paper: Paper): Float {
        val (light, dark) = listOf(paper.color.luminance(), paper.content.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }
}
