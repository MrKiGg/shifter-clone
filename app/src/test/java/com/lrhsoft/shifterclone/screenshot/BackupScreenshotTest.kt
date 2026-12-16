package com.lrhsoft.shifterclone.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.lrhsoft.shifterclone.data.BackupLogic
import com.lrhsoft.shifterclone.ui.components.BackupPreviewContent
import com.lrhsoft.shifterclone.ui.components.BackupSheetContent
import com.lrhsoft.shifterclone.ui.theme.ShifterTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Capturas de la fase de copia de seguridad: hoja y vista previa de
 * importación con conteos deterministas, en claro y oscuro. Renderizan
 * el contenido real extraído de la hoja/diálogo.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h1080dp")
class BackupScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun backupLight() = capture(dark = false, name = "backup_light.png")

    @Test
    fun backupDark() = capture(dark = true, name = "backup_dark.png")

    private fun capture(dark: Boolean, name: String) {
        composeRule.setContent {
            ShifterTheme(darkTheme = dark) {
                BackupFixture()
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/snapshots/$name")
    }
}

@Composable
private fun BackupFixture() {
    val current = BackupLogic.Counts(
        shifts = 8,
        paintedDaysByCenter = mapOf("Basurto" to 214, "Cruces" to 37),
        notes = 12,
        contracts = 2,
        patterns = 3
    )
    val incoming = BackupLogic.Counts(
        shifts = 8,
        paintedDaysByCenter = mapOf("Basurto" to 198, "Cruces" to 37),
        notes = 10,
        contracts = 2,
        patterns = 3
    )
    Column(
        modifier = Modifier
            .size(width = 412.dp, height = 1040.dp)
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(modifier = Modifier.padding(top = 20.dp)) {
                BackupSheetContent(
                    currentCounts = current,
                    previousBackupLabel = "15 de diciembre de 2026, 18:04",
                    statusMessage = null,
                    errorMessage = null,
                    onExport = {},
                    onImport = {},
                    onRestorePrevious = {},
                    onClose = {}
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                BackupPreviewContent(
                    exportedAtLabel = "16 de diciembre de 2026, 15:30",
                    incoming = incoming,
                    current = current,
                    isPreviousRestore = false,
                    onConfirm = {},
                    onCancel = {}
                )
            }
        }
    }
}
