package org.openttd.openttd

import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.libsdl.app.SDLActivity
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Modern Android entry-point activity for OpenTTD extending SDLActivity,
 * hosting a Jetpack Compose dark glassmorphic HUD overlay above the SDL game surface.
 */
class MainActivity : SDLActivity(), LifecycleOwner, SavedStateRegistryOwner {

    companion object {
        private const val TAG = "OpenTTD-MainActivity"
        private const val BASESET_ASSET_SUBDIR = "baseset"
        private const val LANG_ASSET_SUBDIR = "lang"
        private const val HD_BASESET_FILENAME = "OpenGFX2_HighDef-0.8.1.tar"
        private const val HD_BASESET_URL = "https://github.com/OpenTTD/OpenGFX2/releases/download/0.8.1/OpenGFX2_HighDef-0.8.1.tar"
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private external fun nativeGetHudState(): LongArray?
    private external fun nativeDispatchAction(actionId: Int)
    private external fun nativeStartNewGame(climate: Int, mapLog2: Int, terrain: Int, towns: Int, industries: Int)
    private external fun nativeSetSurveyChoice(allow: Boolean)
    private external fun nativeSelectBuildTool(category: Int, widgetId: Int)
    private external fun nativeGetConfirmText(): Array<String>?
    private external fun nativeResolveConfirm(apply: Boolean)
    private external fun nativeGetSettings(): IntArray?
    private external fun nativeApplySettings(
        effectVol: Int,
        musicVol: Int,
        guiScaleCfg: Int,
        smoothScroll: Boolean,
        showCoverage: Boolean,
        autosaveInterval: Int,
        surveyYes: Boolean
    )
    private external fun nativeRequestOnlineContent()
    private external fun nativeSearchOnlineContent(query: String, maxResults: Int): Array<String>?
    private external fun nativeToggleContentItem(contentId: Int)
    private external fun nativeDownloadSelectedContent()
    private external fun nativeInstallPreset(keywords: Array<String>)

    private external fun nativeGetErrorText(): Array<String>?
    private external fun nativeDismissError(locate: Boolean)
    private external fun nativeGetQueryText(): Array<String>?
    private external fun nativeResolveQuery(yes: Boolean)
    private external fun nativeGetTextInputInfo(): Array<String>?
    private external fun nativeResolveTextInput(ok: Boolean, text: String)
    private external fun nativeCloseSaveLoad()
    private external fun nativeGetSaveGames(): Array<String>?
    private external fun nativeLoadSaveGame(index: Int)
    private external fun nativeSaveGame(name: String)
    private external fun nativeDeleteSaveGame(index: Int)
    private external fun nativeGetFinances(): Array<String>?
    private external fun nativeLoanAction(increase: Boolean)
    private external fun nativeGetTowns(): Array<String>?
    private external fun nativeGetIndustries(): Array<String>?
    private external fun nativeGetFleet(type: Int): Array<String>?
    private external fun nativeJumpToTile(tile: Int)
    private external fun nativeOpenClassicEntity(type: Int, id: Int)
    private external fun nativeGetNewGRFs(): Array<String>?
    private external fun nativeToggleNewGRF(index: Int)

    private external fun nativeGetRailStationState(): IntArray?
    private external fun nativeClickRailStationWidget(wid: Int)
    private external fun nativeGetSignalState(): IntArray?
    private external fun nativeClickSignalWidget(wid: Int)
    private external fun nativeCloseStationView()
    private external fun nativeGetStationInfo(id: Int): Array<String>?
    private external fun nativeRenameStation(id: Int, name: String)
    private external fun nativeCloseTownView()
    private external fun nativeGetTownInfo(id: Int): Array<String>?
    private external fun nativeTownAction(id: Int, action: Int)
    private external fun nativeCloseIndustryView()
    private external fun nativeGetIndustryInfo(id: Int): Array<String>?

    private external fun nativeCloseDepot()
    private external fun nativeGetDepotVehicles(tile: Int, type: Int): Array<String>?
    private external fun nativeGetBuildableEngines(type: Int): Array<String>?
    private external fun nativeBuyVehicle(tile: Int, engineId: Int)
    private external fun nativeSellVehicle(vehId: Int)
    private external fun nativeCloseVehicleView()
    private external fun nativeGetVehicleDetails(vehId: Int): Array<String>?
    private external fun nativeVehicleAction(vehId: Int, action: Int)
    private external fun nativeGetPlayerStations(): Array<String>?
    private external fun nativeAddVehicleOrder(vehId: Int, stationId: Int)
    private external fun nativeDeleteVehicleOrder(vehId: Int, orderIdx: Int)
    private external fun nativeCloseBridgePicker()
    private external fun nativeGetAvailableBridges(): Array<String>?
    private external fun nativeBuildBridge(bridgeType: Int)
    private external fun nativeGetRoadStationState(): IntArray?
    private external fun nativeClickRoadStationWidget(wid: Int)
    private external fun nativeClickDepotDir(mode: Int, dir: Int)
    private external fun nativeCloseLandInfo()
    private external fun nativeGetLandInfo(tile: Int): Array<String>?
    private external fun nativeGetAirports(): Array<String>?
    private external fun nativeSelectAirport(clsIdx: Int, specIdx: Int, layoutStep: Int, coverage: Int)
    private external fun nativeGetNewsText(): String?
    private external fun nativeDismissNews()
    private external fun nativeUndoLastAction()
    private external fun nativeStartCompassPick(pickMode: Int)
    private external fun nativeSetCompassTile(slot: Int, tile: Int)
    private external fun nativeSwapCompass()
    private external fun nativeClearCompass()
    private external fun nativeGetCompassInfo(): Array<String>?
    private external fun nativeGetPreviewLabel(): String?
    private external fun nativeConfirmPreview()
    private external fun nativeRotatePreview()
    private external fun nativeClearPreview()
    private external fun nativeSetTouchPaintDragMode(enabled: Boolean)
    private external fun nativeCloseSmallMap()
    private external fun nativeClearHudSheetRequest()
    private external fun nativeGetMinimapPixels(targetW: Int, targetH: Int, layer: Int): IntArray?
    private external fun nativeJumpToMapFrac(nx: Float, ny: Float)
    private external fun nativeStartOrderMapPick(vehId: Int)
    private external fun nativeModifyVehicleOrder(vehId: Int, orderIdx: Int, field: Int, value: Int)
    private external fun nativeGetVehicleRefitOptions(vehId: Int): Array<String>?
    private external fun nativeRefitVehicle(vehId: Int, cargo: Int, subtype: Int)
    private external fun nativeHighlightIndustryChain(id: Int)
    private external fun nativeGetHighlightChainLabel(): String?
    private external fun nativeGetIndustryChain(id: Int): Array<String>?
    private external fun nativePreloadEngineSprites(type: Int)
    private external fun nativeGetEngineSprite(engineId: Int): IntArray?

    override fun onCreate(savedInstanceState: Bundle?) {
        savedStateRegistryController.performRestore(savedInstanceState)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        // Ensure OpenGFX, OpenSFX, base graphics, and language packs are extracted from APK assets
        // to the internal filesDir before native C++ code initializes.
        val prefs = getSharedPreferences("openttd_assets", MODE_PRIVATE)
        val pkgUpdateTime = packageManager.getPackageInfo(packageName, 0).lastUpdateTime
        val forceRefresh = prefs.getLong("last_update_time", 0L) != pkgUpdateTime

        extractAssetSubdir(BASESET_ASSET_SUBDIR, forceRefresh)
        extractAssetSubdir(LANG_ASSET_SUBDIR, forceRefresh)

        if (forceRefresh) {
            prefs.edit().putLong("last_update_time", pkgUpdateTime).apply()
        }

        super.onCreate(savedInstanceState)
        setupImmersiveDisplay()
        attachComposeHudOverlay()
    }

    override fun onStart() {
        super.onStart()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
    }

    override fun onResume() {
        super.onResume()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onPause() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        super.onPause()
    }

    override fun onStop() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onStop()
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }

    override fun getLibraries(): Array<String> {
        return arrayOf(
            "SDL3",
            "openttd"
        )
    }

    override fun getMainFunction(): String {
        return "SDL_main"
    }

    private fun attachComposeHudOverlay() {
        window.decorView.setViewTreeLifecycleOwner(this)
        window.decorView.setViewTreeSavedStateRegistryOwner(this)

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@MainActivity)
            setViewTreeSavedStateRegistryOwner(this@MainActivity)
            setContent {
                var hudState by remember { mutableStateOf(HudState()) }

                LaunchedEffect(Unit) {
                    while (true) {
                        val raw = try {
                            nativeGetHudState()
                        } catch (_: UnsatisfiedLinkError) {
                            null
                        }
                        if (raw != null && raw.size >= 53) {
                            val confirmPending = raw[10] != 0L
                            val confirmTexts = if (confirmPending) {
                                try { nativeGetConfirmText() } catch (_: UnsatisfiedLinkError) { null }
                            } else null

                            val errFlags = raw[14].toInt()
                            val errorPending = (errFlags and 1) != 0
                            val errorTexts = if (errorPending) {
                                try { nativeGetErrorText() } catch (_: UnsatisfiedLinkError) { null }
                            } else null

                            val queryPending = raw[15] != 0L
                            val queryTexts = if (queryPending) {
                                try { nativeGetQueryText() } catch (_: UnsatisfiedLinkError) { null }
                            } else null

                            val textInputPending = raw[16] != 0L
                            val textInputInfo = if (textInputPending) {
                                try { nativeGetTextInputInfo() } catch (_: UnsatisfiedLinkError) { null }
                            } else null

                            val newsPending = raw[39] != 0L
                            val newsHeadline = if (newsPending) {
                                try { nativeGetNewsText() ?: "" } catch (_: UnsatisfiedLinkError) { "" }
                            } else ""

                            val previewMode = raw[40].toInt()
                            val previewFlags = raw[41].toInt()
                            val previewLabel = if (previewMode > 0) {
                                try { nativeGetPreviewLabel() ?: "" } catch (_: UnsatisfiedLinkError) { "" }
                            } else ""
                            val highlightIndId = raw[52].toInt()
                            val highlightChainLabel = if (highlightIndId >= 0) {
                                try { nativeGetHighlightChainLabel() ?: "" } catch (_: UnsatisfiedLinkError) { "" }
                            } else ""

                            hudState = HudState(
                                gameMode = raw[0].toInt(),
                                isPaused = raw[1] != 0L,
                                isFastForward = raw[2] != 0L,
                                money = raw[3],
                                year = raw[4].toInt(),
                                month = raw[5].toInt(),
                                day = raw[6].toInt(),
                                activeTool = raw[7] != 0L,
                                hasDialogOpen = raw[8] != 0L,
                                surveyAskPending = raw[9] != 0L,
                                confirmPending = confirmPending,
                                confirmCaption = confirmTexts?.getOrNull(0) ?: "Confirm Construction",
                                confirmMessage = confirmTexts?.getOrNull(1) ?: "",
                                contentCount = raw[11].toInt(),
                                selectedContentCount = raw[12].toInt(),
                                contentDownloading = raw[13] != 0L,
                                errorPending = errorPending,
                                errorCritical = (errFlags and 2) != 0,
                                errorHasLocation = (errFlags and 4) != 0,
                                errorSummary = errorTexts?.getOrNull(0) ?: "",
                                errorDetailed = errorTexts?.getOrNull(1) ?: "",
                                errorExtra = errorTexts?.getOrNull(2) ?: "",
                                queryPending = queryPending,
                                queryCaption = queryTexts?.getOrNull(0) ?: "",
                                queryMessage = queryTexts?.getOrNull(1) ?: "",
                                textInputPending = textInputPending,
                                textInputCaption = textInputInfo?.getOrNull(0) ?: "",
                                textInputInitial = textInputInfo?.getOrNull(1) ?: "",
                                textInputMaxLen = textInputInfo?.getOrNull(2)?.toIntOrNull() ?: 64,
                                saveLoadMode = raw[17].toInt(),
                                newgrfCount = raw[18].toInt(),
                                railStationOpen = raw[19] != 0L,
                                railSignalOpen = raw[20] != 0L,
                                stationViewId = raw[21].toInt(),
                                townViewId = raw[22].toInt(),
                                industryViewId = raw[23].toInt(),
                                depotTile = raw[24].toInt(),
                                depotType = raw[25].toInt(),
                                vehicleViewId = raw[26].toInt(),
                                bridgeActive = raw[27] != 0L,
                                roadStationOpen = raw[28] != 0L,
                                depotDirMode = raw[29].toInt(),
                                depotDirSelected = raw[30].toInt(),
                                landInfoTile = raw[31].toInt(),
                                modalProgressActive = raw[32] != 0L,
                                airportOpen = raw[33] != 0L,
                                undoCount = raw[34].toInt(),
                                compassPickMode = raw[35].toInt(),
                                compassActive = raw[36] != 0L,
                                compassDir = raw[37].toInt(),
                                compassSwapped = raw[38] != 0L,
                                newsPending = newsPending,
                                newsHeadline = newsHeadline,
                                previewMode = previewMode,
                                previewCanRotate = (previewFlags and 1) != 0,
                                previewValid = (previewFlags and 2) != 0,
                                paintDragMode = (previewFlags and 4) != 0,
                                previewTwoPoint = (previewFlags and 8) != 0,
                                previewCost = raw[42],
                                previewLabel = previewLabel,
                                smallMapOpen = raw[43] != 0L,
                                hudSheetRequest = raw[44].toInt(),
                                vehicleTabRequest = raw[45].toInt(),
                                orderPickVehicleId = raw[46].toInt(),
                                stationConfigPacked = raw[47].toInt(),
                                compassAPacked = raw[48].toInt(),
                                compassBPacked = raw[49].toInt(),
                                compassATile = raw[50].toInt(),
                                compassBTile = raw[51].toInt(),
                                highlightIndustryId = highlightIndId,
                                highlightChainLabel = highlightChainLabel
                            )
                        }
                        delay(150)
                    }
                }

                OpenTTDHudOverlay(
                    state = hudState,
                    onAction = { actionId ->
                        try {
                            nativeDispatchAction(actionId)
                        } catch (e: UnsatisfiedLinkError) {
                            Log.w(TAG, "JNI action $actionId ignored before native init", e)
                        }
                    },
                    onStartNewGame = { climate, mapLog2, terrain, towns, industries ->
                        try {
                            nativeStartNewGame(climate, mapLog2, terrain, towns, industries)
                        } catch (e: UnsatisfiedLinkError) {
                            Log.w(TAG, "JNI startNewGame ignored before native init", e)
                        }
                    },
                    onSurveyChoice = { allow ->
                        try {
                            nativeSetSurveyChoice(allow)
                        } catch (e: UnsatisfiedLinkError) {
                            Log.w(TAG, "JNI surveyChoice ignored before native init", e)
                        }
                    },
                    onSelectBuildTool = { category, widgetId ->
                        try {
                            nativeSelectBuildTool(category, widgetId)
                        } catch (e: UnsatisfiedLinkError) {
                            Log.w(TAG, "JNI selectBuildTool ignored before native init", e)
                        }
                    },
                    onResolveConfirm = { apply ->
                        try {
                            nativeResolveConfirm(apply)
                        } catch (e: UnsatisfiedLinkError) {
                            Log.w(TAG, "JNI resolveConfirm ignored before native init", e)
                        }
                    },
                    onGetSettings = {
                        try {
                            nativeGetSettings()
                        } catch (_: UnsatisfiedLinkError) {
                            null
                        }
                    },
                    onApplySettings = { ev, mv, gs, ss, sc, ai, sy ->
                        try {
                            nativeApplySettings(ev, mv, gs, ss, sc, ai, sy)
                        } catch (e: UnsatisfiedLinkError) {
                            Log.w(TAG, "JNI applySettings ignored before native init", e)
                        }
                    },
                    isHdInstalled = {
                        File(File(filesDir, BASESET_ASSET_SUBDIR), HD_BASESET_FILENAME).let {
                            it.exists() && it.length() > 100_000_000L
                        }
                    },
                    onDownloadHd = { onProgress ->
                        downloadHdBaseset(onProgress)
                    },
                    onRestartApp = {
                        val intent = packageManager.getLaunchIntentForPackage(packageName)
                        if (intent != null) {
                            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            startActivity(intent)
                        }
                        finish()
                        Runtime.getRuntime().exit(0)
                    },
                    onRequestOnlineContent = {
                        try { nativeRequestOnlineContent() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onSearchOnlineContent = { query ->
                        try {
                            nativeSearchOnlineContent(query, 60)?.toList() ?: emptyList()
                        } catch (_: UnsatisfiedLinkError) {
                            emptyList()
                        }
                    },
                    onToggleContentItem = { id ->
                        try { nativeToggleContentItem(id) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onDownloadSelectedContent = {
                        try { nativeDownloadSelectedContent() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onInstallPreset = { keywords ->
                        try { nativeInstallPreset(keywords.toTypedArray()) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onDismissError = { locate ->
                        try { nativeDismissError(locate) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onResolveQuery = { yes ->
                        try { nativeResolveQuery(yes) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onResolveTextInput = { ok, text ->
                        try { nativeResolveTextInput(ok, text) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onCloseSaveLoad = {
                        try { nativeCloseSaveLoad() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetSaveGames = {
                        try { nativeGetSaveGames()?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onLoadSaveGame = { index ->
                        try { nativeLoadSaveGame(index) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onSaveGame = { name ->
                        try { nativeSaveGame(name) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onDeleteSaveGame = { index ->
                        try { nativeDeleteSaveGame(index) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetFinances = {
                        try { nativeGetFinances()?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onLoanAction = { increase ->
                        try { nativeLoanAction(increase) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetTowns = {
                        try { nativeGetTowns()?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onGetIndustries = {
                        try { nativeGetIndustries()?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onGetFleet = { type ->
                        try { nativeGetFleet(type)?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onJumpToTile = { tile ->
                        try { nativeJumpToTile(tile) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onOpenClassicEntity = { type, id ->
                        try { nativeOpenClassicEntity(type, id) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetNewGRFs = {
                        try { nativeGetNewGRFs()?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onToggleNewGRF = { index ->
                        try { nativeToggleNewGRF(index) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetRailStationState = {
                        try { nativeGetRailStationState() } catch (_: UnsatisfiedLinkError) { null }
                    },
                    onClickRailStationWidget = { wid ->
                        try { nativeClickRailStationWidget(wid) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetSignalState = {
                        try { nativeGetSignalState() } catch (_: UnsatisfiedLinkError) { null }
                    },
                    onClickSignalWidget = { wid ->
                        try { nativeClickSignalWidget(wid) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onCloseStationView = {
                        try { nativeCloseStationView() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetStationInfo = { id ->
                        try { nativeGetStationInfo(id)?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onRenameStation = { id, name ->
                        try { nativeRenameStation(id, name) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onCloseTownView = {
                        try { nativeCloseTownView() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetTownInfo = { id ->
                        try { nativeGetTownInfo(id)?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onTownAction = { id, action ->
                        try { nativeTownAction(id, action) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onCloseIndustryView = {
                        try { nativeCloseIndustryView() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetIndustryInfo = { id ->
                        try { nativeGetIndustryInfo(id)?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onCloseDepot = {
                        try { nativeCloseDepot() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetDepotVehicles = { tile, type ->
                        try { nativeGetDepotVehicles(tile, type)?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onGetBuildableEngines = { type ->
                        try { nativeGetBuildableEngines(type)?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onBuyVehicle = { tile, eid ->
                        try { nativeBuyVehicle(tile, eid) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onSellVehicle = { vid ->
                        try { nativeSellVehicle(vid) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onCloseVehicleView = {
                        try { nativeCloseVehicleView() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetVehicleDetails = { vid ->
                        try { nativeGetVehicleDetails(vid)?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onVehicleAction = { vid, act ->
                        try { nativeVehicleAction(vid, act) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetPlayerStations = {
                        try { nativeGetPlayerStations()?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onAddVehicleOrder = { vid, sid ->
                        try { nativeAddVehicleOrder(vid, sid) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onDeleteVehicleOrder = { vid, idx ->
                        try { nativeDeleteVehicleOrder(vid, idx) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onCloseBridgePicker = {
                        try { nativeCloseBridgePicker() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetAvailableBridges = {
                        try { nativeGetAvailableBridges()?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onBuildBridge = { bt ->
                        try { nativeBuildBridge(bt) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetRoadStationState = {
                        try { nativeGetRoadStationState() } catch (_: UnsatisfiedLinkError) { null }
                    },
                    onClickRoadStationWidget = { wid ->
                        try { nativeClickRoadStationWidget(wid) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onClickDepotDir = { mode, dir ->
                        try { nativeClickDepotDir(mode, dir) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onCloseLandInfo = {
                        try { nativeCloseLandInfo() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetLandInfo = { tile ->
                        try { nativeGetLandInfo(tile)?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onGetAirports = {
                        try { nativeGetAirports()?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onSelectAirport = { c, s, l, cov ->
                        try { nativeSelectAirport(c, s, l, cov) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onDismissNews = {
                        try { nativeDismissNews() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onUndoLastAction = {
                        try { nativeUndoLastAction() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onStartCompassPick = { mode ->
                        try { nativeStartCompassPick(mode) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onSetCompassTile = { slot, tile ->
                        try { nativeSetCompassTile(slot, tile) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onSwapCompass = {
                        try { nativeSwapCompass() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onClearCompass = {
                        try { nativeClearCompass() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetCompassInfo = {
                        try { nativeGetCompassInfo()?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onConfirmPreview = {
                        try { nativeConfirmPreview() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onRotatePreview = {
                        try { nativeRotatePreview() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onClearPreview = {
                        try { nativeClearPreview() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onSetPaintDragMode = { enabled ->
                        try { nativeSetTouchPaintDragMode(enabled) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onCloseSmallMap = {
                        try { nativeCloseSmallMap() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onClearHudSheetRequest = {
                        try { nativeClearHudSheetRequest() } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetMinimapPixels = { w, h, layer ->
                        try { nativeGetMinimapPixels(w, h, layer) } catch (_: UnsatisfiedLinkError) { null }
                    },
                    onJumpToMapFrac = { nx, ny ->
                        try { nativeJumpToMapFrac(nx, ny) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onStartOrderMapPick = { vid ->
                        try { nativeStartOrderMapPick(vid) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onModifyVehicleOrder = { vid, oidx, field, valInt ->
                        try { nativeModifyVehicleOrder(vid, oidx, field, valInt) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetVehicleRefitOptions = { vid ->
                        try { nativeGetVehicleRefitOptions(vid)?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onRefitVehicle = { vid, cargo, subtype ->
                        try { nativeRefitVehicle(vid, cargo, subtype) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onHighlightIndustryChain = { indId ->
                        try { nativeHighlightIndustryChain(indId) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetIndustryChain = { indId ->
                        try { nativeGetIndustryChain(indId)?.toList() ?: emptyList() } catch (_: UnsatisfiedLinkError) { emptyList() }
                    },
                    onPreloadEngineSprites = { type ->
                        try { nativePreloadEngineSprites(type) } catch (_: UnsatisfiedLinkError) {}
                    },
                    onGetEngineSprite = { eid ->
                        try { nativeGetEngineSprite(eid) } catch (_: UnsatisfiedLinkError) { null }
                    }
                )
            }
        }

        addContentView(
            composeView,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun setupImmersiveDisplay() {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.systemBars())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private suspend fun downloadHdBaseset(onProgress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        val basesetDir = File(filesDir, BASESET_ASSET_SUBDIR)
        basesetDir.mkdirs()
        val tmpFile = File(basesetDir, "$HD_BASESET_FILENAME.tmp")
        val targetFile = File(basesetDir, HD_BASESET_FILENAME)
        try {
            var conn = URL(HD_BASESET_URL).openConnection() as HttpURLConnection
            conn.instanceFollowRedirects = true
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            conn.connect()

            // Follow cross-host redirects manually if needed (GitHub -> CDN)
            var redirects = 0
            while (conn.responseCode in 300..399 && redirects < 5) {
                val loc = conn.getHeaderField("Location") ?: break
                conn.disconnect()
                conn = URL(loc).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                conn.connect()
                redirects++
            }

            if (conn.responseCode !in 200..299) {
                Log.e(TAG, "HD download failed with HTTP ${conn.responseCode}")
                return@withContext false
            }

            val total = conn.contentLengthLong
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buf = ByteArray(65536)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        if (total > 0) {
                            onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                return@withContext false
            }
            basesetDir.listFiles()?.filter { it.name.startsWith("OpenGFX2_Classic") }?.forEach { it.delete() }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error downloading HD baseset", e)
            tmpFile.delete()
            false
        }
    }

    private fun extractAssetSubdir(subdir: String, forceRefresh: Boolean) {
        try {
            val destinationDir = File(filesDir, subdir)
            if (!destinationDir.exists()) {
                destinationDir.mkdirs()
            } else if (forceRefresh && subdir == BASESET_ASSET_SUBDIR) {
                File(destinationDir, "opengfx-0.6.0.tar").takeIf { it.exists() }?.delete()
            }

            val assetNames = assets.list(subdir) ?: return
            val hasHdInstalled = subdir == BASESET_ASSET_SUBDIR &&
                File(destinationDir, HD_BASESET_FILENAME).let { it.exists() && it.length() > 100_000_000L }

            for (assetName in assetNames) {
                if (hasHdInstalled && assetName.startsWith("OpenGFX2_Classic")) {
                    File(destinationDir, assetName).takeIf { it.exists() }?.delete()
                    continue
                }
                val destFile = File(destinationDir, assetName)
                if (forceRefresh || !destFile.exists() || destFile.length() == 0L) {
                    Log.i(TAG, "Extracting asset: $subdir/$assetName -> ${destFile.absolutePath}")
                    assets.open("$subdir/$assetName").use { input ->
                        FileOutputStream(destFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }
        } catch (e: IOException) {
            Log.e(TAG, "Error extracting assets from $subdir", e)
        }
    }
}
