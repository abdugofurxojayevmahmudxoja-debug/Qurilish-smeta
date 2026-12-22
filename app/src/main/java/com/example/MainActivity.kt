package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppRole
import com.example.data.QurilishAiService
import com.example.data.QurilishRepository
import com.example.data.configureAppCheck
import com.example.data.signOutUser
import com.example.i18n.getStrings
import com.example.i18n.isRtlLanguage
import com.example.i18n.supportedLanguages
import com.example.ui.AppUiState
import com.example.ui.QurilishViewModel
import com.example.ui.components.BrandWordmark
import com.example.ui.components.CheckBadge
import com.example.ui.screens.AiAssistantSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.OnboardingRoleScreen
import com.example.ui.screens.PlannerScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SiteHubScreen
import com.example.ui.theme.QurilishSmetaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureAppCheck(this, intent)
        setContent {
            QurilishSmetaApp()
        }
    }
}

private fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val auth = Firebase.auth
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    trySend(auth.currentUser)
    auth.addAuthStateListener(listener)
    awaitClose { auth.removeAuthStateListener(listener) }
}

private data class NavTab(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
private fun QurilishSmetaApp() {
    val authUser by remember { authStateFlow() }.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val systemDark = isSystemInDarkTheme()

    val currentUser = authUser
    if (currentUser == null) {
        QurilishSmetaTheme(darkTheme = systemDark) {
            AuthScreen(onAuthSuccess = { /* authStateFlow updates reactively */ })
        }
        return
    }

    val context = LocalContext.current
    key(currentUser.uid) {
        val viewModel: QurilishViewModel = viewModel(
            key = currentUser.uid,
            factory = viewModelFactory {
                initializer {
                    QurilishViewModel(
                        repository = QurilishRepository(context.applicationContext),
                        aiService = QurilishAiService(),
                        firebaseUser = currentUser
                    )
                }
            }
        )
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val effectiveDark = state.darkThemeOverride ?: systemDark
        val layoutDirection = if (isRtlLanguage(state.languageCode)) LayoutDirection.Rtl else LayoutDirection.Ltr

        QurilishSmetaTheme(darkTheme = effectiveDark) {
            CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                if (state.rolesLoaded && state.needsRoleOnboarding && !state.isRealAdmin) {
                    OnboardingRoleScreen(onRoleSelected = { role -> viewModel.selectInitialRole(role) })
                } else {
                    AuthenticatedShell(
                        state = state,
                        isDark = effectiveDark,
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(
    state: AppUiState,
    isDark: Boolean,
    viewModel: QurilishViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = remember(state.languageCode) { getStrings(state.languageCode) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var roleMenuOpen by remember { mutableStateOf(false) }
    var languageDialogOpen by remember { mutableStateOf(false) }
    var assistantOpen by remember { mutableStateOf(false) }
    var upgradeDialogOpen by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    val navTabs = remember(strings) {
        listOf(
            NavTab(0, strings.tabCalc, Icons.Filled.Calculate, Icons.Outlined.Calculate, "nav_calc"),
            NavTab(1, strings.tabMarket, Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_market"),
            NavTab(2, strings.tabPlanner, Icons.Filled.GridView, Icons.Outlined.GridView, "nav_planner"),
            NavTab(3, strings.tabHub, Icons.Filled.Construction, Icons.Outlined.Construction, "nav_hub"),
            NavTab(4, strings.tabProfile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
        )
    }

    val availableRoles = remember(state.myRoles, state.isRealAdmin) {
        val held = state.myRoles.map { AppRole.fromKey(it.role) }.distinct().toMutableList()
        if (state.isRealAdmin && AppRole.ADMIN !in held) {
            held.add(AppRole.ADMIN)
        }
        if (held.isEmpty()) listOf(state.activeRole) else held
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        BrandWordmark()
                    },
                    actions = {
                        Box {
                            AssistChip(
                                onClick = { roleMenuOpen = true },
                                label = {
                                    Text(
                                        text = state.activeRole.labelUz,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = "Switch role"
                                    )
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("role_switcher_chip")
                            )
                            DropdownMenu(
                                expanded = roleMenuOpen,
                                onDismissRequest = { roleMenuOpen = false }
                            ) {
                                availableRoles.forEach { role ->
                                    DropdownMenuItem(
                                        text = { Text(role.labelUz) },
                                        onClick = {
                                            roleMenuOpen = false
                                            viewModel.switchActiveRole(role)
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { languageDialogOpen = true },
                            modifier = Modifier.testTag("language_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = "Language (${state.languageCode.uppercase()})"
                            )
                        }

                        IconButton(
                            onClick = { viewModel.toggleDarkTheme(isDark) },
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = if (isDark) "Switch to light theme" else "Switch to dark theme"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navTabs.forEach { tab ->
                            val selected = selectedTab == tab.index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab.index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { assistantOpen = true },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.testTag("ai_assistant_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = strings.aiAssistantTitle
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        navTabs.forEach { tab ->
                            val selected = selectedTab == tab.index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab.index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        when (selectedTab) {
                            0 -> CalculatorScreen(
                                state = state,
                                strings = strings,
                                viewModel = viewModel,
                                onJumpToMarket = { selectedTab = 1 },
                                onShowUpgrade = { upgradeDialogOpen = true }
                            )
                            1 -> MarketplaceScreen(
                                state = state,
                                strings = strings,
                                viewModel = viewModel
                            )
                            2 -> PlannerScreen(
                                state = state,
                                strings = strings,
                                viewModel = viewModel,
                                onTransferToCalculator = { selectedTab = 0 }
                            )
                            3 -> SiteHubScreen(
                                state = state,
                                strings = strings,
                                viewModel = viewModel
                            )
                            4 -> ProfileSettingsScreen(
                                state = state,
                                strings = strings,
                                viewModel = viewModel,
                                onShowUpgrade = { upgradeDialogOpen = true },
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (assistantOpen) {
        AiAssistantSheet(
            state = state,
            strings = strings,
            onSend = { text -> viewModel.sendAssistantMessage(text) },
            onDismiss = { assistantOpen = false }
        )
    }

    if (languageDialogOpen) {
        AlertDialog(
            onDismissRequest = { languageDialogOpen = false },
            title = { Text("Til / Language (${supportedLanguages.size})") },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                ) {
                    items(supportedLanguages, key = { it.code }) { lang ->
                        ListItem(
                            headlineContent = { Text(lang.label) },
                            supportingContent = {
                                Text(
                                    text = buildString {
                                        append(if (lang.reviewed) "Reviewed" else "MT")
                                        if (lang.rtl) append(" • RTL")
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            trailingContent = {
                                if (lang.code == state.languageCode) {
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setLanguage(lang.code)
                                    languageDialogOpen = false
                                }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { languageDialogOpen = false }) {
                    Text("Yopish")
                }
            }
        )
    }

    if (upgradeDialogOpen) {
        AlertDialog(
            onDismissRequest = { upgradeDialogOpen = false },
            title = { Text("Qurilish Smeta Pro") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Tarif narxi:", style = MaterialTheme.typography.labelLarge)
                        CheckBadge("[CHECK]")
                    }
                    Text("• Detailed F0–F8 & W1–W8 structural modules", style = MaterialTheme.typography.bodyMedium)
                    Text("• Unlimited BOQ version snapshots & JSON export", style = MaterialTheme.typography.bodyMedium)
                    Text("• AI parameter extraction from voice/text prompts", style = MaterialTheme.typography.bodyMedium)
                    Text("• Priority RFQ routing to verified suppliers", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Billing is not enabled in this build. Subscription plans will launch as ${strings.comingSoon}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { upgradeDialogOpen = false }) {
                    Text("OK")
                }
            }
        )
    }
}
