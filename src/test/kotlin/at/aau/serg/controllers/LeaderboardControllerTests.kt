package at.aau.serg.controllers

import at.aau.serg.models.GameResult
import at.aau.serg.services.GameResultService
import org.junit.jupiter.api.BeforeEach
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import kotlin.test.Test
import kotlin.test.assertEquals
import org.mockito.Mockito.`when` as whenever // when is a reserved keyword in Kotlin

class LeaderboardControllerTests {

    private lateinit var mockedService: GameResultService
    private lateinit var controller: LeaderboardController

    @BeforeEach
    fun setup() {
        mockedService = mock<GameResultService>()
        controller = LeaderboardController(mockedService)
    }

    // ── no rank param: full leaderboard ──────────────────────────────────────

    @Test
    fun test_getLeaderboard_correctScoreSorting() {
        val first = GameResult(1, "first", 20, 20.0)
        val second = GameResult(2, "second", 15, 10.0)
        val third = GameResult(3, "third", 10, 15.0)

        whenever(mockedService.getGameResults()).thenReturn(listOf(second, first, third))

        val res = controller.getLeaderboard(null)

        verify(mockedService).getGameResults()
        val body = res.body!! // assertNotNull()
        assertEquals(3, body.size)
        assertEquals(first, body[0])
        assertEquals(second, body[1])
        assertEquals(third, body[2])
    }

    @Test
    fun test_getLeaderboard_sameScore_CorrectTimeSorting() {
        val first = GameResult(1, "first", 20, 20.0)
        val second = GameResult(2, "second", 20, 10.0)
        val third = GameResult(3, "third", 20, 15.0)

        whenever(mockedService.getGameResults()).thenReturn(listOf(second, first, third))

        val res = controller.getLeaderboard(null)

        verify(mockedService).getGameResults()
        val body = res.body!! // assertNotNull()
        assertEquals(3, body.size)
        assertEquals(second, body[0])
        assertEquals(third, body[1])
        assertEquals(first, body[2])
    }

    // ── rank param: window around the requested rank ──────────────────────────

    @Test
    fun test_getLeaderboard_rank_middleOfList_returnsSevenEntries() {
        // 10 players sorted p1...p10 by descending score.
        // Asking for rank 5 (index 4) → window indices 1..7 = 7 entries.
        val players = (1..10).map { GameResult(it.toLong(), "p$it", 100 - it * 10, it.toDouble()) }
        whenever(mockedService.getGameResults()).thenReturn(players)

        val res = controller.getLeaderboard(5)

        assertEquals(200, res.statusCode.value())
        val body = res.body!!
        assertEquals(7, body.size)
        assertEquals(players[1], body[0]) // rank 2 — 3 above the target
        assertEquals(players[4], body[3]) // rank 5 — the requested entry
        assertEquals(players[7], body[6]) // rank 8 — 3 below the target
    }

    @Test
    fun test_getLeaderboard_rank_nearTop_returnsFewerAbove() {
        // 5 players. Asking for rank 2 (index 1) → from=max(0,-2)=0, to=min(4,4)=4.
        // Window is indices 0..4 = all 5 players (only 1 above the target, not 3).
        val players = (1..5).map { GameResult(it.toLong(), "p$it", 100 - it * 10, it.toDouble()) }
        whenever(mockedService.getGameResults()).thenReturn(players)

        val res = controller.getLeaderboard(2)

        assertEquals(200, res.statusCode.value())
        val body = res.body!!
        assertEquals(5, body.size)
        assertEquals(players[0], body[0]) // rank 1 — only 1 entry above
        assertEquals(players[1], body[1]) // rank 2 — the requested entry
    }

    @Test
    fun test_getLeaderboard_rank_nearBottom_returnsFewerBelow() {
        // 5 players. Asking for rank 4 (index 3) → from=max(0,0)=0, to=min(4,6)=4.
        // Window is indices 0..4 = all 5 players (only 1 below the target, not 3).
        val players = (1..5).map { GameResult(it.toLong(), "p$it", 100 - it * 10, it.toDouble()) }
        whenever(mockedService.getGameResults()).thenReturn(players)

        val res = controller.getLeaderboard(4)

        assertEquals(200, res.statusCode.value())
        val body = res.body!!
        assertEquals(5, body.size)
        assertEquals(players[3], body[3]) // rank 4 — the requested entry
        assertEquals(players[4], body[4]) // rank 5 — only 1 entry below
    }

    // ── rank param: invalid values → HTTP 400 ────────────────────────────────

    @Test
    fun test_getLeaderboard_rankZero_returns400() {
        whenever(mockedService.getGameResults()).thenReturn(listOf(GameResult(1, "p", 10, 5.0)))

        val res = controller.getLeaderboard(0)

        assertEquals(400, res.statusCode.value())
    }

    @Test
    fun test_getLeaderboard_rankNegative_returns400() {
        whenever(mockedService.getGameResults()).thenReturn(listOf(GameResult(1, "p", 10, 5.0)))

        val res = controller.getLeaderboard(-1)

        assertEquals(400, res.statusCode.value())
    }

    @Test
    fun test_getLeaderboard_rankTooLarge_returns400() {
        whenever(mockedService.getGameResults()).thenReturn(listOf(GameResult(1, "p", 10, 5.0)))

        val res = controller.getLeaderboard(5) // only 1 entry in the list

        assertEquals(400, res.statusCode.value())
    }

}
