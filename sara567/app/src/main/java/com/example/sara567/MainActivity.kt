package com.example.sara567

import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.example.sara567.ui.theme.sara567Theme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuth.AuthStateListener
import com.google.firebase.messaging.FirebaseMessaging
import firebase.FirebaseHelper
import firebase.SharedPrefHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import navigation.AppNavGraph
import navigation.Screen

class MainActivity : ComponentActivity() {
    private var navController: NavHostController? = null
    private var isNavigating = false
    private val auth = FirebaseAuth.getInstance()
    private val coroutineScope = CoroutineScope(Dispatchers.Main + Job())
    private var isSigningUp by mutableStateOf(false) // Flag for signup process

    private fun <T> debounce(
        waitMs: Long = 1500L,
        scope: CoroutineScope,
        destination: suspend (T) -> Unit
    ): (T) -> Unit {
        var debounceJob: Job? = null
        return { param: T ->
            debounceJob?.cancel()
            debounceJob = scope.launch {
                delay(waitMs)
                destination(param)
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // FCM token retrieval and subscriptions
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val token = FirebaseMessaging.getInstance().token.await()
                //Log.d("MainActivity", "FCM token retrieved: $token")
                FirebaseMessaging.getInstance().subscribeToTopic("main_notifications").await()
                FirebaseMessaging.getInstance().subscribeToTopic("game_notifications").await()
            } catch (e: Exception) {
                //Log.e("MainActivity", "FCM token error: ${e.message}")
            }
        }

        // Notification permission request for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
        }

        setContent {
            sara567Theme {
                val nav: NavHostController = rememberNavController()
                navController = nav
                var isSignedOut by remember {
                    mutableStateOf(auth.currentUser == null || !SharedPrefHelper.isLoggedIn(this@MainActivity))
                }

                fun navigateToSignIn() {
                    if (!isNavigating && !isSigningUp) {
                        isNavigating = true
                        //Log.d("MainActivity", "Navigating to SignIn")
                        SharedPrefHelper.logout(this@MainActivity)
                        FirebaseHelper().stopAllListeners()
                        nav.navigate(Screen.SignInPage.route) {
                            popUpTo(nav.graph.startDestinationId) { inclusive = true }
                            launchSingleTop = true
                        }
                        coroutineScope.launch {
                            delay(1500)
                            isNavigating = false
                        }
                    }
                }

                suspend fun checkTokenAndNavigate() {
                    // Retry mechanism to handle async delays
                    repeat(3) { attempt ->
                        try {
                            auth.currentUser?.getIdToken(true)?.await()
                            withContext(Dispatchers.Main) {
                                //Log.d("MainActivity", "Token check successful on attempt $attempt")
                                if (!SharedPrefHelper.isLoggedIn(this@MainActivity) && !isSigningUp) {
                                    //Log.d("MainActivity", "SharedPref indicates not logged in, navigating to SignIn")
                                    isSignedOut = true
                                    navigateToSignIn()
                                } else {
                                    isSignedOut = false
                                }
                            }
                            return // Exit if successful
                        } catch (e: Exception) {
                            //Log.e("MainActivity", "Token check failed on attempt $attempt: ${e.message}")
                            if (attempt < 2) delay(500) // Wait before retrying
                        }
                    }
                    // After retries, if still failed
                    withContext(Dispatchers.Main) {
                        if (!isSigningUp) {
                            isSignedOut = true
                            navigateToSignIn()
                        }
                    }
                }

                val debouncedTokenCheck = debounce<Unit>(1500L, coroutineScope) {
                    CoroutineScope(Dispatchers.IO).launch {
                        checkTokenAndNavigate()
                    }
                }

                // Initial auth check
                LaunchedEffect(Unit) {
                    if ((auth.currentUser == null || !SharedPrefHelper.isLoggedIn(this@MainActivity)) && !isSigningUp) {
                        //Log.d("MainActivity", "No user or SharedPref not logged in, navigating to SignIn")
                        isSignedOut = true
                        navigateToSignIn()
                    } else {
                        debouncedTokenCheck(Unit)
                    }
                }

                val authStateListener = remember {
                    AuthStateListener { firebaseAuth ->
                        if ((firebaseAuth.currentUser == null || !SharedPrefHelper.isLoggedIn(this@MainActivity)) && !isSigningUp) {
                            //Log.d("MainActivity", "AuthStateListener: User signed out or SharedPref not logged in")
                            isSignedOut = true
                            navigateToSignIn()
                        }
                    }
                }

                DisposableEffect(auth) {
                    auth.addAuthStateListener(authStateListener)
                    onDispose {
                        auth.removeAuthStateListener(authStateListener)
                        //Log.d("MainActivity", "AuthStateListener removed")
                    }
                }

                val startDestination = if (isSignedOut) Screen.SignInPage.route else Screen.HomePage.route
                AppNavGraph(navController = nav, startDestination = startDestination)
            }
        }
    }

    // Function to set signup state
    fun setSigningUpState(isSigningUp: Boolean) {
        this.isSigningUp = isSigningUp
        //Log.d("MainActivity", "isSigningUp set to: $isSigningUp")
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onResume() {
        super.onResume()
        //Log.d("MainActivity", "onResume triggered")

        val debouncedTokenCheck = debounce<Unit>(1500L, coroutineScope) {
            CoroutineScope(Dispatchers.IO).launch {
                if ((auth.currentUser == null || !SharedPrefHelper.isLoggedIn(this@MainActivity)) && !isSigningUp) {
                    withContext(Dispatchers.Main) {
                        if (!isNavigating) {
                            isNavigating = true
                            //Log.d("MainActivity", "No user or SharedPref not logged in in onResume, navigating to SignIn")
                            SharedPrefHelper.logout(this@MainActivity)
                            FirebaseHelper().stopAllListeners()
                            navController?.navigate(Screen.SignInPage.route) {
                                popUpTo(navController?.graph?.startDestinationId ?: 0) { inclusive = true }
                                launchSingleTop = true
                            }
                            coroutineScope.launch {
                                delay(1500)
                                isNavigating = false
                            }
                        }
                    }
                } else {
                    try {
                        auth.currentUser?.getIdToken(true)?.await()
                        withContext(Dispatchers.Main) {
                            //Log.d("MainActivity", "onResume token check successful")
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            //Log.e("MainActivity", "onResume token check failed: ${e.message}")
                            if (!isNavigating && !isSigningUp) {
                                isNavigating = true
                                auth.signOut()
                                SharedPrefHelper.logout(this@MainActivity)
                                FirebaseHelper().stopAllListeners()
                                navController?.navigate(Screen.SignInPage.route) {
                                    popUpTo(navController?.graph?.startDestinationId ?: 0) { inclusive = true }
                                    launchSingleTop = true
                                }
                                coroutineScope.launch {
                                    delay(1500)
                                    isNavigating = false
                                }
                            }
                        }
                    }
                }
            }
        }

        debouncedTokenCheck(Unit)
    }

    override fun onDestroy() {
        coroutineScope.coroutineContext.cancelChildren()
        super.onDestroy()
    }
}