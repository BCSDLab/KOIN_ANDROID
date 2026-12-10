package `in`.koreatech.koin.ui.timetablev2

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider

/** Install the real feature VM in this Activity's store before its onCreate uses by viewModels(). */
internal inline fun <reified A : ComponentActivity, reified VM : ViewModel> withActivityVM(
    crossinline create: () -> VM,
    forResult: Boolean = false,
    launchExtras: Bundle? = null,
    test: (ActivityScenario<A>, VM) -> Unit
) {
    val app = ApplicationProvider.getApplicationContext<Application>()
    lateinit var installed: VM
    val callback = object : EmptyActivityCallbacks() {
        override fun onActivityPreCreated(activity: Activity, savedInstanceState: Bundle?) {
            if (activity !is A) return
            val factory = object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T = modelClass.cast(create())!!
            }
            installed = ViewModelProvider.create(activity.viewModelStore, factory, CreationExtras.Empty)[VM::class]
        }
    }
    app.registerActivityLifecycleCallbacks(callback)
    try {
        val scenario = when {
            launchExtras != null -> {
                val intent = Intent(app, A::class.java).putExtras(launchExtras)
                if (forResult) ActivityScenario.launchActivityForResult<A>(intent) else ActivityScenario.launch<A>(intent)
            }
            forResult -> ActivityScenario.launchActivityForResult(A::class.java)
            else -> ActivityScenario.launch(A::class.java)
        }
        scenario.use { test(it, installed) }
    } finally {
        app.unregisterActivityLifecycleCallbacks(callback)
    }
}

internal abstract class EmptyActivityCallbacks : Application.ActivityLifecycleCallbacks {
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}

internal fun SemanticsNodeInteractionsProvider.openToolbarEditor(title: String) = toolbarAction(title, back = false)

internal fun SemanticsNodeInteractionsProvider.tapToolbarBack(title: String) = toolbarAction(title, back = true)

private fun SemanticsNodeInteractionsProvider.toolbarAction(title: String, back: Boolean) {
    val heading = onNodeWithText(title, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
    val actions = onAllNodes(hasClickAction(), useUnmergedTree = true)
    val action = actions.fetchSemanticsNodes().withIndex().single { (_, node) ->
        val bounds = node.boundsInRoot
        !bounds.isEmpty && (if (back) bounds.right <= heading.left else bounds.left >= heading.right) && bounds.center.y in heading.top..heading.bottom
    }
    actions[action.index].assertIsDisplayed().performClick()
}
