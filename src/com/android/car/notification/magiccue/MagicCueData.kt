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

/**
 * Clean, safe Kotlin data hierarchy representing partitioned Magic Cue suggestion payloads.
 * Distinct subtypes differentiate between Smart Actions (where package branding is resolved via intent)
 * and Smart Replies (where app labels are explicitly provided in JSON).
 */
sealed interface MagicCueData {
    val promptText: String

    data class SmartAction(
        override val promptText: String,
        val detail: Detail? = null
    ) : MagicCueData {
        init {
            require(promptText.isNotBlank()) { "promptText cannot be blank" }
        }

        data class Detail(
            val title: String,
            val subtitle: String
        ) {
            init {
                require(title.isNotBlank()) { "title cannot be blank" }
                require(subtitle.isNotBlank()) { "subtitle cannot be blank" }
            }
        }
    }

    data class SmartReply(
        override val promptText: String,
        val title: String,
        val subtitle: String,
        val appLabel: String
    ) : MagicCueData {
        init {
            require(promptText.isNotBlank()) { "promptText cannot be blank" }
            require(title.isNotBlank()) { "title cannot be blank" }
            require(subtitle.isNotBlank()) { "subtitle cannot be blank" }
            require(appLabel.isNotBlank()) { "appLabel cannot be blank" }
        }
    }
}
