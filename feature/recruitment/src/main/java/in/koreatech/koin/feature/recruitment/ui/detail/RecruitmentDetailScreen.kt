package `in`.koreatech.koin.feature.recruitment.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import `in`.koreatech.koin.core.analytics.AnalyticsConstant
import `in`.koreatech.koin.core.analytics.EventLogger
import `in`.koreatech.koin.core.designsystem.component.button.FilledButton
import `in`.koreatech.koin.core.designsystem.component.snackbar.KoinSnackbarHost
import `in`.koreatech.koin.core.designsystem.component.snackbar.KoinSnackbarHostState
import `in`.koreatech.koin.core.designsystem.component.snackbar.rememberKoinSnackbarHostState
import `in`.koreatech.koin.core.designsystem.component.topbar.KoinTopAppBar2
import `in`.koreatech.koin.core.designsystem.noRippleClickable
import `in`.koreatech.koin.core.designsystem.theme.RebrandKoinTheme
import `in`.koreatech.koin.feature.recruitment.R
import `in`.koreatech.koin.feature.recruitment.model.RecruitmentCategory
import `in`.koreatech.koin.feature.recruitment.model.RecruitmentLocation
import `in`.koreatech.koin.feature.recruitment.model.RecruitmentRoleModel
import `in`.koreatech.koin.feature.recruitment.model.RecruitmentType
import `in`.koreatech.koin.feature.recruitment.ui.component.RecruitmentConfirmDialog
import `in`.koreatech.koin.feature.recruitment.ui.detail.component.RecruitmentDeleteDialog
import `in`.koreatech.koin.feature.recruitment.ui.detail.component.RecruitmentInfoSection
import `in`.koreatech.koin.feature.recruitment.ui.detail.component.RecruitmentMoreMenu
import `in`.koreatech.koin.feature.recruitment.ui.detail.component.RecruitmentRoleSection
import `in`.koreatech.koin.feature.recruitment.ui.detail.component.RecruitmentTextSection
import `in`.koreatech.koin.feature.recruitment.ui.detail.component.RecruitmentTitleSection
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import org.orbitmvi.orbit.compose.collectAsState
import org.orbitmvi.orbit.compose.collectSideEffect

@Composable
fun RecruitmentDetailScreen(
    viewModel: RecruitmentDetailViewModel = hiltViewModel(),
    isModified: Boolean = false,
    onResetModified: () -> Unit = {},
    onTopbarBackClick: () -> Unit = {},
    onNavigateToModify: (Int) -> Unit = {},
    onNavigateToApply: (Int, List<RecruitmentRoleModel>) -> Unit = { _, _ -> },
    onNavigateToApplicantManagement: (Int) -> Unit = {},
    onNavigateToLogin: () -> Unit = {}
) {
    val state by viewModel.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(isModified) {
        if (isModified) {
            viewModel.fetchRecruitmentDetail()
            onResetModified()
        }
    }

    val snackbarHostState = rememberKoinSnackbarHostState()
    val scope = rememberCoroutineScope()
    val showSnackbar: (String) -> Unit = { message ->
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            RecruitmentDetailSideEffect.ShowLoadError ->
                showSnackbar(context.getString(R.string.recruitment_load_error))

            RecruitmentDetailSideEffect.ShowDeleteError ->
                showSnackbar(context.getString(R.string.recruitment_delete_error))

            RecruitmentDetailSideEffect.DeleteSuccess -> onTopbarBackClick()

            RecruitmentDetailSideEffect.NavigateToApply -> onNavigateToApply(state.id, state.roles)

            RecruitmentDetailSideEffect.NavigateToLogin -> onNavigateToLogin()
        }
    }

    if (state.isLoginRequiredDialogVisible) {
        RecruitmentConfirmDialog(
            title = stringResource(R.string.recruitment_login_required_dialog_title),
            message = stringResource(R.string.recruitment_login_required_dialog_message),
            confirmText = stringResource(R.string.recruitment_login_required_dialog_confirm),
            cancelText = stringResource(R.string.recruitment_login_required_dialog_cancel),
            onDismiss = viewModel::dismissLoginRequiredDialog,
            onConfirm = viewModel::confirmLoginRequiredDialog
        )
    }

    RecruitmentDetailScreenImpl(
        snackbarHostState = snackbarHostState,
        state = state,
        onTopbarBackClick = onTopbarBackClick,
        onMoreClick = { viewModel.updateMoreMenuVisible(true) },
        onMoreMenuDismiss = { viewModel.updateMoreMenuVisible(false) },
        onEditClick = {
            EventLogger.logCampusClickEvent(AnalyticsConstant.Label.TeamRecruitment.POST_EDIT, "편집하기")
            viewModel.updateMoreMenuVisible(false)
            onNavigateToModify(state.id)
        },
        onDeleteClick = {
            EventLogger.logCampusClickEvent(AnalyticsConstant.Label.TeamRecruitment.POST_DELETE, "삭제하기")
            viewModel.updateDeleteDialogVisible(true)
        },
        onDeleteConfirm = {
            EventLogger.logCampusClickEvent(AnalyticsConstant.Label.TeamRecruitment.POST_DELETE_CONFIRM, "삭제하기")
            viewModel.deleteRecruitment()
        },
        onDeleteDialogDismiss = {
            EventLogger.logCampusClickEvent(AnalyticsConstant.Label.TeamRecruitment.POST_DELETE_CANCEL, "취소하기")
            viewModel.updateDeleteDialogVisible(false)
        },
        onApplyClick = {
            EventLogger.logCampusClickEvent(AnalyticsConstant.Label.TeamRecruitment.POST_APPLY, state.title)
            viewModel.onApplyClick()
        },
        onCheckApplicantsClick = {
            EventLogger.logCampusClickEvent(AnalyticsConstant.Label.TeamRecruitment.POST_APPLICANT_CHECK, state.title)
            onNavigateToApplicantManagement(state.id)
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList")
@Composable
private fun RecruitmentDetailScreenImpl(
    snackbarHostState: KoinSnackbarHostState = rememberKoinSnackbarHostState(),
    state: RecruitmentDetailState,
    modifier: Modifier = Modifier,
    onTopbarBackClick: () -> Unit = {},
    onMoreClick: () -> Unit = {},
    onMoreMenuDismiss: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onDeleteConfirm: () -> Unit = {},
    onDeleteDialogDismiss: () -> Unit = {},
    onApplyClick: () -> Unit = {},
    onCheckApplicantsClick: () -> Unit = {}
) {
    Scaffold(
        snackbarHost = { KoinSnackbarHost(hostState = snackbarHostState) },
        modifier = modifier,
        containerColor = RebrandKoinTheme.colors.neutral50,
        topBar = {
            KoinTopAppBar2(
                title = {
                    Text(
                        text = stringResource(R.string.recruitment_top_bar_title),
                        style = RebrandKoinTheme.typography.bold16
                    )
                },
                onNavigationIconClick = onTopbarBackClick,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RebrandKoinTheme.colors.neutral50,
                    navigationIconContentColor = RebrandKoinTheme.colors.neutral800,
                    titleContentColor = RebrandKoinTheme.colors.neutral800,
                    actionIconContentColor = RebrandKoinTheme.colors.neutral800
                ),
                actions = {
                    if (state.isAuthor) {
                        Box(modifier = Modifier.padding(end = 12.dp)) {
                            Icon(
                                modifier = Modifier
                                    .size(24.dp)
                                    .noRippleClickable(onClick = onMoreClick),
                                imageVector = ImageVector.vectorResource(
                                    R.drawable.ic_recruitment_more
                                ),
                                contentDescription = stringResource(
                                    R.string.recruitment_more_content_description
                                ),
                                tint = RebrandKoinTheme.colors.neutral800
                            )
                            RecruitmentMoreMenu(
                                expanded = state.isMoreMenuVisible,
                                onDismissRequest = onMoreMenuDismiss,
                                onEditClick = onEditClick,
                                onDeleteClick = onDeleteClick
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            RecruitmentDetailBottomAction(
                isAuthor = state.isAuthor,
                isClosed = state.isClosed,
                canApply = state.canApply,
                hasApplied = state.hasApplied,
                onApplyClick = onApplyClick,
                onCheckApplicantsClick = onCheckApplicantsClick
            )
        }
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding)
                .verticalScroll(rememberScrollState())
        ) {
            RecruitmentTitleSection(
                modifier = Modifier.padding(horizontal = 36.dp),
                category = state.category,
                dDay = state.dDay,
                isClosed = state.isClosed,
                title = state.title
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                thickness = 1.dp,
                color = RebrandKoinTheme.colors.neutral300
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                RecruitmentInfoSection(
                    location = state.location,
                    activityStartDate = state.activityStartDate,
                    activityEndDate = state.activityEndDate,
                    currentParticipants = state.currentParticipants,
                    maxParticipants = state.maxParticipants,
                    createdAt = state.createdAt,
                    authorNickname = state.authorNickname?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.recruitment_anonymous_author)
                )
                if (state.recruitmentType == RecruitmentType.ROLE_BASED) {
                    RecruitmentRoleSection(roles = state.roles)
                }
                RecruitmentTextSection(
                    title = stringResource(R.string.recruitment_section_description),
                    content = state.description
                )
                RecruitmentTextSection(
                    title = stringResource(R.string.recruitment_section_qualification),
                    content = state.qualification
                )
                RecruitmentTextSection(
                    title = stringResource(R.string.recruitment_section_preference),
                    content = state.preference
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (state.isDeleteDialogVisible) {
        RecruitmentDeleteDialog(
            onConfirm = onDeleteConfirm,
            onDismiss = onDeleteDialogDismiss
        )
    }
}

@Composable
private fun RecruitmentDetailBottomAction(
    isAuthor: Boolean,
    isClosed: Boolean,
    canApply: Boolean,
    hasApplied: Boolean,
    modifier: Modifier = Modifier,
    onApplyClick: () -> Unit = {},
    onCheckApplicantsClick: () -> Unit = {}
) {
    val textRes = when {
        isAuthor -> R.string.recruitment_action_check_applicants
        isClosed -> R.string.recruitment_action_recruitment_closed
        hasApplied -> R.string.recruitment_action_already_applied
        else -> R.string.recruitment_action_apply
    }
    val colors = RebrandKoinTheme.colors
    val buttonColors = remember(colors) {
        ButtonColors(
            containerColor = colors.primary500,
            contentColor = colors.neutral0,
            disabledContainerColor = colors.neutral400,
            disabledContentColor = colors.neutral0
        )
    }
    FilledButton(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 36.dp, vertical = 16.dp)
            .height(48.dp),
        text = stringResource(textRes),
        onClick = { if (isAuthor) onCheckApplicantsClick() else onApplyClick() },
        enabled = isAuthor || (!isClosed && canApply && !hasApplied),
        textStyle = RebrandKoinTheme.typography.bold15,
        shape = RoundedCornerShape(16.dp),
        colors = buttonColors
    )
}

@Preview(showBackground = true)
@Composable
private fun RecruitmentDetailScreenPreview() {
    RebrandKoinTheme {
        RecruitmentDetailScreenImpl(
            state = RecruitmentDetailState(
                id = 1,
                category = RecruitmentCategory.CONTEST,
                title = "AI 아이디어 공모전 팀원 모집",
                location = RecruitmentLocation.MIXED,
                activityStartDate = "2026.07.26",
                activityEndDate = "2026.08.07",
                dDay = 5,
                recruitmentType = RecruitmentType.ROLE_BASED,
                currentParticipants = 1,
                maxParticipants = 3,
                roles = persistentListOf(
                    RecruitmentRoleModel(id = 1, name = "프론트엔드", maxParticipants = 1, isClosed = true),
                    RecruitmentRoleModel(id = 2, name = "백엔드", maxParticipants = 1),
                    RecruitmentRoleModel(id = 3, name = "디자인", maxParticipants = 1)
                ),
                authorNickname = "코인이",
                description = "AI 아이디어 공모전에 함께 나갈 팀원을 찾습니다.",
                qualification = "2학년 이상이면서 학기 중 주 10시간 이상 프로젝트에 참여할 수 있는 사람\n참여율이 높은 사람",
                preference = "공모전 수상 경험이 있거나 비슷한 규모의 팀 프로젝트를 끝까지 완주해 본 경험이 있는 사람",
                createdAt = "2026.08.25"
            )
        )
    }
}
