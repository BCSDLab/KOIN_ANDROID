package `in`.koreatech.koin.feature.user.component

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

@Composable
internal fun VerificationRestrictionEffect(
    verificationRestrictedUntil: Long?,
    onRestrictionExpired: (Long) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnRestrictionExpired by rememberUpdatedState(onRestrictionExpired)

    LaunchedEffect(lifecycleOwner, verificationRestrictedUntil) {
        if (verificationRestrictedUntil == null) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (SystemClock.elapsedRealtime() < verificationRestrictedUntil) {
                delay(verificationRestrictedUntil - SystemClock.elapsedRealtime())
            }
            currentOnRestrictionExpired(verificationRestrictedUntil)
        }
    }
}
