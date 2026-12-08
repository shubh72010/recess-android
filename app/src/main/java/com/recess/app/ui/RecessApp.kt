package com.recess.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.recess.app.AppContainer
import com.recess.app.ui.nav.RoleNavHost
import com.recess.app.ui.nav.SplashScreen
import com.recess.app.ui.viewmodels.AuthViewModel

@Composable
fun RecessApp(container: AppContainer) {
    val authViewModel: AuthViewModel = viewModel(
        factory = VmFactory { AuthViewModel(container.accountRepository, container.cartStore) },
    )
    val ready by container.ready.collectAsStateWithLifecycle()
    val session by authViewModel.session.collectAsStateWithLifecycle()

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when {
            !ready || session is AuthViewModel.SessionUi.Loading -> SplashScreen()

            session is AuthViewModel.SessionUi.SignedIn -> {
                val signedIn = session as AuthViewModel.SessionUi.SignedIn
                RoleNavHost(
                    role = signedIn.role,
                    account = signedIn.account,
                    container = container,
                    onSignOut = authViewModel::signOut,
                )
            }

            else -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                SignInScreen(authViewModel)
            }
        }
    }
}
