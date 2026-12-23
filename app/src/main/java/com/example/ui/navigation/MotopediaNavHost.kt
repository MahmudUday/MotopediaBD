package com.example.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import android.os.SystemClock
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.AppLanguage
import com.example.ui.i18n.StringsProvider
import com.example.ui.screens.AllBikesScreen
import com.example.ui.screens.BikeImageManagerScreen
import com.example.ui.screens.BudgetFinderScreen
import com.example.ui.screens.CompareScreen
import com.example.ui.screens.EncyclopediaScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GuidesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ModelDetailScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.NewsArticleScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ShowroomsScreen
import com.example.ui.theme.GraphiteBase
import com.example.ui.theme.MotopediaTheme
import com.example.ui.viewmodel.MotopediaViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable object HomeRoute

@Serializable object AllBikesRoute

@Serializable object CompareRoute

@Serializable object NewsRoute

@Serializable data class NewsArticleRoute(val articleId: String)

@Serializable object MoreRoute

@Serializable object BikeImageManagerRoute

@Serializable data class ModelDetailRoute(val modelId: String)

@Serializable object BudgetFinderRoute

@Serializable object ShowroomsRoute

@Serializable object GuidesRoute

@Serializable object EncyclopediaRoute

@Serializable object FavoritesRoute

@Serializable object NotificationsRoute

@Composable
fun MotopediaApp(viewModel: MotopediaViewModel) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val allBikes by viewModel.allMotorcycles.collectAsStateWithLifecycle()
  val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
  val compareIds by viewModel.compareIds.collectAsStateWithLifecycle()
  val news by viewModel.news.collectAsStateWithLifecycle()
  val showrooms by viewModel.showrooms.collectAsStateWithLifecycle()
  val guides by viewModel.guides.collectAsStateWithLifecycle()
  val encyclopedia by viewModel.encyclopedia.collectAsStateWithLifecycle()
  val notifications by viewModel.notifications.collectAsStateWithLifecycle()
  val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
  val syncUiState by viewModel.syncUiState.collectAsStateWithLifecycle()

  val strings = StringsProvider.get(settings.language)
  val navController = rememberNavController()
  var titleTapCount by remember { mutableIntStateOf(0) }
  var lastTitleTapAt by remember { mutableLongStateOf(0L) }
  var imageUploadUnlocked by remember { mutableStateOf(false) }
  var showImagePinDialog by remember { mutableStateOf(false) }
  var imageManagerPin by remember { mutableStateOf("") }
  var verifiedImagePin by remember { mutableStateOf("") }
  var pinError by remember { mutableStateOf("") }
  var pinChecking by remember { mutableStateOf(false) }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentDest = backStackEntry?.destination

  val topLevelDest =
    currentDest?.takeIf {
      it.hasRoute<HomeRoute>() ||
        it.hasRoute<AllBikesRoute>() ||
        it.hasRoute<CompareRoute>() ||
        it.hasRoute<NewsRoute>() ||
        it.hasRoute<MoreRoute>()
    }

  val handleToggleCompare: (String) -> Unit = { modelId ->
    val ok = viewModel.toggleCompare(modelId)
    if (!ok) {
      scope.launch {
        snackbarHostState.showSnackbar(
          if (settings.language == AppLanguage.BN)
            "সর্বোচ্চ ৩টি মোটরসাইকেল তুলনা করা যাবে"
          else "Compare list supports up to 3 motorcycles"
        )
      }
    }
  }

  MotopediaTheme(language = settings.language, themeMode = settings.themeMode) {
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (topLevelDest != null) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Surface(
              modifier = Modifier.background(
                Brush.linearGradient(listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.primary.copy(alpha = 0.045f))),
                RoundedCornerShape(28.dp),
              ),
              shape = RoundedCornerShape(28.dp),
              color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
              contentColor = MaterialTheme.colorScheme.onSurface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.78f)),
              shadowElevation = 9.dp,
              tonalElevation = 0.dp,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 7.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
              ) {
                val navigateTab: (Any) -> Unit = { route ->
                  navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                }
                FloatingNavItem(topLevelDest.hasRoute<HomeRoute>(), strings.navHome, Icons.Outlined.Home, Icons.Filled.Home, { navigateTab(HomeRoute) }, "nav_home")
                FloatingNavItem(topLevelDest.hasRoute<AllBikesRoute>(), if (settings.language == AppLanguage.BN) "বাইক" else "All Bikes", Icons.Outlined.DirectionsBike, Icons.Filled.DirectionsBike, { navigateTab(AllBikesRoute) }, "nav_all_bikes")
                FloatingNavItem(topLevelDest.hasRoute<CompareRoute>(), strings.navCompare, Icons.AutoMirrored.Outlined.CompareArrows, Icons.AutoMirrored.Filled.CompareArrows, { navigateTab(CompareRoute) }, "nav_compare", compareIds.size.takeIf { it > 0 })
                FloatingNavItem(topLevelDest.hasRoute<NewsRoute>(), strings.navNews, Icons.Outlined.Newspaper, Icons.Filled.Newspaper, { navigateTab(NewsRoute) }, "nav_news")
                FloatingNavItem(topLevelDest.hasRoute<MoreRoute>(), strings.navMore, Icons.Outlined.MoreHoriz, Icons.Filled.MoreHoriz, { navigateTab(MoreRoute) }, "nav_more")
              }
            }
          }
        }
      },
    ) { innerPadding ->
      if (showImagePinDialog) {
        AlertDialog(
          onDismissRequest = { if (!pinChecking) { showImagePinDialog = false; imageManagerPin = ""; pinError = "" } },
          shape = RoundedCornerShape(24.dp),
          containerColor = MaterialTheme.colorScheme.surface,
          titleContentColor = MaterialTheme.colorScheme.onSurface,
          textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
          title = {
            Text("Secure Image Manager", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
          },
          text = {
            androidx.compose.foundation.layout.Column {
              Text(
                "Enter your private PIN to manage bike photos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 10.dp))
              OutlinedTextField(
                value = imageManagerPin,
                onValueChange = { imageManagerPin = it.take(64); pinError = "" },
                modifier = Modifier.fillMaxWidth().testTag("image_manager_pin_input"),
                enabled = !pinChecking,
                label = { Text("Access PIN") },
                placeholder = { Text("At least 8 characters") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.titleMedium.copy(letterSpacing = 2.sp),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                  unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                  focusedLabelColor = MaterialTheme.colorScheme.primary,
                  unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  cursorColor = MaterialTheme.colorScheme.primary,
                  focusedTextColor = MaterialTheme.colorScheme.onSurface,
                  unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                  disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              )
              if (pinError.isNotBlank()) {
                Text(
                  pinError,
                  modifier = Modifier.padding(top = 8.dp),
                  color = androidx.compose.ui.graphics.Color(0xFFFF8A80),
                  style = MaterialTheme.typography.bodySmall,
                )
              }
              if (pinChecking) {
                androidx.compose.foundation.layout.Row(
                  modifier = Modifier.padding(top = 12.dp),
                  verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                  androidx.compose.material3.CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    "Verifying securely…",
                    modifier = Modifier.padding(start = 10.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }
          },
          confirmButton = {
            TextButton(enabled = !pinChecking && imageManagerPin.length >= 8, onClick = {
              scope.launch {
                pinChecking = true
                try {
                  viewModel.verifyImageUploadPin(imageManagerPin)
                  showImagePinDialog = false
                  verifiedImagePin = imageManagerPin
                  navController.navigate(BikeImageManagerRoute)
                  imageManagerPin = ""
                } catch (e: Exception) { pinError = e.message ?: "Invalid PIN" }
                finally { pinChecking = false }
              }
            }) { Text("Unlock", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
          },
          dismissButton = {
            TextButton(
              onClick = { showImagePinDialog = false; imageManagerPin = ""; pinError = "" },
              enabled = !pinChecking,
            ) { Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant) }
          },
        )
      }
      NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = Modifier.padding(innerPadding),
        enterTransition = {
          fadeIn(tween(260, easing = FastOutSlowInEasing)) +
            slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 28 } +
            scaleIn(initialScale = 0.99f, animationSpec = tween(240, easing = FastOutSlowInEasing))
        },
        exitTransition = {
          fadeOut(tween(190, easing = FastOutSlowInEasing)) +
            slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { -it / 36 } +
            scaleOut(targetScale = 0.996f, animationSpec = tween(170, easing = FastOutSlowInEasing))
        },
        popEnterTransition = {
          fadeIn(tween(240, easing = FastOutSlowInEasing)) +
            slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 28 } +
            scaleIn(initialScale = 0.985f, animationSpec = tween(240, easing = FastOutSlowInEasing))
        },
        popExitTransition = {
          fadeOut(tween(170, easing = FastOutSlowInEasing)) +
            slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { it / 36 } +
            scaleOut(targetScale = 0.992f, animationSpec = tween(170, easing = FastOutSlowInEasing))
        },
      ) {
        composable<HomeRoute> {
          HomeScreen(
            bikes = allBikes,
            favoriteIds = favoriteIds,
            compareIds = compareIds,
            unreadNotifications = unreadCount,
            language = settings.language,
            strings = strings,
            onToggleLanguage = { viewModel.toggleLanguage() },
            onOpenNotifications = { navController.navigate(NotificationsRoute) },
            onOpenSearch = {
              navController.navigate(AllBikesRoute) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
              }
            },
            onOpenModel = { id -> navController.navigate(ModelDetailRoute(id)) },
            onAppTitleTap = {
              val now = SystemClock.elapsedRealtime()
              titleTapCount = if (now - lastTitleTapAt > 1800L) 1 else titleTapCount + 1
              lastTitleTapAt = now
              if (titleTapCount >= 5) {
                titleTapCount = 0
                imageUploadUnlocked = true
                scope.launch {
                  snackbarHostState.showSnackbar(
                    if (settings.language == AppLanguage.BN)
                      "Image Upload আনলক হয়েছে। More থেকে খুলে PIN দাও।"
                    else "Image Upload unlocked. Open it from More and enter your PIN."
                  )
                }
              }
            },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onToggleCompare = handleToggleCompare,
            onOpenBudgetFinder = { navController.navigate(BudgetFinderRoute) },
            onOpenShowrooms = { navController.navigate(ShowroomsRoute) },
            onOpenGuides = { navController.navigate(GuidesRoute) },
            onOpenEncyclopedia = { navController.navigate(EncyclopediaRoute) },
          )
        }

        composable<AllBikesRoute> {
          AllBikesScreen(
            bikes = allBikes,
            favoriteIds = favoriteIds,
            compareIds = compareIds,
            language = settings.language,
            strings = strings,
            onOpenModel = { id -> navController.navigate(ModelDetailRoute(id)) },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onToggleCompare = handleToggleCompare,
          )
        }

        composable<CompareRoute> {
          CompareScreen(
            allBikes = allBikes,
            compareIds = compareIds,
            language = settings.language,
            strings = strings,
            onAddCompare = handleToggleCompare,
            onRemoveCompare = { viewModel.removeFromCompare(it) },
            onClearCompare = { viewModel.clearCompare() },
            onOpenModel = { id -> navController.navigate(ModelDetailRoute(id)) },
          )
        }

        composable<NewsRoute> {
          NewsScreen(
            newsList = news,
            upcomingBikes = allBikes.filter { it.model.availabilityStatus == "upcoming" },
            language = settings.language,
            strings = strings,
            onOpenModel = { id -> navController.navigate(ModelDetailRoute(id)) },
            onOpenArticle = { id -> navController.navigate(NewsArticleRoute(id)) },
          )
        }

        composable<NewsArticleRoute> { entry ->
          val route = entry.toRoute<NewsArticleRoute>()
          NewsArticleScreen(
            article = news.firstOrNull { it.id == route.articleId },
            language = settings.language,
            onBack = { navController.popBackStack() },
          )
        }

        composable<MoreRoute> {
          MoreHubScreen(
            settings = settings,
            favoritesCount = favoriteIds.size,
            unreadNotifications = unreadCount,
            syncUiState = syncUiState,
            strings = strings,
            onOpenFavorites = { navController.navigate(FavoritesRoute) },
            onOpenBudgetFinder = { navController.navigate(BudgetFinderRoute) },
            onOpenShowrooms = { navController.navigate(ShowroomsRoute) },
            onOpenGuides = { navController.navigate(GuidesRoute) },
            onOpenEncyclopedia = { navController.navigate(EncyclopediaRoute) },
            onOpenNotifications = { navController.navigate(NotificationsRoute) },
            showImageUploadEntry = imageUploadUnlocked,
            onOpenImageUpload = { showImagePinDialog = true },
            onToggleLanguage = { viewModel.toggleLanguage() },
            onToggleNotifications = { viewModel.setNotificationsEnabled(it) },
            onChangeTheme = { viewModel.setThemeMode(it) },
            onSyncNow = { viewModel.syncNow() },
          )
        }

        composable<BikeImageManagerRoute> {
          BikeImageManagerScreen(
            bikes = allBikes,
            language = settings.language,
            initialPin = verifiedImagePin,
            onBack = {
              verifiedImagePin = ""
              navController.popBackStack()
            },
            onUpload = { modelId, pin, bytes, mimeType ->
              viewModel.uploadBikeImage(modelId, pin, bytes, mimeType)
            },
            onSyncNow = { viewModel.syncNow() },
          )
        }

        composable<ModelDetailRoute> { entry ->
          val route = entry.toRoute<ModelDetailRoute>()
          val bike by viewModel.observeMotorcycle(route.modelId).collectAsStateWithLifecycle(null)
          val priceHistory by
            viewModel.observePriceHistory(route.modelId).collectAsStateWithLifecycle(emptyList())

          ModelDetailScreen(
            bike = bike,
            priceHistory = priceHistory,
            isFavorite = favoriteIds.contains(route.modelId),
            isInCompare = compareIds.contains(route.modelId),
            language = settings.language,
            strings = strings,
            onBack = { navController.popBackStack() },
            onToggleFavorite = { viewModel.toggleFavorite(route.modelId) },
            onToggleCompare = { handleToggleCompare(route.modelId) },
            onSubmitCorrection = { variantId, field, currentVal, suggestedVal, url, notes ->
              viewModel.submitCorrection(
                modelId = route.modelId,
                variantId = variantId,
                fieldName = field,
                currentValue = currentVal,
                suggestedValue = suggestedVal,
                evidenceUrl = url,
                notes = notes,
              )
            },
          )
        }

        composable<BudgetFinderRoute> {
          BudgetFinderScreen(
            language = settings.language,
            strings = strings,
            computeRecommendations = { budget, usage ->
              viewModel.computeBudgetRecommendations(budget, usage)
            },
            onOpenModel = { id -> navController.navigate(ModelDetailRoute(id)) },
            onBack = { navController.popBackStack() },
          )
        }

        composable<ShowroomsRoute> {
          ShowroomsScreen(
            showrooms = showrooms,
            language = settings.language,
            strings = strings,
            onBack = { navController.popBackStack() },
          )
        }

        composable<GuidesRoute> {
          GuidesScreen(
            guides = guides,
            language = settings.language,
            strings = strings,
            onBack = { navController.popBackStack() },
          )
        }

        composable<EncyclopediaRoute> {
          EncyclopediaScreen(
            entries = encyclopedia,
            language = settings.language,
            strings = strings,
            onBack = { navController.popBackStack() },
          )
        }

        composable<FavoritesRoute> {
          FavoritesScreen(
            favoriteBikes = allBikes.filter { favoriteIds.contains(it.model.id) },
            compareIds = compareIds,
            language = settings.language,
            strings = strings,
            onOpenModel = { id -> navController.navigate(ModelDetailRoute(id)) },
            onToggleFavorite = { viewModel.toggleFavorite(it) },
            onToggleCompare = handleToggleCompare,
            onBack = { navController.popBackStack() },
          )
        }

        composable<NotificationsRoute> {
          NotificationsScreen(
            notifications = notifications,
            language = settings.language,
            strings = strings,
            onMarkAllRead = { viewModel.markAllNotificationsRead() },
            onOpenTargetModel = { id -> navController.navigate(ModelDetailRoute(id)) },
            onBack = { navController.popBackStack() },
          )
        }
      }
    }
  }
}

@Composable
private fun FloatingNavItem(
  selected: Boolean,
  label: String,
  icon: ImageVector,
  selectedIcon: ImageVector,
  onClick: () -> Unit,
  testTag: String,
  badgeCount: Int? = null,
) {
  val scale by animateFloatAsState(
    targetValue = if (selected) 1.06f else 1f,
    animationSpec = spring(stiffness = 520f, dampingRatio = 0.72f),
    label = "bottom_nav_scale",
  )
  val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
  Column(
    modifier = Modifier
      .width(66.dp)
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp)
      .testTag(testTag),
    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp),
  ) {
    Box(
      modifier = Modifier
        .size(width = 52.dp, height = 30.dp)
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(RoundedCornerShape(15.dp))
        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent),
      contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
      if (badgeCount != null) {
        BadgedBox(badge = { Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.background) { Text(badgeCount.toString()) } }) {
          Icon(if (selected) selectedIcon else icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        }
      } else {
        Icon(if (selected) selectedIcon else icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
      }
    }
    Text(
      text = label,
      maxLines = 1,
      fontSize = 10.sp,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = tint,
    )
  }
}
