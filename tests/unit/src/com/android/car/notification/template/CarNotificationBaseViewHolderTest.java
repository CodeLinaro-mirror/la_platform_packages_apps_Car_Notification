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

package com.android.car.notification.template;

import static com.google.common.truth.Truth.assertThat;

import android.app.Notification;
import android.content.Context;
import android.graphics.drawable.Icon;
import android.os.UserHandle;
import android.service.notification.StatusBarNotification;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.notification.AlertEntry;
import com.android.car.notification.NotificationClickHandlerFactory;
import com.android.car.notification.R;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

@RunWith(AndroidJUnit4.class)
public class CarNotificationBaseViewHolderTest {
    private static final String PKG = "com.android.car.notification.template";
    private static final String OP_PKG = "OpPackage";
    private static final int ID = 1;
    private static final String TAG = "Tag";
    private static final int UID = 2;
    private static final int INITIAL_PID = 3;
    private static final String CHANNEL_ID = "CHANNEL_ID";
    private static final String CONTENT_TITLE = "CONTENT_TITLE";
    private static final String CONTENT_TEXT = "CONTENT_TEXT";
    private static final String OVERRIDE_GROUP_KEY = "OVERRIDE_GROUP_KEY";
    private static final long POST_TIME = 12345L;
    private static final long TEST_WHEN = 500000L;
    private static final UserHandle USER_HANDLE = new UserHandle(/* userId= */ 12);

    private Context mContext;
    private TestViewHolder mViewHolder;

    @Mock
    private NotificationClickHandlerFactory mClickHandlerFactory;

    private static class TestViewHolder extends CarNotificationBaseViewHolder {
        TestViewHolder(View itemView, NotificationClickHandlerFactory clickHandlerFactory) {
            super(itemView, clickHandlerFactory);
        }
    }

    @Before
    public void setup() {
        MockitoAnnotations.initMocks(this);
        mContext = ApplicationProvider.getApplicationContext();
        View itemView = new View(mContext);
        mViewHolder = new TestViewHolder(itemView, mClickHandlerFactory);
    }

    private AlertEntry createAlertEntry(boolean showsTime, long when) {
        Notification.Builder builder = new Notification.Builder(mContext, CHANNEL_ID)
                .setContentTitle(CONTENT_TITLE)
                .setContentText(CONTENT_TEXT)
                .setSmallIcon(Icon.createWithResource(mContext, R.drawable.icon))
                .setLargeIcon(Icon.createWithResource(mContext, R.drawable.icon))
                .setWhen(when)
                .setShowWhen(showsTime);

        Notification notification = builder.build();
        StatusBarNotification sbn = new StatusBarNotification(PKG, OP_PKG, ID, TAG, UID,
                INITIAL_PID, notification, USER_HANDLE, OVERRIDE_GROUP_KEY, POST_TIME);
        return new AlertEntry(sbn);
    }

    @Test
    public void createBodyParametersBuilder_extractsTitleAndContent() {
        AlertEntry alertEntry = createAlertEntry(/* showsTime= */ true, TEST_WHEN);

        CarNotificationBodyView.NotificationBodyParameters params =
                mViewHolder.createBodyParametersBuilder(alertEntry).build();

        assertThat(params.getTitle().toString()).isEqualTo(CONTENT_TITLE);
        assertThat(params.getContent().toString()).isEqualTo(CONTENT_TEXT);
    }

    @Test
    public void createBodyParametersBuilder_extractsSbnAndLargeIcon() {
        AlertEntry alertEntry = createAlertEntry(/* showsTime= */ true, TEST_WHEN);

        CarNotificationBodyView.NotificationBodyParameters params =
                mViewHolder.createBodyParametersBuilder(alertEntry).build();

        assertThat(params.getSbn()).isEqualTo(alertEntry.getStatusBarNotification());
        assertThat(params.getLargeIcon()).isEqualTo(
                alertEntry.getNotification().getLargeIcon());
    }

    @Test
    public void createBodyParametersBuilder_showsTimeTrue_whenGreaterThanZero_setsWhen() {
        AlertEntry alertEntry = createAlertEntry(/* showsTime= */ true, TEST_WHEN);

        CarNotificationBodyView.NotificationBodyParameters params =
                mViewHolder.createBodyParametersBuilder(alertEntry).build();

        assertThat(params.getWhen()).isEqualTo(TEST_WHEN);
    }

    @Test
    public void createBodyParametersBuilder_showsTimeTrue_whenZero_setsWhenNull() {
        AlertEntry alertEntry = createAlertEntry(/* showsTime= */ true, /* when= */ 0L);

        CarNotificationBodyView.NotificationBodyParameters params =
                mViewHolder.createBodyParametersBuilder(alertEntry).build();

        assertThat(params.getWhen()).isNull();
    }

    @Test
    public void createBodyParametersBuilder_showsTimeFalse_setsWhenNull() {
        AlertEntry alertEntry = createAlertEntry(/* showsTime= */ false, TEST_WHEN);

        CarNotificationBodyView.NotificationBodyParameters params =
                mViewHolder.createBodyParametersBuilder(alertEntry).build();

        assertThat(params.getWhen()).isNull();
    }
}
