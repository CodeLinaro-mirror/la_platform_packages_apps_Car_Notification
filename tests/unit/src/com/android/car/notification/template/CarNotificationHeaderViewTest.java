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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import android.app.Notification;
import android.os.Looper;
import android.os.UserHandle;
import android.service.notification.StatusBarNotification;
import android.testing.TestableContext;
import android.view.View;
import android.widget.DateTimeView;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.notification.AlertEntry;
import com.android.car.notification.NotificationUtils;
import com.android.car.notification.R;
import com.android.dx.mockito.inline.extended.ExtendedMockito;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.MockitoSession;
import org.mockito.quality.Strictness;

@RunWith(AndroidJUnit4.class)
public class CarNotificationHeaderViewTest {
    private static final String PKG = "com.android.car.notification.template";
    private static final String OP_PKG = "OpPackage";
    private static final int ID = 1;
    private static final String TAG = "Tag";
    private static final int UID = 2;
    private static final int INITIAL_PID = 3;
    private static final String CHANNEL_ID = "CHANNEL_ID";
    private static final String CONTENT_TITLE = "CONTENT_TITLE";
    private static final String OVERRIDE_GROUP_KEY = "OVERRIDE_GROUP_KEY";
    private static final long POST_TIME = 12345L;
    private static final long TEST_WHEN = 500000L;
    private static final UserHandle USER_HANDLE = new UserHandle(/* userId= */ 12);
    private static final String APP_NAME = "Test App";

    public final TestableContext mContext = new TestableContext(
            ApplicationProvider.getApplicationContext());
    private CarNotificationHeaderView mCarNotificationHeaderView;
    private MockitoSession mSession;

    @Before
    public void setup() {
        if (Looper.myLooper() == null) {
            Looper.prepare();
        }
        mSession = ExtendedMockito.mockitoSession()
                .initMocks(this)
                .mockStatic(NotificationUtils.class)
                .strictness(Strictness.LENIENT)
                .startMocking();

        mContext.getOrCreateTestableResources().addOverride(
                R.bool.config_useLauncherIcon, /* value= */ false);
        when(NotificationUtils.getAppName(any(), any())).thenReturn(APP_NAME);

        mCarNotificationHeaderView = new CarNotificationHeaderView(mContext, /* attrs= */ null);
        DateTimeView timeView = new DateTimeView(mContext);
        timeView.setId(R.id.time);
        mCarNotificationHeaderView.addView(timeView);
        mCarNotificationHeaderView.onFinishInflate();
    }

    @After
    public void tearDown() {
        if (mSession != null) {
            mSession.finishMocking();
        }
    }

    private AlertEntry createAlertEntry(boolean showsTime, long when) {
        Notification.Builder builder = new Notification.Builder(mContext, CHANNEL_ID)
                .setContentTitle(CONTENT_TITLE)
                .setWhen(when)
                .setShowWhen(showsTime);

        Notification notification = builder.build();
        StatusBarNotification sbn = new StatusBarNotification(PKG, OP_PKG, ID, TAG, UID,
                INITIAL_PID, notification, USER_HANDLE, OVERRIDE_GROUP_KEY, POST_TIME);
        return new AlertEntry(sbn);
    }

    @Test
    public void onBind_showsTimeTrue_whenGreaterThanZero_timeViewVisible() {
        AlertEntry alertEntry = createAlertEntry(/* showsTime= */ true, TEST_WHEN);

        mCarNotificationHeaderView.bind(alertEntry, /* isInGroup= */ false);

        View timeView = mCarNotificationHeaderView.findViewById(R.id.time);
        TextView headerTextView = mCarNotificationHeaderView.findViewById(R.id.header_text);

        assertThat(timeView.getVisibility()).isEqualTo(View.VISIBLE);
        assertThat(headerTextView.getText().toString())
                .contains(mContext.getString(R.string.header_text_separator));
    }

    @Test
    public void onBind_showsTimeTrue_whenZero_timeViewGone() {
        AlertEntry alertEntry = createAlertEntry(/* showsTime= */ true, /* when= */ 0L);

        mCarNotificationHeaderView.bind(alertEntry, /* isInGroup= */ false);

        View timeView = mCarNotificationHeaderView.findViewById(R.id.time);
        TextView headerTextView = mCarNotificationHeaderView.findViewById(R.id.header_text);

        assertThat(timeView.getVisibility()).isEqualTo(View.GONE);
        assertThat(headerTextView.getText().toString())
                .doesNotContain(mContext.getString(R.string.header_text_separator));
    }

    @Test
    public void onBind_showsTimeFalse_timeViewGone() {
        AlertEntry alertEntry = createAlertEntry(/* showsTime= */ false, TEST_WHEN);

        mCarNotificationHeaderView.bind(alertEntry, /* isInGroup= */ false);

        View timeView = mCarNotificationHeaderView.findViewById(R.id.time);
        TextView headerTextView = mCarNotificationHeaderView.findViewById(R.id.header_text);

        assertThat(timeView.getVisibility()).isEqualTo(View.GONE);
        assertThat(headerTextView.getText().toString())
                .doesNotContain(mContext.getString(R.string.header_text_separator));
    }

    @Test
    public void onReset_resetsTimeViewAndHeaderText() {
        AlertEntry alertEntry = createAlertEntry(/* showsTime= */ true, TEST_WHEN);
        mCarNotificationHeaderView.bind(alertEntry, /* isInGroup= */ false);

        mCarNotificationHeaderView.reset();

        View timeView = mCarNotificationHeaderView.findViewById(R.id.time);
        View headerTextView = mCarNotificationHeaderView.findViewById(R.id.header_text);

        assertThat(timeView.getVisibility()).isEqualTo(View.GONE);
        assertThat(headerTextView.getVisibility()).isEqualTo(View.GONE);
    }
}
