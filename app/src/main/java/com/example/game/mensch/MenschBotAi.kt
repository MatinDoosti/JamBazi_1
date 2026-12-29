package com.example.game.mensch

import com.example.domain.model.BotDifficulty
import com.example.governance.PlayerId

/**
 * هوش مصنوعی قطعی و تاکتیکی برای بازی «منچ».
 *
 * اولویت تصمیم‌گیری در بین مهره‌های مجاز:
 * ۱. ورود به خانه پایان (+۱۲۰، و +۱۰۰۰ اگر مهره چهارم باشد و مسابقه را ببرد).
 * ۲. زدن مهره حریف (+۱۰۰ به‌اضافه میزان پیشرفت حریف تا مهره‌های نزدیک به پایان در اولویت باشند).
 * ۳. خالی کردن خانه ورود هنگام تاس ۶ یا بیرون آوردن مهره تازه از خانه مبدا (+۷۵).
 * ۴. فرار از تهدید حریفانی که ۱ تا ۶ خانه عقب‌تر روی مسیر اصلی هستند (+۳۵).
 * ۵. پیشروی امن و پرهیز از توقف ۱ تا ۶ خانه جلوتر از یک حریف در صورت وجود گزینه امن‌تر.
 */
object MenschBotAi {

    fun chooseBestMove(
        state: MenschMatchState,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): Int? {
        if (state.phase != MenschPhase.AWAITING_MOVE) return null
        val actorId = state.currentTurnPlayerId ?: return null
        val roll = state.currentRoll ?: return null
        val legal = state.legalPawnIndices
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val actorColor = state.colorByPlayer[actorId] ?: return legal.first()
        val actorPawns = state.pawnsByPlayer[actorId] ?: return legal.first()
        val alreadyFinished = MenschRules.finishedCount(actorPawns)

        val scored = legal.map { pawnIndex ->
            pawnIndex to scoreCandidateMove(
                state = state,
                actorId = actorId,
                actorColor = actorColor,
                actorPawns = actorPawns,
                alreadyFinished = alreadyFinished,
                pawnIndex = pawnIndex,
                roll = roll,
                difficulty = difficulty
            )
        }

        if (difficulty == BotDifficulty.EASY && scored.size >= 2) {
            val seed = state.turnSequenceNumber.toInt() * 73856093 xor
                (roll * 19349663) xor
                (actorId.value.hashCode() * 83492791) xor
                (scored.size * 297121507)
            if (deterministicBucket(seed) < 45) {
                val ordered = scored.sortedBy { it.second }
                return ordered[deterministicHash(seed + 13) % (ordered.size - 1)].first
            }
        }

        var bestPawnIndex = legal.first()
        var bestScore = Int.MIN_VALUE
        for ((pawnIndex, score) in scored) {
            if (score > bestScore || (score == bestScore && pawnIndex < bestPawnIndex)) {
                bestScore = score
                bestPawnIndex = pawnIndex
            }
        }
        return bestPawnIndex
    }

    internal fun scoreCandidateMove(
        state: MenschMatchState,
        actorId: PlayerId,
        actorColor: MenschColor,
        actorPawns: List<PawnPosition>,
        alreadyFinished: Int,
        pawnIndex: Int,
        roll: Int,
        difficulty: BotDifficulty = BotDifficulty.MEDIUM
    ): Int {
        val isHard = difficulty == BotDifficulty.HARD
        val fromPos = actorPawns[pawnIndex]
        val toPos = MenschRules.targetPositionForMove(fromPos, roll) ?: return Int.MIN_VALUE

        if (isHard) {
            return scoreHardExpectedValue(
                state = state,
                actorId = actorId,
                actorColor = actorColor,
                actorPawns = actorPawns,
                alreadyFinished = alreadyFinished,
                fromPos = fromPos,
                toPos = toPos,
                roll = roll
            )
        }

        var score = 0

        // ۱. ورود به خانه پایان
        if (fromPos !is PawnPosition.FinishLane && toPos is PawnPosition.FinishLane) {
            score += 120
            if (alreadyFinished + 1 >= MenschConstants.PAWNS_PER_PLAYER) {
                score += 1_000
            }
        } else if (fromPos is PawnPosition.FinishLane && toPos is PawnPosition.FinishLane) {
            // آزاد کردن جایگاه‌های ابتدایی خط پایان برای مهره‌های بعدی
            score += 25 + toPos.slot * 4
        }

        // ۲. زدن مهره حریف
        if (toPos is PawnPosition.Track) {
            val targetGlobal = MenschRules.globalTrackIndex(actorColor.entryTrackIndex, toPos.stepsFromEntry)
            var bestVictimSteps = -1
            for (oppId in state.turnOrder) {
                if (oppId == actorId) continue
                val oppColor = state.colorByPlayer[oppId] ?: continue
                val oppPawns = state.pawnsByPlayer[oppId].orEmpty()
                for (oppPos in oppPawns) {
                    if (oppPos is PawnPosition.Track) {
                        val oppGlobal = MenschRules.globalTrackIndex(oppColor.entryTrackIndex, oppPos.stepsFromEntry)
                        if (oppGlobal == targetGlobal &&
                            !MenschRules.isTrackCellSafeForDefender(oppPos, state.config)
                        ) {
                            bestVictimSteps = maxOf(bestVictimSteps, oppPos.stepsFromEntry)
                        }
                    }
                }
            }
            if (bestVictimSteps >= 0) {
                score += 100 + bestVictimSteps + if (state.config.bonusRollOnCapture) 35 else 0
            }
        }

        // ۳. بیرون آوردن مهره تازه از خانه مبدا یا خالی کردن خانه شروع هنگام تاس ۶
        if (fromPos is PawnPosition.HomeBase && toPos is PawnPosition.Track) {
            score += 75
        } else if (roll == 6 && fromPos is PawnPosition.Track && fromPos.stepsFromEntry == 0) {
            val hasWaitingPawn = actorPawns.any { it is PawnPosition.HomeBase }
            score += if (hasWaitingPawn) 75 else 30
        }

        // ۴. فرار از خطر و ارزیابی تهدید پس از حرکت (مدل ساده یک‌گام برای سطح متوسط)
        if (fromPos is PawnPosition.Track) {
            val currentGlobal = MenschRules.globalTrackIndex(actorColor.entryTrackIndex, fromPos.stepsFromEntry)
            val currentlyThreatened = countOpponentsWithinBehind(
                state = state,
                actorId = actorId,
                targetGlobalIndex = currentGlobal
            )
            if (currentlyThreatened > 0 && !MenschRules.isTrackCellSafeForDefender(fromPos, state.config)) {
                score += 35 + fromPos.stepsFromEntry / 2
            }
        }

        if (toPos is PawnPosition.Track) {
            val destGlobal = MenschRules.globalTrackIndex(actorColor.entryTrackIndex, toPos.stepsFromEntry)
            val threatensAfterMove = countOpponentsWithinBehind(
                state = state,
                actorId = actorId,
                targetGlobalIndex = destGlobal
            )
            if (!MenschRules.isTrackCellSafeForDefender(toPos, state.config)) {
                score -= threatensAfterMove * 28
            }
            // تشویق ملایم به پیشروی مهره جلویی
            score += toPos.stepsFromEntry / 3
        }

        // ۵. پاداش برای رسیدن به خانه امن در صورت فعال بودن گزینه
        if (toPos is PawnPosition.Track && MenschRules.isTrackCellSafeForDefender(toPos, state.config)) {
            score += 15
        }

        return score
    }

    /**
     * ارزیابی دقیق امید ریاضی (EV) تک‌گامه برای ربات حرفه‌ای:
     * - محاسبه دقیق احتمال خورده‌شدن در نوبت بعدی هر حریف (شامل خروج با ۶ از خانه مبدا و قانون ۳ تاس در زمین خالی).
     * - وزن‌دهی دقیق هزینه برگشت به مبدا بر اساس پیشرفت مهره (`steps + reEntryCost`) به‌جای جریمه ثابت اغراق‌شده.
     * - اولویت دادن به بستن/زدن مهره‌های نزدیک خط پایان حریف، آزادسازی خانه ورود و ورود امن به خط پایان.
     */
    private fun scoreHardExpectedValue(
        state: MenschMatchState,
        actorId: PlayerId,
        actorColor: MenschColor,
        actorPawns: List<PawnPosition>,
        alreadyFinished: Int,
        fromPos: PawnPosition,
        toPos: PawnPosition,
        roll: Int
    ): Int {
        // هزینه متوسط انتظار برای ورود مجدد به زمین (در مقیاس دهم گام: 10 = 1 خانه)
        val reEntryCost = 180
        var ev = 0

        // ۱. ورود به خط پایان یا برد فوری
        if (fromPos !is PawnPosition.FinishLane && toPos is PawnPosition.FinishLane) {
            if (alreadyFinished + 1 >= MenschConstants.PAWNS_PER_PLAYER) {
                return 100_000
            }
            // حذف کامل ریسک خورده‌شدن + تکمیل مسیر
            ev += 1_500 + toPos.slot * 40
        } else if (fromPos is PawnPosition.FinishLane && toPos is PawnPosition.FinishLane) {
            // آزاد کردن خانه‌های ابتدایی خط پایان برای مهره‌های بعدی؛ تنها در صورت عدم وجود گزینه بهتر بیرونی
            ev += 120 + toPos.slot * 25
        }

        val hasWaitingPawn = actorPawns.any { it is PawnPosition.HomeBase }
        val homeCount = actorPawns.count { it is PawnPosition.HomeBase }
        val actorTrackCount = actorPawns.count { it is PawnPosition.Track }

        // ۲. خروج مهره از خانه مبدا یا آزاد کردن خانه شروع
        if (fromPos is PawnPosition.HomeBase && toPos is PawnPosition.Track) {
            // آوردن مهره جدید باعث کاهش انسداد و افزایش انعطاف در برابر تاس‌های بعدی می‌شود
            ev += 520 + if (actorTrackCount == 0) 200 else 0
        } else if (fromPos is PawnPosition.Track && fromPos.stepsFromEntry == 0 && hasWaitingPawn) {
            // آزاد کردن خانه شروع برای خروج سریع‌تر در تاس ۶ بعدی
            ev += if (roll == 6) 480 else 160
        }

        // ۳. ارزش دقیق زدن مهره حریف (پیشرفت حریف + جریمه ورود مجدد حریف)
        var capturedAny = false
        if (toPos is PawnPosition.Track) {
            val targetGlobal = MenschRules.globalTrackIndex(actorColor.entryTrackIndex, toPos.stepsFromEntry)
            var bestVictimValue = 0
            for (oppId in state.turnOrder) {
                if (oppId == actorId) continue
                val oppColor = state.colorByPlayer[oppId] ?: continue
                for (oppPos in state.pawnsByPlayer[oppId].orEmpty()) {
                    if (oppPos is PawnPosition.Track) {
                        val oppGlobal = MenschRules.globalTrackIndex(oppColor.entryTrackIndex, oppPos.stepsFromEntry)
                        if (oppGlobal == targetGlobal &&
                            !MenschRules.isTrackCellSafeForDefender(oppPos, state.config)
                        ) {
                            capturedAny = true
                            val victimVal = oppPos.stepsFromEntry * 16 + reEntryCost +
                                if (oppPos.stepsFromEntry >= 28) 180 else 0
                            bestVictimValue = maxOf(bestVictimValue, victimVal)
                        }
                    }
                }
            }
            if (capturedAny) {
                ev += 450 + bestVictimValue + if (state.config.bonusRollOnCapture) 220 else 0
            }
        }

        // ۴. دلتا امید ریاضی خطر خورده‌شدن (احتمال دقیق در ازای هر حریف)
        val beforeRisk = if (fromPos is PawnPosition.Track &&
            !MenschRules.isTrackCellSafeForDefender(fromPos, state.config)
        ) {
            val fromGlobal = MenschRules.globalTrackIndex(actorColor.entryTrackIndex, fromPos.stepsFromEntry)
            val lossIfHit = fromPos.stepsFromEntry * 12 + reEntryCost
            val pSurvive = survivalProbability(state, actorId, fromGlobal)
            ((1.0 - pSurvive) * lossIfHit).toInt()
        } else {
            0
        }

        val afterRisk = if (toPos is PawnPosition.Track &&
            !MenschRules.isTrackCellSafeForDefender(toPos, state.config)
        ) {
            val destGlobal = MenschRules.globalTrackIndex(actorColor.entryTrackIndex, toPos.stepsFromEntry)
            val lossIfHit = toPos.stepsFromEntry * 12 + reEntryCost
            val pSurvive = survivalProbability(state, actorId, destGlobal)
            ((1.0 - pSurvive) * lossIfHit).toInt()
        } else {
            0
        }
        ev += (beforeRisk - afterRisk) * 2

        // ۵. پیشروی واقعی + ترجیح ملایم برای مهره جلوتر تا سریع‌تر به خط پایان امن برسد
        if (toPos is PawnPosition.Track) {
            val stepsGain = if (fromPos is PawnPosition.Track) toPos.stepsFromEntry - fromPos.stepsFromEntry else 0
            ev += stepsGain * 10 + toPos.stepsFromEntry * 6

            // تهدید نکردن خانه شروع خودی وقتی هنوز مهره‌ای در مبدا داریم
            if (toPos.stepsFromEntry == 0 && homeCount > 0 && fromPos !is PawnPosition.HomeBase) {
                ev -= 160
            }

            // ارزش تاکتیکی خانه امن در صورت فعال بودن گزینه
            if (MenschRules.isTrackCellSafeForDefender(toPos, state.config)) {
                ev += 140
            }

            // شانس کوچک تعقیب حریف فقط اگر خطر جدی به همراه نداشته باشد
            if (afterRisk < 120) {
                val destGlobal = MenschRules.globalTrackIndex(actorColor.entryTrackIndex, toPos.stepsFromEntry)
                ev += countAttackableOpponentsAhead(state, actorId, destGlobal, toPos.stepsFromEntry) * 35
            }
        }

        // اگر بازیکن هنوز هیچ مهره‌ای بیرون ندارد، جابجایی روی خانه امن/تعقیب اهمیت ندارد
        if (fromPos is PawnPosition.Track && toPos is PawnPosition.Track &&
            toPos.stepsFromEntry >= 30 && fromPos.stepsFromEntry < 30
        ) {
            ev += 90
        }

        return ev
    }

    /**
     * احتمال زنده ماندن یک مهره در خانه `targetGlobalIndex` پس از نوبت یک دور کامل حریفان:
     * برای هر حریف تمام نتایج تاس ۱ تا ۶ (شامل خروج با ۶ از خانه مبدا وقتی خانه شروع امن نیست) بررسی می‌شود.
     */
    private fun survivalProbability(
        state: MenschMatchState,
        actorId: PlayerId,
        targetGlobalIndex: Int
    ): Double {
        var survive = 1.0
        for (oppId in state.turnOrder) {
            if (oppId == actorId) continue
            val oppColor = state.colorByPlayer[oppId] ?: continue
            val oppPawns = state.pawnsByPlayer[oppId].orEmpty()
            val hitRolls = BooleanArray(7)
            var oppOnTrack = 0
            var oppAtHome = 0
            for (oppPos in oppPawns) {
                when (oppPos) {
                    is PawnPosition.HomeBase -> oppAtHome++
                    is PawnPosition.Track -> {
                        oppOnTrack++
                        val oppGlobal = MenschRules.globalTrackIndex(oppColor.entryTrackIndex, oppPos.stepsFromEntry)
                        val forwardSteps = (targetGlobalIndex - oppGlobal + MenschConstants.TRACK_SIZE) %
                            MenschConstants.TRACK_SIZE
                        if (forwardSteps in 1..6 && oppPos.stepsFromEntry + forwardSteps < MenschConstants.TRACK_SIZE) {
                            hitRolls[forwardSteps] = true
                        }
                    }
                    is PawnPosition.FinishLane -> Unit
                }
            }
            // اگر خانه مقصد دقیقاً خانه ورود حریف باشد و حریف مهره در مبدا داشته باشد، تاس ۶ می‌تواند ما را بزند
            val canHitByDeploy = oppAtHome > 0 && targetGlobalIndex == oppColor.entryTrackIndex
            if (canHitByDeploy) {
                hitRolls[6] = true
            }
            val singleRollHitCount = (1..6).count { hitRolls[it] }
            if (singleRollHitCount == 0) continue

            val oppHitProb = if (oppOnTrack == 0 && state.config.threeRollsWhenEmpty && canHitByDeploy) {
                // با زمین خالی و ۳ فرصت تاس، احتمال آوردن حداقل یک ۶ برابر است با 1 - (5/6)^3 ≈ 0.4213
                1.0 - (5.0 / 6.0) * (5.0 / 6.0) * (5.0 / 6.0)
            } else {
                singleRollHitCount / 6.0
            }
            survive *= (1.0 - oppHitProb)
        }
        return survive
    }

    private fun countAttackableOpponentsAhead(
        state: MenschMatchState,
        actorId: PlayerId,
        actorGlobalIndex: Int,
        actorStepsFromEntry: Int
    ): Int {
        var targets = 0
        for (oppId in state.turnOrder) {
            if (oppId == actorId) continue
            val oppColor = state.colorByPlayer[oppId] ?: continue
            for (oppPos in state.pawnsByPlayer[oppId].orEmpty()) {
                if (oppPos is PawnPosition.Track && !MenschRules.isTrackCellSafeForDefender(oppPos, state.config)) {
                    val oppGlobal = MenschRules.globalTrackIndex(oppColor.entryTrackIndex, oppPos.stepsFromEntry)
                    val forwardSteps = (oppGlobal - actorGlobalIndex + MenschConstants.TRACK_SIZE) %
                        MenschConstants.TRACK_SIZE
                    if (forwardSteps in 1..6 && actorStepsFromEntry + forwardSteps < MenschConstants.TRACK_SIZE) {
                        targets++
                    }
                }
            }
        }
        return targets
    }

    private fun countOpponentsWithinBehind(
        state: MenschMatchState,
        actorId: PlayerId,
        targetGlobalIndex: Int
    ): Int {
        var threats = 0
        for (oppId in state.turnOrder) {
            if (oppId == actorId) continue
            val oppColor = state.colorByPlayer[oppId] ?: continue
            val oppPawns = state.pawnsByPlayer[oppId].orEmpty()
            for (oppPos in oppPawns) {
                if (oppPos is PawnPosition.Track) {
                    val oppGlobal = MenschRules.globalTrackIndex(oppColor.entryTrackIndex, oppPos.stepsFromEntry)
                    val forwardSteps = (targetGlobalIndex - oppGlobal + MenschConstants.TRACK_SIZE) %
                        MenschConstants.TRACK_SIZE
                    if (forwardSteps in 1..6 && oppPos.stepsFromEntry + forwardSteps < MenschConstants.TRACK_SIZE) {
                        threats++
                    }
                }
            }
        }
        return threats
    }

    private fun deterministicBucket(seed: Int): Int = deterministicHash(seed) % 100

    private fun deterministicHash(seed: Int): Int {
        var h = seed * -1640531527
        h = h xor (h ushr 16)
        h *= 0x7feb352d
        h = h xor (h ushr 15)
        return h and 0x7FFFFFFF
    }
}
