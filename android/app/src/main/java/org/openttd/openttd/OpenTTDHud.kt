package org.openttd.openttd

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

data class HudState(
    val gameMode: Int = 0, // 0 = Menu, 1 = Normal, 2 = Editor
    val isPaused: Boolean = false,
    val isFastForward: Boolean = false,
    val money: Long = 0L,
    val year: Int = 1950,
    val month: Int = 1,
    val day: Int = 1,
    val activeTool: Boolean = false,
    val hasDialogOpen: Boolean = false,
    val surveyAskPending: Boolean = false,
    val confirmPending: Boolean = false,
    val confirmCaption: String = "",
    val confirmMessage: String = "",
    val contentCount: Int = 0,
    val selectedContentCount: Int = 0,
    val contentDownloading: Boolean = false,
    val errorPending: Boolean = false,
    val errorCritical: Boolean = false,
    val errorHasLocation: Boolean = false,
    val errorSummary: String = "",
    val errorDetailed: String = "",
    val errorExtra: String = "",
    val queryPending: Boolean = false,
    val queryCaption: String = "",
    val queryMessage: String = "",
    val textInputPending: Boolean = false,
    val textInputCaption: String = "",
    val textInputInitial: String = "",
    val textInputMaxLen: Int = 64,
    val saveLoadMode: Int = 0,
    val newgrfCount: Int = 0,
    val railStationOpen: Boolean = false,
    val railSignalOpen: Boolean = false,
    val stationViewId: Int = -1,
    val townViewId: Int = -1,
    val industryViewId: Int = -1,
    val depotTile: Int = -1,
    val depotType: Int = 0,
    val vehicleViewId: Int = -1,
    val bridgeActive: Boolean = false,
    val roadStationOpen: Boolean = false,
    val depotDirMode: Int = 0,
    val depotDirSelected: Int = 0,
    val landInfoTile: Int = -1,
    val modalProgressActive: Boolean = false,
    val airportOpen: Boolean = false,
    val undoCount: Int = 0,
    val compassPickMode: Int = 0,
    val compassActive: Boolean = false,
    val compassDir: Int = 0,
    val compassSwapped: Boolean = false,
    val newsPending: Boolean = false,
    val newsHeadline: String = "",
    val previewMode: Int = 0, // 0=none, 1=stamp, 2=lineA, 3=lineB
    val previewCanRotate: Boolean = false,
    val previewValid: Boolean = true,
    val paintDragMode: Boolean = false,
    val previewTwoPoint: Boolean = false,
    val previewCost: Long = -1L,
    val previewLabel: String = "",
    val smallMapOpen: Boolean = false,
    val hudSheetRequest: Int = 0,
    val vehicleTabRequest: Int = 0,
    val orderPickVehicleId: Int = -1,
    val stationConfigPacked: Int = 0,
    val compassAPacked: Int = 0,
    val compassBPacked: Int = 0,
    val compassATile: Int = -1,
    val compassBTile: Int = -1,
    val highlightIndustryId: Int = -1,
    val highlightChainLabel: String = ""
)

object HudAction {
    const val NEW_GAME = 1
    const val LOAD_GAME = 2
    const val GAME_OPTIONS = 3
    const val ONLINE_CONTENT = 4

    const val TOGGLE_PAUSE = 10
    const val TOGGLE_FAST_FORWARD = 11
    const val SAVE_GAME = 12

    const val OPEN_RAIL = 20
    const val OPEN_ROAD = 21
    const val OPEN_TRAM = 22
    const val OPEN_DOCK = 23
    const val OPEN_AIRPORT = 24
    const val OPEN_TERRAFORM = 25

    const val OPEN_TRAINS = 30
    const val OPEN_ROAD_VEHS = 31
    const val OPEN_SHIPS = 32
    const val OPEN_AIRCRAFT = 33
    const val OPEN_STATIONS = 34
    const val OPEN_FINANCES = 35
    const val OPEN_TOWNS = 36
    const val OPEN_INDUSTRIES = 37
    const val OPEN_MAP = 38

    const val ZOOM_IN = 40
    const val ZOOM_OUT = 41
    const val CANCEL_TOOL = 42
    const val CLOSE_TOP_WINDOW = 43
}

private val GlassBg = Color(0xD80D1614)
private val GlassBgElevated = Color(0xEA121D1A)
private val GlassBorder = Color(0x42A7C4B5)
private val AccentEmerald = Color(0xFF10B981)
private val AccentSky = Color(0xFF38BDF8)
private val AccentAmber = Color(0xFFF59E0B)
private val AccentCoral = Color(0xFFEF4444)
private val AccentProvider = Color(0xFFF97316)
private val AccentReceiver = Color(0xFF06B6D4)
private val TextPrimary = Color(0xFFF8FAFC)
private val TextMuted = Color(0xFFA7B8B0)

@Composable
private fun EngineSpriteThumbnail(
    engineId: Int,
    onGetEngineSprite: (Int) -> IntArray?,
    modifier: Modifier = Modifier
) {
    if (engineId < 0) return
    val spriteBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = engineId) {
        var attempt = 0
        while (value == null && attempt < 8) {
            val raw = onGetEngineSprite(engineId)
            if (raw != null && raw.size >= 3) {
                val w = raw[0]
                val h = raw[1]
                if (w > 0 && h > 0 && raw.size >= 2 + w * h) {
                    value = Bitmap.createBitmap(raw, 2, w, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
                    break
                }
            }
            attempt++
            kotlinx.coroutines.delay(70)
        }
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0x7809100E),
        border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(3.dp), contentAlignment = Alignment.Center) {
            val bmp = spriteBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Rounded.DirectionsTransit, contentDescription = null, tint = TextMuted.copy(alpha = 0.45f), modifier = Modifier.size(16.dp))
            }
        }
    }
}

private enum class DockCategory(val label: String, val icon: ImageVector) {
    BUILD("Build", Icons.Rounded.Construction),
    FLEET("Fleet", Icons.Rounded.DirectionsTransit),
    WORLD("World", Icons.Rounded.Public)
}

private enum class BuildBarType(val categoryId: Int, val label: String, val accent: Color) {
    RAIL(0, "Rail", AccentSky),
    ROAD(1, "Road", AccentAmber),
    TRAM(2, "Tram", AccentAmber),
    DOCK(3, "Dock", AccentSky),
    AIRPORT(4, "Airport", AccentSky),
    TERRAFORM(5, "Terrain", AccentEmerald)
}

private data class BuildToolItem(
    val label: String,
    val icon: ImageVector,
    val widgetId: Int,
    val tint: Color = TextPrimary
)

@Composable
fun OpenTTDHudOverlay(
    state: HudState,
    onAction: (Int) -> Unit,
    onStartNewGame: (climate: Int, mapLog2: Int, terrain: Int, towns: Int, industries: Int) -> Unit,
    onSurveyChoice: (Boolean) -> Unit,
    onSelectBuildTool: (category: Int, widgetId: Int) -> Unit,
    onResolveConfirm: (Boolean) -> Unit,
    onGetSettings: () -> IntArray?,
    onApplySettings: (Int, Int, Int, Boolean, Boolean, Int, Boolean) -> Unit,
    isHdInstalled: () -> Boolean,
    onDownloadHd: suspend ((Float) -> Unit) -> Boolean,
    onRestartApp: () -> Unit,
    onRequestOnlineContent: () -> Unit,
    onSearchOnlineContent: (String) -> List<String>,
    onToggleContentItem: (Int) -> Unit,
    onDownloadSelectedContent: () -> Unit,
    onInstallPreset: (List<String>) -> Unit,
    onDismissError: (Boolean) -> Unit,
    onResolveQuery: (Boolean) -> Unit,
    onResolveTextInput: (Boolean, String) -> Unit,
    onCloseSaveLoad: () -> Unit,
    onGetSaveGames: () -> List<String>,
    onLoadSaveGame: (Int) -> Unit,
    onSaveGame: (String) -> Unit,
    onDeleteSaveGame: (Int) -> Unit,
    onGetFinances: () -> List<String>,
    onLoanAction: (Boolean) -> Unit,
    onGetTowns: () -> List<String>,
    onGetIndustries: () -> List<String>,
    onGetFleet: (Int) -> List<String>,
    onJumpToTile: (Int) -> Unit,
    onOpenClassicEntity: (Int, Int) -> Unit,
    onGetNewGRFs: () -> List<String>,
    onToggleNewGRF: (Int) -> Unit,
    onGetRailStationState: () -> IntArray?,
    onClickRailStationWidget: (Int) -> Unit,
    onGetSignalState: () -> IntArray?,
    onClickSignalWidget: (Int) -> Unit,
    onCloseStationView: () -> Unit,
    onGetStationInfo: (Int) -> List<String>,
    onRenameStation: (Int, String) -> Unit,
    onCloseTownView: () -> Unit,
    onGetTownInfo: (Int) -> List<String>,
    onTownAction: (Int, Int) -> Unit,
    onCloseIndustryView: () -> Unit,
    onGetIndustryInfo: (Int) -> List<String>,
    onCloseDepot: () -> Unit,
    onGetDepotVehicles: (Int, Int) -> List<String>,
    onGetBuildableEngines: (Int) -> List<String>,
    onBuyVehicle: (Int, Int) -> Unit,
    onSellVehicle: (Int) -> Unit,
    onCloseVehicleView: () -> Unit,
    onGetVehicleDetails: (Int) -> List<String>,
    onVehicleAction: (Int, Int) -> Unit,
    onGetPlayerStations: () -> List<String>,
    onAddVehicleOrder: (Int, Int) -> Unit,
    onDeleteVehicleOrder: (Int, Int) -> Unit,
    onCloseBridgePicker: () -> Unit,
    onGetAvailableBridges: () -> List<String>,
    onBuildBridge: (Int) -> Unit,
    onGetRoadStationState: () -> IntArray?,
    onClickRoadStationWidget: (Int) -> Unit,
    onClickDepotDir: (Int, Int) -> Unit,
    onCloseLandInfo: () -> Unit,
    onGetLandInfo: (Int) -> List<String>,
    onGetAirports: () -> List<String>,
    onSelectAirport: (Int, Int, Int, Int) -> Unit,
    onDismissNews: () -> Unit,
    onUndoLastAction: () -> Unit,
    onStartCompassPick: (Int) -> Unit,
    onSetCompassTile: (Int, Int) -> Unit,
    onSwapCompass: () -> Unit,
    onClearCompass: () -> Unit,
    onGetCompassInfo: () -> List<String>,
    onConfirmPreview: () -> Unit,
    onRotatePreview: () -> Unit,
    onClearPreview: () -> Unit,
    onSetPaintDragMode: (Boolean) -> Unit,
    onCloseSmallMap: () -> Unit,
    onClearHudSheetRequest: () -> Unit,
    onGetMinimapPixels: (Int, Int, Int) -> IntArray?,
    onJumpToMapFrac: (Float, Float) -> Unit,
    onStartOrderMapPick: (Int) -> Unit,
    onModifyVehicleOrder: (Int, Int, Int, Int) -> Unit,
    onGetVehicleRefitOptions: (Int) -> List<String>,
    onRefitVehicle: (Int, Int, Int) -> Unit,
    onHighlightIndustryChain: (Int) -> Unit,
    onGetIndustryChain: (Int) -> List<String>,
    onPreloadEngineSprites: (Int) -> Unit,
    onGetEngineSprite: (Int) -> IntArray?
) {
    var showWorldGenSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showOnlineContentSheet by remember { mutableStateOf(false) }
    var showNewGRFSheet by remember { mutableStateOf(false) }
    var showFinancesSheet by remember { mutableStateOf(false) }
    var showCompassSheet by remember { mutableStateOf(false) }
    var showManageMenu by remember { mutableStateOf(false) }
    var buildDrawerOpen by remember { mutableStateOf(false) }
    var activeDirectoryMode by remember { mutableStateOf<Int?>(null) } // 0=Towns, 1=Industries
    var activeFleetTab by remember { mutableStateOf<Int?>(null) } // 0..3=Veh, 4=Stations
    var activeBuildBar by remember { mutableStateOf<BuildBarType?>(null) }
    val haptic = LocalHapticFeedback.current
    var hdInstalled by remember { mutableStateOf(isHdInstalled()) }
    var hdDownloading by remember { mutableStateOf(false) }
    var hdProgress by remember { mutableFloatStateOf(0f) }
    var hdNeedsRestart by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val leftModalOpen = state.smallMapOpen || showFinancesSheet || activeDirectoryMode != null ||
        activeFleetTab != null || state.saveLoadMode > 0 || state.stationViewId >= 0 ||
        state.townViewId >= 0 || state.industryViewId >= 0 || state.depotTile >= 0 ||
        (state.vehicleViewId >= 0 && state.orderPickVehicleId < 0) || state.bridgeActive

    val handleHudAction: (Int) -> Unit = { actionId ->
        showManageMenu = false
        when (actionId) {
            HudAction.OPEN_FINANCES -> showFinancesSheet = true
            HudAction.OPEN_TOWNS -> activeDirectoryMode = 0
            HudAction.OPEN_INDUSTRIES -> activeDirectoryMode = 1
            HudAction.OPEN_TRAINS -> activeFleetTab = 0
            HudAction.OPEN_ROAD_VEHS -> activeFleetTab = 1
            HudAction.OPEN_SHIPS -> activeFleetTab = 2
            HudAction.OPEN_AIRCRAFT -> activeFleetTab = 3
            HudAction.OPEN_STATIONS -> activeFleetTab = 4
            else -> onAction(actionId)
        }
    }

    LaunchedEffect(state.hudSheetRequest) {
        when (state.hudSheetRequest) {
            1, 2, 3, 4 -> activeFleetTab = state.hudSheetRequest - 1
            5 -> activeFleetTab = 4
            6 -> showFinancesSheet = true
            7 -> activeDirectoryMode = 0
            8 -> activeDirectoryMode = 1
        }
        if (state.hudSheetRequest != 0) onClearHudSheetRequest()
    }

    LaunchedEffect(state.gameMode) {
        if (state.gameMode != 0) {
            showWorldGenSheet = false
            showNewGRFSheet = false
        }
        if (state.gameMode == 0) {
            activeBuildBar = null
            buildDrawerOpen = false
            showFinancesSheet = false
            showManageMenu = false
            activeDirectoryMode = null
            activeFleetTab = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        if (state.gameMode == 0) {
            AnimatedVisibility(
                visible = !state.hasDialogOpen && !showWorldGenSheet && !showSettingsSheet && !showOnlineContentSheet && !showNewGRFSheet && state.saveLoadMode == 0,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                ModernMainMenu(
                    onNewGame = { showWorldGenSheet = true },
                    onOpenSettings = { showSettingsSheet = true },
                    onOpenOnlineContent = {
                        onRequestOnlineContent()
                        showOnlineContentSheet = true
                    },
                    onOpenNewGRFs = { showNewGRFSheet = true },
                    newgrfCount = state.newgrfCount,
                    hdInstalled = hdInstalled,
                    hdDownloading = hdDownloading,
                    hdProgress = hdProgress,
                    hdNeedsRestart = hdNeedsRestart,
                    onUpgradeHd = {
                        if (!hdDownloading) {
                            hdDownloading = true
                            hdProgress = 0f
                            scope.launch {
                                val ok = onDownloadHd { p -> hdProgress = p }
                                hdDownloading = false
                                if (ok) {
                                    hdInstalled = true
                                    hdNeedsRestart = true
                                }
                            }
                        }
                    },
                    onRestartApp = onRestartApp,
                    onAction = onAction
                )
            }

            AnimatedVisibility(
                visible = showWorldGenSheet && !state.hasDialogOpen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                ModernWorldGenSheet(
                    onGenerate = { climate, mapLog2, terrain, towns, industries ->
                        showWorldGenSheet = false
                        onStartNewGame(climate, mapLog2, terrain, towns, industries)
                    },
                    onAdvanced = {
                        showWorldGenSheet = false
                        onAction(HudAction.NEW_GAME)
                    },
                    onDismiss = { showWorldGenSheet = false }
                )
            }

            AnimatedVisibility(
                visible = showOnlineContentSheet && !state.hasDialogOpen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                ModernOnlineContentSheet(
                    state = state,
                    onSearch = onSearchOnlineContent,
                    onToggleItem = onToggleContentItem,
                    onDownloadSelected = onDownloadSelectedContent,
                    onInstallPreset = onInstallPreset,
                    onClassicBrowse = {
                        showOnlineContentSheet = false
                        onAction(HudAction.ONLINE_CONTENT)
                    },
                    onDismiss = { showOnlineContentSheet = false }
                )
            }
            AnimatedVisibility(
                visible = showNewGRFSheet && !state.hasDialogOpen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                ModernNewGRFSheet(
                    onGetNewGRFs = onGetNewGRFs,
                    onToggleNewGRF = onToggleNewGRF,
                    onDismiss = { showNewGRFSheet = false }
                )
            }
        } else {
            // Top-Left Corner Micro-Pill (Cash, Date, Speed) — yield cleanly when left drawers/minimap open
            AnimatedVisibility(
                visible = !leftModalOpen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                LandscapeTopLeftPill(
                    state = state,
                    onAction = handleHudAction
                )
            }

            // Top-Center Stack: Live Direction Finder & Active Industry Supply Chain Banner (zero overlap!)
            val showCompassBanner = (state.compassPickMode > 0 || state.compassATile >= 0 || state.compassBTile >= 0) &&
                !leftModalOpen && !state.hasDialogOpen && !state.errorPending && !state.confirmPending
            val showChainBanner = state.highlightIndustryId >= 0 &&
                !leftModalOpen && !state.hasDialogOpen && !state.errorPending && !state.confirmPending
            if (showCompassBanner || showChainBanner) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (showCompassBanner) {
                        LiveCompassDirectionBar(
                            state = state,
                            onJumpToA = { if (state.compassATile >= 0) onJumpToTile(state.compassATile) },
                            onJumpToB = { if (state.compassBTile >= 0) onJumpToTile(state.compassBTile) },
                            onOpenCompass = {
                                showManageMenu = false
                                showCompassSheet = true
                            },
                            onClear = onClearCompass
                        )
                    }
                    if (showChainBanner) {
                        IndustryChainBanner(
                            label = state.highlightChainLabel,
                            onOpenRadar = {
                                showManageMenu = false
                                handleHudAction(HudAction.OPEN_MAP)
                            },
                            onClear = { onHighlightIndustryChain(-1) }
                        )
                    }
                }
            }

            // Top-Right Corner Micro-Cluster (Direction Finder / Map / Manage Menu)
            AnimatedVisibility(
                visible = !state.hasDialogOpen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                LandscapeTopRightCluster(
                    state = state,
                    manageOpen = showManageMenu,
                    onToggleManage = { showManageMenu = !showManageMenu },
                    onOpenCompass = {
                        showManageMenu = false
                        showCompassSheet = true
                    },
                    onSwapCompass = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSwapCompass()
                    },
                    onClearCompass = onClearCompass,
                    onAction = handleHudAction
                )
            }

            // Right-Edge Vertical Thumb Rail (yields cleanly when Manage / Finances / Settings / Compass are open)
            AnimatedVisibility(
                visible = !state.hasDialogOpen && !showSettingsSheet && !showCompassSheet &&
                    !showFinancesSheet && !showManageMenu && state.saveLoadMode == 0,
                enter = slideInHorizontally { it } + fadeIn(),
                exit = slideOutHorizontally { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                RightEdgeThumbRail(
                    state = state,
                    buildDrawerOpen = buildDrawerOpen,
                    activeBuildBar = activeBuildBar,
                    onToggleBuildDrawer = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (activeBuildBar != null) {
                            activeBuildBar = null
                            buildDrawerOpen = false
                            onAction(HudAction.CANCEL_TOOL)
                        } else {
                            buildDrawerOpen = !buildDrawerOpen
                        }
                    },
                    onSelectBuildBar = { bar ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (activeBuildBar == bar) {
                            activeBuildBar = null
                            onAction(HudAction.CANCEL_TOOL)
                        } else {
                            activeBuildBar = bar
                            buildDrawerOpen = true
                        }
                    },
                    onSelectBuildTool = { cat, wid ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectBuildTool(cat, wid)
                    },
                    onUndo = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUndoLastAction()
                    },
                    onAction = handleHudAction
                )
            }

            // Floating Tap-to-Preview Confirm Pill (Bottom Center, yields cleanly to sheets/menus)
            AnimatedVisibility(
                visible = (state.activeTool || state.orderPickVehicleId >= 0) && !state.hasDialogOpen &&
                    !state.confirmPending && !leftModalOpen && !showManageMenu,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
            ) {
                FloatingPreviewConfirmBar(
                    state = state,
                    onConfirm = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onConfirmPreview()
                    },
                    onRotate = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRotatePreview()
                    },
                    onClear = onClearPreview,
                    onTogglePaintMode = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetPaintDragMode(!state.paintDragMode)
                    },
                    onCancelTool = {
                        onAction(HudAction.CANCEL_TOOL)
                    },
                    onCancelOrderPick = {
                        onStartOrderMapPick(-1)
                    }
                )
            }

            AnimatedVisibility(
                visible = showManageMenu && !state.hasDialogOpen,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 48.dp, end = 2.dp)
            ) {
                ModernManageMenuSheet(
                    onOpenFleet = { tab ->
                        showManageMenu = false
                        activeFleetTab = tab
                    },
                    onOpenTowns = {
                        showManageMenu = false
                        activeDirectoryMode = 0
                    },
                    onOpenIndustries = {
                        showManageMenu = false
                        activeDirectoryMode = 1
                    },
                    onOpenFinances = {
                        showManageMenu = false
                        showFinancesSheet = true
                    },
                    onSave = {
                        showManageMenu = false
                        onAction(HudAction.SAVE_GAME)
                    },
                    onLoad = {
                        showManageMenu = false
                        onAction(HudAction.LOAD_GAME)
                    },
                    onOpenSettings = {
                        showManageMenu = false
                        showSettingsSheet = true
                    },
                    onDismiss = { showManageMenu = false }
                )
            }

            AnimatedVisibility(
                visible = state.confirmPending,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 46.dp)
            ) {
                ModernConstructionConfirmBar(
                    caption = state.confirmCaption,
                    message = state.confirmMessage,
                    onCancel = { onResolveConfirm(false) },
                    onApply = { onResolveConfirm(true) }
                )
            }
        }

        AnimatedVisibility(
            visible = showFinancesSheet && !state.hasDialogOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            ModernFinancesSheet(
                onGetFinances = onGetFinances,
                onLoanAction = onLoanAction,
                onDismiss = { showFinancesSheet = false }
            )
        }

        AnimatedVisibility(
            visible = activeDirectoryMode != null && !state.hasDialogOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            ModernDirectorySheet(
                isIndustry = activeDirectoryMode == 1,
                highlightedIndustryId = state.highlightIndustryId,
                onGetTowns = onGetTowns,
                onGetIndustries = onGetIndustries,
                onHighlightIndustryChain = onHighlightIndustryChain,
                onJumpToTile = { tile ->
                    activeDirectoryMode = null
                    onJumpToTile(tile)
                },
                onDismiss = { activeDirectoryMode = null }
            )
        }

        AnimatedVisibility(
            visible = activeFleetTab != null && !state.hasDialogOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            ModernFleetSheet(
                initialTab = activeFleetTab ?: 0,
                onGetFleet = onGetFleet,
                onPreloadSprites = onPreloadEngineSprites,
                onGetEngineSprite = onGetEngineSprite,
                onJumpToTile = { tile ->
                    activeFleetTab = null
                    onJumpToTile(tile)
                },
                onOpenClassicEntity = { type, id ->
                    activeFleetTab = null
                    onOpenClassicEntity(type, id)
                },
                onDismiss = { activeFleetTab = null }
            )
        }

        AnimatedVisibility(
            visible = state.smallMapOpen && !state.hasDialogOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            ModernSmallMapSheet(
                highlightIndustryId = state.highlightIndustryId,
                highlightChainLabel = state.highlightChainLabel,
                onGetMinimapPixels = onGetMinimapPixels,
                onJumpToFrac = onJumpToMapFrac,
                onClearHighlight = { onHighlightIndustryChain(-1) },
                onDismiss = onCloseSmallMap
            )
        }

        AnimatedVisibility(
            visible = state.saveLoadMode != 0 && !state.hasDialogOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            ModernSaveLoadSheet(
                isSave = state.saveLoadMode == 2,
                onGetSaveGames = onGetSaveGames,
                onLoad = onLoadSaveGame,
                onSave = onSaveGame,
                onDelete = onDeleteSaveGame,
                onDismiss = onCloseSaveLoad
            )
        }

        AnimatedVisibility(
            visible = state.errorPending,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp)
        ) {
            ModernErrorBanner(
                summary = state.errorSummary,
                detailed = state.errorDetailed,
                extra = state.errorExtra,
                isCritical = state.errorCritical,
                hasLocation = state.errorHasLocation,
                onLocate = { onDismissError(true) },
                onDismiss = { onDismissError(false) }
            )
        }

        AnimatedVisibility(
            visible = state.queryPending,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            ModernQueryDialog(
                caption = state.queryCaption,
                message = state.queryMessage,
                onNo = { onResolveQuery(false) },
                onYes = { onResolveQuery(true) }
            )
        }

        AnimatedVisibility(
            visible = state.textInputPending,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            ModernTextInputDialog(
                caption = state.textInputCaption,
                initialText = state.textInputInitial,
                maxLen = state.textInputMaxLen,
                onCancel = { onResolveTextInput(false, "") },
                onConfirm = { text -> onResolveTextInput(true, text) }
            )
        }

        AnimatedVisibility(
            visible = state.railStationOpen && !state.hasDialogOpen && !leftModalOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 74.dp)
        ) {
            ModernStationConfigBar(
                packedState = state.stationConfigPacked,
                onGetState = onGetRailStationState,
                onClickWidget = onClickRailStationWidget,
                onClose = { onAction(HudAction.CANCEL_TOOL) }
            )
        }

        AnimatedVisibility(
            visible = state.railSignalOpen && !state.hasDialogOpen && !leftModalOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 74.dp)
        ) {
            ModernSignalConfigBar(
                onGetState = onGetSignalState,
                onClickWidget = onClickSignalWidget,
                onClose = { onAction(HudAction.CANCEL_TOOL) }
            )
        }

        AnimatedVisibility(
            visible = state.stationViewId >= 0 && !state.hasDialogOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            ModernStationViewSheet(
                stationId = state.stationViewId,
                onGetInfo = onGetStationInfo,
                onRename = onRenameStation,
                onJumpToTile = { tile ->
                    onCloseStationView()
                    onJumpToTile(tile)
                },
                onDismiss = onCloseStationView
            )
        }

        AnimatedVisibility(
            visible = state.townViewId >= 0 && !state.hasDialogOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            ModernTownViewSheet(
                townId = state.townViewId,
                onGetInfo = onGetTownInfo,
                onTownAction = onTownAction,
                onJumpToTile = { tile ->
                    onCloseTownView()
                    onJumpToTile(tile)
                },
                onDismiss = onCloseTownView
            )
        }

        AnimatedVisibility(
            visible = state.industryViewId >= 0 && !state.hasDialogOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            ModernIndustryViewSheet(
                industryId = state.industryViewId,
                highlightedIndustryId = state.highlightIndustryId,
                onGetInfo = onGetIndustryInfo,
                onGetChain = onGetIndustryChain,
                onToggleChainHighlight = {
                    val target = if (state.highlightIndustryId == state.industryViewId) -1 else state.industryViewId
                    onHighlightIndustryChain(target)
                },
                onOpenRadar = {
                    onCloseIndustryView()
                    handleHudAction(HudAction.OPEN_MAP)
                },
                onJumpToTile = { tile ->
                    onCloseIndustryView()
                    onJumpToTile(tile)
                },
                onDismiss = onCloseIndustryView
            )
        }

        AnimatedVisibility(
            visible = state.depotTile >= 0 && !state.hasDialogOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            ModernDepotSheet(
                depotTile = state.depotTile,
                depotTypeRaw = state.depotType,
                onGetVehicles = onGetDepotVehicles,
                onGetEngines = onGetBuildableEngines,
                onPreloadSprites = onPreloadEngineSprites,
                onGetEngineSprite = onGetEngineSprite,
                onBuy = onBuyVehicle,
                onSell = onSellVehicle,
                onStartStop = { vid -> onVehicleAction(vid, 0) },
                onOpenVehicle = { vid ->
                    onCloseDepot()
                    onOpenClassicEntity(state.depotType and 0x3, vid)
                },
                onDismiss = onCloseDepot
            )
        }

        AnimatedVisibility(
            visible = state.vehicleViewId >= 0 && state.orderPickVehicleId < 0 && !state.hasDialogOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            ModernVehicleSheet(
                vehicleId = state.vehicleViewId,
                initialTab = state.vehicleTabRequest,
                onGetDetails = onGetVehicleDetails,
                onPreloadSprites = onPreloadEngineSprites,
                onGetEngineSprite = onGetEngineSprite,
                onAction = onVehicleAction,
                onGetStations = onGetPlayerStations,
                onAddOrder = onAddVehicleOrder,
                onDeleteOrder = onDeleteVehicleOrder,
                onStartOrderMapPick = { onStartOrderMapPick(state.vehicleViewId) },
                onModifyOrder = onModifyVehicleOrder,
                onGetRefitOptions = onGetVehicleRefitOptions,
                onRefit = onRefitVehicle,
                onJumpToTile = { tile ->
                    onCloseVehicleView()
                    onJumpToTile(tile)
                },
                onDismiss = onCloseVehicleView
            )
        }

        AnimatedVisibility(
            visible = state.bridgeActive && !state.hasDialogOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart)
        ) {
            ModernBridgeSheet(
                onGetBridges = onGetAvailableBridges,
                onBuild = onBuildBridge,
                onDismiss = onCloseBridgePicker
            )
        }

        AnimatedVisibility(
            visible = state.roadStationOpen && !state.hasDialogOpen && !leftModalOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 74.dp)
        ) {
            ModernRoadStationBar(
                packedState = state.stationConfigPacked,
                onGetState = onGetRoadStationState,
                onClickWidget = onClickRoadStationWidget,
                onClose = { onAction(HudAction.CANCEL_TOOL) }
            )
        }

        AnimatedVisibility(
            visible = state.depotDirMode > 0 && !state.hasDialogOpen && !leftModalOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 74.dp)
        ) {
            ModernDirectionBar(
                mode = state.depotDirMode,
                selected = state.depotDirSelected,
                onSelect = { dir -> onClickDepotDir(state.depotDirMode, dir) },
                onClose = { onAction(HudAction.CANCEL_TOOL) }
            )
        }

        AnimatedVisibility(
            visible = state.airportOpen && !state.hasDialogOpen && !leftModalOpen,
            enter = slideInHorizontally { -it } + fadeIn(),
            exit = slideOutHorizontally { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 74.dp)
        ) {
            ModernAirportDrawer(
                onGetAirports = onGetAirports,
                onSelectAirport = onSelectAirport,
                onClose = { onAction(HudAction.CANCEL_TOOL) }
            )
        }

        AnimatedVisibility(
            visible = showCompassSheet && !state.hasDialogOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            ModernCompassSheet(
                swapped = state.compassSwapped,
                onGetInfo = onGetCompassInfo,
                onPickOnMap = { mode ->
                    showCompassSheet = false
                    onStartCompassPick(mode)
                },
                onGetTowns = onGetTowns,
                onGetIndustries = onGetIndustries,
                onGetFleet = onGetFleet,
                onSetTile = onSetCompassTile,
                onSwap = onSwapCompass,
                onClear = {
                    onClearCompass()
                    showCompassSheet = false
                },
                onDismiss = { showCompassSheet = false }
            )
        }

        AnimatedVisibility(
            visible = state.newsPending && !state.hasDialogOpen,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 52.dp, end = 8.dp)
        ) {
            ModernNewsBanner(headline = state.newsHeadline, onDismiss = onDismissNews)
        }

        AnimatedVisibility(
            visible = state.landInfoTile >= 0 && !state.hasDialogOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp)
        ) {
            ModernLandInfoBanner(
                tile = state.landInfoTile,
                onGetInfo = onGetLandInfo,
                onDismiss = onCloseLandInfo
            )
        }

        AnimatedVisibility(
            visible = state.modalProgressActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            ModernLoadingOverlay()
        }

        AnimatedVisibility(
            visible = showSettingsSheet && !state.hasDialogOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            ModernSettingsSheet(
                initial = onGetSettings(),
                onApply = { ev, mv, gs, ss, sc, ai, sy ->
                    onApplySettings(ev, mv, gs, ss, sc, ai, sy)
                    showSettingsSheet = false
                },
                onExpertSettings = {
                    showSettingsSheet = false
                    onAction(HudAction.GAME_OPTIONS)
                },
                onDismiss = { showSettingsSheet = false }
            )
        }

        AnimatedVisibility(
            visible = state.hasDialogOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Surface(
                onClick = { onAction(HudAction.CLOSE_TOP_WINDOW) },
                shape = CircleShape,
                color = GlassBgElevated,
                border = BorderStroke(1.dp, AccentCoral.copy(alpha = 0.6f)),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AccentCoral, modifier = Modifier.size(18.dp))
                    Text("Close", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ModernMainMenu(
    onNewGame: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenOnlineContent: () -> Unit,
    onOpenNewGRFs: () -> Unit,
    newgrfCount: Int,
    hdInstalled: Boolean,
    hdDownloading: Boolean,
    hdProgress: Float,
    hdNeedsRestart: Boolean,
    onUpgradeHd: () -> Unit,
    onRestartApp: () -> Unit,
    onAction: (Int) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Top-Left: Minimalist floating brand badge (keeps 85%+ of live diorama visible)
        Surface(
            shape = CircleShape,
            color = GlassBg,
            border = BorderStroke(1.dp, GlassBorder),
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(4.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Train, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(20.dp))
                Text(
                    text = "TTD",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp
                )
                Surface(
                    shape = CircleShape,
                    color = AccentSky.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "NEXT",
                        color = AccentSky,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Top-Right: Compact HD Graphics & Mods status pill
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hdNeedsRestart) {
                Surface(
                    onClick = onRestartApp,
                    shape = CircleShape,
                    color = AccentAmber,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = Color(0xFF271700), modifier = Modifier.size(16.dp))
                        Text("Restart for 4x HD", color = Color(0xFF271700), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (!hdInstalled) {
                Surface(
                    onClick = onUpgradeHd,
                    shape = CircleShape,
                    color = GlassBgElevated,
                    border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.55f)),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AccentSky, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (hdDownloading) "4x HD ${(hdProgress * 100).toInt()}%" else "Get 4x HD (384 MB)",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Bottom-Center: Sleek horizontal AAA game command dock
        Surface(
            shape = CircleShape,
            color = GlassBgElevated,
            border = BorderStroke(1.dp, GlassBorder),
            shadowElevation = 14.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onNewGame,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF022C22), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Game", color = Color(0xFF022C22), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                }

                MenuDockPill("Load", Icons.Rounded.FolderOpen) { onAction(HudAction.LOAD_GAME) }
                MenuDockPill("Content", Icons.Rounded.CloudDownload, onOpenOnlineContent)
                MenuDockPill(if (newgrfCount > 0) "Mods ($newgrfCount)" else "Mods", Icons.Rounded.Extension, onOpenNewGRFs)
                MenuDockPill("Options", Icons.Rounded.Tune, onOpenSettings)
            }
        }
    }
}

@Composable
private fun MenuDockPill(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0x1EFFFFFF),
        border = BorderStroke(1.dp, Color(0x28FFFFFF))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = AccentSky, modifier = Modifier.size(17.dp))
            Text(label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun LandscapeTopLeftPill(
    state: HudState,
    onAction: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val months = remember { arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec") }
    val monthName = months.getOrElse(state.month - 1) { "Jan" }
    val moneyText = remember(state.money) {
        val nf = NumberFormat.getIntegerInstance(Locale.US)
        "£${nf.format(state.money)}"
    }

    Surface(
        shape = CircleShape,
        color = GlassBg,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 8.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onAction(HudAction.OPEN_FINANCES) }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(14.dp))
                Text(moneyText, color = AccentEmerald, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Box(modifier = Modifier.width(1.dp).height(14.dp).background(GlassBorder))

            Text(
                text = "${state.day} $monthName ${state.year}",
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            HudIconPill(
                icon = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                active = state.isPaused,
                activeColor = AccentAmber,
                compact = true,
                onClick = { onAction(HudAction.TOGGLE_PAUSE) }
            )

            HudIconPill(
                icon = Icons.Rounded.FastForward,
                active = state.isFastForward,
                activeColor = AccentSky,
                compact = true,
                onClick = { onAction(HudAction.TOGGLE_FAST_FORWARD) }
            )
        }
    }
}

@Composable
private fun LiveCompassDirectionBar(
    state: HudState,
    onJumpToA: () -> Unit,
    onJumpToB: () -> Unit,
    onOpenCompass: () -> Unit,
    onClear: () -> Unit
) {
    if (state.compassPickMode > 0) {
        Surface(
            shape = CircleShape,
            color = GlassBgElevated,
            border = BorderStroke(1.dp, AccentSky),
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = AccentSky, modifier = Modifier.size(15.dp))
                Text(
                    text = if (state.compassPickMode == 1) "Tap Map to mark Point A" else "Tap Map to mark Point B",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onClear, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = TextMuted, modifier = Modifier.size(14.dp))
                }
            }
        }
        return
    }

    Surface(
        shape = CircleShape,
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (state.compassATile >= 0) {
                CompassVectorChip(
                    tag = "A",
                    packed = state.compassAPacked,
                    accent = AccentSky,
                    onClick = onJumpToA
                )
            }
            if (state.compassBTile >= 0) {
                CompassVectorChip(
                    tag = "B",
                    packed = state.compassBPacked,
                    accent = AccentEmerald,
                    onClick = onJumpToB
                )
            }
            Surface(
                onClick = onOpenCompass,
                shape = CircleShape,
                color = Color(0x1EFFFFFF)
            ) {
                Icon(
                    Icons.Rounded.Explore,
                    contentDescription = "Edit Points",
                    tint = TextMuted,
                    modifier = Modifier.padding(5.dp).size(14.dp)
                )
            }
            IconButton(onClick = onClear, modifier = Modifier.size(22.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear pins", tint = TextMuted, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun CompassVectorChip(
    tag: String,
    packed: Int,
    accent: Color,
    onClick: () -> Unit
) {
    val dirLabels = remember { listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW") }
    val onScreen = (packed and 2) != 0
    val deg = (packed shr 2) and 0x1FF
    val dist = (packed shr 11) and 0xFFFF
    val dirIdx = ((deg + 22) / 45) % 8
    val dirLabel = dirLabels[dirIdx]

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(tag, color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            if (onScreen) {
                Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                Text("In view", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            } else {
                Icon(
                    imageVector = Icons.Rounded.Navigation,
                    contentDescription = "$tag $dirLabel",
                    tint = accent,
                    modifier = Modifier
                        .size(14.dp)
                        .rotate(deg.toFloat())
                )
                Text("$dirLabel · ${dist}t", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun LandscapeTopRightCluster(
    state: HudState,
    manageOpen: Boolean,
    onToggleManage: () -> Unit,
    onOpenCompass: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onSwapCompass: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onClearCompass: () -> Unit,
    onAction: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = GlassBg,
            border = BorderStroke(1.dp, GlassBorder),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                HudIconPill(icon = Icons.Rounded.Explore, active = state.compassActive || state.compassPickMode > 0, activeColor = AccentEmerald, compact = true, onClick = onOpenCompass)
                HudIconPill(icon = Icons.Rounded.Map, active = state.smallMapOpen, activeColor = AccentSky, compact = true) {
                    onAction(HudAction.OPEN_MAP)
                }
                HudIconPill(icon = Icons.Rounded.Apps, active = manageOpen, activeColor = AccentSky, compact = true, onClick = onToggleManage)
            }
        }
    }
}

@Composable
private fun HudIconPill(
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    enabled: Boolean = true,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = { if (enabled) onClick() },
        shape = CircleShape,
        color = if (active) activeColor.copy(alpha = 0.25f) else Color(0x1AFFFFFF),
        border = if (active) BorderStroke(1.dp, activeColor) else null
    ) {
        Box(
            modifier = Modifier.size(if (compact) 28.dp else 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    !enabled -> TextMuted.copy(alpha = 0.35f)
                    active -> activeColor
                    else -> TextPrimary
                },
                modifier = Modifier.size(if (compact) 15.dp else 17.dp)
            )
        }
    }
}

@Composable
private fun RightEdgeThumbRail(
    state: HudState,
    buildDrawerOpen: Boolean,
    activeBuildBar: BuildBarType?,
    onToggleBuildDrawer: () -> Unit,
    onSelectBuildBar: (BuildBarType) -> Unit,
    onSelectBuildTool: (category: Int, widgetId: Int) -> Unit,
    onUndo: () -> Unit,
    onAction: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeWidget by remember(activeBuildBar) { mutableIntStateOf(-1) }
    var removeMode by remember(activeBuildBar) { mutableStateOf(false) }

    LaunchedEffect(state.activeTool) {
        if (!state.activeTool) {
            activeWidget = -1
            removeMode = false
        }
    }

    val tools = remember(activeBuildBar) {
        when (activeBuildBar) {
            BuildBarType.RAIL -> listOf(
                BuildToolItem("Track", Icons.Rounded.Timeline, 5, AccentSky),
                BuildToolItem("Station", Icons.Rounded.Train, 9, AccentEmerald),
                BuildToolItem("Depot", Icons.Rounded.Warehouse, 7, AccentSky),
                BuildToolItem("Signals", Icons.Rounded.Traffic, 10, AccentAmber),
                BuildToolItem("Bridge", Icons.Rounded.Architecture, 11, AccentSky),
                BuildToolItem("Tunnel", Icons.Rounded.Subway, 12, AccentSky),
                BuildToolItem("Waypt", Icons.Rounded.Flag, 8, AccentSky),
                BuildToolItem("Remove", Icons.Rounded.LayersClear, 13, AccentAmber),
                BuildToolItem("Clear", Icons.Rounded.DeleteForever, 6, AccentCoral)
            )
            BuildBarType.ROAD, BuildBarType.TRAM -> listOf(
                BuildToolItem("Road", Icons.Rounded.AddRoad, 3, AccentAmber),
                BuildToolItem("Bus", Icons.Rounded.DirectionsBus, 7, AccentEmerald),
                BuildToolItem("Truck", Icons.Rounded.LocalShipping, 8, AccentEmerald),
                BuildToolItem("Depot", Icons.Rounded.Warehouse, 5, AccentAmber),
                BuildToolItem("Bridge", Icons.Rounded.Architecture, 10, AccentSky),
                BuildToolItem("Tunnel", Icons.Rounded.Subway, 11, AccentSky),
                BuildToolItem("1-Way", Icons.AutoMirrored.Rounded.ArrowForward, 9, AccentAmber),
                BuildToolItem("Remove", Icons.Rounded.LayersClear, 12, AccentAmber),
                BuildToolItem("Clear", Icons.Rounded.DeleteForever, 4, AccentCoral)
            )
            BuildBarType.DOCK -> listOf(
                BuildToolItem("Dock", Icons.Rounded.DirectionsBoat, 4, AccentEmerald),
                BuildToolItem("Depot", Icons.Rounded.Warehouse, 3, AccentSky),
                BuildToolItem("Canal", Icons.Rounded.Water, 0, AccentSky),
                BuildToolItem("Lock", Icons.Rounded.WaterfallChart, 1, AccentSky),
                BuildToolItem("Buoy", Icons.Rounded.Anchor, 5, AccentSky),
                BuildToolItem("Aque", Icons.Rounded.Architecture, 7, AccentSky),
                BuildToolItem("Clear", Icons.Rounded.DeleteForever, 2, AccentCoral)
            )
            BuildBarType.AIRPORT -> listOf(
                BuildToolItem("Airport", Icons.Rounded.FlightTakeoff, 0, AccentEmerald),
                BuildToolItem("Clear", Icons.Rounded.DeleteForever, 1, AccentCoral)
            )
            BuildBarType.TERRAFORM -> listOf(
                BuildToolItem("Lower", Icons.Rounded.ArrowDownward, 1, AccentEmerald),
                BuildToolItem("Raise", Icons.Rounded.ArrowUpward, 2, AccentEmerald),
                BuildToolItem("Level", Icons.Rounded.DragHandle, 3, AccentEmerald),
                BuildToolItem("Trees", Icons.Rounded.Park, 6, AccentEmerald),
                BuildToolItem("Sign", Icons.Rounded.EditLocationAlt, 7, AccentSky),
                BuildToolItem("Land", Icons.Rounded.Sell, 5, AccentAmber),
                BuildToolItem("Clear", Icons.Rounded.DeleteForever, 4, AccentCoral)
            )
            null -> emptyList()
        }
    }

    Row(
        modifier = modifier.padding(top = 44.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Slim Side Utility Rail (Undo + Zoom)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GlassBg,
            border = BorderStroke(1.dp, GlassBorder),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HudIconPill(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    active = state.undoCount > 0,
                    activeColor = AccentAmber,
                    enabled = state.undoCount > 0,
                    compact = true,
                    onClick = onUndo
                )
                Box(modifier = Modifier.width(18.dp).height(1.dp).background(GlassBorder))
                HudIconPill(icon = Icons.Rounded.Add, active = false, activeColor = AccentSky, compact = true) {
                    onAction(HudAction.ZOOM_IN)
                }
                HudIconPill(icon = Icons.Rounded.Remove, active = false, activeColor = AccentSky, compact = true) {
                    onAction(HudAction.ZOOM_OUT)
                }
            }
        }

        // Right-Edge Vertical Build Palette or Compact FAB
        if (activeBuildBar != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = GlassBgElevated,
                border = BorderStroke(1.dp, activeBuildBar.accent.copy(alpha = 0.55f)),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .width(74.dp)
                    .heightIn(max = 340.dp)
            ) {
                Column(
                    modifier = Modifier.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Surface(
                        onClick = { onSelectBuildBar(activeBuildBar) },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x22FFFFFF),
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(2.dp))
                            Text(activeBuildBar.label, color = activeBuildBar.accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tools.forEach { tool ->
                            val isRemoveBtn = (activeBuildBar == BuildBarType.RAIL && tool.widgetId == 13) ||
                                ((activeBuildBar == BuildBarType.ROAD || activeBuildBar == BuildBarType.TRAM) && tool.widgetId == 12)
                            val selected = if (isRemoveBtn) removeMode else activeWidget == tool.widgetId

                            Surface(
                                onClick = {
                                    if (isRemoveBtn) {
                                        removeMode = !removeMode
                                        onSelectBuildTool(activeBuildBar.categoryId, tool.widgetId)
                                    } else if (activeWidget == tool.widgetId && state.activeTool) {
                                        activeWidget = -1
                                        onAction(HudAction.CANCEL_TOOL)
                                    } else {
                                        activeWidget = tool.widgetId
                                        onSelectBuildTool(activeBuildBar.categoryId, tool.widgetId)
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) tool.tint.copy(alpha = 0.28f) else Color(0x16FFFFFF),
                                border = BorderStroke(1.dp, if (selected) tool.tint else Color(0x18FFFFFF)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 5.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(tool.icon, contentDescription = null, tint = tool.tint, modifier = Modifier.size(16.dp))
                                    Text(tool.label, color = TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        } else if (buildDrawerOpen) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = GlassBgElevated,
                border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.5f)),
                shadowElevation = 12.dp,
                modifier = Modifier.width(74.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(5.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val cats = listOf(
                        Triple(BuildBarType.RAIL, Icons.Rounded.Train, AccentSky),
                        Triple(BuildBarType.ROAD, Icons.Rounded.AddRoad, AccentAmber),
                        Triple(BuildBarType.TRAM, Icons.Rounded.Tram, AccentAmber),
                        Triple(BuildBarType.DOCK, Icons.Rounded.DirectionsBoat, AccentSky),
                        Triple(BuildBarType.AIRPORT, Icons.Rounded.Flight, AccentSky),
                        Triple(BuildBarType.TERRAFORM, Icons.Rounded.Landscape, AccentEmerald)
                    )
                    cats.forEach { (bar, ic, tint) ->
                        Surface(
                            onClick = { onSelectBuildBar(bar) },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x18FFFFFF),
                            border = BorderStroke(1.dp, Color(0x20FFFFFF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(ic, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                                Text(bar.label, color = TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Surface(
                        onClick = onToggleBuildDrawer,
                        shape = RoundedCornerShape(10.dp),
                        color = AccentCoral.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AccentCoral, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        } else {
            // Compact Build FAB in Right Thumb Zone
            Surface(
                onClick = onToggleBuildDrawer,
                shape = CircleShape,
                color = AccentEmerald,
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Construction, contentDescription = "Build", tint = Color(0xFF022C22), modifier = Modifier.size(18.dp))
                    Text("Build", color = Color(0xFF022C22), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun FloatingPreviewConfirmBar(
    state: HudState,
    onConfirm: () -> Unit,
    onRotate: () -> Unit,
    onClear: () -> Unit,
    onTogglePaintMode: () -> Unit,
    onCancelTool: () -> Unit,
    onCancelOrderPick: () -> Unit
) {
    val nf = remember { NumberFormat.getIntegerInstance(Locale.US) }

    if (state.orderPickVehicleId >= 0) {
        Surface(
            shape = CircleShape,
            color = GlassBgElevated,
            border = BorderStroke(1.dp, AccentSky),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, tint = AccentSky, modifier = Modifier.size(16.dp))
                Text("Tap a Station on the map to add stop", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Surface(
                    onClick = onCancelOrderPick,
                    shape = CircleShape,
                    color = AccentCoral.copy(alpha = 0.22f)
                ) {
                    Text("Done", color = AccentCoral, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                }
            }
        }
        return
    }

    if (state.previewMode == 0) {
        Surface(
            shape = CircleShape,
            color = GlassBg,
            border = BorderStroke(1.dp, if (state.previewTwoPoint && state.paintDragMode) AccentEmerald.copy(alpha = 0.6f) else GlassBorder),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (state.previewTwoPoint && state.paintDragMode) Icons.Rounded.Gesture else Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = if (state.previewTwoPoint && state.paintDragMode) AccentEmerald else AccentSky,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = when {
                        state.previewTwoPoint && state.paintDragMode -> "Drag tiles to preview"
                        state.previewTwoPoint -> "Pan freely • Tap Draw to lay"
                        else -> "Pan freely • Tap tile to place"
                    },
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                if (state.previewTwoPoint) {
                    Surface(
                        onClick = onTogglePaintMode,
                        shape = CircleShape,
                        color = if (state.paintDragMode) AccentSky.copy(alpha = 0.24f) else AccentEmerald,
                        border = BorderStroke(1.dp, if (state.paintDragMode) AccentSky else AccentEmerald)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (state.paintDragMode) Icons.Rounded.PanTool else Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = if (state.paintDragMode) AccentSky else Color(0xFF022C22),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (state.paintDragMode) "Pan" else "Draw",
                                color = if (state.paintDragMode) AccentSky else Color(0xFF022C22),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                IconButton(onClick = onCancelTool, modifier = Modifier.size(20.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel tool", tint = AccentCoral, modifier = Modifier.size(14.dp))
                }
            }
        }
    } else {
        val costText = if (state.previewCost >= 0) "£${nf.format(state.previewCost)}" else ""
        Surface(
            shape = CircleShape,
            color = GlassBgElevated,
            border = BorderStroke(1.dp, if (state.previewValid) AccentEmerald.copy(alpha = 0.75f) else AccentCoral.copy(alpha = 0.65f)),
            shadowElevation = 14.dp
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column {
                    Text(
                        text = state.previewLabel.ifEmpty { "Preview" },
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            !state.previewValid -> "Blocked / Invalid terrain"
                            costText.isNotEmpty() -> "Est. $costText"
                            else -> "Ready to build"
                        },
                        color = if (!state.previewValid) AccentCoral else AccentEmerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (state.previewCanRotate) {
                    Surface(
                        onClick = onRotate,
                        shape = CircleShape,
                        color = Color(0x24FFFFFF),
                        border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate", tint = AccentSky, modifier = Modifier.size(15.dp))
                            Text("Rotate", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Button(
                    onClick = onConfirm,
                    enabled = state.previewValid,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentEmerald,
                        disabledContainerColor = Color(0x33EF4444)
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (state.previewValid) Icons.Rounded.Check else Icons.Rounded.Block,
                        contentDescription = null,
                        tint = if (state.previewValid) Color(0xFF022C22) else AccentCoral,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when {
                            !state.previewValid -> "Blocked"
                            costText.isNotEmpty() -> "Build $costText"
                            else -> "Build"
                        },
                        color = if (state.previewValid) Color(0xFF022C22) else AccentCoral,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                IconButton(onClick = onClear, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear preview", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ModernManageMenuSheet(
    onOpenFleet: (Int) -> Unit,
    onOpenTowns: () -> Unit,
    onOpenIndustries: () -> Unit,
    onOpenFinances: () -> Unit,
    onSave: () -> Unit,
    onLoad: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 18.dp,
        modifier = Modifier.width(228.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Company & World", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss, modifier = Modifier.size(22.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(14.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                ManageMenuTile("Trains", Icons.Rounded.Train, AccentSky, Modifier.weight(1f)) { onOpenFleet(0) }
                ManageMenuTile("Road Veh", Icons.Rounded.LocalShipping, AccentAmber, Modifier.weight(1f)) { onOpenFleet(1) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                ManageMenuTile("Ships", Icons.Rounded.DirectionsBoat, AccentSky, Modifier.weight(1f)) { onOpenFleet(2) }
                ManageMenuTile("Planes", Icons.Rounded.Flight, AccentSky, Modifier.weight(1f)) { onOpenFleet(3) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                ManageMenuTile("Stations", Icons.Rounded.Apartment, AccentEmerald, Modifier.weight(1f)) { onOpenFleet(4) }
                ManageMenuTile("Finances", Icons.Rounded.AccountBalance, AccentEmerald, Modifier.weight(1f)) { onOpenFinances() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                ManageMenuTile("Towns", Icons.Rounded.LocationCity, AccentSky, Modifier.weight(1f)) { onOpenTowns() }
                ManageMenuTile("Industries", Icons.Rounded.Factory, AccentAmber, Modifier.weight(1f)) { onOpenIndustries() }
            }
            HorizontalDivider(color = GlassBorder)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                ManageMenuTile("Save", Icons.Rounded.Save, AccentEmerald, Modifier.weight(1f)) { onSave() }
                ManageMenuTile("Load", Icons.Rounded.FolderOpen, AccentSky, Modifier.weight(1f)) { onLoad() }
                ManageMenuTile("Options", Icons.Rounded.Settings, TextPrimary, Modifier.weight(1f)) { onOpenSettings() }
            }
        }
    }
}

@Composable
private fun IndustryChainBanner(
    label: String,
    onOpenRadar: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, AccentProvider.copy(alpha = 0.55f)),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AccentProvider))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = TextMuted, modifier = Modifier.size(12.dp))
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AccentReceiver))
            Text(
                label.ifBlank { "Supply Chain Active" },
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 260.dp)
            )
            Surface(
                onClick = onOpenRadar,
                shape = CircleShape,
                color = AccentReceiver.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, AccentReceiver.copy(alpha = 0.6f))
            ) {
                Text("Radar", color = AccentReceiver, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
            }
            IconButton(onClick = onClear, modifier = Modifier.size(20.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear highlight", tint = TextMuted, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun ManageMenuTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = Color(0x1EFFFFFF),
        border = BorderStroke(1.dp, Color(0x1EFFFFFF)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Text(label, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ModernConstructionConfirmBar(
    caption: String,
    message: String,
    onCancel: () -> Unit,
    onApply: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.6f)),
        shadowElevation = 14.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.widthIn(max = 260.dp)) {
                Text(caption, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                if (message.isNotBlank()) {
                    Text(message, color = TextMuted, fontSize = 11.sp)
                }
            }

            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AccentCoral.copy(alpha = 0.7f)),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = AccentCoral, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Cancel", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = onApply,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFF022C22), modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Build", color = Color(0xFF022C22), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ModernSettingsSheet(
    initial: IntArray?,
    onApply: (Int, Int, Int, Boolean, Boolean, Int, Boolean) -> Unit,
    onExpertSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var effectVol by remember { mutableIntStateOf(initial?.getOrNull(0) ?: 100) }
    val musicVol = remember { initial?.getOrNull(1) ?: 100 }
    var guiScale by remember { mutableIntStateOf(initial?.getOrNull(2) ?: -1) }
    var smoothScroll by remember { mutableStateOf((initial?.getOrNull(3) ?: 1) != 0) }
    var showCoverage by remember { mutableStateOf((initial?.getOrNull(4) ?: 1) != 0) }
    var autosaveInterval by remember { mutableIntStateOf(initial?.getOrNull(5) ?: 3) }
    var surveyYes by remember { mutableStateOf((initial?.getOrNull(6) ?: 0) != 0) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier
            .widthIn(min = 440.dp, max = 580.dp)
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("GAME OPTIONS", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    Text("Display, controls & audio", color = TextMuted, fontSize = 12.sp)
                }
                HudIconPill(icon = Icons.Rounded.Close, active = false, activeColor = AccentCoral, onClick = onDismiss)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Sound", color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(72.dp))
                Slider(
                    value = effectVol.toFloat(),
                    onValueChange = { effectVol = it.toInt() },
                    valueRange = 0f..127f,
                    colors = SliderDefaults.colors(thumbColor = AccentSky, activeTrackColor = AccentSky),
                    modifier = Modifier.weight(1f)
                )
                Text("${(effectVol * 100) / 127}%", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(40.dp))
            }

            OptionRow(
                "UI Scale",
                listOf("Auto" to -1, "250%" to 250, "300%" to 300, "350%" to 350, "400%" to 400),
                guiScale
            ) { guiScale = it }

            OptionRow(
                "Auto-Save",
                listOf("Off" to 0, "1 mo" to 1, "3 mo" to 3, "12 mo" to 12),
                autosaveInterval
            ) { autosaveInterval = it }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsToggleChip("Smooth Pan", smoothScroll, Modifier.weight(1f)) { smoothScroll = it }
                SettingsToggleChip("Coverage", showCoverage, Modifier.weight(1f)) { showCoverage = it }
                SettingsToggleChip("Telemetry", surveyYes, Modifier.weight(1f)) { surveyYes = it }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onExpertSettings) {
                    Text("Expert Settings...", color = AccentSky, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = { onApply(effectVol, musicVol, guiScale, smoothScroll, showCoverage, autosaveInterval, surveyYes) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 11.dp)
                ) {
                    Text("Apply", color = Color(0xFF022C22), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleChip(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onToggle: (Boolean) -> Unit
) {
    Surface(
        onClick = { onToggle(!checked) },
        shape = RoundedCornerShape(12.dp),
        color = if (checked) AccentEmerald.copy(alpha = 0.22f) else Color(0x16FFFFFF),
        border = BorderStroke(1.dp, if (checked) AccentEmerald else Color(0x22FFFFFF)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = if (checked) TextPrimary else TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Icon(
                imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (checked) AccentEmerald else TextMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private data class GrfPreset(
    val title: String,
    val subtitle: String,
    val tags: List<String>,
    val keywords: List<String>,
    val accent: Color
)

@Composable
private fun ModernOnlineContentSheet(
    state: HudState,
    onSearch: (String) -> List<String>,
    onToggleItem: (Int) -> Unit,
    onDownloadSelected: () -> Unit,
    onInstallPreset: (List<String>) -> Unit,
    onClassicBrowse: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Presets, 1 = Custom Search
    var query by remember { mutableStateOf("") }
    var showKeyboard by remember { mutableStateOf(true) }

    val presets = remember {
        listOf(
            GrfPreset(
                title = "UK Realism Pack",
                subtitle = "Authentic British rail & road vehicles with detailed sprites",
                tags = listOf("Timberwolf UK Trains", "Timberwolf UK Roads", "eGRVTS"),
                keywords = listOf("Timberwolf's UK Trains", "Timberwolf's UK Road", "eGRVTS"),
                accent = AccentSky
            ),
            GrfPreset(
                title = "Deep Economy (FIRS + NRT)",
                subtitle = "Multi-stage industry chains, industrial stations & 64 road/tram types",
                tags = listOf("FIRS", "ISR Stations", "U&RaTT", "Mop's RV"),
                keywords = listOf("FIRS Industry", "Industrial Stations Renewal", "U&RaTT", "Mop Expanded Road"),
                accent = AccentEmerald
            ),
            GrfPreset(
                title = "Modern 32bpp & Iron Horse",
                subtitle = "Diverse rail eras, 32bpp trains & enhanced modern terrain",
                tags = listOf("Iron Horse", "2cc Trains", "OpenGFX2 TG"),
                keywords = listOf("Iron Horse", "2cc TrainsInNML", "OpenGFX2"),
                accent = AccentAmber
            ),
            GrfPreset(
                title = "Japan Set Overhaul",
                subtitle = "Complete Japanese themed trains, tracks, buildings & landscape",
                tags = listOf("Japan Set 3", "JP+ Buildings", "JP+ Tracks"),
                keywords = listOf("Japan Set3: Trains", "JP+ Buildings", "JP+ Tracks", "Japan Set3: Landscape"),
                accent = AccentCoral
            ),
            GrfPreset(
                title = "Classic & Early Era",
                subtitle = "Horse carts & steam trucks (1800-2075) with universal 32bpp trains",
                tags = listOf("eGRVTS", "2cc Trains", "ISR"),
                keywords = listOf("eGRVTS", "2cc TrainsInNML", "Industrial Stations Renewal"),
                accent = AccentSky
            )
        )
    }

    val results = remember(query, state.contentCount, state.selectedContentCount, state.contentDownloading, activeTab) {
        if (activeTab == 1 && state.contentCount > 0) onSearch(query) else emptyList()
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .fillMaxHeight(0.92f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Tabs + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("ONLINE CONTENT", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    Text(
                        text = when {
                            state.contentDownloading -> "Downloading packages..."
                            state.contentCount == 0 -> "Connecting to BaNaNaS..."
                            else -> "${state.contentCount} packages available"
                        },
                        color = if (state.contentDownloading) AccentAmber else TextMuted,
                        fontSize = 11.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TabPill("Presets", activeTab == 0, AccentEmerald) { activeTab = 0 }
                    TabPill("Custom Search", activeTab == 1, AccentSky) { activeTab = 1 }
                    HudIconPill(icon = Icons.Rounded.Close, active = false, activeColor = AccentCoral, onClick = onDismiss)
                }
            }

            if (activeTab == 0) {
                // Curated Presets List
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    presets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0x16FFFFFF),
                            border = BorderStroke(1.dp, preset.accent.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(preset.title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    Text(preset.subtitle, color = TextMuted, fontSize = 11.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                        preset.tags.forEach { tag ->
                                            Surface(shape = RoundedCornerShape(8.dp), color = preset.accent.copy(alpha = 0.18f)) {
                                                Text(tag, color = preset.accent, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                            }
                                        }
                                    }
                                }
                                Button(
                                    onClick = { onInstallPreset(preset.keywords) },
                                    enabled = state.contentCount > 0 && !state.contentDownloading,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, tint = Color(0xFF022C22), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Install", color = Color(0xFF022C22), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                // Custom Search with Built-in Keyboard
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x22FFFFFF),
                        border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = AccentSky, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (query.isEmpty()) "Tap keys below to search GRFs (e.g. FIRS, Iron Horse)..." else query,
                                color = if (query.isEmpty()) TextMuted else TextPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (query.isNotEmpty()) {
                                Icon(
                                    Icons.Rounded.Clear,
                                    contentDescription = "Clear",
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp).clickable { query = "" }
                                )
                            }
                        }
                    }

                    HudIconPill(
                        icon = Icons.Rounded.Keyboard,
                        active = showKeyboard,
                        activeColor = AccentSky,
                        onClick = { showKeyboard = !showKeyboard }
                    )
                }

                // Matching packages list
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    results.forEach { packed ->
                        val parts = packed.split("|", limit = 6)
                        if (parts.size == 6) {
                            val id = parts[0].toIntOrNull() ?: 0
                            val itemState = parts[2].toIntOrNull() ?: 0 // 0=Unselected, 1=Selected, 2=Autoselected, 3=AlreadyHere
                            val sizeBytes = parts[3].toLongOrNull() ?: 0L
                            val name = parts[4]
                            val version = parts[5]
                            val sizeLabel = if (sizeBytes >= 1_048_576) "${sizeBytes / 1_048_576} MB" else "${(sizeBytes / 1024).coerceAtLeast(1)} KB"

                            Surface(
                                onClick = { if (itemState != 3) onToggleItem(id) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (itemState == 1 || itemState == 2) AccentSky.copy(alpha = 0.18f) else Color(0x14FFFFFF),
                                border = BorderStroke(1.dp, if (itemState == 1 || itemState == 2) AccentSky else Color(0x1AFFFFFF)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("v$version • $sizeLabel", color = TextMuted, fontSize = 11.sp)
                                    }
                                    val badgeText = when (itemState) {
                                        3 -> "Installed"
                                        1, 2 -> "Selected"
                                        else -> "Select"
                                    }
                                    val badgeColor = when (itemState) {
                                        3 -> AccentEmerald
                                        1, 2 -> AccentSky
                                        else -> TextMuted
                                    }
                                    Text(badgeText, color = badgeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Built-in Compact QWERTY Keyboard
                if (showKeyboard) {
                    BuiltInTouchKeyboard(
                        onChar = { ch -> query += ch },
                        onBackspace = { if (query.isNotEmpty()) query = query.dropLast(1) },
                        onClear = { query = "" }
                    )
                }
            }

            // Footer Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onClassicBrowse) {
                    Text("Classic Browser", color = TextMuted, fontSize = 12.sp)
                }
                if (state.selectedContentCount > 0) {
                    Button(
                        onClick = onDownloadSelected,
                        enabled = !state.contentDownloading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 9.dp)
                    ) {
                        Text("Download (${state.selectedContentCount})", color = Color(0xFF022C22), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TabPill(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) accent.copy(alpha = 0.24f) else Color(0x16FFFFFF),
        border = BorderStroke(1.dp, if (selected) accent else Color(0x22FFFFFF))
    ) {
        Text(
            text = label,
            color = if (selected) TextPrimary else TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun BuiltInTouchKeyboard(
    onChar: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
) {
    val rows = remember {
        listOf(
            listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"),
            listOf("A", "S", "D", "F", "G", "H", "J", "K", "L", "2", "3"),
            listOf("Z", "X", "C", "V", "B", "N", "M", "-", "SPACE", "DEL", "CLR")
        )
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xAA0B1120),
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    row.forEach { key ->
                        val weight = if (key == "SPACE") 1.8f else 1f
                        Surface(
                            onClick = {
                                when (key) {
                                    "SPACE" -> onChar(" ")
                                    "DEL" -> onBackspace()
                                    "CLR" -> onClear()
                                    else -> onChar(key.lowercase())
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = when (key) {
                                "DEL", "CLR" -> AccentCoral.copy(alpha = 0.22f)
                                "SPACE" -> AccentSky.copy(alpha = 0.2f)
                                else -> Color(0x24FFFFFF)
                            },
                            modifier = Modifier.weight(weight).height(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (key == "SPACE") "Space" else key,
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernWorldGenSheet(
    onGenerate: (climate: Int, mapLog2: Int, terrain: Int, towns: Int, industries: Int) -> Unit,
    onAdvanced: () -> Unit,
    onDismiss: () -> Unit
) {
    var climate by remember { mutableIntStateOf(0) }
    var mapLog2 by remember { mutableIntStateOf(8) } // 256x256
    var terrain by remember { mutableIntStateOf(2) } // Hilly
    var towns by remember { mutableIntStateOf(2) }   // Normal
    var industries by remember { mutableIntStateOf(4) } // Normal

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier
            .widthIn(min = 420.dp, max = 560.dp)
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("NEW WORLD", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                    Text("Configure your transport empire", color = TextMuted, fontSize = 12.sp)
                }
                HudIconPill(icon = Icons.Rounded.Close, active = false, activeColor = AccentCoral, onClick = onDismiss)
            }

            OptionRow("Climate", listOf("Temperate" to 0, "Arctic" to 1, "Tropical" to 2, "Toyland" to 3), climate) { climate = it }
            OptionRow("Map Size", listOf("256×256" to 8, "512×512" to 9, "1024×1024" to 10), mapLog2) { mapLog2 = it }
            OptionRow("Terrain", listOf("Flat" to 1, "Hilly" to 2, "Mountains" to 3), terrain) { terrain = it }
            OptionRow("Density", listOf("Low" to 1, "Normal" to 2, "High" to 3), towns) {
                towns = it
                industries = when (it) { 1 -> 3; 3 -> 5; else -> 4 }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onAdvanced) {
                    Text("Advanced Setup", color = AccentSky, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = { onGenerate(climate, mapLog2, terrain, towns, industries) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = Color(0xFF022C22), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate World", color = Color(0xFF022C22), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun OptionRow(
    title: String,
    options: List<Pair<String, Int>>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            color = TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(72.dp)
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (label, value) ->
                val isSelected = value == selected
                Surface(
                    onClick = { onSelect(value) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) AccentSky.copy(alpha = 0.25f) else Color(0x1AFFFFFF),
                    border = BorderStroke(1.dp, if (isSelected) AccentSky else Color(0x22FFFFFF))
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) TextPrimary else TextMuted,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModernSurveyCard(onChoice: (Boolean) -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 12.dp,
        modifier = Modifier.widthIn(max = 320.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Anonymous Telemetry", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(
                "Share anonymous crash & hardware stats to help improve OpenTTD?",
                color = TextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onChoice(false) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("No Thanks", color = TextMuted, fontSize = 12.sp)
                }
                Button(
                    onClick = { onChoice(true) },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentSky),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Allow", color = Color(0xFF082F49), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ModernErrorBanner(
    summary: String,
    detailed: String,
    extra: String,
    isCritical: Boolean,
    hasLocation: Boolean,
    onLocate: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = if (isCritical) AccentCoral else AccentAmber
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xF01E1B2E),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
        shadowElevation = 14.dp,
        modifier = Modifier
            .widthIn(min = 300.dp, max = 520.dp)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isCritical) Icons.Rounded.Error else Icons.Rounded.Warning,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(summary.ifBlank { "Notice" }, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                if (detailed.isNotBlank()) {
                    Text(detailed, color = TextMuted, fontSize = 12.sp, lineHeight = 16.sp)
                }
                if (extra.isNotBlank()) {
                    Text(extra, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
            if (hasLocation) {
                OutlinedButton(
                    onClick = onLocate,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Locate", color = AccentSky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = TextPrimary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ModernQueryDialog(
    caption: String,
    message: String,
    onNo: () -> Unit,
    onYes: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier.widthIn(min = 320.dp, max = 440.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(24.dp))
                Text(caption.ifBlank { "Confirm" }, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            if (message.isNotBlank()) {
                Text(message, color = TextMuted, fontSize = 13.sp, lineHeight = 18.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onNo,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onYes,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Confirm", color = Color(0xFF022C22), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ModernTextInputDialog(
    caption: String,
    initialText: String,
    maxLen: Int,
    onCancel: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialText, caption) { mutableStateOf(initialText) }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier
            .widthIn(min = 420.dp, max = 620.dp)
            .padding(12.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(caption.ifBlank { "Enter Text" }, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCancel, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel", tint = TextMuted, modifier = Modifier.size(18.dp))
                }
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF090F1D),
                border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = text.ifEmpty { "Tap keys below..." },
                        color = if (text.isEmpty()) TextMuted else TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (text.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Clear,
                            contentDescription = "Clear",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp).clickable { text = "" }
                        )
                    }
                }
            }
            BuiltInTouchKeyboard(
                onChar = { ch -> if (text.length < maxLen) text += ch },
                onBackspace = { if (text.isNotEmpty()) text = text.dropLast(1) },
                onClear = { text = "" }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", color = TextMuted, fontSize = 13.sp)
                }
                Button(
                    onClick = { onConfirm(text) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("OK", color = Color(0xFF022C22), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ModernSaveLoadSheet(
    isSave: Boolean,
    onGetSaveGames: () -> List<String>,
    onLoad: (Int) -> Unit,
    onSave: (String) -> Unit,
    onDelete: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var refreshKey by remember { mutableIntStateOf(0) }
    val saves = remember(refreshKey, isSave) { onGetSaveGames() }
    var saveName by remember { mutableStateOf("MySave") }
    var showKeyboard by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier
            .width(344.dp)
            .fillMaxHeight()
            .padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (isSave) Icons.Rounded.Save else Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = AccentSky,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        if (isSave) "Save Game" else "Load Game",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                }
            }

            if (isSave) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = { showKeyboard = !showKeyboard },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF090F1D),
                        border = BorderStroke(1.dp, if (showKeyboard) AccentSky else GlassBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(saveName.ifEmpty { "Tap to type name..." }, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = AccentSky, modifier = Modifier.size(16.dp))
                        }
                    }
                    Button(
                        onClick = { if (saveName.isNotBlank()) onSave(saveName) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald)
                    ) {
                        Text("Save", color = Color(0xFF022C22), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (showKeyboard) {
                    BuiltInTouchKeyboard(
                        onChar = { ch -> if (saveName.length < 40) saveName += ch },
                        onBackspace = { if (saveName.isNotEmpty()) saveName = saveName.dropLast(1) },
                        onClear = { saveName = "" }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (saves.isEmpty()) {
                    Text("No saved games found.", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                } else {
                    saves.forEach { row ->
                        val parts = row.split("\t")
                        val idx = parts.getOrNull(0)?.toIntOrNull() ?: return@forEach
                        val title = parts.getOrNull(1) ?: "Save"
                        Surface(
                            onClick = {
                                if (isSave) {
                                    saveName = title.removeSuffix(".sav")
                                } else {
                                    onLoad(idx)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x22FFFFFF),
                            border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (isSave) "Select" else "Load", color = AccentSky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    IconButton(
                                        onClick = {
                                            onDelete(idx)
                                            refreshKey++
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = AccentCoral, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernFinancesSheet(
    onGetFinances: () -> List<String>,
    onLoanAction: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var refreshTick by remember { mutableIntStateOf(0) }
    val data = remember(refreshTick) { onGetFinances() }
    val fmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    fun fmtMoney(idx: Int): String {
        val v = data.getOrNull(idx)?.toLongOrNull() ?: 0L
        return if (v < 0) "-£${fmt.format(-v)}" else "£${fmt.format(v)}"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier.width(344.dp).fillMaxHeight().padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(22.dp))
                    Text("${data.getOrNull(0) ?: "Company"} Finances", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FinanceStatCard("Bank Balance", fmtMoney(1), AccentEmerald, Modifier.weight(1f))
                FinanceStatCard("Current Loan", "${fmtMoney(2)} / ${fmtMoney(3)}", AccentAmber, Modifier.weight(1f))
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FinanceRow("Trains Net", fmtMoney(5))
                FinanceRow("Road Vehicles Net", fmtMoney(6))
                FinanceRow("Ships Net", fmtMoney(7))
                FinanceRow("Aircraft Net", fmtMoney(8))
                FinanceRow("Construction & Interest", fmtMoney(9))
                HorizontalDivider(color = GlassBorder, modifier = Modifier.padding(vertical = 4.dp))
                FinanceRow("Total Year Profit", fmtMoney(10), bold = true)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        onLoanAction(false)
                        refreshTick++
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Repay £10k", color = AccentEmerald, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        onLoanAction(true)
                        refreshTick++
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentAmber),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Borrow £10k", color = Color(0xFF271700), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FinanceStatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(14.dp), color = Color(0x22FFFFFF), border = BorderStroke(1.dp, GlassBorder), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = TextMuted, fontSize = 11.sp)
            Text(value, color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FinanceRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = if (bold) TextPrimary else TextMuted, fontSize = 12.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, color = TextPrimary, fontSize = 12.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold)
    }
}

@Composable
private fun ModernDirectorySheet(
    isIndustry: Boolean,
    highlightedIndustryId: Int,
    onGetTowns: () -> List<String>,
    onGetIndustries: () -> List<String>,
    onHighlightIndustryChain: (Int) -> Unit,
    onJumpToTile: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val rows = remember(isIndustry) { if (isIndustry) onGetIndustries() else onGetTowns() }
    var search by remember { mutableStateOf("") }
    var showKeyboard by remember { mutableStateOf(false) }

    val filtered = remember(rows, search) {
        if (search.isBlank()) rows else rows.filter { it.contains(search, ignoreCase = true) }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier.width(356.dp).fillMaxHeight().padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (isIndustry) Icons.Rounded.Factory else Icons.Rounded.LocationCity,
                        contentDescription = null,
                        tint = if (isIndustry) AccentAmber else AccentSky,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(if (isIndustry) "Industries (${rows.size})" else "Towns (${rows.size})", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                }
            }

            Surface(
                onClick = { showKeyboard = !showKeyboard },
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF0A1210),
                border = BorderStroke(1.dp, if (showKeyboard) AccentSky else GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(search.ifEmpty { "Tap to filter by name..." }, color = if (search.isEmpty()) TextMuted else TextPrimary, fontSize = 13.sp)
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = AccentSky, modifier = Modifier.size(16.dp))
                }
            }
            if (showKeyboard) {
                BuiltInTouchKeyboard(
                    onChar = { ch -> search += ch },
                    onBackspace = { if (search.isNotEmpty()) search = search.dropLast(1) },
                    onClear = { search = "" }
                )
            }

            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                filtered.take(100).forEach { row ->
                    val parts = row.split("\t")
                    val id = parts.getOrNull(0)?.toIntOrNull() ?: -1
                    val name = parts.getOrNull(1) ?: ""
                    val sub = if (isIndustry) "Locate" else "Pop: ${parts.getOrNull(2) ?: "0"}"
                    val tile = (if (isIndustry) parts.getOrNull(2) else parts.getOrNull(3))?.toIntOrNull() ?: -1
                    val isHl = isIndustry && id >= 0 && id == highlightedIndustryId
                    Surface(
                        onClick = { if (tile >= 0) onJumpToTile(tile) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isHl) AccentProvider.copy(alpha = 0.16f) else Color(0x1EFFFFFF),
                        border = BorderStroke(1.dp, if (isHl) AccentProvider else Color(0x22FFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (isIndustry && id >= 0) {
                                Surface(
                                    onClick = { onHighlightIndustryChain(if (isHl) -1 else id) },
                                    shape = CircleShape,
                                    color = if (isHl) AccentProvider.copy(alpha = 0.25f) else AccentReceiver.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, if (isHl) AccentProvider else AccentReceiver.copy(alpha = 0.6f))
                                ) {
                                    Text(if (isHl) "Clear" else "Chain", color = if (isHl) AccentProvider else AccentReceiver, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            } else {
                                Text(sub, color = AccentSky, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernFleetSheet(
    initialTab: Int,
    onGetFleet: (Int) -> List<String>,
    onPreloadSprites: (Int) -> Unit,
    onGetEngineSprite: (Int) -> IntArray?,
    onJumpToTile: (Int) -> Unit,
    onOpenClassicEntity: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val items = remember(selectedTab) { onGetFleet(selectedTab) }
    val tabLabels = listOf("Trains", "Road", "Ships", "Planes", "Stations")

    LaunchedEffect(selectedTab) {
        if (selectedTab < 4) onPreloadSprites(selectedTab)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier.width(376.dp).fillMaxHeight().padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Fleet & Stations (${items.size})", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                tabLabels.forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        shape = CircleShape,
                        color = if (active) AccentSky.copy(alpha = 0.22f) else Color(0x18FFFFFF),
                        border = BorderStroke(1.dp, if (active) AccentSky else GlassBorder)
                    ) {
                        Text(label, color = if (active) AccentSky else TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }

            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (items.isEmpty()) {
                    Text("No ${tabLabels[selectedTab].lowercase()} yet.", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                } else {
                    items.forEach { row ->
                        val parts = row.split("\t")
                        val id = parts.getOrNull(0)?.toIntOrNull() ?: return@forEach
                        val name = parts.getOrNull(1) ?: ""
                        val status = parts.getOrNull(2) ?: ""
                        val profit = parts.getOrNull(3)?.toLongOrNull() ?: 0L
                        val tile = parts.getOrNull(4)?.toIntOrNull() ?: -1
                        val engineId = parts.getOrNull(5)?.toIntOrNull() ?: -1
                        Surface(
                            onClick = { if (tile >= 0) onJumpToTile(tile) },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x20FFFFFF),
                            border = BorderStroke(1.dp, Color(0x22FFFFFF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (selectedTab < 4 && engineId >= 0) {
                                    EngineSpriteThumbnail(
                                        engineId = engineId,
                                        onGetEngineSprite = onGetEngineSprite,
                                        modifier = Modifier.size(width = 64.dp, height = 28.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(if (selectedTab == 4) "Tap to locate" else "$status • Profit: £$profit", color = TextMuted, fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = { onOpenClassicEntity(selectedTab, id) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.5f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Manage", color = AccentSky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernNewGRFSheet(
    onGetNewGRFs: () -> List<String>,
    onToggleNewGRF: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var refreshKey by remember { mutableIntStateOf(0) }
    val grfs = remember(refreshKey) { onGetNewGRFs() }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier.width(344.dp).fillMaxHeight().padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Extension, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(22.dp))
                    Text("NewGRF Mods (${grfs.size})", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                }
            }

            Text("Tap any downloaded NewGRF to enable or disable it for new games.", color = TextMuted, fontSize = 12.sp)

            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (grfs.isEmpty()) {
                    Text("No NewGRFs found. Download presets in Online Content!", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                } else {
                    grfs.forEach { row ->
                        val parts = row.split("\t")
                        val idx = parts.getOrNull(0)?.toIntOrNull() ?: return@forEach
                        val name = parts.getOrNull(1) ?: ""
                        val active = parts.getOrNull(2) == "1"
                        Surface(
                            onClick = {
                                onToggleNewGRF(idx)
                                refreshKey++
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) AccentEmerald.copy(alpha = 0.18f) else Color(0x22FFFFFF),
                            border = BorderStroke(1.dp, if (active) AccentEmerald else Color(0x22FFFFFF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(if (active) "Active" else "Off", color = if (active) AccentEmerald else TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernStationConfigBar(
    packedState: Int,
    onGetState: () -> IntArray?,
    onClickWidget: (Int) -> Unit,
    onClose: () -> Unit
) {
    var expanded by remember { mutableStateOf(true) }
    var tick by remember { mutableIntStateOf(0) }
    val st = remember(packedState, tick) { onGetState() ?: intArrayOf(0, 1, 3, 0, 0) }
    val hasPacked = (packedState and 0x1FE) != 0
    val dirY = if (hasPacked) (packedState and 1) != 0 else st.getOrElse(0) { 0 } == 1
    val tracks = if (hasPacked) ((packedState shr 1) and 0x7).coerceIn(1, 7) else st.getOrElse(1) { 1 }.coerceIn(1, 7)
    val length = if (hasPacked) ((packedState shr 4) and 0x7).coerceIn(1, 7) else st.getOrElse(2) { 3 }.coerceIn(1, 7)
    val dragDrop = if (hasPacked) ((packedState shr 7) and 1) != 0 else st.getOrElse(3) { 0 } == 1
    val coverage = if (hasPacked) ((packedState shr 8) and 1) != 0 else st.getOrElse(4) { 0 } == 1

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.45f)),
        shadowElevation = 12.dp,
        modifier = Modifier.width(if (expanded) 308.dp else 212.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).clickable { expanded = !expanded }
                ) {
                    Icon(Icons.Rounded.Train, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(16.dp))
                    Text("Rail Station", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Surface(
                        shape = CircleShape,
                        color = AccentEmerald.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (dragDrop) "Custom" else "${tracks}×${length} ${if (dirY) "\\" else "/"}",
                            color = AccentEmerald,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(15.dp))
                    }
                }
            }

            if (expanded) {
                // Row 1: Orientation, Preset vs Custom A->B, Catchment Zone
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ConfigChip("/", !dirY) { onClickWidget(0); tick++ }
                    ConfigChip("\\", dirY) { onClickWidget(1); tick++ }
                    Spacer(Modifier.weight(1f))
                    ConfigChip("Preset", !dragDrop) {
                        if (dragDrop) {
                            onClickWidget(16)
                            tick++
                        }
                    }
                    ConfigChip("A→B", dragDrop) {
                        if (!dragDrop) {
                            onClickWidget(16)
                            tick++
                        }
                    }
                    ConfigChip("Area", coverage) { onClickWidget(if (coverage) 17 else 18); tick++ }
                }

                // Row 2: Tracks & Length Steppers (1..7 without clipping)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StationDimensionStepper(
                        label = "TRACKS",
                        value = tracks,
                        dimmed = dragDrop,
                        onDecrement = {
                            onClickWidget(1 + (tracks - 1).coerceIn(1, 7))
                            tick++
                        },
                        onIncrement = {
                            onClickWidget(1 + (tracks + 1).coerceIn(1, 7))
                            tick++
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StationDimensionStepper(
                        label = "LENGTH",
                        value = length,
                        dimmed = dragDrop,
                        onDecrement = {
                            onClickWidget(8 + (length - 1).coerceIn(1, 7))
                            tick++
                        },
                        onIncrement = {
                            onClickWidget(8 + (length + 1).coerceIn(1, 7))
                            tick++
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 3: 1-Tap Quick Size Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(1 to 2, 1 to 3, 2 to 4, 2 to 5, 4 to 6).forEach { (t, l) ->
                        val active = !dragDrop && tracks == t && length == l
                        Surface(
                            onClick = {
                                onClickWidget(1 + t)
                                onClickWidget(8 + l)
                                tick++
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) AccentEmerald.copy(alpha = 0.25f) else Color(0x18FFFFFF),
                            border = BorderStroke(1.dp, if (active) AccentEmerald else Color(0x22FFFFFF)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 5.dp)) {
                                Text(
                                    text = "${t}×${l}",
                                    color = if (active) AccentEmerald else TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StationDimensionStepper(
    label: String,
    value: Int,
    dimmed: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0x1AFFFFFF),
        border = BorderStroke(1.dp, if (dimmed) Color(0x18FFFFFF) else GlassBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = TextMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    onClick = onDecrement,
                    shape = CircleShape,
                    color = Color(0x28FFFFFF),
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("−", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = "$value",
                    color = if (dimmed) TextMuted else AccentSky,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.width(16.dp),
                    textAlign = TextAlign.Center
                )
                Surface(
                    onClick = onIncrement,
                    shape = CircleShape,
                    color = Color(0x28FFFFFF),
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("+", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernSignalConfigBar(
    onGetState: () -> IntArray?,
    onClickWidget: (Int) -> Unit,
    onClose: () -> Unit
) {
    var tick by remember { mutableIntStateOf(0) }
    val st = remember(tick) { onGetState() ?: intArrayOf(4, 0, 4) }
    val sigType = st.getOrElse(0) { 4 }
    val convert = st.getOrElse(1) { 0 } == 1
    val density = st.getOrElse(2) { 4 }
    val labels = listOf("Block", "Entry", "Exit", "Combo", "Path", "1-Way")

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.45f)),
        shadowElevation = 12.dp,
        modifier = Modifier.width(292.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Traffic, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(16.dp))
                    Text("Signal Setup", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    (0..2).forEach { idx ->
                        ConfigChip(labels[idx], sigType == idx) { onClickWidget(7 + idx); tick++ }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    (3..5).forEach { idx ->
                        ConfigChip(labels[idx], sigType == idx) { onClickWidget(7 + idx); tick++ }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                ConfigChip("Convert", convert) { onClickWidget(13); tick++ }
                Spacer(Modifier.weight(1f))
                Text("Gap $density", color = TextMuted, fontSize = 11.sp)
                ConfigChip("-", false) { onClickWidget(15); tick++ }
                ConfigChip("+", false) { onClickWidget(16); tick++ }
            }
        }
    }
}

@Composable
private fun ConfigChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) AccentSky.copy(alpha = 0.25f) else Color(0x22FFFFFF),
        border = BorderStroke(1.dp, if (selected) AccentSky else Color(0x22FFFFFF))
    ) {
        Text(
            text = label,
            color = if (selected) AccentSky else TextPrimary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun ModernStationViewSheet(
    stationId: Int,
    onGetInfo: (Int) -> List<String>,
    onRename: (Int, String) -> Unit,
    onJumpToTile: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var refresh by remember { mutableIntStateOf(0) }
    val info = remember(stationId, refresh) { onGetInfo(stationId) }
    val name = info.getOrElse(0) { "Station" }
    val waiting = info.getOrElse(1) { "No cargo waiting" }
    val tile = info.getOrElse(2) { "-1" }.toIntOrNull() ?: -1
    var renaming by remember { mutableStateOf(false) }
    var newName by remember(name) { mutableStateOf(name) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier.width(336.dp).heightIn(max = 360.dp).padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Apartment, contentDescription = null, tint = AccentSky, modifier = Modifier.size(22.dp))
                    Text(name, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                }
            }
            Surface(shape = RoundedCornerShape(12.dp), color = Color(0x22FFFFFF), border = BorderStroke(1.dp, GlassBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Waiting Cargo", color = TextMuted, fontSize = 11.sp)
                    Text(waiting, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
            if (renaming) {
                Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF090F1D), border = BorderStroke(1.dp, AccentSky), modifier = Modifier.fillMaxWidth()) {
                    Text(newName, color = TextPrimary, fontSize = 14.sp, modifier = Modifier.padding(10.dp))
                }
                BuiltInTouchKeyboard(
                    onChar = { newName += it },
                    onBackspace = { if (newName.isNotEmpty()) newName = newName.dropLast(1) },
                    onClear = { newName = "" }
                )
                Button(
                    onClick = {
                        if (newName.isNotBlank()) onRename(stationId, newName)
                        renaming = false
                        refresh++
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Name", color = Color(0xFF022C22), fontWeight = FontWeight.Bold)
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { renaming = true }, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GlassBorder), modifier = Modifier.weight(1f)) {
                        Text("Rename", color = TextPrimary, fontSize = 13.sp)
                    }
                    Button(
                        onClick = { if (tile >= 0) onJumpToTile(tile) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentSky),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Locate", color = Color(0xFF082F49), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernTownViewSheet(
    townId: Int,
    onGetInfo: (Int) -> List<String>,
    onTownAction: (Int, Int) -> Unit,
    onJumpToTile: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val info = remember(townId) { onGetInfo(townId) }
    val name = info.getOrElse(0) { "Town" }
    val pop = info.getOrElse(1) { "0" }
    val houses = info.getOrElse(2) { "0" }
    val tile = info.getOrElse(3) { "-1" }.toIntOrNull() ?: -1

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier.width(336.dp).heightIn(max = 360.dp).padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = AccentSky, modifier = Modifier.size(22.dp))
                    Text(name, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FinanceStatCard("Population", pop, AccentSky, Modifier.weight(1f))
                FinanceStatCard("Houses", houses, AccentEmerald, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { onTownAction(townId, 0) }, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GlassBorder), modifier = Modifier.weight(1f)) {
                    Text("Small Ad", color = TextPrimary, fontSize = 12.sp)
                }
                OutlinedButton(onClick = { onTownAction(townId, 5) }, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GlassBorder), modifier = Modifier.weight(1f)) {
                    Text("Fund Bldgs", color = AccentAmber, fontSize = 12.sp)
                }
                Button(
                    onClick = { if (tile >= 0) onJumpToTile(tile) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentSky),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Locate", color = Color(0xFF082F49), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ModernIndustryViewSheet(
    industryId: Int,
    highlightedIndustryId: Int,
    onGetInfo: (Int) -> List<String>,
    onGetChain: (Int) -> List<String>,
    onToggleChainHighlight: () -> Unit,
    onOpenRadar: () -> Unit,
    onJumpToTile: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val info = remember(industryId) { onGetInfo(industryId) }
    val chain = remember(industryId) { onGetChain(industryId) }
    val name = info.getOrElse(0) { "Industry" }
    val prod = info.getOrElse(1) { "None" }
    val tile = info.getOrElse(2) { "-1" }.toIntOrNull() ?: -1
    val acc = info.getOrElse(3) { "None" }
    val isHighlighted = highlightedIndustryId == industryId

    val receivers = remember(chain) { chain.filter { it.startsWith("RECEIVER\t") } }
    val providers = remember(chain) { chain.filter { it.startsWith("PROVIDER\t") } }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, if (isHighlighted) AccentProvider else GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier.width(364.dp).fillMaxHeight().padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Factory, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(20.dp))
                    Text(name, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                }
            }

            Surface(shape = RoundedCornerShape(12.dp), color = Color(0x1EFFFFFF), border = BorderStroke(1.dp, GlassBorder), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Last Month Production", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Text(prod, color = AccentProvider, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    HorizontalDivider(color = GlassBorder)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Accepts Cargo", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Text(acc, color = AccentReceiver, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Primary Supply Chain Highlighter CTA (2-color Provider vs Receiver on Map & Radar!)
            Button(
                onClick = onToggleChainHighlight,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isHighlighted) AccentProvider else AccentReceiver
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    if (isHighlighted) Icons.Rounded.HighlightOff else Icons.Rounded.TrackChanges,
                    contentDescription = null,
                    tint = Color(0xFF041316),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (isHighlighted) "Clear Chain Highlight" else "Highlight Supply Chain",
                    color = Color(0xFF041316),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { if (tile >= 0) onJumpToTile(tile) },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Locate", color = AccentAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenRadar,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("World Radar", color = AccentSky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (receivers.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AccentReceiver))
                        Text("Supplies To (${receivers.size} Receivers)", color = AccentReceiver, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    receivers.take(40).forEach { row ->
                        val p = row.split("\t")
                        val pName = p.getOrNull(2) ?: ""
                        val pCargo = p.getOrNull(3) ?: ""
                        val pTile = p.getOrNull(4)?.toIntOrNull() ?: -1
                        Surface(
                            onClick = { if (pTile >= 0) onJumpToTile(pTile) },
                            shape = RoundedCornerShape(10.dp),
                            color = AccentReceiver.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, AccentReceiver.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Receives $pCargo", color = AccentReceiver, fontSize = 10.sp)
                                }
                                Text("Go", color = AccentReceiver, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (providers.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AccentProvider))
                        Text("Supplied By (${providers.size} Providers)", color = AccentProvider, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    providers.take(40).forEach { row ->
                        val p = row.split("\t")
                        val pName = p.getOrNull(2) ?: ""
                        val pCargo = p.getOrNull(3) ?: ""
                        val pTile = p.getOrNull(4)?.toIntOrNull() ?: -1
                        Surface(
                            onClick = { if (pTile >= 0) onJumpToTile(pTile) },
                            shape = RoundedCornerShape(10.dp),
                            color = AccentProvider.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, AccentProvider.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Supplies $pCargo", color = AccentProvider, fontSize = 10.sp)
                                }
                                Text("Go", color = AccentProvider, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (receivers.isEmpty() && providers.isEmpty()) {
                    Text("Delivers directly to Town populations.", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
                }
            }
        }
    }
}

@Composable
private fun ModernDepotSheet(
    depotTile: Int,
    depotTypeRaw: Int,
    onGetVehicles: (Int, Int) -> List<String>,
    onGetEngines: (Int) -> List<String>,
    onPreloadSprites: (Int) -> Unit,
    onGetEngineSprite: (Int) -> IntArray?,
    onBuy: (Int, Int) -> Unit,
    onSell: (Int) -> Unit,
    onStartStop: (Int) -> Unit,
    onOpenVehicle: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val vType = depotTypeRaw and 0x3
    val openBuyInitially = (depotTypeRaw and 8) != 0
    var tab by remember(depotTile, depotTypeRaw) { mutableIntStateOf(if (openBuyInitially) 1 else 0) }
    var railFilter by remember(depotTile, depotTypeRaw) { mutableIntStateOf(0) } // 0=All, 1=Engines, 2=Wagons
    var refresh by remember { mutableIntStateOf(0) }
    val vehicles = remember(depotTile, vType, refresh) { onGetVehicles(depotTile, vType) }
    val engines = remember(vType) { onGetEngines(vType) }
    val typeName = listOf("Train", "Road Vehicle", "Ship", "Aircraft").getOrElse(vType) { "Vehicle" }

    LaunchedEffect(vType) {
        onPreloadSprites(vType)
    }

    val filteredEngines = remember(engines, vType, railFilter) {
        if (vType != 0 || railFilter == 0) engines
        else engines.filter { row ->
            val isWagon = row.split("\t").getOrNull(4) == "1"
            if (railFilter == 1) !isWagon else isWagon
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier.width(388.dp).fillMaxHeight().padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        when (vType) {
                            0 -> Icons.Rounded.Train
                            1 -> Icons.Rounded.LocalShipping
                            2 -> Icons.Rounded.DirectionsBoat
                            else -> Icons.Rounded.Flight
                        },
                        contentDescription = null,
                        tint = AccentSky,
                        modifier = Modifier.size(20.dp)
                    )
                    Text("$typeName Depot", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ConfigChip("In Depot (${vehicles.size})", tab == 0) { tab = 0; refresh++ }
                ConfigChip("+ Buy $typeName (${engines.size})", tab == 1) { tab = 1 }
            }
            if (tab == 1 && vType == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ConfigChip("All", railFilter == 0) { railFilter = 0 }
                    ConfigChip("Locomotives", railFilter == 1) { railFilter = 1 }
                    ConfigChip("Wagons", railFilter == 2) { railFilter = 2 }
                }
            }
            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (tab == 0) {
                    if (vehicles.isEmpty()) {
                        Text("No vehicles in depot. Tap '+ Buy $typeName' to build one!", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                    } else {
                        vehicles.forEach { row ->
                            val p = row.split("\t")
                            val vid = p.getOrNull(0)?.toIntOrNull() ?: return@forEach
                            val name = p.getOrNull(1) ?: ""
                            val st = p.getOrNull(2) ?: ""
                            val engineId = p.getOrNull(3)?.toIntOrNull() ?: -1
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0x1EFFFFFF), border = BorderStroke(1.dp, GlassBorder), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (engineId >= 0) {
                                        EngineSpriteThumbnail(
                                            engineId = engineId,
                                            onGetEngineSprite = onGetEngineSprite,
                                            modifier = Modifier.size(width = 72.dp, height = 30.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(st, color = if (st == "Running") AccentEmerald else AccentAmber, fontSize = 11.sp)
                                    }
                                    ConfigChip(if (st == "Stopped") "Start" else "Stop", st == "Stopped") { onStartStop(vid); refresh++ }
                                    ConfigChip("Orders", false) { onOpenVehicle(vid) }
                                    ConfigChip("Sell", false) { onSell(vid); refresh++ }
                                }
                            }
                        }
                    }
                } else {
                    filteredEngines.forEach { row ->
                        val p = row.split("\t")
                        val eid = p.getOrNull(0)?.toIntOrNull() ?: return@forEach
                        val name = p.getOrNull(1) ?: ""
                        val cost = p.getOrNull(2)?.toLongOrNull() ?: 0L
                        val speed = p.getOrNull(3) ?: "0"
                        val isWagon = p.getOrNull(4) == "1"
                        val specs = p.getOrNull(5) ?: ""
                        Surface(shape = RoundedCornerShape(12.dp), color = Color(0x1EFFFFFF), border = BorderStroke(1.dp, GlassBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    EngineSpriteThumbnail(
                                        engineId = eid,
                                        onGetEngineSprite = onGetEngineSprite,
                                        modifier = Modifier.size(width = 86.dp, height = 34.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            if (isWagon) "Wagon • Cost £$cost" else "Max $speed km/h • Cost £$cost",
                                            color = AccentAmber,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Button(
                                        onClick = { onBuy(depotTile, eid); tab = 0; refresh++ },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Buy", color = Color(0xFF022C22), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (specs.isNotBlank()) {
                                    Text(
                                        specs,
                                        color = TextMuted,
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernVehicleSheet(
    vehicleId: Int,
    initialTab: Int,
    onGetDetails: (Int) -> List<String>,
    onPreloadSprites: (Int) -> Unit,
    onGetEngineSprite: (Int) -> IntArray?,
    onAction: (Int, Int) -> Unit,
    onGetStations: () -> List<String>,
    onAddOrder: (Int, Int) -> Unit,
    onDeleteOrder: (Int, Int) -> Unit,
    onStartOrderMapPick: () -> Unit,
    onModifyOrder: (Int, Int, Int, Int) -> Unit,
    onGetRefitOptions: (Int) -> List<String>,
    onRefit: (Int, Int, Int) -> Unit,
    onJumpToTile: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var refresh by remember { mutableIntStateOf(0) }
    var tab by remember(vehicleId, initialTab) {
        mutableIntStateOf(if (initialTab == 2) 1 else if (initialTab == 3) 2 else 0)
    } // 0=Orders, 1=Refit, 2=Stats
    val rows = remember(vehicleId, refresh) { onGetDetails(vehicleId) }
    val header = rows.firstOrNull()?.split("\t") ?: listOf("Vehicle", "Stopped", "0", "-1", "0", "0", "", "", "-1")
    val name = header.getOrElse(0) { "Vehicle" }
    val status = header.getOrElse(1) { "Stopped" }
    val profit = header.getOrElse(2) { "0" }
    val tile = header.getOrElse(3) { "-1" }.toIntOrNull() ?: -1
    val vType = header.getOrElse(4) { "0" }.toIntOrNull() ?: 0
    val inDepot = header.getOrElse(5) { "0" } == "1"
    val cargoSummary = header.getOrElse(6) { "" }
    val statsStr = header.getOrElse(7) { "" }
    val engineId = header.getOrElse(8) { "-1" }.toIntOrNull() ?: -1
    val orders = rows.drop(1)

    LaunchedEffect(vType) {
        onPreloadSprites(vType)
    }

    var pickingStation by remember { mutableStateOf(false) }
    val stations = remember(pickingStation) { if (pickingStation) onGetStations() else emptyList() }
    val refitOptions = remember(vehicleId, tab, refresh) { if (tab == 1) onGetRefitOptions(vehicleId) else emptyList() }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.45f)),
        shadowElevation = 20.dp,
        modifier = Modifier.width(366.dp).fillMaxHeight().padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (engineId >= 0) {
                    EngineSpriteThumbnail(
                        engineId = engineId,
                        onGetEngineSprite = onGetEngineSprite,
                        modifier = Modifier.size(width = 64.dp, height = 28.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(name, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("$status • Profit: £$profit", color = if (status == "Running") AccentEmerald else AccentAmber, fontSize = 11.sp)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                }
            }

            // Quick Actions
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                ConfigChip(if (status == "Stopped") "▶ Start" else "⏸ Stop", status == "Stopped") { onAction(vehicleId, 0); refresh++ }
                ConfigChip("Depot", false) { onAction(vehicleId, 1); refresh++ }
                ConfigChip("Locate", false) { if (tile >= 0) onJumpToTile(tile) }
                ConfigChip("Clone", false) { onAction(vehicleId, 2); refresh++ }
                if (vType == 0 || vType == 1) {
                    ConfigChip("Flip", false) { onAction(vehicleId, 3); refresh++ }
                }
            }

            // Tabs
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ConfigChip("Orders (${orders.size})", tab == 0) { tab = 0; pickingStation = false }
                ConfigChip("Refit", tab == 1) { tab = 1; pickingStation = false }
                ConfigChip("Stats", tab == 2) { tab = 2; pickingStation = false }
            }

            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when (tab) {
                    0 -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                onClick = onStartOrderMapPick,
                                shape = RoundedCornerShape(10.dp),
                                color = AccentEmerald.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.65f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(modifier = Modifier.padding(vertical = 7.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.AddLocationAlt, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Tap on Map", color = AccentEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                onClick = { pickingStation = !pickingStation },
                                shape = RoundedCornerShape(10.dp),
                                color = if (pickingStation) AccentSky.copy(alpha = 0.25f) else Color(0x20FFFFFF),
                                border = BorderStroke(1.dp, if (pickingStation) AccentSky else GlassBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(modifier = Modifier.padding(vertical = 7.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.AutoMirrored.Rounded.List, contentDescription = null, tint = AccentSky, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (pickingStation) "Back" else "From List", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (pickingStation) {
                            if (stations.isEmpty()) {
                                Text("No stations built yet.", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                            } else {
                                stations.forEach { srow ->
                                    val sp = srow.split("\t")
                                    val sid = sp.getOrNull(0)?.toIntOrNull() ?: return@forEach
                                    val sname = sp.getOrNull(1) ?: ""
                                    Surface(
                                        onClick = { onAddOrder(vehicleId, sid); pickingStation = false; refresh++ },
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0x22FFFFFF),
                                        border = BorderStroke(1.dp, GlassBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(sname, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(9.dp))
                                    }
                                }
                            }
                        } else if (orders.isEmpty()) {
                            Text("No orders assigned yet. Tap 'Tap on Map' to pick stations directly on the world!", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(8.dp))
                        } else {
                            orders.forEach { orow ->
                                val op = orow.split("\t")
                                val idx = op.getOrNull(0)?.toIntOrNull() ?: return@forEach
                                val desc = op.getOrNull(1) ?: ""
                                val loadT = op.getOrNull(2)?.toIntOrNull() ?: 0
                                val unloadT = op.getOrNull(3)?.toIntOrNull() ?: 0
                                val nonStop = op.getOrNull(4)?.toIntOrNull() ?: 0

                                Surface(shape = RoundedCornerShape(10.dp), color = Color(0x22FFFFFF), border = BorderStroke(1.dp, GlassBorder), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            Text("${idx + 1}. $desc", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { onDeleteOrder(vehicleId, idx); refresh++ }, modifier = Modifier.size(22.dp)) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = AccentCoral, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            val isFull = loadT == 2 || loadT == 3
                                            ConfigChip(if (isFull) "Full Load" else "Any Load", isFull) {
                                                onModifyOrder(vehicleId, idx, 0, if (isFull) 0 else 2)
                                                refresh++
                                            }
                                            val isForceUnload = unloadT == 1 || unloadT == 2
                                            ConfigChip(if (unloadT == 2) "Transfer" else if (unloadT == 1) "Unload" else "Normal", isForceUnload) {
                                                val nxt = when (unloadT) {
                                                    0 -> 1
                                                    1 -> 2
                                                    else -> 0
                                                }
                                                onModifyOrder(vehicleId, idx, 1, nxt)
                                                refresh++
                                            }
                                            if (vType == 0 || vType == 1) {
                                                ConfigChip("Non-Stop", nonStop != 0) {
                                                    onModifyOrder(vehicleId, idx, 2, if (nonStop == 0) 1 else 0)
                                                    refresh++
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (!inDepot) {
                            Text("Tip: Send vehicle to a Depot before refitting cargo.", color = AccentAmber, fontSize = 11.sp, modifier = Modifier.padding(bottom = 4.dp))
                        }
                        if (refitOptions.isEmpty()) {
                            Text("No cargo refit options available.", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                        } else {
                            refitOptions.forEach { rrow ->
                                val rp = rrow.split("\t")
                                val cargoId = rp.getOrNull(0)?.toIntOrNull() ?: return@forEach
                                val subId = rp.getOrNull(1)?.toIntOrNull() ?: 0
                                val cName = rp.getOrNull(2) ?: "Cargo"
                                val rCost = rp.getOrNull(3)?.toLongOrNull() ?: 0L
                                val cap = rp.getOrNull(4) ?: "0"
                                Surface(shape = RoundedCornerShape(10.dp), color = Color(0x22FFFFFF), border = BorderStroke(1.dp, GlassBorder), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(cName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            Text("Capacity $cap • £$rCost", color = TextMuted, fontSize = 11.sp)
                                        }
                                        Button(
                                            onClick = { onRefit(vehicleId, cargoId, subId); refresh++ },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Refit", color = Color(0xFF022C22), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        Surface(shape = RoundedCornerShape(12.dp), color = Color(0x22FFFFFF), border = BorderStroke(1.dp, GlassBorder), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                FinanceRow("Status", status, bold = true)
                                FinanceRow("Cargo Load", cargoSummary.ifEmpty { "0 / 0" })
                                FinanceRow("Performance", statsStr.ifEmpty { "-" })
                                FinanceRow("Profit (This Year)", "£$profit", bold = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernBridgeSheet(
    onGetBridges: () -> List<String>,
    onBuild: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val bridges = remember { onGetBridges() }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 20.dp,
        modifier = Modifier.width(344.dp).fillMaxHeight().padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Select Bridge", color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                }
            }
            Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (bridges.isEmpty()) {
                    Text("No bridges available for this span.", color = TextMuted, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                } else {
                    bridges.forEach { row ->
                        val p = row.split("\t")
                        val bt = p.getOrNull(0)?.toIntOrNull() ?: return@forEach
                        val name = p.getOrNull(1) ?: "Bridge"
                        val speed = p.getOrNull(2) ?: "0"
                        val cost = p.getOrNull(3) ?: "0"
                        Surface(
                            onClick = { onBuild(bt) },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x22FFFFFF),
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("Max $speed km/h", color = TextMuted, fontSize = 11.sp)
                                }
                                Text("£$cost", color = AccentEmerald, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernRoadStationBar(
    packedState: Int,
    onGetState: () -> IntArray?,
    onClickWidget: (Int) -> Unit,
    onClose: () -> Unit
) {
    var expanded by remember { mutableStateOf(true) }
    var tick by remember { mutableIntStateOf(0) }
    val st = remember(packedState, tick) { onGetState() ?: intArrayOf(0, 0) }
    val packedDir = (packedState shr 9) and 0x7
    val dir = if (packedDir < 6 && packedState != 0) packedDir else st.getOrElse(0) { 0 }.coerceIn(0, 5)
    val coverage = if (packedState != 0) ((packedState shr 12) and 1) != 0 else st.getOrElse(1) { 0 } == 1
    val dirs = listOf("Bay NE", "Bay SE", "Bay SW", "Bay NW", "Thru /", "Thru \\")

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, AccentAmber.copy(alpha = 0.45f)),
        shadowElevation = 12.dp,
        modifier = Modifier.width(if (expanded) 296.dp else 212.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).clickable { expanded = !expanded }
                ) {
                    Icon(Icons.Rounded.DirectionsBus, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(16.dp))
                    Text("Road Stop", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Surface(shape = CircleShape, color = AccentAmber.copy(alpha = 0.16f)) {
                        Text(dirs[dir], color = AccentAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(24.dp)) {
                        Icon(
                            imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(15.dp))
                    }
                }
            }
            if (expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        (0..2).forEach { idx ->
                            ConfigChip(dirs[idx], dir == idx) { onClickWidget(1 + idx); tick++ }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        (3..5).forEach { idx ->
                            ConfigChip(dirs[idx], dir == idx) { onClickWidget(1 + idx); tick++ }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Catchment zone", color = TextMuted, fontSize = 11.sp)
                    ConfigChip("Area", coverage) { onClickWidget(if (coverage) 7 else 8); tick++ }
                }
            }
        }
    }
}

@Composable
private fun ModernDirectionBar(
    mode: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit
) {
    val title = when (mode) {
        1 -> "Rail Depot Dir"
        2 -> "Road Depot Dir"
        else -> "Ship Depot Dir"
    }
    val dirs = if (mode == 3) listOf("Axis /", "Axis \\") else listOf("NE", "SE", "SW", "NW")

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.45f)),
        shadowElevation = 12.dp,
        modifier = Modifier.width(240.dp)
    ) {
        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Warehouse, contentDescription = null, tint = AccentSky, modifier = Modifier.size(16.dp))
                    Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dirs.forEachIndexed { idx, lbl ->
                    ConfigChip(lbl, selected == idx) { onSelect(idx) }
                }
            }
        }
    }
}

@Composable
private fun ModernLandInfoBanner(
    tile: Int,
    onGetInfo: (Int) -> List<String>,
    onDismiss: () -> Unit
) {
    val info = remember(tile) { onGetInfo(tile) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.5f)),
        shadowElevation = 12.dp,
        modifier = Modifier.widthIn(min = 280.dp, max = 420.dp).padding(horizontal = 12.dp)
    ) {
        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = AccentSky, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(info.getOrElse(0) { "Tile" }, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("${info.getOrElse(1) { "" }} • ${info.getOrElse(2) { "" }}", color = TextMuted, fontSize = 11.sp)
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ModernLoadingOverlay() {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 16.dp
    ) {
        Row(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            CircularProgressIndicator(color = AccentEmerald, modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
            Text("Generating / Loading World...", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ModernAirportDrawer(
    onGetAirports: () -> List<String>,
    onSelectAirport: (Int, Int, Int, Int) -> Unit,
    onClose: () -> Unit
) {
    var tick by remember { mutableIntStateOf(0) }
    var rows by remember { mutableStateOf(onGetAirports()) }

    LaunchedEffect(tick) {
        rows = onGetAirports()
        if (tick > 0) {
            kotlinx.coroutines.delay(90)
            rows = onGetAirports()
        }
    }

    val meta = remember(rows) {
        rows.lastOrNull { it.startsWith("META\t") }?.split("\t") ?: listOf("META", "0", "0")
    }
    val curLayout = meta.getOrElse(1) { "0" }.toIntOrNull() ?: 0
    val coverage = (meta.getOrElse(2) { "0" }.toIntOrNull() ?: 0) == 1
    val items = remember(rows) { rows.filterNot { it.startsWith("META\t") } }
    var optSelected by remember { mutableStateOf<String?>(null) }
    var optCov by remember { mutableStateOf<Boolean?>(null) }
    val activeCov = optCov ?: coverage

    var selectedLayouts = 1
    items.forEach { row ->
        val p = row.split("\t")
        val key = "${p.getOrNull(0)}:${p.getOrNull(1)}"
        val isSel = if (optSelected != null) optSelected == key else p.getOrNull(5) == "1"
        if (isSel) selectedLayouts = p.getOrNull(4)?.toIntOrNull() ?: 1
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.45f)),
        shadowElevation = 12.dp,
        modifier = Modifier
            .width(248.dp)
            .heightIn(max = 310.dp)
    ) {
        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.FlightTakeoff, contentDescription = null, tint = AccentSky, modifier = Modifier.size(16.dp))
                    Text("Airport Selection", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items.forEach { row ->
                    val p = row.split("\t")
                    val clsIdx = p.getOrNull(0)?.toIntOrNull() ?: return@forEach
                    val specIdx = p.getOrNull(1)?.toIntOrNull() ?: return@forEach
                    val name = p.getOrNull(2) ?: "Airport"
                    val size = p.getOrNull(3) ?: ""
                    val key = "$clsIdx:$specIdx"
                    val selected = if (optSelected != null) optSelected == key else p.getOrNull(5) == "1"

                    Surface(
                        onClick = {
                            optSelected = key
                            onSelectAirport(clsIdx, specIdx, 0, -1)
                            tick++
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) AccentSky.copy(alpha = 0.24f) else Color(0x1EFFFFFF),
                        border = BorderStroke(1.dp, if (selected) AccentSky else Color(0x18FFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = name,
                                color = if (selected) TextPrimary else TextPrimary.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(size, color = if (selected) AccentSky else TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedLayouts > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        ConfigChip("<", false) { onSelectAirport(-1, -1, -1, -1); tick++ }
                        Text("Dir ${curLayout + 1}/$selectedLayouts", color = TextMuted, fontSize = 11.sp)
                        ConfigChip(">", false) { onSelectAirport(-1, -1, 1, -1); tick++ }
                    }
                } else {
                    Text("Catchment", color = TextMuted, fontSize = 11.sp)
                }
                ConfigChip("Area", activeCov) {
                    val next = !activeCov
                    optCov = next
                    onSelectAirport(-1, -1, 0, if (next) 1 else 0)
                    tick++
                }
            }
        }
    }
}

@Composable
private fun ModernCompassSheet(
    swapped: Boolean,
    onGetInfo: () -> List<String>,
    onPickOnMap: (Int) -> Unit,
    onGetTowns: () -> List<String>,
    onGetIndustries: () -> List<String>,
    onGetFleet: (Int) -> List<String>,
    onSetTile: (Int, Int) -> Unit,
    onSwap: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    var tick by remember { mutableIntStateOf(0) }
    var targetSlot by remember { mutableIntStateOf(1) } // 1 = Start (A), 2 = Target (B)
    var listTab by remember { mutableIntStateOf(0) } // 0 = Towns, 1 = Industries, 2 = Stations
    var search by remember { mutableStateOf("") }
    var showKeyboard by remember { mutableStateOf(false) }

    val info = remember(tick, swapped) { onGetInfo() }
    val pointALabel = info.getOrElse(0) { "Tap to pick Start" }
    val pointBLabel = info.getOrElse(1) { "Tap to pick Target" }

    val rawRows = remember(listTab) {
        when (listTab) {
            0 -> onGetTowns()
            1 -> onGetIndustries()
            else -> onGetFleet(4)
        }
    }
    val filtered = remember(rawRows, search) {
        if (search.isBlank()) rawRows else rawRows.filter { it.contains(search, ignoreCase = true) }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.5f)),
        shadowElevation = 22.dp,
        modifier = Modifier
            .widthIn(min = 440.dp, max = 600.dp)
            .fillMaxHeight()
            .padding(8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, tint = AccentEmerald, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Direction Finder (Point A & B)", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Shows live off-screen arrows while you build manually — never lays track", color = TextMuted, fontSize = 11.sp)
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted)
                }
            }

            // Endpoints A <-> B
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { targetSlot = 1 },
                    shape = RoundedCornerShape(14.dp),
                    color = if (targetSlot == 1) AccentSky.copy(alpha = 0.18f) else Color(0x1EFFFFFF),
                    border = BorderStroke(1.dp, if (targetSlot == 1) AccentSky else GlassBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (!swapped) "START (A)" else "TARGET (A)", color = AccentSky, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            Surface(
                                onClick = { onPickOnMap(1) },
                                shape = CircleShape,
                                color = AccentSky.copy(alpha = 0.25f)
                            ) {
                                Text("Map", color = AccentSky, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                            }
                        }
                        Text(pointALabel, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Surface(
                    onClick = {
                        onSwap()
                        tick++
                    },
                    shape = CircleShape,
                    color = Color(0x24FFFFFF),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap A and B", tint = AccentEmerald, modifier = Modifier.size(18.dp))
                    }
                }

                Surface(
                    onClick = { targetSlot = 2 },
                    shape = RoundedCornerShape(14.dp),
                    color = if (targetSlot == 2) AccentEmerald.copy(alpha = 0.18f) else Color(0x1EFFFFFF),
                    border = BorderStroke(1.dp, if (targetSlot == 2) AccentEmerald else GlassBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (!swapped) "TARGET (B)" else "START (B)", color = AccentEmerald, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            Surface(
                                onClick = { onPickOnMap(2) },
                                shape = CircleShape,
                                color = AccentEmerald.copy(alpha = 0.25f)
                            ) {
                                Text("Map", color = AccentEmerald, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                            }
                        }
                        Text(pointBLabel, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            // World Quick Picker
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Towns", "Industries", "Stations").forEachIndexed { idx, lbl ->
                        val active = listTab == idx
                        Surface(
                            onClick = { listTab = idx },
                            shape = CircleShape,
                            color = if (active) AccentSky.copy(alpha = 0.24f) else Color(0x18FFFFFF),
                            border = BorderStroke(1.dp, if (active) AccentSky else GlassBorder)
                        ) {
                            Text(lbl, color = if (active) AccentSky else TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                }
                Text(
                    text = if (targetSlot == 1) "Assigning Point A" else "Assigning Point B",
                    color = if (targetSlot == 1) AccentSky else AccentEmerald,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                onClick = { showKeyboard = !showKeyboard },
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF090F1D),
                border = BorderStroke(1.dp, if (showKeyboard) AccentSky else GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(search.ifEmpty { "Filter ${listOf("towns", "industries", "stations")[listTab]}..." }, color = if (search.isEmpty()) TextMuted else TextPrimary, fontSize = 12.sp)
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = AccentSky, modifier = Modifier.size(15.dp))
                }
            }
            if (showKeyboard) {
                BuiltInTouchKeyboard(
                    onChar = { ch -> search += ch },
                    onBackspace = { if (search.isNotEmpty()) search = search.dropLast(1) },
                    onClear = { search = "" }
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (filtered.isEmpty()) {
                    Text("No entries found.", color = TextMuted, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                } else {
                    filtered.take(80).forEach { row ->
                        val parts = row.split("\t")
                        val name = parts.getOrNull(1) ?: ""
                        val tile = when (listTab) {
                            0 -> parts.getOrNull(3)?.toIntOrNull() ?: -1
                            1 -> parts.getOrNull(2)?.toIntOrNull() ?: -1
                            else -> parts.getOrNull(4)?.toIntOrNull() ?: -1
                        }
                        val sub = when (listTab) {
                            0 -> "Pop ${parts.getOrNull(2) ?: "0"}"
                            1 -> "Industry"
                            else -> "Station"
                        }
                        Surface(
                            onClick = {
                                if (tile >= 0) {
                                    onSetTile(targetSlot, tile)
                                    tick++
                                    if (targetSlot == 1) targetSlot = 2
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x1EFFFFFF),
                            border = BorderStroke(1.dp, Color(0x1EFFFFFF)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(name, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text(sub, color = TextMuted, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onClear,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AccentCoral.copy(alpha = 0.6f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear", color = AccentCoral, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentEmerald),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Done", color = Color(0xFF022C22), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun ModernNewsBanner(
    headline: String,
    onDismiss: () -> Unit
) {
    LaunchedEffect(headline) {
        kotlinx.coroutines.delay(5500)
        onDismiss()
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, AccentSky.copy(alpha = 0.55f)),
        shadowElevation = 10.dp,
        modifier = Modifier.widthIn(min = 240.dp, max = 380.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Newspaper, contentDescription = null, tint = AccentAmber, modifier = Modifier.size(18.dp))
            Text(
                text = headline.ifEmpty { "News Update" },
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(22.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = TextMuted, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun ModernSmallMapSheet(
    highlightIndustryId: Int,
    highlightChainLabel: String,
    onGetMinimapPixels: (Int, Int, Int) -> IntArray?,
    onJumpToFrac: (Float, Float) -> Unit,
    onClearHighlight: () -> Unit,
    onDismiss: () -> Unit
) {
    var layer by remember { mutableIntStateOf(0) } // 0=Terrain, 1=Industries, 2=Transport
    var tick by remember { mutableIntStateOf(0) }
    val mapW = 192
    val mapH = 132

    var raw by remember(layer, highlightIndustryId) { mutableStateOf(onGetMinimapPixels(mapW, mapH, layer)) }
    val imageBitmap = remember(raw) {
        val px = raw
        if (px != null && px.size >= mapW * mapH) {
            Bitmap.createBitmap(px, 0, mapW, mapW, mapH, Bitmap.Config.ARGB_8888).asImageBitmap()
        } else null
    }
    val vpX0 = raw?.getOrNull(mapW * mapH + 0)?.coerceIn(0, 1000) ?: 0
    val vpY0 = raw?.getOrNull(mapW * mapH + 1)?.coerceIn(0, 1000) ?: 0
    val vpX1 = raw?.getOrNull(mapW * mapH + 2)?.coerceIn(0, 1000) ?: 0
    val vpY1 = raw?.getOrNull(mapW * mapH + 3)?.coerceIn(0, 1000) ?: 0

    LaunchedEffect(layer, tick, highlightIndustryId) {
        if (tick > 0 || highlightIndustryId >= 0) {
            kotlinx.coroutines.delay(140)
            raw = onGetMinimapPixels(mapW, mapH, layer)
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassBgElevated,
        border = BorderStroke(1.dp, if (highlightIndustryId >= 0) AccentProvider.copy(alpha = 0.65f) else AccentSky.copy(alpha = 0.45f)),
        shadowElevation = 20.dp,
        modifier = Modifier
            .width(368.dp)
            .fillMaxHeight()
            .padding(4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Map, contentDescription = null, tint = AccentSky, modifier = Modifier.size(18.dp))
                    Text("World Radar", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(16.dp))
                }
            }

            if (highlightIndustryId >= 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AccentProvider.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AccentProvider.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            highlightChainLabel.ifBlank { "Supply Chain Active" },
                            color = TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = onClearHighlight,
                            shape = CircleShape,
                            color = Color(0x28FFFFFF),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Text("Clear", color = AccentProvider, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ConfigChip("Terrain", layer == 0) { layer = 0 }
                ConfigChip("Industries", layer == 1) { layer = 1 }
                ConfigChip("Routes", layer == 2) { layer = 2 }
                Spacer(Modifier.weight(1f))
                ConfigChip("Sync", false) { tick++ }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF0A0F1A),
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (imageBitmap != null) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    onJumpToFrac(nx, ny)
                                    tick++
                                }
                            }
                    ) {
                        drawImage(
                            image = imageBitmap,
                            dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))
                        )
                        if (vpX1 > vpX0 && vpY1 > vpY0) {
                            val left = (vpX0 / 1000f) * size.width
                            val top = (vpY0 / 1000f) * size.height
                            val rw = ((vpX1 - vpX0) / 1000f) * size.width
                            val rh = ((vpY1 - vpY0) / 1000f) * size.height
                            drawRect(
                                color = Color.White,
                                topLeft = Offset(left, top),
                                size = Size(rw.coerceAtLeast(8f), rh.coerceAtLeast(8f)),
                                style = Stroke(width = 2.5f)
                            )
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Loading map...", color = TextMuted, fontSize = 12.sp)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (highlightIndustryId >= 0) {
                    MapLegendDot("Provider", AccentProvider)
                    MapLegendDot("Receiver", AccentReceiver)
                    MapLegendDot("Station", AccentSky)
                    MapLegendDot("Town", AccentAmber)
                    MapLegendDot("Rail", TextPrimary)
                } else {
                    MapLegendDot("Town", AccentAmber)
                    MapLegendDot("Industry", AccentCoral)
                    MapLegendDot("Station", AccentSky)
                    MapLegendDot("Rail", TextPrimary)
                    MapLegendDot("Water", Color(0xFF3B82F6))
                }
            }
        }
    }
}

@Composable
private fun MapLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(label, color = TextMuted, fontSize = 10.sp)
    }
}
