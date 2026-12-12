package com.example.ui.navigation

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.example.Sub0Application
import com.example.data.repository.GuestMigrationHelper
import com.example.data.repository.OfficialBrandCatalog
import com.example.domain.model.CatalogService
import com.example.domain.model.ThemeMode
import com.example.domain.model.UiState
import com.example.ui.auth.EmailLinkAuthHelper
import com.example.ui.auth.GoogleSignInHelper
import com.example.ui.auth.OAuthProviderHelper
import com.example.ui.auth.OAuthProviderType
import com.example.ui.components.DotGridBackground
import com.example.ui.components.PopBorderWidth
import com.example.ui.components.PopButton
import com.example.ui.components.PopCompactShadowOffset
import com.example.ui.components.PopDashedDivider
import com.example.ui.components.PopIconSquare
import com.example.ui.components.PopRibbonHeader
import com.example.ui.components.PopTag
import com.example.ui.screens.ActiveSubscriptionsScreen
import com.example.ui.screens.AddEditSubscriptionScreen
import com.example.ui.screens.AiAdvisorScreen
import com.example.ui.screens.AiAdvisorTab
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.CancelGuideScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalDocumentScreen
import com.example.ui.screens.LegalDocumentType
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.OnboardingQuickPickScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PayNowSheet
import com.example.ui.screens.QuickAddSubscriptionSheet
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SubscriptionDetailScreen
import com.example.ui.theme.PopArtTheme
import com.example.ui.theme.PopBlack
import com.example.ui.theme.PopBlue
import com.example.ui.theme.PopCyan
import com.example.ui.theme.PopLime
import com.example.ui.theme.PopOrange
import com.example.ui.theme.PopPink
import com.example.ui.theme.PopTheme
import com.example.ui.theme.PopWhite
import com.example.ui.theme.PopYellow
import com.example.ui.viewmodel.AiAdvisorViewModel
import com.example.ui.viewmodel.AiChatViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.util.FirebaseGuard
import com.example.worker.ReminderScheduler
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private data class LiveAuthSnapshot(
    val user: FirebaseUser?,
    val linkedProviderIds: List<String> = emptyList(),
    val revision: Int = 0
)

private fun FirebaseAuth.liveAuthFlow(): Flow<LiveAuthSnapshot> = callbackFlow {
    var rev = 0
    fun emitCurrent(user: FirebaseUser?) {
        val providers = user?.providerData
            ?.map { it.providerId }
            ?.filter { it != "firebase" }
            ?.distinct()
            .orEmpty()
        trySend(LiveAuthSnapshot(user = user, linkedProviderIds = providers, revision = ++rev))
    }
    val authListener = FirebaseAuth.AuthStateListener { auth ->
        emitCurrent(auth.currentUser)
    }
    val tokenListener = FirebaseAuth.IdTokenListener { auth ->
        emitCurrent(auth.currentUser)
    }
    addAuthStateListener(authListener)
    addIdTokenListener(tokenListener)
    awaitClose {
        removeAuthStateListener(authListener)
        removeIdTokenListener(tokenListener)
    }
}

private data class BottomTabItem(
    val route: Sub0Route,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun Sub0AppContent(
    pendingPayNowSubscriptionId: String?,
    onConsumePendingPayNow: () -> Unit,
    pendingEmailSignInLink: String? = null,
    onConsumePendingEmailLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as Sub0Application
    val container = app.container
    val prefsStore = container.localPrefsStore
    val scope = rememberCoroutineScope()

    val firebaseAuth = remember { FirebaseGuard.authOrNull(context) }
    val liveAuth by remember(firebaseAuth) {
        firebaseAuth?.liveAuthFlow() ?: flowOf(LiveAuthSnapshot(user = null))
    }.collectAsStateWithLifecycle(
        initialValue = LiveAuthSnapshot(
            user = firebaseAuth?.currentUser,
            linkedProviderIds = firebaseAuth?.currentUser?.providerData
                ?.map { it.providerId }
                ?.filter { it != "firebase" }
                ?.distinct()
                .orEmpty()
        )
    )
    val currentUser = liveAuth.user
    val hasCompletedOnboarding by prefsStore.hasCompletedOnboarding.collectAsStateWithLifecycle(initialValue = null)
    val hasCompletedQuickPick by prefsStore.hasCompletedQuickPick.collectAsStateWithLifecycle(initialValue = null)
    val isGuestMode by prefsStore.isGuestMode.collectAsStateWithLifecycle(initialValue = null)
    val storedThemeMode by prefsStore.appThemeMode.collectAsStateWithLifecycle(initialValue = null)

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var allowAutoSignIn by rememberSaveable { mutableStateOf(true) }
    var autoOpenGoogleAccountPicker by rememberSaveable { mutableStateOf(false) }
    val prefsLoaded = hasCompletedOnboarding != null &&
        hasCompletedQuickPick != null &&
        isGuestMode != null &&
        storedThemeMode != null

    PopArtTheme(themeMode = storedThemeMode ?: ThemeMode.DARK) {
        when {
            showSplash || !prefsLoaded -> {
                SplashScreen(onFinished = { showSplash = false })
            }
            hasCompletedOnboarding == false -> {
                OnboardingScreen(
                    onFinish = {
                        scope.launch { prefsStore.setOnboardingCompleted(true) }
                    }
                )
            }
            currentUser == null && isGuestMode == false -> {
                AuthScreen(
                    onGoogleSignInSuccess = { uid ->
                        allowAutoSignIn = true
                        autoOpenGoogleAccountPicker = false
                        scope.launch {
                            prefsStore.setPendingSignInEmail(null)
                            prefsStore.setGuestMode(false)
                            val firestoreRepo = container.createFirestoreRepository(uid)
                            val user = FirebaseGuard.currentUserOrNull(context)
                            val displayName = user?.displayName?.takeIf { it.isNotBlank() }
                                ?: user?.phoneNumber
                                ?: ""
                            GuestMigrationHelper.migrateGuestDataIfPresent(
                                guestDao = container.guestDao,
                                prefsStore = prefsStore,
                                firestoreRepo = firestoreRepo,
                                defaultDisplayName = displayName
                            )
                            firestoreRepo.ensureUserSettingsInitialized(displayName)
                        }
                    },
                    allowAutoSignIn = allowAutoSignIn,
                    autoOpenAccountPicker = autoOpenGoogleAccountPicker,
                    onAutoOpenAccountPickerConsumed = { autoOpenGoogleAccountPicker = false },
                    pendingEmailSignInLink = pendingEmailSignInLink,
                    onConsumePendingEmailLink = onConsumePendingEmailLink
                )
            }
            else -> {
                val activeUid = currentUser?.uid
                val isGuest = activeUid == null && (isGuestMode == true)
                val sessionKey = activeUid ?: "guest"

                key(sessionKey) {
                    val dashboardViewModel: DashboardViewModel = viewModel(
                        key = sessionKey,
                        factory = viewModelFactory {
                            initializer {
                                val appInstance = checkNotNull(this[APPLICATION_KEY]) as Sub0Application
                                val repo = if (activeUid != null) {
                                    appInstance.container.createFirestoreRepository(activeUid)
                                } else {
                                    appInstance.container.createGuestRepository()
                                }
                                DashboardViewModel(repo, appInstance.applicationContext)
                            }
                        }
                    )
                    val aiAdvisorViewModel: AiAdvisorViewModel = viewModel(
                        key = "ai_$sessionKey",
                        factory = viewModelFactory {
                            initializer {
                                val appInstance = checkNotNull(this[APPLICATION_KEY]) as Sub0Application
                                AiAdvisorViewModel(appInstance.container.aiAdvisorRepository)
                            }
                        }
                    )
                    val aiChatViewModel: AiChatViewModel = viewModel(
                        key = "chat_$sessionKey",
                        factory = viewModelFactory {
                            initializer {
                                val appInstance = checkNotNull(this[APPLICATION_KEY]) as Sub0Application
                                AiChatViewModel(appInstance.container.aiChatRepository)
                            }
                        }
                    )

                    val catalogServices by remember {
                        container.serviceCatalogRepository.observeServices()
                    }.collectAsStateWithLifecycle(initialValue = OfficialBrandCatalog.services)

                    val subsState by dashboardViewModel.subscriptionsState.collectAsStateWithLifecycle()
                    val existingSubsCount = (subsState as? UiState.Success)?.data?.size ?: 0

                    if (hasCompletedQuickPick == false && subsState is UiState.Success && existingSubsCount == 0) {
                        OnboardingQuickPickScreen(
                            catalogServices = catalogServices,
                            onConfirmSelection = { selectedSubs ->
                                dashboardViewModel.addSubscriptionsBatch(selectedSubs) {
                                    scope.launch { prefsStore.setQuickPickCompleted(true) }
                                }
                            },
                            onSkip = {
                                scope.launch { prefsStore.setQuickPickCompleted(true) }
                            }
                        )
                    } else {
                        var isDeletingAccount by remember { mutableStateOf(false) }
                        var isSigningOut by remember { mutableStateOf(false) }
                        var isLinkingProvider by remember { mutableStateOf(false) }
                        var authProviderRefreshTick by remember { mutableStateOf(0) }

                        LaunchedEffect(pendingEmailSignInLink, currentUser?.uid) {
                            val incomingLink = pendingEmailSignInLink ?: return@LaunchedEffect
                            val user = currentUser ?: return@LaunchedEffect
                            val pendingEmail = prefsStore.getPendingSignInEmailSnapshot()
                                ?: user.email?.takeIf { it.isNotBlank() }
                            if (pendingEmail.isNullOrBlank()) {
                                onConsumePendingEmailLink()
                                return@LaunchedEffect
                            }
                            val providerIds = user.providerData.map { it.providerId }
                            val alreadyLinked = "emailLink" in providerIds || "password" in providerIds
                            isLinkingProvider = true
                            if (!alreadyLinked) {
                                EmailLinkAuthHelper.linkWithEmailLink(
                                    context = context,
                                    user = user,
                                    rawEmail = pendingEmail,
                                    rawLink = incomingLink,
                                    onSuccess = {
                                        isLinkingProvider = false
                                        authProviderRefreshTick++
                                        scope.launch { prefsStore.setPendingSignInEmail(null) }
                                        onConsumePendingEmailLink()
                                        Toast.makeText(context, "Email linked to your vault!", Toast.LENGTH_SHORT).show()
                                    },
                                    onError = { err ->
                                        isLinkingProvider = false
                                        onConsumePendingEmailLink()
                                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                    }
                                )
                            } else {
                                EmailLinkAuthHelper.reauthenticateWithEmailLink(
                                    context = context,
                                    user = user,
                                    rawEmail = pendingEmail,
                                    rawLink = incomingLink,
                                    onSuccess = {
                                        isLinkingProvider = false
                                        scope.launch { prefsStore.setPendingSignInEmail(null) }
                                        onConsumePendingEmailLink()
                                        Toast.makeText(context, "Email session re-authenticated!", Toast.LENGTH_SHORT).show()
                                    },
                                    onError = { err ->
                                        isLinkingProvider = false
                                        onConsumePendingEmailLink()
                                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        }
                        val linkedAccountSummary = remember(currentUser, liveAuth.revision, authProviderRefreshTick) {
                            OAuthProviderHelper.describeLinkedProviders(currentUser)
                        }
                        val activeLinkedProviders = remember(currentUser, liveAuth.revision, authProviderRefreshTick) {
                            currentUser?.providerData
                                ?.map { it.providerId }
                                ?.filter { it != "firebase" }
                                ?.distinct()
                                .orEmpty()
                        }

                        Sub0MainShell(
                            dashboardViewModel = dashboardViewModel,
                            aiAdvisorViewModel = aiAdvisorViewModel,
                            aiChatViewModel = aiChatViewModel,
                            catalogServices = catalogServices,
                            isGuest = isGuest,
                            userEmail = linkedAccountSummary,
                            linkedProviderIds = activeLinkedProviders,
                            isLinkingProvider = isLinkingProvider,
                            isSigningOut = isSigningOut,
                            isDeletingAccount = isDeletingAccount,
                            pendingPayNowSubscriptionId = pendingPayNowSubscriptionId,
                            onConsumePendingPayNow = onConsumePendingPayNow,
                            onUpgradeGuestToGoogle = {
                                val credentialManager = CredentialManager.create(context)
                                GoogleSignInHelper.launchInteractiveGoogleSignIn(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = { newUid ->
                                        scope.launch {
                                            val firestoreRepo = container.createFirestoreRepository(newUid)
                                            val user = FirebaseGuard.currentUserOrNull(context)
                                            val displayName = user?.displayName?.takeIf { it.isNotBlank() }
                                                ?: user?.email
                                                ?: user?.phoneNumber
                                                ?: ""
                                            GuestMigrationHelper.migrateGuestDataIfPresent(
                                                guestDao = container.guestDao,
                                                prefsStore = prefsStore,
                                                firestoreRepo = firestoreRepo,
                                                defaultDisplayName = displayName
                                            )
                                            firestoreRepo.ensureUserSettingsInitialized(displayName)
                                            Toast.makeText(context, "Synced guest data to Google!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onAuthError = { msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                    },
                                    onAuthCancelled = {}
                                )
                            },
                            onOpenAllSignInOptions = {
                                scope.launch { prefsStore.setGuestMode(false) }
                            },
                            onLinkGoogle = {
                                val user = FirebaseGuard.currentUserOrNull(context) ?: return@Sub0MainShell
                                if (isLinkingProvider) return@Sub0MainShell
                                scope.launch {
                                    isLinkingProvider = true
                                    val credentialManager = CredentialManager.create(context)
                                    val result = GoogleSignInHelper.linkWithGoogle(context, credentialManager, user)
                                    isLinkingProvider = false
                                    if (result.isSuccess) {
                                        authProviderRefreshTick++
                                        Toast.makeText(context, "Google linked to your vault!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            result.exceptionOrNull()?.localizedMessage ?: "Could not link Google.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            onLinkOAuthProvider = { providerType ->
                                val user = FirebaseGuard.currentUserOrNull(context) ?: return@Sub0MainShell
                                if (isLinkingProvider) return@Sub0MainShell
                                scope.launch {
                                    isLinkingProvider = true
                                    val result = OAuthProviderHelper.linkOAuthProvider(context, user, providerType)
                                    isLinkingProvider = false
                                    if (result.isSuccess) {
                                        authProviderRefreshTick++
                                        Toast.makeText(context, "${providerType.displayName} linked to your vault!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            result.exceptionOrNull()?.localizedMessage ?: "Could not link ${providerType.displayName}.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            onSendEmailLink = { rawEmail, onSent, onErr ->
                                EmailLinkAuthHelper.sendSignInLink(
                                    context = context,
                                    rawEmail = rawEmail,
                                    onLinkSent = { normalized ->
                                        scope.launch { prefsStore.setPendingSignInEmail(normalized) }
                                        onSent()
                                    },
                                    onError = onErr
                                )
                            },
                            onCompleteEmailLink = { rawEmail, rawLink, isReauth, onDone, onErr ->
                                val user = FirebaseGuard.currentUserOrNull(context)
                                if (user == null) {
                                    onErr("No active user session.")
                                } else if (isReauth) {
                                    EmailLinkAuthHelper.reauthenticateWithEmailLink(
                                        context = context,
                                        user = user,
                                        rawEmail = rawEmail,
                                        rawLink = rawLink,
                                        onSuccess = {
                                            scope.launch { prefsStore.setPendingSignInEmail(null) }
                                            onDone()
                                            Toast.makeText(context, "Email session re-authenticated!", Toast.LENGTH_SHORT).show()
                                        },
                                        onError = onErr
                                    )
                                } else {
                                    EmailLinkAuthHelper.linkWithEmailLink(
                                        context = context,
                                        user = user,
                                        rawEmail = rawEmail,
                                        rawLink = rawLink,
                                        onSuccess = {
                                            authProviderRefreshTick++
                                            scope.launch { prefsStore.setPendingSignInEmail(null) }
                                            onDone()
                                            Toast.makeText(context, "Email linked to your vault!", Toast.LENGTH_SHORT).show()
                                        },
                                        onError = onErr
                                    )
                                }
                            },
                            onUnlinkProvider = { providerId ->
                                val user = FirebaseGuard.currentUserOrNull(context) ?: return@Sub0MainShell
                                if (isLinkingProvider) return@Sub0MainShell
                                scope.launch {
                                    isLinkingProvider = true
                                    val result = OAuthProviderHelper.unlinkProvider(user, providerId)
                                    isLinkingProvider = false
                                    if (result.isSuccess) {
                                        authProviderRefreshTick++
                                        Toast.makeText(context, "Sign-in method unlinked.", Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            result.exceptionOrNull()?.localizedMessage ?: "Could not unlink provider.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            onSwitchGoogleAccount = {
                                if (isSigningOut || isDeletingAccount) return@Sub0MainShell
                                isSigningOut = true
                                allowAutoSignIn = false
                                autoOpenGoogleAccountPicker = true
                                val credentialManager = CredentialManager.create(context)
                                GoogleSignInHelper.signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onComplete = {
                                        scope.launch {
                                            prefsStore.setPendingSignInEmail(null)
                                            prefsStore.setGuestMode(false)
                                            isSigningOut = false
                                        }
                                    }
                                )
                            },
                            onSignOut = {
                                if (isSigningOut || isDeletingAccount) return@Sub0MainShell
                                isSigningOut = true
                                allowAutoSignIn = false
                                autoOpenGoogleAccountPicker = false
                                val credentialManager = CredentialManager.create(context)
                                GoogleSignInHelper.signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onComplete = {
                                        scope.launch {
                                            prefsStore.setPendingSignInEmail(null)
                                            prefsStore.setGuestMode(false)
                                            isSigningOut = false
                                        }
                                    }
                                )
                            },
                            onDeleteAccount = {
                                if (isDeletingAccount) return@Sub0MainShell
                                scope.launch {
                                    isDeletingAccount = true
                                    val credentialManager = CredentialManager.create(context)
                                    val user = FirebaseGuard.currentUserOrNull(context)
                                    if (user == null) {
                                        dashboardViewModel.deleteAllDataForAccount()
                                        prefsStore.setGuestMode(false)
                                        isDeletingAccount = false
                                        return@launch
                                    }

                                    val lastSignIn = user.metadata?.lastSignInTimestamp ?: 0L
                                    val isSessionStale = lastSignIn == 0L || (System.currentTimeMillis() - lastSignIn) > 270_000L
                                    if (isSessionStale) {
                                        val providerIds = user.providerData.map { it.providerId }
                                        val oauthProviderId = OAuthProviderType.entries
                                            .firstOrNull { it.providerId in providerIds }
                                            ?.providerId
                                        val reauthResult = when {
                                            "google.com" in providerIds -> {
                                                GoogleSignInHelper.reauthenticateWithGoogle(context, credentialManager, user)
                                            }
                                            oauthProviderId != null -> {
                                                OAuthProviderHelper.reauthenticateOAuth(context, user, oauthProviderId)
                                            }
                                            else -> {
                                                Result.failure(
                                                    IllegalStateException(
                                                        "For security, please sign out and sign back in via your email link before deleting your account."
                                                    )
                                                )
                                            }
                                        }
                                        if (reauthResult.isFailure) {
                                            isDeletingAccount = false
                                            Toast.makeText(
                                                context,
                                                reauthResult.exceptionOrNull()?.localizedMessage
                                                    ?: "Please re-authenticate to confirm account deletion.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                            return@launch
                                        }
                                    }

                                    val dataResult = dashboardViewModel.deleteAllDataForAccount()
                                    if (dataResult.isFailure) {
                                        isDeletingAccount = false
                                        Toast.makeText(
                                            context,
                                            dataResult.exceptionOrNull()?.localizedMessage
                                                ?: "Could not clear cloud data. Please try again.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        return@launch
                                    }

                                    try {
                                        user.delete().await()
                                        GoogleSignInHelper.signOut(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onComplete = {
                                                scope.launch {
                                                    prefsStore.setGuestMode(false)
                                                    isDeletingAccount = false
                                                }
                                            }
                                        )
                                    } catch (e: FirebaseAuthRecentLoginRequiredException) {
                                        isDeletingAccount = false
                                        Toast.makeText(
                                            context,
                                            "Please sign out and sign back in before deleting your account.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } catch (e: Exception) {
                                        isDeletingAccount = false
                                        Toast.makeText(
                                            context,
                                            e.localizedMessage ?: "Account deletion could not finish. Please try again.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Sub0MainShell(
    dashboardViewModel: DashboardViewModel,
    aiAdvisorViewModel: AiAdvisorViewModel,
    aiChatViewModel: AiChatViewModel,
    catalogServices: List<CatalogService>,
    isGuest: Boolean,
    userEmail: String?,
    linkedProviderIds: List<String>,
    isLinkingProvider: Boolean,
    isSigningOut: Boolean,
    isDeletingAccount: Boolean,
    pendingPayNowSubscriptionId: String?,
    onConsumePendingPayNow: () -> Unit,
    onUpgradeGuestToGoogle: () -> Unit,
    onOpenAllSignInOptions: () -> Unit,
    onLinkGoogle: () -> Unit,
    onLinkOAuthProvider: (OAuthProviderType) -> Unit,
    onSendEmailLink: (email: String, onSent: () -> Unit, onError: (String) -> Unit) -> Unit,
    onCompleteEmailLink: (email: String, link: String, isReauth: Boolean, onDone: () -> Unit, onError: (String) -> Unit) -> Unit,
    onUnlinkProvider: (String) -> Unit,
    onSwitchGoogleAccount: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val subscriptionsState by dashboardViewModel.subscriptionsState.collectAsStateWithLifecycle()
    val filteredSubscriptions by dashboardViewModel.filteredSubscriptions.collectAsStateWithLifecycle()
    val paymentsState by dashboardViewModel.paymentsState.collectAsStateWithLifecycle()
    val settings by dashboardViewModel.settingsState.collectAsStateWithLifecycle()
    val searchQuery by dashboardViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by dashboardViewModel.selectedCategory.collectAsStateWithLifecycle()
    val sortOption by dashboardViewModel.sortOption.collectAsStateWithLifecycle()
    val payNowState by dashboardViewModel.payNowState.collectAsStateWithLifecycle()
    val actionMessage by dashboardViewModel.actionMessage.collectAsStateWithLifecycle()
    val advisorReportState by aiAdvisorViewModel.reportState.collectAsStateWithLifecycle()
    val chatMessages by aiChatViewModel.messages.collectAsStateWithLifecycle()
    val chatRole by aiChatViewModel.selectedRole.collectAsStateWithLifecycle()
    val chatModelTier by aiChatViewModel.selectedModelTier.collectAsStateWithLifecycle()
    val isChatGenerating by aiChatViewModel.isGenerating.collectAsStateWithLifecycle()
    val chatErrorMessage by aiChatViewModel.errorMessage.collectAsStateWithLifecycle()
    val chatDraftInput by aiChatViewModel.draftInput.collectAsStateWithLifecycle()

    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    var advisorTab by rememberSaveable { mutableStateOf(AiAdvisorTab.CHAT) }
    var showQuickAddSheet by rememberSaveable { mutableStateOf(false) }

    val app = context.applicationContext as Sub0Application
    val shellScope = rememberCoroutineScope()
    val popColors = PopTheme.colors
    LaunchedEffect(settings.userId, settings.themeMode) {
        if (settings.userId.isNotBlank()) {
            app.container.localPrefsStore.setAppThemeMode(settings.themeModeEnum)
        }
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        dashboardViewModel.clearActionMessage()
    }

    LaunchedEffect(pendingPayNowSubscriptionId, subscriptionsState) {
        val targetId = pendingPayNowSubscriptionId ?: return@LaunchedEffect
        if (subscriptionsState is UiState.Success) {
            dashboardViewModel.openPayNowById(targetId)
            onConsumePendingPayNow()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dashboardViewModel.onAppResumedFromPayment()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (payNowState.subscription != null) {
        PayNowSheet(
            state = payNowState,
            settings = settings,
            onLaunchedApp = { appName ->
                dashboardViewModel.markExternalPaymentLaunched(appName)
            },
            onSaveDefaultApp = { pkg, name ->
                dashboardViewModel.saveSettings(
                    settings.copy(preferredPayAppPackage = pkg, preferredPayAppName = name),
                    successToast = "$name saved as default UPI app"
                )
            },
            onConfirmPaid = { dashboardViewModel.confirmPaymentPaid() },
            onDismiss = { dashboardViewModel.dismissPayNowFlow() }
        )
    }

    if (showQuickAddSheet) {
        QuickAddSubscriptionSheet(
            settings = settings,
            onSave = { newSub ->
                dashboardViewModel.addSubscription(newSub) {
                    showQuickAddSheet = false
                }
            },
            onOpenFullForm = {
                showQuickAddSheet = false
                navController.navigate(Sub0Route.AddEditSubscription())
            },
            onDismiss = { showQuickAddSheet = false }
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val topLevelTabs = remember {
        listOf(
            BottomTabItem(Sub0Route.Home, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            BottomTabItem(Sub0Route.Analytics, "Analytics", Icons.Rounded.PieChart, Icons.Outlined.PieChart, "nav_analytics"),
            BottomTabItem(Sub0Route.AiAdvisor, "Advisor", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_advisor"),
            BottomTabItem(Sub0Route.Settings, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
        )
    }

    val isTopLevel = currentDestination?.let { dest ->
        topLevelTabs.any { dest.hasRoute(it.route::class) }
    } ?: true

    fun navigateTopLevel(route: Sub0Route) {
        menuExpanded = false
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (menuExpanded) {
        BackHandler { menuExpanded = false }
    }

    DotGridBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 840.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RectangleShape,
                            containerColor = popColors.ribbonBg,
                            contentColor = popColors.ribbonText,
                            modifier = Modifier.border(2.dp, popColors.ribbonBorder, RectangleShape)
                        )
                    }
                },
                topBar = {
                    if (isTopLevel) {
                        PopTopHeader(
                            isGuest = isGuest,
                            isDark = popColors.isDark,
                            menuExpanded = menuExpanded,
                            onToggleTheme = {
                                val nextMode = if (popColors.isDark) ThemeMode.LIGHT else ThemeMode.DARK
                                shellScope.launch { app.container.localPrefsStore.setAppThemeMode(nextMode) }
                                dashboardViewModel.saveSettings(
                                    settings.copy(themeMode = nextMode.name),
                                    successToast = if (nextMode == ThemeMode.DARK) {
                                        "Carbon Dark theme enabled"
                                    } else {
                                        "Light theme enabled"
                                    }
                                )
                            },
                            onBudgetClick = {
                                menuExpanded = false
                                navController.navigate(Sub0Route.Budget)
                            },
                            onToggleMenu = { menuExpanded = !menuExpanded }
                        )
                    }
                },
                bottomBar = {
                    if (isTopLevel && !useRail) {
                        PopBottomNavBar(
                            tabs = topLevelTabs,
                            currentDestination = currentDestination,
                            onTabSelected = ::navigateTopLevel
                        )
                    }
                },
                floatingActionButton = {
                    val isOnAiChat = currentDestination?.hasRoute(Sub0Route.AiAdvisor::class) == true &&
                        advisorTab == AiAdvisorTab.CHAT
                    if (isTopLevel && !menuExpanded && !isOnAiChat) {
                        Box(modifier = Modifier.padding(end = 5.dp, bottom = 5.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .offset(x = 5.dp, y = 5.dp)
                                    .background(popColors.shadow)
                            )
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .minimumInteractiveComponentSize()
                                    .background(PopLime, RectangleShape)
                                    .border(PopBorderWidth, popColors.border, RectangleShape)
                                    .testTag("fab_add_subscription")
                                    .clickable {
                                        menuExpanded = false
                                        showQuickAddSheet = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add Subscription",
                                    tint = PopBlack,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (isTopLevel && useRail) {
                            NavigationRail(containerColor = popColors.canvas) {
                                topLevelTabs.forEach { tab ->
                                    val selected = currentDestination?.hasRoute(tab.route::class) == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label.uppercase()) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = Sub0Route.Home
                            ) {
                                composable<Sub0Route.Home> {
                                    HomeScreen(
                                        subscriptionsState = subscriptionsState,
                                        filteredSubscriptions = filteredSubscriptions,
                                        settings = settings,
                                        isGuest = isGuest,
                                        searchQuery = searchQuery,
                                        selectedCategory = selectedCategory,
                                        sortOption = sortOption,
                                        onSearchChange = dashboardViewModel::setSearchQuery,
                                        onCategorySelected = dashboardViewModel::setSelectedCategory,
                                        onSortSelected = dashboardViewModel::setSortOption,
                                        onSubscriptionClick = { id ->
                                            navController.navigate(Sub0Route.SubscriptionDetail(id))
                                        },
                                        onPayNow = { sub -> dashboardViewModel.openPayNow(sub) },
                                        onAddClick = { showQuickAddSheet = true },
                                        onBudgetClick = { navController.navigate(Sub0Route.Budget) },
                                        onActiveSubscriptionsClick = { navController.navigate(Sub0Route.ActiveSubscriptions) },
                                        onUpgradeGuestClick = onUpgradeGuestToGoogle
                                    )
                                }

                                composable<Sub0Route.ActiveSubscriptions> {
                                    ActiveSubscriptionsScreen(
                                        subscriptionsState = subscriptionsState,
                                        settings = settings,
                                        onSubscriptionClick = { id ->
                                            navController.navigate(Sub0Route.SubscriptionDetail(id))
                                        },
                                        onPayNow = { sub -> dashboardViewModel.openPayNow(sub) },
                                        onAddClick = { showQuickAddSheet = true },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<Sub0Route.Analytics> {
                                    AnalyticsScreen(
                                        subscriptionsState = subscriptionsState,
                                        paymentsState = paymentsState,
                                        settings = settings,
                                        onAddClick = { showQuickAddSheet = true },
                                        onSubscriptionClick = { id ->
                                            navController.navigate(Sub0Route.SubscriptionDetail(id))
                                        }
                                    )
                                }

                                composable<Sub0Route.AiAdvisor> {
                                    val subs = (subscriptionsState as? UiState.Success)?.data.orEmpty()
                                    AiAdvisorScreen(
                                        activeTab = advisorTab,
                                        onTabSelected = { advisorTab = it },
                                        subscriptionsState = subscriptionsState,
                                        reportState = advisorReportState,
                                        settings = settings,
                                        onAnalyze = { activeSubs ->
                                            aiAdvisorViewModel.analyze(activeSubs, settings, chatModelTier.modelId)
                                        },
                                        onAddClick = { navController.navigate(Sub0Route.AddEditSubscription()) },
                                        chatMessages = chatMessages,
                                        chatRole = chatRole,
                                        chatModelTier = chatModelTier,
                                        isChatGenerating = isChatGenerating,
                                        chatErrorMessage = chatErrorMessage,
                                        chatDraftInput = chatDraftInput,
                                        onChatDraftChange = aiChatViewModel::updateDraftInput,
                                        onChatSelectRole = aiChatViewModel::selectRole,
                                        onChatSelectModelTier = aiChatViewModel::selectModelTier,
                                        onChatSend = { prompt ->
                                            aiChatViewModel.sendMessage(prompt, subs, settings)
                                        },
                                        onChatRetry = {
                                            aiChatViewModel.retryLastMessage(subs, settings)
                                        },
                                        onChatClear = aiChatViewModel::clearConversation,
                                        onChatDismissError = aiChatViewModel::dismissError,
                                        onChatCopiedToast = {
                                            Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }

                                composable<Sub0Route.Settings> {
                                    val subs = (subscriptionsState as? UiState.Success)?.data.orEmpty()
                                    val pays = (paymentsState as? UiState.Success)?.data.orEmpty()
                                    SettingsScreen(
                                        settings = settings,
                                        subscriptions = subs,
                                        payments = pays,
                                        isGuest = isGuest,
                                        userEmail = userEmail,
                                        linkedProviderIds = linkedProviderIds,
                                        isLinkingProvider = isLinkingProvider,
                                        isSigningOut = isSigningOut,
                                        isDeletingAccount = isDeletingAccount,
                                        onSaveSettings = { updated -> dashboardViewModel.saveSettings(updated) },
                                        onOpenBudget = { navController.navigate(Sub0Route.Budget) },
                                        onOpenNotifications = { navController.navigate(Sub0Route.NotificationSettings) },
                                        onOpenPrivacyPolicy = { navController.navigate(Sub0Route.LegalDocument(isPrivacyPolicy = true)) },
                                        onOpenTerms = { navController.navigate(Sub0Route.LegalDocument(isPrivacyPolicy = false)) },
                                        onUpgradeGuest = onUpgradeGuestToGoogle,
                                        onOpenAllSignInOptions = onOpenAllSignInOptions,
                                        onLinkGoogle = onLinkGoogle,
                                        onLinkOAuthProvider = onLinkOAuthProvider,
                                        onSendEmailLink = onSendEmailLink,
                                        onCompleteEmailLink = onCompleteEmailLink,
                                        onUnlinkProvider = onUnlinkProvider,
                                        onSwitchGoogleAccount = onSwitchGoogleAccount,
                                        onSignOut = onSignOut,
                                        onDeleteAccount = onDeleteAccount
                                    )
                                }

                                composable<Sub0Route.AddEditSubscription> { backStackEntry ->
                                    val route = backStackEntry.toRoute<Sub0Route.AddEditSubscription>()
                                    val subs = (subscriptionsState as? UiState.Success)?.data.orEmpty()
                                    val existing = route.subscriptionId?.let { id -> subs.firstOrNull { it.id == id } }
                                    AddEditSubscriptionScreen(
                                        existingSubscription = existing,
                                        catalogServices = catalogServices,
                                        settings = settings,
                                        onSave = { sub ->
                                            if (existing == null) {
                                                dashboardViewModel.addSubscription(sub) {
                                                    navController.popBackStack()
                                                }
                                            } else {
                                                dashboardViewModel.updateSubscription(sub) {
                                                    navController.popBackStack()
                                                }
                                            }
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<Sub0Route.SubscriptionDetail> { backStackEntry ->
                                    val route = backStackEntry.toRoute<Sub0Route.SubscriptionDetail>()
                                    val subs = (subscriptionsState as? UiState.Success)?.data.orEmpty()
                                    val pays = (paymentsState as? UiState.Success)?.data.orEmpty()
                                    val sub = subs.firstOrNull { it.id == route.subscriptionId }
                                    SubscriptionDetailScreen(
                                        subscription = sub,
                                        payments = pays,
                                        onBack = { navController.popBackStack() },
                                        onEdit = {
                                            if (sub != null) {
                                                navController.navigate(Sub0Route.AddEditSubscription(sub.id))
                                            }
                                        },
                                        onDelete = {
                                            if (sub != null) {
                                                dashboardViewModel.deleteSubscription(sub.id, sub.name) {
                                                    navController.popBackStack()
                                                }
                                            }
                                        },
                                        onPayNow = {
                                            if (sub != null) dashboardViewModel.openPayNow(sub)
                                        },
                                        onCancelGuide = {
                                            if (sub != null) navController.navigate(Sub0Route.CancelGuide(sub.id))
                                        },
                                        onToggleUnused = { updated ->
                                            dashboardViewModel.updateSubscription(updated)
                                        },
                                        onAskAi = { targetSub ->
                                            advisorTab = AiAdvisorTab.CHAT
                                            aiChatViewModel.askAboutSubscription(targetSub, subs, settings)
                                            navigateTopLevel(Sub0Route.AiAdvisor)
                                        }
                                    )
                                }

                                composable<Sub0Route.CancelGuide> { backStackEntry ->
                                    val route = backStackEntry.toRoute<Sub0Route.CancelGuide>()
                                    val subs = (subscriptionsState as? UiState.Success)?.data.orEmpty()
                                    val sub = subs.firstOrNull { it.id == route.subscriptionId }
                                    CancelGuideScreen(
                                        subscription = sub,
                                        onBack = { navController.popBackStack() },
                                        onMarkCancelled = { target -> dashboardViewModel.markCancelled(target) }
                                    )
                                }

                                composable<Sub0Route.Budget> {
                                    val subs = (subscriptionsState as? UiState.Success)?.data.orEmpty()
                                    BudgetScreen(
                                        subscriptions = subs,
                                        settings = settings,
                                        onSaveBudget = { cap ->
                                            dashboardViewModel.saveSettings(
                                                settings.copy(monthlyBudget = cap),
                                                successToast = "Monthly budget updated"
                                            )
                                            navController.popBackStack()
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<Sub0Route.NotificationSettings> {
                                    NotificationSettingsScreen(
                                        settings = settings,
                                        onSaveSettings = { updated ->
                                            dashboardViewModel.saveSettings(
                                                updated,
                                                successToast = "Reminder preferences saved"
                                            )
                                            navController.popBackStack()
                                        },
                                        onTriggerCheckNow = {
                                            ReminderScheduler.triggerImmediateCheck(context)
                                            Toast.makeText(context, "Checking upcoming renewals...", Toast.LENGTH_SHORT).show()
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }

                                composable<Sub0Route.LegalDocument> { backStackEntry ->
                                    val route = backStackEntry.toRoute<Sub0Route.LegalDocument>()
                                    LegalDocumentScreen(
                                        initialDocumentType = if (route.isPrivacyPolicy) {
                                            LegalDocumentType.PRIVACY_POLICY
                                        } else {
                                            LegalDocumentType.TERMS_OF_SERVICE
                                        },
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                            }
                        }
                    }

                    // Full-width stacked Pop-Art Hamburger Menu Overlay
                    AnimatedVisibility(
                        visible = isTopLevel && menuExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        PopHamburgerMenuOverlay(
                            onNavigateTab = ::navigateTopLevel,
                            onNavigateAdd = {
                                menuExpanded = false
                                showQuickAddSheet = true
                            },
                            onNavigateActiveSubscriptions = {
                                menuExpanded = false
                                navController.navigate(Sub0Route.ActiveSubscriptions)
                            },
                            onNavigateBudget = {
                                menuExpanded = false
                                navController.navigate(Sub0Route.Budget)
                            },
                            onNavigateReminders = {
                                menuExpanded = false
                                navController.navigate(Sub0Route.NotificationSettings)
                            },
                            onClose = { menuExpanded = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PopTopHeader(
    isGuest: Boolean,
    isDark: Boolean,
    menuExpanded: Boolean,
    onToggleTheme: () -> Unit,
    onBudgetClick: () -> Unit,
    onToggleMenu: () -> Unit
) {
    val popColors = PopTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(popColors.canvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.padding(end = 4.dp, bottom = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .offset(x = 4.dp, y = 4.dp)
                            .background(popColors.shadow)
                    )
                    Image(
                        painter = painterResource(id = R.drawable.img_sub0_logo),
                        contentDescription = "SUB0 Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .border(PopBorderWidth, popColors.border, RectangleShape)
                    )
                }
                Text(
                    text = "SUB0",
                    style = MaterialTheme.typography.headlineLarge,
                    color = popColors.ink
                )
                PopTag(
                    text = if (isGuest) "LOCAL" else "2026",
                    containerColor = PopOrange,
                    contentColor = PopBlack
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PopIconSquare(
                    icon = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (isDark) "Switch to Light Theme" else "Switch to Dark Theme",
                    containerColor = popColors.surface,
                    iconTint = popColors.ink,
                    size = 44.dp,
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("topbar_theme_toggle_button")
                )
                PopIconSquare(
                    icon = Icons.Rounded.Savings,
                    contentDescription = "Monthly Budget",
                    containerColor = PopCyan,
                    size = 44.dp,
                    onClick = onBudgetClick,
                    modifier = Modifier.testTag("topbar_budget_button")
                )
                PopIconSquare(
                    icon = if (menuExpanded) Icons.Rounded.Close else Icons.Rounded.Menu,
                    contentDescription = if (menuExpanded) "Close Menu" else "Open Menu",
                    containerColor = PopYellow,
                    size = 44.dp,
                    onClick = onToggleMenu,
                    modifier = Modifier.testTag("topbar_hamburger_button")
                )
            }
        }
        PopDashedDivider()
    }
}

@Composable
private fun PopHamburgerMenuOverlay(
    onNavigateTab: (Sub0Route) -> Unit,
    onNavigateAdd: () -> Unit,
    onNavigateActiveSubscriptions: () -> Unit,
    onNavigateBudget: () -> Unit,
    onNavigateReminders: () -> Unit,
    onClose: () -> Unit
) {
    val popColors = PopTheme.colors
    DotGridBackground(
        modifier = Modifier
            .fillMaxSize()
            .clickable(enabled = true, onClick = {})
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PopRibbonHeader(
                title = "NAVIGATION MENU",
                trailing = {
                    PopTag(
                        text = "TAP TO JUMP",
                        containerColor = popColors.surface,
                        contentColor = popColors.ink
                    )
                }
            )
            PopButton(
                text = "Dashboard",
                leadingIcon = Icons.Rounded.Home,
                containerColor = PopYellow,
                onClick = { onNavigateTab(Sub0Route.Home) },
                testTag = "menu_home_button"
            )
            PopButton(
                text = "Active Subscriptions",
                leadingIcon = Icons.Rounded.Subscriptions,
                containerColor = PopLime,
                onClick = onNavigateActiveSubscriptions,
                testTag = "menu_active_subscriptions_button"
            )
            PopButton(
                text = "Spend Analytics",
                leadingIcon = Icons.Rounded.PieChart,
                containerColor = PopCyan,
                onClick = { onNavigateTab(Sub0Route.Analytics) },
                testTag = "menu_analytics_button"
            )
            PopButton(
                text = "Gemini AI Chatbot",
                leadingIcon = Icons.Rounded.AutoAwesome,
                containerColor = PopLime,
                onClick = { onNavigateTab(Sub0Route.AiAdvisor) },
                testTag = "menu_advisor_button"
            )
            PopButton(
                text = "Monthly Budget Cap",
                leadingIcon = Icons.Rounded.Savings,
                containerColor = PopPink,
                onClick = onNavigateBudget,
                testTag = "menu_budget_button"
            )
            PopButton(
                text = "Smart Reminders",
                leadingIcon = Icons.Rounded.NotificationsActive,
                containerColor = PopOrange,
                onClick = onNavigateReminders,
                testTag = "menu_reminders_button"
            )
            PopButton(
                text = "Settings & Vault",
                leadingIcon = Icons.Rounded.Settings,
                containerColor = PopBlue,
                contentColor = PopWhite,
                onClick = { onNavigateTab(Sub0Route.Settings) },
                testTag = "menu_settings_button"
            )
            PopDashedDivider(modifier = Modifier.padding(vertical = 4.dp))
            PopButton(
                text = "Add New Subscription",
                leadingIcon = Icons.Rounded.Add,
                containerColor = popColors.surface,
                contentColor = popColors.ink,
                onClick = onNavigateAdd,
                testTag = "menu_add_button"
            )
            Spacer(modifier = Modifier.height(4.dp))
            PopButton(
                text = "Close Menu",
                leadingIcon = Icons.Rounded.Close,
                containerColor = popColors.ribbonBg,
                contentColor = popColors.ribbonText,
                showArrow = false,
                onClick = onClose
            )
        }
    }
}

@Composable
private fun PopBottomNavBar(
    tabs: List<BottomTabItem>,
    currentDestination: androidx.navigation.NavDestination?,
    onTabSelected: (Sub0Route) -> Unit
) {
    val popColors = PopTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(popColors.surface)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(PopBorderWidth)
                .background(popColors.border)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = currentDestination?.hasRoute(tab.route::class) == true
                val bg = if (selected) PopYellow else popColors.surface
                val fg = if (selected) PopBlack else popColors.ink
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = if (selected) PopCompactShadowOffset else 0.dp, bottom = if (selected) PopCompactShadowOffset else 0.dp)
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = PopCompactShadowOffset, y = PopCompactShadowOffset)
                                .background(popColors.shadow)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .background(bg, RectangleShape)
                            .then(
                                if (selected) Modifier.border(PopBorderWidth, popColors.border, RectangleShape)
                                else Modifier
                            )
                            .testTag(tab.testTag)
                            .clickable { onTabSelected(tab.route) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = fg,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = fg,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
