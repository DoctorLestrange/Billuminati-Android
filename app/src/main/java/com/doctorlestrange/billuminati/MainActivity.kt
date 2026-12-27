package com.doctorlestrange.billuminati

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.doctorlestrange.billuminati.ui.components.WelcomeDialog
import com.doctorlestrange.billuminati.ui.screens.CatalogScreen
import com.doctorlestrange.billuminati.ui.screens.DashboardScreen
import com.doctorlestrange.billuminati.ui.screens.InvoiceEditorScreen
import com.doctorlestrange.billuminati.ui.screens.PdfPreviewScreen
import com.doctorlestrange.billuminati.ui.screens.SettingsScreen
import com.doctorlestrange.billuminati.ui.theme.BilluminatiTheme
import com.doctorlestrange.billuminati.ui.theme.PlusJakartaSansFontFamily
import com.doctorlestrange.billuminati.ui.theme.squareRuledBackground
import com.doctorlestrange.billuminati.ui.viewmodel.BilluminatiViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

object Routes {
    const val DASHBOARD = "dashboard"
    const val CATALOG = "catalog"
    const val SETTINGS = "settings"
    const val EDITOR = "editor"
    const val PDF_PREVIEW = "pdf_preview"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_LEVEL_DESTINATIONS = listOf(
    TopLevelDestination(
        route = Routes.DASHBOARD,
        label = "Invoices",
        selectedIcon = Icons.AutoMirrored.Filled.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong,
        testTag = "nav_invoices"
    ),
    TopLevelDestination(
        route = Routes.CATALOG,
        label = "Catalog",
        selectedIcon = Icons.Filled.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        testTag = "nav_catalog"
    ),
    TopLevelDestination(
        route = Routes.SETTINGS,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: BilluminatiViewModel = viewModel()
            BilluminatiApp(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BilluminatiApp(viewModel: BilluminatiViewModel) {
    // Only collect lightweight theme/onboarding state at the root so typing in the Editor
    // or searching in the Dashboard never recomposes the root host, TopAppBar, or background grid.
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val isLoaded by remember(viewModel) {
        viewModel.uiState.map { it.isLoaded }.distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false)

    val isDark = preferences.isDarkTheme
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.DASHBOARD
    val isTopLevel = currentRoute == Routes.DASHBOARD ||
        currentRoute == Routes.CATALOG ||
        currentRoute == Routes.SETTINGS

    var settingsTab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BilluminatiTheme(darkTheme = isDark) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // Dedicated hardware-cached background layer so scrolling, ripples, typing, and tab
            // transitions never re-rasterize the subtle 24dp drafting grid.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer()
                    .background(MaterialTheme.colorScheme.background)
                    .squareRuledBackground(isDark = isDark)
            )
            val isExpandedWidth = maxWidth >= 840.dp

            val navigateTopLevel: (String) -> Unit = remember(navController) {
                { route ->
                    navController.navigate(route) {
                        popUpTo(Routes.DASHBOARD) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpandedWidth && isTopLevel) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        TOP_LEVEL_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (dest.route == Routes.SETTINGS && currentRoute != Routes.SETTINGS) {
                                        settingsTab = 0
                                    }
                                    navigateTopLevel(dest.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outline)
                }

                // Full-screen child destinations (Editor, PDF Preview) own their own Scaffold & insets.
                // Using WindowInsets(0) when !isTopLevel eliminates double status-bar & nav-bar blank gaps.
                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = Color.Transparent,
                    contentWindowInsets = if (isTopLevel) {
                        ScaffoldDefaults.contentWindowInsets
                    } else {
                        WindowInsets(0, 0, 0, 0)
                    },
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        if (isTopLevel) {
                            val topTitle = when (currentRoute) {
                                Routes.CATALOG -> "Catalog Presets"
                                Routes.SETTINGS -> "Settings"
                                else -> "Billuminati"
                            }
                            Column {
                                TopAppBar(
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    title = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (currentRoute == Routes.DASHBOARD) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.ic_billuminati_icon),
                                                        contentDescription = "Billuminati",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier.padding(3.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = topTitle,
                                                fontFamily = PlusJakartaSansFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 20.sp,
                                                letterSpacing = (-0.4).sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    },
                                    actions = {
                                        IconButton(
                                            onClick = viewModel::toggleTheme,
                                            modifier = Modifier.testTag("theme_toggle_button")
                                        ) {
                                            Icon(
                                                imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                                contentDescription = "Toggle light or dark theme"
                                            )
                                        }
                                    }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            }
                        }
                    },
                    bottomBar = {
                        if (!isExpandedWidth && isTopLevel) {
                            Box {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 0.dp
                                ) {
                                    TOP_LEVEL_DESTINATIONS.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = {
                                                if (dest.route == Routes.SETTINGS && currentRoute != Routes.SETTINGS) {
                                                    settingsTab = 0
                                                }
                                                navigateTopLevel(dest.route)
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.testTag(dest.testTag)
                                        )
                                    }
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        if (currentRoute == Routes.DASHBOARD) {
                            ExtendedFloatingActionButton(
                                onClick = {
                                    viewModel.startNewInvoice()
                                    navController.navigate(Routes.EDITOR) { launchSingleTop = true }
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                text = { Text("New Invoice", style = MaterialTheme.typography.labelLarge) },
                                modifier = Modifier.testTag("fab_new_invoice")
                            )
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Routes.DASHBOARD,
                        enterTransition = { fadeIn(animationSpec = tween(90)) },
                        exitTransition = { fadeOut(animationSpec = tween(70)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(90)) },
                        popExitTransition = { fadeOut(animationSpec = tween(70)) },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable(Routes.DASHBOARD) {
                            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                            DashboardScreen(
                                uiState = uiState,
                                isDark = isDark,
                                isExpandedWidth = isExpandedWidth,
                                onCreateNew = {
                                    viewModel.startNewInvoice()
                                    navController.navigate(Routes.EDITOR) { launchSingleTop = true }
                                },
                                onEditInvoice = { inv ->
                                    viewModel.startEditInvoice(inv)
                                    navController.navigate(Routes.EDITOR) { launchSingleTop = true }
                                },
                                onOpenPdfPreview = { inv ->
                                    viewModel.openPdfPreview(inv)
                                    navController.navigate(Routes.PDF_PREVIEW) { launchSingleTop = true }
                                },
                                onDuplicateInvoice = viewModel::duplicateInvoice,
                                onDeleteInvoice = viewModel::deleteInvoice,
                                onStatusChange = viewModel::changeInvoiceStatus,
                                onUpdateFilters = viewModel::updateFilters
                            )
                        }

                        composable(Routes.CATALOG) {
                            val catalog by viewModel.catalogFlow.collectAsStateWithLifecycle()
                            CatalogScreen(
                                catalog = catalog,
                                onAddCatalogItem = viewModel::addCatalogItem,
                                onUpdateCatalogItem = viewModel::updateCatalogItem,
                                onDeleteCatalogItem = viewModel::deleteCatalogItem
                            )
                        }

                        composable(Routes.SETTINGS) {
                            val defaults by viewModel.defaultsFlow.collectAsStateWithLifecycle()
                            val invoiceCount by viewModel.invoiceCountFlow.collectAsStateWithLifecycle()
                            val catalogCount by remember(viewModel) {
                                viewModel.catalogFlow.map { it.size }.distinctUntilChanged()
                            }.collectAsStateWithLifecycle(initialValue = viewModel.catalogFlow.value.size)
                            SettingsScreen(
                                defaults = defaults,
                                invoiceCount = invoiceCount,
                                catalogCount = catalogCount,
                                selectedTab = settingsTab,
                                onSelectTab = { settingsTab = it },
                                onSaveDefaults = viewModel::saveBusinessDefaults,
                                onBuildBackupJson = viewModel::buildBackupJson,
                                onImportBackupJson = viewModel::importBackupJson,
                                onShowMessage = viewModel::emitSnackbar
                            )
                        }

                        composable(Routes.EDITOR) {
                            val draft by viewModel.editingInvoice.collectAsStateWithLifecycle()
                            val isCreatingNew by viewModel.isCreatingNew.collectAsStateWithLifecycle()
                            val hasUnsavedChanges by viewModel.hasUnsavedChanges.collectAsStateWithLifecycle()
                            val isSaving by viewModel.isSavingInvoice.collectAsStateWithLifecycle()
                            val catalog by viewModel.catalogFlow.collectAsStateWithLifecycle()

                            val activeDraft = draft
                            if (activeDraft != null) {
                                InvoiceEditorScreen(
                                    invoice = activeDraft,
                                    isCreatingNew = isCreatingNew,
                                    hasUnsavedChanges = hasUnsavedChanges,
                                    isSaving = isSaving,
                                    catalog = catalog,
                                    isDark = isDark,
                                    isExpandedWidth = isExpandedWidth,
                                    onBack = {
                                        viewModel.discardEditingInvoice()
                                        navController.popBackStack()
                                    },
                                    onDiscardAndBack = {
                                        viewModel.discardEditingInvoice()
                                        navController.popBackStack()
                                    },
                                    onUpdateInvoice = viewModel::updateEditingInvoice,
                                    onStatusChange = viewModel::changeEditingStatus,
                                    onTaxModeChange = viewModel::changeEditingTaxMode,
                                    onAddEmptyItem = viewModel::addEmptyLineItem,
                                    onAddCatalogItem = viewModel::addLineItemFromCatalog,
                                    onRemoveItem = viewModel::removeLineItem,
                                    onUpdateLineItem = viewModel::updateLineItem,
                                    onUpdateSellerLogo = { logo ->
                                        viewModel.updateSellerLogoEverywhere(activeDraft.id, logo)
                                    },
                                    onSave = { viewModel.saveEditingInvoice() },
                                    onSaveAndExit = {
                                        viewModel.saveEditingInvoice {
                                            viewModel.discardEditingInvoice()
                                            navController.popBackStack()
                                        }
                                    },
                                    onSaveAndPreviewPdf = {
                                        viewModel.saveEditingInvoice { saved ->
                                            viewModel.openPdfPreview(saved)
                                            navController.navigate(Routes.PDF_PREVIEW) { launchSingleTop = true }
                                        }
                                    },
                                    onShowMessage = viewModel::emitSnackbar
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }

                        composable(Routes.PDF_PREVIEW) {
                            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                            val editingInvoice by viewModel.editingInvoice.collectAsStateWithLifecycle()
                            val pdfPreviewInvoiceId by viewModel.pdfPreviewInvoiceId.collectAsStateWithLifecycle()

                            val previewInv = remember(uiState.invoices, editingInvoice, pdfPreviewInvoiceId) {
                                viewModel.getInvoiceForPreview()
                            }
                            if (previewInv != null) {
                                PdfPreviewScreen(
                                    invoice = previewInv,
                                    onBack = { navController.popBackStack() },
                                    onUpdatePdfOptions = { transform ->
                                        viewModel.updateInvoicePdfOptions(previewInv.id, transform)
                                    },
                                    onUpdateSellerLogo = { logo ->
                                        viewModel.updateSellerLogoEverywhere(previewInv.id, logo)
                                    },
                                    onShowMessage = viewModel::emitSnackbar
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }
                    }
                }
            }

            if (isLoaded && !preferences.welcomeSeen) {
                WelcomeDialog(
                    onDismiss = viewModel::dismissWelcome,
                    onSetupSellerProfile = {
                        viewModel.dismissWelcome()
                        settingsTab = 0
                        navigateTopLevel(Routes.SETTINGS)
                    }
                )
            }
        }
    }
}
