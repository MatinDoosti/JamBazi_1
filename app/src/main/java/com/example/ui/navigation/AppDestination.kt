package com.example.ui.navigation

import com.example.game.esmfamil.EsmFamilConstants

/**
 * مسیرهای ناوبری یکپارچه «جمع‌بازی».
 */
sealed interface AppDestination {
    data object Home : AppDestination
    data object Settings : AppDestination
    data class GameDetail(val gameId: String) : AppDestination
    data class CreateRoom(val preselectedGameId: String = EsmFamilConstants.GAME_ID) : AppDestination
    data object JoinRoom : AppDestination
    data object LiveSession : AppDestination
}
