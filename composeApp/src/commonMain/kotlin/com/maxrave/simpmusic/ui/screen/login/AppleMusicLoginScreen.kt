package com.maxrave.simpmusic.ui.screen.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.maxrave.domain.repository.BrowserLoginTarget
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.openUrl
import com.maxrave.simpmusic.expect.ui.PlatformWebView
import com.maxrave.simpmusic.expect.ui.createWebViewCookieManager
import com.maxrave.simpmusic.extension.ultraThinBarStyle
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.component.DevLogInBottomSheet
import com.maxrave.simpmusic.ui.component.DevLogInType
import com.maxrave.simpmusic.ui.component.RippleIconButton
import com.maxrave.simpmusic.ui.icon.ArrowBackIosNew
import com.maxrave.simpmusic.ui.icon.LogoDev
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.BrowserLoginViewModel
import com.maxrave.simpmusic.viewModel.LogInViewModel
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.apple_music_checking
import simpmusic.composeapp.generated.resources.apple_music_desktop_steps
import simpmusic.composeapp.generated.resources.apple_music_open_site
import simpmusic.composeapp.generated.resources.apple_music_paste
import simpmusic.composeapp.generated.resources.apple_music_refused
import simpmusic.composeapp.generated.resources.log_in_to_apple_music
import simpmusic.composeapp.generated.resources.login_success

private const val APPLE_MUSIC_SITE = "https://music.apple.com"

// Signed out, this page asks for a sign-in at once instead of showing Apple's shop window.
private const val APPLE_MUSIC_LOGIN_URL = "$APPLE_MUSIC_SITE/library/all-playlists"
private const val APPLE_SESSION_COOKIE = "media-user-token"
private const val COOKIE_CHECK_MS = 1_000L
private const val RETRY_REFUSED_MS = 15_000L

/**
 * Signs in to Apple Music for importing a library. Apple's web player keeps its session in the
 * [APPLE_SESSION_COOKIE] cookie, and that cookie is all this takes: the password is typed on Apple's
 * own page. The way in follows Mochy Music (GPL-3.0, github.com/realidkroo/Mochy-Music).
 *
 * On Desktop there is no embedded browser, so the cookie is imported from an installed one, or pasted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleMusicLoginScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    viewModel: LogInViewModel = koinViewModel(),
    hideBottomNavigation: () -> Unit,
    showBottomNavigation: () -> Unit,
) {
    val hazeState = rememberHazeState()
    val coroutineScope = rememberCoroutineScope()
    var pasteSheet by rememberSaveable { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    val browserViewModel = if (getPlatform() == Platform.Desktop) koinViewModel<BrowserLoginViewModel>() else null
    val browserState = browserViewModel?.state?.collectAsStateWithLifecycle()?.value
    val isMacOS = browserViewModel != null && getPlatform().osName().lowercase().let { "mac" in it || "darwin" in it }

    LaunchedEffect(Unit) { hideBottomNavigation() }
    DisposableEffect(Unit) { onDispose { showBottomNavigation() } }

    /** Leaves the screen when Apple accepts [token]. */
    suspend fun signIn(token: String): Boolean {
        checking = true
        val accepted = viewModel.signInAppleMusic(token)
        checking = false
        viewModel.makeToast(getString(if (accepted) Res.string.login_success else Res.string.apple_music_refused))
        if (accepted) navController.navigateUp()
        return accepted
    }

    LaunchedEffect(browserViewModel) { browserViewModel?.refresh(BrowserLoginTarget.APPLE_MUSIC) }
    if (browserViewModel != null && isMacOS) {
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { browserViewModel.onResumeAfterFileAccess() }
    }

    Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(innerPadding.calculateTopPadding() + 64.dp))
            if (browserViewModel != null && browserState != null) {
                if (!browserState.loading && browserState.profiles.isEmpty() && browserState.error == null) {
                    DesktopSteps(
                        bottomPadding = innerPadding.calculateBottomPadding(),
                        onOpenSite = { openUrl(APPLE_MUSIC_LOGIN_URL) },
                        onPaste = { pasteSheet = true },
                    )
                } else {
                    BrowserLoginPanel(
                        state = browserState,
                        target = BrowserLoginTarget.APPLE_MUSIC,
                        bottomPadding = innerPadding.calculateBottomPadding(),
                        isMacOS = isMacOS,
                        onRefresh = browserViewModel::refresh,
                        onOpenFileAccess = {
                            browserViewModel.onFileAccessRequested()
                            openUrl("x-apple.systempreferences:com.apple.preference.security?Privacy_AllFiles")
                        },
                        onSelect = { profile ->
                            browserViewModel.importProfile(profile, BrowserLoginTarget.APPLE_MUSIC) { cookies ->
                                cookies.cookie.appleSession()?.let { signIn(it) } == true
                            }
                        },
                    )
                }
            } else {
                AndroidSignIn(signIn = { signIn(it) })
            }
        }

        if (checking) {
            Row(
                Modifier.align(Alignment.Center).padding(24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(24.dp))
                Text(stringResource(Res.string.apple_music_checking), style = typo().bodyMedium)
            }
        }

        TopAppBar(
            modifier = Modifier.align(Alignment.TopCenter).hazeBlur(HazeInput.Sources(hazeState), ultraThinBarStyle()),
            title = { Text(stringResource(Res.string.log_in_to_apple_music), style = typo().titleMedium) },
            navigationIcon = {
                Box(Modifier.padding(horizontal = 5.dp)) {
                    RippleIconButton(SimpIcons.ArrowBackIosNew, Modifier.size(32.dp), true, tint = MaterialTheme.colorScheme.onSurface) {
                        navController.navigateUp()
                    }
                }
            },
            actions = {
                IconButton(onClick = { pasteSheet = true }, enabled = !checking) {
                    Icon(SimpIcons.LogoDev, stringResource(Res.string.apple_music_paste))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
    }

    if (pasteSheet) {
        DevLogInBottomSheet(
            onDismiss = { pasteSheet = false },
            onDone = { token ->
                pasteSheet = false
                coroutineScope.launch { signIn(token) }
            },
            type = DevLogInType.AppleMusic,
        )
    }
}

/**
 * Apple's own page. It signs in without loading a new page, so the cookie is looked for every second
 * rather than when a page finishes.
 */
@Composable
private fun AndroidSignIn(signIn: suspend (String) -> Boolean) {
    // Asking for cookies before the WebView has started would load it on the main thread.
    var pageLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(pageLoaded) {
        if (!pageLoaded) return@LaunchedEffect
        val cookies = createWebViewCookieManager()
        while (true) {
            val token = cookies.getCookie(APPLE_MUSIC_SITE).appleSession()
            when {
                token == null -> delay(COOKIE_CHECK_MS)
                signIn(token) -> return@LaunchedEffect
                else -> delay(RETRY_REFUSED_MS)
            }
        }
    }
    PlatformWebView(initUrl = APPLE_MUSIC_LOGIN_URL, allowPopups = true) { pageLoaded = true }
}

@Composable
private fun DesktopSteps(
    bottomPadding: androidx.compose.ui.unit.Dp,
    onOpenSite: () -> Unit,
    onPaste: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 16.dp, bottom = bottomPadding + 24.dp),
    ) {
        Text(
            stringResource(Res.string.apple_music_desktop_steps),
            style = typo().bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onOpenSite) { Text(stringResource(Res.string.apple_music_open_site), color = LocalContentColor.current) }
            OutlinedButton(onClick = onPaste) { Text(stringResource(Res.string.apple_music_paste), color = LocalContentColor.current) }
        }
    }
}

/** The session out of a `name=value; name=value` cookie header, or null while signed out. */
private fun String.appleSession(): String? =
    split(';')
        .map { it.trim() }
        .firstOrNull { it.startsWith("$APPLE_SESSION_COOKIE=") }
        ?.substringAfter('=')
        ?.takeIf { it.isNotBlank() }
