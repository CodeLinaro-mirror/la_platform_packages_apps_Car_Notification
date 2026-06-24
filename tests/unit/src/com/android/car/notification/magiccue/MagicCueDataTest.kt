/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.car.notification.magiccue

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MagicCueDataTest {

    @Test
    fun listOfMagicCueData_containsCorrectSubtypes() {
        val smartAction = MagicCueData.SmartAction(promptText = "Action")
        val smartReply = MagicCueData.SmartReply(
            promptText = "Reply",
            title = "Title",
            subtitle = "Subtitle",
            appLabel = "App"
        )
        val items: List<MagicCueData> = listOf(smartAction, smartReply)
        assertThat(items).containsExactly(smartAction, smartReply).inOrder()
    }

    @Test
    fun smartAction_validParams_createsSuccessfully() {
        val action = MagicCueData.SmartAction(
            promptText = "Navigate to Work",
            detail = MagicCueData.SmartAction.Detail("Work", "10 min drive")
        )
        assertThat(action.promptText).isEqualTo("Navigate to Work")
        assertThat(action.detail?.title).isEqualTo("Work")
        assertThat(action.detail?.subtitle).isEqualTo("10 min drive")
    }

    @Test
    fun smartAction_noDetail_createsSuccessfully() {
        val action = MagicCueData.SmartAction(promptText = "Simple Action")
        assertThat(action.promptText).isEqualTo("Simple Action")
        assertThat(action.detail).isNull()
    }

    @Test
    fun smartAction_blankPrompt_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            MagicCueData.SmartAction(promptText = "   ")
        }
    }

    @Test
    fun smartActionDetail_blankTitle_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            MagicCueData.SmartAction.Detail(title = "", subtitle = "Detail subtitle")
        }
    }

    @Test
    fun smartActionDetail_blankSubtitle_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            MagicCueData.SmartAction.Detail(title = "Detail title", subtitle = "   ")
        }
    }

    @Test
    fun smartReply_validParams_createsSuccessfully() {
        val reply = MagicCueData.SmartReply(
            promptText = "Reply 'On my way'",
            title = "On my way",
            subtitle = "Text message",
            appLabel = "Messages"
        )
        assertThat(reply.promptText).isEqualTo("Reply 'On my way'")
        assertThat(reply.title).isEqualTo("On my way")
        assertThat(reply.subtitle).isEqualTo("Text message")
        assertThat(reply.appLabel).isEqualTo("Messages")
    }

    @Test
    fun smartReply_blankPrompt_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            MagicCueData.SmartReply(
                promptText = "",
                title = "Title",
                subtitle = "Subtitle",
                appLabel = "App"
            )
        }
    }

    @Test
    fun smartReply_blankTitle_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            MagicCueData.SmartReply(
                promptText = "Prompt",
                title = "   ",
                subtitle = "Subtitle",
                appLabel = "App"
            )
        }
    }

    @Test
    fun smartReply_blankSubtitle_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            MagicCueData.SmartReply(
                promptText = "Prompt",
                title = "Title",
                subtitle = "",
                appLabel = "App"
            )
        }
    }

    @Test
    fun smartReply_blankAppLabel_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException::class.java) {
            MagicCueData.SmartReply(
                promptText = "Prompt",
                title = "Title",
                subtitle = "Subtitle",
                appLabel = " \n "
            )
        }
    }
}
