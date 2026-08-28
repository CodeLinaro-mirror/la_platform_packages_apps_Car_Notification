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
import android.app.Person;
import android.os.Looper;
import android.os.UserHandle;
import android.service.notification.StatusBarNotification;
import android.testing.TestableContext;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.notification.AlertEntry;
import com.android.car.notification.NotificationClickHandlerFactory;
import com.android.car.notification.NotificationUtils;
import com.android.car.notification.R;
import com.android.dx.mockito.inline.extended.ExtendedMockito;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.MockitoSession;
import org.mockito.quality.Strictness;

@RunWith(AndroidJUnit4.class)
public class MessageNotificationViewHolderTest {
    private static final String PKG = "com.android.car.notification.template";
    private static final String OP_PKG = "OpPackage";
    private static final int ID = 1;
    private static final String TAG = "Tag";
    private static final int UID = 2;
    private static final int INITIAL_PID = 3;
    private static final String CHANNEL_ID = "CHANNEL_ID";
    private static final String OVERRIDE_GROUP_KEY = "OVERRIDE_GROUP_KEY";
    private static final long POST_TIME = 12345L;
    private static final long TEST_WHEN = 500000L;
    private static final UserHandle USER_HANDLE = new UserHandle(/* userId= */ 12);
    private static final String APP_NAME = "Test Messaging App";
    private static final String USER_NAME = "User";
    private static final String SENDER_NAME = "Sender";
    private static final String FIRST_MESSAGE = "First message";
    private static final String SECOND_MESSAGE = "Second message";
    private static final String CONVERSATION_TITLE = "Team Chat";

    public final TestableContext mContext = new TestableContext(
            ApplicationProvider.getApplicationContext());
    private MessageNotificationViewHolder mViewHolder;
    private View mItemView;
    private CarNotificationBodyView mBodyView;
    private MockitoSession mSession;

    @Mock
    private NotificationClickHandlerFactory mClickHandlerFactory;

    @Before
    public void setup() {
        if (Looper.myLooper() == null) {
            Looper.prepare();
        }
        MockitoAnnotations.initMocks(this);
        mSession = ExtendedMockito.mockitoSession()
                .initMocks(this)
                .mockStatic(NotificationUtils.class)
                .strictness(Strictness.LENIENT)
                .startMocking();

        when(NotificationUtils.getAppName(any(), any())).thenReturn(APP_NAME);

        mContext.getOrCreateTestableResources().addOverride(
                R.bool.config_useLauncherIcon, /* value= */ false);

        LayoutInflater inflater = LayoutInflater.from(mContext);
        mItemView = inflater.inflate(R.layout.message_notification_template, /* root= */ null);

        mViewHolder = new MessageNotificationViewHolder(mItemView, mClickHandlerFactory);
        mBodyView = mItemView.findViewById(R.id.notification_body);
    }

    @After
    public void tearDown() {
        if (mSession != null) {
            mSession.finishMocking();
        }
    }

    private AlertEntry createMessageAlertEntry(boolean showsTime, long when, boolean isGroup,
            String... messageTexts) {
        Person user = new Person.Builder().setName(USER_NAME).build();
        Notification.MessagingStyle messagingStyle = new Notification.MessagingStyle(user);
        if (isGroup) {
            messagingStyle.setConversationTitle(CONVERSATION_TITLE);
            messagingStyle.setGroupConversation(true);
        }
        Person sender = new Person.Builder().setName(SENDER_NAME).build();
        for (String msg : messageTexts) {
            messagingStyle.addMessage(msg, System.currentTimeMillis(), sender);
        }

        Notification.Builder builder = new Notification.Builder(mContext, CHANNEL_ID)
                .setStyle(messagingStyle)
                .setWhen(when)
                .setShowWhen(showsTime);

        Notification notification = builder.build();
        StatusBarNotification sbn = new StatusBarNotification(PKG, OP_PKG, ID, TAG, UID,
                INITIAL_PID, notification, USER_HANDLE, OVERRIDE_GROUP_KEY, POST_TIME);
        return new AlertEntry(sbn);
    }

    private AlertEntry createStandardAlertEntry(boolean showsTime, long when, String title,
            String text) {
        Notification.Builder builder = new Notification.Builder(mContext, CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(text)
                .setWhen(when)
                .setShowWhen(showsTime);

        Notification notification = builder.build();
        StatusBarNotification sbn = new StatusBarNotification(PKG, OP_PKG, ID, TAG, UID,
                INITIAL_PID, notification, USER_HANDLE, OVERRIDE_GROUP_KEY, POST_TIME);
        return new AlertEntry(sbn);
    }

    @Test
    public void onBind_showsTimeTrue_whenGreaterThanZero_timeViewVisible() {
        AlertEntry alertEntry = createMessageAlertEntry(/* showsTime= */ true, TEST_WHEN,
                /* isGroup= */ false, FIRST_MESSAGE);

        mViewHolder.bind(alertEntry, /* isInGroup= */ false, /* isHeadsUp= */ false,
                /* isSeen= */ false);

        View timeView = mBodyView.findViewById(R.id.time);
        assertThat(timeView.getVisibility()).isEqualTo(View.VISIBLE);
    }

    @Test
    public void onBind_showsTimeTrue_whenZero_timeViewGone() {
        AlertEntry alertEntry = createMessageAlertEntry(/* showsTime= */ true, /* when= */ 0L,
                /* isGroup= */ false, FIRST_MESSAGE);

        mViewHolder.bind(alertEntry, /* isInGroup= */ false, /* isHeadsUp= */ false,
                /* isSeen= */ false);

        View timeView = mBodyView.findViewById(R.id.time);
        assertThat(timeView.getVisibility()).isEqualTo(View.GONE);
    }

    @Test
    public void onBind_showsTimeFalse_timeViewGone() {
        AlertEntry alertEntry = createMessageAlertEntry(/* showsTime= */ false, TEST_WHEN,
                /* isGroup= */ false, FIRST_MESSAGE);

        mViewHolder.bind(alertEntry, /* isInGroup= */ false, /* isHeadsUp= */ false,
                /* isSeen= */ false);

        View timeView = mBodyView.findViewById(R.id.time);
        assertThat(timeView.getVisibility()).isEqualTo(View.GONE);
    }

    @Test
    public void onBind_singleMessage_displaysSenderAndMessageContent() {
        AlertEntry alertEntry = createMessageAlertEntry(/* showsTime= */ true, TEST_WHEN,
                /* isGroup= */ false, FIRST_MESSAGE);

        mViewHolder.bind(alertEntry, /* isInGroup= */ false, /* isHeadsUp= */ false,
                /* isSeen= */ false);

        TextView titleView = mBodyView.findViewById(R.id.notification_body_title);
        TextView contentView = mBodyView.findViewById(R.id.notification_body_content);

        assertThat(titleView.getText().toString()).isEqualTo(SENDER_NAME);
        assertThat(contentView.getText().toString()).isEqualTo(FIRST_MESSAGE);
    }

    @Test
    public void onBind_groupMessage_displaysConversationTitleAndSenderPrefix() {
        AlertEntry alertEntry = createMessageAlertEntry(/* showsTime= */ true, TEST_WHEN,
                /* isGroup= */ true, FIRST_MESSAGE);

        mViewHolder.bind(alertEntry, /* isInGroup= */ false, /* isHeadsUp= */ false,
                /* isSeen= */ false);

        TextView titleView = mBodyView.findViewById(R.id.notification_body_title);
        TextView contentView = mBodyView.findViewById(R.id.notification_body_content);

        assertThat(titleView.getText().toString()).isEqualTo(CONVERSATION_TITLE);
        assertThat(contentView.getText().toString()).contains(SENDER_NAME);
        assertThat(contentView.getText().toString()).contains(FIRST_MESSAGE);
    }

    @Test
    public void onBind_multipleMessages_displaysCountButton() {
        AlertEntry alertEntry = createMessageAlertEntry(/* showsTime= */ true, TEST_WHEN,
                /* isGroup= */ false, FIRST_MESSAGE, SECOND_MESSAGE);

        mViewHolder.bind(alertEntry, /* isInGroup= */ false, /* isHeadsUp= */ false,
                /* isSeen= */ false);

        TextView countView = mBodyView.findViewById(R.id.message_count);
        assertThat(countView.getVisibility()).isEqualTo(View.VISIBLE);
        assertThat(countView.getText().toString()).isNotEmpty();
    }

    @Test
    public void onExpandCount_whenGreaterThanZero_timeViewRemainsVisible() {
        AlertEntry alertEntry = createMessageAlertEntry(/* showsTime= */ true, TEST_WHEN,
                /* isGroup= */ false, FIRST_MESSAGE, SECOND_MESSAGE);

        mViewHolder.bind(alertEntry, /* isInGroup= */ false, /* isHeadsUp= */ false,
                /* isSeen= */ false);

        TextView countView = mBodyView.findViewById(R.id.message_count);
        countView.performClick();

        View timeView = mBodyView.findViewById(R.id.time);
        TextView contentView = mBodyView.findViewById(R.id.notification_body_content);

        assertThat(timeView.getVisibility()).isEqualTo(View.VISIBLE);
        assertThat(contentView.getText().toString()).contains(FIRST_MESSAGE);
        assertThat(contentView.getText().toString()).contains(SECOND_MESSAGE);
    }

    @Test
    public void onExpandCount_whenZero_timeViewRemainsGone() {
        AlertEntry alertEntry = createMessageAlertEntry(/* showsTime= */ true, /* when= */ 0L,
                /* isGroup= */ false, FIRST_MESSAGE, SECOND_MESSAGE);

        mViewHolder.bind(alertEntry, /* isInGroup= */ false, /* isHeadsUp= */ false,
                /* isSeen= */ false);

        TextView countView = mBodyView.findViewById(R.id.message_count);
        countView.performClick();

        View timeView = mBodyView.findViewById(R.id.time);
        TextView contentView = mBodyView.findViewById(R.id.notification_body_content);

        assertThat(timeView.getVisibility()).isEqualTo(View.GONE);
        assertThat(contentView.getText().toString()).contains(FIRST_MESSAGE);
        assertThat(contentView.getText().toString()).contains(SECOND_MESSAGE);
    }

    @Test
    public void onBindRestricted_singleMessage_displaysRestrictedNewMessageText() {
        AlertEntry alertEntry = createMessageAlertEntry(/* showsTime= */ true, TEST_WHEN,
                /* isGroup= */ false, FIRST_MESSAGE);

        mViewHolder.bindRestricted(alertEntry, /* isInGroup= */ false, /* isHeadsUp= */ false,
                /* isSeen= */ false);

        TextView contentView = mBodyView.findViewById(R.id.notification_body_content);
        TextView countView = mBodyView.findViewById(R.id.message_count);

        assertThat(contentView.getText().toString())
                .isEqualTo(mContext.getString(R.string.restricted_hun_message_content));
        assertThat(countView.getVisibility()).isEqualTo(View.GONE);
    }

    @Test
    public void onBindRestricted_multipleMessages_displaysRestrictedNumberedContentText() {
        AlertEntry alertEntry = createMessageAlertEntry(/* showsTime= */ true, TEST_WHEN,
                /* isGroup= */ false, FIRST_MESSAGE, SECOND_MESSAGE);

        mViewHolder.bindRestricted(alertEntry, /* isInGroup= */ false, /* isHeadsUp= */ false,
                /* isSeen= */ false);

        TextView contentView = mBodyView.findViewById(R.id.notification_body_content);
        TextView countView = mBodyView.findViewById(R.id.message_count);

        assertThat(contentView.getText().toString()).isEqualTo(
                mContext.getResources().getQuantityString(
                        R.plurals.restricted_numbered_message_content, 2, 2));
        assertThat(countView.getVisibility()).isEqualTo(View.GONE);
    }

    @Test
    public void onBind_nonMessagingStyle_fallsBackToStandardFields() {
        String standardTitle = "Standard Title";
        String standardText = "Standard notification content text";
        AlertEntry alertEntry = createStandardAlertEntry(/* showsTime= */ true, TEST_WHEN,
                standardTitle, standardText);

        mViewHolder.bind(alertEntry, /* isInGroup= */ false, /* isHeadsUp= */ false,
                /* isSeen= */ false);

        TextView titleView = mBodyView.findViewById(R.id.notification_body_title);
        TextView contentView = mBodyView.findViewById(R.id.notification_body_content);

        assertThat(titleView.getText().toString()).isEqualTo(standardTitle);
        assertThat(contentView.getText().toString()).isEqualTo(standardText);
    }

    @Test
    public void onReset_resetsViews() {
        AlertEntry alertEntry = createMessageAlertEntry(/* showsTime= */ true, TEST_WHEN,
                /* isGroup= */ false, FIRST_MESSAGE);

        mViewHolder.bind(alertEntry, /* isInGroup= */ false, /* isHeadsUp= */ false,
                /* isSeen= */ false);
        mViewHolder.reset();

        View timeView = mBodyView.findViewById(R.id.time);
        TextView titleView = mBodyView.findViewById(R.id.notification_body_title);

        assertThat(timeView.getVisibility()).isEqualTo(View.GONE);
        assertThat(titleView.getVisibility()).isEqualTo(View.GONE);
    }
}
