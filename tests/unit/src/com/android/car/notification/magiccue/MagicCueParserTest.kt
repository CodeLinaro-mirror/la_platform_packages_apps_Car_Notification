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

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MagicCueParserTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dummyIcon = Icon.createWithResource(context, 1)
    private val dummyIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent("DUMMY_ACTION"),
        PendingIntent.FLAG_IMMUTABLE
    )

    @Test
    fun parseAction_validJsonWithDetail_returnsPopulatedSmartAction() {
        val jsonPayload = """{"detail_title":"Send Message","detail_subtitle":"To John Doe"}"""
        val extras = Bundle().apply {
            putCharSequence("android.extra.CONTENT_DESCRIPTION", jsonPayload)
        }
        val action = Notification.Action.Builder(dummyIcon, "Prompt Text", dummyIntent)
            .addExtras(extras)
            .build()

        val parsed = MagicCueParser.parseAction(action)

        assertThat(parsed).isNotNull()
        assertThat(parsed?.promptText).isEqualTo("Prompt Text")
        assertThat(parsed?.detail).isNotNull()
        assertThat(parsed?.detail?.title).isEqualTo("Send Message")
        assertThat(parsed?.detail?.subtitle).isEqualTo("To John Doe")
    }

    @Test
    fun parseAction_validJsonWithoutDetail_returnsActionWithNullDetail() {
        val jsonPayload = """{"other_key":"val"}"""
        val extras = Bundle().apply {
            putCharSequence("android.extra.CONTENT_DESCRIPTION", jsonPayload)
        }
        val action = Notification.Action.Builder(dummyIcon, "Direct Action", dummyIntent)
            .addExtras(extras)
            .build()

        val parsed = MagicCueParser.parseAction(action)

        assertThat(parsed).isNotNull()
        assertThat(parsed?.promptText).isEqualTo("Direct Action")
        assertThat(parsed?.detail).isNull()
    }

    @Test
    fun parseAction_normalAospActionWithoutContentDesc_returnsNull() {
        val action = Notification.Action.Builder(dummyIcon, "Standard Reply", dummyIntent).build()

        val parsed = MagicCueParser.parseAction(action)

        assertThat(parsed).isNull()
    }

    @Test
    fun parseReply_validJson_returnsPopulatedSmartReply() {
        val jsonPayload =
            """{"prompt":"Y","detail_title":"T","detail_subtitle":"S","app_label":"A"}"""

        val parsed = MagicCueParser.parseReply(jsonPayload)

        assertThat(parsed).isNotNull()
        assertThat(parsed?.promptText).isEqualTo("Y")
        assertThat(parsed?.title).isEqualTo("T")
        assertThat(parsed?.subtitle).isEqualTo("S")
        assertThat(parsed?.appLabel).isEqualTo("A")
    }

    @Test
    fun parseReply_missingRequiredField_returnsNull() {
        // missing subtitle and app_label
        val jsonPayload = """{"prompt":"Reply Yes","detail_title":"Confirm"}"""

        val parsed = MagicCueParser.parseReply(jsonPayload)

        assertThat(parsed).isNull()
    }

    @Test
    fun parseReply_malformedString_returnsNullWithoutCrashing() {
        val invalidPayload = "Not a JSON string at all"

        val parsed = MagicCueParser.parseReply(invalidPayload)

        assertThat(parsed).isNull()
    }

    @Test
    fun parseAction_explicitNullInJson_returnsNullDetail() {
        val jsonPayload = """{"detail_title":null,"detail_subtitle":null}"""
        val extras = Bundle().apply {
            putCharSequence("android.extra.CONTENT_DESCRIPTION", jsonPayload)
        }
        val action = Notification.Action.Builder(dummyIcon, "Prompt Text", dummyIntent)
            .addExtras(extras)
            .build()

        val parsed = MagicCueParser.parseAction(action)

        assertThat(parsed).isNotNull()
        assertThat(parsed?.detail).isNull()
    }

    @Test
    fun parseAction_explicitVersion1_returnsPopulatedSmartAction() {
        val jsonPayload =
            """{"version":1,"detail_title":"Send Message","detail_subtitle":"To John"}"""
        val extras = Bundle().apply {
            putCharSequence("android.extra.CONTENT_DESCRIPTION", jsonPayload)
        }
        val action = Notification.Action.Builder(dummyIcon, "Prompt", dummyIntent)
            .addExtras(extras)
            .build()

        val parsed = MagicCueParser.parseAction(action)

        assertThat(parsed).isNotNull()
        assertThat(parsed?.promptText).isEqualTo("Prompt")
        assertThat(parsed?.detail?.subtitle).isEqualTo("To John")
        assertThat(parsed?.detail?.title).isEqualTo("Send Message")
    }

    @Test
    fun parseAction_futureVersion_fallsBackToV1CompatibleFields() {
        val jsonPayload =
            """{"version":99,"detail_title":"Send Message","detail_subtitle":"To John",""" +
            """"new_field":"unsupported"}"""
        val extras = Bundle().apply {
            putCharSequence("android.extra.CONTENT_DESCRIPTION", jsonPayload)
        }
        val action = Notification.Action.Builder(dummyIcon, "Prompt", dummyIntent)
            .addExtras(extras)
            .build()

        val parsed = MagicCueParser.parseAction(action)

        assertThat(parsed).isNotNull()
        assertThat(parsed?.promptText).isEqualTo("Prompt")
        assertThat(parsed?.detail?.subtitle).isEqualTo("To John")
        assertThat(parsed?.detail?.title).isEqualTo("Send Message")
    }
}
