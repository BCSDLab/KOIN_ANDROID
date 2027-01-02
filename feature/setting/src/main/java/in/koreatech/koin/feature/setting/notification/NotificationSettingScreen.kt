package `in`.koreatech.koin.feature.setting.notification

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import `in`.koreatech.koin.core.analytics.DiningAnalyticsConstant
import `in`.koreatech.koin.core.analytics.EventAction
import `in`.koreatech.koin.core.analytics.EventLogger
import `in`.koreatech.koin.core.designsystem.component.topbar.KoinTopAppBar2
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.core.permission.checkNotificationPermission
import `in`.koreatech.koin.domain.model.notification.SubscribesDetailType
import `in`.koreatech.koin.domain.model.notification.SubscribesType
import `in`.koreatech.koin.feature.setting.R
import `in`.koreatech.koin.feature.setting.component.NotificationPermissionDialog
import `in`.koreatech.koin.feature.setting.component.NotificationSubToggleItem
import `in`.koreatech.koin.feature.setting.component.NotificationToggleItem
import `in`.koreatech.koin.feature.setting.component.SettingSectionTitle
import org.orbitmvi.orbit.compose.collectAsState

private const val PACKAGE_SCHEME = "package"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("LongMethod", "CyclomaticComplexMethod")
fun NotificationSettingScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotificationSettingViewModel = hiltViewModel()
) {
    val state by viewModel.collectAsState()
    val context = LocalContext.current
    var showPermissionDialog by rememberSaveable { mutableStateOf(false) }
    val isPermissionGranted = remember(state.isPermissionGranted) { state.isPermissionGranted }
    val mealLogNames = MealLogNames(
        breakfast = stringResource(R.string.setting_analytics_meal_breakfast),
        lunch = stringResource(R.string.setting_analytics_meal_lunch),
        dinner = stringResource(R.string.setting_analytics_meal_dinner)
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onPermissionChecked(context.checkNotificationPermission())
    }

    val onSubscriptionToggle: (SubscribesType, Boolean) -> Unit = remember(isPermissionGranted, viewModel) {
        { type, enabled ->
            if (isPermissionGranted) {
                logSubscriptionToggle(type, enabled)
                viewModel.onSubscriptionToggle(type, enabled)
            } else {
                showPermissionDialog = true
            }
        }
    }
    val isToggleReady = !isPermissionGranted || state.isSubscriptionsLoaded
    val isSubscribeEnabled: (SubscribesType) -> Boolean = remember(isToggleReady, state.pendingSubscribes) {
        { type -> isToggleReady && type !in state.pendingSubscribes }
    }
    val isDetailEnabled: (SubscribesDetailType) -> Boolean =
        remember(isToggleReady, state.pendingDetailSubscribes) {
            { type -> isToggleReady && type !in state.pendingDetailSubscribes }
        }
    val onDetailToggle: (SubscribesDetailType, Boolean) -> Unit =
        remember(isPermissionGranted, viewModel, mealLogNames) {
            { type, enabled ->
                if (isPermissionGranted) {
                    logMealToggle(mealLogNames, type, enabled)
                    viewModel.onDetailSubscriptionToggle(type, enabled)
                } else {
                    showPermissionDialog = true
                }
            }
        }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = RebrandKoinTheme.colors.neutral0,
        topBar = {
            KoinTopAppBar2(
                title = {
                    Text(
                        text = stringResource(R.string.setting_notification_appbar_title),
                        style = RebrandKoinTheme.typography.medium16
                    )
                },
                onNavigationIconClick = onBackClick
            )
        }
    ) { paddingValues ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = RebrandKoinTheme.colors.primary500)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            NotificationToggleItem(
                title = stringResource(R.string.setting_notification_marketing_title),
                description = stringResource(R.string.setting_notification_marketing_description),
                checked = isPermissionGranted && SubscribesType.MARKETING in state.subscribes,
                enabled = isSubscribeEnabled(SubscribesType.MARKETING),
                onCheckedChange = { onSubscriptionToggle(SubscribesType.MARKETING, it) }
            )

            SettingSectionTitle(text = stringResource(R.string.setting_notification_section_dining))
            val isSoldOutChecked = isPermissionGranted && SubscribesType.DINING_SOLD_OUT in state.subscribes
            NotificationToggleItem(
                title = stringResource(R.string.setting_notification_dining_sold_out_title),
                description = stringResource(R.string.setting_notification_dining_sold_out_description),
                checked = isSoldOutChecked,
                enabled = isSubscribeEnabled(SubscribesType.DINING_SOLD_OUT),
                onCheckedChange = { onSubscriptionToggle(SubscribesType.DINING_SOLD_OUT, it) }
            )
            if (isSoldOutChecked) {
                NotificationSubToggleItem(
                    title = stringResource(R.string.setting_notification_breakfast),
                    checked = SubscribesDetailType.BREAKFAST in state.detailSubscribes,
                    enabled = isDetailEnabled(SubscribesDetailType.BREAKFAST),
                    onCheckedChange = { onDetailToggle(SubscribesDetailType.BREAKFAST, it) }
                )
                NotificationSubToggleItem(
                    title = stringResource(R.string.setting_notification_lunch),
                    checked = SubscribesDetailType.LUNCH in state.detailSubscribes,
                    enabled = isDetailEnabled(SubscribesDetailType.LUNCH),
                    onCheckedChange = { onDetailToggle(SubscribesDetailType.LUNCH, it) }
                )
                NotificationSubToggleItem(
                    title = stringResource(R.string.setting_notification_dinner),
                    checked = SubscribesDetailType.DINNER in state.detailSubscribes,
                    enabled = isDetailEnabled(SubscribesDetailType.DINNER),
                    onCheckedChange = { onDetailToggle(SubscribesDetailType.DINNER, it) }
                )
            }
            NotificationToggleItem(
                title = stringResource(R.string.setting_notification_dining_image_upload_title),
                description = stringResource(R.string.setting_notification_dining_image_upload_description),
                checked = isPermissionGranted && SubscribesType.DINING_IMAGE_UPLOAD in state.subscribes,
                enabled = isSubscribeEnabled(SubscribesType.DINING_IMAGE_UPLOAD),
                onCheckedChange = { onSubscriptionToggle(SubscribesType.DINING_IMAGE_UPLOAD, it) }
            )

            SettingSectionTitle(text = stringResource(R.string.setting_notification_section_board))
            NotificationToggleItem(
                title = stringResource(R.string.setting_notification_article_keyword_title),
                description = stringResource(R.string.setting_notification_article_keyword_description),
                checked = isPermissionGranted && SubscribesType.ARTICLE_KEYWORD in state.subscribes,
                enabled = isSubscribeEnabled(SubscribesType.ARTICLE_KEYWORD),
                onCheckedChange = { onSubscriptionToggle(SubscribesType.ARTICLE_KEYWORD, it) }
            )
            NotificationToggleItem(
                title = stringResource(R.string.setting_notification_lost_item_keyword_title),
                description = stringResource(R.string.setting_notification_lost_item_keyword_description),
                checked = isPermissionGranted && SubscribesType.LOST_ITEM_KEYWORD in state.subscribes,
                enabled = isSubscribeEnabled(SubscribesType.LOST_ITEM_KEYWORD),
                onCheckedChange = { onSubscriptionToggle(SubscribesType.LOST_ITEM_KEYWORD, it) }
            )
            NotificationToggleItem(
                title = stringResource(R.string.setting_notification_chat_title),
                description = stringResource(R.string.setting_notification_chat_description),
                checked = isPermissionGranted && SubscribesType.LOST_ITEM_CHAT in state.subscribes,
                enabled = isSubscribeEnabled(SubscribesType.LOST_ITEM_CHAT),
                onCheckedChange = { onSubscriptionToggle(SubscribesType.LOST_ITEM_CHAT, it) }
            )

            SettingSectionTitle(text = stringResource(R.string.setting_notification_section_shop))
            NotificationToggleItem(
                title = stringResource(R.string.setting_notification_shop_event_title),
                description = stringResource(R.string.setting_notification_shop_event_description),
                checked = isPermissionGranted && SubscribesType.SHOP_EVENT in state.subscribes,
                enabled = isSubscribeEnabled(SubscribesType.SHOP_EVENT),
                onCheckedChange = { onSubscriptionToggle(SubscribesType.SHOP_EVENT, it) }
            )
            NotificationToggleItem(
                title = stringResource(R.string.setting_notification_review_prompt_title),
                description = stringResource(R.string.setting_notification_review_prompt_description),
                checked = isPermissionGranted && SubscribesType.REVIEW_PROMPT in state.subscribes,
                enabled = isSubscribeEnabled(SubscribesType.REVIEW_PROMPT),
                onCheckedChange = { onSubscriptionToggle(SubscribesType.REVIEW_PROMPT, it) }
            )

            SettingSectionTitle(text = stringResource(R.string.setting_notification_section_callvan))
            NotificationToggleItem(
                title = stringResource(R.string.setting_notification_callvan_title),
                description = stringResource(R.string.setting_notification_callvan_description),
                checked = isPermissionGranted && SubscribesType.CALLVAN in state.subscribes,
                enabled = isSubscribeEnabled(SubscribesType.CALLVAN),
                onCheckedChange = { onSubscriptionToggle(SubscribesType.CALLVAN, it) }
            )
        }
    }

    if (showPermissionDialog) {
        NotificationPermissionDialog(
            onDismissRequest = { showPermissionDialog = false },
            onConfirmClick = {
                showPermissionDialog = false
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts(PACKAGE_SCHEME, context.packageName, null)
                    }
                )
            }
        )
    }
}

private data class MealLogNames(
    val breakfast: String,
    val lunch: String,
    val dinner: String
)

private fun logSubscriptionToggle(type: SubscribesType, enabled: Boolean) {
    val label = when (type) {
        SubscribesType.DINING_SOLD_OUT -> DiningAnalyticsConstant.Label.NOTIFICATION_SOLD_OUT_TOGGLE
        SubscribesType.DINING_IMAGE_UPLOAD -> DiningAnalyticsConstant.Label.NOTIFICATION_PHOTO_UPLOAD_TOGGLE
        else -> return
    }
    EventLogger.logCustomEvent(
        EventAction.DA1.value,
        DiningAnalyticsConstant.Category.TOGGLE,
        label,
        if (enabled) DiningAnalyticsConstant.Value.TOGGLE_ON else DiningAnalyticsConstant.Value.TOGGLE_OFF
    )
}

private fun logMealToggle(names: MealLogNames, type: SubscribesDetailType, enabled: Boolean) {
    val meal = when (type) {
        SubscribesDetailType.BREAKFAST -> names.breakfast
        SubscribesDetailType.LUNCH -> names.lunch
        SubscribesDetailType.DINNER -> names.dinner
        SubscribesDetailType.NOTHING -> return
    }
    val toggle = if (enabled) DiningAnalyticsConstant.Value.TOGGLE_ON else DiningAnalyticsConstant.Value.TOGGLE_OFF
    EventLogger.logCustomEvent(
        EventAction.DA1.value,
        DiningAnalyticsConstant.Category.TOGGLE,
        DiningAnalyticsConstant.Label.NOTIFICATION_SOLD_OUT_MEAL_TOGGLE,
        "${meal}_$toggle"
    )
}
