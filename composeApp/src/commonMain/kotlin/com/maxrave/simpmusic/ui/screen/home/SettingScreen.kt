package com.maxrave.simpmusic.ui.screen.home

import com.maxrave.simpmusic.ui.component.namecard.rememberNameCardPull
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.maxrave.simpmusic.ui.theme.LocalDesktopShell
import simpmusic.composeapp.generated.resources.personal_tools_shown
import simpmusic.composeapp.generated.resources.personal_tools_hidden
import simpmusic.composeapp.generated.resources.check_for_update_description
import simpmusic.composeapp.generated.resources.ai_translation_off
import simpmusic.composeapp.generated.resources.ai_translation_on
import simpmusic.composeapp.generated.resources.ai_translation_not_set_up
import simpmusic.composeapp.generated.resources.ai_translation
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.eygraber.uri.toKmpUri
import com.maxrave.common.LIMIT_CACHE_SIZE
import com.maxrave.common.QUALITY
import com.maxrave.common.SUPPORTED_LANGUAGE
import com.maxrave.common.SUPPORTED_LOCATION
import com.maxrave.common.SponsorBlockType
import com.maxrave.domain.data.model.lyrics.RomanizationDictionaryState
import com.maxrave.domain.data.model.lyrics.RomanizationLanguage
import com.maxrave.domain.extension.now
import com.maxrave.domain.data.model.librarysync.LibrarySyncProblem
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.domain.manager.DataStoreManager.Values.TRUE
import com.maxrave.domain.repository.ImportProgress
import com.maxrave.domain.utils.LocalResource
import com.maxrave.logger.Logger
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.carmode.CarModeDownloads
import com.maxrave.simpmusic.carmode.carModeOfflineSummary
import com.maxrave.simpmusic.expect.ui.LedStripSettingItems
import com.maxrave.simpmusic.expect.ui.LoginSyncDialog
import com.maxrave.simpmusic.expect.ui.PlatformBackHandler
import com.maxrave.simpmusic.expect.ui.LibrarySyncDialog
import com.maxrave.simpmusic.expect.ui.syncedAgo
import com.maxrave.simpmusic.expect.ui.filePickerResult
import com.maxrave.simpmusic.expect.ui.fileSaverResult
import com.maxrave.simpmusic.expect.ui.isLyricsBlurSupported
import com.maxrave.simpmusic.expect.ui.openEqResult
import com.maxrave.simpmusic.expect.ui.rememberLocalNetworkPermission
import com.maxrave.simpmusic.extension.barBlurStyle
import com.maxrave.simpmusic.extension.bytesToMB
import com.maxrave.simpmusic.extension.displayString
import com.maxrave.simpmusic.extension.isTwoLetterCode
import com.maxrave.simpmusic.extension.isValidProxyHost
import com.maxrave.simpmusic.extension.titleMarquee
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.playbacksync.PlaybackSyncSettingItems
import com.maxrave.simpmusic.lyricsfix.CommunityLyricsFixesItem
import com.maxrave.simpmusic.lyricsfix.LyricsFixesAdminKeyItem
import com.maxrave.simpmusic.ui.component.ActionButton
import com.maxrave.simpmusic.ui.component.CenterLoadingBox
import com.maxrave.simpmusic.ui.component.EndOfPage
import com.maxrave.simpmusic.ui.component.LoadingDialog
import com.maxrave.simpmusic.ui.component.RippleIconButton
import com.maxrave.simpmusic.ui.component.LyricsOffsetDialog
import com.maxrave.simpmusic.ui.component.SettingAlertDialog
import com.maxrave.simpmusic.ui.component.SettingBasicDialog
import com.maxrave.simpmusic.ui.component.SettingChoiceDialog
import com.maxrave.simpmusic.ui.component.SettingMultiChoiceDialog
import com.maxrave.simpmusic.ui.component.languageName
import com.maxrave.simpmusic.ui.component.languageNativeName
import com.maxrave.simpmusic.ui.component.namedLanguageCodes
import com.maxrave.simpmusic.ui.component.countryFlag
import com.maxrave.simpmusic.ui.component.countryName
import com.maxrave.simpmusic.ui.component.SettingGroup
import com.maxrave.simpmusic.ui.component.LocalSettingSearch
import com.maxrave.simpmusic.ui.component.SearchTextField
import com.maxrave.simpmusic.ui.component.searchKey
import com.maxrave.simpmusic.ui.component.settingShown
import com.maxrave.simpmusic.ui.component.settingGroupBackground
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.layout.Layout
import simpmusic.composeapp.generated.resources.search_settings
import simpmusic.composeapp.generated.resources.no_results_found
import com.maxrave.simpmusic.ui.component.SettingItem
import com.maxrave.simpmusic.ui.icon.Search
import com.maxrave.simpmusic.ui.icon.Abc
import com.maxrave.simpmusic.ui.icon.Album
import com.maxrave.simpmusic.ui.icon.Animation
import com.maxrave.simpmusic.ui.icon.ArrowBackIosNew
import com.maxrave.simpmusic.ui.icon.AutoAwesome
import com.maxrave.simpmusic.ui.icon.AvTimer
import com.maxrave.simpmusic.ui.icon.Backup
import com.maxrave.simpmusic.ui.icon.Block
import com.maxrave.simpmusic.ui.icon.CalendarToday
import com.maxrave.simpmusic.ui.icon.Close
import com.maxrave.simpmusic.ui.icon.Code
import com.maxrave.simpmusic.ui.icon.CompareArrows
import com.maxrave.simpmusic.ui.icon.DarkMode
import com.maxrave.simpmusic.ui.icon.DataUsage
import com.maxrave.simpmusic.ui.icon.Delete
import com.maxrave.simpmusic.ui.icon.DirectionsCar
import com.maxrave.simpmusic.ui.icon.Dns
import com.maxrave.simpmusic.ui.icon.Download
import com.maxrave.simpmusic.ui.icon.DownloadForOffline
import com.maxrave.simpmusic.ui.icon.Error
import com.maxrave.simpmusic.ui.icon.Explicit
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.FileOpen
import com.maxrave.simpmusic.ui.icon.Flag
import com.maxrave.simpmusic.ui.icon.FormatListBulleted
import com.maxrave.simpmusic.ui.icon.GraphicEq
import com.maxrave.simpmusic.ui.icon.Groups
import com.maxrave.simpmusic.ui.icon.Headphones
import com.maxrave.simpmusic.ui.icon.History
import com.maxrave.simpmusic.ui.icon.Info
import com.maxrave.simpmusic.ui.icon.Insights
import com.maxrave.simpmusic.ui.icon.Key
import com.maxrave.simpmusic.ui.icon.Language
import com.maxrave.simpmusic.ui.icon.Link
import com.maxrave.simpmusic.ui.icon.Lyrics
import com.maxrave.simpmusic.ui.icon.Mail
import com.maxrave.simpmusic.ui.icon.Memory
import com.maxrave.simpmusic.ui.icon.Movie
import com.maxrave.simpmusic.ui.icon.MusicNote
import com.maxrave.simpmusic.ui.icon.Numbers
import com.maxrave.simpmusic.ui.icon.OpenInNew
import com.maxrave.simpmusic.ui.icon.Password
import com.maxrave.simpmusic.ui.icon.PeopleAlt
import com.maxrave.simpmusic.ui.icon.Person
import com.maxrave.simpmusic.ui.icon.Photo
import com.maxrave.simpmusic.ui.icon.PlayCircle
import com.maxrave.simpmusic.ui.icon.PlaylistAdd
import com.maxrave.simpmusic.ui.icon.PowerSettingsNew
import com.maxrave.simpmusic.ui.icon.QrCodeScanner
import com.maxrave.simpmusic.ui.icon.ReceiptLong
import com.maxrave.simpmusic.ui.icon.RecordVoiceOver
import com.maxrave.simpmusic.ui.icon.Refresh
import com.maxrave.simpmusic.ui.icon.Restore
import com.maxrave.simpmusic.ui.icon.Save
import com.maxrave.simpmusic.ui.icon.Send
import com.maxrave.simpmusic.ui.icon.SignalCellularAlt
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.icon.SportsEsports
import com.maxrave.simpmusic.ui.icon.Storage
import com.maxrave.simpmusic.ui.icon.Subtitles
import com.maxrave.simpmusic.ui.icon.SurroundSound
import com.maxrave.simpmusic.ui.icon.Sync
import com.maxrave.simpmusic.ui.icon.Timer
import com.maxrave.simpmusic.ui.icon.TipsAndUpdates
import com.maxrave.simpmusic.ui.icon.Translate
import com.maxrave.simpmusic.ui.icon.Tune
import com.maxrave.simpmusic.ui.icon.Update
import com.maxrave.simpmusic.ui.icon.VolumeOff
import com.maxrave.simpmusic.ui.icon.VolumeUp
import com.maxrave.simpmusic.ui.icon.VpnLock
import com.maxrave.simpmusic.ui.icon.WaterDrop
import com.maxrave.simpmusic.ui.navigation.destination.home.AppLogDestination
import com.maxrave.simpmusic.ui.navigation.destination.library.LibraryDynamicPlaylistDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.DiscordLoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.LastfmLoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.LoginDestination
import com.maxrave.simpmusic.ui.navigation.destination.login.SpotifyLoginDestination
import com.maxrave.simpmusic.ui.screen.library.LibraryDynamicPlaylistType
import com.maxrave.simpmusic.ui.theme.md_theme_dark_primary
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.utils.ForkBuildCheck
import com.maxrave.simpmusic.utils.VersionManager
import com.maxrave.simpmusic.viewModel.ImportViewModel
import com.maxrave.simpmusic.viewModel.SettingAlertState
import com.maxrave.simpmusic.viewModel.SettingBasicAlertState
import com.maxrave.simpmusic.viewModel.AiModelsState
import com.maxrave.simpmusic.viewModel.SettingsViewModel
import com.maxrave.simpmusic.viewModel.SharedViewModel
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.ui.compose.ChipColors
import com.mikepenz.aboutlibraries.ui.compose.LibraryDefaults
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.m3.libraryColors
import com.mikepenz.aboutlibraries.ui.compose.produceLibraries
import com.mikepenz.markdown.m3.Markdown
import com.mikepenz.markdown.m3.markdownTypography
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.about
import simpmusic.composeapp.generated.resources.add_an_account
import simpmusic.composeapp.generated.resources.ai
import simpmusic.composeapp.generated.resources.ai_api_key
import simpmusic.composeapp.generated.resources.ai_provider
import simpmusic.composeapp.generated.resources.animated_artwork_info
import simpmusic.composeapp.generated.resources.anonymous
import simpmusic.composeapp.generated.resources.app_log
import simpmusic.composeapp.generated.resources.app_log_description
import simpmusic.composeapp.generated.resources.app_name
import simpmusic.composeapp.generated.resources.audio
import simpmusic.composeapp.generated.resources.audio_delay
import simpmusic.composeapp.generated.resources.audio_delay_description
import simpmusic.composeapp.generated.resources.audio_reverb
import simpmusic.composeapp.generated.resources.audio_reverb_description
import simpmusic.composeapp.generated.resources.audio_eight_d
import simpmusic.composeapp.generated.resources.audio_eight_d_description
import simpmusic.composeapp.generated.resources.eight_d_unavailable
import simpmusic.composeapp.generated.resources.author
import simpmusic.composeapp.generated.resources.auto_backup
import simpmusic.composeapp.generated.resources.auto_backup_description
import simpmusic.composeapp.generated.resources.auto_download_liked_songs
import simpmusic.composeapp.generated.resources.auto_download_liked_songs_description
import simpmusic.composeapp.generated.resources.backup
import simpmusic.composeapp.generated.resources.backup_downloaded
import simpmusic.composeapp.generated.resources.backup_downloaded_description
import simpmusic.composeapp.generated.resources.backup_frequency
import simpmusic.composeapp.generated.resources.balance_media_loudness
import simpmusic.composeapp.generated.resources.base_url
import simpmusic.composeapp.generated.resources.based_on_simpmusic
import simpmusic.composeapp.generated.resources.based_on_simpmusic_description
import simpmusic.composeapp.generated.resources.legal_disclaimer
import simpmusic.composeapp.generated.resources.ai_model_id
import simpmusic.composeapp.generated.resources.ai_model_list_unavailable
import simpmusic.composeapp.generated.resources.back_to_list
import simpmusic.composeapp.generated.resources.cancel
import simpmusic.composeapp.generated.resources.other_ai_model
import simpmusic.composeapp.generated.resources.search_ai_models
import simpmusic.composeapp.generated.resources.canvas_info
import simpmusic.composeapp.generated.resources.car_mode
import simpmusic.composeapp.generated.resources.car_mode_check_now
import simpmusic.composeapp.generated.resources.car_mode_check_now_description
import simpmusic.composeapp.generated.resources.car_mode_description
import simpmusic.composeapp.generated.resources.car_mode_offline
import simpmusic.composeapp.generated.resources.car_mode_title
import simpmusic.composeapp.generated.resources.categories_sponsor_block
import simpmusic.composeapp.generated.resources.change
import simpmusic.composeapp.generated.resources.change_language_warning
import simpmusic.composeapp.generated.resources.check_for_update
import simpmusic.composeapp.generated.resources.checking
import simpmusic.composeapp.generated.resources.clear
import simpmusic.composeapp.generated.resources.clear_canvas_cache
import simpmusic.composeapp.generated.resources.clear_downloaded_cache
import simpmusic.composeapp.generated.resources.clear_listening_history
import simpmusic.composeapp.generated.resources.clear_listening_history_confirm
import simpmusic.composeapp.generated.resources.clear_listening_history_description
import simpmusic.composeapp.generated.resources.clear_listening_history_unpairs
import simpmusic.composeapp.generated.resources.clear_player_cache
import simpmusic.composeapp.generated.resources.clear_thumbnail_cache
import simpmusic.composeapp.generated.resources.configured
import simpmusic.composeapp.generated.resources.content
import simpmusic.composeapp.generated.resources.content_country
import simpmusic.composeapp.generated.resources.contributor_email
import simpmusic.composeapp.generated.resources.contributor_name
import simpmusic.composeapp.generated.resources.crossfade
import simpmusic.composeapp.generated.resources.crossfade_auto
import simpmusic.composeapp.generated.resources.crossfade_description
import simpmusic.composeapp.generated.resources.crossfade_dj_mode
import simpmusic.composeapp.generated.resources.crossfade_dj_mode_description
import simpmusic.composeapp.generated.resources.crossfade_duration
import simpmusic.composeapp.generated.resources.crossfade_skip_album
import simpmusic.composeapp.generated.resources.crossfade_skip_album_description
import simpmusic.composeapp.generated.resources.custom_ai_model_id
import simpmusic.composeapp.generated.resources.custom_base_url
import simpmusic.composeapp.generated.resources.custom_base_url_message
import simpmusic.composeapp.generated.resources.custom_headers
import simpmusic.composeapp.generated.resources.custom_headers_json
import simpmusic.composeapp.generated.resources.custom_headers_message
import simpmusic.composeapp.generated.resources.custom_model_id_messages
import simpmusic.composeapp.generated.resources.daily
import simpmusic.composeapp.generated.resources.database
import simpmusic.composeapp.generated.resources.default_models
import simpmusic.composeapp.generated.resources.description_and_licenses
import simpmusic.composeapp.generated.resources.developer_option
import simpmusic.composeapp.generated.resources.discord_integration
import simpmusic.composeapp.generated.resources.downloaded_cache
import simpmusic.composeapp.generated.resources.enable_animated_artwork
import simpmusic.composeapp.generated.resources.enable_canvas
import simpmusic.composeapp.generated.resources.enable_liquid_glass_effect
import simpmusic.composeapp.generated.resources.enable_liquid_glass_effect_description
import simpmusic.composeapp.generated.resources.scroll_long_text
import simpmusic.composeapp.generated.resources.scroll_long_text_description
import simpmusic.composeapp.generated.resources.enable_rich_presence
import simpmusic.composeapp.generated.resources.enable_scrobbling
import simpmusic.composeapp.generated.resources.enable_sponsor_block
import simpmusic.composeapp.generated.resources.enable_spotify_lyrics
import simpmusic.composeapp.generated.resources.equalizer
import simpmusic.composeapp.generated.resources.equalizer_description
import simpmusic.composeapp.generated.resources.equalizer_type
import simpmusic.composeapp.generated.resources.equalizer_type_built_in
import simpmusic.composeapp.generated.resources.equalizer_type_system
import simpmusic.composeapp.generated.resources.free_space
import simpmusic.composeapp.generated.resources.gemini
import simpmusic.composeapp.generated.resources.guest
import simpmusic.composeapp.generated.resources.headers_json
import simpmusic.composeapp.generated.resources.help_build_lyrics_database
import simpmusic.composeapp.generated.resources.help_build_lyrics_database_description
import simpmusic.composeapp.generated.resources.http
import simpmusic.composeapp.generated.resources.import_data
import simpmusic.composeapp.generated.resources.import_data_intro
import simpmusic.composeapp.generated.resources.import_failed
import simpmusic.composeapp.generated.resources.import_playlists_from_other_apps
import simpmusic.composeapp.generated.resources.import_progress_songs
import simpmusic.composeapp.generated.resources.import_reading_file
import simpmusic.composeapp.generated.resources.import_result
import simpmusic.composeapp.generated.resources.import_result_skipped
import simpmusic.composeapp.generated.resources.intro_login_to_discord
import simpmusic.composeapp.generated.resources.intro_login_to_lastfm
import simpmusic.composeapp.generated.resources.intro_login_to_spotify
import simpmusic.composeapp.generated.resources.invalid
import simpmusic.composeapp.generated.resources.invalid_api_key
import simpmusic.composeapp.generated.resources.invalid_host
import simpmusic.composeapp.generated.resources.invalid_json_format
import simpmusic.composeapp.generated.resources.invalid_language_code
import simpmusic.composeapp.generated.resources.invalid_port
import simpmusic.composeapp.generated.resources.invalid_url_format
import simpmusic.composeapp.generated.resources.keep_backups
import simpmusic.composeapp.generated.resources.keep_backups_format
import simpmusic.composeapp.generated.resources.keep_your_youtube_playlist_offline
import simpmusic.composeapp.generated.resources.keep_your_youtube_playlist_offline_description
import simpmusic.composeapp.generated.resources.kill_service_on_exit
import simpmusic.composeapp.generated.resources.kill_service_on_exit_description
import simpmusic.composeapp.generated.resources.language
import simpmusic.composeapp.generated.resources.last_backup
import simpmusic.composeapp.generated.resources.last_checked_at
import simpmusic.composeapp.generated.resources.lastfm_integration
import simpmusic.composeapp.generated.resources.limit_player_cache
import simpmusic.composeapp.generated.resources.listening_history
import simpmusic.composeapp.generated.resources.local_tracking_description
import simpmusic.composeapp.generated.resources.local_tracking_title
import simpmusic.composeapp.generated.resources.log_in_to_discord
import simpmusic.composeapp.generated.resources.log_in_to_lastfm
import simpmusic.composeapp.generated.resources.log_in_to_spotify
import simpmusic.composeapp.generated.resources.log_out
import simpmusic.composeapp.generated.resources.log_out_from_discord
import simpmusic.composeapp.generated.resources.log_out_from_lastfm
import simpmusic.composeapp.generated.resources.log_out_from_spotify
import simpmusic.composeapp.generated.resources.log_out_warning
import simpmusic.composeapp.generated.resources.logged_in
import simpmusic.composeapp.generated.resources.logged_in_as
import simpmusic.composeapp.generated.resources.library_sync_not_paired_android
import simpmusic.composeapp.generated.resources.library_sync_not_paired_desktop
import simpmusic.composeapp.generated.resources.library_sync_peer_not_synced
import simpmusic.composeapp.generated.resources.library_sync_peer_synced
import simpmusic.composeapp.generated.resources.library_sync_send_logins_paired
import simpmusic.composeapp.generated.resources.library_sync_title
import simpmusic.composeapp.generated.resources.library_sync_windows_public
import simpmusic.composeapp.generated.resources.login_sync_android_description
import simpmusic.composeapp.generated.resources.login_sync_android_title
import simpmusic.composeapp.generated.resources.login_sync_desktop_description
import simpmusic.composeapp.generated.resources.login_sync_desktop_title
import simpmusic.composeapp.generated.resources.login_sync_section
import simpmusic.composeapp.generated.resources.lyrics
import simpmusic.composeapp.generated.resources.lyrics_offset
import simpmusic.composeapp.generated.resources.lyrics_offset_message
import simpmusic.composeapp.generated.resources.lyrics_offset_value
import simpmusic.composeapp.generated.resources.lyrics_romanization
import simpmusic.composeapp.generated.resources.lyrics_romanization_description
import simpmusic.composeapp.generated.resources.lyrics_style
import simpmusic.composeapp.generated.resources.manage_your_youtube_accounts
import simpmusic.composeapp.generated.resources.monthly
import simpmusic.composeapp.generated.resources.never
import simpmusic.composeapp.generated.resources.no_account
import simpmusic.composeapp.generated.resources.normalize_volume
import simpmusic.composeapp.generated.resources.not_available_while_casting
import simpmusic.composeapp.generated.resources.not_set
import simpmusic.composeapp.generated.resources.now_playing_style
import simpmusic.composeapp.generated.resources.ok
import simpmusic.composeapp.generated.resources.open_system_equalizer
import simpmusic.composeapp.generated.resources.openai
import simpmusic.composeapp.generated.resources.openai_api_compatible
import simpmusic.composeapp.generated.resources.original_audio
import simpmusic.composeapp.generated.resources.other_app
import simpmusic.composeapp.generated.resources.play_explicit_content
import simpmusic.composeapp.generated.resources.play_explicit_content_description
import simpmusic.composeapp.generated.resources.play_video_for_video_track_instead_of_audio_only
import simpmusic.composeapp.generated.resources.playback
import simpmusic.composeapp.generated.resources.playback_sync
import simpmusic.composeapp.generated.resources.playback_sync_footer
import simpmusic.composeapp.generated.resources.player_cache
import simpmusic.composeapp.generated.resources.preferred_audio_language
import simpmusic.composeapp.generated.resources.preferred_audio_language_message
import simpmusic.composeapp.generated.resources.proxy
import simpmusic.composeapp.generated.resources.proxy_description
import simpmusic.composeapp.generated.resources.proxy_host
import simpmusic.composeapp.generated.resources.proxy_host_message
import simpmusic.composeapp.generated.resources.proxy_password
import simpmusic.composeapp.generated.resources.proxy_password_message
import simpmusic.composeapp.generated.resources.proxy_port
import simpmusic.composeapp.generated.resources.proxy_port_message
import simpmusic.composeapp.generated.resources.proxy_type
import simpmusic.composeapp.generated.resources.proxy_username
import simpmusic.composeapp.generated.resources.proxy_username_message
import simpmusic.composeapp.generated.resources.quality
import simpmusic.composeapp.generated.resources.radio_audio_only
import simpmusic.composeapp.generated.resources.radio_audio_only_description
import simpmusic.composeapp.generated.resources.restore_your_data
import simpmusic.composeapp.generated.resources.restore_your_saved_data
import simpmusic.composeapp.generated.resources.rich_presence_info
import simpmusic.composeapp.generated.resources.romanization_belarusian
import simpmusic.composeapp.generated.resources.romanization_bulgarian
import simpmusic.composeapp.generated.resources.romanization_chinese
import simpmusic.composeapp.generated.resources.romanization_hindi
import simpmusic.composeapp.generated.resources.romanization_japanese
import simpmusic.composeapp.generated.resources.romanization_japanese_dict_downloading
import simpmusic.composeapp.generated.resources.romanization_japanese_dict_failed
import simpmusic.composeapp.generated.resources.romanization_korean
import simpmusic.composeapp.generated.resources.romanization_kyrgyz
import simpmusic.composeapp.generated.resources.romanization_macedonian
import simpmusic.composeapp.generated.resources.romanization_punjabi
import simpmusic.composeapp.generated.resources.romanization_russian
import simpmusic.composeapp.generated.resources.romanization_serbian
import simpmusic.composeapp.generated.resources.romanization_ukrainian
import simpmusic.composeapp.generated.resources.same_as_app_language
import simpmusic.composeapp.generated.resources.save
import simpmusic.composeapp.generated.resources.save_all_your_playlist_data
import simpmusic.composeapp.generated.resources.save_playback_state
import simpmusic.composeapp.generated.resources.save_shuffle_and_repeat_mode
import simpmusic.composeapp.generated.resources.scrobbling_info
import simpmusic.composeapp.generated.resources.send_back_listening_data_to_google
import simpmusic.composeapp.generated.resources.set
import simpmusic.composeapp.generated.resources.settings
import simpmusic.composeapp.generated.resources.settings_downloads
import simpmusic.composeapp.generated.resources.settings_general
import simpmusic.composeapp.generated.resources.signed_in
import simpmusic.composeapp.generated.resources.skip_no_music_part
import simpmusic.composeapp.generated.resources.skip_silent
import simpmusic.composeapp.generated.resources.skip_sponsor_part_of_video
import simpmusic.composeapp.generated.resources.smart_downloads
import simpmusic.composeapp.generated.resources.smart_downloads_description
import simpmusic.composeapp.generated.resources.smart_downloads_needs_local_tracking
import simpmusic.composeapp.generated.resources.smart_downloads_size
import simpmusic.composeapp.generated.resources.smart_downloads_size_value
import simpmusic.composeapp.generated.resources.socks
import simpmusic.composeapp.generated.resources.sponsorBlock
import simpmusic.composeapp.generated.resources.sponsor_block_intro
import simpmusic.composeapp.generated.resources.spotify
import simpmusic.composeapp.generated.resources.spotify_canvas_cache
import simpmusic.composeapp.generated.resources.spotify_lyrícs_info
import simpmusic.composeapp.generated.resources.storage
import simpmusic.composeapp.generated.resources.such_as_music_video_lyrics_video_podcasts_and_more
import simpmusic.composeapp.generated.resources.sync_follow_to_youtube
import simpmusic.composeapp.generated.resources.sync_follow_to_youtube_description
import simpmusic.composeapp.generated.resources.theme
import simpmusic.composeapp.generated.resources.theme_mode_dark
import simpmusic.composeapp.generated.resources.theme_mode_light
import simpmusic.composeapp.generated.resources.theme_mode_system
import simpmusic.composeapp.generated.resources.third_party_libraries
import simpmusic.composeapp.generated.resources.thumbnail_cache
import simpmusic.composeapp.generated.resources.translation_language
import simpmusic.composeapp.generated.resources.unknown
import simpmusic.composeapp.generated.resources.upload_your_listening_history_to_youtube_music_server_it_will_make_yt_music_recommendation_system_better_working_only_if_logged_in
import simpmusic.composeapp.generated.resources.use_ai_translation
import simpmusic.composeapp.generated.resources.use_ai_translation_description
import simpmusic.composeapp.generated.resources.use_your_system_equalizer
import simpmusic.composeapp.generated.resources.user_interface
import simpmusic.composeapp.generated.resources.version
import simpmusic.composeapp.generated.resources.version_format
import simpmusic.composeapp.generated.resources.warning
import simpmusic.composeapp.generated.resources.weekly
import simpmusic.composeapp.generated.resources.what_segments_will_be_skipped
import simpmusic.composeapp.generated.resources.youtube_account
import simpmusic.composeapp.generated.resources.youtube_subtitle_language
import androidx.compose.material3.Slider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import com.maxrave.common.ITAG
import com.maxrave.domain.utils.Telemetry
import com.maxrave.ktorext.network.DohProbeFailure
import com.maxrave.ktorext.network.DohProbeResult
import com.maxrave.ktorext.network.DohProvider
import com.maxrave.simpmusic.expect.AppIconStyle
import com.maxrave.simpmusic.expect.currentAppIcon
import com.maxrave.simpmusic.expect.setAppIcon
import com.maxrave.simpmusic.extension.formatLocalTimestamp
import com.maxrave.simpmusic.ui.component.BlockedContentSheet
import com.maxrave.simpmusic.ui.component.LyricsSourcesSheet
import com.maxrave.simpmusic.ui.component.LiquidGlassLook
import com.maxrave.simpmusic.ui.component.summary
import com.maxrave.simpmusic.ui.navigation.destination.home.MediaQualityDestination
import com.maxrave.simpmusic.ui.navigation.destination.home.NotificationDestination
import com.maxrave.simpmusic.ui.theme.TextSize
import com.maxrave.simpmusic.viewModel.BlockedContentViewModel
import com.maxrave.simpmusic.viewModel.LyricsSourcesViewModel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import kotlin.math.abs
import com.maxrave.simpmusic.ui.icon.AutoGraph
import com.maxrave.simpmusic.ui.icon.CloudOff
import com.maxrave.simpmusic.ui.icon.MusicOff
import com.maxrave.simpmusic.ui.icon.Replay
import com.maxrave.simpmusic.ui.icon.Sensors
import com.maxrave.simpmusic.ui.icon.Speaker
import com.maxrave.simpmusic.ui.icon.ThumbDown
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.Image
import org.jetbrains.compose.resources.painterResource
import simpmusic.composeapp.generated.resources.animated_lyrics_background
import simpmusic.composeapp.generated.resources.animated_lyrics_background_description
import simpmusic.composeapp.generated.resources.app_icon_close_warning
import simpmusic.composeapp.generated.resources.app_icon_liquid_glass
import simpmusic.composeapp.generated.resources.app_icon_minimalism_dark
import simpmusic.composeapp.generated.resources.app_icon_minimalism_light
import simpmusic.composeapp.generated.resources.app_icon_old_school
import simpmusic.composeapp.generated.resources.app_icon_option_liquid_glass
import simpmusic.composeapp.generated.resources.app_icon_option_minimalism_dark
import simpmusic.composeapp.generated.resources.app_icon_option_minimalism_light
import simpmusic.composeapp.generated.resources.app_icon_option_old_school
import simpmusic.composeapp.generated.resources.app_icon_option_pixel
import simpmusic.composeapp.generated.resources.app_icon_pixel
import simpmusic.composeapp.generated.resources.app_icon_title
import simpmusic.composeapp.generated.resources.audio_crossfeed
import simpmusic.composeapp.generated.resources.audio_crossfeed_description
import simpmusic.composeapp.generated.resources.audio_distortion
import simpmusic.composeapp.generated.resources.audio_distortion_description
import simpmusic.composeapp.generated.resources.audio_modulation
import simpmusic.composeapp.generated.resources.audio_modulation_description
import simpmusic.composeapp.generated.resources.audio_mono_balance
import simpmusic.composeapp.generated.resources.audio_mono_balance_description
import simpmusic.composeapp.generated.resources.audio_night_mode
import simpmusic.composeapp.generated.resources.audio_night_mode_description
import simpmusic.composeapp.generated.resources.blocked_none
import simpmusic.composeapp.generated.resources.blocked_songs_and_artists
import simpmusic.composeapp.generated.resources.combine_local_and_youtube_liked_songs
import simpmusic.composeapp.generated.resources.combine_local_and_youtube_liked_songs_description
import simpmusic.composeapp.generated.resources.default_model_kilo
import simpmusic.composeapp.generated.resources.import_progress_matching
import simpmusic.composeapp.generated.resources.import_result_not_found
import simpmusic.composeapp.generated.resources.intro_login_to_listenbrainz
import simpmusic.composeapp.generated.resources.library_artist_count
import simpmusic.composeapp.generated.resources.liked_songs_count
import simpmusic.composeapp.generated.resources.liquid_glass_clear
import simpmusic.composeapp.generated.resources.liquid_glass_look
import simpmusic.composeapp.generated.resources.liquid_glass_look_description
import simpmusic.composeapp.generated.resources.liquid_glass_tinted
import simpmusic.composeapp.generated.resources.listenbrainz
import simpmusic.composeapp.generated.resources.listenbrainz_scrobbling_info
import simpmusic.composeapp.generated.resources.listenbrainz_token_empty
import simpmusic.composeapp.generated.resources.listenbrainz_token_message
import simpmusic.composeapp.generated.resources.listenbrainz_user_token
import simpmusic.composeapp.generated.resources.log_in_to_listenbrainz
import simpmusic.composeapp.generated.resources.log_out_from_listenbrainz
import simpmusic.composeapp.generated.resources.lyrics_background_pulse
import simpmusic.composeapp.generated.resources.lyrics_background_pulse_description
import simpmusic.composeapp.generated.resources.lyrics_background_pulse_needs_animated
import simpmusic.composeapp.generated.resources.lyrics_sources
import simpmusic.composeapp.generated.resources.media_quality
import simpmusic.composeapp.generated.resources.media_quality_kbps
import simpmusic.composeapp.generated.resources.media_quality_summary
import simpmusic.composeapp.generated.resources.media_quality_summary_desktop
import simpmusic.composeapp.generated.resources.offline_only
import simpmusic.composeapp.generated.resources.offline_only_description
import simpmusic.composeapp.generated.resources.pause_when_muted
import simpmusic.composeapp.generated.resources.pause_when_muted_description
import simpmusic.composeapp.generated.resources.resume_long_tracks
import simpmusic.composeapp.generated.resources.resume_long_tracks_description
import simpmusic.composeapp.generated.resources.romanization_bengali
import simpmusic.composeapp.generated.resources.romanization_georgian
import simpmusic.composeapp.generated.resources.romanization_greek
import simpmusic.composeapp.generated.resources.romanization_gujarati
import simpmusic.composeapp.generated.resources.romanization_kannada
import simpmusic.composeapp.generated.resources.romanization_malayalam
import simpmusic.composeapp.generated.resources.romanization_tamil
import simpmusic.composeapp.generated.resources.romanization_telugu
import simpmusic.composeapp.generated.resources.secure_dns
import simpmusic.composeapp.generated.resources.secure_dns_custom
import simpmusic.composeapp.generated.resources.secure_dns_custom_url
import simpmusic.composeapp.generated.resources.secure_dns_description
import simpmusic.composeapp.generated.resources.secure_dns_millis
import simpmusic.composeapp.generated.resources.secure_dns_no_answer
import simpmusic.composeapp.generated.resources.secure_dns_not_doh
import simpmusic.composeapp.generated.resources.secure_dns_not_reachable
import simpmusic.composeapp.generated.resources.secure_dns_off
import simpmusic.composeapp.generated.resources.secure_dns_test_again
import simpmusic.composeapp.generated.resources.secure_dns_testing
import simpmusic.composeapp.generated.resources.secure_dns_timeout
import simpmusic.composeapp.generated.resources.secure_dns_unreachable
import simpmusic.composeapp.generated.resources.secure_dns_works
import simpmusic.composeapp.generated.resources.skip_ai_artists
import simpmusic.composeapp.generated.resources.skip_ai_artists_description
import simpmusic.composeapp.generated.resources.skip_disliked_songs
import simpmusic.composeapp.generated.resources.skip_disliked_songs_description
import simpmusic.composeapp.generated.resources.sponsor
import simpmusic.composeapp.generated.resources.text_size
import simpmusic.composeapp.generated.resources.text_size_default
import simpmusic.composeapp.generated.resources.text_size_large
import simpmusic.composeapp.generated.resources.text_size_small
import simpmusic.composeapp.generated.resources.theme_mode_amoled
import simpmusic.composeapp.generated.resources.usage_statistics
import simpmusic.composeapp.generated.resources.usage_statistics_description
import simpmusic.composeapp.generated.resources.user_token
import simpmusic.composeapp.generated.resources.youtube_auto_captions
import simpmusic.composeapp.generated.resources.youtube_auto_captions_description
import simpmusic.composeapp.generated.resources.youtube_transcript_for_videos
import simpmusic.composeapp.generated.resources.youtube_transcript_for_videos_description

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalCoilApi::class,
    FormatStringsInDatetimeFormats::class,
)
@Composable
fun SettingScreen(
    innerPadding: PaddingValues,
    navController: NavController,
    viewModel: SettingsViewModel = koinViewModel(),
    sharedViewModel: SharedViewModel = koinInject(),
    lyricsSourcesViewModel: LyricsSourcesViewModel = koinViewModel(),
    blockedContentViewModel: BlockedContentViewModel = koinViewModel(),
) {
    val platformContext = LocalPlatformContext.current
    val localDensity = LocalDensity.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()

    var width by rememberSaveable { mutableIntStateOf(0) }

    // Backup and restore
    val formatter =
        LocalDateTime.Format {
            byUnicodePattern("yyyyMMddHHmmss")
        }
    val appName = stringResource(Res.string.app_name)

    val backupLauncher =
        fileSaverResult(
            "${appName}_${
                now().format(
                    formatter,
                )
            }.backup",
            "application/octet-stream",
        ) { uri ->
            uri?.let {
                viewModel.backup(it.toKmpUri())
            }
        }

    val restoreLauncher =
        filePickerResult { uri ->
            uri?.let {
                viewModel.restore(it.toKmpUri())
            }
        }

    // Import playlists converted on the web. filePickerResult offers every file type, because a
    // converted .json arrives with whatever MIME its source assigned it, and an application/json
    // filter would hide it on some hosts.
    val importViewModel: ImportViewModel = koinViewModel()
    val importState by importViewModel.importState.collectAsStateWithLifecycle()
    val importLauncher =
        filePickerResult { uri ->
            uri?.let {
                importViewModel.import(it.toKmpUri())
            }
        }

    // Open equalizer
    val resultLauncher = openEqResult(viewModel.getAudioSessionId())

    val language by viewModel.language.collectAsStateWithLifecycle()
    val location by viewModel.location.collectAsStateWithLifecycle()
    val librarySyncState by viewModel.librarySyncState.collectAsStateWithLifecycle()
    val quality by viewModel.quality.collectAsStateWithLifecycle()
    val downloadQuality by viewModel.downloadQuality.collectAsStateWithLifecycle()
    // Blank stays blank: QUALITY.normalize would read it as the lowest quality.
    val autoDownloadLikedSongs by viewModel.autoDownloadLikedSongs.collectAsStateWithLifecycle()
    val smartDownloadsEnabled by viewModel.smartDownloadsEnabled.collectAsStateWithLifecycle()
    val smartDownloadsCount by viewModel.smartDownloadsCount.collectAsStateWithLifecycle()
    val keepYoutubePlaylistOffline by viewModel.keepYouTubePlaylistOffline.collectAsStateWithLifecycle()
    val localTrackingEnabled by viewModel.localTrackingEnabled.collectAsStateWithLifecycle(initialValue = false)
    val combineLocalAndYouTubeLiked by viewModel.combineLocalAndYouTubeLiked.collectAsStateWithLifecycle()
    val playVideo by remember { viewModel.playVideoInsteadOfAudio.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = false)
    val radioAudioOnly by remember { viewModel.radioAudioOnly.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = false)
    val sendData by remember { viewModel.sendBackToGoogle.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = false)
    val normalizeVolume by remember { viewModel.normalizeVolume.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = false)
    val skipSilent by remember { viewModel.skipSilent.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = false)
    val savePlaybackState by remember { viewModel.savedPlaybackState.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = false)
    val killServiceOnExit by remember { viewModel.killServiceOnExit.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = true)
    val lyricsSources by lyricsSourcesViewModel.sources.collectAsStateWithLifecycle()
    var showLyricsSources by rememberSaveable { mutableStateOf(false) }
    val blockedContent by blockedContentViewModel.blocked.collectAsStateWithLifecycle()
    var showBlockedContent by rememberSaveable { mutableStateOf(false) }
    val skipAiArtists by remember { viewModel.skipAiArtists.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = false)
    val skipDislikedSongs by viewModel.skipDislikedSongs.collectAsStateWithLifecycle()
    val pauseWhenMuted by viewModel.pauseWhenMuted.collectAsStateWithLifecycle()
    val resumeLongTracks by viewModel.resumeLongTracks.collectAsStateWithLifecycle()
    val youtubeTranscriptForVideos by viewModel.youtubeTranscriptForVideos.collectAsStateWithLifecycle()
    val youtubeAutoCaptions by viewModel.youtubeAutoCaptions.collectAsStateWithLifecycle()
    val secureDnsProvider by viewModel.secureDnsProvider.collectAsStateWithLifecycle()
    val secureDnsCustomUrl by viewModel.secureDnsCustomUrl.collectAsStateWithLifecycle()
    var showSecureDnsDialog by rememberSaveable { mutableStateOf(false) }
    val offlineOnly by viewModel.offlineOnly.collectAsStateWithLifecycle()
    val mobileQuality by viewModel.mobileQuality.collectAsStateWithLifecycle()
    val usageStatistics by viewModel.usageStatistics.collectAsStateWithLifecycle()
    val liquidGlassTint by viewModel.liquidGlassTint.collectAsStateWithLifecycle()
    val textSize by viewModel.textSize.collectAsStateWithLifecycle()
    val animatedLyricsBackground by viewModel.animatedLyricsBackground.collectAsStateWithLifecycle()
    val lyricsBackgroundPulse by viewModel.lyricsBackgroundPulse.collectAsStateWithLifecycle()
    val toneSettings by viewModel.toneSettings.collectAsStateWithLifecycle()
    val listenBrainzLoggedIn by viewModel.listenBrainzLoggedIn.collectAsStateWithLifecycle()
    val listenBrainzUsername by viewModel.listenBrainzUsername.collectAsStateWithLifecycle()
    val listenBrainzScrobbleEnabled by viewModel.listenBrainzScrobbleEnabled.collectAsStateWithLifecycle()
    val lyricsOffsetMs by viewModel.lyricsOffsetMs.collectAsStateWithLifecycle()
    val youtubeSubtitleLanguage by viewModel.youtubeSubtitleLanguage.collectAsStateWithLifecycle()
    val preferredAudioLanguage by viewModel.preferredAudioLanguage.collectAsStateWithLifecycle()
    val spotifyLoggedIn by viewModel.spotifyLogIn.collectAsStateWithLifecycle()
    val spotifyLyrics by viewModel.spotifyLyrics.collectAsStateWithLifecycle()
    val spotifyCanvas by viewModel.spotifyCanvas.collectAsStateWithLifecycle()
    val amAnimatedArtwork by viewModel.amAnimatedArtwork.collectAsStateWithLifecycle()
    val enableSponsorBlock by remember { viewModel.sponsorBlockEnabled.map { it == TRUE } }.collectAsStateWithLifecycle(initialValue = false)
    val skipSegments by viewModel.sponsorBlockCategories.collectAsStateWithLifecycle()
    val playerCache by viewModel.cacheSize.collectAsStateWithLifecycle()
    val downloadedCache by viewModel.downloadedCacheSize.collectAsStateWithLifecycle()
    val thumbnailCache by viewModel.thumbCacheSize.collectAsStateWithLifecycle()
    val canvasCache by viewModel.canvasCacheSize.collectAsStateWithLifecycle()
    val limitPlayerCache by viewModel.playerCacheLimit.collectAsStateWithLifecycle()
    val fraction by viewModel.fraction.collectAsStateWithLifecycle()
    val lastCheckUpdate by viewModel.lastCheckForUpdate.collectAsStateWithLifecycle()
    val explicitContentEnabled by viewModel.explicitContentEnabled.collectAsStateWithLifecycle()
    val usingProxy by viewModel.usingProxy.collectAsStateWithLifecycle()
    val proxyType by viewModel.proxyType.collectAsStateWithLifecycle()
    val proxyHost by viewModel.proxyHost.collectAsStateWithLifecycle()
    val proxyPort by viewModel.proxyPort.collectAsStateWithLifecycle()
    val proxyUsername by viewModel.proxyUsername.collectAsStateWithLifecycle()
    val proxyPassword by viewModel.proxyPassword.collectAsStateWithLifecycle()
    val aiProvider by viewModel.aiProvider.collectAsStateWithLifecycle()
    val isHasApiKey by viewModel.isHasApiKey.collectAsStateWithLifecycle()
    val useAITranslation by viewModel.useAITranslation.collectAsStateWithLifecycle()
    val translationLanguage by viewModel.translationLanguage.collectAsStateWithLifecycle()
    val customModelId by viewModel.customModelId.collectAsStateWithLifecycle()
    val customOpenAIBaseUrl by viewModel.customOpenAIBaseUrl.collectAsStateWithLifecycle()
    val customOpenAIHeaders by viewModel.customOpenAIHeaders.collectAsStateWithLifecycle()
    val localNetworkPermission = rememberLocalNetworkPermission()
    val helpBuildLyricsDatabase by viewModel.helpBuildLyricsDatabase.collectAsStateWithLifecycle()
    val contributor by viewModel.contributor.collectAsStateWithLifecycle()
    val backupDownloaded by viewModel.backupDownloaded.collectAsStateWithLifecycle()
    val autoBackupEnabled by viewModel.autoBackupEnabled.collectAsStateWithLifecycle()
    val autoBackupFrequency by viewModel.autoBackupFrequency.collectAsStateWithLifecycle()
    val autoBackupMaxFiles by viewModel.autoBackupMaxFiles.collectAsStateWithLifecycle()
    val autoBackupLastTime by viewModel.autoBackupLastTime.collectAsStateWithLifecycle()
    val enableLiquidGlass by viewModel.enableLiquidGlass.collectAsStateWithLifecycle()
    val scrollLongText by viewModel.titleMarquee.collectAsStateWithLifecycle()
    val themeMode by sharedViewModel.getThemeMode().collectAsStateWithLifecycle(DataStoreManager.THEME_MODE_DARK)
    val nowPlayingStyle by sharedViewModel.getNowPlayingStyle().collectAsStateWithLifecycle(DataStoreManager.NOW_PLAYING_STYLE_SPOTIFY)
    val lyricsStyle by sharedViewModel.getLyricsStyle().collectAsStateWithLifecycle(DataStoreManager.LYRICS_STYLE_CLASSIC)
    val romanizationStored by sharedViewModel.getRomanizationLanguages().collectAsStateWithLifecycle("")
    val japaneseDictionaryState by viewModel.japaneseDictionaryState.collectAsStateWithLifecycle()
    val discordLoggedIn by viewModel.discordLoggedIn.collectAsStateWithLifecycle()
    val loggedIn by viewModel.loggedIn.collectAsStateWithLifecycle()
    val syncFollowToYouTube by viewModel.syncFollowToYouTube.collectAsStateWithLifecycle()
    val equalizerEnabled by viewModel.equalizerEnabled.collectAsStateWithLifecycle()
    val equalizerType by viewModel.equalizerType.collectAsStateWithLifecycle()
    val delayEnabled by viewModel.delayEnabled.collectAsStateWithLifecycle()
    val reverbEnabled by viewModel.reverbEnabled.collectAsStateWithLifecycle()
    val eightDEnabled by viewModel.eightDEnabled.collectAsStateWithLifecycle()
    val eightDAvailable by viewModel.eightDAvailable.collectAsStateWithLifecycle()
    val lastfmLoggedIn by viewModel.lastfmLoggedIn.collectAsStateWithLifecycle()
    val lastfmUsername by viewModel.lastfmUsername.collectAsStateWithLifecycle()
    val lastfmScrobbleEnabled by viewModel.lastfmScrobbleEnabled.collectAsStateWithLifecycle()
    val richPresenceEnabled by viewModel.richPresenceEnabled.collectAsStateWithLifecycle()

    val crossfadeEnabled by viewModel.crossfadeEnabled.collectAsStateWithLifecycle()
    val crossfadeDuration by viewModel.crossfadeDuration.collectAsStateWithLifecycle()
    val crossfadeDjMode by viewModel.crossfadeDjMode.collectAsStateWithLifecycle()
    val crossfadeSkipAlbum by viewModel.crossfadeSkipAlbum.collectAsStateWithLifecycle()
    val carMode by viewModel.carMode.collectAsStateWithLifecycle()
    val carModeOffline by CarModeDownloads.status.collectAsStateWithLifecycle()
    val castState by viewModel.castState.collectAsStateWithLifecycle()

    val isCheckingUpdate by sharedViewModel.isCheckingUpdate.collectAsStateWithLifecycle()

    val hazeState =
        rememberHazeState()

    val checkForUpdateSubtitle by remember {
        derivedStateOf {
            if (isCheckingUpdate) {
                return@derivedStateOf runBlocking { getString(Res.string.checking) }
            } else {
                val lastCheckLong = lastCheckUpdate?.toLong() ?: 0L
                return@derivedStateOf runBlocking {
                    getString(
                        Res.string.last_checked_at,
                        formatLocalTimestamp(lastCheckLong),
                    )
                }
            }
        }
    }
    var showAiModelPicker by rememberSaveable { mutableStateOf(false) }
    var showYouTubeAccountDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showLoginSyncDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showLyricsOffsetDialog by rememberSaveable { mutableStateOf(false) }
    var showLibrarySyncDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showThirdPartyLibraries by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(true) {
        viewModel.getAllGoogleAccount()
    }

    LaunchedEffect(true) {
        viewModel.getData()
        viewModel.getThumbCacheSize(platformContext)
    }

    // Fork: Settings is split into pages, the way a phone's own settings are. The main page lists
    // them; each page holds that topic's groups. Desktop shows the list and the page side by side.
    val twoPane = LocalDesktopShell.current
    var openPage by rememberSaveable { mutableStateOf<String?>(null) }
    val page = openPage?.let { SettingPage.valueOf(it) } ?: if (twoPane) SettingPage.APPEARANCE else null
    // What is typed in the search field. Every row and group filters itself against it through
    // LocalSettingSearch; while it is not empty a results view replaces the page / category list.
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searchText = remember(searchQuery) { searchKey(searchQuery.trim()) }
    val searching = searchText.isNotEmpty()
    val goBack: () -> Unit = {
        if (searchQuery.isNotEmpty()) {
            searchQuery = ""
        } else if (page != null && (!twoPane || page.parent != null)) {
            openPage = page.parent?.name
        } else {
            navController.navigateUp()
        }
    }
    PlatformBackHandler(enabled = searchQuery.isNotEmpty() || (page != null && (!twoPane || page.parent != null))) { goBack() }
    // One scroll position per page, kept while Settings is open: Back lands where the user left,
    // and a page sliding out keeps its own position instead of jumping to the top mid-slide.
    val scrollStates = remember { mutableMapOf<SettingPage?, ScrollState>() }
    val scrollOf: (SettingPage?) -> ScrollState = { scrollStates.getOrPut(it) { ScrollState(0) } }
    val pageScroll = scrollOf(page)
    // The in-list toolbar's height: the pinned, frosted copy takes over once it has scrolled away.
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    val showPinnedBar by remember(pageScroll) {
        derivedStateOf { !twoPane && topBarHeightPx > 0 && pageScroll.value > topBarHeightPx }
    }
    // The list's side margin, which the in-list toolbar stretches back across.
    val listSidePadding = 16.dp
    val dataStoreManager: DataStoreManager = koinInject()
    // Fork: Car mode, the LED strip and Playback sync are the owner's own tools. Seven taps on Version
    // shows or hides them on this device; they keep running either way. Donate is hidden while they show.
    val personalTools by remember(dataStoreManager) { dataStoreManager.getString(PERSONAL_TOOLS_KEY) }
        .collectAsStateWithLifecycle(null)
    val personalToolsShown = personalTools == DataStoreManager.TRUE
    var versionTaps by remember { mutableIntStateOf(0) }
    val settingsScope = rememberCoroutineScope()
    val translationLanguageRow: @Composable () -> Unit = {
                    // Fork: both languages are picked by name from a list, not typed as a code.
                    val sameAsAppLanguage = stringResource(Res.string.same_as_app_language)
                    SettingItem(
                        icon = SimpIcons.Translate,
                        title = stringResource(Res.string.translation_language),
                        subtitle = translationLanguage?.takeIf { it.isNotBlank() }?.let { languageName(it) } ?: sameAsAppLanguage,
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.translation_language) },
                                    selectOne =
                                        SettingAlertState.SelectData(
                                            listSelect =
                                                (listOf("") + namedLanguageCodes()).map { code ->
                                                    (code == (translationLanguage ?: "").lowercase()) to code
                                                },
                                        ),
                                    optionLabel = { code -> if (code.isEmpty()) sameAsAppLanguage else languageName(code) },
                                    optionSecondary = { code -> if (code.isEmpty()) null else languageNativeName(code) },
                                    confirm =
                                        runBlocking { getString(Res.string.change) } to { state ->
                                            viewModel.setTranslationLanguage(state.selectOne?.getSelected() ?: "")
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                        isEnable = true,
                    )
    }
    val kiloName = DataStoreManager.AI_PROVIDER_PRESETS[DataStoreManager.AI_PROVIDER_KILO].orEmpty()
    val pageContent: @Composable ColumnScope.(SettingPage) -> Unit = { shown ->
        when (shown) {
            SettingPage.APPEARANCE -> {
                SettingGroup(title = stringResource(Res.string.settings_general)) {
                    SettingItem(
                        icon = SimpIcons.Language,
                        title = stringResource(Res.string.language),
                        subtitle = SUPPORTED_LANGUAGE.getLanguageFromCode(language ?: "en-US"),
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.language) },
                                    closeOnSelect = true,
                                    selectOne =
                                        SettingAlertState.SelectData(
                                            listSelect =
                                                SUPPORTED_LANGUAGE.items.map {
                                                    (it.toString() == SUPPORTED_LANGUAGE.getLanguageFromCode(language ?: "en-US")) to it.toString()
                                                },
                                        ),
                                    confirm =
                                        runBlocking { getString(Res.string.change) } to { state ->
                                            val code = SUPPORTED_LANGUAGE.getCodeFromLanguage(state.selectOne?.getSelected() ?: "English")
                                            viewModel.setBasicAlertData(
                                                SettingBasicAlertState(
                                                    title = runBlocking { getString(Res.string.warning) },
                                                    message = runBlocking { getString(Res.string.change_language_warning) },
                                                    confirm =
                                                        runBlocking { getString(Res.string.change) } to {
                                                            sharedViewModel.activityRecreate()
                                                            viewModel.setBasicAlertData(null)
                                                            viewModel.changeLanguage(code)
                                                        },
                                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                                ),
                                            )
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.Flag,
                        title = stringResource(Res.string.content_country),
                        subtitle = location?.let { code -> listOfNotNull(countryFlag(code), countryName(code)).joinToString(" ") } ?: "",
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.content_country) },
                                    selectOne =
                                        SettingAlertState.SelectData(
                                            listSelect =
                                                SUPPORTED_LOCATION.items
                                                    .map { it.toString() }
                                                    .sortedBy { countryName(it) }
                                                    .map { code -> (code == location) to code },
                                        ),
                                    optionLabel = ::countryName,
                                    optionEmoji = ::countryFlag,
                                    confirm =
                                        runBlocking { getString(Res.string.change) } to { state ->
                                            viewModel.changeLocation(
                                                state.selectOne?.getSelected() ?: "US",
                                            )
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                }
                SettingGroup(title = stringResource(Res.string.user_interface)) {
                    val themeModeLabels =
                        listOf(
                            DataStoreManager.THEME_MODE_SYSTEM to stringResource(Res.string.theme_mode_system),
                            DataStoreManager.THEME_MODE_DARK to stringResource(Res.string.theme_mode_dark),
                            DataStoreManager.THEME_MODE_LIGHT to stringResource(Res.string.theme_mode_light),
                            DataStoreManager.THEME_MODE_AMOLED to stringResource(Res.string.theme_mode_amoled),
                        )
                    SettingItem(
                        icon = SimpIcons.DarkMode,
                        title = stringResource(Res.string.theme),
                        subtitle = themeModeLabels.firstOrNull { it.first == themeMode }?.second ?: "",
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.theme) },
                                    selectOne =
                                        SettingAlertState.SelectData(
                                            listSelect = themeModeLabels.map { (it.first == themeMode) to it.second },
                                        ),
                                    confirm =
                                        runBlocking { getString(Res.string.change) } to { state ->
                                            val selected = state.selectOne?.getSelected()
                                            themeModeLabels.firstOrNull { it.second == selected }?.first?.let {
                                                sharedViewModel.setThemeMode(it)
                                            }
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                    // Android only: the launcher entry is an activity-alias the app switches, and
                    // Desktop keeps its packaged icon, so there currentAppIcon() is null and the row is gone.
                    val appIcon = remember { currentAppIcon() }
                    appIcon?.let { current ->
                        val appIconOptions =
                            listOf(
                                Triple(AppIconStyle.LIQUID_GLASS, stringResource(Res.string.app_icon_liquid_glass), Res.drawable.app_icon_option_liquid_glass),
                                Triple(AppIconStyle.OLD_SCHOOL, stringResource(Res.string.app_icon_old_school), Res.drawable.app_icon_option_old_school),
                                Triple(AppIconStyle.MINIMALISM_LIGHT, stringResource(Res.string.app_icon_minimalism_light), Res.drawable.app_icon_option_minimalism_light),
                                Triple(AppIconStyle.MINIMALISM_DARK, stringResource(Res.string.app_icon_minimalism_dark), Res.drawable.app_icon_option_minimalism_dark),
                                Triple(AppIconStyle.PIXEL, stringResource(Res.string.app_icon_pixel), Res.drawable.app_icon_option_pixel),
                            )
                        SettingItem(
                            icon = SimpIcons.Photo,
                            title = stringResource(Res.string.app_icon_title),
                            subtitle = appIconOptions.firstOrNull { it.first == current }?.second ?: "",
                            onClick = {
                                viewModel.setAlertData(
                                    SettingAlertState(
                                        title = runBlocking { getString(Res.string.app_icon_title) },
                                        selectOne =
                                            SettingAlertState.SelectData(
                                                listSelect = appIconOptions.map { (it.first == current) to it.second },
                                                icons = appIconOptions.map { it.third },
                                            ),
                                        confirm =
                                            runBlocking { getString(Res.string.change) } to { state ->
                                                val selected = state.selectOne?.getSelected()
                                                appIconOptions.firstOrNull { it.second == selected }?.first?.let { style ->
                                                    if (style != current) {
                                                        // iOS switches the icon in place and shows its own notice: nothing closes.
                                                        if (getPlatform() == Platform.iOS) setAppIcon(style) else
                                                        // The switch closes the app, so ask first, as a language change does.
                                                        viewModel.setBasicAlertData(
                                                            SettingBasicAlertState(
                                                                title = runBlocking { getString(Res.string.warning) },
                                                                message = runBlocking { getString(Res.string.app_icon_close_warning) },
                                                                confirm =
                                                                    runBlocking { getString(Res.string.change) } to {
                                                                        viewModel.setBasicAlertData(null)
                                                                        setAppIcon(style)
                                                                    },
                                                                dismiss = runBlocking { getString(Res.string.cancel) },
                                                            ),
                                                        )
                                                    }
                                                }
                                            },
                                        dismiss = runBlocking { getString(Res.string.cancel) },
                                    ),
                                )
                            },
                        )
                    }
                    SettingItem(
                        icon = SimpIcons.PlayCircle,
                        title = stringResource(Res.string.now_playing_style),
                        subtitle = playerStyleOptions().firstOrNull { it.key == nowPlayingStyle }?.label.orEmpty(),
                        onClick = { openPage = SettingPage.PLAYER_STYLE.name },
                    )
                    // Hidden below Android 12: the Apple Music treatment IS the blur, a no-op there.
                    if (isLyricsBlurSupported()) {
                        SettingItem(
                            icon = SimpIcons.Lyrics,
                            title = stringResource(Res.string.lyrics_style),
                            subtitle = lyricsStyleOptions().firstOrNull { it.key == lyricsStyle }?.label.orEmpty(),
                            onClick = { openPage = SettingPage.LYRICS_STYLE.name },
                        )
                        // Same Android 12 gate as the style above: the background is a blur too.
                        SettingItem(
                            icon = SimpIcons.Animation,
                            title = stringResource(Res.string.animated_lyrics_background),
                            subtitle = stringResource(Res.string.animated_lyrics_background_description),
                            switch = (animatedLyricsBackground to { viewModel.setAnimatedLyricsBackground(it) }),
                        )
                        SettingItem(
                            icon = SimpIcons.GraphicEq,
                            title = stringResource(Res.string.lyrics_background_pulse),
                            subtitle = 
                                stringResource(
                                    if (animatedLyricsBackground) {
                                        Res.string.lyrics_background_pulse_description
                                    } else {
                                        Res.string.lyrics_background_pulse_needs_animated
                                    },
                                ),
                            switch = (lyricsBackgroundPulse to { viewModel.setLyricsBackgroundPulse(it) }),
                            isEnable = animatedLyricsBackground,
                        )
                    }
                    SettingItem(
                        icon = SimpIcons.WaterDrop,
                        title = stringResource(Res.string.enable_liquid_glass_effect),
                        // The version note in the text only applies to Android.
                        subtitle =
                            stringResource(Res.string.enable_liquid_glass_effect_description).let { description ->
                                if (getPlatform() == Platform.Android) description else description.replace(Regex(""" *\(Android[^)]*\)"""), "")
                            },
                        smallSubtitle = true,
                        switch = (enableLiquidGlass to { viewModel.setEnableLiquidGlass(it) }),
                    )
                    AnimatedVisibility(
                        visible =
                            enableLiquidGlass &&
                                settingShown(stringResource(Res.string.liquid_glass_look), stringResource(Res.string.liquid_glass_look_description)),
                    ) {
                        Column {
                            SettingItem(
                                icon = SimpIcons.Tune,
                                title = stringResource(Res.string.liquid_glass_look),
                                subtitle = stringResource(Res.string.liquid_glass_look_description),
                                smallSubtitle = true,
                            )
                            LiquidGlassLookSlider(stored = liquidGlassTint, onCommit = viewModel::setLiquidGlassTint)
                        }
                    }
                    SettingItem(
                        icon = SimpIcons.Subtitles,
                        title = stringResource(Res.string.scroll_long_text),
                        subtitle = stringResource(Res.string.scroll_long_text_description),
                        smallSubtitle = true,
                        switch = (scrollLongText to { viewModel.setTitleMarquee(it) }),
                    )
                    val textSizeLabels =
                        listOf(
                            TextSize.SMALL to stringResource(Res.string.text_size_small),
                            TextSize.DEFAULT to stringResource(Res.string.text_size_default),
                            TextSize.LARGE to stringResource(Res.string.text_size_large),
                        )
                    SettingItem(
                        icon = SimpIcons.Abc,
                        title = stringResource(Res.string.text_size),
                        subtitle = textSizeLabels.first { it.first == textSize }.second,
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.text_size) },
                                    selectOne =
                                        SettingAlertState.SelectData(
                                            listSelect = textSizeLabels.map { (size, label) -> (size == textSize) to label },
                                        ),
                                    confirm =
                                        runBlocking { getString(Res.string.change) } to { state ->
                                            textSizeLabels
                                                .firstOrNull { it.second == state.selectOne?.getSelected() }
                                                ?.let { (size, _) -> viewModel.setTextSize(size) }
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                }
            }
            SettingPage.AUDIO_PLAYBACK -> {
                SettingGroup(title = null) {
                    SettingItem(
                        icon = SimpIcons.SignalCellularAlt,
                        title = stringResource(Res.string.media_quality),
                        subtitle =
                            if (getPlatform() == Platform.Desktop) {
                                stringResource(Res.string.media_quality_summary_desktop, kbpsLabel(quality), kbpsLabel(downloadQuality))
                            } else {
                                stringResource(
                                    Res.string.media_quality_summary,
                                    kbpsLabel(quality),
                                    kbpsLabel(mobileQuality.ifEmpty { quality }),
                                    kbpsLabel(downloadQuality),
                                )
                            },
                        smallSubtitle = true,
                        onClick = { navController.navigate(MediaQualityDestination) },
                    )
                    SettingItem(
                        icon = SimpIcons.RecordVoiceOver,
                        title = stringResource(Res.string.preferred_audio_language),
                        subtitle = preferredAudioLanguage.ifEmpty { stringResource(Res.string.original_audio) },
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.preferred_audio_language) },
                                    textField =
                                        SettingAlertState.TextFieldData(
                                            label = runBlocking { getString(Res.string.preferred_audio_language) },
                                            value = preferredAudioLanguage,
                                            // Empty is valid here: it means "original audio".
                                            verifyCodeBlock = {
                                                (it.isEmpty() || it.isTwoLetterCode()) to
                                                    runBlocking { getString(Res.string.invalid_language_code) }
                                            },
                                        ),
                                    message = runBlocking { getString(Res.string.preferred_audio_language_message) },
                                    confirm =
                                        runBlocking { getString(Res.string.change) } to { state ->
                                            viewModel.setPreferredAudioLanguage(state.textField?.value ?: "")
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                }
                // iOS has no system equalizer to choose, so there the group carries only the two switches.
                if (getPlatform() == Platform.Android || getPlatform() == Platform.iOS) {
                    SettingGroup(title = stringResource(Res.string.audio)) {
                        SettingItem(
                            icon = SimpIcons.VolumeUp,
                            title = stringResource(Res.string.normalize_volume),
                            subtitle = stringResource(Res.string.balance_media_loudness),
                            switch = (normalizeVolume to { viewModel.setNormalizeVolume(it) }),
                        )
                        SettingItem(
                            icon = SimpIcons.VolumeOff,
                            title = stringResource(Res.string.skip_silent),
                            subtitle = stringResource(Res.string.skip_no_music_part),
                            switch = (skipSilent to { viewModel.setSkipSilent(it) }),
                        )
                        if (getPlatform() == Platform.Android) {
                            val equalizerTypeLabels =
                                listOf(
                                    DataStoreManager.EQUALIZER_TYPE_BUILT_IN to stringResource(Res.string.equalizer_type_built_in),
                                    DataStoreManager.EQUALIZER_TYPE_SYSTEM to stringResource(Res.string.equalizer_type_system),
                                )
                            SettingItem(
                                icon = SimpIcons.Tune,
                                title = stringResource(Res.string.equalizer_type),
                                subtitle = equalizerTypeLabels.firstOrNull { it.first == equalizerType }?.second ?: "",
                                onClick = {
                                    viewModel.setAlertData(
                                        SettingAlertState(
                                            title = runBlocking { getString(Res.string.equalizer_type) },
                                            selectOne =
                                                SettingAlertState.SelectData(
                                                    listSelect = equalizerTypeLabels.map { (it.first == equalizerType) to it.second },
                                                ),
                                            confirm =
                                                runBlocking { getString(Res.string.change) } to { state ->
                                                    val selected = state.selectOne?.getSelected()
                                                    equalizerTypeLabels.firstOrNull { it.second == selected }?.first?.let {
                                                        viewModel.setEqualizerType(it)
                                                    }
                                                },
                                            dismiss = runBlocking { getString(Res.string.cancel) },
                                        ),
                                    )
                                },
                            )
                            AnimatedVisibility(visible = equalizerType == DataStoreManager.EQUALIZER_TYPE_SYSTEM) {
                                SettingItem(
                                    icon = SimpIcons.OpenInNew,
                                    title = stringResource(Res.string.open_system_equalizer),
                                    subtitle =
                                        if (castState.isRemote) {
                                            stringResource(Res.string.not_available_while_casting)
                                        } else {
                                            stringResource(Res.string.use_your_system_equalizer)
                                        },
                                    isEnable = !castState.isRemote,
                                    onClick = {
                                        coroutineScope.launch {
                                            resultLauncher.launch()
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
                SettingGroup(title = stringResource(Res.string.playback)) {
                    // Under Playback rather than Audio because that whole group sits inside an
                    // Android-only branch — "Open system equalizer" is an Android feature — and this
                    // one is on both platforms: mpv's `af` chain on Desktop, an AudioProcessor in the
                    // Media3 sink on Android, driven from the same stored curve.
                    AnimatedVisibility(visible = getPlatform() != Platform.Android || equalizerType != DataStoreManager.EQUALIZER_TYPE_SYSTEM) {
                        Column {
                            SettingItem(
                                icon = SimpIcons.GraphicEq,
                                title = stringResource(Res.string.equalizer),
                                subtitle = stringResource(Res.string.equalizer_description),
                                smallSubtitle = true,
                                switch = (equalizerEnabled to { viewModel.setEqualizerEnabled(it) }),
                            )
                            // Only while on. A curve that visibly does nothing is worse than no curve —
                            // and the stored bands survive the switch, so turning it back on returns to
                            // the shape the user built rather than to flat.
                            AnimatedVisibility(visible = equalizerEnabled) {
                                // A panel has no text of its own to search: it follows its row.
                                if (settingShown(stringResource(Res.string.equalizer), stringResource(Res.string.equalizer_description))) {
                                    EqualizerSection()
                                }
                            }
                        }
                    }
                    // Beside the equalizer rather than in its own group: all three are the same kind of
                    // thing — one stored setting reshaping the audio on both backends — and a user
                    // hunting for "reverb" looks wherever the sound settings are, not under a heading
                    // they have to guess.
                    SettingItem(
                        icon = SimpIcons.AvTimer,
                        title = stringResource(Res.string.audio_delay),
                        subtitle = stringResource(Res.string.audio_delay_description),
                        smallSubtitle = true,
                        switch = (delayEnabled to { viewModel.setDelayEnabled(it) }),
                    )
                    // Only while on, like the curve — and the three values survive the switch, so
                    // turning it back on returns to the echo the user dialled in.
                    AnimatedVisibility(visible = delayEnabled) {
                        if (settingShown(stringResource(Res.string.audio_delay), stringResource(Res.string.audio_delay_description))) {
                            DelaySection()
                        }
                    }
                    SettingItem(
                        icon = SimpIcons.SurroundSound,
                        title = stringResource(Res.string.audio_reverb),
                        subtitle = stringResource(Res.string.audio_reverb_description),
                        smallSubtitle = true,
                        switch = (reverbEnabled to { viewModel.setReverbEnabled(it) }),
                    )
                    // Same again: the room and the wet level outlive the switch.
                    AnimatedVisibility(visible = reverbEnabled) {
                        if (settingShown(stringResource(Res.string.audio_reverb), stringResource(Res.string.audio_reverb_description))) {
                            ReverbSection()
                        }
                    }
                    SettingItem(
                        icon = SimpIcons.Headphones,
                        title = stringResource(Res.string.audio_eight_d),
                        subtitle =
                            when {
                                castState.isRemote -> stringResource(Res.string.not_available_while_casting)
                                !eightDAvailable -> stringResource(Res.string.eight_d_unavailable)
                                else -> stringResource(Res.string.audio_eight_d_description)
                            },
                        smallSubtitle = true,
                        switch = (eightDEnabled to viewModel::setEightDEnabled),
                        // A saved on-state may still be switched off when the native filter is absent.
                        isEnable = !castState.isRemote && (eightDAvailable || eightDEnabled),
                    )
                    AnimatedVisibility(visible = eightDEnabled && eightDAvailable && !castState.isRemote) {
                        if (settingShown(stringResource(Res.string.audio_eight_d), stringResource(Res.string.audio_eight_d_description))) {
                            EightDSection()
                        }
                    }
                    ToneEffectRow(
                        icon = SimpIcons.Sensors,
                        title = stringResource(Res.string.audio_modulation),
                        description = stringResource(Res.string.audio_modulation_description),
                        enabled = toneSettings.modulationOn,
                        casting = castState.isRemote,
                        onEnabledChange = viewModel::setModulationEnabled,
                    ) {
                        ModulationSection()
                    }
                    ToneEffectRow(
                        icon = SimpIcons.SurroundSound,
                        title = stringResource(Res.string.audio_distortion),
                        description = stringResource(Res.string.audio_distortion_description),
                        enabled = toneSettings.distortionOn,
                        casting = castState.isRemote,
                        onEnabledChange = viewModel::setDistortionEnabled,
                    ) {
                        DistortionSection()
                    }
                    ToneEffectRow(
                        icon = SimpIcons.Headphones,
                        title = stringResource(Res.string.audio_crossfeed),
                        description = stringResource(Res.string.audio_crossfeed_description),
                        enabled = toneSettings.crossfeedOn,
                        casting = castState.isRemote,
                        onEnabledChange = viewModel::setCrossfeedEnabled,
                    ) {
                        CrossfeedSection()
                    }
                    ToneEffectRow(
                        icon = SimpIcons.DarkMode,
                        title = stringResource(Res.string.audio_night_mode),
                        description = stringResource(Res.string.audio_night_mode_description),
                        enabled = toneSettings.nightOn,
                        casting = castState.isRemote,
                        onEnabledChange = viewModel::setNightModeEnabled,
                    ) {
                        NightModeSection()
                    }
                    ToneEffectRow(
                        icon = SimpIcons.Speaker,
                        title = stringResource(Res.string.audio_mono_balance),
                        description = stringResource(Res.string.audio_mono_balance_description),
                        enabled = toneSettings.outputMixOn,
                        casting = castState.isRemote,
                        onEnabledChange = viewModel::setOutputMixEnabled,
                    ) {
                        MonoBalanceSection()
                    }
                    SettingItem(
                        icon = SimpIcons.Save,
                        title = stringResource(Res.string.save_playback_state),
                        subtitle = stringResource(Res.string.save_shuffle_and_repeat_mode),
                        switch = (savePlaybackState to { viewModel.setSavedPlaybackState(it) }),
                    )
                    SettingItem(
                        icon = SimpIcons.ThumbDown,
                        title = stringResource(Res.string.skip_disliked_songs),
                        subtitle = stringResource(Res.string.skip_disliked_songs_description),
                        smallSubtitle = true,
                        switch = (skipDislikedSongs to { viewModel.setSkipDislikedSongs(it) }),
                    )
                    SettingItem(
                        icon = SimpIcons.MusicOff,
                        title = stringResource(Res.string.pause_when_muted),
                        subtitle = stringResource(Res.string.pause_when_muted_description),
                        smallSubtitle = true,
                        switch = (pauseWhenMuted to { viewModel.setPauseWhenMuted(it) }),
                    )
                    SettingItem(
                        icon = SimpIcons.Replay,
                        title = stringResource(Res.string.resume_long_tracks),
                        subtitle = stringResource(Res.string.resume_long_tracks_description),
                        smallSubtitle = true,
                        switch = (resumeLongTracks to { viewModel.setResumeLongTracks(it) }),
                    )
                    if (getPlatform() == Platform.Android) {
                        SettingItem(
                            icon = SimpIcons.PowerSettingsNew,
                            title = stringResource(Res.string.kill_service_on_exit),
                            subtitle = stringResource(Res.string.kill_service_on_exit_description),
                            switch = (killServiceOnExit to { viewModel.setKillServiceOnExit(it) }),
                        )
                    }
                    // Crossfade (all platforms)
                    SettingItem(
                        icon = SimpIcons.CompareArrows,
                        title = stringResource(Res.string.crossfade),
                        subtitle =
                            if (castState.isRemote) {
                                stringResource(Res.string.not_available_while_casting)
                            } else {
                                stringResource(Res.string.crossfade_description)
                            },
                        smallSubtitle = true,
                        switch = (crossfadeEnabled to { viewModel.setCrossfadeEnabled(it) }),
                        isEnable = !castState.isRemote,
                    )
                    AnimatedVisibility(visible = crossfadeEnabled) {
                        Column {
                            SettingItem(
                                icon = SimpIcons.Timer,
                                title = stringResource(Res.string.crossfade_duration),
                                subtitle =
                                    if (castState.isRemote) {
                                        stringResource(Res.string.not_available_while_casting)
                                    } else if (crossfadeDuration == DataStoreManager.CROSSFADE_DURATION_AUTO) {
                                        stringResource(Res.string.crossfade_auto)
                                    } else {
                                        "${crossfadeDuration / 1000}s"
                                    },
                                isEnable = !castState.isRemote,
                                onClick = {
                                    viewModel.setAlertData(
                                        SettingAlertState(
                                            title = runBlocking { getString(Res.string.crossfade_duration) },
                                            selectOne =
                                                SettingAlertState.SelectData(
                                                    listSelect =
                                                        listOf(
                                                            (crossfadeDuration == DataStoreManager.CROSSFADE_DURATION_AUTO) to
                                                                runBlocking { getString(Res.string.crossfade_auto) },
                                                            (crossfadeDuration == 1000) to "1s",
                                                            (crossfadeDuration == 2000) to "2s",
                                                            (crossfadeDuration == 3000) to "3s",
                                                            (crossfadeDuration == 5000) to "5s",
                                                            (crossfadeDuration == 8000) to "8s",
                                                            (crossfadeDuration == 10000) to "10s",
                                                            (crossfadeDuration == 12000) to "12s",
                                                            (crossfadeDuration == 15000) to "15s",
                                                            (crossfadeDuration == 20000) to "20s",
                                                            (crossfadeDuration == 30000) to "30s",
                                                        ),
                                                ),
                                            confirm =
                                                runBlocking { getString(Res.string.change) } to { state ->
                                                    val duration =
                                                        when (state.selectOne?.getSelected()) {
                                                            runBlocking {
                                                                getString(
                                                                    Res.string.crossfade_auto,
                                                                )
                                                            },
                                                            -> DataStoreManager.CROSSFADE_DURATION_AUTO
                                                            "1s" -> 1000
                                                            "2s" -> 2000
                                                            "3s" -> 3000
                                                            "5s" -> 5000
                                                            "8s" -> 8000
                                                            "10s" -> 10000
                                                            "12s" -> 12000
                                                            "15s" -> 15000
                                                            "20s" -> 20000
                                                            "30s" -> 30000
                                                            else -> 5000
                                                        }
                                                    viewModel.setCrossfadeDuration(duration)
                                                },
                                            dismiss = runBlocking { getString(Res.string.cancel) },
                                        ),
                                    )
                                },
                            )
    //                        if (getPlatform() == Platform.Android) {
                            SettingItem(
                                icon = SimpIcons.MusicNote,
                                title = stringResource(Res.string.crossfade_dj_mode),
                                subtitle =
                                    if (castState.isRemote) {
                                        stringResource(Res.string.not_available_while_casting)
                                    } else {
                                        stringResource(Res.string.crossfade_dj_mode_description)
                                    },
                                smallSubtitle = true,
                                switch = ((crossfadeDjMode) to { viewModel.setCrossfadeDjMode(it) }),
                                isEnable = !castState.isRemote,
                            )
                            SettingItem(
                                icon = SimpIcons.Album,
                                title = stringResource(Res.string.crossfade_skip_album),
                                subtitle =
                                    if (castState.isRemote) {
                                        stringResource(Res.string.not_available_while_casting)
                                    } else {
                                        stringResource(Res.string.crossfade_skip_album_description)
                                    },
                                smallSubtitle = true,
                                switch = ((crossfadeSkipAlbum) to { viewModel.setCrossfadeSkipAlbum(it) }),
                                isEnable = !castState.isRemote,
                            )
    //                        }
                        }
                    }
                }
                SettingGroup(title = stringResource(Res.string.content)) {
                    SettingItem(
                        icon = SimpIcons.Movie,
                        title = stringResource(Res.string.play_video_for_video_track_instead_of_audio_only),
                        subtitle = stringResource(Res.string.such_as_music_video_lyrics_video_podcasts_and_more),
                        smallSubtitle = true,
                        switch = (playVideo to { viewModel.setPlayVideoInsteadOfAudio(it) }),
                    )
                    SettingItem(
                        icon = SimpIcons.Headphones,
                        title = stringResource(Res.string.radio_audio_only),
                        subtitle = stringResource(Res.string.radio_audio_only_description),
                        smallSubtitle = true,
                        switch = (radioAudioOnly to { viewModel.setRadioAudioOnly(it) }),
                    )
                    SettingItem(
                        icon = SimpIcons.AutoAwesome,
                        title = stringResource(Res.string.skip_ai_artists),
                        subtitle = stringResource(Res.string.skip_ai_artists_description),
                        smallSubtitle = true,
                        switch = (skipAiArtists to { viewModel.setSkipAiArtists(it) }),
                    )
                    SettingItem(
                        icon = SimpIcons.Block,
                        title = stringResource(Res.string.blocked_songs_and_artists),
                        subtitle = 
                            listOfNotNull(
                                blockedContent.artists.size
                                    .takeIf { it > 0 }
                                    ?.let { pluralStringResource(Res.plurals.library_artist_count, it, it) },
                                blockedContent.songs.size
                                    .takeIf { it > 0 }
                                    ?.let { pluralStringResource(Res.plurals.liked_songs_count, it, it) },
                            ).joinToString(", ").ifEmpty { stringResource(Res.string.blocked_none) },
                        smallSubtitle = true,
                        onClick = { showBlockedContent = true },
                    )
                    SettingItem(
                        icon = SimpIcons.Explicit,
                        title = stringResource(Res.string.play_explicit_content),
                        subtitle = stringResource(Res.string.play_explicit_content_description),
                        switch = (explicitContentEnabled to { viewModel.setExplicitContentEnabled(it) }),
                    )
                }
                SettingGroup(
                    title = stringResource(Res.string.sponsorBlock),
                    // The project's note sits under the card, where a grouped list keeps its explanations.
                    footer = {
                        val beforeUrl = stringResource(Res.string.sponsor_block_intro).substringBefore("https://sponsor.ajay.app/")
                        val afterUrl = stringResource(Res.string.sponsor_block_intro).substringAfter("https://sponsor.ajay.app/")
                        Text(
                            buildAnnotatedString {
                                append(beforeUrl)
                                withLink(
                                    LinkAnnotation.Url(
                                        "https://sponsor.ajay.app/",
                                        TextLinkStyles(style = SpanStyle(color = MaterialTheme.colorScheme.primary)),
                                    ),
                                ) {
                                    append("https://sponsor.ajay.app/")
                                }
                                append(afterUrl)
                            },
                            style = typo().bodySmall,
                        )
                    },
                ) {
                    SettingItem(
                        icon = SimpIcons.Block,
                        title = stringResource(Res.string.enable_sponsor_block),
                        subtitle = stringResource(Res.string.skip_sponsor_part_of_video),
                        switch = (enableSponsorBlock to { viewModel.setSponsorBlockEnabled(it) }),
                    )
                    val listName =
                        SponsorBlockType.toList().map { it.displayString() }
                    SettingItem(
                        icon = SimpIcons.FormatListBulleted,
                        title = stringResource(Res.string.categories_sponsor_block),
                        subtitle = stringResource(Res.string.what_segments_will_be_skipped),
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.categories_sponsor_block) },
                                    multipleSelect =
                                        SettingAlertState.SelectData(
                                            listSelect =
                                                listName
                                                    .mapIndexed { index, item ->
                                                        (
                                                            skipSegments?.contains(
                                                                SponsorBlockType.toList().getOrNull(index)?.value,
                                                            ) == true
                                                        ) to item
                                                    }.also {
                                                        Logger.w("SettingScreen", "SettingAlertState: $skipSegments")
                                                        Logger.w("SettingScreen", "SettingAlertState: $it")
                                                    },
                                        ),
                                    confirm =
                                        runBlocking { getString(Res.string.save) } to { state ->
                                            viewModel.setSponsorBlockCategories(
                                                state.multipleSelect
                                                    ?.getListSelected()
                                                    ?.map { selected ->
                                                        listName.indexOf(selected)
                                                    }?.mapNotNull { s ->
                                                        SponsorBlockType.toList().getOrNull(s).let {
                                                            it?.value
                                                        }
                                                    }?.toCollection(ArrayList()) ?: arrayListOf(),
                                            )
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                        isEnable = enableSponsorBlock,
                    )
                }
            }
            SettingPage.LYRICS_AI -> {
                SettingGroup(title = stringResource(Res.string.lyrics)) {
                    // Independent of BOTH style settings, and not gated on Android 12: this changes
                    // what the words SAY, not how they are drawn, so it applies to every style on
                    // every version. Sits next to them because a user looking for "something about
                    // lyrics" looks in one place.
                    val romanizationLabels =
                        listOf(
                            RomanizationLanguage.JAPANESE to stringResource(Res.string.romanization_japanese),
                            RomanizationLanguage.KOREAN to stringResource(Res.string.romanization_korean),
                            RomanizationLanguage.CHINESE to stringResource(Res.string.romanization_chinese),
                            RomanizationLanguage.HINDI to stringResource(Res.string.romanization_hindi),
                            RomanizationLanguage.PUNJABI to stringResource(Res.string.romanization_punjabi),
                            RomanizationLanguage.RUSSIAN to stringResource(Res.string.romanization_russian),
                            RomanizationLanguage.UKRAINIAN to stringResource(Res.string.romanization_ukrainian),
                            RomanizationLanguage.SERBIAN to stringResource(Res.string.romanization_serbian),
                            RomanizationLanguage.BULGARIAN to stringResource(Res.string.romanization_bulgarian),
                            RomanizationLanguage.BELARUSIAN to stringResource(Res.string.romanization_belarusian),
                            RomanizationLanguage.KYRGYZ to stringResource(Res.string.romanization_kyrgyz),
                            RomanizationLanguage.MACEDONIAN to stringResource(Res.string.romanization_macedonian),
                            RomanizationLanguage.BENGALI to stringResource(Res.string.romanization_bengali),
                            RomanizationLanguage.GUJARATI to stringResource(Res.string.romanization_gujarati),
                            RomanizationLanguage.TAMIL to stringResource(Res.string.romanization_tamil),
                            RomanizationLanguage.TELUGU to stringResource(Res.string.romanization_telugu),
                            RomanizationLanguage.KANNADA to stringResource(Res.string.romanization_kannada),
                            RomanizationLanguage.MALAYALAM to stringResource(Res.string.romanization_malayalam),
                            RomanizationLanguage.GREEK to stringResource(Res.string.romanization_greek),
                            RomanizationLanguage.GEORGIAN to stringResource(Res.string.romanization_georgian),
                        )
                    val romanizationSelected = RomanizationLanguage.parse(romanizationStored)
                    SettingItem(
                        icon = SimpIcons.Abc,
                        title = stringResource(Res.string.lyrics_romanization),
                        // Two different jobs for one line. Off, the row has to explain what the
                        // feature IS — nobody guesses "romanization" from the title alone. On, the only
                        // question worth answering at a glance is which of them are picked, and
                        // the explanation has served its purpose.
                        subtitle =
                            if (romanizationSelected.isEmpty()) {
                                stringResource(Res.string.lyrics_romanization_description)
                            } else {
                                val selectedNames =
                                    romanizationLabels.filter { it.first in romanizationSelected }.joinToString(", ") { it.second }
                                // Japanese is the one language with a dictionary pack to fetch; while
                                // that is in flight — or has failed — the row says so, instead of
                                // listing Japanese as if it were already live.
                                when {
                                    RomanizationLanguage.JAPANESE !in romanizationSelected -> selectedNames
                                    japaneseDictionaryState == RomanizationDictionaryState.DOWNLOADING ->
                                        "$selectedNames — ${stringResource(Res.string.romanization_japanese_dict_downloading)}"
                                    japaneseDictionaryState == RomanizationDictionaryState.FAILED ->
                                        "$selectedNames — ${stringResource(Res.string.romanization_japanese_dict_failed)}"
                                    else -> selectedNames
                                }
                            },
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.lyrics_romanization) },
                                    // NO `message` here, deliberately. The dialog picks its body with
                                    // an if/else-if chain that tests `message` FIRST, and that branch
                                    // renders only the text and an optional textField — a multipleSelect
                                    // passed alongside it is never reached, so the dialog came up with
                                    // the description and no languages at all.
                                    multipleSelect =
                                        SettingAlertState.SelectData(
                                            listSelect =
                                                romanizationLabels.map { (language, label) ->
                                                    (language in romanizationSelected) to label
                                                },
                                        ),
                                    confirm =
                                        runBlocking { getString(Res.string.save) } to { state ->
                                            val chosen = state.multipleSelect?.getListSelected().orEmpty()
                                            val languages =
                                                romanizationLabels.filter { it.second in chosen }.map { it.first }.toSet()
                                            sharedViewModel.setRomanizationLanguages(languages)
                                            // Japanese needs its dictionary pack on disk. A no-op when
                                            // it is already there (or bundled, as on Desktop) — and the
                                            // retry after a FAILED attempt is simply confirming again.
                                            if (RomanizationLanguage.JAPANESE in languages) {
                                                viewModel.downloadJapaneseDictionaryIfNeeded()
                                            }
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.Lyrics,
                        title = stringResource(Res.string.lyrics_sources),
                        subtitle = lyricsSources.summary(spotifyLoggedIn),
                        onClick = { showLyricsSources = true },
                    )

                    SettingItem(
                        icon = SimpIcons.AvTimer,
                        title = stringResource(Res.string.lyrics_offset),
                        subtitle =
                            stringResource(
                                Res.string.lyrics_offset_value,
                                if (lyricsOffsetMs > 0) "+$lyricsOffsetMs" else lyricsOffsetMs.toString(),
                            ),
                        onClick = { showLyricsOffsetDialog = true },
                    )
                    CommunityLyricsFixesItem()

                    translationLanguageRow()
                    SettingItem(
                        icon = SimpIcons.Subtitles,
                        title = stringResource(Res.string.youtube_subtitle_language),
                        subtitle = languageName(youtubeSubtitleLanguage),
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.youtube_subtitle_language) },
                                    selectOne =
                                        SettingAlertState.SelectData(
                                            listSelect =
                                                namedLanguageCodes().map { code ->
                                                    (code == youtubeSubtitleLanguage.lowercase()) to code
                                                },
                                        ),
                                    optionLabel = ::languageName,
                                    optionSecondary = ::languageNativeName,
                                    confirm =
                                        runBlocking { getString(Res.string.change) } to { state ->
                                            state.selectOne?.getSelected()?.takeIf { it.isNotEmpty() }?.let {
                                                viewModel.setYoutubeSubtitleLanguage(it)
                                            }
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.Movie,
                        title = stringResource(Res.string.youtube_transcript_for_videos),
                        subtitle = stringResource(Res.string.youtube_transcript_for_videos_description),
                        switch = (youtubeTranscriptForVideos to { viewModel.setYoutubeTranscriptForVideos(it) }),
                    )
                    SettingItem(
                        icon = SimpIcons.Subtitles,
                        title = stringResource(Res.string.youtube_auto_captions),
                        subtitle = stringResource(Res.string.youtube_auto_captions_description),
                        switch = (youtubeAutoCaptions to { viewModel.setYoutubeAutoCaptions(it) }),
                    )
                    SettingItem(
                        icon = SimpIcons.Groups,
                        title = stringResource(Res.string.help_build_lyrics_database),
                        subtitle = stringResource(Res.string.help_build_lyrics_database_description),
                        switch = (helpBuildLyricsDatabase to { viewModel.setHelpBuildLyricsDatabase(it) }),
                    )
                    SettingItem(
                        icon = SimpIcons.Person,
                        title = stringResource(Res.string.contributor_name),
                        subtitle = contributor.first.ifEmpty { stringResource(Res.string.anonymous) },
                        isEnable = helpBuildLyricsDatabase,
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.contributor_name) },
                                    textField =
                                        SettingAlertState.TextFieldData(
                                            label = runBlocking { getString(Res.string.contributor_name) },
                                            value = "",
                                        ),
                                    message = "",
                                    confirm =
                                        runBlocking { getString(Res.string.set) } to { state ->
                                            viewModel.setContributorName(state.textField?.value ?: "")
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.Mail,
                        title = stringResource(Res.string.contributor_email),
                        subtitle = contributor.second.ifEmpty { stringResource(Res.string.anonymous) },
                        isEnable = helpBuildLyricsDatabase,
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.contributor_email) },
                                    textField =
                                        SettingAlertState.TextFieldData(
                                            label = runBlocking { getString(Res.string.contributor_email) },
                                            value = "",
                                            verifyCodeBlock = {
                                                if (it.isNotEmpty()) {
                                                    (it.contains("@")) to runBlocking { getString(Res.string.invalid) }
                                                } else {
                                                    true to ""
                                                }
                                            },
                                        ),
                                    message = "",
                                    confirm =
                                        runBlocking { getString(Res.string.set) } to { state ->
                                            viewModel.setContributorEmail(state.textField?.value ?: "")
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                }
                SettingGroup(title = stringResource(Res.string.ai)) {
                    SettingItem(
                        icon = SimpIcons.AutoAwesome,
                        title = stringResource(Res.string.ai_translation),
                        subtitle =
                            stringResource(
                                when {
                                    // Kilo translates with no key.
                                    !isHasApiKey && aiProvider != DataStoreManager.AI_PROVIDER_KILO -> Res.string.ai_translation_not_set_up
                                    useAITranslation -> Res.string.ai_translation_on
                                    else -> Res.string.ai_translation_off
                                },
                            ),
                        onClick = { openPage = SettingPage.AI_TRANSLATION.name },
                    )
                }
            }
            SettingPage.AI_TRANSLATION -> {
                // The guide is prose, not a row: it stays out of search results.
                // Kilo needs no key, so there is nothing to walk through.
                if (LocalSettingSearch.current.isEmpty() && aiProvider != DataStoreManager.AI_PROVIDER_KILO) AiKeyGuide(aiProvider)
                SettingGroup(title = stringResource(Res.string.ai)) {
                    SettingItem(
                        icon = SimpIcons.AutoAwesome,
                        title = stringResource(Res.string.ai_provider),
                        subtitle =
                            when (aiProvider) {
                                DataStoreManager.AI_PROVIDER_OPENAI -> stringResource(Res.string.openai)
                                DataStoreManager.AI_PROVIDER_GEMINI -> stringResource(Res.string.gemini)
                                DataStoreManager.AI_PROVIDER_CUSTOM_OPENAI -> stringResource(Res.string.openai_api_compatible)
                                DataStoreManager.AI_PROVIDER_KILO -> kiloName
                                else -> stringResource(Res.string.unknown)
                            },
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.ai_provider) },
                                    selectOne =
                                        SettingAlertState.SelectData(
                                            listSelect =
                                                listOf(
                                                    (aiProvider == DataStoreManager.AI_PROVIDER_OPENAI) to
                                                        runBlocking { getString(Res.string.openai) },
                                                    (aiProvider == DataStoreManager.AI_PROVIDER_GEMINI) to
                                                        runBlocking { getString(Res.string.gemini) },
                                                    (aiProvider == DataStoreManager.AI_PROVIDER_CUSTOM_OPENAI) to
                                                        runBlocking { getString(Res.string.openai_api_compatible) },
                                                    (aiProvider == DataStoreManager.AI_PROVIDER_KILO) to kiloName,
                                                ),
                                        ),
                                    confirm =
                                        runBlocking { getString(Res.string.change) } to { state ->
                                            viewModel.setAIProvider(
                                                when (state.selectOne?.getSelected()) {
                                                    runBlocking { getString(Res.string.openai) } -> DataStoreManager.AI_PROVIDER_OPENAI
                                                    runBlocking { getString(Res.string.gemini) } -> DataStoreManager.AI_PROVIDER_GEMINI
                                                    runBlocking {
                                                        getString(
                                                            Res.string.openai_api_compatible,
                                                        )
                                                    },
                                                    -> DataStoreManager.AI_PROVIDER_CUSTOM_OPENAI

                                                    kiloName -> DataStoreManager.AI_PROVIDER_KILO

                                                    else -> DataStoreManager.AI_PROVIDER_OPENAI
                                                },
                                            )
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.Key,
                        title = stringResource(Res.string.ai_api_key),
                        subtitle = if (isHasApiKey) "XXXXXXXXXX" else "N/A",
                        isEnable = aiProvider != DataStoreManager.AI_PROVIDER_KILO,
                        onClick = {
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.ai_api_key) },
                                    textField =
                                        SettingAlertState.TextFieldData(
                                            label = runBlocking { getString(Res.string.ai_api_key) },
                                            value = "",
                                            verifyCodeBlock = {
                                                (it.isNotEmpty()) to runBlocking { getString(Res.string.invalid_api_key) }
                                            },
                                        ),
                                    message = "",
                                    confirm =
                                        runBlocking { getString(Res.string.set) } to { state ->
                                            viewModel.setAIApiKey(state.textField?.value ?: "")
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.Memory,
                        title = stringResource(Res.string.custom_ai_model_id),
                        subtitle =
                            customModelId.ifEmpty {
                                stringResource(
                                    if (aiProvider == DataStoreManager.AI_PROVIDER_KILO) {
                                        Res.string.default_model_kilo
                                    } else {
                                        Res.string.default_models
                                    },
                                )
                            },
                        isEnable = aiProvider != DataStoreManager.AI_PROVIDER_KILO,
                        onClick = {
                            if (aiProvider == DataStoreManager.AI_PROVIDER_GEMINI) {
                                // Gemini lists its own models; the other providers keep the typed ID.
                                viewModel.loadAiModels()
                                showAiModelPicker = true
                                return@SettingItem
                            }
                            viewModel.setAlertData(
                                SettingAlertState(
                                    title = runBlocking { getString(Res.string.custom_ai_model_id) },
                                    textField =
                                        SettingAlertState.TextFieldData(
                                            label = runBlocking { getString(Res.string.custom_ai_model_id) },
                                            value = "",
                                            verifyCodeBlock = {
                                                (it.isNotEmpty() && !it.contains(" ")) to runBlocking { getString(Res.string.invalid) }
                                            },
                                        ),
                                    message = runBlocking { getString(Res.string.custom_model_id_messages) },
                                    confirm =
                                        runBlocking { getString(Res.string.set) } to { state ->
                                            viewModel.setCustomModelId(state.textField?.value ?: "")
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                    // Custom OpenAI Base URL - only show when Custom OpenAI is selected
                    if (aiProvider == DataStoreManager.AI_PROVIDER_CUSTOM_OPENAI) {
                        val defaultBaseUrl = "https://api.openai.com/v1/"
                        val customBaseUrlTitle = stringResource(Res.string.custom_base_url)
                        val baseUrlLabel = stringResource(Res.string.base_url)
                        val invalidUrlFormat = stringResource(Res.string.invalid_url_format)
                        val customBaseUrlMessage = stringResource(Res.string.custom_base_url_message, defaultBaseUrl)
                        val customHeadersJsonTitle = stringResource(Res.string.custom_headers_json)
                        val headersJsonLabel = stringResource(Res.string.headers_json)
                        val invalidJsonFormat = stringResource(Res.string.invalid_json_format)
                        // The example JSON stays out of the translated text, so no translation can break it.
                        val customHeadersMessage =
                            stringResource(Res.string.custom_headers_message) + "\n{\"key1\":\"value1\",\"key2\":\"value2\"}"
                        SettingItem(
                            icon = SimpIcons.Link,
                            title = customBaseUrlTitle,
                            subtitle = customOpenAIBaseUrl.ifEmpty { defaultBaseUrl },
                            onClick = {
                                viewModel.setAlertData(
                                    SettingAlertState(
                                        title = customBaseUrlTitle,
                                        textField =
                                            SettingAlertState.TextFieldData(
                                                label = baseUrlLabel,
                                                value = customOpenAIBaseUrl,
                                                verifyCodeBlock = {
                                                    (it.isEmpty() || it.startsWith("http")) to invalidUrlFormat
                                                },
                                            ),
                                        message = customBaseUrlMessage,
                                        confirm =
                                            runBlocking { getString(Res.string.set) } to { state ->
                                                val baseUrl = state.textField?.value ?: ""
                                                viewModel.setCustomOpenAIBaseUrl(baseUrl)
                                                localNetworkPermission.requestIfNeeded(baseUrl)
                                            },
                                        dismiss = runBlocking { getString(Res.string.cancel) },
                                    ),
                                )
                            },
                        )
                        SettingItem(
                            icon = SimpIcons.Code,
                            title = stringResource(Res.string.custom_headers),
                            subtitle = stringResource(if (customOpenAIHeaders.isNotEmpty()) Res.string.configured else Res.string.not_set),
                            onClick = {
                                viewModel.setAlertData(
                                    SettingAlertState(
                                        title = customHeadersJsonTitle,
                                        textField =
                                            SettingAlertState.TextFieldData(
                                                label = headersJsonLabel,
                                                value = customOpenAIHeaders,
                                                verifyCodeBlock = { input ->
                                                    if (input.isEmpty()) {
                                                        true to null
                                                    } else {
                                                        try {
                                                            // Simple validation: check if it looks like JSON
                                                            val trimmed = input.trim()
                                                            (trimmed.startsWith("{") && trimmed.endsWith("}")) to invalidJsonFormat
                                                        } catch (e: Exception) {
                                                            false to invalidJsonFormat
                                                        }
                                                    }
                                                },
                                            ),
                                        message = customHeadersMessage,
                                        confirm =
                                            runBlocking { getString(Res.string.set) } to { state ->
                                                viewModel.setCustomOpenAIHeaders(state.textField?.value ?: "")
                                            },
                                        dismiss = runBlocking { getString(Res.string.cancel) },
                                    ),
                                )
                            },
                        )
                    }
                    SettingItem(
                        icon = SimpIcons.Translate,
                        title = stringResource(Res.string.use_ai_translation),
                        subtitle = stringResource(Res.string.use_ai_translation_description),
                        switch = (useAITranslation to { viewModel.setAITranslation(it) }),
                        // Kilo translates with no key.
                        isEnable = isHasApiKey || aiProvider == DataStoreManager.AI_PROVIDER_KILO,
                    )
                    translationLanguageRow()
                }
            }
            SettingPage.ACCOUNTS_SYNC -> {
                SettingGroup(title = stringResource(Res.string.youtube_account)) {
                    SettingItem(
                        icon = SimpIcons.Person,
                        title = stringResource(Res.string.youtube_account),
                        subtitle = stringResource(Res.string.manage_your_youtube_accounts),
                        onClick = {
                            viewModel.getAllGoogleAccount()
                            showYouTubeAccountDialog = true
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.Sync,
                        title = stringResource(Res.string.sync_follow_to_youtube),
                        subtitle = stringResource(Res.string.sync_follow_to_youtube_description),
                        smallSubtitle = true,
                        switch = (syncFollowToYouTube to { viewModel.setSyncFollowToYouTube(it) }),
                        // Writing to someone's YouTube account needs a session, so the row is dead
                        // while signed out. Clearing the stored flag is NOT done from here: the reset
                        // belongs to the logout itself (SettingsViewModel.setUsedAccount /
                        // logOutAllYouTube), which runs whether or not Settings is ever opened.
                        isEnable = loggedIn == DataStoreManager.TRUE,
                    )
                    SettingItem(
                        icon = SimpIcons.Send,
                        title = stringResource(Res.string.send_back_listening_data_to_google),
                        subtitle =
                            stringResource(
                                Res.string
                                    .upload_your_listening_history_to_youtube_music_server_it_will_make_yt_music_recommendation_system_better_working_only_if_logged_in,
                            ),
                        smallSubtitle = true,
                        switch = (sendData to { viewModel.setSendBackToGoogle(it) }),
                    )
                    /*
                    SettingItem(
                        icon = SimpIcons.Favorite,
                        title = stringResource(Res.string.combine_local_and_youtube_liked_songs),
                        subtitle = stringResource(Res.string.combine_local_and_youtube_liked_songs_description),
                        switch = (combineLocalAndYouTubeLiked to { viewModel.setCombineLocalAndYouTubeLiked(it) })
                    )
                     */
                }
                SettingGroup(title = stringResource(Res.string.spotify)) {
                    SettingItem(
                        icon = SimpIcons.Person,
                        // The title follows the state: a row that still reads "Log in" while logged in
                        // gives no clue that tapping it signs you out.
                        title =
                            if (spotifyLoggedIn) {
                                stringResource(Res.string.log_out_from_spotify)
                            } else {
                                stringResource(Res.string.log_in_to_spotify)
                            },
                        subtitle =
                            if (spotifyLoggedIn) {
                                stringResource(Res.string.logged_in)
                            } else {
                                stringResource(Res.string.intro_login_to_spotify)
                            },
                        onClick = {
                            if (spotifyLoggedIn) {
                                viewModel.confirmLogOut(
                                    confirmLabel = runBlocking { getString(Res.string.log_out_from_spotify) },
                                ) { viewModel.setSpotifyLogIn(false) }
                            } else {
                                navController.navigate(SpotifyLoginDestination)
                            }
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.Lyrics,
                        title = stringResource(Res.string.enable_spotify_lyrics),
                        subtitle = stringResource(Res.string.spotify_lyrícs_info),
                        switch = (spotifyLyrics to { viewModel.setSpotifyLyrics(it) }),
                        isEnable = spotifyLoggedIn,
                    )
                    SettingItem(
                        icon = SimpIcons.Movie,
                        title = stringResource(Res.string.enable_canvas),
                        subtitle = stringResource(Res.string.canvas_info),
                        switch = (spotifyCanvas to { viewModel.setSpotifyCanvas(it) }),
                        isEnable = spotifyLoggedIn,
                    )
                    // Sits with the canvas because it replaces it, but carries no isEnable: the two
                    // rows above need a Spotify session and this one needs no account at all, so
                    // gating it on spotifyLoggedIn would lock it away from the users it works for.
                    SettingItem(
                        icon = SimpIcons.Animation,
                        title = stringResource(Res.string.enable_animated_artwork),
                        subtitle = stringResource(Res.string.animated_artwork_info),
                        switch = (amAnimatedArtwork to { viewModel.setAMAnimatedArtwork(it) }),
                    )
                }
                SettingGroup(title = stringResource(Res.string.discord_integration)) {
                    SettingItem(
                        icon = SimpIcons.Person,
                        title =
                            if (discordLoggedIn) {
                                stringResource(Res.string.log_out_from_discord)
                            } else {
                                stringResource(Res.string.log_in_to_discord)
                            },
                        subtitle =
                            if (discordLoggedIn) {
                                stringResource(Res.string.logged_in)
                            } else {
                                stringResource(Res.string.intro_login_to_discord)
                            },
                        onClick = {
                            if (discordLoggedIn) {
                                viewModel.confirmLogOut(
                                    confirmLabel = runBlocking { getString(Res.string.log_out_from_discord) },
                                ) { viewModel.logOutDiscord() }
                            } else {
                                navController.navigate(DiscordLoginDestination)
                            }
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.SportsEsports,
                        title = stringResource(Res.string.enable_rich_presence),
                        subtitle = stringResource(Res.string.rich_presence_info),
                        switch = (richPresenceEnabled to { viewModel.setDiscordRichPresenceEnabled(it) }),
                        isEnable = discordLoggedIn,
                    )
                }
                // Hidden entirely when the build carries no Last.fm credentials — a FOSS build, or a full
                // build whose local.properties has no key.
                if (viewModel.lastfmAvailable) {
                    SettingGroup(title = stringResource(Res.string.lastfm_integration)) {
                        SettingItem(
                            icon = SimpIcons.Person,
                            title =
                                if (lastfmLoggedIn) {
                                    stringResource(Res.string.log_out_from_lastfm)
                                } else {
                                    stringResource(Res.string.log_in_to_lastfm)
                                },
                            subtitle =
                                if (lastfmLoggedIn) {
                                    stringResource(Res.string.logged_in_as, lastfmUsername)
                                } else {
                                    stringResource(Res.string.intro_login_to_lastfm)
                                },
                            onClick = {
                                if (lastfmLoggedIn) {
                                    viewModel.confirmLogOut(
                                        confirmLabel = runBlocking { getString(Res.string.log_out_from_lastfm) },
                                    ) { viewModel.logOutLastfm() }
                                } else {
                                    navController.navigate(LastfmLoginDestination)
                                }
                            },
                        )
                        SettingItem(
                            icon = SimpIcons.Insights,
                            title = stringResource(Res.string.enable_scrobbling),
                            subtitle = stringResource(Res.string.scrobbling_info),
                            switch = (lastfmScrobbleEnabled to { viewModel.setLastfmScrobbleEnabled(it) }),
                            isEnable = lastfmLoggedIn,
                        )
                    }
                }
                // ListenBrainz needs no app credentials, so unlike Last.fm it shows in every build.
                SettingGroup(title = stringResource(Res.string.listenbrainz)) {
                    SettingItem(
                        icon = SimpIcons.Person,
                        title =
                            if (listenBrainzLoggedIn) {
                                stringResource(Res.string.log_out_from_listenbrainz)
                            } else {
                                stringResource(Res.string.log_in_to_listenbrainz)
                            },
                        subtitle =
                            if (listenBrainzLoggedIn) {
                                stringResource(Res.string.logged_in_as, listenBrainzUsername)
                            } else {
                                stringResource(Res.string.intro_login_to_listenbrainz)
                            },
                        onClick = {
                            if (listenBrainzLoggedIn) {
                                viewModel.confirmLogOut(
                                    confirmLabel = runBlocking { getString(Res.string.log_out_from_listenbrainz) },
                                ) { viewModel.logOutListenBrainz() }
                            } else {
                                viewModel.setAlertData(
                                    SettingAlertState(
                                        title = runBlocking { getString(Res.string.listenbrainz_user_token) },
                                        message = runBlocking { getString(Res.string.listenbrainz_token_message) },
                                        textField =
                                            SettingAlertState.TextFieldData(
                                                label = runBlocking { getString(Res.string.user_token) },
                                                value = "",
                                                verifyCodeBlock = {
                                                    it.isNotBlank() to runBlocking { getString(Res.string.listenbrainz_token_empty) }
                                                },
                                            ),
                                        confirm =
                                            runBlocking { getString(Res.string.save) } to { state ->
                                                viewModel.saveListenBrainzToken(state.textField?.value.orEmpty())
                                            },
                                        dismiss = runBlocking { getString(Res.string.cancel) },
                                    ),
                                )
                            }
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.Insights,
                        title = stringResource(Res.string.enable_scrobbling),
                        subtitle = stringResource(Res.string.listenbrainz_scrobbling_info),
                        switch = (listenBrainzScrobbleEnabled to { viewModel.setListenBrainzScrobbleEnabled(it) }),
                        isEnable = listenBrainzLoggedIn,
                    )
                }
                SettingGroup(
                    title = stringResource(Res.string.login_sync_section),
                ) {
                    val syncPeer = librarySyncState.peers.firstOrNull()
                    SettingItem(
                        icon = SimpIcons.QrCodeScanner,
                        title =
                            stringResource(
                                if (getPlatform() == Platform.Android || getPlatform() == Platform.iOS) Res.string.login_sync_android_title else Res.string.login_sync_desktop_title,
                            ),
                        subtitle =
                            when {
                                getPlatform() != Platform.Android && getPlatform() != Platform.iOS -> stringResource(Res.string.login_sync_desktop_description)
                                syncPeer != null -> stringResource(Res.string.library_sync_send_logins_paired, syncPeer.name)
                                else -> stringResource(Res.string.login_sync_android_description)
                            },
                        onClick = { showLoginSyncDialog = true },
                    )
                    SettingItem(
                        icon = SimpIcons.Sync,
                        title = stringResource(Res.string.library_sync_title),
                        subtitle =
                            when {
                                librarySyncState.problem == LibrarySyncProblem.WINDOWS_PUBLIC_NETWORK -> {
                                    stringResource(Res.string.library_sync_windows_public)
                                }

                                syncPeer == null -> {
                                    stringResource(
                                        if (getPlatform() == Platform.Android || getPlatform() == Platform.iOS) {
                                            Res.string.library_sync_not_paired_android
                                        } else {
                                            Res.string.library_sync_not_paired_desktop
                                        },
                                    )
                                }

                                else -> {
                                    val names = librarySyncState.peers.joinToString { it.name }
                                    librarySyncState.lastSyncAt?.let { stringResource(Res.string.library_sync_peer_synced, names, syncedAgo(it)) }
                                        ?: stringResource(Res.string.library_sync_peer_not_synced, names)
                                }
                            },
                        onClick = { showLibrarySyncDialog = true },
                    )
                }
                SettingGroup(title = null) {
                    SettingItem(
                        icon = SimpIcons.CloudOff,
                        title = stringResource(Res.string.offline_only),
                        subtitle = stringResource(Res.string.offline_only_description),
                        switch = (offlineOnly to { viewModel.setOfflineOnly(it) }),
                    )
                    SettingItem(
                        icon = SimpIcons.Dns,
                        title = stringResource(Res.string.secure_dns),
                        subtitle = 
                            when (val provider = DohProvider.fromId(secureDnsProvider)) {
                                null -> stringResource(Res.string.secure_dns_off)
                                DohProvider.CUSTOM -> secureDnsCustomUrl
                                else -> provider.label
                            },
                        onClick = { showSecureDnsDialog = true },
                    )
                }
                SettingGroup(title = stringResource(Res.string.proxy)) {
                    SettingItem(
                        icon = SimpIcons.VpnLock,
                        title = stringResource(Res.string.proxy),
                        subtitle = stringResource(Res.string.proxy_description),
                        switch = (usingProxy to { viewModel.setUsingProxy(it) }),
                    )
                    Crossfade(usingProxy) { it ->
                        if (it) {
                            Column {
                                SettingItem(
                                    icon = SimpIcons.Tune,
                                    title = stringResource(Res.string.proxy_type),
                                    subtitle =
                                        when (proxyType) {
                                            DataStoreManager.ProxyType.PROXY_TYPE_HTTP -> stringResource(Res.string.http)
                                            DataStoreManager.ProxyType.PROXY_TYPE_SOCKS -> stringResource(Res.string.socks)
                                        },
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = runBlocking { getString(Res.string.proxy_type) },
                                                selectOne =
                                                    SettingAlertState.SelectData(
                                                        listSelect =
                                                            listOf(
                                                                (proxyType == DataStoreManager.ProxyType.PROXY_TYPE_HTTP) to
                                                                    runBlocking {
                                                                        getString(
                                                                            Res.string.http,
                                                                        )
                                                                    },
                                                                (proxyType == DataStoreManager.ProxyType.PROXY_TYPE_SOCKS) to
                                                                    runBlocking { getString(Res.string.socks) },
                                                            ),
                                                    ),
                                                confirm =
                                                    runBlocking { getString(Res.string.change) } to { state ->
                                                        viewModel.setProxy(
                                                            if (state.selectOne?.getSelected() == runBlocking { getString(Res.string.socks) }) {
                                                                DataStoreManager.ProxyType.PROXY_TYPE_SOCKS
                                                            } else {
                                                                DataStoreManager.ProxyType.PROXY_TYPE_HTTP
                                                            },
                                                            proxyHost,
                                                            proxyPort,
                                                        )
                                                    },
                                                dismiss = runBlocking { getString(Res.string.cancel) },
                                            ),
                                        )
                                    },
                                )
                                SettingItem(
                                    icon = SimpIcons.Dns,
                                    title = stringResource(Res.string.proxy_host),
                                    subtitle = proxyHost,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = runBlocking { getString(Res.string.proxy_host) },
                                                message = runBlocking { getString(Res.string.proxy_host_message) },
                                                textField =
                                                    SettingAlertState.TextFieldData(
                                                        label = runBlocking { getString(Res.string.proxy_host) },
                                                        value = proxyHost,
                                                        verifyCodeBlock = {
                                                            isValidProxyHost(it) to runBlocking { getString(Res.string.invalid_host) }
                                                        },
                                                    ),
                                                confirm =
                                                    runBlocking { getString(Res.string.change) } to { state ->
                                                        viewModel.setProxy(
                                                            proxyType,
                                                            state.textField?.value ?: "",
                                                            proxyPort,
                                                        )
                                                    },
                                                dismiss = runBlocking { getString(Res.string.cancel) },
                                            ),
                                        )
                                    },
                                )
                                SettingItem(
                                    icon = SimpIcons.Numbers,
                                    title = stringResource(Res.string.proxy_port),
                                    subtitle = proxyPort.toString(),
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = runBlocking { getString(Res.string.proxy_port) },
                                                message = runBlocking { getString(Res.string.proxy_port_message) },
                                                textField =
                                                    SettingAlertState.TextFieldData(
                                                        label = runBlocking { getString(Res.string.proxy_port) },
                                                        value = proxyPort.toString(),
                                                        verifyCodeBlock = {
                                                            (it.toIntOrNull() != null) to runBlocking { getString(Res.string.invalid_port) }
                                                        },
                                                    ),
                                                confirm =
                                                    runBlocking { getString(Res.string.change) } to { state ->
                                                        viewModel.setProxy(
                                                            proxyType,
                                                            proxyHost,
                                                            state.textField?.value?.toIntOrNull() ?: 0,
                                                        )
                                                    },
                                                dismiss = runBlocking { getString(Res.string.cancel) },
                                            ),
                                        )
                                    },
                                )
                                SettingItem(
                                    icon = SimpIcons.Person,
                                    title = stringResource(Res.string.proxy_username),
                                    subtitle = proxyUsername,
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = runBlocking { getString(Res.string.proxy_username) },
                                                message = runBlocking { getString(Res.string.proxy_username_message) },
                                                textField =
                                                    SettingAlertState.TextFieldData(
                                                        label = runBlocking { getString(Res.string.proxy_username) },
                                                        value = proxyUsername,
                                                    ),
                                                confirm =
                                                    runBlocking { getString(Res.string.change) } to { state ->
                                                        viewModel.setProxyCredentials(
                                                            state.textField?.value ?: "",
                                                            proxyPassword,
                                                        )
                                                    },
                                                dismiss = runBlocking { getString(Res.string.cancel) },
                                            ),
                                        )
                                    },
                                )
                                SettingItem(
                                    icon = SimpIcons.Password,
                                    title = stringResource(Res.string.proxy_password),
                                    subtitle =
                                        if (proxyPassword.isEmpty()) {
                                            ""
                                        } else {
                                            "\u2022".repeat(proxyPassword.length)
                                        },
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = runBlocking { getString(Res.string.proxy_password) },
                                                message = runBlocking { getString(Res.string.proxy_password_message) },
                                                textField =
                                                    SettingAlertState.TextFieldData(
                                                        label = runBlocking { getString(Res.string.proxy_password) },
                                                        value = proxyPassword,
                                                    ),
                                                confirm =
                                                    runBlocking { getString(Res.string.change) } to { state ->
                                                        viewModel.setProxyCredentials(
                                                            proxyUsername,
                                                            state.textField?.value ?: "",
                                                        )
                                                    },
                                                dismiss = runBlocking { getString(Res.string.cancel) },
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
            SettingPage.STORAGE_BACKUP -> {
                SettingGroup(title = stringResource(Res.string.settings_downloads)) {
                    SettingItem(
                        icon = SimpIcons.Download,
                        title = stringResource(Res.string.auto_download_liked_songs),
                        subtitle = stringResource(Res.string.auto_download_liked_songs_description),
                        smallSubtitle = true,
                        switch = (autoDownloadLikedSongs to { viewModel.setAutoDownloadLikedSongs(it) }),
                    )
                    // Smart downloads are Android and iOS only.
                    if (getPlatform() == Platform.Android || getPlatform() == Platform.iOS) {
                        SettingItem(
                            icon = SimpIcons.TipsAndUpdates,
                            title = stringResource(Res.string.smart_downloads),
                            subtitle =
                                stringResource(
                                    if (localTrackingEnabled) {
                                        Res.string.smart_downloads_description
                                    } else {
                                        Res.string.smart_downloads_needs_local_tracking
                                    },
                                ),
                            smallSubtitle = true,
                            switch = (smartDownloadsEnabled to { viewModel.setSmartDownloadsEnabled(it) }),
                            // Songs are picked from local tracking, so it gates switching on. Switching off
                            // stays possible without it, or the downloaded songs could not be cleared.
                            isEnable = localTrackingEnabled || smartDownloadsEnabled,
                        )
                        if (smartDownloadsEnabled) {
                            SettingItem(
                                icon = SimpIcons.Numbers,
                                title = stringResource(Res.string.smart_downloads_size),
                                subtitle = stringResource(Res.string.smart_downloads_size_value, smartDownloadsCount),
                                smallSubtitle = true,
                                onClick = {
                                    viewModel.setAlertData(
                                        SettingAlertState(
                                            title = runBlocking { getString(Res.string.smart_downloads_size) },
                                            selectOne =
                                                SettingAlertState.SelectData(
                                                    listSelect =
                                                        listOf(25, 50, 100).map { count ->
                                                            (count == smartDownloadsCount) to count.toString()
                                                        },
                                                ),
                                            confirm =
                                                runBlocking { getString(Res.string.change) } to { state ->
                                                    state.selectOne?.getSelected()?.toIntOrNull()?.let { viewModel.setSmartDownloadsCount(it) }
                                                },
                                            dismiss = runBlocking { getString(Res.string.cancel) },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                    SettingItem(
                        icon = SimpIcons.DownloadForOffline,
                        title = stringResource(Res.string.keep_your_youtube_playlist_offline),
                        subtitle = stringResource(Res.string.keep_your_youtube_playlist_offline_description),
                        switch = (keepYoutubePlaylistOffline to { viewModel.setKeepYouTubePlaylistOffline(it) }),
                    )
                }
                // Deliberately not part of "storage" further down, which is Android-only: tracking and the
                // rows it leaves behind exist on Desktop just the same. The switch that produces the history
                // and the button that erases it belong together.
                SettingGroup(title = stringResource(Res.string.listening_history)) {
                    SettingItem(
                        icon = SimpIcons.Insights,
                        title = stringResource(Res.string.local_tracking_title),
                        subtitle = stringResource(Res.string.local_tracking_description),
                        switch = (localTrackingEnabled to { viewModel.setLocalTrackingEnabled(it) }),
                    )
                    SettingItem(
                        icon = SimpIcons.Delete,
                        title = stringResource(Res.string.clear_listening_history),
                        subtitle = stringResource(Res.string.clear_listening_history_description),
                        onClick = {
                            viewModel.setBasicAlertData(
                                SettingBasicAlertState(
                                    title = runBlocking { getString(Res.string.clear_listening_history) },
                                    message =
                                        runBlocking {
                                            val confirm = getString(Res.string.clear_listening_history_confirm)
                                            if (viewModel.librarySyncPaired) "$confirm\n\n${getString(Res.string.clear_listening_history_unpairs)}" else confirm
                                        },
                                    confirm =
                                        runBlocking { getString(Res.string.clear) } to {
                                            viewModel.clearListeningHistory()
                                        },
                                    dismiss = runBlocking { getString(Res.string.cancel) },
                                ),
                            )
                        },
                    )
                }
                if (getPlatform() == Platform.Android || getPlatform() == Platform.iOS) {
                    SettingGroup(title = stringResource(Res.string.storage)) {
                        SettingItem(
                            icon = SimpIcons.Storage,
                            title = stringResource(Res.string.player_cache),
                            subtitle = "${playerCache.bytesToMB()} MB",
                            onClick = {
                                viewModel.setBasicAlertData(
                                    SettingBasicAlertState(
                                        title = runBlocking { getString(Res.string.clear_player_cache) },
                                        message = null,
                                        confirm =
                                            runBlocking { getString(Res.string.clear) } to {
                                                viewModel.clearPlayerCache()
                                            },
                                        dismiss = runBlocking { getString(Res.string.cancel) },
                                    ),
                                )
                            },
                        )
                        SettingItem(
                            icon = SimpIcons.Download,
                            title = stringResource(Res.string.downloaded_cache),
                            subtitle = "${downloadedCache.bytesToMB()} MB",
                            onClick = {
                                viewModel.setBasicAlertData(
                                    SettingBasicAlertState(
                                        title = runBlocking { getString(Res.string.clear_downloaded_cache) },
                                        message = null,
                                        confirm =
                                            runBlocking { getString(Res.string.clear) } to {
                                                viewModel.clearDownloadedCache()
                                            },
                                        dismiss = runBlocking { getString(Res.string.cancel) },
                                    ),
                                )
                            },
                        )
                        SettingItem(
                            icon = SimpIcons.Photo,
                            title = stringResource(Res.string.thumbnail_cache),
                            subtitle = "${thumbnailCache.bytesToMB()} MB",
                            onClick = {
                                viewModel.setBasicAlertData(
                                    SettingBasicAlertState(
                                        title = runBlocking { getString(Res.string.clear_thumbnail_cache) },
                                        message = null,
                                        confirm =
                                            runBlocking { getString(Res.string.clear) } to {
                                                viewModel.clearThumbnailCache(platformContext)
                                            },
                                        dismiss = runBlocking { getString(Res.string.cancel) },
                                    ),
                                )
                            },
                        )
                        SettingItem(
                            icon = SimpIcons.Movie,
                            title = stringResource(Res.string.spotify_canvas_cache),
                            subtitle = "${canvasCache.bytesToMB()} MB",
                            onClick = {
                                viewModel.setBasicAlertData(
                                    SettingBasicAlertState(
                                        title = runBlocking { getString(Res.string.clear_canvas_cache) },
                                        message = null,
                                        confirm =
                                            runBlocking { getString(Res.string.clear) } to {
                                                viewModel.clearCanvasCache()
                                            },
                                        dismiss = runBlocking { getString(Res.string.cancel) },
                                    ),
                                )
                            },
                        )
                        SettingItem(
                            icon = SimpIcons.DataUsage,
                            title = stringResource(Res.string.limit_player_cache),
                            subtitle = LIMIT_CACHE_SIZE.getItemFromData(limitPlayerCache).toString(),
                            onClick = {
                                viewModel.setAlertData(
                                    SettingAlertState(
                                        title = runBlocking { getString(Res.string.limit_player_cache) },
                                        selectOne =
                                            SettingAlertState.SelectData(
                                                listSelect =
                                                    LIMIT_CACHE_SIZE.items.map { item ->
                                                        (item == LIMIT_CACHE_SIZE.getItemFromData(limitPlayerCache)) to item.toString()
                                                    },
                                            ),
                                        confirm =
                                            runBlocking { getString(Res.string.change) } to { state ->
                                                viewModel.setPlayerCacheLimit(
                                                    LIMIT_CACHE_SIZE.getDataFromItem(state.selectOne?.getSelected()),
                                                )
                                            },
                                        dismiss = runBlocking { getString(Res.string.cancel) },
                                    ),
                                )
                            },
                        )
                        Box(
                            Modifier.padding(
                                horizontal = 16.dp,
                                vertical = 16.dp,
                            ),
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(0.dp),
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .onGloballyPositioned { layoutCoordinates ->
                                            with(localDensity) {
                                                width =
                                                    layoutCoordinates.size.width
                                                        .toDp()
                                                        .value
                                                        .toInt()
                                            }
                                        },
                            ) {
                                item {
                                    Box(
                                        modifier =
                                            Modifier
                                                .width(
                                                    (fraction.otherApp * width).dp,
                                                ).background(
                                                    md_theme_dark_primary,
                                                ).fillMaxHeight(),
                                    )
                                }
                                item {
                                    Box(
                                        modifier =
                                            Modifier
                                                .width(
                                                    (fraction.downloadCache * width).dp,
                                                ).background(
                                                    Color(0xD540FF17),
                                                ).fillMaxHeight(),
                                    )
                                }
                                item {
                                    Box(
                                        modifier =
                                            Modifier
                                                .width(
                                                    (fraction.playerCache * width).dp,
                                                ).background(
                                                    Color(0xD5FFFF00),
                                                ).fillMaxHeight(),
                                    )
                                }
                                item {
                                    Box(
                                        modifier =
                                            Modifier
                                                .width(
                                                    (fraction.canvasCache * width).dp,
                                                ).background(
                                                    Color.Cyan,
                                                ).fillMaxHeight(),
                                    )
                                }
                                item {
                                    Box(
                                        modifier =
                                            Modifier
                                                .width(
                                                    (fraction.thumbCache * width).dp,
                                                ).background(
                                                    Color.Magenta,
                                                ).fillMaxHeight(),
                                    )
                                }
                                item {
                                    Box(
                                        modifier =
                                            Modifier
                                                .width(
                                                    (fraction.appDatabase * width).dp,
                                                ).background(
                                                    Color.White,
                                                ),
                                    )
                                }
                                item {
                                    Box(
                                        modifier =
                                            Modifier
                                                .width(
                                                    (fraction.freeSpace * width).dp,
                                                ).background(
                                                    Color.DarkGray,
                                                ).fillMaxHeight(),
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        md_theme_dark_primary,
                                    ),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(text = stringResource(Res.string.other_app), style = typo().bodySmall)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Color.Green,
                                    ),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(text = stringResource(Res.string.downloaded_cache), style = typo().bodySmall)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Color.Yellow,
                                    ),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(text = stringResource(Res.string.player_cache), style = typo().bodySmall)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Color.Cyan,
                                    ),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(text = stringResource(Res.string.spotify_canvas_cache), style = typo().bodySmall)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Color.Magenta,
                                    ),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(text = stringResource(Res.string.thumbnail_cache), style = typo().bodySmall)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Color.White,
                                    ),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(text = stringResource(Res.string.database), style = typo().bodySmall)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Color.LightGray,
                                    ),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(text = stringResource(Res.string.free_space), style = typo().bodySmall)
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
                SettingGroup(
                    title = stringResource(Res.string.backup),
                    footer = {
                        val beforeUrl = stringResource(Res.string.import_data_intro).substringBefore("https://www.simpmusic.org/tools")
                        val afterUrl = stringResource(Res.string.import_data_intro).substringAfter("https://www.simpmusic.org/tools")
                        Text(
                            buildAnnotatedString {
                                append(beforeUrl)
                                withLink(
                                    LinkAnnotation.Url(
                                        "https://www.simpmusic.org/tools",
                                        TextLinkStyles(style = SpanStyle(color = MaterialTheme.colorScheme.primary)),
                                    ),
                                ) {
                                    append("https://www.simpmusic.org/tools")
                                }
                                append(afterUrl)
                            },
                            style = typo().bodySmall,
                        )
                    },
                ) {
                    SettingItem(
                        icon = SimpIcons.Download,
                        title = stringResource(Res.string.backup_downloaded),
                        subtitle = stringResource(Res.string.backup_downloaded_description),
                        switch = (backupDownloaded to { viewModel.setBackupDownloaded(it) }),
                    )
                    // Auto Backup (Android and iOS)
                    if (getPlatform() == Platform.Android || getPlatform() == Platform.iOS) {
                        SettingItem(
                            icon = SimpIcons.Backup,
                            title = stringResource(Res.string.auto_backup),
                            subtitle = stringResource(Res.string.auto_backup_description),
                            switch = (autoBackupEnabled to { viewModel.setAutoBackupEnabled(it) }),
                        )
                        AnimatedVisibility(visible = autoBackupEnabled) {
                            Column {
                                SettingItem(
                                    icon = SimpIcons.CalendarToday,
                                    title = stringResource(Res.string.backup_frequency),
                                    subtitle =
                                        when (autoBackupFrequency) {
                                            DataStoreManager.AUTO_BACKUP_FREQUENCY_DAILY -> stringResource(Res.string.daily)
                                            DataStoreManager.AUTO_BACKUP_FREQUENCY_WEEKLY -> stringResource(Res.string.weekly)
                                            DataStoreManager.AUTO_BACKUP_FREQUENCY_MONTHLY -> stringResource(Res.string.monthly)
                                            else -> stringResource(Res.string.daily)
                                        },
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = runBlocking { getString(Res.string.backup_frequency) },
                                                selectOne =
                                                    SettingAlertState.SelectData(
                                                        listSelect =
                                                            listOf(
                                                                (autoBackupFrequency == DataStoreManager.AUTO_BACKUP_FREQUENCY_DAILY) to
                                                                    runBlocking { getString(Res.string.daily) },
                                                                (autoBackupFrequency == DataStoreManager.AUTO_BACKUP_FREQUENCY_WEEKLY) to
                                                                    runBlocking { getString(Res.string.weekly) },
                                                                (autoBackupFrequency == DataStoreManager.AUTO_BACKUP_FREQUENCY_MONTHLY) to
                                                                    runBlocking { getString(Res.string.monthly) },
                                                            ),
                                                    ),
                                                confirm =
                                                    runBlocking { getString(Res.string.change) } to { state ->
                                                        val frequency =
                                                            when (state.selectOne?.getSelected()) {
                                                                runBlocking {
                                                                    getString(
                                                                        Res.string.daily,
                                                                    )
                                                                },
                                                                -> DataStoreManager.AUTO_BACKUP_FREQUENCY_DAILY
                                                                runBlocking {
                                                                    getString(
                                                                        Res.string.weekly,
                                                                    )
                                                                },
                                                                -> DataStoreManager.AUTO_BACKUP_FREQUENCY_WEEKLY
                                                                runBlocking {
                                                                    getString(
                                                                        Res.string.monthly,
                                                                    )
                                                                },
                                                                -> DataStoreManager.AUTO_BACKUP_FREQUENCY_MONTHLY
                                                                else -> DataStoreManager.AUTO_BACKUP_FREQUENCY_DAILY
                                                            }
                                                        viewModel.setAutoBackupFrequency(frequency)
                                                    },
                                                dismiss = runBlocking { getString(Res.string.cancel) },
                                            ),
                                        )
                                    },
                                )
                                SettingItem(
                                    icon = SimpIcons.History,
                                    title = stringResource(Res.string.keep_backups),
                                    subtitle = stringResource(Res.string.keep_backups_format, "$autoBackupMaxFiles"),
                                    onClick = {
                                        viewModel.setAlertData(
                                            SettingAlertState(
                                                title = runBlocking { getString(Res.string.keep_backups) },
                                                selectOne =
                                                    SettingAlertState.SelectData(
                                                        listSelect =
                                                            listOf(
                                                                (autoBackupMaxFiles == 3) to "3",
                                                                (autoBackupMaxFiles == 5) to "5",
                                                                (autoBackupMaxFiles == 10) to "10",
                                                                (autoBackupMaxFiles == 15) to "15",
                                                            ),
                                                    ),
                                                confirm =
                                                    runBlocking { getString(Res.string.change) } to { state ->
                                                        val maxFiles = state.selectOne?.getSelected()?.toIntOrNull() ?: 5
                                                        viewModel.setAutoBackupMaxFiles(maxFiles)
                                                    },
                                                dismiss = runBlocking { getString(Res.string.cancel) },
                                            ),
                                        )
                                    },
                                )
                                SettingItem(
                                    icon = SimpIcons.Update,
                                    title = stringResource(Res.string.last_backup),
                                    subtitle =
                                        if (autoBackupLastTime == 0L) {
                                            stringResource(Res.string.never)
                                        } else {
                                            formatLocalTimestamp(autoBackupLastTime)
                                        },
                                )
                            }
                        }
                    }
                    SettingItem(
                        icon = SimpIcons.Backup,
                        title = stringResource(Res.string.backup),
                        subtitle = stringResource(Res.string.save_all_your_playlist_data),
                        onClick = {
                            coroutineScope.launch {
                                backupLauncher.launch()
                            }
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.Restore,
                        title = stringResource(Res.string.restore_your_data),
                        subtitle = stringResource(Res.string.restore_your_saved_data),
                        onClick = {
                            coroutineScope.launch {
                                restoreLauncher.launch()
                            }
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.FileOpen,
                        title = stringResource(Res.string.import_data),
                        subtitle = stringResource(Res.string.import_playlists_from_other_apps),
                        onClick = {
                            coroutineScope.launch {
                                importLauncher.launch()
                            }
                        },
                    )
                }
            }
            SettingPage.ABOUT -> {
                SettingGroup(title = stringResource(Res.string.about)) {
                    SettingItem(
                        icon = SimpIcons.Info,
                        title = stringResource(Res.string.version),
                        subtitle = stringResource(Res.string.version_format, VersionManager.getVersionName()),
                        onClick = {
                            versionTaps++
                            if (versionTaps == 7) {
                                versionTaps = 0
                                settingsScope.launch {
                                    dataStoreManager.putString(
                                        PERSONAL_TOOLS_KEY,
                                        if (personalToolsShown) DataStoreManager.FALSE else DataStoreManager.TRUE,
                                    )
                                }
                                viewModel.makeToast(
                                    runBlocking {
                                        getString(if (personalToolsShown) Res.string.personal_tools_hidden else Res.string.personal_tools_shown)
                                    },
                                )
                            }
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.Person,
                        title = stringResource(Res.string.author),
                        subtitle = "baotrq",
                        onClick = {
                            uriHandler.openUri("https://github.com/baotrq/simpmusic-bao-showcase")
                        },
                    )
                    SettingItem(
                        icon = SimpIcons.Code,
                        title = stringResource(Res.string.based_on_simpmusic),
                        subtitle = stringResource(Res.string.based_on_simpmusic_description),
                        onClick = {
                            uriHandler.openUri("https://github.com/maxrave-dev/SimpMusic")
                        },
                    )
                    // Fork: one button. This app's own releases where they exist, upstream's elsewhere.
                    val checkForNewBuild = ForkBuildCheck.check
                    SettingItem(
                        icon = SimpIcons.Update,
                        title = stringResource(Res.string.check_for_update),
                        subtitle =
                            if (checkForNewBuild != null) {
                                stringResource(Res.string.check_for_update_description)
                            } else {
                                checkForUpdateSubtitle
                            },
                        onClick = { checkForNewBuild?.invoke() ?: sharedViewModel.checkForUpdate() },
                    )
                    // Only builds that can report have the switch: FOSS installs no sink.
                    if (Telemetry.isAvailable) {
                        SettingItem(
                            icon = SimpIcons.AutoGraph,
                            title = stringResource(Res.string.usage_statistics),
                            subtitle = stringResource(Res.string.usage_statistics_description),
                            switch = (usageStatistics to { viewModel.setUsageStatistics(it) }),
                        )
                    }
                    SettingItem(
                        icon = SimpIcons.Code,
                        title = stringResource(Res.string.third_party_libraries),
                        subtitle = stringResource(Res.string.description_and_licenses),
                        onClick = {
                            showThirdPartyLibraries = true
                        },
                    )
                }
                // Fork: the README's disclaimer, bundled as a copy, so the two are updated together.
                val disclaimer by produceState<String?>(null) {
                    value = Res.readBytes("files/nhac_nheo_disclaimer.md").decodeToString()
                }
                disclaimer?.let {
                    SettingGroup(title = stringResource(Res.string.legal_disclaimer)) {
                        // Only while its group matches (or nothing is typed): the text is not a row.
                        if (settingShown(stringResource(Res.string.legal_disclaimer))) Markdown(
                            it,
                            typography =
                                markdownTypography(
                                    h2 = typo().titleMedium,
                                    text = typo().bodyMedium,
                                    paragraph = typo().bodyMedium,
                                    bullet = typo().bodyMedium,
                                    textLink = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline)),
                                ),
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                        )
                    }
                }
            }
            SettingPage.DEVELOPER -> {
                SettingGroup(title = stringResource(Res.string.developer_option)) {
                    SettingItem(
                        icon = SimpIcons.ReceiptLong,
                        title = stringResource(Res.string.app_log),
                        subtitle = stringResource(Res.string.app_log_description),
                        onClick = {
                            navController.navigate(AppLogDestination)
                        },
                    )
                }
                // Fork: the owner's own sync server, among the hidden tools (seven taps on Version).
                if (personalToolsShown) {
                    SettingGroup(
                        title = stringResource(Res.string.playback_sync),
                        footer = { Text(stringResource(Res.string.playback_sync_footer), style = typo().bodySmall) },
                    ) {
                        PlaybackSyncSettingItems()
                        LyricsFixesAdminKeyItem()
                    }
                }
                if (getPlatform() == Platform.Android && personalToolsShown) {
                    SettingGroup(title = stringResource(Res.string.car_mode)) {
                        SettingItem(
                            icon = SimpIcons.DirectionsCar,
                            title = stringResource(Res.string.car_mode_title),
                            subtitle = stringResource(Res.string.car_mode_description),
                            switch = (carMode to { viewModel.setCarMode(it) }),
                        )
                        AnimatedVisibility(
                            visible = carMode,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column {
                                SettingItem(
                                    icon = SimpIcons.DownloadForOffline,
                                    title = stringResource(Res.string.car_mode_offline),
                                    subtitle = carModeOfflineSummary(carModeOffline),
                                    onClick = {
                                        navController.navigate(
                                            LibraryDynamicPlaylistDestination(
                                                type = LibraryDynamicPlaylistType.Downloaded.toStringParams(),
                                            ),
                                        )
                                    },
                                )
                                SettingItem(
                                    icon = SimpIcons.Refresh,
                                    title = stringResource(Res.string.car_mode_check_now),
                                    subtitle = stringResource(Res.string.car_mode_check_now_description),
                                    onClick = { CarModeDownloads.downloadNow() },
                                )
                                LedStripSettingItems()
                            }
                        }
                    }
                }
            }
            SettingPage.PLAYER_STYLE -> {
                StylePreviewPage(playerStyleOptions(), nowPlayingStyle) { sharedViewModel.setNowPlayingStyle(it) }
            }
            SettingPage.LYRICS_STYLE -> {
                StylePreviewPage(lyricsStyleOptions(), lyricsStyle) { sharedViewModel.setLyricsStyle(it) }
            }
        }
    }
    val searchField: @Composable () -> Unit = {
        SearchTextField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = stringResource(Res.string.search_settings),
            shape = RoundedCornerShape(14.dp),
            containerColor = settingGroupBackground(),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
    val openFromSearch: (SettingPage) -> Unit = {
        searchQuery = ""
        openPage = it.name
    }
    // Every page's rows, each filtering itself against the query; a page left with none collapses,
    // and the "no results" line is placed only when the whole list measured 0 tall.
    val searchResults: @Composable () -> Unit = {
        val noResults = stringResource(Res.string.no_results_found)
        CompositionLocalProvider(LocalSettingSearch provides searchText) {
            Layout(
                contents =
                    listOf(
                        {
                            Column(Modifier.fillMaxWidth()) {
                                SettingPage.entries
                                    .filter { it != SettingPage.PLAYER_STYLE && it != SettingPage.LYRICS_STYLE }
                                    .forEach { result ->
                                        key(result) {
                                            SettingSearchPage(result.title(), onOpen = { openFromSearch(result) }) {
                                                Column { pageContent(result) }
                                            }
                                        }
                                    }
                            }
                        },
                        { Text(noResults, style = typo().bodyMedium, modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 16.dp)) },
                    ),
                modifier = Modifier.fillMaxWidth(),
            ) { (results, empty), constraints ->
                val loose = constraints.copy(minWidth = 0, minHeight = 0)
                val list = results.map { it.measure(loose) }
                val listHeight = list.sumOf { it.height }
                val none = if (listHeight == 0) empty.map { it.measure(constraints.copy(minHeight = 0)) } else emptyList()
                layout(constraints.maxWidth, listHeight + none.sumOf { it.height }) {
                    list.forEach { it.placeRelative(0, 0) }
                    none.forEach { it.placeRelative(0, 0) }
                }
            }
        }
    }
    val nameCardPull = rememberNameCardPull()
    if (twoPane) {
        Row(Modifier.fillMaxSize().padding(innerPadding)) {
            Column(
                Modifier
                    .width(320.dp)
                    .fillMaxHeight()
                    .nestedScroll(nameCardPull)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = listSidePadding),
            ) {
                SettingTopBar(
                    title = stringResource(Res.string.settings),
                    onBack = { navController.navigateUp() },
                    windowInsets = WindowInsets(0),
                    largeTitle = true,
                )
                searchField()
                SettingHome(
                    selected = page?.parent ?: page,
                    showDonate = !personalToolsShown,
                    onOpen = openFromSearch,
                    onOpenNotifications = { navController.navigate(NotificationDestination) },
                )
            }
            AnimatedContent(
                targetState = page,
                transitionSpec = { settingPageTransition() },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            ) { shown ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollOf(shown))
                        .padding(horizontal = listSidePadding),
                ) {
                    if (searching) {
                        searchResults()
                    } else if (shown != null) {
                        SettingTopBar(
                            title = shown.title(),
                            onBack = goBack,
                            showBack = shown.parent != null,
                            windowInsets = WindowInsets(0),
                            largeTitle = true,
                        )
                        pageContent(shown)
                    }
                    EndOfPage()
                }
            }
        }
    } else {
        // Pages slide the way the app's screens do (AppNavigationGraph): in from the right going
        // deeper, back out to the right on Back.
        AnimatedContent(
            targetState = page,
            transitionSpec = { settingPageTransition() },
            modifier = Modifier.hazeSource(hazeState),
        ) { shown ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = listSidePadding)
                    .then(if (shown == null) Modifier.nestedScroll(nameCardPull) else Modifier)
                    .verticalScroll(scrollOf(shown))
                    .padding(innerPadding),
            ) {
                // The toolbar's in-list copy, stretched across the list's side margin so it sits exactly
                // where the pinned copy appears; the list's top padding already clears the status bar.
                SettingTopBar(
                    title = shown?.title() ?: stringResource(Res.string.settings),
                    onBack = goBack,
                    windowInsets = WindowInsets(0),
                    largeTitle = true,
                    modifier =
                        Modifier
                            .onSizeChanged { topBarHeightPx = it.height }
                            .layout { measurable, constraints ->
                                val bleed = listSidePadding.roundToPx()
                                val width = constraints.maxWidth + 2 * bleed
                                val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                                layout(constraints.maxWidth, placeable.height) { placeable.place(-bleed, 0) }
                            },
                )
                if (shown == null) {
                    searchField()
                    if (searching) {
                        searchResults()
                    } else {
                        SettingHome(
                            selected = null,
                            showDonate = !personalToolsShown,
                            onOpen = { openPage = it.name },
                            onOpenNotifications = { navController.navigate(NotificationDestination) },
                        )
                    }
                } else {
                    pageContent(shown)
                }
                EndOfPage()
            }
        }
    }
    if (showBlockedContent) {
        BlockedContentSheet(onDismiss = { showBlockedContent = false }, viewModel = blockedContentViewModel)
    }
    if (showLyricsSources) {
        LyricsSourcesSheet(onDismiss = { showLyricsSources = false }, viewModel = lyricsSourcesViewModel)
    }
    if (showSecureDnsDialog) {
        SecureDnsDialog(
            currentProviderId = secureDnsProvider,
            currentCustomUrl = secureDnsCustomUrl,
            probe = viewModel::probeSecureDns,
            onSet = { provider, url ->
                viewModel.setSecureDns(provider, url)
                showSecureDnsDialog = false
            },
            onDismiss = { showSecureDnsDialog = false },
        )
    }
    importState?.let { progress ->
        ImportProgressDialog(
            progress = progress,
            onDismiss = importViewModel::dismiss,
        )
    }
    val showLoadingDialog by viewModel.showLoadingDialog.collectAsStateWithLifecycle()
    if (showLoadingDialog.first) {
        LoadingDialog(
            true,
            showLoadingDialog.second,
        )
    }
    val basisAlertData by viewModel.basicAlertData.collectAsStateWithLifecycle()
    if (basisAlertData != null) {
        val alertBasicState = basisAlertData ?: return
        SettingAlertDialog(
            onDismissRequest = { viewModel.setBasicAlertData(null) },
            title = {
                Text(
                    text = alertBasicState.title,
                    style = typo().titleSmall,
                )
            },
            text = {
                if (alertBasicState.message != null) {
                    Text(text = alertBasicState.message)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        alertBasicState.confirm.second.invoke()
                        viewModel.setBasicAlertData(null)
                    },
                ) {
                    Text(text = alertBasicState.confirm.first)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.setBasicAlertData(null)
                    },
                ) {
                    Text(text = alertBasicState.dismiss)
                }
            },
        )
    }
    if (showLoginSyncDialog) {
        LoginSyncDialog(onDismiss = { showLoginSyncDialog = false })
    }
    if (showLibrarySyncDialog) {
        LibrarySyncDialog(onDismiss = { showLibrarySyncDialog = false })
    }
    if (showYouTubeAccountDialog) {
        SettingBasicDialog(
            onDismissRequest = { },
            modifier = Modifier.wrapContentSize(),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = AlertDialogDefaults.TonalElevation,
                shadowElevation = 1.dp,
            ) {
                val googleAccounts by viewModel.googleAccounts.collectAsStateWithLifecycle(
                    minActiveState = Lifecycle.State.RESUMED,
                )
                LaunchedEffect(googleAccounts) {
                    Logger.w(
                        "SettingScreen",
                        "LaunchedEffect: ${
                            googleAccounts.data?.map {
                                it.name to it.isUsed
                            }
                        }",
                    )
                }
                LazyColumn(modifier = Modifier.padding(8.dp)) {
                    item {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                        ) {
                            IconButton(
                                onClick = { showYouTubeAccountDialog = false },
                                colors =
                                    IconButtonDefaults.iconButtonColors().copy(
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                modifier =
                                    Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxHeight(),
                            ) {
                                Icon(SimpIcons.Close, null, tint = MaterialTheme.colorScheme.onSurface)
                            }
                            Text(
                                stringResource(Res.string.youtube_account),
                                style = typo().titleMedium,
                                modifier =
                                    Modifier
                                        .align(Alignment.Center)
                                        .wrapContentHeight(align = Alignment.CenterVertically)
                                        .wrapContentWidth(),
                            )
                        }
                    }
                    if (googleAccounts is LocalResource.Success) {
                        val data = googleAccounts.data
                        if (data.isNullOrEmpty()) {
                            item {
                                Text(
                                    stringResource(Res.string.no_account),
                                    style = typo().bodyMedium,
                                    textAlign = TextAlign.Center,
                                    modifier =
                                        Modifier
                                            .padding(12.dp)
                                            .fillMaxWidth(),
                                )
                            }
                        } else {
                            items(data) {
                                Row(
                                    modifier =
                                        Modifier
                                            .padding(vertical = 8.dp)
                                            .clickable {
                                                viewModel.setUsedAccount(it)
                                            },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Spacer(Modifier.width(24.dp))
                                    AsyncImage(
                                        model =
                                            ImageRequest
                                                .Builder(LocalPlatformContext.current)
                                                .data(it.thumbnailUrl)
                                                .crossfade(550)
                                                .build(),
                                        placeholder = rememberVectorPainter(SimpIcons.PeopleAlt),
                                        error = rememberVectorPainter(SimpIcons.PeopleAlt),
                                        contentDescription = it.name,
                                        modifier =
                                            Modifier
                                                .size(48.dp)
                                                .clip(CircleShape),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(it.name, style = typo().labelMedium, color = MaterialTheme.colorScheme.onBackground)
                                        Text(it.email, style = typo().bodySmall)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    AnimatedVisibility(it.isUsed) {
                                        Text(
                                            stringResource(Res.string.signed_in),
                                            style = typo().bodySmall,
                                            maxLines = 2,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.widthIn(0.dp, 64.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(24.dp))
                                }
                            }
                        }
                    } else {
                        item {
                            CenterLoadingBox(
                                Modifier
                                    .fillMaxWidth()
                                    .height(80.dp),
                            )
                        }
                    }
                    item {
                        Column {
                            ActionButton(
                                icon = SimpIcons.PeopleAlt,
                                text = Res.string.guest,
                            ) {
                                viewModel.setUsedAccount(null)
                                showYouTubeAccountDialog = false
                            }
                            ActionButton(
                                icon = SimpIcons.Close,
                                text = Res.string.log_out,
                            ) {
                                viewModel.setBasicAlertData(
                                    SettingBasicAlertState(
                                        title = runBlocking { getString(Res.string.warning) },
                                        message = runBlocking { getString(Res.string.log_out_warning) },
                                        confirm =
                                            runBlocking { getString(Res.string.log_out) } to {
                                                viewModel.logOutAllYouTube()
                                                showYouTubeAccountDialog = false
                                            },
                                        dismiss = runBlocking { getString(Res.string.cancel) },
                                    ),
                                )
                            }
                            ActionButton(
                                icon = SimpIcons.PlaylistAdd,
                                text = Res.string.add_an_account,
                            ) {
                                showYouTubeAccountDialog = false
                                navController.navigate(LoginDestination)
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAiModelPicker) {
        val aiModels by viewModel.aiModels.collectAsStateWithLifecycle()
        AiModelPickerDialog(
            state = aiModels,
            providerName = stringResource(Res.string.gemini),
            currentModelId = customModelId,
            onSet = {
                viewModel.setCustomModelId(it)
                showAiModelPicker = false
            },
            onDismiss = { showAiModelPicker = false },
        )
    }
    val alertData by viewModel.alertData.collectAsStateWithLifecycle()
    // Fork: pick-one and pick-several lists open as the Settings choice popup: a tap applies at once,
    // the popup stays, tapping outside closes it. Everything else stays the plain dialog below.
    // `message` is checked first because that dialog shows only the text when both are set.
    // Options with pictures (App icon) need the plain dialog, which draws them.
    val choiceState = alertData?.takeIf { it.message == null && it.selectOne != null && it.selectOne.icons == null }
    if (choiceState != null) {
        key(choiceState) {
            SettingChoiceDialog(
                title = choiceState.title,
                options = choiceState.selectOne!!.listSelect.map { it.second },
                selected = choiceState.selectOne.listSelect.firstOrNull { it.first }?.second,
                onSelect = { option ->
                    val chosen =
                        choiceState.copy(
                            selectOne =
                                choiceState.selectOne.copy(
                                    listSelect = choiceState.selectOne.listSelect.map { (it.second == option) to it.second },
                                ),
                        )
                    if (choiceState.closeOnSelect) viewModel.setAlertData(null)
                    choiceState.confirm.second.invoke(chosen)
                },
                onDismiss = { if (viewModel.alertData.value === choiceState) viewModel.setAlertData(null) },
                label = choiceState.optionLabel ?: { it },
                secondary = choiceState.optionSecondary ?: { null },
                emoji = choiceState.optionEmoji ?: { null },
            )
        }
    }
    val multiChoiceState = alertData?.takeIf { it.message == null && it.selectOne == null && it.multipleSelect != null }
    if (multiChoiceState != null) {
        key(multiChoiceState) {
            SettingMultiChoiceDialog(
                title = multiChoiceState.title,
                options = multiChoiceState.multipleSelect!!.listSelect.map { it.second },
                initiallySelected = multiChoiceState.multipleSelect.getListSelected(),
                onChange = { picked ->
                    multiChoiceState.confirm.second.invoke(
                        multiChoiceState.copy(
                            multipleSelect =
                                multiChoiceState.multipleSelect.copy(
                                    listSelect = multiChoiceState.multipleSelect.listSelect.map { (it.second in picked) to it.second },
                                ),
                        ),
                    )
                },
                onDismiss = { viewModel.setAlertData(null) },
            )
        }
    }
    if (showLyricsOffsetDialog) {
        LyricsOffsetDialog(
            title = stringResource(Res.string.lyrics_offset),
            message = stringResource(Res.string.lyrics_offset_message),
            valueMs = lyricsOffsetMs,
            onChange = { viewModel.setLyricsOffsetMs(it) },
            onDismiss = { showLyricsOffsetDialog = false },
        )
    }
    if (alertData != null && choiceState == null && multiChoiceState == null) {
        val alertState = alertData ?: return
        // AlertDialog
        SettingAlertDialog(
            onDismissRequest = { viewModel.setAlertData(null) },
            title = {
                Text(
                    text = alertState.title,
                    style = typo().titleSmall,
                )
            },
            text = {
                if (alertState.message != null) {
                    Column {
                        Text(text = alertState.message)
                        if (alertState.textField != null) {
                            val verify =
                                alertState.textField.verifyCodeBlock?.invoke(
                                    alertState.textField.value,
                                ) ?: (true to null)
                            TextField(
                                value = alertState.textField.value,
                                onValueChange = {
                                    viewModel.setAlertData(
                                        alertState.copy(
                                            textField =
                                                alertState.textField.copy(
                                                    value = it,
                                                ),
                                        ),
                                    )
                                },
                                isError = !verify.first,
                                label = { Text(text = alertState.textField.label) },
                                supportingText = {
                                    if (!verify.first) {
                                        Text(
                                            modifier = Modifier.fillMaxWidth(),
                                            text = verify.second ?: "",
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                },
                                trailingIcon = {
                                    if (!verify.first) {
                                        SimpIcons.Error
                                    }
                                },
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            vertical = 6.dp,
                                        ),
                            )
                        }
                    }
                } else if (alertState.selectOne != null) {
                    LazyColumn(
                        Modifier
                            .padding(vertical = 6.dp)
                            .heightIn(0.dp, 500.dp),
                    ) {
                        itemsIndexed(alertState.selectOne.listSelect) { index, item ->
                            val onSelect = {
                                viewModel.setAlertData(
                                    alertState.copy(
                                        selectOne =
                                            alertState.selectOne.copy(
                                                listSelect =
                                                    alertState.selectOne.listSelect.toMutableList().map {
                                                        if (it == item) {
                                                            true to it.second
                                                        } else {
                                                            false to it.second
                                                        }
                                                    },
                                            ),
                                    ),
                                )
                            }
                            Row(
                                Modifier
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        onSelect.invoke()
                                    }.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = item.first,
                                    onClick = {
                                        onSelect.invoke()
                                    },
                                )
                                Spacer(Modifier.width(8.dp))
                                alertState.selectOne.icons?.getOrNull(index)?.let { icon ->
                                    Image(
                                        painter = painterResource(icon),
                                        contentDescription = null,
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                }
                                Text(
                                    text = item.second,
                                    style = typo().bodyMedium,
                                    maxLines = 1,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .wrapContentHeight(align = Alignment.CenterVertically)
                                            .titleMarquee(
                                                iterations = Int.MAX_VALUE,
                                                animationMode = MarqueeAnimationMode.Immediately,
                                            ).focusable(),
                                )
                            }
                        }
                    }
                } else if (alertState.multipleSelect != null) {
                    LazyColumn(
                        Modifier.padding(vertical = 6.dp),
                    ) {
                        items(alertState.multipleSelect.listSelect) { item ->
                            val onCheck = {
                                viewModel.setAlertData(
                                    alertState.copy(
                                        multipleSelect =
                                            alertState.multipleSelect.copy(
                                                listSelect =
                                                    alertState.multipleSelect.listSelect.toMutableList().map {
                                                        if (it == item) {
                                                            !it.first to it.second
                                                        } else {
                                                            it
                                                        }
                                                    },
                                            ),
                                    ),
                                )
                            }
                            Row(
                                Modifier
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        onCheck.invoke()
                                    }.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = item.first,
                                    onCheckedChange = {
                                        onCheck.invoke()
                                    },
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(text = item.second, style = typo().bodyMedium, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        alertState.confirm.second.invoke(alertState)
                        viewModel.setAlertData(null)
                    },
                    enabled =
                        if (alertState.textField?.verifyCodeBlock != null) {
                            alertState.textField.verifyCodeBlock
                                .invoke(
                                    alertState.textField.value,
                                ).first
                        } else {
                            true
                        },
                ) {
                    Text(text = alertState.confirm.first)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.setAlertData(null)
                    },
                ) {
                    Text(text = alertState.dismiss)
                }
            },
        )
    }

    if (showThirdPartyLibraries) {
        val libraries by produceLibraries {
            Res.readBytes("files/aboutlibraries.json").decodeToString()
        }
        val lazyListState = rememberLazyListState()
        val canScrollBackward by remember {
            derivedStateOf {
                lazyListState.canScrollBackward
            }
        }
        val sheetState =
            rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
                confirmValueChange = {
                    !canScrollBackward
                },
            )
        val coroutineScope = rememberCoroutineScope()
        ModalBottomSheet(
            modifier =
                Modifier
                    .fillMaxHeight(),
            onDismissRequest = {
                showThirdPartyLibraries = false
            },
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = {},
            scrimColor = Color.Black.copy(alpha = .5f),
            sheetState = sheetState,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
            shape = RectangleShape,
        ) {
            // Capture theme colors here: the ChipColors getters below run outside composition.
            val surfaceContainerHighestColor = MaterialTheme.colorScheme.surfaceContainerHighest
            val onSurfaceColor = MaterialTheme.colorScheme.onSurface
            LibrariesContainer(
                libraries?.copy(
                    libraries =
                        libraries
                            ?.libraries
                            ?.distinctBy {
                                it.name
                            }?.toImmutableList() ?: emptyList<Library>().toImmutableList(),
                ),
                Modifier.fillMaxSize(),
                lazyListState = lazyListState,
                contentPadding = innerPadding,
                colors =
                    LibraryDefaults.libraryColors(
                        licenseChipColors =
                            object : ChipColors {
                                override val containerColor: Color
                                    get() = surfaceContainerHighestColor
                                override val contentColor: Color
                                    get() = onSurfaceColor
                            },
                    ),
                header = {
                    item {
                        TopAppBar(
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            title = {
                                Text(
                                    text =
                                        stringResource(
                                            Res.string.third_party_libraries,
                                        ),
                                    style = typo().titleMedium,
                                )
                            },
                            navigationIcon = {
                                Box(Modifier.padding(horizontal = 5.dp)) {
                                    RippleIconButton(
                                        SimpIcons.ArrowBackIosNew,
                                        Modifier
                                            .size(32.dp),
                                        true,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                    ) {
                                        coroutineScope.launch {
                                            sheetState.hide()
                                            showThirdPartyLibraries = false
                                        }
                                    }
                                }
                            },
                        )
                    }
                },
            )
        }
    }

    // The pinned copy of the toolbar, frosted: the frost waits for the in-list toolbar to scroll away,
    // because an always-on frost dimmed the glow behind the bar into a black band, which is exactly
    // where the glow carries its colour.
    // Captured outside the haze scope — HazeEffectScope is not composable (same move as
    // AlbumScreen's mutedPaletteBg capture).
    val settingBarTint = MaterialTheme.colorScheme.background
    AnimatedVisibility(
        visible = showPinnedBar,
        enter = fadeIn() + slideInVertically(),
        exit = fadeOut() + slideOutVertically(),
    ) {
        SettingTopBar(
            title = page?.title() ?: stringResource(Res.string.settings),
            onBack = goBack,
            // The house recipe from AlbumScreen's bars, thinned: ultraThin's built-in tint stacked
            // on this page's dark ground read as a solid lid. 0.3 keeps the blur doing the work and
            // the tint only settling legibility.
            modifier = Modifier.hazeBlur(HazeInput.Sources(hazeState), barBlurStyle(settingBarTint, 0.3f)),
        )
    }
}

/**
 * The page's toolbar. Drawn twice, the way Playlist and Artist draw theirs: once inside the list,
 * where it scrolls away with the content, and once pinned above it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showBack: Boolean = true,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    largeTitle: Boolean = false,
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = if (largeTitle) typo().titleLarge else typo().titleMedium,
            )
        },
        navigationIcon = {
            if (showBack) {
                Box(Modifier.padding(horizontal = 5.dp)) {
                    RippleIconButton(
                        SimpIcons.ArrowBackIosNew,
                        Modifier.size(32.dp),
                        true,
                        tint = MaterialTheme.colorScheme.onSurface,
                    ) {
                        onBack()
                    }
                }
            }
        },
        windowInsets = windowInsets,
        modifier = modifier,
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
            ),
    )
}

/**
 * Progress and outcome of a playlist import.
 *
 * Only dismissible once the import has finished, or cancelled while still matching — cancelling mid-write would leave the database
 * half-populated with no way to tell the user which half.
 */
@Composable
internal fun ImportProgressDialog(
    progress: ImportProgress,
    onDismiss: () -> Unit,
) {
    val finished = progress is ImportProgress.Success || progress is ImportProgress.Error
    SettingAlertDialog(
        onDismissRequest = { if (finished) onDismiss() },
        properties =
            DialogProperties(
                dismissOnBackPress = finished,
                dismissOnClickOutside = finished,
            ),
        title = {
            Text(
                text =
                    stringResource(
                        if (progress is ImportProgress.Error) Res.string.import_failed else Res.string.import_data,
                    ),
                style = typo().titleSmall,
            )
        },
        text = {
            Column {
                when (progress) {
                    is ImportProgress.Preparing -> {
                        Text(
                            text = stringResource(Res.string.import_reading_file),
                            style = typo().bodyMedium,
                        )
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    is ImportProgress.Matching -> {
                        Text(
                            text = stringResource(Res.string.import_progress_matching, progress.processed, progress.total),
                            style = typo().bodyMedium,
                        )
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = {
                                if (progress.total > 0) progress.processed.toFloat() / progress.total else 0f
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is ImportProgress.Importing -> {
                        Text(
                            text = stringResource(Res.string.import_progress_songs, progress.processed, progress.total),
                            style = typo().bodyMedium,
                        )
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = {
                                if (progress.total > 0) progress.processed.toFloat() / progress.total else 0f
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is ImportProgress.Success -> {
                        Text(
                            text =
                                stringResource(
                                    Res.string.import_result,
                                    progress.result.playlistsCreated,
                                    progress.result.songsImported,
                                ),
                            style = typo().bodyMedium,
                        )
                        if (progress.result.notFound > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(Res.string.import_result_not_found, progress.result.notFound),
                                style = typo().bodySmall,
                            )
                        }
                        if (progress.result.skippedEntries > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = stringResource(Res.string.import_result_skipped, progress.result.skippedEntries),
                                style = typo().bodySmall,
                            )
                        }
                    }

                    is ImportProgress.Error -> {
                        Text(
                            text = progress.message,
                            style = typo().bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (finished) {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(Res.string.ok))
                }
            } else if (progress is ImportProgress.Matching) {
                // Searching a long playlist can take minutes and writes nothing until it ends, so it
                // is safe to stop; the write that follows is not offered a Cancel.
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(Res.string.cancel))
                }
            }
        },
    )
}

internal const val PERSONAL_TOOLS_KEY = "personal_tools_shown"

/**
 * Picks the Gemini model from the provider's own `GET /models` list, searchable. "Other..." types an
 * ID by hand, and so does a failed or empty list.
 */
@Composable
private fun AiModelPickerDialog(
    state: AiModelsState,
    providerName: String,
    currentModelId: String,
    onSet: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var typing by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf(currentModelId) }
    var typed by rememberSaveable { mutableStateOf(currentModelId) }
    val models = (state as? AiModelsState.Loaded)?.models
    val manual = typing || state is AiModelsState.Unavailable
    val value = if (manual) typed else selected
    SettingAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(Res.string.custom_ai_model_id),
                style = typo().titleSmall,
            )
        },
        text = {
            when {
                state is AiModelsState.Loading -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
                }

                manual -> {
                    Column {
                        if (state is AiModelsState.Unavailable) {
                            Text(
                                text = stringResource(Res.string.ai_model_list_unavailable, providerName),
                                color = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.height(4.dp))
                        }
                        Text(text = stringResource(Res.string.custom_model_id_messages))
                        TextField(
                            value = typed,
                            onValueChange = { typed = it.trim() },
                            label = { Text(text = stringResource(Res.string.ai_model_id)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        )
                    }
                }

                models != null -> {
                    val shown = remember(models, query) { models.filter { it.contains(query.trim(), ignoreCase = true) } }
                    Column {
                        TextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text(text = stringResource(Res.string.search_ai_models)) },
                            leadingIcon = { Icon(SimpIcons.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        LazyColumn(
                            Modifier
                                .padding(vertical = 6.dp)
                                .heightIn(0.dp, 400.dp),
                        ) {
                            items(shown, key = { it }) { model ->
                                AiModelRow(text = model, selected = model == selected) { selected = model }
                            }
                            item(key = "other") {
                                AiModelRow(text = stringResource(Res.string.other_ai_model), selected = false) {
                                    typed = selected
                                    typing = true
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSet(value) },
                enabled = state !is AiModelsState.Loading && value.isNotEmpty() && ' ' !in value,
            ) {
                Text(text = stringResource(Res.string.set))
            }
        },
        dismissButton = {
            TextButton(onClick = { if (typing) typing = false else onDismiss() }) {
                Text(text = stringResource(if (typing) Res.string.back_to_list else Res.string.cancel))
            }
        },
    )
}

@Composable
private fun AiModelRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = typo().bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Picks the Secure DNS provider. Opening it asks every preset one real DNS question (DohProbe) and
 * shows the round trip beside each; a typed custom URL is asked as soon as typing stops, and only one
 * that answered can be saved.
 */
@Composable
private fun SecureDnsDialog(
    currentProviderId: String,
    currentCustomUrl: String,
    probe: suspend (String) -> DohProbeResult,
    onSet: (providerId: String, customUrl: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(DohProvider.fromId(currentProviderId)?.id.orEmpty()) }
    var customUrl by rememberSaveable { mutableStateOf(currentCustomUrl) }
    var round by remember { mutableIntStateOf(0) }
    val presets = remember { DohProvider.entries.filter { it != DohProvider.CUSTOM } }
    // No entry yet = still testing.
    val presetResults = remember { mutableStateMapOf<DohProvider, DohProbeResult>() }
    LaunchedEffect(round) {
        presetResults.clear()
        coroutineScope {
            presets.forEach { provider -> launch { presetResults[provider] = probe(provider.url) } }
        }
    }
    var customResult by remember { mutableStateOf<DohProbeResult?>(null) }
    var customTesting by remember { mutableStateOf(false) }
    LaunchedEffect(customUrl, round) {
        customResult = null
        val url = customUrl.trim()
        if (url.isEmpty()) {
            customTesting = false
            return@LaunchedEffect
        }
        customTesting = true
        // Wait for typing to stop before asking.
        delay(600)
        customResult = probe(url)
        customTesting = false
    }
    val customSelected = selected == DohProvider.CUSTOM.id
    SettingAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.secure_dns), style = typo().titleSmall)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(text = stringResource(Res.string.secure_dns_description), style = typo().bodySmall)
                TextButton(onClick = { round++ }) {
                    Text(text = stringResource(Res.string.secure_dns_test_again), color = LocalContentColor.current)
                }
                SecureDnsRow(
                    text = stringResource(Res.string.secure_dns_off),
                    selected = selected.isEmpty(),
                    trailing = null,
                ) { selected = "" }
                presets.forEach { provider ->
                    SecureDnsRow(
                        text = provider.label,
                        selected = selected == provider.id,
                        trailing = presetResults[provider],
                        testing = provider !in presetResults,
                    ) { selected = provider.id }
                }
                SecureDnsRow(
                    text = stringResource(Res.string.secure_dns_custom),
                    selected = customSelected,
                    trailing = null,
                ) { selected = DohProvider.CUSTOM.id }
                if (customSelected) {
                    TextField(
                        value = customUrl,
                        onValueChange = { customUrl = it.trim() },
                        label = { Text(text = stringResource(Res.string.secure_dns_custom_url)) },
                        placeholder = { Text(text = "https://…/dns-query") },
                        singleLine = true,
                        isError = customResult is DohProbeResult.Failed,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                    val line =
                        when (val result = customResult) {
                            null -> if (customTesting) stringResource(Res.string.secure_dns_testing) else null
                            is DohProbeResult.Works -> stringResource(Res.string.secure_dns_works, result.millis.toString())
                            is DohProbeResult.Failed -> stringResource(result.reason.message())
                        }
                    if (line != null) {
                        Text(
                            text = line,
                            style = typo().bodySmall,
                            color =
                                when (customResult) {
                                    is DohProbeResult.Failed -> MaterialTheme.colorScheme.error
                                    is DohProbeResult.Works -> MaterialTheme.colorScheme.primary
                                    null -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSet(selected, customUrl) },
                enabled = !customSelected || customResult is DohProbeResult.Works,
            ) {
                Text(text = stringResource(Res.string.change))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(Res.string.cancel))
            }
        },
    )
}

private fun DohProbeFailure.message(): StringResource =
    when (this) {
        DohProbeFailure.UNREACHABLE -> Res.string.secure_dns_unreachable
        DohProbeFailure.NOT_DOH -> Res.string.secure_dns_not_doh
        DohProbeFailure.NO_ANSWER -> Res.string.secure_dns_no_answer
        DohProbeFailure.TIMEOUT -> Res.string.secure_dns_timeout
    }

/** One choice of [SecureDnsDialog]; [trailing] is the probe answer, shown at the end of the row. */
@Composable
private fun SecureDnsRow(
    text: String,
    selected: Boolean,
    trailing: DohProbeResult?,
    testing: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .padding(vertical = 2.dp)
            .clickable(onClick = onClick)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = typo().bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        when (trailing) {
            is DohProbeResult.Works ->
                Text(
                    text = stringResource(Res.string.secure_dns_millis, trailing.millis.toString()),
                    style = typo().bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            is DohProbeResult.Failed ->
                Text(
                    text = stringResource(Res.string.secure_dns_not_reachable),
                    style = typo().bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            null ->
                if (testing) {
                    Text(
                        text = stringResource(Res.string.secure_dns_testing),
                        style = typo().bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
        }
    }
}

/**
 * The "Liquid glass look" slider, after iOS 27's Appearance › Liquid Glass: Clear on the left, Tinted
 * on the right, the middle the look glass always had. Dragging writes [LiquidGlassLook] at once, so the
 * glass on screen follows the thumb the way Apple's preview does; the value is stored on release.
 */
/** How close to the middle the thumb has to come before it is pulled onto it. */
private const val LIQUID_GLASS_SNAP = 0.04f

@Composable
private fun LiquidGlassLookSlider(
    stored: Float,
    onCommit: (Float) -> Unit,
) {
    var draft by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(stored) { draft = null }
    EffectCard {
        Slider(
            value = draft ?: stored,
            onValueChange = {
                // The middle pulls the thumb in, so the default look is easy to land on again.
                val snapped = if (abs(it - LiquidGlassLook.DEFAULT) < LIQUID_GLASS_SNAP) LiquidGlassLook.DEFAULT else it
                draft = snapped
                LiquidGlassLook.tint = snapped
            },
            onValueChangeFinished = { draft?.let(onCommit) },
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(Res.string.liquid_glass_clear), style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(Res.string.liquid_glass_tinted), style = typo().bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * One audio effect in the Playback group: its switch, and its [panel] underneath while it is on. The
 * receiver decodes the audio while casting, so nothing here reaches it.
 */
@Composable
private fun ColumnScope.ToneEffectRow(
    icon: ImageVector,
    title: String,
    description: String,
    enabled: Boolean,
    casting: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    panel: @Composable () -> Unit,
) {
    SettingItem(
        icon = icon,
        title = title,
        subtitle = if (casting) stringResource(Res.string.not_available_while_casting) else description,
        smallSubtitle = true,
        switch = (enabled to onEnabledChange),
        isEnable = !casting,
    )
    AnimatedVisibility(visible = enabled && !casting && settingShown(title, description)) { panel() }
}

/** "256 kbps" for a stored audio-quality label, the label itself when it names no rate. */
@Composable
private fun kbpsLabel(label: String?): String {
    val normalized = QUALITY.normalize(label)
    // iOS plays each step's AAC rendition (see ITAG.aacStepOf), whose rate the label does not carry.
    val kbps = if (getPlatform() == Platform.iOS) ITAG.aacKbpsOf(QUALITY.itagOf(normalized)) else qualityKbps(normalized)
    return kbps?.let { stringResource(Res.string.media_quality_kbps, it.toString()) } ?: normalized
}
