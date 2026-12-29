package com.example.session.snapshot

import com.example.core.gameapi.DefaultGameRegistry
import com.example.game.battleship.BattleshipCommand
import com.example.game.battleship.BattleshipRulesConfig
import com.example.game.battleship.BattleshipRulesEngine
import com.example.game.battleship.BattleshipStateMachine
import com.example.game.bluff.BluffCommand
import com.example.game.bluff.BluffStateMachine
import com.example.game.carddeck.PlayingRank
import kotlin.random.Random
import com.example.game.core.GameParticipantSnapshot
import com.example.game.core.GameSessionContext
import com.example.game.esmfamil.EsmFamilCommand
import com.example.game.esmfamil.EsmFamilConfig
import com.example.game.esmfamil.EsmFamilStateMachine
import com.example.game.kahroba.KahrobaStateMachine
import com.example.game.pantomime.PantomimeCategory
import com.example.game.pantomime.PantomimeCommand
import com.example.game.pantomime.PantomimeDifficulty
import com.example.game.pantomime.PantomimeRulesConfig
import com.example.game.pantomime.PantomimeStateMachine
import com.example.game.sheryadetnare.SherYadetNareMode
import com.example.game.sheryadetnare.SherYadetNareRulesConfig
import com.example.game.sheryadetnare.SherYadetNareStateMachine
import com.example.game.trivia.TriviaCategory
import com.example.game.trivia.TriviaCommand
import com.example.game.trivia.TriviaPhase
import com.example.game.trivia.TriviaStateMachine
import com.example.raft.model.ActionId
import com.example.governance.LobbySettings
import com.example.governance.ParticipantStatus
import com.example.governance.PlayerId
import com.example.governance.RoomGovernanceMode
import com.example.governance.RoomId
import com.example.governance.RoomParticipant
import com.example.governance.RoomPhase
import com.example.governance.RoomState
import com.example.raft.core.RaftClock
import com.example.raft.model.RaftNodeId
import com.example.raft.model.RaftRole
import com.example.security.IdentityKeyAlgorithm
import com.example.security.InMemoryIdentityStore
import com.example.security.PeerId
import com.example.security.SasCode
import com.example.session.FloatingRoomReaction
import com.example.session.FloatingTabletopEmote
import com.example.session.LiveSessionPhase
import com.example.session.LiveSessionRuntimeController
import com.example.session.PendingSasVerification
import com.example.session.RoomChatMessage
import com.example.session.RoomSocialLimits
import com.example.session.TabletopEmotes
import com.example.transport.DiscoveredRoom
import com.example.transport.ListeningEndpoint
import com.example.transport.PeerEndpointAddress
import com.example.transport.TcpLocalPeerTransport
import com.example.transport.TcpTransportConfig
import com.example.transport.TransportConnectionId
import com.example.transport.TransportKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionSnapshotBuilderTest {

    @Test
    fun build_isPureAndDoesNotPruneExpiredReactionsOrEmotes() {
        val localPeer = PeerId("peer-local")
        val localPlayer = PlayerId("peer-local")
        val reactions = mutableListOf(
            FloatingRoomReaction(
                id = "rx-expired",
                senderPlayerId = localPlayer,
                senderDisplayName = "متین",
                emoji = "🔥",
                receivedAtMonotonicMs = 1_000L
            ),
            FloatingRoomReaction(
                id = "rx-fresh",
                senderPlayerId = localPlayer,
                senderDisplayName = "متین",
                emoji = "👏",
                receivedAtMonotonicMs = 9_500L
            )
        )
        val emotes = mutableListOf(
            FloatingTabletopEmote(
                id = "em-expired",
                senderPlayerId = localPlayer,
                senderDisplayName = "متین",
                emoteId = "fire",
                emoji = "🔥",
                phraseFa = "عجب حرکتی!",
                receivedAtMonotonicMs = 1_000L
            )
        )
        val nowMs = 1_000L + RoomSocialLimits.REACTION_TTL_MS + TabletopEmotes.EMOTE_TTL_MS

        val input = SessionSnapshotInput(
            phase = LiveSessionPhase.ACTIVE,
            localPeerId = localPeer,
            localPlayerId = localPlayer,
            activeReactions = reactions,
            activeEmotes = emotes,
            currentMonotonicMs = nowMs
        )

        val snap1 = SessionSnapshotBuilder.build(input)
        val snap2 = SessionSnapshotBuilder.build(input)

        // Builder must never mutate or prune input collections
        assertEquals(2, reactions.size)
        assertEquals(1, emotes.size)
        assertEquals(reactions, snap1.activeReactions)
        assertEquals(emotes, snap1.activeEmotes)
        assertEquals(snap1, snap2)
    }

    @Test
    fun build_defensivelyCopiesMutableCollectionsSoLaterMutationsDoNotLeak() {
        val localPeer = PeerId("peer-local")
        val localPlayer = PlayerId("peer-local")
        val avatars = linkedMapOf(localPlayer to "fox|gold")
        val chat = mutableListOf(
            RoomChatMessage(
                id = "ch-1",
                senderPlayerId = localPlayer,
                senderDisplayName = "آرش",
                senderAvatarToken = "fox|gold",
                text = "سلام",
                sentAtMonotonicMs = 100L,
                isLocal = true
            )
        )
        val reactions = mutableListOf(
            FloatingRoomReaction("rx-1", localPlayer, "آرش", "😂", 100L)
        )
        val emotes = mutableListOf(
            FloatingTabletopEmote("em-1", localPlayer, "آرش", "cool", "😎", "بفرما!", 100L)
        )
        val discovered = mutableListOf(
            DiscoveredRoom(
                roomId = RoomId("JB-1"),
                roomDisplayName = "اتاق ۱",
                endpointAddress = PeerEndpointAddress.TcpAddress("192.168.1.10", 40001),
                protocolVersion = 1,
                discoveredAtMs = 50L
            )
        )
        val timers = linkedMapOf("uno_turn" to 5_000L)

        val snapshot = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                localPeerId = localPeer,
                localPlayerId = localPlayer,
                participantAvatars = avatars,
                chatMessages = chat,
                activeReactions = reactions,
                activeEmotes = emotes,
                discoveredRooms = discovered,
                syncedTimerRemainingMsByKey = timers
            )
        )

        avatars[PlayerId("other")] = "owl|blue"
        chat.clear()
        reactions.clear()
        emotes.clear()
        discovered.clear()
        timers["uno_turn"] = 0L

        assertEquals(mapOf(localPlayer to "fox|gold"), snapshot.participantAvatars)
        assertEquals(1, snapshot.chatMessages.size)
        assertEquals(1, snapshot.activeReactions.size)
        assertEquals(1, snapshot.activeEmotes.size)
        assertEquals(1, snapshot.discoveredRooms.size)
        assertEquals(5_000L, snapshot.syncedTimerRemainingMsByKey["uno_turn"])
    }

    @Test
    fun build_mapsVerifiedPeersPendingSasEnrichmentAndMetadataFaithfully() {
        val localPeer = PeerId("peer-local")
        val localPlayer = PlayerId("peer-local")
        val peerA = PeerId("peer-a")
        val peerB = PeerId("peer-b")
        val peerC = PeerId("peer-c")
        val roomId = RoomId("JB-SNAP")

        val roomState = RoomState(
            roomId = roomId,
            phase = RoomPhase.LOBBY,
            participants = mapOf(
                PlayerId(peerB.value) to RoomParticipant(
                    playerId = PlayerId(peerB.value),
                    nodeId = RaftNodeId(peerB.value),
                    displayName = "سارا از اتاق",
                    joinOrder = 2L,
                    status = ParticipantStatus.ACTIVE
                )
            )
        )

        val verifiedConnections = linkedMapOf(
            peerA to (TransportConnectionId("c-a") to PeerEndpointAddress.TcpAddress("10.0.0.2", 5001)),
            peerB to (TransportConnectionId("c-b") to PeerEndpointAddress.TcpAddress("10.0.0.3", 5002))
        )
        val knownTcp = mapOf(
            peerA to PeerEndpointAddress.TcpAddress("192.168.43.2", 6100)
        )
        val pendingSas = listOf(
            PendingSasVerification(
                connectionId = TransportConnectionId("c-1"),
                peerId = peerA,
                sasCode = SasCode("123456", "abcdef01"),
                remoteAddress = PeerEndpointAddress.TcpAddress("10.0.0.2", 5001)
            ),
            PendingSasVerification(
                connectionId = TransportConnectionId("c-2"),
                peerId = peerB,
                sasCode = SasCode("654321", "10fedcba"),
                remoteAddress = PeerEndpointAddress.TcpAddress("10.0.0.3", 5002)
            ),
            PendingSasVerification(
                connectionId = TransportConnectionId("c-3"),
                peerId = peerC,
                sasCode = SasCode("112233", "00112233"),
                remoteAddress = PeerEndpointAddress.TcpAddress("10.0.0.4", 5003)
            )
        )

        val snap = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                phase = LiveSessionPhase.ACTIVE,
                transportKind = TransportKind.TCP_LAN,
                roomId = roomId,
                localPeerId = localPeer,
                localPlayerId = localPlayer,
                localDisplayName = "متین",
                localAvatarToken = "wolf|emerald",
                listeningEndpoint = ListeningEndpoint(TransportKind.TCP_LAN, "0.0.0.0", 7000, "192.168.43.1"),
                compactJoinCode = "CODE-123",
                rawPendingSasVerifications = pendingSas,
                peerNames = mapOf(peerA to "نام از Hello"),
                verifiedPeerConnections = verifiedConnections,
                knownPeerEndpoints = knownTcp,
                roomState = roomState,
                activeGameId = "chahar_barg",
                verifiedHpkeKeyCount = 3,
                technicalRaftLeaderId = RaftNodeId(localPeer.value),
                localRaftRole = RaftRole.LEADER,
                lastErrorFa = null,
                currentMonotonicMs = 42_000L,
                securityManagerRejectionsCount = 4L,
                extraSecurityRejectionsCount = 2L,
                successfulReconnectionsCount = 5L
            )
        )

        assertEquals(2, snap.verifiedPeers.size)
        assertEquals(peerA, snap.verifiedPeers[0].peerId)
        assertEquals("192.168.43.2", snap.verifiedPeers[0].listeningHost)
        assertEquals(6100, snap.verifiedPeers[0].listeningPort)
        assertEquals(peerB, snap.verifiedPeers[1].peerId)
        assertNull(snap.verifiedPeers[1].listeningHost)
        assertNull(snap.verifiedPeers[1].listeningPort)

        assertEquals(3, snap.pendingSasVerifications.size)
        assertEquals("نام از Hello", snap.pendingSasVerifications[0].peerDisplayName)
        assertEquals("سارا از اتاق", snap.pendingSasVerifications[1].peerDisplayName)
        assertNull(snap.pendingSasVerifications[2].peerDisplayName)

        assertEquals("LEADER", snap.localRaftRoleName)
        assertEquals(6L, snap.securityRejectionsCount)
        assertEquals(5L, snap.successfulReconnectionsCount)
        assertEquals(3, snap.verifiedHpkeKeyCount)
        assertEquals("CODE-123", snap.compactJoinCode)
        assertEquals(42_000L, snap.currentMonotonicMs)

        val defaultRoleSnap = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                localPeerId = localPeer,
                localPlayerId = localPlayer,
                localRaftRole = null
            )
        )
        assertEquals("NONE", defaultRoleSnap.localRaftRoleName)
    }

    @Test
    fun controller_expiresReactionsAndEmotesOnPeriodicTickWithoutSnapshotPruning() = runBlocking {
        var fakeClockMs = 10_000L
        val clock = object : RaftClock {
            override fun nowMs(): Long = fakeClockMs
        }
        val identity = InMemoryIdentityStore().getOrCreateIdentity("snap-tick-test", IdentityKeyAlgorithm.ED25519)
        val transport = TcpLocalPeerTransport(
            TcpTransportConfig(
                bindHost = "127.0.0.1",
                preferredPort = 0,
                advertisedHostOverride = "127.0.0.1"
            )
        )
        val controller = LiveSessionRuntimeController(
            transport = transport,
            gameRegistry = DefaultGameRegistry.create(),
            localIdentityHandle = identity,
            clock = clock,
            tickIntervalMs = 20L
        )
        try {
            val created = controller.createRoom(
                roomId = RoomId("JB-TICK-EXP"),
                displayName = "آرش",
                mode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
                settings = LobbySettings(selectedGameId = "chahar_barg", maxPlayers = 4)
            )
            assertTrue(created.isSuccess)

            assertTrue(controller.sendReaction("🔥").isSuccess)
            assertTrue(controller.sendTabletopEmote("fire").isSuccess)
            assertEquals(1, controller.uiState.value.activeReactions.size)
            assertEquals(1, controller.uiState.value.activeEmotes.size)

            // Advance past EMOTE_TTL_MS only -> periodic tick prunes emote while keeping reaction
            fakeClockMs += TabletopEmotes.EMOTE_TTL_MS + 10L
            delay(80L)
            assertTrue(controller.uiState.value.activeEmotes.isEmpty())
            assertEquals(1, controller.uiState.value.activeReactions.size)

            // Advance past REACTION_TTL_MS -> periodic tick prunes reaction too
            fakeClockMs += RoomSocialLimits.REACTION_TTL_MS + 10L
            delay(80L)
            assertTrue(controller.uiState.value.activeReactions.isEmpty())
        } finally {
            controller.shutdown()
            transport.shutdown()
        }
    }

    @Test
    fun build_redactsConfidentialGameStatesForLocalViewer() {
        val p1 = PlayerId("p1")
        val p2 = PlayerId("p2")
        val p3 = PlayerId("p3")
        val p4 = PlayerId("p4")
        val twoParticipants = listOf(
            GameParticipantSnapshot(p1, "علی", 1L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p2, "سارا", 2L, ParticipantStatus.ACTIVE)
        )
        val fourParticipants = twoParticipants + listOf(
            GameParticipantSnapshot(p3, "رضا", 3L, ParticipantStatus.ACTIVE),
            GameParticipantSnapshot(p4, "مریم", 4L, ParticipantStatus.ACTIVE)
        )
        val seed = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)
        val roomId = RoomId("JB-REDACT")
        val ctx2 = GameSessionContext(
            roomId = roomId,
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = p1,
            participants = twoParticipants.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )
        val ctx4 = GameSessionContext(
            roomId = roomId,
            governanceMode = RoomGovernanceMode.HOSTLESS_READY_LOCK,
            humanHostPlayerId = p1,
            participants = fourParticipants.associateBy { it.playerId },
            logIndex = 1L,
            logTerm = 1L
        )

        // 1. Bluff: hides opponent hands, center pile, and lastBatchCards
        val bluffSm = BluffStateMachine(initialParticipants = twoParticipants, matchSeed = seed)
        val firstCardCode = bluffSm.state.hands[bluffSm.state.activePlayerId]!!.first().toCode()
        bluffSm.applyCommandForActor(
            bluffSm.state.activePlayerId,
            BluffCommand.PlayClaim(listOf(firstCardCode), PlayingRank.ACE, 1_000L)
        )

        // 2. Battleship: hides enemy unsunk ships
        val bsCfg = BattleshipRulesConfig()
        val bsSm = BattleshipStateMachine(bsCfg, twoParticipants, matchSeed = seed)
        bsSm.applyCommandForActor(p1, BattleshipCommand.SubmitPlacement(BattleshipRulesEngine.generateRandomFleet(bsCfg, Random(1L))))
        bsSm.applyCommandForActor(p2, BattleshipCommand.SubmitPlacement(BattleshipRulesEngine.generateRandomFleet(bsCfg, Random(2L))))

        // 3. Kahroba: hides deck order
        val kahrobaSm = KahrobaStateMachine(initialParticipants = twoParticipants, matchSeed = seed)

        // 4. EsmFamil: hides p1's early PressStop answers from p2 during WRITING (stopThreshold > 1)
        val efSm = EsmFamilStateMachine(
            config = EsmFamilConfig(categories = listOf("اسم"), totalRounds = 1, stopThreshold = 2),
            initialParticipants = twoParticipants,
            matchSeed = seed
        )
        efSm.applyCommand(ctx2, ActionId("ef-start"), EsmFamilCommand.StartRound(1, 1_000L))
        val letter = efSm.state.currentRound!!.letter
        efSm.applyCommand(ctx2, ActionId("ef-stop"), EsmFamilCommand.PressStop(p1, 1, mapOf("اسم" to "${letter}مین"), 2_000L))

        // 5. Pantomime: hides currentWord from non-actors during ACTOR_PREVIEW
        val pmSm = PantomimeStateMachine(
            config = PantomimeRulesConfig(roundsPerTeam = 2, teamCount = 2),
            initialParticipants = fourParticipants,
            matchSeed = seed
        )
        pmSm.applyCommand(ctx4, ActionId("pm-start"), PantomimeCommand.StartMatch(p1, 1_000L))
        val pmActor = pmSm.state.activeActorPlayerId!!
        val pmNonActor = fourParticipants.first { it.playerId != pmActor }.playerId
        pmSm.applyCommand(
            ctx4,
            ActionId("pm-pick"),
            PantomimeCommand.SelectCategoryAndDifficulty(pmActor, PantomimeCategory.FOOD_DRINK, PantomimeDifficulty.EASY, 2_000L)
        )

        val snapForP2 = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                localPeerId = PeerId(p2.value),
                localPlayerId = p2,
                activeBluffState = bluffSm.state,
                activeBattleshipState = bsSm.state,
                activeKahrobaState = kahrobaSm.state,
                activeEsmFamilState = efSm.state,
                activePantomimeState = pmSm.state
            )
        )
        val bluff = checkNotNull(snapForP2.activeBluffState)
        val bs = checkNotNull(snapForP2.activeBattleshipState)
        val kahroba = checkNotNull(snapForP2.activeKahrobaState)
        val efRound = checkNotNull(snapForP2.activeEsmFamilState?.currentRound)
        assertTrue(bluff.hands[p1].orEmpty().isEmpty())
        assertTrue(bluff.centerPile.isEmpty())
        assertTrue(bluff.lastBatchCards.isEmpty())
        assertTrue(bs.boardOf(p1).ships.isEmpty())
        assertTrue(bs.boardOf(p2).ships.isNotEmpty())
        assertTrue(kahroba.decksByTier.values.all { it.isEmpty() })
        assertTrue(efRound.answersByPlayer.isEmpty())

        val snapForPmNonActor = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                localPeerId = PeerId(pmNonActor.value),
                localPlayerId = pmNonActor,
                activePantomimeState = pmSm.state
            )
        )
        val snapForPmActor = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                localPeerId = PeerId(pmActor.value),
                localPlayerId = pmActor,
                activePantomimeState = pmSm.state
            )
        )
        assertNull(snapForPmNonActor.activePantomimeState!!.currentWord)
        assertTrue(snapForPmActor.activePantomimeState!!.currentWord != null)

        // 6. Trivia: hides correctIndex & funFact during QUESTION_ACTIVE
        val trSm = TriviaStateMachine(initialParticipants = twoParticipants, matchSeed = seed)
        if (trSm.state.phase == TriviaPhase.CATEGORY_SELECTION) {
            trSm.applyCommandForActor(trSm.state.categoryPickerPlayerId, TriviaCommand.PickCategory(TriviaCategory.entries.first(), 1_000L))
        }
        val snapForTrivia = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                localPeerId = PeerId(p2.value),
                localPlayerId = p2,
                activeTriviaState = trSm.state
            )
        )
        val redactedQ = checkNotNull(snapForTrivia.activeTriviaState?.currentQuestion)
        assertEquals(-1, redactedQ.correctIndex)
        assertEquals("", redactedQ.funFact)

        // 7. SherYadetNare: hides answer from all viewers in MISSING_WORD_CHOICE, and from active player only in PARTY_RECITE
        val synChoiceSm = SherYadetNareStateMachine(
            config = SherYadetNareRulesConfig(mode = SherYadetNareMode.MISSING_WORD_CHOICE),
            initialParticipants = twoParticipants,
            matchSeed = seed
        )
        val snapChoice = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                localPeerId = PeerId(p1.value),
                localPlayerId = p1,
                activeSherYadetNareState = synChoiceSm.state
            )
        )
        val synChoicePrompt = checkNotNull(snapChoice.activeSherYadetNareState?.currentPrompt)
        assertEquals(-1, synChoicePrompt.correctOptionIndex)
        assertEquals("", synChoicePrompt.couplet.missingPhraseFa)

        val synReciteSm = SherYadetNareStateMachine(
            config = SherYadetNareRulesConfig(mode = SherYadetNareMode.PARTY_RECITE),
            initialParticipants = twoParticipants,
            matchSeed = seed
        )
        val reciteActive = synReciteSm.state.activePlayerId!!
        val reciteJudge = twoParticipants.first { it.playerId != reciteActive }.playerId
        val snapReciteActive = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                localPeerId = PeerId(reciteActive.value),
                localPlayerId = reciteActive,
                activeSherYadetNareState = synReciteSm.state
            )
        )
        val snapReciteJudge = SessionSnapshotBuilder.build(
            SessionSnapshotInput(
                localPeerId = PeerId(reciteJudge.value),
                localPlayerId = reciteJudge,
                activeSherYadetNareState = synReciteSm.state
            )
        )
        assertEquals("", snapReciteActive.activeSherYadetNareState!!.currentPrompt!!.couplet.missingPhraseFa)
        assertTrue(snapReciteJudge.activeSherYadetNareState!!.currentPrompt!!.couplet.missingPhraseFa.isNotEmpty())
    }
}
