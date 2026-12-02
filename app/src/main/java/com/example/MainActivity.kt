package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.data.local.AgendaDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.AgendaRepository
import com.example.notifications.ReminderScheduler
import com.example.ui.screens.AgendaHomeScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.AgendaLegalTheme
import com.example.ui.viewmodel.AgendaViewModel
import com.example.ui.viewmodel.ThemePreferencesViewModel
import com.example.widget.AgendaWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WidgetLaunchAction(
    val openQuickAdd: Boolean = false,
    val selectEpochDay: Long? = null,
    val token: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {

    private val _widgetLaunchAction = MutableStateFlow<WidgetLaunchAction?>(null)
    private val widgetLaunchAction: StateFlow<WidgetLaunchAction?> = _widgetLaunchAction.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.ensureNotificationChannels(this)
        handleWidgetIntent(intent)

        setContent {
            val pendingWidgetAction by widgetLaunchAction.collectAsStateWithLifecycle()
            AgendaAppRoot(
                widgetLaunchAction = pendingWidgetAction,
                onWidgetActionConsumed = { _widgetLaunchAction.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent == null) return
        val openQuickAdd = intent.getBooleanExtra(AgendaWidgetProvider.EXTRA_OPEN_QUICK_ADD, false)
        val hasEpoch = intent.hasExtra(AgendaWidgetProvider.EXTRA_SELECT_EPOCH_DAY)
        val epochDay = if (hasEpoch) {
            intent.getLongExtra(AgendaWidgetProvider.EXTRA_SELECT_EPOCH_DAY, -1L).takeIf { it != -1L }
        } else {
            null
        }
        if (openQuickAdd || epochDay != null) {
            _widgetLaunchAction.value = WidgetLaunchAction(
                openQuickAdd = openQuickAdd,
                selectEpochDay = epochDay
            )
            intent.removeExtra(AgendaWidgetProvider.EXTRA_OPEN_QUICK_ADD)
            intent.removeExtra(AgendaWidgetProvider.EXTRA_SELECT_EPOCH_DAY)
        }
    }
}

@Composable
fun AgendaAppRoot(
    widgetLaunchAction: WidgetLaunchAction? = null,
    onWidgetActionConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val themeViewModel: ThemePreferencesViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                ThemePreferencesViewModel(UserPreferencesRepository(app))
            }
        }
    )
    val preferences by themeViewModel.preferences.collectAsStateWithLifecycle()

    AgendaLegalTheme(themeMode = preferences.themeMode) {
        val currentUser by Firebase.auth.authStateFlow()
            .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

        val agendaDao = androidx.compose.runtime.remember(context) {
            AgendaDatabase.getInstance(context.applicationContext).agendaDao()
        }

        LaunchedEffect(currentUser?.uid) {
            val accountId = currentUser?.uid
            if (accountId != null) {
                // Claim guest entries on the first successful Google sign-in.
                agendaDao.transferGuestEntriesToAccount(
                    guestId = "local-device",
                    accountId = accountId
                )
                val databaseId = context.getString(R.string.firestore_database_id)
                val repository = AgendaRepository(
                    db = FirebaseFirestore.getInstance(databaseId),
                    dao = agendaDao,
                    appContext = context.applicationContext
                )
                // Push claimed guest entries immediately, even if the live listener
                // received its first cloud snapshot before the Room migration finished.
                repository.syncPendingToCloud(accountId)
            }
            AgendaWidgetProvider.notifyAllWidgets(context.applicationContext)
        }

        val user = currentUser
        val effectiveUserId = user?.uid ?: "local-device"
        key(effectiveUserId) {
            val agendaViewModel: AgendaViewModel = viewModel(
                key = effectiveUserId,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val firestore = FirebaseFirestore.getInstance(databaseId)
                        val dao = AgendaDatabase.getInstance(app).agendaDao()
                        val prefsRepo = UserPreferencesRepository(app)
                        val repository = AgendaRepository(
                            db = firestore,
                            dao = dao,
                            appContext = app.applicationContext
                        )
                        AgendaViewModel(
                            repository = repository,
                            prefsRepository = prefsRepo,
                            currentUserId = effectiveUserId
                        )
                    }
                }
            )
            AgendaHomeScreen(
                currentUser = user,
                agendaViewModel = agendaViewModel,
                themeViewModel = themeViewModel,
                widgetLaunchAction = widgetLaunchAction,
                onWidgetActionConsumed = onWidgetActionConsumed
            )
        }
    }
}
