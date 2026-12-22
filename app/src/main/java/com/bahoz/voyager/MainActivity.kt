package com.bahoz.voyager

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.bahoz.voyager.core.theme.VoyagerTheme
import com.bahoz.voyager.domain.models.AppTheme
import com.bahoz.voyager.domain.models.UserSettings
import com.bahoz.voyager.domain.repository.SettingsRepository
import com.bahoz.voyager.presentation.MainScreen
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject

class LocalizedContext(
    private val activity: ComponentActivity,
    private val configContext: Context
) : ContextWrapper(activity) {
    override fun getResources(): Resources = configContext.resources
    override fun getAssets(): AssetManager = configContext.assets
    override fun getApplicationContext(): Context = activity.applicationContext
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val userSettings by settingsRepository.userSettings.collectAsState(initial = UserSettings())
            val isSystemInDark = isSystemInDarkTheme()
            val darkTheme = when (userSettings.theme) {
                AppTheme.SYSTEM -> isSystemInDark
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
            }

            val (localizedContext, localizedConfiguration) = remember(userSettings.language) {
                if (userSettings.language == "system") {
                    Pair(this@MainActivity, resources.configuration)
                } else {
                    val locale = Locale.forLanguageTag(userSettings.language)
                    val config = Configuration(resources.configuration)
                    config.setLocale(locale)
                    val configCtx = createConfigurationContext(config)
                    val wrapped = LocalizedContext(this@MainActivity, configCtx)
                    Pair(wrapped, config)
                }
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfiguration
            ) {
                VoyagerTheme(
                    surfaceMode = userSettings.surfaceMode,
                    accentTheme = userSettings.accentTheme,
                    darkTheme = darkTheme,
                    pureBlack = userSettings.pureBlackOled
                ) {
                    MainScreen()
                }
            }
        }
    }
}
