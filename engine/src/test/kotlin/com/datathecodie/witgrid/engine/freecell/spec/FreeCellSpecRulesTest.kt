package com.datathecodie.witgrid.engine.freecell.spec

import com.datathecodie.witgrid.engine.cards.Card
import com.datathecodie.witgrid.engine.cards.Suit
import com.datathecodie.witgrid.engine.core.Pack
import com.datathecodie.witgrid.engine.freecell.CardMove
import com.datathecodie.witgrid.engine.freecell.FreeCellEngine
import com.datathecodie.witgrid.engine.freecell.FreeCellPuzzle
import com.datathecodie.witgrid.engine.freecell.FreeCellRules
import com.datathecodie.witgrid.engine.freecell.FreeCellState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Hand-made FreeCell layouts checked against the standard rules in plan 17.3.
 * Each expected result is explained next to its fixture.
 */
class FreeCellSpecRulesTest {
    private val puzzle = FreeCellPuzzle(
        bankId = "fc-spec-rules-1",
        pack = Pack.EASY,
        difficulty = "d1",
        seed = 3L,
    )

    private fun card(rank: Int, suit: Suit): Card = Card(rank, suit, true)

    private fun emptyFoundations(): Map<Suit, List<Card>> = Suit.entries.associateWith { emptyList<Card>() }

    private fun layout(
        tableau: List<List<Card>> = List(8) { emptyList<Card>() },
        freeCells: List<Card?> = List(4) { null },
        foundations: Map<Suit, List<Card>> = emptyFoundations(),
    ): FreeCellState = FreeCellState(
        puzzle = puzzle,
        tableau = tableau,
        freeCells = freeCells,
        foundations = foundations,
    )

    @Test
    fun tableauBuildsDownInAlternatingColours() {
        // 7H (red) onto 8S (black): one rank lower and opposite colour, so legal.
        val state = layout(
            tableau = listOf(
                listOf(card(8, Suit.SPADES)),
                listOf(card(7, Suit.HEARTS)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            ),
        )
        val afterMove = FreeCellRules.applyAction(
            state,
            CardMove.TableauToTableau(fromColumn = 1, toColumn = 0),
        )
        assertEquals(listOf(card(8, Suit.SPADES), card(7, Suit.HEARTS)), afterMove.tableau[0])
        assertTrue(afterMove.tableau[1].isEmpty())

        // 7C (black) onto 8S (black): same colour, not allowed.
        assertFalse(FreeCellRules.isTableauPlacementLegal(listOf(card(8, Suit.SPADES)), card(7, Suit.CLUBS)))
        // 7H (red) onto 9S: rank is wrong (must be exactly one lower), not allowed.
        assertFalse(FreeCellRules.isTableauPlacementLegal(listOf(card(9, Suit.SPADES)), card(7, Suit.HEARTS)))
        // 7H (red) onto 8D (red): same colour, not allowed.
        assertFalse(FreeCellRules.isTableauPlacementLegal(listOf(card(8, Suit.DIAMONDS)), card(7, Suit.HEARTS)))
    }

    @Test
    fun anyCardGoesToAnEmptyFreeCell() {
        // KS, 2D and AC each sit alone on a column; each moves into the empty free cell chosen.
        val state = layout(
            tableau = listOf(
                listOf(card(13, Suit.SPADES)),
                listOf(card(2, Suit.DIAMONDS)),
                listOf(card(1, Suit.CLUBS)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            ),
        )
        val kingMoved = FreeCellRules.applyAction(state, CardMove.TableauToFreeCell(fromColumn = 0, freeCellIndex = 0))
        assertEquals(card(13, Suit.SPADES), kingMoved.freeCells[0])
        assertTrue(kingMoved.tableau[0].isEmpty())

        val twoMoved = FreeCellRules.applyAction(kingMoved, CardMove.TableauToFreeCell(fromColumn = 1, freeCellIndex = 2))
        assertEquals(card(2, Suit.DIAMONDS), twoMoved.freeCells[2])

        val aceMoved = FreeCellRules.applyAction(twoMoved, CardMove.TableauToFreeCell(fromColumn = 2, freeCellIndex = 3))
        assertEquals(card(1, Suit.CLUBS), aceMoved.freeCells[3])
        // The three columns that held cards are now empty (8 empty columns); free cell 1 is still the only empty cell.
        assertEquals(8, aceMoved.emptyTableauColumnCount)
        assertEquals(1, aceMoved.emptyFreeCellCount)
    }

    @Test
    fun fullFreeCellsRefuseAnotherCard() {
        // All four free cells hold cards, so 9S cannot go into any of them.
        val full = layout(
            tableau = List(8) { column -> if (column == 0) listOf(card(9, Suit.SPADES)) else emptyList() },
            freeCells = listOf(card(3, Suit.CLUBS), card(4, Suit.CLUBS), card(5, Suit.CLUBS), card(6, Suit.CLUBS)),
        )
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(full, CardMove.TableauToFreeCell(fromColumn = 0, freeCellIndex = 0))
        }

        // Only cell 1 is occupied. Cell 1 refuses; cell 0 accepts.
        val oneOccupied = full.copy(freeCells = listOf(null, card(3, Suit.CLUBS), null, null))
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(oneOccupied, CardMove.TableauToFreeCell(fromColumn = 0, freeCellIndex = 1))
        }
        val accepted = FreeCellRules.applyAction(oneOccupied, CardMove.TableauToFreeCell(fromColumn = 0, freeCellIndex = 0))
        assertEquals(card(9, Suit.SPADES), accepted.freeCells[0])
    }

    @Test
    fun foundationStartsWithAceAndBuildsUpInTheSameSuit() {
        val state = layout(
            tableau = listOf(
                listOf(card(1, Suit.CLUBS)),
                listOf(card(2, Suit.SPADES)),
                listOf(card(2, Suit.CLUBS)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            ),
        )
        // 2S cannot start the spade foundation: it needs an Ace first.
        assertFalse(FreeCellRules.isFoundationPlacementLegal(state.foundations, card(2, Suit.SPADES)))
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(state, CardMove.TableauToFoundation(fromColumn = 1))
        }

        // AC starts the club foundation.
        val withAce = FreeCellRules.applyAction(state, CardMove.TableauToFoundation(fromColumn = 0))
        assertEquals(listOf(card(1, Suit.CLUBS)), withAce.foundations[Suit.CLUBS])

        // 2C follows AC in the same suit: legal.
        val withTwo = FreeCellRules.applyAction(withAce, CardMove.TableauToFoundation(fromColumn = 2))
        assertEquals(listOf(card(1, Suit.CLUBS), card(2, Suit.CLUBS)), withTwo.foundations[Suit.CLUBS])

        // 2S still cannot go up: the spade pile is empty, so it still needs an Ace first.
        assertFalse(FreeCellRules.isFoundationPlacementLegal(withTwo.foundations, card(2, Suit.SPADES)))
    }

    @Test
    fun foundationAcceptsOnlyTheNextRankOfTheSameSuit() {
        // Club pile holds AC, 2C, so the next legal card is 3C only.
        val foundations = emptyFoundations() + (Suit.CLUBS to listOf(card(1, Suit.CLUBS), card(2, Suit.CLUBS)))
        assertTrue(FreeCellRules.isFoundationPlacementLegal(foundations, card(3, Suit.CLUBS)))
        assertFalse(FreeCellRules.isFoundationPlacementLegal(foundations, card(4, Suit.CLUBS)))
        assertFalse(FreeCellRules.isFoundationPlacementLegal(foundations, card(13, Suit.CLUBS)))
        assertFalse(FreeCellRules.isFoundationPlacementLegal(foundations, card(3, Suit.HEARTS)))
    }

    @Test
    fun freeCellCardGoesToFoundationOnlyWhenItIsTheNextRank() {
        // AH in a free cell goes to the empty hearts foundation.
        val ace = layout(freeCells = listOf(card(1, Suit.HEARTS), null, null, null))
        val moved = FreeCellRules.applyAction(ace, CardMove.FreeCellToFoundation(freeCellIndex = 0))
        assertNull(moved.freeCells[0])
        assertEquals(listOf(card(1, Suit.HEARTS)), moved.foundations[Suit.HEARTS])

        // 2H in a free cell cannot go to the empty hearts foundation.
        val two = layout(freeCells = listOf(card(2, Suit.HEARTS), null, null, null))
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(two, CardMove.FreeCellToFoundation(freeCellIndex = 0))
        }
    }

    @Test
    fun anyCardGoesToAnEmptyColumnFromAFreeCell() {
        // 5S in free cell 0 moves into empty column 7.
        val fiveSpades = layout(
            tableau = List(8) { column -> if (column == 7) emptyList() else listOf(card(9, Suit.CLUBS)) },
            freeCells = listOf(card(5, Suit.SPADES), null, null, null),
        )
        val fiveMoved = FreeCellRules.applyAction(fiveSpades, CardMove.FreeCellToTableau(freeCellIndex = 0, toColumn = 7))
        assertEquals(listOf(card(5, Suit.SPADES)), fiveMoved.tableau[7])
        assertNull(fiveMoved.freeCells[0])

        // KD (a King) in free cell 1 also moves into empty column 7.
        val kingDiamonds = fiveSpades.copy(freeCells = listOf(null, card(13, Suit.DIAMONDS), null, null))
        val kingMoved = FreeCellRules.applyAction(kingDiamonds, CardMove.FreeCellToTableau(freeCellIndex = 1, toColumn = 7))
        assertEquals(listOf(card(13, Suit.DIAMONDS)), kingMoved.tableau[7])
    }

    @Test
    fun singleCardFromTableauGoesToEmptyColumn() {
        // 9C alone in column 0 moves to empty column 7.
        val state = layout(
            tableau = List(8) { column ->
                when (column) {
                    0 -> listOf(card(9, Suit.CLUBS))
                    7 -> emptyList()
                    else -> listOf(card(2, Suit.HEARTS))
                }
            },
        )
        val moved = FreeCellRules.applyAction(state, CardMove.TableauToTableau(fromColumn = 0, toColumn = 7))
        assertEquals(listOf(card(9, Suit.CLUBS)), moved.tableau[7])
        assertTrue(moved.tableau[0].isEmpty())
    }

    @Test
    fun maxMovableRunFormulaAtTheEdges() {
        // 4 empty free cells, 0 empty columns: (4 + 1) * 2^0 = 5.
        val noEmptyColumns = layout(tableau = List(8) { listOf(card(13, Suit.SPADES)) })
        assertEquals(5, FreeCellRules.maxMovableRunSize(noEmptyColumns, 0))

        // All 4 free cells full, 0 empty columns: (0 + 1) * 2^0 = 1, one card at a time.
        val noFreeSpace = noEmptyColumns.copy(
            freeCells = listOf(card(2, Suit.CLUBS), card(3, Suit.CLUBS), card(4, Suit.CLUBS), card(5, Suit.CLUBS)),
        )
        assertEquals(1, FreeCellRules.maxMovableRunSize(noFreeSpace, 3))
    }

    @Test
    fun maxMovableRunFormulaCountsEmptyColumnsButNotTheEmptyTarget() {
        // 3 empty free cells, columns 6 and 7 empty, target column 0 (not empty):
        // (3 + 1) * 2^2 = 16.
        val threeFree = layout(
            tableau = List(8) { column -> if (column < 6) listOf(card(13, Suit.SPADES)) else emptyList() },
            freeCells = listOf(card(2, Suit.CLUBS), null, null, null),
        )
        assertEquals(16, FreeCellRules.maxMovableRunSize(threeFree, 0))

        // Same layout, target column 6 (empty). Column 6 is the destination, so only column 7 counts:
        // (3 + 1) * 2^1 = 8.
        assertEquals(8, FreeCellRules.maxMovableRunSize(threeFree, 6))
    }

    @Test
    fun maxMovableRunFormulaAtTheLargestLayout() {
        // 4 empty free cells, 7 empty columns, column 0 is the only non-empty column.
        // Target 0 (not empty): (4 + 1) * 2^7 = 640.
        // Target 1 (empty): column 1 is the destination, so 6 other empty columns: (4 + 1) * 2^6 = 320.
        val sevenEmpty = layout(
            tableau = List(8) { column -> if (column == 0) listOf(card(13, Suit.SPADES)) else emptyList() },
        )
        assertEquals(640, FreeCellRules.maxMovableRunSize(sevenEmpty, 0))
        assertEquals(320, FreeCellRules.maxMovableRunSize(sevenEmpty, 1))
    }

    @Test
    fun runMoveAllowedUpToTheLimitAndRefusedOneCardOver() {
        // Column 0 holds the run 9S 8H 7C 6D 5S. Three free cells occupied, one empty.
        // Column 7 is the only empty column and it is not the target.
        // Limit = (1 + 1) * 2^1 = 4.
        val state = layout(
            tableau = List(8) { column ->
                when (column) {
                    0 -> listOf(card(9, Suit.SPADES), card(8, Suit.HEARTS), card(7, Suit.CLUBS), card(6, Suit.DIAMONDS), card(5, Suit.SPADES))
                    1 -> listOf(card(9, Suit.CLUBS))
                    2 -> listOf(card(13, Suit.SPADES))
                    3 -> listOf(card(13, Suit.DIAMONDS))
                    4 -> listOf(card(13, Suit.CLUBS))
                    5 -> listOf(card(13, Suit.HEARTS))
                    6 -> listOf(card(1, Suit.SPADES))
                    else -> emptyList()
                }
            },
            freeCells = listOf(card(12, Suit.HEARTS), card(11, Suit.DIAMONDS), card(3, Suit.CLUBS), null),
        )
        assertEquals(4, FreeCellRules.maxMovableRunSize(state, 1))

        // Five cards (cardIndex 0) is one over the limit: refused.
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(state, CardMove.TableauToTableau(fromColumn = 0, cardIndex = 0, toColumn = 1))
        }

        // Four cards (cardIndex 1: 8H 7C 6D 5S) onto 9C is exactly the limit: accepted.
        val moved = FreeCellRules.applyAction(state, CardMove.TableauToTableau(fromColumn = 0, cardIndex = 1, toColumn = 1))
        assertEquals(listOf(card(9, Suit.SPADES)), moved.tableau[0])
        assertEquals(
            listOf(card(9, Suit.CLUBS), card(8, Suit.HEARTS), card(7, Suit.CLUBS), card(6, Suit.DIAMONDS), card(5, Suit.SPADES)),
            moved.tableau[1],
        )
    }

    @Test
    fun runMoveToEmptyColumnDoesNotCountTheTargetAsEmpty() {
        // Column 0 holds 9S 8H 7C 6D 5S. One free cell empty. Columns 1..6 non-empty, column 7 is the target.
        // Limit = (1 + 1) * 2^0 = 2, because column 7 is the destination and does not count as an empty column.
        val state = layout(
            tableau = List(8) { column ->
                when (column) {
                    0 -> listOf(card(9, Suit.SPADES), card(8, Suit.HEARTS), card(7, Suit.CLUBS), card(6, Suit.DIAMONDS), card(5, Suit.SPADES))
                    7 -> emptyList()
                    else -> listOf(card(13, Suit.CLUBS))
                }
            },
            freeCells = listOf(card(12, Suit.HEARTS), card(11, Suit.DIAMONDS), card(3, Suit.CLUBS), null),
        )
        assertEquals(2, FreeCellRules.maxMovableRunSize(state, 7))

        // Three cards (cardIndex 2: 7C 6D 5S) into the empty column: refused.
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(state, CardMove.TableauToTableau(fromColumn = 0, cardIndex = 2, toColumn = 7))
        }

        // Two cards (cardIndex 3: 6D 5S) into the empty column: accepted.
        val moved = FreeCellRules.applyAction(state, CardMove.TableauToTableau(fromColumn = 0, cardIndex = 3, toColumn = 7))
        assertEquals(listOf(card(6, Suit.DIAMONDS), card(5, Suit.SPADES)), moved.tableau[7])
    }

    @Test
    fun illegalTableauMoveOntoSameColourIsRefused() {
        // 7C onto 8S: same colour.
        val state = layout(
            tableau = listOf(
                listOf(card(8, Suit.SPADES)),
                listOf(card(7, Suit.CLUBS)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            ),
        )
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(state, CardMove.TableauToTableau(fromColumn = 1, toColumn = 0))
        }
    }

    @Test
    fun illegalTableauMoveWithWrongRankIsRefused() {
        // 7H onto 9S: rank is not one lower.
        val state = layout(
            tableau = listOf(
                listOf(card(9, Suit.SPADES)),
                listOf(card(7, Suit.HEARTS)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            ),
        )
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(state, CardMove.TableauToTableau(fromColumn = 1, toColumn = 0))
        }
    }

    @Test
    fun illegalMoveFromEmptyColumnIsRefused() {
        val state = layout()
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(state, CardMove.TableauToFreeCell(fromColumn = 0, freeCellIndex = 0))
        }
    }

    @Test
    fun illegalFoundationMoveOfNonAceIntoEmptyFoundationIsRefused() {
        // 2H on top of column 0 with the hearts foundation empty.
        val state = layout(
            tableau = listOf(
                listOf(card(2, Suit.HEARTS)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            ),
        )
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(state, CardMove.TableauToFoundation(fromColumn = 0))
        }
    }

    @Test
    fun illegalFoundationMoveOfWrongSuitIsRefused() {
        // Club pile holds AC. 2S on top of column 0 cannot follow it.
        val state = layout(
            tableau = listOf(
                listOf(card(2, Suit.SPADES)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            ),
            foundations = emptyFoundations() + (Suit.CLUBS to listOf(card(1, Suit.CLUBS))),
        )
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(state, CardMove.TableauToFoundation(fromColumn = 0))
        }
    }

    @Test
    fun illegalFreeCellToTableauOntoSameRankIsRefused() {
        // 6H in a free cell cannot go onto 6S: it must go onto a 7.
        val state = layout(
            tableau = listOf(
                listOf(card(6, Suit.SPADES)),
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(),
            ),
            freeCells = listOf(card(6, Suit.HEARTS), null, null, null),
        )
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(state, CardMove.FreeCellToTableau(freeCellIndex = 0, toColumn = 0))
        }
    }

    @Test
    fun illegalFreeCellToOccupiedFreeCellIsRefused() {
        val state = layout(freeCells = listOf(card(4, Suit.HEARTS), card(5, Suit.CLUBS), null, null))
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(state, CardMove.FreeCellToFreeCell(fromIndex = 0, toIndex = 1))
        }
    }

    @Test
    fun illegalColumnNumberIsRefused() {
        // Invalid input throws IllegalArgumentException (plan engine contract), not a silent no-op.
        val state = layout()
        assertThrows(IllegalArgumentException::class.java) {
            FreeCellRules.applyAction(state, CardMove.TableauToFreeCell(fromColumn = 8, freeCellIndex = 0))
        }
    }

    @Test
    fun winWhenAll52CardsAreOnFoundations() {
        // Clubs, diamonds and spades each hold 13 cards. Hearts hold 12, and KH sits on top of column 0.
        val foundations = mapOf(
            Suit.CLUBS to (1..13).map { card(it, Suit.CLUBS) },
            Suit.DIAMONDS to (1..13).map { card(it, Suit.DIAMONDS) },
            Suit.SPADES to (1..13).map { card(it, Suit.SPADES) },
            Suit.HEARTS to (1..12).map { card(it, Suit.HEARTS) },
        )
        val almostWon = layout(
            tableau = List(8) { column -> if (column == 0) listOf(card(13, Suit.HEARTS)) else emptyList() },
            foundations = foundations,
        )
        // 51 cards on foundations and nothing else on the board (KH is missing): not won.
        val withoutKing = almostWon.copy(tableau = List(8) { emptyList<Card>() })
        assertFalse(FreeCellRules.isWon(withoutKing))
        assertFalse(FreeCellEngine.isWon(puzzle, withoutKing))

        // KH moves to the hearts foundation: all 52 cards on foundations, so won.
        assertFalse(FreeCellRules.isWon(almostWon))
        val won = FreeCellRules.applyAction(almostWon, CardMove.TableauToFoundation(fromColumn = 0))
        assertEquals(52, won.totalFoundationCards)
        assertTrue(FreeCellRules.isWon(won))
        assertTrue(FreeCellEngine.isWon(puzzle, won))
    }
}
