package com.amdg.jajanyuks.ui.auth

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.amdg.jajanyuks.data.UserRepository
import com.amdg.jajanyuks.domain.Role
import com.amdg.jajanyuks.ui.components.JajanLogo
import com.amdg.jajanyuks.ui.theme.Spacing
import kotlinx.coroutines.delay

// First screen: decides where to go based on who is signed in.
// role == null means "not signed in" (or no profile), so the user goes to login.
@Composable
fun StartScreen(users: UserRepository, onResult: (Role?) -> Unit) {
    LaunchedEffect(Unit) {
        // A network hiccup must not log the user out: retry, and only sign out when the
        // profile was really read and is missing.
        repeat(3) { attempt ->
            val result = runCatching { users.currentRole() }
            if (result.isSuccess) {
                val role = result.getOrNull()
                if (role == null) users.signOut()
                return@LaunchedEffect onResult(role)
            }
            Log.w("StartScreen", "Loading role failed (attempt ${attempt + 1})", result.exceptionOrNull())
            delay(2_000)
        }
        onResult(null) // still failing: show login, but keep the session
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        JajanLogo(size = 136.dp)
        Spacer(Modifier.height(Spacing.lg))
        CircularProgressIndicator()
    }
}
