package com.bruhmomentumtr.wearfiles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SafDiagnosticsTest {

    @Test
    fun diagnostic_identifiesWearFilesWinner() {
        val selfHandler = IntentHandlerInfo(
            packageName = "com.bruhmomentumtr.wearfiles",
            activityName = "com.bruhmomentumtr.wearfiles.PickActivity",
            priority = 0,
            isSystemApp = false,
            isSelf = true
        )
        val diag = SafIntentDiagnostic(
            label = "OPEN_DOCUMENT",
            action = "android.intent.action.OPEN_DOCUMENT",
            resolvedWinner = selfHandler,
            allHandlers = listOf(selfHandler)
        )

        assertTrue(diag.isWearFilesWinning)
        assertNull(diag.blockingPackage)
    }

    @Test
    fun diagnostic_detectsBlockingSystemStubPackage() {
        val stubHandler = IntentHandlerInfo(
            packageName = "com.google.android.documentsui",
            activityName = "com.android.documentsui.picker.PickActivity",
            priority = 100,
            isSystemApp = true,
            isSelf = false
        )
        val selfHandler = IntentHandlerInfo(
            packageName = "com.bruhmomentumtr.wearfiles",
            activityName = "com.bruhmomentumtr.wearfiles.PickActivity",
            priority = 0,
            isSystemApp = false,
            isSelf = true
        )
        val diag = SafIntentDiagnostic(
            label = "OPEN_DOCUMENT",
            action = "android.intent.action.OPEN_DOCUMENT",
            resolvedWinner = stubHandler,
            allHandlers = listOf(stubHandler, selfHandler)
        )

        assertFalse(diag.isWearFilesWinning)
        assertEquals("com.google.android.documentsui", diag.blockingPackage)
    }

    @Test
    fun diagnostic_doesNotFlagAndroidChooserAsBlocker() {
        val chooserHandler = IntentHandlerInfo(
            packageName = "android",
            activityName = "com.android.internal.app.ResolverActivity",
            priority = 0,
            isSystemApp = true,
            isSelf = false
        )
        val diag = SafIntentDiagnostic(
            label = "GET_CONTENT",
            action = "android.intent.action.GET_CONTENT",
            resolvedWinner = chooserHandler,
            allHandlers = listOf(chooserHandler)
        )

        assertFalse(diag.isWearFilesWinning)
        assertNull(diag.blockingPackage)
    }
}
