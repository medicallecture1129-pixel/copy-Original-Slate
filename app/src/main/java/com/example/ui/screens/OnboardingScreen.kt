package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.LocalAppStrings
import com.example.pdf.PdfDocumentEngine
import com.example.pdf.RealPathResolver
import com.example.ui.theme.AppIcons
import com.example.viewmodel.MainViewModel

private val OnboardingEmerald = Color(0xFF10B981)
private val OnboardingEmeraldBright = Color(0xFF34D399)
private val OnboardingAmber = Color(0xFFF59E0B)
private val OnboardingBgTop = Color(0xFF0A141D)
private val OnboardingBgBottom = Color(0xFF07191A)
private val OnboardingCardBg = Color(0xFF0F202D)
private val OnboardingPathBg = Color(0xFF07111A)

@Composable
fun OnboardingScreen(
    viewModel: MainViewModel,
    onComplete: (limitedMode: Boolean) -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var hasAllFilesAccess by remember {
        mutableStateOf(PdfDocumentEngine.hasManageAllFilesPermission())
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasAllFilesAccess = PdfDocumentEngine.hasManageAllFilesPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openTreeContract = remember {
        object : ActivityResultContracts.OpenDocumentTree() {
            override fun createIntent(context: Context, input: Uri?): Intent {
                return super.createIntent(context, input).apply {
                    addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                    )
                }
            }
        }
    }
    val syncFolderLauncher = rememberLauncherForActivityResult(openTreeContract) { uri ->
        uri?.let { viewModel.linkWorkspaceTree(it) }
    }

    val syncRootDisplay = remember(settings.workspaceTreeUri) {
        val treeStr = settings.workspaceTreeUri
        if (treeStr.isNullOrBlank()) {
            null
        } else {
            val real = RealPathResolver.resolveTreeRealPath(context, treeStr)
            if (!real.isNullOrBlank()) {
                RealPathResolver.formatRealPathToReadable(real)
            } else {
                runCatching {
                    val seg = Uri.parse(treeStr).lastPathSegment?.substringAfter(':').orEmpty()
                    if (seg.isNotBlank()) "Internal Storage / $seg" else treeStr
                }.getOrDefault(treeStr)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(OnboardingBgTop, OnboardingBgBottom)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar matching v4 Phone 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.onboardingWelcomeSetup,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = OnboardingEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, OnboardingEmerald.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = s.onboardingTwoStepsBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = OnboardingEmeraldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Step 1 Card: All Files Access (Auto-Save)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = OnboardingCardBg,
                border = BorderStroke(
                    width = 1.25.dp,
                    color = OnboardingEmerald.copy(alpha = if (hasAllFilesAccess) 0.7f else 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.onboardingStep1Title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = OnboardingEmerald.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, OnboardingEmerald.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = if (hasAllFilesAccess) s.onboardingGrantedBadge else s.onboardingRequiredBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = OnboardingEmeraldBright,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = s.onboardingStep1Desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        lineHeight = 19.sp
                    )

                    if (hasAllFilesAccess) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(OnboardingEmerald.copy(alpha = 0.16f))
                                .border(1.dp, OnboardingEmerald.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                AppIcons.CheckCircle,
                                contentDescription = null,
                                tint = OnboardingEmeraldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = s.allFilesAccessGranted,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = OnboardingEmeraldBright
                            )
                        }
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        Button(
                            onClick = {
                                val appPermIntent = Intent(
                                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(appPermIntent) }.onFailure {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OnboardingEmerald,
                                contentColor = Color(0xFF042218)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = s.grantAllFilesAccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Step 2 Card: Sync Folder Selection
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = OnboardingCardBg,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (syncRootDisplay != null) OnboardingEmerald.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.12f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.onboardingStep2Title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                        ) {
                            Text(
                                text = s.onboardingTwoWaySyncBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFE2E8F0),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = s.onboardingStep2Desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        lineHeight = 19.sp
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(OnboardingPathBg)
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (syncRootDisplay != null) {
                                "${s.onboardingSyncRootLabel}: $syncRootDisplay"
                            } else {
                                s.onboardingSyncRootEmpty
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp
                            ),
                            color = if (syncRootDisplay != null) OnboardingEmeraldBright else Color(0xFF94A3B8)
                        )
                    }

                    OutlinedButton(
                        onClick = { syncFolderLauncher.launch(null) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(AppIcons.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = s.chooseWorkspaceFolder,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Fallback: Limited Mode Warning Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = OnboardingAmber.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, OnboardingAmber.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.onboardingFallbackTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = OnboardingAmber.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, OnboardingAmber.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = s.onboardingIfDeniedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFCD34D),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = s.onboardingFallbackDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE2E8F0),
                        lineHeight = 19.sp
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Primary Continue + Limited Mode action
            Button(
                onClick = { onComplete(false) },
                enabled = hasAllFilesAccess || syncRootDisplay != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OnboardingEmerald,
                    contentColor = Color(0xFF042218),
                    disabledContainerColor = OnboardingEmerald.copy(alpha = 0.25f),
                    disabledContentColor = Color.White.copy(alpha = 0.45f)
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = s.onboardingContinueBtn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(
                onClick = { onComplete(true) },
                colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFCBD5E1)),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(s.onboardingSkipLimitedBtn)
            }
        }
    }
}
