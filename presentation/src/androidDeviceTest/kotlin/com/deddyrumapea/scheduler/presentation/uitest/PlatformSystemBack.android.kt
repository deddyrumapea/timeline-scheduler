package com.deddyrumapea.scheduler.presentation.uitest

import android.view.KeyEvent
import androidx.test.platform.app.InstrumentationRegistry

actual val platformSystemBack: SystemBack? = SystemBack {
    InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
}
