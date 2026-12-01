package com.grimfox.manager.ui

import androidx.compose.foundation.Image
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.grimfox.manager.ui.component.AxTopPanelShape
import com.grimfox.manager.ui.component.AxPanelShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.grimfox.api.Grimfox
import com.grimfox.ktx.workerHandler
import com.grimfox.manager.R
import com.grimfox.manager.ui.component.AppIcon
import com.grimfox.manager.ui.component.NeedMoreStepDialog
import com.grimfox.manager.ui.theme.GrimFoxTheme
import com.grimfox.server.util.Logger
import com.grimfox.shared.ShizukuApiConstant.REQUEST_PERMISSION_REPLY_ALLOWED
import com.grimfox.shared.ShizukuApiConstant.REQUEST_PERMISSION_REPLY_IS_ONETIME
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

class RequestPermissionActivity : ComponentActivity() {

    companion object {
        /**
         * From RequestAccessActivity: no "allow once", as no process of the app is attached to
         * hold a one-time grant. The answer goes back to that app as this activity's result.
         */
        const val EXTRA_FOR_GOOD_ONLY = "forGoodOnly"
    }

    private val LOGGER = Logger("RequestPermissionActivity")

    private fun setResult(uid: Int, pid: Int, code: Int, allowed: Boolean, onetime: Boolean) {
        setResult(if (allowed) RESULT_OK else RESULT_CANCELED)
        val data = Bundle().apply {
            putBoolean(REQUEST_PERMISSION_REPLY_ALLOWED, allowed)
            putBoolean(REQUEST_PERMISSION_REPLY_IS_ONETIME, onetime)
        }
        try {
            Grimfox.dispatchPermissionConfirmationResult(uid, pid, code, data)
        } catch (e: Throwable) {
            LOGGER.e("dispatchPermissionConfirmationResult")
        }
    }

    private fun waitForBinder(): Boolean {
        val latch = CountDownLatch(1)
        val listener = object : Grimfox.OnBinderReceivedListener {
            override fun onBinderReceived() {
                latch.countDown()
                Grimfox.removeBinderReceivedListener(this)
            }
        }
        Grimfox.addBinderReceivedListenerSticky(listener, workerHandler)
        return try {
            latch.await(5, TimeUnit.SECONDS)
        } catch (e: TimeoutException) {
            LOGGER.e(e, "Binder not received in 5s")
            false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Granting is a single tap: another app's window must not be able to sit over it.
        // Android 12+ hides such overlays outright; before that, obscured taps are dropped
        // (see also the sheet's own window in RequestPermissionDialog).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.setHideOverlayWindows(true)
        }
        window.decorView.filterTouchesWhenObscured = true

        val uid = intent.getIntExtra("uid", -1)
        val pid = intent.getIntExtra("pid", -1)
        val requestCode = intent.getIntExtra("requestCode", -1)
        val ai = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("applicationInfo", ApplicationInfo::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("applicationInfo")
        }

        // A server that doesn't take us for the manager (left running across a reinstall, so it
        // knows our old uid) refuses our own grimsh commands, and grimsh asks for permission for
        // us. Nothing to grant to ourselves: no dialog, and no answer, as a deny would revoke
        // our own user services on a server that does know us.
        if (uid == Process.myUid()) {
            LOGGER.w("permission request for the manager itself, the server needs a restart")
            finish()
            return
        }

        if (uid == -1 || pid == -1 || ai == null || !waitForBinder()) {
            finish()
            return
        }

        val permission =
            Grimfox.checkRemotePermission("android.permission.GRANT_RUNTIME_PERMISSIONS") == PackageManager.PERMISSION_GRANTED

        if (!permission) {
            setContent {
                GrimFoxTheme {
                    NeedMoreStepDialog(
                        applicationInfo = ai,
                        onDismiss = {
                            setResult(uid, pid, requestCode, allowed = false, onetime = true)
                            finish()
                        }
                    )
                }
            }
            return
        }

        setContent {
            GrimFoxTheme {
                RequestPermissionDialog(
                    applicationInfo = ai,
                    allowOnce = !intent.getBooleanExtra(EXTRA_FOR_GOOD_ONLY, false),
                    onAllow = { once ->
                        setResult(uid, pid, requestCode, allowed = true, onetime = once)
                        finish()
                    },
                    onDeny = {
                        setResult(uid, pid, requestCode, allowed = false, onetime = true)
                        finish()
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestPermissionDialog(
    applicationInfo: ApplicationInfo,
    allowOnce: Boolean = true,
    onAllow: (once: Boolean) -> Unit,
    onDeny: () -> Unit
) {
    val context = LocalContext.current
    val pm = context.packageManager
    val appName = remember { pm.getApplicationLabel(applicationInfo).toString() }
    val uid = applicationInfo.uid

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var remaining by remember { mutableIntStateOf(10) }

    // Auto deny countdown
    LaunchedEffect(Unit) {
        while (remaining > 0) {
            delay(1000)
            remaining--
        }
        if (remaining == 0) scope.launch { sheetState.hide() }.invokeOnCompletion { onDeny() }
    }

    ModalBottomSheet(
        onDismissRequest = { onDeny() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = AxTopPanelShape,
        dragHandle = { }
    ) {
        // The sheet is a window of its own: drop taps that reach it through an overlay.
        val sheetView = LocalView.current
        DisposableEffect(sheetView) {
            sheetView.rootView.filterTouchesWhenObscured = true
            onDispose { }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                AppIcon(
                    applicationInfo = applicationInfo,
                    pm = pm,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(AxPanelShape)
                )

                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(appName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(applicationInfo.packageName, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    text = stringResource(R.string.uid_value, uid),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Image(
                painter = painterResource(id = R.drawable.grim_emblem),
                contentDescription = null,
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.permission_request),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.permission_request_desc),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))

            // Tombol aksi + countdown
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onAllow(false) }
                    },
                    shape = AxPanelShape
                ) {
                    Text(stringResource(R.string.permission_allow_all_time))
                }
                if (allowOnce) Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onAllow(true) }
                    },
                    shape = AxPanelShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(stringResource(R.string.permission_allow_one_time))
                }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDeny() }
                    },
                    shape = AxPanelShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.permission_dont_allow_countdown, remaining))
                }

            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
// [grimfox-7]
