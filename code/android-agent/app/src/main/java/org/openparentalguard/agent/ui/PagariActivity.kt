package org.openparentalguard.agent.ui

import android.content.Context
import androidx.appcompat.app.AppCompatActivity

/** Base activity that applies the user's language choice to its resources. */
open class PagariActivity : AppCompatActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LanguageStore.wrap(newBase))
    }
}
