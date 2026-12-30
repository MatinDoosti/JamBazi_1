package com.example.ui

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.AppRoot
import com.example.core.gameapi.DefaultGameRegistry
import com.example.core.resources.AndroidDrawableResourceValidator
import com.example.domain.model.AppPreferences
import com.example.domain.repository.AppPreferencesRepository
import com.example.game.chaharbarg.ChaharBargConstants
import com.example.game.codenames.CodenamesConstants
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.PlayerMatchStanding
import com.example.game.dotsandboxes.DotsAndBoxesConstants
import com.example.game.esmfamil.EsmFamilConstants
import com.example.game.haftkhabis.HaftKhabisConstants
import com.example.game.khafashi.KhafashiConstants
import com.example.game.spy.SpyConstants
import com.example.game.uno.UnoConstants
import com.example.game.yogi.YogiCardCatalog
import com.example.game.yogi.YogiCardColor
import com.example.game.yogi.YogiConfig
import com.example.game.yogi.YogiConstants
import com.example.game.yogi.YogiCustomCardSpec
import com.example.game.yogi.YogiFinishReason
import com.example.game.yogi.YogiMatchState
import com.example.game.yogi.YogiMode
import com.example.game.yogi.YogiPendingViolation
import com.example.game.yogi.YogiPhase
import com.example.game.yogi.YogiViolationReason
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.ReadyLockState
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.raft.model.RaftNodeId
import com.example.security.PeerId
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionUiSnapshot
import com.example.session.SessionGateway
import com.example.session.SyncedTimerKeys
import com.example.transport.DiscoveredRoom
import com.example.transport.ListeningEndpoint
import com.example.transport.LocalNetworkStatus
import com.example.transport.TransportConnectionId
import com.example.transport.TransportKind
import com.example.transport.TransportMode
import com.example.transport.TransportSelectionResult
import com.example.ui.session.LiveSessionScreen
import com.example.ui.session.SessionScreenUiState
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JamBaziTheme
import com.example.ui.yogi.YogiGameplayScreen
import com.example.ui.yogi.YogiIllustratedCard
import com.example.ui.yogi.YogiResultsScreen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h470dp")
class YogiUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeScreen_displaysAllNineGames_andNavigatesToYogiDetailAndCreateRoom() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val registry = DefaultGameRegistry.create(AndroidDrawableResourceValidator(context))

        composeRule.setContent {
            AppRoot(
                gameRegistry = registry,
                appPreferencesRepository = YgFakePreferencesRepository(),
                sessionGateway = YgFakeSessionGateway()
            )
        }

        listOf(
            EsmFamilConstants.GAME_ID,
            DotsAndBoxesConstants.GAME_ID,
            SpyConstants.GAME_ID,
            CodenamesConstants.GAME_ID,
            UnoConstants.GAME_ID,
            HaftKhabisConstants.GAME_ID,
            ChaharBargConstants.GAME_ID,
            KhafashiConstants.GAME_ID,
            YogiConstants.GAME_ID
        ).forEach { gameId ->
            composeRule.onNodeWithTag("home_list")
                .performScrollToNode(hasTestTag("game_card_$gameId"))
            composeRule.onNodeWithTag("game_card_$gameId").assertIsDisplayed()
        }

        composeRule.onNodeWithTag("game_card_${YogiConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_detail_title").assertIsDisplayed().assertTextContains("یوگی")
        composeRule.onNodeWithTag("game_detail_list")
            .performScrollToNode(hasTestTag("game_detail_create_room_button"))
        composeRule.onNodeWithTag("game_detail_create_room_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("create_room_screen").assertIsDisplayed()
        composeRule.onNodeWithText("بازی اولیه اتاق: یوگی").assertIsDisplayed()
    }

    @Test
    fun roomLobby_switchesToYogiIn3x3Grid_andSettingsSheetConfiguresModeLivesTimerPhysicalAndCustomCards() {
        var savedConfig: YogiConfig? = null
        var uiState by mutableStateOf(
            SessionScreenUiState(
                liveSnapshot = buildLobbySnapshot(
                    selectedGameId = EsmFamilConstants.GAME_ID,
                    ygConfig = YogiConfig()
                ),
                showYogiSettingsSheet = false
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = uiState,
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = { uiState = uiState.copy(showYogiSettingsSheet = true) },
                    onCloseEsmFamilSettings = { uiState = uiState.copy(showYogiSettingsSheet = false) },
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {},
                    onSelectLobbyGame = { gameId ->
                        val prev = uiState.liveSnapshot!!
                        uiState = uiState.copy(
                            liveSnapshot = prev.copy(
                                roomState = prev.roomState.copy(
                                    settings = prev.roomState.settings?.copy(selectedGameId = gameId)
                                )
                            )
                        )
                    },
                    onSaveYogiConfig = { cfg ->
                        savedConfig = cfg
                        uiState = uiState.copy(showYogiSettingsSheet = false)
                    }
                )
            }
        }

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_select_game_${YogiConstants.GAME_ID}"))
        composeRule.onNodeWithTag("lobby_select_game_${YogiConstants.GAME_ID}").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("lobby_yogi_summary"))
        composeRule.onNodeWithTag("lobby_yogi_summary").assertIsDisplayed()

        composeRule.onNodeWithTag("lobby_list")
            .performScrollToNode(hasTestTag("open_yogi_settings_button"))
        composeRule.onNodeWithTag("open_yogi_settings_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("yogi_settings_sheet").assertIsDisplayed()

        composeRule.onNodeWithTag("yogi_settings_list")
            .performScrollToNode(hasTestTag("yg_mode_chip_${YogiMode.PARTY_LIVES.wireCode}"))
        composeRule.onNodeWithTag("yg_mode_chip_${YogiMode.PARTY_LIVES.wireCode}").performClick()

        composeRule.onNodeWithTag("yogi_settings_list")
            .performScrollToNode(hasTestTag("yg_lives_chip_3"))
        composeRule.onNodeWithTag("yg_lives_chip_3").performClick()

        composeRule.onNodeWithTag("yogi_settings_list")
            .performScrollToNode(hasTestTag("yg_timer_chip_20"))
        composeRule.onNodeWithTag("yg_timer_chip_20").performClick()

        composeRule.onNodeWithTag("yogi_settings_list")
            .performScrollToNode(hasTestTag("yg_physical_cards_switch"))
        composeRule.onNodeWithTag("yg_physical_cards_switch").performClick()

        composeRule.onNodeWithTag("yogi_settings_list")
            .performScrollToNode(hasTestTag("yg_custom_card_input"))
        composeRule.onNodeWithTag("yg_custom_card_input").performTextInput("دست راست روی شانه چپ")

        composeRule.onNodeWithTag("yogi_settings_list")
            .performScrollToNode(hasTestTag("yg_custom_color_${YogiCardColor.ORANGE.wireCode}"))
        composeRule.onNodeWithTag("yg_custom_color_${YogiCardColor.ORANGE.wireCode}").performClick()

        composeRule.onNodeWithTag("yogi_settings_list")
            .performScrollToNode(hasTestTag("yg_add_custom_card_button"))
        composeRule.onNodeWithTag("yg_add_custom_card_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("yogi_settings_list")
            .performScrollToNode(hasTestTag("yg_custom_card_item_0"))
        composeRule.onNodeWithTag("yg_custom_card_item_0").assertIsDisplayed()

        composeRule.onNodeWithTag("yogi_settings_list")
            .performScrollToNode(hasTestTag("yogi_settings_save_button"))
        composeRule.onNodeWithTag("yogi_settings_save_button").performClick()
        composeRule.waitForIdle()

        val saved = requireNotNull(savedConfig)
        assertEquals(YogiMode.PARTY_LIVES, saved.mode)
        assertEquals(3, saved.livesPerPlayer)
        assertEquals(20, saved.poseAdoptTimerSeconds)
        assertTrue(saved.includePhysicalCardChallenges)
        assertEquals(
            listOf(YogiCustomCardSpec("دست راست روی شانه چپ", YogiCardColor.ORANGE, false)),
            saved.customCards
        )
    }

    @Test
    fun gameplayScreen_rendersDrawPoseAdoptPhysicalBadgeConstraintsStackViolationReviewAndSuddenDeath() {
        var drawClicked = false
        var poseAdoptedClicked = false
        var confirmViolationClicked = false
        var sharedVictoryClicked = false

        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val greenCard = YogiCardCatalog.GREEN_CARDS[0]
        val physicalOrangeCard = YogiCardCatalog.ORANGE_PHYSICAL_CARDS[0]

        var ygState by mutableStateOf(
            buildYogiMatchState(
                phase = YogiPhase.TURN_DRAW,
                turnPlayer = p1,
                pendingDrawn = emptyList(),
                constraintsByPlayer = mapOf(p1 to listOf(greenCard), p2 to emptyList())
            )
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = SessionScreenUiState(
                        liveSnapshot = buildInMatchSnapshot(p1, ygState)
                    ),
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {},
                    onCloseEsmFamilSettings = {},
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {},
                    onDrawYogiCard = { drawClicked = true },
                    onConfirmYogiPoseAdopted = { poseAdoptedClicked = true },
                    onConfirmYogiViolation = { confirmViolationClicked = true },
                    onDeclareYogiSharedVictory = { sharedVictoryClicked = true }
                )
            }
        }

        // 1. TURN_DRAW + my constraints card
        composeRule.onNodeWithTag("yogi_gameplay_list")
            .performScrollToNode(hasTestTag("yg_draw_card_button"))
        composeRule.onNodeWithTag("yg_draw_card_button").performClick()
        assertTrue(drawClicked)

        composeRule.onNodeWithTag("yogi_gameplay_list")
            .performScrollToNode(hasTestTag("yg_my_constraints_section"))
        composeRule.onNodeWithTag("yg_my_constraints_section").assertIsDisplayed()
        composeRule.onNodeWithText(greenCard.titleFa, substring = true).assertIsDisplayed()

        // 2. POSE_ADOPT with physical-card challenge badge
        ygState = ygState.copy(
            phase = YogiPhase.POSE_ADOPT,
            pendingDrawnCards = listOf(physicalOrangeCard),
            phaseStartedAtLogicalMs = 5_000L
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("yogi_gameplay_list")
            .performScrollToNode(hasTestTag("yogi_physical_badge_${physicalOrangeCard.id}"))
        composeRule.onNodeWithTag("yogi_physical_badge_${physicalOrangeCard.id}").assertIsDisplayed()
        composeRule.onNodeWithText("نیاز به کارت واقعی", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("yogi_gameplay_list")
            .performScrollToNode(hasTestTag("yg_confirm_pose_button"))
        composeRule.onNodeWithTag("yg_confirm_pose_button").performClick()
        assertTrue(poseAdoptedClicked)

        // 3. VIOLATION_REVIEW reveals all cards and confirm button
        ygState = ygState.copy(
            phase = YogiPhase.VIOLATION_REVIEW,
            pendingViolation = YogiPendingViolation(
                targetPlayerId = p1,
                reporterPlayerId = p2,
                reason = YogiViolationReason.POSE_BROKEN,
                returnPhase = YogiPhase.POSE_ADOPT,
                reportedAtLogicalMs = 7_000L
            )
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("yogi_gameplay_list")
            .performScrollToNode(hasTestTag("yg_violation_review_card"))
        composeRule.onNodeWithTag("yg_violation_review_card").assertIsDisplayed()
        composeRule.onNodeWithTag("yogi_gameplay_list")
            .performScrollToNode(hasTestTag("yg_confirm_violation_button"))
        composeRule.onNodeWithTag("yg_confirm_violation_button").performClick()
        assertTrue(confirmViolationClicked)

        // 4. SUDDEN_DEATH_HOLD shared tie victory
        ygState = ygState.copy(
            phase = YogiPhase.SUDDEN_DEATH_HOLD,
            currentTurnPlayerId = null,
            pendingDrawnCards = emptyList(),
            pendingViolation = null,
            deckRemaining = emptyList()
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("yogi_gameplay_list")
            .performScrollToNode(hasTestTag("yg_shared_victory_button"))
        composeRule.onNodeWithTag("yg_shared_victory_button").performClick()
        assertTrue(sharedVictoryClicked)
    }

    @Test
    fun resultsScreen_rendersRankedSurvivalStandingsAndReturnToLobby() {
        var returnedLobby = false
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val finishedState = buildYogiMatchState(
            phase = YogiPhase.MATCH_FINISHED,
            turnPlayer = null,
            pendingDrawn = emptyList(),
            constraintsByPlayer = emptyMap()
        ).copy(
            eliminatedOrder = listOf(p2),
            livesRemainingByPlayer = mapOf(p1 to 1, p2 to 0),
            maxConstraintsHeldByPlayer = mapOf(p1 to 5, p2 to 4),
            turnsSurvivedByPlayer = mapOf(p1 to 5, p2 to 4),
            standings = listOf(
                PlayerMatchStanding(p1, totalScore = 120, rank = 1),
                PlayerMatchStanding(p2, totalScore = 26, rank = 2)
            ),
            finishReason = YogiFinishReason.LAST_SURVIVOR
        )

        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = SessionScreenUiState(
                        liveSnapshot = buildInMatchSnapshot(p1, finishedState)
                    ),
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {},
                    onCloseEsmFamilSettings = {},
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = { returnedLobby = true },
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {}
                )
            }
        }

        composeRule.onNodeWithTag("yogi_results_list")
            .performScrollToNode(hasTestTag("yg_winner_banner"))
        composeRule.onNodeWithTag("yg_winner_banner").assertIsDisplayed()
        composeRule.onNodeWithText("قهرمان یوگی: علی", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("yogi_results_list")
            .performScrollToNode(hasTestTag("yg_standings_card"))
        composeRule.onNodeWithTag("yg_standings_card").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_standing_row_p1").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_standing_row_p2").assertIsDisplayed()

        composeRule.onNodeWithTag("yogi_results_list")
            .performScrollToNode(hasTestTag("yg_return_to_lobby_button"))
        composeRule.onNodeWithTag("yg_return_to_lobby_button").performClick()
        assertTrue(returnedLobby)
    }

    @Test
    fun poseCountdownTimer_ticksSmoothlyOnBothObserverAndActivePlayer_downToUrgentRange() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val poseState = buildYogiMatchState(
            phase = YogiPhase.POSE_ADOPT,
            turnPlayer = p1,
            pendingDrawn = listOf(YogiCardCatalog.GREEN_CARDS[0]),
            constraintsByPlayer = emptyMap()
        ).copy(
            config = YogiConfig(poseAdoptTimerSeconds = 10),
            phaseStartedAtLogicalMs = 1_000_000L // عمداً ناهم‌تراز با currentMonotonicMs برای آزمون هم‌ترازی با syncedTimerRemainingMsByKey
        )

        var localViewer by mutableStateOf(p2) // شروع از نقش ناظر (غیرفعال)
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            JamBaziTheme {
                val snap = buildInMatchSnapshot(localViewer, poseState).copy(
                    currentMonotonicMs = 5_000L,
                    syncedTimerRemainingMsByKey = mapOf(SyncedTimerKeys.YOGI_POSE to 10_000L)
                )
                LiveSessionScreen(
                    uiState = SessionScreenUiState(liveSnapshot = snap),
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {},
                    onCloseEsmFamilSettings = {},
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("yg_pose_timer_chip").assertIsDisplayed().assertTextContains("۱۰ ث", substring = true)

        // گذر ~۳ ثانیه در نقش ناظر بدون هیچ تغییر snapshot خارجی
        repeat(18) {
            composeRule.mainClock.advanceTimeBy(200L)
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("yg_pose_timer_chip").assertTextContains("۷ ث", substring = true)

        // ورود به ۳ ثانیه پایانی (هشدار قرمز) + بررسی نوار پیشرفت (جمع ۷.۴ ثانیه -> ۲.۶ ثانیه باقی‌مانده = ۳ ث)
        repeat(19) {
            composeRule.mainClock.advanceTimeBy(200L)
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("yg_pose_timer_chip").assertTextContains("۳ ث", substring = true)
        composeRule.onNodeWithTag("yogi_gameplay_list")
            .performScrollToNode(hasTestTag("yg_pose_timer_progress_bar"))
        composeRule.onNodeWithTag("yg_pose_timer_progress_bar").assertIsDisplayed()

        // تغییر نقش به بازیکن فعال روی همان وضعیت — تایمر بدون توقف در حال شمارش است (جمع ۹.۶ ثانیه -> ۰.۴ ثانیه باقی‌مانده = ۱ ث)
        composeRule.runOnIdle { localViewer = p1 }
        repeat(11) {
            composeRule.mainClock.advanceTimeBy(200L)
        }
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("yg_pose_timer_chip").assertTextContains("۱ ث", substring = true)
    }

    @Test
    fun multiPlayerStrip_rendersFourAndSixPlayersWithoutHorizontalScrolling_andKeepsCardsVisible() {
        val playerIds = (1..6).map { PlayerId("p$it") }
        val names = listOf("علی", "سارا", "رضا", "مینا", "پویا", "نگین")

        fun stateForCount(count: Int): YogiMatchState {
            val activeIds = playerIds.take(count)
            val participants = linkedMapOf<PlayerId, GameParticipantSnapshot>()
            activeIds.forEachIndexed { idx, pid ->
                participants[pid] = GameParticipantSnapshot(pid, names[idx], idx.toLong(), ParticipantStatus.ACTIVE)
            }
            return YogiMatchState(
                matchId = "yg-grid-$count",
                config = YogiConfig(livesPerPlayer = 3, includePhysicalCardChallenges = false),
                phase = YogiPhase.TURN_DRAW,
                participants = participants,
                turnOrder = activeIds,
                currentTurnPlayerId = activeIds.first(),
                deckRemaining = YogiCardCatalog.GREEN_CARDS,
                pendingDrawnCards = emptyList(),
                activeConstraintsByPlayer = mapOf(activeIds[1] to listOf(YogiCardCatalog.GREEN_CARDS[0])),
                livesRemainingByPlayer = activeIds.associateWith { 3 },
                maxConstraintsHeldByPlayer = activeIds.associateWith { 1 },
                turnsSurvivedByPlayer = activeIds.associateWith { 1 }
            )
        }

        var matchState by mutableStateOf(stateForCount(4))
        composeRule.setContent {
            JamBaziTheme {
                LiveSessionScreen(
                    uiState = SessionScreenUiState(
                        liveSnapshot = buildInMatchSnapshot(playerIds.first(), matchState)
                    ),
                    onConfirmPeerSas = {},
                    onRejectPeerSas = {},
                    onDismissSecurityAlert = {},
                    onToggleReady = {},
                    onOpenEsmFamilSettings = {},
                    onCloseEsmFamilSettings = {},
                    onSaveEsmFamilConfig = {},
                    onStartMatch = {},
                    onKickPlayer = {},
                    onTransferHost = {},
                    onDraftChanged = { _, _ -> },
                    onPressStop = {},
                    onSetWordScore = { _, _, _ -> },
                    onApproveScores = {},
                    onNextRound = {},
                    onReturnToLobby = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onLeaveRoomGracefully = {}
                )
            }
        }
        composeRule.waitForIdle()

        // حالت ۴ نفره (شبکه ۲×۲): هر ۴ کارت هم‌زمان بدون نیاز به اسکرول افقی نمایان هستند
        composeRule.onNodeWithTag("yg_players_strip").assertIsDisplayed()
        (1..4).forEach { idx ->
            composeRule.onNodeWithTag("yg_player_card_p$idx").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("yogi_gameplay_list")
            .performScrollToNode(hasTestTag("yg_draw_card_button"))
        composeRule.onNodeWithTag("yg_draw_card_button").assertIsDisplayed()

        // حالت ۶ نفره (۲ ردیف ۳تایی فشرده): هر ۶ کارت بازیکن هم‌زمان روی عرض ۳۲۰dp دیده می‌شوند
        composeRule.runOnIdle {
            matchState = stateForCount(6)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("yogi_gameplay_list")
            .performScrollToNode(hasTestTag("yg_players_strip"))
        (1..6).forEach { idx ->
            composeRule.onNodeWithTag("yg_player_card_p$idx").assertIsDisplayed()
        }
    }

    @Test
    fun allFiftyFourCuratedYogiCards_haveUniquePoseGraphics_andRenderCleanlyInLightAndDarkThemes() {
        val allCards = YogiCardCatalog.ALL_CURATED_CARDS
        assertEquals(54, allCards.size)
        assertEquals(54, allCards.map { it.poseIconType }.distinct().size)

        var themeMode by mutableStateOf(AppThemeMode.LIGHT)
        composeRule.setContent {
            JamBaziTheme(themeMode = themeMode) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("yogi_catalog_render_list")
                ) {
                    items(allCards, key = { it.id }) { card ->
                        YogiIllustratedCard(card = card)
                    }
                }
            }
        }
        composeRule.waitForIdle()

        allCards.forEach { card ->
            composeRule.onNodeWithTag("yogi_catalog_render_list")
                .performScrollToNode(hasTestTag("yogi_card_${card.id}"))
            composeRule.onNodeWithTag("yogi_card_${card.id}").assertIsDisplayed()
        }

        composeRule.runOnIdle { themeMode = AppThemeMode.DARK }
        composeRule.waitForIdle()

        allCards.forEach { card ->
            composeRule.onNodeWithTag("yogi_catalog_render_list")
                .performScrollToNode(hasTestTag("yogi_card_${card.id}"))
            composeRule.onNodeWithTag("yogi_card_${card.id}").assertIsDisplayed()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun landscapeTwoZoneDesk_rendersWithoutScrolling_meetsMinTouchTargets_andRulesModalWorks() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val greenCard = YogiCardCatalog.GREEN_CARDS[0]
        val ygState = buildYogiMatchState(
            phase = YogiPhase.TURN_DRAW,
            turnPlayer = p1,
            pendingDrawn = emptyList(),
            constraintsByPlayer = mapOf(p1 to listOf(greenCard), p2 to emptyList())
        )
        var drawClicked = false

        composeRule.setContent {
            JamBaziTheme {
                YogiGameplayScreen(
                    snapshot = buildInMatchSnapshot(p1, ygState),
                    ygState = ygState,
                    errorFa = null,
                    onDrawCard = { drawClicked = true },
                    onConfirmPoseAdopted = {},
                    onForfeitPose = {},
                    onReportViolation = {},
                    onConfirmViolation = {},
                    onDismissViolation = {},
                    onDeclareSharedVictory = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Dual-zone desk visible simultaneously without scrolling
        composeRule.onNodeWithTag("yogi_gameplay_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_players_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_turn_draw_card").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_draw_card_button").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_my_constraints_section").assertIsDisplayed()

        // Verify >= 48dp touch targets on top HUD IconButtons and primary CTA
        val density = composeRule.density.density
        listOf("yogi_rules_button", "yg_more_menu_button", "yg_draw_card_button").forEach { tag ->
            val bounds = composeRule.onNodeWithTag(tag).fetchSemanticsNode().touchBoundsInRoot
            val widthDp = (bounds.right - bounds.left) / density
            val heightDp = (bounds.bottom - bounds.top) / density
            assertTrue("Expected $tag width >= 48dp, got $widthDp", widthDp >= 47.5f)
            assertTrue("Expected $tag height >= 48dp, got $heightDp", heightDp >= 47.5f)
        }

        // Rules sibling modal open & dismiss
        composeRule.onNodeWithTag("yogi_rules_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("yogi_rules_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("yogi_rules_close_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("yogi_rules_modal").assertDoesNotExist()

        composeRule.onNodeWithTag("yg_draw_card_button").performClick()
        assertTrue(drawClicked)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun colorBlindCategoryEmblems_andSiblingInspectAndLeaveModals_workCleanly() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val greenCard = YogiCardCatalog.GREEN_CARDS[0]
        val orangeCard = YogiCardCatalog.ALL_CURATED_CARDS.first { it.color == YogiCardColor.ORANGE }
        var reportedTarget: PlayerId? = null
        var leaveConfirmed = false

        val ygState = buildYogiMatchState(
            phase = YogiPhase.POSE_ADOPT,
            turnPlayer = p1,
            pendingDrawn = listOf(orangeCard),
            constraintsByPlayer = mapOf(p1 to listOf(greenCard), p2 to listOf(orangeCard))
        )

        composeRule.setContent {
            JamBaziTheme {
                YogiGameplayScreen(
                    snapshot = buildInMatchSnapshot(p1, ygState),
                    ygState = ygState,
                    errorFa = null,
                    onDrawCard = {},
                    onConfirmPoseAdopted = {},
                    onForfeitPose = {},
                    onReportViolation = { reportedTarget = it },
                    onConfirmViolation = {},
                    onDismissViolation = {},
                    onDeclareSharedVictory = {},
                    onProposeEarlyTermination = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = { leaveConfirmed = true }
                )
            }
        }
        composeRule.waitForIdle()

        // Distinct geometric category emblems for color-blind accessibility
        composeRule.onNodeWithContentDescription("لوزی تماس و تعادل", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("yogi_gameplay_list")
            .performScrollToNode(hasTestTag("yg_my_constraints_section"))
        composeRule.onNodeWithContentDescription("مثلث وضعیت ثابت", useUnmergedTree = true).assertIsDisplayed()

        // Tapping p2 card opens sibling constraint inspector modal and reports violation
        composeRule.onNodeWithTag("yogi_gameplay_list")
            .performScrollToNode(hasTestTag("yg_player_card_p2"))
        composeRule.onNodeWithTag("yg_player_card_p2").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("yogi_inspect_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_dialog_report_violation_button").performClick()
        composeRule.waitForIdle()
        assertEquals(p2, reportedTarget)

        // Safe leave menu opens sibling leave confirmation modal
        composeRule.onNodeWithTag("yg_more_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("خروج امن از اتاق").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("yogi_leave_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_confirm_leave_button").performClick()
        composeRule.waitForIdle()
        assertTrue(leaveConfirmed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w844dp-h390dp-xxhdpi")
    fun resultsScreen_landscape_showsVictoryCardAndSideBySideActionsWithoutScrolling() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val finishedState = buildYogiMatchState(
            phase = YogiPhase.MATCH_FINISHED,
            turnPlayer = null,
            pendingDrawn = emptyList(),
            constraintsByPlayer = emptyMap()
        ).copy(
            eliminatedOrder = listOf(p2),
            livesRemainingByPlayer = mapOf(p1 to 1, p2 to 0),
            maxConstraintsHeldByPlayer = mapOf(p1 to 5, p2 to 4),
            turnsSurvivedByPlayer = mapOf(p1 to 5, p2 to 4),
            standings = listOf(
                PlayerMatchStanding(p1, totalScore = 120, rank = 1),
                PlayerMatchStanding(p2, totalScore = 26, rank = 2)
            ),
            finishReason = YogiFinishReason.LAST_SURVIVOR
        )

        var replayClicked = false
        var leaveConfirmed = false

        composeRule.setContent {
            JamBaziTheme {
                YogiResultsScreen(
                    snapshot = buildInMatchSnapshot(p1, finishedState),
                    ygState = finishedState,
                    onReturnToLobby = { replayClicked = true },
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = { leaveConfirmed = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("yg_winner_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_standings_card").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_return_to_lobby_button").assertIsDisplayed().assertTextContains("دست دوباره", substring = true)
        composeRule.onNodeWithTag("yg_leave_button").assertIsDisplayed().assertTextContains("خروج", substring = true)

        composeRule.onNodeWithTag("yg_return_to_lobby_button").performClick()
        assertTrue(replayClicked)

        composeRule.onNodeWithTag("yg_leave_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("yogi_leave_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_confirm_leave_button").performClick()
        assertTrue(leaveConfirmed)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w320dp-h470dp-mdpi")
    fun resultsScreen_compactPortrait_showsVictoryCardAndSideBySideActionsWithoutScrolling() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val finishedState = buildYogiMatchState(
            phase = YogiPhase.MATCH_FINISHED,
            turnPlayer = null,
            pendingDrawn = emptyList(),
            constraintsByPlayer = emptyMap()
        ).copy(
            eliminatedOrder = listOf(p2),
            livesRemainingByPlayer = mapOf(p1 to 1, p2 to 0),
            maxConstraintsHeldByPlayer = mapOf(p1 to 4, p2 to 3),
            turnsSurvivedByPlayer = mapOf(p1 to 4, p2 to 3),
            standings = listOf(
                PlayerMatchStanding(p1, totalScore = 100, rank = 1),
                PlayerMatchStanding(p2, totalScore = 20, rank = 2)
            ),
            finishReason = YogiFinishReason.LAST_SURVIVOR
        )

        var leaveConfirmed = false
        composeRule.setContent {
            JamBaziTheme {
                YogiResultsScreen(
                    snapshot = buildInMatchSnapshot(p1, finishedState),
                    ygState = finishedState,
                    onReturnToLobby = {},
                    onCastEarlyTerminationVote = {},
                    onRequestLeaveRoom = { leaveConfirmed = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("yg_winner_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_return_to_lobby_button").assertIsDisplayed().assertTextContains("دست دوباره", substring = true)
        composeRule.onNodeWithTag("yg_leave_button").assertIsDisplayed().assertTextContains("خروج", substring = true)

        val density = composeRule.density.density
        listOf("yg_return_to_lobby_button", "yg_leave_button").forEach { tag ->
            val bounds = composeRule.onNodeWithTag(tag).fetchSemanticsNode().touchBoundsInRoot
            val heightDp = (bounds.bottom - bounds.top) / density
            assertTrue("Expected $tag height >= 48dp, got $heightDp", heightDp >= 47.5f)
        }

        composeRule.onNodeWithTag("yg_leave_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("yogi_leave_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("yg_confirm_leave_button").performClick()
        assertTrue(leaveConfirmed)
    }

    private fun buildLobbySnapshot(
        selectedGameId: String,
        ygConfig: YogiConfig
    ): LiveSessionUiSnapshot {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val participants = linkedMapOf(
            p1 to RoomParticipant(p1, RaftNodeId("n1"), "علی", 0L, ParticipantStatus.ACTIVE, isReady = false),
            p2 to RoomParticipant(p2, RaftNodeId("n2"), "سارا", 1L, ParticipantStatus.ACTIVE, isReady = false),
            p3 to RoomParticipant(p3, RaftNodeId("n3"), "رضا", 2L, ParticipantStatus.ACTIVE, isReady = false)
        )
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId("p1"),
            localPlayerId = p1,
            localDisplayName = "علی",
            roomId = RoomId("room-ui-yg"),
            transportKind = TransportKind.TCP_LAN,
            listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.1.5"),
            compactJoinCode = "JB1:room-ui-yg@192.168.1.5:45123",
            roomState = RoomState(
                roomId = RoomId("room-ui-yg"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                humanHostPlayerId = null,
                phase = RoomPhase.LOBBY,
                participants = participants,
                settings = LobbySettings(
                    selectedGameId = selectedGameId,
                    maxPlayers = 6,
                    minPlayersToStart = 2,
                    customOptions = ygConfig.toRawConfigMap()
                ),
                readyLockState = ReadyLockState.UNLOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeYogiState = null
        )
    }

    private fun buildInMatchSnapshot(
        localPlayerId: PlayerId,
        ygState: YogiMatchState
    ): LiveSessionUiSnapshot {
        val participants = ygState.participants.mapValues { (pid, snap) ->
            RoomParticipant(
                playerId = pid,
                nodeId = RaftNodeId("n-${pid.value}"),
                displayName = snap.displayName,
                joinOrder = snap.joinOrder,
                status = snap.status,
                isReady = true
            )
        }
        return LiveSessionUiSnapshot(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = PeerId(localPlayerId.value),
            localPlayerId = localPlayerId,
            localDisplayName = participants[localPlayerId]?.displayName ?: "علی",
            roomId = RoomId("room-ui-yg"),
            transportKind = TransportKind.TCP_LAN,
            roomState = RoomState(
                roomId = RoomId("room-ui-yg"),
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                humanHostPlayerId = null,
                phase = RoomPhase.IN_MATCH,
                participants = participants,
                settings = LobbySettings(
                    selectedGameId = YogiConstants.GAME_ID,
                    maxPlayers = 6,
                    minPlayersToStart = 2,
                    customOptions = ygState.config.toRawConfigMap()
                ),
                readyLockState = ReadyLockState.LOCKED
            ),
            technicalRaftLeaderId = RaftNodeId("n1"),
            activeGameId = YogiConstants.GAME_ID,
            activeYogiState = ygState,
            currentMonotonicMs = 10_000L
        )
    }

    private fun buildYogiMatchState(
        phase: YogiPhase,
        turnPlayer: PlayerId?,
        pendingDrawn: List<com.example.game.yogi.YogiCard>,
        constraintsByPlayer: Map<PlayerId, List<com.example.game.yogi.YogiCard>>
    ): YogiMatchState {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        return YogiMatchState(
            matchId = "yg-ui-match-1",
            config = YogiConfig(includePhysicalCardChallenges = true),
            phase = phase,
            participants = linkedMapOf(
                p1 to GameParticipantSnapshot(p1, "علی", 0L, ParticipantStatus.ACTIVE),
                p2 to GameParticipantSnapshot(p2, "سارا", 1L, ParticipantStatus.ACTIVE)
            ),
            turnOrder = listOf(p1, p2),
            currentTurnPlayerId = turnPlayer,
            deckRemaining = YogiCardCatalog.ALL_CURATED_CARDS.drop(2),
            pendingDrawnCards = pendingDrawn,
            activeConstraintsByPlayer = constraintsByPlayer,
            livesRemainingByPlayer = mapOf(p1 to 1, p2 to 1),
            maxConstraintsHeldByPlayer = mapOf(p1 to 1, p2 to 0),
            turnsSurvivedByPlayer = mapOf(p1 to 1, p2 to 0)
        )
    }
}

private class YgFakePreferencesRepository : AppPreferencesRepository {
    private val flow = MutableStateFlow(AppPreferences(AppThemeMode.SYSTEM))
    override val preferences: Flow<AppPreferences> = flow
    override suspend fun setThemeMode(mode: AppThemeMode) {
        flow.value = flow.value.copy(themeMode = mode)
    }
    override suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        flow.value = flow.value.copy(soundEffectsEnabled = enabled)
    }
    override suspend fun setHapticsEnabled(enabled: Boolean) {
        flow.value = flow.value.copy(hapticsEnabled = enabled)
    }
}

private class YgFakeSessionGateway : SessionGateway {
    override val snapshot: StateFlow<LiveSessionUiSnapshot?> = MutableStateFlow(null)
    override val selectedTransportMode = MutableStateFlow(TransportMode.AUTO)
    override val transportSelection = MutableStateFlow<TransportSelectionResult>(
        TransportSelectionResult.Selected(
            selectedKind = TransportKind.TCP_LAN,
            fallbackChain = listOf(TransportKind.TCP_LAN),
            userOverride = TransportMode.AUTO,
            reasonFa = "انتخاب خودکار: شبکه محلی وای‌فای / هات‌اسپات"
        )
    )
    override val localNetworkStatus = MutableStateFlow(
        LocalNetworkStatus("192.168.1.5", "wlan0", isHotspotLikely = false)
    )
    override val missingPermissionsForSelectedMode = MutableStateFlow<List<String>>(emptyList())
    override val foregroundServiceActive = MutableStateFlow(false)

    override fun setTransportMode(mode: TransportMode) { selectedTransportMode.value = mode }
    override fun refreshCapabilitiesAndNetwork() = Unit
    override suspend fun createRoom(displayName: String, mode: RoomGovernanceMode, settings: LobbySettings, avatarToken: String): Result<ListeningEndpoint> =
        Result.success(ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 45123, "192.168.1.5"))
    override suspend fun startDiscovery(): Result<Unit> = Result.success(Unit)
    override suspend fun stopDiscovery() = Unit
    override suspend fun joinDiscoveredRoom(room: DiscoveredRoom, displayName: String, avatarToken: String): Result<TransportConnectionId> =
        Result.success(TransportConnectionId("fake-1"))
    override suspend fun joinByAddressOrCode(rawInput: String, displayName: String, avatarToken: String): Result<TransportConnectionId> =
        Result.success(TransportConnectionId("fake-2"))
    override suspend fun confirmPeerSas(peerId: PeerId): Result<Unit> = Result.success(Unit)
    override suspend fun rejectPeerSas(peerId: PeerId) = Unit
    override suspend fun dismissSecurityAlert() = Unit
    override suspend fun clearError() = Unit
    override suspend fun setReady(ready: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun updateLobbySettings(newSettings: LobbySettings): Result<Unit> = Result.success(Unit)
    override suspend fun kickPlayer(targetPlayerId: PlayerId): Result<Unit> = Result.success(Unit)
    override suspend fun transferHumanHost(targetPlayerId: PlayerId): Result<Unit> = Result.success(Unit)
    override suspend fun startGame(): Result<Unit> = Result.success(Unit)
    override suspend fun updateLocalDraft(category: String, value: String): Boolean = true
    override suspend fun pressStop(): Result<Unit> = Result.success(Unit)
    override suspend fun submitWordScore(targetPlayerId: PlayerId, category: String, score: Int): Result<Unit> = Result.success(Unit)
    override suspend fun approveScores(): Result<Unit> = Result.success(Unit)
    override suspend fun advanceAfterRoundResults(): Result<Unit> = Result.success(Unit)
    override suspend fun completeMatchReturnToLobby(gameId: String?): Result<Unit> = Result.success(Unit)
    override suspend fun proposeOrCastEarlyTermination(voteId: String, approve: Boolean, proposeIfNone: Boolean): Result<Unit> = Result.success(Unit)
    override suspend fun leaveRoomGracefully(): Result<Unit> = Result.success(Unit)
}
