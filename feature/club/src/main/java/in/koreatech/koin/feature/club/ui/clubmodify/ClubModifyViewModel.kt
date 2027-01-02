package `in`.koreatech.koin.feature.club.ui.clubmodify

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.koreatech.koin.domain.model.upload.PreSignedUrlDomain
import `in`.koreatech.koin.domain.usecase.club.GetClubDetailsUseCase
import `in`.koreatech.koin.domain.usecase.club.ModifyClubUseCase
import `in`.koreatech.koin.domain.usecase.presignedurl.UploadImageUseCase
import `in`.koreatech.koin.feature.club.model.ClubCategories
import `in`.koreatech.koin.feature.club.model.toClubCategory
import `in`.koreatech.koin.feature.club.navigation.CLUB_ID
import `in`.koreatech.koin.feature.club.ui.clubmodify.ClubModifyState.LoadState
import javax.inject.Inject
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.annotation.OrbitExperimental
import org.orbitmvi.orbit.syntax.simple.blockingIntent
import org.orbitmvi.orbit.syntax.simple.intent
import org.orbitmvi.orbit.syntax.simple.postSideEffect
import org.orbitmvi.orbit.syntax.simple.reduce
import org.orbitmvi.orbit.syntax.simple.subIntent
import org.orbitmvi.orbit.viewmodel.container
import timber.log.Timber

@HiltViewModel
class ClubModifyViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getClubDetailsUseCase: GetClubDetailsUseCase,
    private val modifyClubUseCase: ModifyClubUseCase,
    private val uploadImageUseCase: UploadImageUseCase
) : ViewModel(),
    ContainerHost<ClubModifyState, ClubModifySideEffect> {
    override val container = container<ClubModifyState, ClubModifySideEffect>(ClubModifyState(), savedStateHandle) {
        val clubId = savedStateHandle.get<Int>(CLUB_ID)
        checkNotNull(clubId)
        reduce {
            state.copy(
                clubId = clubId
            )
        }
        loadClubDetails(clubId)
    }

    @OptIn(OrbitExperimental::class)
    private suspend fun loadClubDetails(clubId: Int) = subIntent {
        reduce {
            state.copy(loadState = state.loaded?.copy(isBusy = true) ?: LoadState.Loading)
        }
        getClubDetailsUseCase(clubId).onSuccess {
            Timber.d("Club details loaded: $it")
            reduce {
                state.copy(
                    loadState = LoadState.Loaded(it.likes),
                    clubName = it.name,
                    clubDescription = it.description,
                    clubCategory = it.category.toClubCategory(),
                    location = it.location,
                    instagramUrl = it.instagram ?: "",
                    googleFormUrl = it.googleForm ?: "",
                    openChatUrl = it.openChat ?: "",
                    phoneNumber = it.phoneNumber ?: "",
                    isLikeHidden = it.isLikeHidden,
                    clubImageUrl = it.imageUrl
                )
            }
        }.onFailure {
            reduce { state.copy(loadState = state.loaded?.copy(isBusy = false) ?: LoadState.Failed) }
        }
    }

    fun updateClubDescription(description: String) = blockingIntent {
        reduce {
            state.copy(
                clubDescription = description
            )
        }
    }

    fun updateClubCategory(category: ClubCategories) = blockingIntent {
        reduce {
            state.copy(
                clubCategory = category
            )
        }
    }

    fun updateIsClubCategoryDropdownExpanded(isExpanded: Boolean) = blockingIntent {
        reduce {
            state.copy(
                isClubCategoryDropdownExpanded = isExpanded
            )
        }
    }

    fun updateLocation(location: String) = blockingIntent {
        reduce {
            state.copy(
                location = location
            )
        }
    }

    fun updateInstagramUrl(url: String) = blockingIntent {
        reduce {
            state.copy(
                instagramUrl = url
            )
        }
    }

    fun updateGoogleFormUrl(url: String) = blockingIntent {
        reduce {
            state.copy(
                googleFormUrl = url
            )
        }
    }

    fun updateOpenChatUrl(url: String) = blockingIntent {
        reduce {
            state.copy(
                openChatUrl = url
            )
        }
    }

    fun updatePhoneNumber(phoneNumber: String) = blockingIntent {
        reduce {
            state.copy(
                phoneNumber = phoneNumber
            )
        }
    }

    fun updateShowModifyDialog(shouldShow: Boolean) = blockingIntent {
        reduce {
            state.copy(
                shouldCheckRequiredField = true
            )
        }

        if (state.clubNameRequired || state.clubCategoryRequired || state.locationRequired || state.phoneNumberRequired) return@blockingIntent

        reduce {
            state.copy(
                shouldShowModifyDialog = shouldShow
            )
        }
    }

    fun updateIsLikeHidden(isLikeHidden: Boolean) = blockingIntent {
        reduce {
            state.copy(
                isLikeHidden = isLikeHidden
            )
        }
    }

    fun uploadImage(
        fileSize: Long,
        fileType: String,
        fileName: String,
        imageUri: Uri
    ) = intent {
        reduce {
            state.copy(loadState = state.loaded?.copy(isBusy = true) ?: LoadState.Loading)
        }
        uploadImageUseCase(
            domain = PreSignedUrlDomain.CLUB,
            contentLength = fileSize,
            contentType = fileType,
            fileName = fileName,
            imageUri = imageUri.toString()
        ).onSuccess {
            reduce {
                state.copy(
                    clubImageUrl = it,
                    loadState = state.loaded?.copy(isBusy = false) ?: LoadState.Init
                )
            }
        }.onFailure {
            reduce {
                state.copy(loadState = state.loaded?.copy(isBusy = false) ?: LoadState.Init)
            }
            postSideEffect(ClubModifySideEffect.ClubImageUploadFailure)
        }
    }

    fun requestModifyClub() = intent {
        reduce {
            state.copy(
                shouldCheckRequiredField = true
            )
        }

        if (state.clubNameRequired || state.clubCategoryRequired || state.locationRequired) return@intent

        reduce {
            state.copy(
                loadState = state.loaded?.copy(isBusy = true) ?: LoadState.Loading
            )
        }

        modifyClubUseCase(
            clubId = state.clubId,
            name = state.clubName,
            imageUrl = state.clubImageUrl,
            clubCategoryId = state.clubCategory!!.id,
            location = state.location,
            description = state.clubDescription,
            instagram = state.instagramUrl,
            googleForm = state.googleFormUrl,
            openChat = state.openChatUrl,
            phoneNumber = state.phoneNumber,
            isLikeHidden = state.isLikeHidden
        ).onSuccess {
            reduce {
                state.copy(
                    loadState = state.loaded?.copy(isBusy = false) ?: LoadState.Init
                )
            }
            postSideEffect(ClubModifySideEffect.ClubModifySuccess)
        }.onFailure {
            reduce {
                state.copy(
                    loadState = state.loaded?.copy(isBusy = false) ?: LoadState.Init
                )
            }
            postSideEffect(ClubModifySideEffect.ClubModifyFailure)
        }
    }
}
