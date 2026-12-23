package com.lrhsoft.shifterclone.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lrhsoft.shifterclone.data.CarteleraParser
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.ui.components.CarteleraPreviewContent
import com.lrhsoft.shifterclone.ui.components.CarteleraPreviewState
import com.lrhsoft.shifterclone.ui.theme.ShifterTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.YearMonth

/**
 * Captura de la vista previa de cartelera con el ejemplo de enero
 * 2027 (Plan real) y un día dudoso para ver el borde ámbar.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h1100dp")
class CarteleraScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun enero2027Cells(): List<CarteleraParser.Cell> {
        val codes = listOf(
            "D", "D", "D", "M", "M", "D", "M", "M", "M", "D",
            "IG", "BT", "M", "M", "M", "D", "D", "BT", "IG", "BT",
            "M", "M", "D", "D", "M", "BT", "IG", "BT", "M", "D", "D"
        )
        return codes.mapIndexed { index, name ->
            CarteleraParser.Cell(
                day = index + 1,
                code = CarteleraParser.Code.valueOf(name),
                doubtful = index + 1 == 11
            )
        }
    }

    @Test
    fun carteleraPreview() {
        val cells = enero2027Cells()
        composeRule.setContent {
            ShifterTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(top = 16.dp)
                ) {
                    CarteleraPreviewContent(
                        preview = CarteleraPreviewState(
                            yearMonth = YearMonth.of(2027, 1),
                            center = "Basurto",
                            cells = cells
                        ),
                        shifts = Shift.DEFAULT_SHIFTS,
                        onCycleDay = {},
                        onConfirm = {},
                        onCancel = {}
                    )
                }
            }
        }
        composeRule.onNodeWithTag("cartelera-preview")
            .captureRoboImage("src/test/snapshots/cartelera_preview.png")
    }

    /** Sin turno BT: días BT en ámbar y elección explícita. */
    @Test
    fun carteleraPreviewSinBt() {
        val cells = enero2027Cells()
        composeRule.setContent {
            ShifterTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(top = 16.dp)
                ) {
                    CarteleraPreviewContent(
                        preview = CarteleraPreviewState(
                            yearMonth = YearMonth.of(2027, 1),
                            center = "Basurto",
                            cells = cells
                        ),
                        shifts = Shift.DEFAULT_SHIFTS
                            .filter { it.abbreviation != "BT" },
                        onCycleDay = {},
                        onConfirm = {},
                        onCancel = {}
                    )
                }
            }
        }
        composeRule.onNodeWithTag("cartelera-preview")
            .captureRoboImage("src/test/snapshots/cartelera_preview_sin_bt.png")
    }
}
