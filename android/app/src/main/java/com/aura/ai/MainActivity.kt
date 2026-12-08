
package com.aura.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.MemoryRepository
import com.aura.ai.ui.automation.AutomationScreen
import com.aura.ai.ui.goals.GoalScreen
import com.aura.ai.ui.memory.MemoryScreen
import com.aura.ai.ui.notifications.NotificationScreen
import com.aura.ai.ui.tasks.TaskScreen
import com.aura.ai.ui.theme.AuraTheme
import com.aura.ai.ui.voice.VoiceInteractionOverlay
import com.aura.ai.ui.voice.VoiceViewModel
import androidx.activity.result.contract.ActivityResultContracts
import com.aura.ai.device.DeviceCapabilityExecutor
import com.aura.ai.device.ClientToolCall

import com.aura.ai.domain.voice.VoiceState
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

data class TabItem(val title: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    private val testReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
            val cmd = intent?.getStringExtra("cmd") ?: return
            com.aura.ai.voiceactivation.AuraVoiceActivationManager.getSessionManager(this@MainActivity).transcriptionInterceptor?.invoke(cmd)
        }
    }


    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        // Handle if needed
    }
    
    private val requestMultiplePermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // Handle if needed
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handlePermissionIntent(intent)
        com.aura.ai.voiceactivation.AuraVoiceActivationManager.syncState(this)
    }

    private fun handlePermissionIntent(intent: android.content.Intent?) {
        if (intent?.action == "com.aura.ai.ACTION_REQUEST_PERMISSIONS") {
            val permissions = intent.getStringArrayExtra("permissions")
            if (permissions != null && permissions.isNotEmpty()) {
                requestMultiplePermissionsLauncher.launch(permissions)
            }
        }
    }

    
    private val voiceViewModel: VoiceViewModel by lazy {
        ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return VoiceViewModel(this@MainActivity) as T
            }
        })[VoiceViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        registerReceiver(testReceiver, android.content.IntentFilter("com.aura.ai.TEST_VOICE"), android.content.Context.RECEIVER_EXPORTED)
        handlePermissionIntent(intent)
        com.aura.ai.voiceactivation.AuraVoiceActivationManager.syncState(this)
        enableEdgeToEdge()
        
        val database = AppDatabase.getDatabase(this)
        val memoryRepository = MemoryRepository(database.memoryDao())
        val reminderRepository = com.aura.ai.data.ReminderRepository(database.reminderDao())
        
        
        setContent {
            AuraTheme {
                var activeEmotionalScreen by remember { mutableStateOf(intent.getStringExtra("navigate_to")) }
                val tabs = listOf(
                    com.aura.ai.ui.components.AuraNavItem("Today", Icons.Default.Home),
                    com.aura.ai.ui.components.AuraNavItem("Tasks", Icons.Default.Check),
                    com.aura.ai.ui.components.AuraNavItem("To-Do", Icons.Default.List),
                    com.aura.ai.ui.components.AuraNavItem("Memory", Icons.Default.Psychology),
                    com.aura.ai.ui.components.AuraNavItem("More", Icons.Default.MoreHoriz)
                )

                var selectedTab by remember { mutableStateOf(0) }
                var moreScreenIndex by remember { mutableStateOf(0) }
                
                val financeViewModel: com.aura.ai.ui.finance.FinanceViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            val financeRepository = com.aura.ai.data.finance.FinanceRepository(database.financeDao())
                            return com.aura.ai.ui.finance.FinanceViewModel(financeRepository) as T
                        }
                    }
                )
                
                val voiceState by voiceViewModel.voiceState.collectAsState()
                
                val showBottomBar = activeEmotionalScreen == null
                // Show FAB if on Today OR if voice is active (we keep the FAB alive during voice)
                val isToday = selectedTab == 0 && moreScreenIndex == 0
                
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (showBottomBar) {
                            com.aura.ai.ui.components.AuraBottomNavigationBar(
                                items = tabs,
                                selectedIndex = selectedTab,
                                onItemSelected = { selectedTab = it }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(innerPadding)
                    ) {
                        when (selectedTab) {
                            0 -> {
                                val todayViewModel: com.aura.ai.ui.today.TodayDashboardViewModel = viewModel(
                                    factory = object : ViewModelProvider.Factory {
                                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                            val todayRepo = com.aura.ai.data.today.TodayDashboardRepository(
                                                database.taskDao(),
                                                database.reminderDao(),
                                                com.aura.ai.data.productivity.ProductivityRepository(database.productivityDao()),
                                                com.aura.ai.data.finance.FinanceRepository(database.financeDao())
                                            )
                                            return com.aura.ai.ui.today.TodayDashboardViewModel(
                                                todayRepo,
                                                com.aura.ai.data.productivity.ProductivityRepository(database.productivityDao()),
                                                database.taskDao()
                                            ) as T
                                        }
                                    }
                                )
                                com.aura.ai.ui.today.TodayDashboardScreen(
                                    viewModel = todayViewModel,
                                    voiceViewModel = voiceViewModel,
                                    onNavigateToTasks = { selectedTab = 1 },
                                    onNavigateToReminders = { selectedTab = 1 },
                                    onNavigateToGoals = { selectedTab = 4; moreScreenIndex = 1 },
                                    onNavigateToHabits = { selectedTab = 4; moreScreenIndex = 1 },
                                    onNavigateToFinance = { selectedTab = 4; moreScreenIndex = 5 },
                                    onNavigateToEmotional = { activeEmotionalScreen = "emotional_conversation" }
                                )
                            }
                            1 -> {
                                val taskViewModel: com.aura.ai.ui.tasks.TaskViewModel = viewModel(
                                    factory = object : ViewModelProvider.Factory {
                                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                            val scheduler = com.aura.ai.device.reminder.ReminderScheduler(this@MainActivity)
                                            return com.aura.ai.ui.tasks.TaskViewModel(reminderRepository, scheduler) as T
                                        }
                                    }
                                )
                                com.aura.ai.ui.tasks.TaskScreen(viewModel = taskViewModel)
                            }
                            2 -> {
                                val todoViewModel: com.aura.ai.ui.todo.TodoViewModel = viewModel(
                                    factory = object : ViewModelProvider.Factory {
                                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                            val todoRepo = com.aura.ai.data.todo.TodoRepository(database.todoDao())
                                            return com.aura.ai.ui.todo.TodoViewModel(todoRepo) as T
                                        }
                                    }
                                )
                                com.aura.ai.ui.todo.TodoScreen(
                                    viewModel = todoViewModel,
                                    voiceViewModel = voiceViewModel
                                )
                            }
                            3 -> MemoryScreen(memoryRepository)
                            4 -> {
                                if (moreScreenIndex == 0) {
                                    com.aura.ai.ui.more.MoreScreen(
                                        onNavigateToDebug = { moreScreenIndex = 4 },
                                        onNavigateToAutomations = { moreScreenIndex = 2 },
                                        onNavigateToGoals = { moreScreenIndex = 1 },
                                        onNavigateToNotifications = { moreScreenIndex = 3 },
                                        onNavigateToEmotionalSettings = { activeEmotionalScreen = "settings" },
                                        onNavigateToVoiceSettings = { moreScreenIndex = 6 },
                                        onNavigateToFinance = { moreScreenIndex = 5 },
                                        onNavigateToAutoTrackerSettings = { moreScreenIndex = 7 },
                                        onNavigateToPendingReview = { moreScreenIndex = 8 }
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        when (moreScreenIndex) {
                                            1 -> com.aura.ai.ui.productivity.ProductivityDashboardScreen(onNavigateBack = { moreScreenIndex = 0 })
                                            2 -> AutomationScreen()
                                            3 -> NotificationScreen()
                                            4 -> {}
                                            5 -> com.aura.ai.ui.finance.FinanceScreen(financeViewModel) { moreScreenIndex = 6 }
                                            6 -> com.aura.ai.ui.finance.FinanceHistoryScreen(com.aura.ai.data.finance.FinanceRepository(database.financeDao())) { moreScreenIndex = 5 }
                                            7 -> com.aura.ai.ui.finance.settings.AutomaticTrackingSettingsScreen { moreScreenIndex = 5 }
                                            8 -> com.aura.ai.ui.finance.review.PendingReviewScreen(com.aura.ai.data.finance.FinanceRepository(database.financeDao())) { moreScreenIndex = 5 }
                                        }
                                        if (moreScreenIndex != 1) { 
                                            IconButton(
                                                onClick = { moreScreenIndex = 0 },
                                                modifier = Modifier.padding(16.dp).align(Alignment.TopStart)
                                            ) {
                                                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (activeEmotionalScreen != null) {
                            var selectedCheckInMood by remember { mutableStateOf<String?>(null) }
                            var selectedCheckInNotes by remember { mutableStateOf<String?>(null) }
                            
                            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                                when (activeEmotionalScreen) {
                                    "checkin" -> com.aura.ai.ui.emotional.EmotionalCheckInScreen(
                                        initialMood = null,
                                        onTalkToAura = { mood, notes -> 
                                            selectedCheckInMood = mood
                                            selectedCheckInNotes = notes
                                            activeEmotionalScreen = "emotional_conversation" 
                                        },
                                        onNavigateBack = { activeEmotionalScreen = null }
                                    )
                                    "emotional_conversation" -> {
                                        val emotionalViewModel: com.aura.ai.ui.emotional.EmotionalConversationViewModel = viewModel()
                                        LaunchedEffect(selectedCheckInMood) {
                                            emotionalViewModel.initializeSession(selectedCheckInMood, selectedCheckInNotes)
                                            selectedCheckInMood = null
                                            selectedCheckInNotes = null
                                        }
                                        com.aura.ai.ui.emotional.EmotionalConversationScreen(
                                            situationId = null,
                                            onNavigateBack = { activeEmotionalScreen = null },
                                            viewModel = emotionalViewModel
                                        )
                                    }
                                    "settings" -> com.aura.ai.ui.emotional.EmotionalSettingsScreen(
                                        onNavigateBack = { activeEmotionalScreen = null }
                                    )
                                }
                                LaunchedEffect(activeEmotionalScreen) {
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                        val status = androidx.core.content.ContextCompat.checkSelfPermission(
                                            this@MainActivity,
                                            android.Manifest.permission.POST_NOTIFICATIONS
                                        )
                                        if (status != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                            requestPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    
    override fun onResume() {
        super.onResume()
        voiceViewModel.onResume()
    }
}











