package com.datathecodie.witgrid.engine.freecell

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FreeCellRulesTest {
    private val testPuzzle = FreeCellPuzzle(
        bankId = "fc-rules-1",
        pack = Pack.EASY,
        difficulty = "d1",
        seed = 7L,
    )

    private fun emptyState(
        tableau: List<List<Card>> = List(8) { emptyList() },
        freeCells: List<Card?> = List(4) { null },
        foundations: Map<Suit, List<Card>> = Suit.entries.associateWith { emptyList() },
        moveCount: Int = 1,
    ): FreeCellState = FreeCellState(
        puzzle = testPuzzle,
        tableau = tableau,
        freeCells = freeCells,
        foundations = foundations,
        moveCount = moveCount,
    )

    @Test
    fun tableauPlacementAllowsAnyCardOnEmptyColumnAndAlternatingDescendingOtherwise() {
        val sevenHearts = Card(7, Suit.HEARTS, true)
        assertTrue(FreeCellRules.isTableauPlacementLegal(emptyList(), sevenHearts))
        assertTrue(FreeCellRules.isTableauPlacementLegal(listOf(Card(8, Suit.SPADES, true)), sevenHearts))
        assertFalse(FreeCellRules.isTableauPlacementLegal(listOf(Card(8, Suit.DIAMONDS, true)), sevenHearts))
        assertFalse(FreeCellRules.isTableauPlacementLegal(listOf(Card(9, Suit.SPADES, true)), sevenHearts))
    }

    @Test
    fun foundationPlacementRequiresAceFirstThenSameSuitAscending() {
        val emptyFoundations = Suit.entries.associateWith { emptyList<Card>() }
        assertTrue(FreeCellRules.isFoundationPlacementLegal(emptyFoundations, Card(1, Suit.CLUBS, true)))
        assertFalse(FreeCellRules.isFoundationPlacementLegal(emptyFoundations, Card(2, Suit.CLUBS, true)))

        val clubAce = emptyFoundations + (Suit.CLUBS to listOf(Card(1, Suit.CLUBS, true)))
        assertTrue(FreeCellRules.isFoundationPlacementLegal(clubAce, Card(2, Suit.CLUBS, true)))
        assertFalse(FreeCellRules.isFoundationPlacementLegal(clubAce, Card(2, Suit.SPADES, true)))
        assertFalse(FreeCellRules.isFoundationPlacementLegal(clubAce, Card(3, Suit.CLUBS, true)))
    }

    @Test
    fun validRunChecksAlternatingDescendingFaceUpCards() {
        assertFalse(FreeCellRules.isValidRun(emptyList()))
        assertFalse(FreeCellRules.isValidRun(listOf(Card(5, Suit.HEARTS, false))))
        assertTrue(FreeCellRules.isValidRun(listOf(Card(5, Suit.HEARTS, true))))
        assertTrue(
            FreeCellRules.isValidRun(
                listOf(
                    Card(9, Suit.SPADES, true),
                    Card(8, Suit.DIAMONDS, true),
                    Card(7, Suit.CLUBS, true),
                ),
            ),
        )
        assertFalse(
            FreeCellRules.isValidRun(
                listOf(
                    Card(9, Suit.SPADES, true),
                    Card(8, Suit.CLUBS, true),
                ),
            ),
        )
        assertFalse(
            FreeCellRules.isValidRun(
                listOf(
                    Card(9, Suit.SPADES, true),
                    Card(7, Suit.DIAMONDS, true),
                ),
            ),
        )
    }

    @Test
    fun maxMovableRunSizeAppliesFreeSpaceFormulaAndExcludesEmptyTarget() {
        // 4 empty free cells, 0 empty columns -> (4 + 1) * 2^0 = 5
        val noEmptyColumns = emptyState(
            tableau = List(8) { listOf(Card(13, Suit.SPADES, true)) },
            freeCells = List(4) { null },
        )
        assertEquals(5, FreeCellRules.maxMovableRunSize(noEmptyColumns, 0))

        // 2 empty free cells, 2 empty columns (columns 6 and 7):
        // targeting non-empty column 1 uses both empty columns -> (2 + 1) * 2^2 = 12
        // targeting empty column 6 excludes column 6 itself -> (2 + 1) * 2^1 = 6
        val twoEmptyColumns = emptyState(
            tableau = List(8) { column ->
                if (column < 6) listOf(Card(13, Suit.SPADES, true)) else emptyList()
            },
            freeCells = listOf(Card(2, Suit.CLUBS, true), Card(2, Suit.HEARTS, true), null, null),
        )
        assertEquals(12, FreeCellRules.maxMovableRunSize(twoEmptyColumns, 1))
        assertEquals(6, FreeCellRules.maxMovableRunSize(twoEmptyColumns, 6))

        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.maxMovableRunSize(twoEmptyColumns, 8)
        }
    }

    @Test
    fun supermoveEnforcesFreeSpaceLimitOnTableauToTableau() {
        val threeCardRun = listOf(
            Card(6, Suit.CLUBS, true),
            Card(5, Suit.HEARTS, true),
            Card(4, Suit.SPADES, true),
        )
        val baseTableau = List(8) { column ->
            when (column) {
                0 -> threeCardRun
                1 -> listOf(Card(7, Suit.DIAMONDS, true))
                else -> listOf(Card(10, Suit.CLUBS, true))
            }
        }

        // Only 1 free cell empty and 0 empty columns -> max run is 2; moving 3 cards fails.
        val limitedState = emptyState(
            tableau = baseTableau,
            freeCells = listOf(
                Card(2, Suit.CLUBS, true),
                Card(2, Suit.DIAMONDS, true),
                Card(2, Suit.HEARTS, true),
                null,
            ),
        )
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(limitedState, CardMove.TableauToTableau(0, 0, 1))
        }
        // Moving the top 2 cards (5H, 4S) succeeds when placed on a matching 6C column.
        val twoCardTargetState = limitedState.copy(
            tableau = limitedState.tableau.toMutableList().apply {
                this[1] = listOf(Card(6, Suit.SPADES, true))
            },
        )
        val afterTwoCardMove = FreeCellRules.applyAction(
            twoCardTargetState,
            CardMove.TableauToTableau(0, 1, 1),
        )
        assertEquals(listOf(Card(6, Suit.CLUBS, true)), afterTwoCardMove.tableau[0])
        assertEquals(
            listOf(Card(6, Suit.SPADES, true), Card(5, Suit.HEARTS, true), Card(4, Suit.SPADES, true)),
            afterTwoCardMove.tableau[1],
        )

        // With 2 free cells empty -> max run is 3; moving the 3-card run onto 7D succeeds.
        val enoughFreeCells = limitedState.copy(
            freeCells = listOf(Card(2, Suit.CLUBS, true), Card(2, Suit.DIAMONDS, true), null, null),
        )
        val afterThreeCardMove = FreeCellRules.applyAction(
            enoughFreeCells,
            CardMove.TableauToTableau(0, 0, 1),
        )
        assertTrue(afterThreeCardMove.tableau[0].isEmpty())
        assertEquals(4, afterThreeCardMove.tableau[1].size)
    }

    @Test
    fun defaultCardIndexMovesTopCardAndRejectsInvalidMoves() {
        val state = emptyState(
            tableau = List(8) { column ->
                when (column) {
                    0 -> listOf(Card(9, Suit.CLUBS, true), Card(5, Suit.HEARTS, true))
                    1 -> listOf(Card(6, Suit.SPADES, true))
                    else -> emptyList()
                }
            },
        )

        val afterTopMove = FreeCellRules.applyAction(
            state,
            CardMove.TableauToTableau(fromColumn = 0, toColumn = 1),
        )
        assertEquals(listOf(Card(9, Suit.CLUBS, true)), afterTopMove.tableau[0])
        assertEquals(
            listOf(Card(6, Suit.SPADES, true), Card(5, Suit.HEARTS, true)),
            afterTopMove.tableau[1],
        )

        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(afterTopMove, CardMove.TableauToTableau(1, 0, 1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(afterTopMove, CardMove.TableauToFreeCell(2, 0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(afterTopMove, CardMove.FreeCellToTableau(0, 1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(afterTopMove, CardMove.FreeCellToFoundation(0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(afterTopMove, CardMove.FreeCellToFreeCell(0, 0))
        }
    }

    @Test
    fun deadlockIgnoresFullColumnToEmptyColumnPermutationAndDetectsLegalMoves() {
        val fullColumnToEmptyOnly = emptyState(
            tableau = listOf(
                listOf(Card(2, Suit.SPADES, true)),
                listOf(Card(2, Suit.CLUBS, true)),
                listOf(Card(2, Suit.HEARTS, true)),
                listOf(Card(2, Suit.DIAMONDS, true)),
                listOf(Card(4, Suit.SPADES, true)),
                listOf(Card(4, Suit.CLUBS, true)),
                listOf(Card(4, Suit.HEARTS, true)),
                emptyList(),
            ),
            freeCells = listOf(
                Card(6, Suit.SPADES, true),
                Card(6, Suit.CLUBS, true),
                Card(6, Suit.HEARTS, true),
                Card(6, Suit.DIAMONDS, true),
            ),
        )
        // Free cell cards can move onto the empty tableau column, so it is NOT deadlocked.
        assertFalse(FreeCellRules.isDeadlocked(fullColumnToEmptyOnly))

        // If all 4 free cells are occupied and all 8 columns are non-empty single cards with no matches,
        // it IS deadlocked.
        val stuckState = fullColumnToEmptyOnly.copy(
            tableau = fullColumnToEmptyOnly.tableau.dropLast(1) + listOf(listOf(Card(4, Suit.DIAMONDS, true))),
        )
        assertTrue(FreeCellRules.isDeadlocked(stuckState))

        // Adding an Ace on top of a column makes it not deadlocked.
        val withAce = stuckState.copy(
            tableau = stuckState.tableau.toMutableList().apply {
                this[0] = listOf(Card(2, Suit.SPADES, true), Card(1, Suit.CLUBS, true))
            },
        )
        assertFalse(FreeCellRules.isDeadlocked(withAce))
    }

    @Test
    fun stateValidationRejectsWrongSizesAndCounts() {
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellPuzzle("fc-1", Pack.EASY, "d1", 1L, size = 51)
        }
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellState(
                puzzle = testPuzzle,
                tableau = List(7) { emptyList() },
                freeCells = List(4) { null },
                foundations = Suit.entries.associateWith { emptyList() },
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellState(
                puzzle = testPuzzle,
                tableau = List(8) { emptyList() },
                freeCells = List(3) { null },
                foundations = Suit.entries.associateWith { emptyList() },
            )
        }
    }
}
