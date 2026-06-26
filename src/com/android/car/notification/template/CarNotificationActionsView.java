/*
 * Copyright (C) 2018 The Android Open Source Project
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

import android.app.Notification;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService.Ranking;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.android.car.assist.client.CarAssistUtils;
import com.android.car.notification.AlertEntry;
import com.android.car.notification.NotificationClickHandlerFactory;
import com.android.car.notification.NotificationDataManager;
import com.android.car.notification.NotificationUtils;
import com.android.car.notification.PreprocessingManager;
import com.android.car.notification.R;
import com.android.car.notification.magiccue.MagicCueData;
import com.android.car.notification.magiccue.MagicCueParser;

import java.util.ArrayList;
import java.util.List;

/**
 * Notification actions view that contains the buttons that fire actions.
 */
public class CarNotificationActionsView extends LinearLayout implements
        PreprocessingManager.CallStateListener {
    private static final boolean DEBUG = Build.IS_DEBUGGABLE;
    private static final String TAG = "CarNotificationActionsView";

    // Maximum 3 actions
    // https://developer.android.com/reference/android/app/Notification.Builder.html#addAction
    @VisibleForTesting
    static final int MAX_NUM_ACTIONS = 3;
    @VisibleForTesting
    static final int FIRST_MESSAGE_ACTION_BUTTON_INDEX = 0;
    @VisibleForTesting
    static final int SECOND_MESSAGE_ACTION_BUTTON_INDEX = 1;
    @VisibleForTesting
    static final int THIRD_MESSAGE_ACTION_BUTTON_INDEX = 2;

    private final List<CarNotificationActionButton> mActionButtons = new ArrayList<>();
    private final Context mContext;
    private final CarAssistUtils mCarAssistUtils;
    private final Drawable mActionButtonBackground;
    private final Drawable mCallButtonBackground;
    private final Drawable mDeclineButtonBackground;
    @ColorInt
    private final int mCallButtonTextColor;
    @ColorInt
    private final int mDeclineButtonTextColor;
    private final Drawable mUnmuteButtonBackground;
    private final String mReplyButtonText;
    private final String mPlayButtonText;
    private final String mMuteText;
    private final String mUnmuteText;
    @ColorInt
    private final int mMuteTextColor;
    @ColorInt
    private final int mUnmuteTextColor;
    private final boolean mEnableDirectReply;
    private final boolean mEnablePlay;

    @VisibleForTesting
    final Drawable mPlayButtonDrawable;
    @VisibleForTesting
    final Drawable mReplyButtonDrawable;
    @VisibleForTesting
    final Drawable mMuteButtonDrawable;
    @VisibleForTesting
    final Drawable mUnmuteButtonDrawable;
    private final Drawable mFallbackReplyIcon;
    private final int mMagicCueIconSize;


    private NotificationDataManager mNotificationDataManager;
    private NotificationClickHandlerFactory mNotificationClickHandlerFactory;
    private AlertEntry mAlertEntry;
    private boolean mIsCategoryCall;
    private boolean mIsInCall;
    private String mLastBoundKey;
    private long mLastBoundPostTime;

    private View mMagicCueContainer;
    private View mPromptPill;
    private View mDetailPill;
    private TextView mPromptText;
    private ImageView mDetailIcon;
    private TextView mDetailTitle;
    private TextView mDetailSubtitle;
    private TextView mDetailSource;

    public CarNotificationActionsView(Context context) {
        this(context, /* attrs= */ null);
    }

    public CarNotificationActionsView(Context context, AttributeSet attrs) {
        this(context, attrs, /* defStyleAttr= */ 0);
    }

    public CarNotificationActionsView(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, /* defStyleRes= */ 0);
    }

    public CarNotificationActionsView(
            Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        this(context, attrs, defStyleAttr, defStyleRes, new CarAssistUtils(context));
    }

    @VisibleForTesting
    CarNotificationActionsView(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes, @NonNull CarAssistUtils carAssistUtils) {
        super(context, attrs, defStyleAttr, defStyleRes);
        setOrientation(VERTICAL);

        mContext = context;
        mCarAssistUtils = carAssistUtils;
        mNotificationDataManager = NotificationDataManager.getInstance();
        mActionButtonBackground = mContext.getDrawable(R.drawable.action_button_background);
        mCallButtonBackground = mContext.getDrawable(R.drawable.call_action_button_background);
        mCallButtonBackground.setColorFilter(
                new PorterDuffColorFilter(mContext.getColor(R.color.call_accept_button),
                        PorterDuff.Mode.SRC_IN));
        mDeclineButtonBackground = mContext.getDrawable(R.drawable.call_action_button_background);
        mDeclineButtonBackground.setColorFilter(
                new PorterDuffColorFilter(mContext.getColor(R.color.call_decline_button),
                        PorterDuff.Mode.SRC_IN));
        mCallButtonTextColor = mContext.getColor(R.color.call_accept_button_text);
        mDeclineButtonTextColor = mContext.getColor(R.color.call_decline_button_text);
        mUnmuteButtonBackground = mContext.getDrawable(R.drawable.call_action_button_background);
        mUnmuteButtonBackground.setColorFilter(
                new PorterDuffColorFilter(mContext.getColor(R.color.unmute_button),
                        PorterDuff.Mode.SRC_IN));
        mPlayButtonText = mContext.getString(R.string.assist_action_play_label);
        mReplyButtonText = mContext.getString(R.string.assist_action_reply_label);
        mMuteText = mContext.getString(R.string.action_mute_short);
        mUnmuteText = mContext.getString(R.string.action_unmute_short);
        mPlayButtonDrawable = mContext.getDrawable(R.drawable.ic_play_arrow);
        mReplyButtonDrawable = mContext.getDrawable(R.drawable.ic_reply);
        mMuteButtonDrawable = mContext.getDrawable(R.drawable.ic_mute);
        mUnmuteButtonDrawable = mContext.getDrawable(R.drawable.ic_unmute);
        mFallbackReplyIcon = mContext.getDrawable(R.drawable.ic_reply);
        mMagicCueIconSize = mContext.getResources().getDimensionPixelSize(
                R.dimen.magic_cue_detail_icon_size);
        mEnablePlay =
                mContext.getResources().getBoolean(R.bool.config_enableMessageNotificationPlay);
        mEnableDirectReply = mContext.getResources()
                .getBoolean(R.bool.config_enableMessageNotificationDirectReply);
        mMuteTextColor = mContext.getColor(R.color.icon_tint);
        mUnmuteTextColor = mContext.getColor(R.color.dark_icon_tint);
        init(attrs);
    }

    @VisibleForTesting
    void setNotificationDataManager(NotificationDataManager notificationDataManager) {
        mNotificationDataManager = notificationDataManager;
    }

    private void init(@Nullable AttributeSet attrs) {
        if (attrs != null) {
            TypedArray attributes =
                    mContext.obtainStyledAttributes(attrs, R.styleable.CarNotificationActionsView);
            mIsCategoryCall =
                    attributes.getBoolean(R.styleable.CarNotificationActionsView_categoryCall,
                            /* defaultValue= */ false);
            attributes.recycle();
        }

        inflate(mContext, R.layout.car_notification_actions_view, /* root= */ this);
    }

    /**
     * Re-evaluates whether the ActionsView should be visible based on the presence of actions
     * or a visible dismiss button.
     */
    public void updateVisibility() {
        View dismissButton = findViewById(R.id.dismiss_button);
        boolean hasDismiss = dismissButton != null && dismissButton.getVisibility() == View.VISIBLE;
        boolean hasMagicCue = mMagicCueContainer != null
                && mMagicCueContainer.getVisibility() == View.VISIBLE;
        setVisibility((hasActions() || hasDismiss || hasMagicCue) ? View.VISIBLE : View.GONE);
    }

    private void updateLayoutParams() {
        CarNotificationActionButton dismissButton = findViewById(R.id.dismiss_button);
        View dismissButtonContainer = findViewById(R.id.dismiss_button_container);
        if (dismissButtonContainer == null || dismissButton == null) {
            return;
        }
        LinearLayout.LayoutParams containerParams =
                (LinearLayout.LayoutParams) dismissButtonContainer.getLayoutParams();
        ViewGroup.LayoutParams buttonParams = dismissButton.getLayoutParams();

        if (hasActions()) {
            containerParams.width = LinearLayout.LayoutParams.WRAP_CONTENT;
            containerParams.weight = 0f;
            buttonParams.width = mContext.getResources().getDimensionPixelSize(
                    R.dimen.action_button_height);
            dismissButton.setText(null);
            dismissButton.setImageDrawable(mContext.getDrawable(R.drawable.ic_clear));
        } else {
            containerParams.width = 0;
            containerParams.weight = 1f;
            buttonParams.width = ViewGroup.LayoutParams.MATCH_PARENT;
            dismissButton.setImageDrawable(null);
            dismissButton.setText(mContext.getString(R.string.dismiss_button_close));
        }
        dismissButtonContainer.setLayoutParams(containerParams);
        dismissButton.setLayoutParams(buttonParams);
    }

    /**
     * Binds the notification action buttons.
     *
     * @param clickHandlerFactory factory class used to generate {@link OnClickListener}s.
     * @param alertEntry          the notification that contains the actions.
     */
    public void bind(NotificationClickHandlerFactory clickHandlerFactory, AlertEntry alertEntry) {
        Notification notification = alertEntry.getNotification();
        Notification.Action[] actions = notification.actions;

        PreprocessingManager.getInstance(mContext).addCallStateListener(this);

        mNotificationClickHandlerFactory = clickHandlerFactory;
        mAlertEntry = alertEntry;

        setVisibility(View.VISIBLE);
        bindMagicCueSuggestions(alertEntry);

        if (CarAssistUtils.isCarCompatibleMessagingNotification(
                alertEntry.getStatusBarNotification())) {
            boolean isVisibleBackgroundUser =
                    NotificationUtils.isVisibleBackgroundUser(mContext);
            boolean canPlayMessage = (mEnablePlay && (mCarAssistUtils.hasActiveAssistant()
                    || mCarAssistUtils.isFallbackAssistantEnabled())) && !isVisibleBackgroundUser;
            boolean canReplyMessage = mEnableDirectReply && mCarAssistUtils.hasActiveAssistant()
                    && clickHandlerFactory.getReplyAction(alertEntry.getNotification()) != null
                    && !isVisibleBackgroundUser;
            if (canPlayMessage) {
                createPlayButton(clickHandlerFactory, alertEntry);
            }
            if (canReplyMessage) {
                createReplyButton(clickHandlerFactory, alertEntry);
            }
            createMuteButton(clickHandlerFactory, alertEntry, canReplyMessage);
            updateLayoutParams();
            updateVisibility();
            return;
        }

        Context packageContext = alertEntry.getStatusBarNotification()
                .getPackageContext(mContext);

        String template = alertEntry.getNotification().extras.getString(
                Notification.EXTRA_TEMPLATE);
        boolean isCallStyle = "android.app.Notification$CallStyle".equals(template);

        if (isCallStyle && actions != null && actions.length >= 2) {
            // The Notification framework hardcodes CallStyle actions to be [Decline, ..., Answer].
            // See {@link android.app.Notification.CallStyle#getActionsListWithSystemActions()}.
            // To align with AAOS UI design requiring Answer on the left and Decline next to it,
            // we reorder them to [Answer, Decline, ...custom actions...].
            int length = actions.length;
            Notification.Action declineAction = actions[0];
            Notification.Action answerAction = actions[length - 1];

            List<Notification.Action> actionsToShow = new ArrayList<>();
            List<Integer> originalIndices = new ArrayList<>();

            actionsToShow.add(answerAction);
            originalIndices.add(length - 1);

            actionsToShow.add(declineAction);
            originalIndices.add(0);

            int availableSlots = MAX_NUM_ACTIONS - 2;
            int middleActions = length - 2;
            int toAdd = Math.min(middleActions, availableSlots);
            for (int i = 1; i <= toAdd; i++) {
                actionsToShow.add(actions[i]);
                originalIndices.add(i);
            }

            int count = actionsToShow.size();
            for (int i = 0; i < count; i++) {
                Notification.Action action = actionsToShow.get(i);
                int originalIndex = originalIndices.get(i);
                CarNotificationActionButton button = mActionButtons.get(i);
                button.setVisibility(View.VISIBLE);
                button.setText(action.title.toString());

                if (action.actionIntent != null) {
                    button.setOnClickListener(
                            clickHandlerFactory.getActionClickHandler(alertEntry, originalIndex));
                }

                Icon icon = action.getIcon();
                if (icon != null) {
                    icon.loadDrawableAsync(packageContext, button::setImageDrawable,
                            getAsyncHandler());
                } else {
                    button.setImageDrawable(null);
                }
            }

            mActionButtons.get(0).setTextColor(mCallButtonTextColor);
            mActionButtons.get(0).setBackground(mCallButtonBackground);
            mActionButtons.get(1).setTextColor(mDeclineButtonTextColor);
            mActionButtons.get(1).setBackground(mDeclineButtonBackground);

            updateLayoutParams();
            updateVisibility();
            return;
        }

        // For non-CallStyle notifications (even if category is call), we cannot safely
        // assume the intent of each action. We bind them in the provided order and do not
        // apply special call colors to avoid visual conflicts.
        int length = actions == null ? 0 : Math.min(actions.length, MAX_NUM_ACTIONS);
        for (int i = 0; i < length; i++) {
            Notification.Action action = actions[i];

            CarNotificationActionButton button = mActionButtons.get(i);
            button.setVisibility(View.VISIBLE);
            button.setText(action.title.toString());

            if (action.actionIntent != null) {
                button.setOnClickListener(clickHandlerFactory.getActionClickHandler(alertEntry, i));
            }

            Icon icon = action.getIcon();
            if (icon != null) {
                icon.loadDrawableAsync(packageContext, button::setImageDrawable,
                        getAsyncHandler());
            } else {
                button.setImageDrawable(null);
            }
        }

        updateLayoutParams();
        updateVisibility();
    }

    /**
     * Intercepts proactive suggestion data from the OS ranking map and binds it to the
     * Magic Cue prompt and detail pills.
     *
     * We use AlertEntry.getPostTime() to track the notification's lifecycle timestamp.
     * If the postTime changes (is greater than mLastBoundPostTime), we know a brand new
     * message arrived, so we reset any open verification detail pills back to the primary
     * prompt pill. If the postTime is unchanged, this is an in-place ranking update, so we
     * preserve the user's active interaction state.
     */
    private void bindMagicCueSuggestions(AlertEntry alertEntry) {
        if (mMagicCueContainer == null || mPromptPill == null || mDetailPill == null) {
            return;
        }
        Ranking ranking =
                alertEntry.getRanking();
        if (ranking == null) {
            return;
        }

        List<Notification.Action> smartActions = ranking.getSmartActions();
        List<CharSequence> smartReplies = ranking.getSmartReplies();

        Notification.Action targetAction = (smartActions != null && !smartActions.isEmpty())
                ? smartActions.get(0) : null;
        CharSequence targetReply = (smartReplies != null && !smartReplies.isEmpty())
                ? smartReplies.get(0) : null;

        MagicCueData parsedData = null;
        Notification.Action boundAction = null;

        if (targetAction != null) {
            parsedData = MagicCueParser.INSTANCE.parseAction(targetAction);
            boundAction = targetAction;
        }
        if (parsedData == null && targetReply != null) {
            parsedData = MagicCueParser.INSTANCE.parseReply(targetReply);
            boundAction = null;
        }

        long alertPostTime = alertEntry.getStatusBarNotification().getPostTime();
        String currentKey = alertEntry.getKey();
        boolean isFreshMessage = !TextUtils.equals(currentKey, mLastBoundKey)
                || (alertPostTime > mLastBoundPostTime);
        mLastBoundKey = currentKey;
        mLastBoundPostTime = alertPostTime;

        if (parsedData == null) {
            mMagicCueContainer.setVisibility(View.GONE);
            mPromptPill.setVisibility(View.GONE);
            mDetailPill.setVisibility(View.GONE);
            return;
        }

        mMagicCueContainer.setVisibility(View.VISIBLE);

        if (isFreshMessage) {
            mPromptPill.setVisibility(View.VISIBLE);
            mDetailPill.setVisibility(View.GONE);
        } else if (mPromptPill.getVisibility() != View.VISIBLE
                && mDetailPill.getVisibility() != View.VISIBLE) {
            mPromptPill.setVisibility(View.VISIBLE);
        }

        if (mPromptText != null) {
            mPromptText.setText(parsedData.getPromptText());
        }

        if (parsedData instanceof MagicCueData.SmartAction) {
            bindSmartAction(alertEntry, (MagicCueData.SmartAction) parsedData, boundAction);
        } else if (parsedData instanceof MagicCueData.SmartReply) {
            bindSmartReply(alertEntry, (MagicCueData.SmartReply) parsedData);
        }
    }

    private void bindSmartAction(AlertEntry alertEntry, MagicCueData.SmartAction smartActionData,
            Notification.Action boundAction) {
        MagicCueData.SmartAction.Detail detail = smartActionData.getDetail();
        StatusBarNotification sbn = alertEntry.getStatusBarNotification();
        // Ensure target user Context is used so resources and drawables resolve correctly
        // across multi-user boundaries.
        Context userContext =
                (sbn != null && sbn.getUser() != null)
                        ? mContext.createContextAsUser(sbn.getUser(), 0) : mContext;

        bindPromptView(alertEntry, boundAction, userContext);
        bindDetailView(alertEntry, detail, boundAction, userContext);

        View.OnClickListener clickHandler =
                mNotificationClickHandlerFactory.getSmartActionClickHandler(
                        alertEntry, boundAction);

        if (clickHandler == null) {
            Log.w(TAG, "SmartAction click handler is null; hiding MagicCue container");
            mMagicCueContainer.setVisibility(View.GONE);
            return;
        }

        if (detail == null) {
            mPromptPill.setVisibility(View.VISIBLE);
            mDetailPill.setVisibility(View.GONE);
            mPromptPill.setOnClickListener(clickHandler);
            return;
        }

        mPromptPill.setOnClickListener(v -> {
            mPromptPill.setVisibility(View.GONE);
            mDetailPill.setVisibility(View.VISIBLE);
        });
        mDetailPill.setOnClickListener(clickHandler);
    }

    private void bindSmartReply(AlertEntry alertEntry, MagicCueData.SmartReply smartReplyData) {
        if (mPromptText != null) {
            mPromptText.setCompoundDrawablesRelative(
                    /* start= */ null,
                    /* top= */ null,
                    /* end= */ null,
                    /* bottom= */ null);
        }

        if (mDetailTitle != null) mDetailTitle.setText(smartReplyData.getTitle());
        if (mDetailSubtitle != null) mDetailSubtitle.setText(smartReplyData.getSubtitle());
        if (mDetailSource != null) mDetailSource.setText(smartReplyData.getAppLabel());
        if (mDetailIcon != null) {
            mDetailIcon.setImageDrawable(mFallbackReplyIcon);
            mDetailIcon.setVisibility(View.VISIBLE);
        }

        View.OnClickListener replyHandler =
                mNotificationClickHandlerFactory.getSmartReplyClickHandler(
                        alertEntry, smartReplyData.getPromptText());

        if (replyHandler == null) {
            Log.w(TAG, "SmartReply click handler is null; hiding MagicCue container");
            mMagicCueContainer.setVisibility(View.GONE);
            return;
        }

        mPromptPill.setOnClickListener(v -> {
            mPromptPill.setVisibility(View.GONE);
            mDetailPill.setVisibility(View.VISIBLE);
        });
        mDetailPill.setOnClickListener(replyHandler);
    }

    private void bindPromptView(AlertEntry alertEntry, Notification.Action boundAction,
            Context userContext) {
        if (mPromptText == null) {
            return;
        }
        if (boundAction == null || boundAction.getIcon() == null) {
            mPromptText.setCompoundDrawablesRelative(
                    /* start= */ null,
                    /* top= */ null,
                    /* end= */ null,
                    /* bottom= */ null);
            return;
        }
        boundAction.getIcon().loadDrawableAsync(userContext, drawable -> {
            if (mAlertEntry == null
                    || !TextUtils.equals(mAlertEntry.getKey(), alertEntry.getKey())) {
                return;
            }
            if (drawable != null) {
                drawable.setBounds(0, 0, mMagicCueIconSize, mMagicCueIconSize);
                mPromptText.setCompoundDrawablesRelative(
                        drawable,
                        /* top= */ null,
                        /* end= */ null,
                        /* bottom= */ null);
            } else {
                mPromptText.setCompoundDrawablesRelative(
                        /* start= */ null,
                        /* top= */ null,
                        /* end= */ null,
                        /* bottom= */ null);
            }
        }, getAsyncHandler());
    }

    private void bindDetailView(AlertEntry alertEntry, MagicCueData.SmartAction.Detail detail,
            Notification.Action boundAction, Context userContext) {
        if (detail == null) {
            return;
        }
        if (mDetailTitle != null) mDetailTitle.setText(detail.getTitle());
        if (mDetailSubtitle != null) mDetailSubtitle.setText(detail.getSubtitle());
        if (mDetailSource != null) mDetailSource.setText(null);
        if (mDetailIcon == null) {
            return;
        }
        if (boundAction == null || boundAction.getIcon() == null) {
            mDetailIcon.setVisibility(View.GONE);
            return;
        }
        boundAction.getIcon().loadDrawableAsync(userContext, drawable -> {
            if (mAlertEntry == null
                    || !TextUtils.equals(mAlertEntry.getKey(), alertEntry.getKey())) {
                return;
            }
            if (drawable != null) {
                mDetailIcon.setImageDrawable(drawable);
                mDetailIcon.setVisibility(View.VISIBLE);
            } else {
                mDetailIcon.setVisibility(View.GONE);
            }
        }, getAsyncHandler());
    }

    /**
     * Resets the notification actions empty for recycling.
     */
    public void reset() {
        resetButtons();
        PreprocessingManager.getInstance(getContext()).removeCallStateListener(this);
        mAlertEntry = null;
        mNotificationClickHandlerFactory = null;
        mLastBoundKey = null;
        mLastBoundPostTime = 0L;
    }

    private void resetButtons() {
        for (CarNotificationActionButton button : mActionButtons) {
            button.setVisibility(View.GONE);
            button.setText(null);
            button.setOnClickListener(null);
        }
        if (mMagicCueContainer != null) {
            mMagicCueContainer.setVisibility(View.GONE);
        }
        if (mPromptPill != null) {
            mPromptPill.setVisibility(View.GONE);
            mPromptPill.setOnClickListener(null);
        }
        if (mDetailPill != null) {
            mDetailPill.setVisibility(View.GONE);
            mDetailPill.setOnClickListener(null);
        }
        if (mPromptText != null) {
            mPromptText.setText(null);
            // Clear the dynamic compound drawable set during runtime binding.
            mPromptText.setCompoundDrawablesRelative(
                    /* start= */ null, /* top= */ null, /* end= */ null, /* bottom= */ null);
        }
        if (mDetailIcon != null) {
            mDetailIcon.setImageDrawable(null);
            mDetailIcon.setVisibility(View.GONE);
        }
        if (mDetailTitle != null) {
            mDetailTitle.setText(null);
        }
        if (mDetailSubtitle != null) {
            mDetailSubtitle.setText(null);
        }
        if (mDetailSource != null) {
            mDetailSource.setText(null);
        }
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mActionButtons.add(findViewById(R.id.action_1));
        mActionButtons.add(findViewById(R.id.action_2));
        mActionButtons.add(findViewById(R.id.action_3));

        mMagicCueContainer = findViewById(R.id.magic_cue_buttons_container);
        mPromptPill = findViewById(R.id.magic_cue_prompt_pill);
        mDetailPill = findViewById(R.id.magic_cue_detail_pill);
        if (mPromptPill != null) {
            mPromptText = mPromptPill.findViewById(R.id.magic_cue_prompt_text);
        }
        if (mDetailPill != null) {
            mDetailIcon = mDetailPill.findViewById(R.id.magic_cue_detail_icon);
            mDetailTitle = mDetailPill.findViewById(R.id.magic_cue_detail_title);
            mDetailSubtitle = mDetailPill.findViewById(R.id.magic_cue_detail_subtitle);
            mDetailSource = mDetailPill.findViewById(R.id.magic_cue_detail_source);
        }
    }

    @VisibleForTesting
    List<CarNotificationActionButton> getActionButtons() {
        return mActionButtons;
    }

    @VisibleForTesting
    void setCategoryIsCall(boolean isCall) {
        mIsCategoryCall = isCall;
    }

    /**
     * The Play button triggers the assistant to read the message aloud, optionally prompting the
     * user to reply to the message afterwards.
     */
    private void createPlayButton(NotificationClickHandlerFactory clickHandlerFactory,
            AlertEntry alertEntry) {
        if (mIsInCall) return;

        CarNotificationActionButton button = mActionButtons.get(FIRST_MESSAGE_ACTION_BUTTON_INDEX);
        button.setText(mPlayButtonText);
        button.setImageDrawable(mPlayButtonDrawable);
        button.setVisibility(View.VISIBLE);
        button.setOnClickListener(
                clickHandlerFactory.getPlayClickHandler(alertEntry));
    }

    /**
     * The Reply button triggers the assistant to read the message aloud, optionally prompting the
     * user to reply to the message afterwards.
     */
    private void createReplyButton(NotificationClickHandlerFactory clickHandlerFactory,
            AlertEntry alertEntry) {
        if (mIsInCall) return;
        int index = SECOND_MESSAGE_ACTION_BUTTON_INDEX;

        CarNotificationActionButton button = mActionButtons.get(index);
        button.setText(mReplyButtonText);
        button.setImageDrawable(mReplyButtonDrawable);
        button.setVisibility(View.VISIBLE);
        button.setOnClickListener(
                clickHandlerFactory.getReplyClickHandler(alertEntry));
    }

    /**
     * The Mute button allows users to toggle whether or not incoming notification with the same
     * statusBarNotification key will be shown with a HUN and trigger a notification sound.
     */
    private void createMuteButton(NotificationClickHandlerFactory clickHandlerFactory,
            AlertEntry alertEntry, boolean canReply) {
        int index = THIRD_MESSAGE_ACTION_BUTTON_INDEX;
        if (!canReply) index = SECOND_MESSAGE_ACTION_BUTTON_INDEX;
        if (mIsInCall) index = FIRST_MESSAGE_ACTION_BUTTON_INDEX;

        CarNotificationActionButton button = mActionButtons.get(index);
        setMuteStatus(button, mNotificationDataManager.isMessageNotificationMuted(alertEntry));
        button.setVisibility(View.VISIBLE);
        button.setOnClickListener(
                clickHandlerFactory.getMuteClickHandler(button, alertEntry, this::setMuteStatus));
    }

    private void setMuteStatus(CarNotificationActionButton button, boolean isMuted) {
        button.setText(isMuted ? mUnmuteText : mMuteText);
        button.setTextColor(isMuted ? mUnmuteTextColor : mMuteTextColor);
        button.setImageDrawable(isMuted ? mUnmuteButtonDrawable : mMuteButtonDrawable);
        button.setBackground(isMuted ? mUnmuteButtonBackground : mActionButtonBackground);
    }

    private boolean hasActions() {
        for (CarNotificationActionButton button : mActionButtons) {
            if (button != null && button.getVisibility() == View.VISIBLE) {
                return true;
            }
        }
        return false;
    }

    /** Implementation of {@link PreprocessingManager.CallStateListener} **/
    @Override
    public void onCallStateChanged(boolean isInCall) {
        if (mIsInCall == isInCall) {
            return;
        }

        mIsInCall = isInCall;

        if (mNotificationClickHandlerFactory == null || mAlertEntry == null) {
            return;
        }

        if (DEBUG) {
            if (isInCall) {
                Log.d(TAG, "Call state activated: " + mAlertEntry);
            } else {
                Log.d(TAG, "Call state deactivated: " + mAlertEntry);
            }
        }

        int focusedButtonIndex = getFocusedButtonIndex();
        resetButtons();
        bind(mNotificationClickHandlerFactory, mAlertEntry);

        // If not in touch mode and action button had focus, then have original or preceding button
        // request focus.
        if (!isInTouchMode() && focusedButtonIndex != -1) {
            for (int i = focusedButtonIndex; i != -1; i--) {
                CarNotificationActionButton button = getActionButtons().get(i);
                if (button.getVisibility() == View.VISIBLE) {
                    button.requestFocus();
                    return;
                }
            }
        }
    }

    private int getFocusedButtonIndex() {
        for (int i = FIRST_MESSAGE_ACTION_BUTTON_INDEX; i <= THIRD_MESSAGE_ACTION_BUTTON_INDEX;
                i++) {
            boolean hasFocus = getActionButtons().get(i).hasFocus();
            if (hasFocus) {
                return i;
            }
        }
        return -1;
    }

    /** Will be overwritten by test to return a mock Handler **/
    @VisibleForTesting
    Handler getAsyncHandler() {
        return Handler.createAsync(Looper.myLooper());
    }
}
