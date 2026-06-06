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

package com.android.car.notification

import android.graphics.drawable.Icon

/**
 * Relevant data about a current promoted ongoing notification.
 */
data class PromotedNotificationModel(
    val key: String,
    val isHeadsUp: Boolean,
    val postTime: Long,
    val shortCriticalText: String?,
    val icon: Icon?,
    val appName: String?,
    val packageName: String?
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PromotedNotificationModel) return false

        if (key != other.key) return false
        if (isHeadsUp != other.isHeadsUp) return false
        if (postTime != other.postTime) return false
        if (shortCriticalText != other.shortCriticalText) return false
        if (appName != other.appName) return false
        if (packageName != other.packageName) return false

        return areIconsEqual(other)
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + isHeadsUp.hashCode()
        result = 31 * result + postTime.hashCode()
        result = 31 * result + (shortCriticalText?.hashCode() ?: 0)
        result = 31 * result + (appName?.hashCode() ?: 0)
        result = 31 * result + (packageName?.hashCode() ?: 0)
        return result
    }

    fun areIconsEqual(other: PromotedNotificationModel): Boolean {
        if (icon == other.icon) {
            return true
        }
        if (icon == null || other.icon == null) {
            return false
        }
        if (icon.sameAs(other.icon)) {
            return true
        }
        val type = icon.type
        if (type != other.icon.type) {
            return false
        }
        if (type == Icon.TYPE_BITMAP || type == Icon.TYPE_ADAPTIVE_BITMAP) {
            val bitmap = icon.bitmap
            val otherBitmap = other.icon.bitmap
            return bitmap.getWidth() == otherBitmap.getWidth() &&
                    bitmap.getHeight() == otherBitmap.getHeight() &&
                    bitmap.getConfig() == otherBitmap.getConfig() &&
                    bitmap.getGenerationId() == otherBitmap.getGenerationId()
        }
        return false
    }
}
